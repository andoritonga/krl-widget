package com.ando.krlwidget.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.KrlLine
import com.ando.krlwidget.data.LiveTrainPosition
import kotlin.math.hypot

class KrlRouteMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class MapStationNode(
        val code: String,
        val name: String,
        val info: String,
        val nx: Float, // 460 x 520 virtual schematic grid
        val ny: Float,
        val line: KrlLine,
        val isHub: Boolean = false,
        val labelAlign: Paint.Align = Paint.Align.LEFT,
        val labelDx: Float = 10f,
        val labelDy: Float = 4f
    )

    var onStationSelected: ((MapStationNode) -> Unit)? = null
    var onTrainSelected: ((LiveTrainPosition) -> Unit)? = null

    private var selectedCode: String = "MRI"
    private var selectedTrainId: String? = null
    private var activeTripTrainId: String? = null
    private var lineFilter: KrlLine = KrlLine.ALL
    private var liveTrains: List<LiveTrainPosition> = emptyList()
    private var highlightedStops: List<String> = emptyList()
    private val renderedTrainPoints = ArrayList<Pair<LiveTrainPosition, Pair<Float, Float>>>()

    // Zoom & Pan state
    private var zoomScale = 1f
    private var panX = 0f
    private var panY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val nodeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val nodeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFakeBoldText = true }
    private val trainHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val trainDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val trainCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    private val stations: List<MapStationNode> = listOf(
        // North / Central Hubs
        MapStationNode("JAKK", "Jakarta Kota", "Hub Utara: Bogor Line & Tanjung Priok Line", 210f, 44f, KrlLine.BOGOR, true, Paint.Align.RIGHT, -13f, 4f),
        MapStationNode("KPB", "Kp. Bandan", "Hub Loop Utara: Cikarang Loop & Tj. Priok Line", 256f, 66f, KrlLine.CIKARANG, true, Paint.Align.CENTER, 0f, -13f),
        MapStationNode("AC", "Ancol", "Tanjung Priok Line", 322f, 66f, KrlLine.PRIOK, false, Paint.Align.CENTER, 0f, 17f),
        MapStationNode("JIS", "JIS", "Jakarta International Stadium", 368f, 66f, KrlLine.PRIOK, false, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("TPK", "Tj. Priok", "Stasiun Akhir Tanjung Priok Line", 416f, 82f, KrlLine.PRIOK, false, Paint.Align.CENTER, 0f, 17f),

        // Cikarang North Loop (via Pasar Senen)
        MapStationNode("RJW", "Rajawali", "Cikarang Loop via Pasar Senen", 276f, 102f, KrlLine.CIKARANG, false, Paint.Align.LEFT, 10f, 4f),
        MapStationNode("PSE", "Pasar Senen", "Integrasi KA Jarak Jauh & Cikarang Loop", 276f, 146f, KrlLine.CIKARANG, false, Paint.Align.LEFT, 10f, 4f),
        MapStationNode("KMT", "Kramat", "Cikarang Loop via Pasar Senen", 276f, 186f, KrlLine.CIKARANG, false, Paint.Align.LEFT, 10f, 4f),

        // Bogor Line (North -> South)
        MapStationNode("JUA", "Juanda", "Bogor Line — Masjid Istiqlal", 210f, 96f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("GDD", "Gondangdia", "Bogor Line — Menteng", 210f, 142f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("MRI", "Manggarai", "Stasiun Sentral Transit: Bogor Line & Cikarang Line", 210f, 232f, KrlLine.BOGOR, true, Paint.Align.LEFT, 14f, -10f),
        MapStationNode("TEB", "Tebet", "Bogor Line — Akses TransJakarta Tebet", 210f, 272f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("CW", "Cawang", "Terintegrasi LRT Jabodebek Cikoko", 210f, 304f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("PSM", "Ps. Minggu", "Bogor Line — Jakarta Selatan", 210f, 336f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("UI", "Univ. Indonesia", "Bogor Line — Kampus UI Depok", 210f, 368f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("DPB", "Depok Baru", "Bogor Line — Terminal Depok", 210f, 400f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("CTA", "Citayam", "Percabangan Bogor & Nambo", 210f, 434f, KrlLine.BOGOR, true, Paint.Align.RIGHT, -13f, 4f),
        MapStationNode("BJD", "Bojong Gede", "Bogor Line", 210f, 466f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("BOO", "Bogor", "Stasiun Akhir Bogor Line", 210f, 498f, KrlLine.BOGOR, false, Paint.Align.RIGHT, -12f, 4f),
        // Nambo Branch
        MapStationNode("CBN", "Cibinong", "Cabang Nambo — Bogor Line", 268f, 456f, KrlLine.BOGOR, false, Paint.Align.LEFT, 10f, 4f),
        MapStationNode("NMO", "Nambo", "Stasiun Akhir Cabang Nambo", 316f, 480f, KrlLine.BOGOR, false, Paint.Align.LEFT, 10f, 4f),

        // Cikarang West Loop & East Trunk
        MapStationNode("AK", "Angke", "Cikarang Loop Barat", 142f, 102f, KrlLine.CIKARANG, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("DU", "Duri", "Hub Transit: Cikarang Line, Tangerang Line & KA Bandara", 142f, 148f, KrlLine.CIKARANG, true, Paint.Align.RIGHT, -12f, -6f),
        MapStationNode("THB", "Tanah Abang", "Hub Transit: Cikarang Line & Rangkasbitung Line", 142f, 206f, KrlLine.CIKARANG, true, Paint.Align.RIGHT, -12f, -6f),
        MapStationNode("SUD", "Sudirman", "Terintegrasi MRT Dukuh Atas & LRT", 174f, 222f, KrlLine.CIKARANG, false, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("JNG", "Jatinegara", "Hub Timur: Pertemuan Loop Pasar Senen & Manggarai", 276f, 232f, KrlLine.CIKARANG, true, Paint.Align.CENTER, 0f, 19f),
        MapStationNode("KLDB", "Klender Baru", "Cikarang Line — Jakarta Timur", 318f, 232f, KrlLine.CIKARANG, false, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("BKS", "Bekasi", "Stasiun Utama Bekasi — Cikarang Line", 360f, 232f, KrlLine.CIKARANG, false, Paint.Align.CENTER, 0f, 18f),
        MapStationNode("TLM", "Telagamurni", "Metland Telagamurni — Cikarang Line", 398f, 232f, KrlLine.CIKARANG, false, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("CKR", "Cikarang", "Stasiun Akhir Cikarang Line", 434f, 232f, KrlLine.CIKARANG, false, Paint.Align.RIGHT, 4f, 18f),

        // Tangerang Line
        MapStationNode("RW", "Rawa Buaya", "Tangerang Line", 86f, 148f, KrlLine.TANGERANG, false, Paint.Align.CENTER, 0f, -11f),
        MapStationNode("BPR", "Batu Ceper", "Terintegrasi KA Bandara Soekarno-Hatta", 54f, 148f, KrlLine.TANGERANG, false, Paint.Align.CENTER, 0f, 16f),
        MapStationNode("TNG", "Tangerang", "Stasiun Akhir Tangerang Line", 24f, 148f, KrlLine.TANGERANG, false, Paint.Align.LEFT, -4f, -12f),

        // Rangkasbitung Line
        MapStationNode("KBY", "Kebayoran", "Rangkasbitung Line — Integrasi Koridor 13", 112f, 244f, KrlLine.RANGKAS, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("PDJ", "Pd. Ranji", "Rangkasbitung Line — Bintaro", 92f, 274f, KrlLine.RANGKAS, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("RU", "Rawa Buntu", "Rangkasbitung Line — Akses BSD City", 72f, 304f, KrlLine.RANGKAS, false, Paint.Align.RIGHT, -10f, 4f),
        MapStationNode("SRP", "Serpong", "Rangkasbitung Line", 56f, 336f, KrlLine.RANGKAS, false, Paint.Align.LEFT, 10f, 6f),
        MapStationNode("PRP", "Parung Panjang", "Rangkasbitung Line", 40f, 376f, KrlLine.RANGKAS, false, Paint.Align.LEFT, 10f, 5f),
        MapStationNode("RK", "Rangkasbitung", "Stasiun Akhir Rangkasbitung Line", 26f, 418f, KrlLine.RANGKAS, false, Paint.Align.LEFT, 10f, 5f)
    )

    private val stationByCode: Map<String, MapStationNode> = stations.associateBy { it.code }

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val prev = zoomScale
                zoomScale = (zoomScale * detector.scaleFactor).coerceIn(1f, 3.2f)
                val factor = zoomScale / prev
                panX = detector.focusX - (detector.focusX - panX) * factor
                panY = detector.focusY - (detector.focusY - panY) * factor
                clampPan()
                invalidate()
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (zoomScale > 1.3f) {
                    resetViewport()
                } else {
                    zoomScale = 2.0f
                    panX = width * 0.5f - e.x * zoomScale
                    panY = height * 0.5f - e.y * zoomScale
                    clampPan()
                    invalidate()
                }
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                handleTap(e.x, e.y)
                return true
            }
        }
    )

    fun selectStation(code: String) {
        selectedCode = code
        selectedTrainId = null
        invalidate()
    }

    fun setLineFilter(line: KrlLine) {
        lineFilter = line
        invalidate()
    }

    fun setLiveTrains(trains: List<LiveTrainPosition>) {
        liveTrains = trains
        invalidate()
    }

    fun setActiveTripTrainId(trainId: String?) {
        activeTripTrainId = trainId
        invalidate()
    }

    fun setHighlightedRouteStops(orderedCodes: List<String>) {
        highlightedStops = orderedCodes
        invalidate()
    }

    fun resetViewport() {
        zoomScale = 1f
        panX = 0f
        panY = 0f
        invalidate()
    }

    private fun clampPan() {
        val maxPanX = width * (zoomScale - 1f)
        val maxPanY = height * (zoomScale - 1f)
        panX = panX.coerceIn(-maxPanX, 0f)
        panY = panY.coerceIn(-maxPanY, 0f)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * (520f / 460f)).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width / 460f
        val sy = height / 520f
        val scale = minOf(sx, sy)

        canvas.save()
        canvas.translate(panX, panY)
        canvas.scale(zoomScale, zoomScale)

        fun resolveThemeColor(attrId: Int, fallbackRes: Int): Int {
            val tv = android.util.TypedValue()
            return if (context.theme.resolveAttribute(attrId, tv, true)) tv.data
            else ContextCompat.getColor(context, fallbackRes)
        }
        val surfaceColor = resolveThemeColor(R.attr.krlSurfaceSolid, R.color.poros_surface_solid)
        val inkPrimary = ContextCompat.getColor(context, R.color.poros_ink_primary)
        val primaryColor = resolveThemeColor(R.attr.krlPrimary, R.color.poros_primary)
        gridPaint.color = resolveThemeColor(R.attr.krlDivider, R.color.poros_divider)

        // Subtle metro schematic grid
        var gx = 28f
        while (gx < 460f) {
            canvas.drawLine(gx * sx, 0f, gx * sx, height.toFloat(), gridPaint)
            gx += 28f
        }
        var gy = 28f
        while (gy < 520f) {
            canvas.drawLine(0f, gy * sy, width.toFloat(), gy * sy, gridPaint)
            gy += 28f
        }

        fun alphaFor(line: KrlLine): Int {
            if (lineFilter != KrlLine.ALL && lineFilter != line) return 45
            if (highlightedStops.size >= 2) return 75
            return 235
        }

        fun drawPolyline(line: KrlLine, strokeDp: Float, vararg codes: String) {
            val path = Path()
            var started = false
            for (c in codes) {
                val st = stationByCode[c] ?: continue
                if (!started) {
                    path.moveTo(st.nx * sx, st.ny * sy)
                    started = true
                } else {
                    path.lineTo(st.nx * sx, st.ny * sy)
                }
            }
            linePaint.color = line.colorInt()
            linePaint.alpha = alphaFor(line)
            linePaint.strokeWidth = strokeDp * scale
            canvas.drawPath(path, linePaint)
        }

        // Draw subtle translucent active route halo UNDER the corridor lines so official colors stay 100% intact
        val highlightSet = highlightedStops.toSet()
        if (highlightedStops.size >= 2) {
            val ordered = highlightedStops.mapNotNull { stationByCode[it] }
            if (ordered.size >= 2) {
                val p = Path()
                p.moveTo(ordered.first().nx * sx, ordered.first().ny * sy)
                for (st in ordered.drop(1)) {
                    p.lineTo(st.nx * sx, st.ny * sy)
                }
                linePaint.color = primaryColor
                linePaint.alpha = 52
                linePaint.strokeWidth = 13f * scale
                canvas.drawPath(p, linePaint)
            }
        }

        // Draw all 5 Jabodetabek KRL lines + branches + full Cikarang Loop ON TOP (pure corridor colors)
        drawPolyline(KrlLine.BOGOR, 6.2f, "JAKK", "JUA", "GDD", "MRI", "TEB", "CW", "PSM", "UI", "DPB", "CTA", "BJD", "BOO")
        drawPolyline(KrlLine.BOGOR, 4.6f, "CTA", "CBN", "NMO")
        drawPolyline(KrlLine.PRIOK, 5.2f, "JAKK", "KPB", "AC", "JIS", "TPK")
        drawPolyline(KrlLine.CIKARANG, 5.5f, "KPB", "AK", "DU", "THB", "SUD", "MRI", "JNG", "KLDB", "BKS", "TLM", "CKR")
        drawPolyline(KrlLine.CIKARANG, 4.8f, "KPB", "RJW", "PSE", "KMT", "JNG")
        drawPolyline(KrlLine.TANGERANG, 5.2f, "DU", "RW", "BPR", "TNG")
        drawPolyline(KrlLine.RANGKAS, 5.2f, "THB", "KBY", "PDJ", "RU", "SRP", "PRP", "RK")

        // Draw station nodes & labels
        for (st in stations) {
            val cx = st.nx * sx
            val cy = st.ny * sy
            val isSelected = st.code == selectedCode && selectedTrainId == null
            val isHighlighted = st.code in highlightSet
            val dim = lineFilter != KrlLine.ALL && st.line != lineFilter && !st.isHub
            val r = (if (st.isHub) 7.5f else 5.2f) * scale

            if (isSelected || isHighlighted) {
                haloPaint.color = primaryColor
                haloPaint.alpha = 55
                canvas.drawCircle(cx, cy, r + 6f * scale, haloPaint)
            }

            nodeFillPaint.color = if (isSelected) primaryColor else surfaceColor
            nodeFillPaint.alpha = if (dim) 90 else 255
            canvas.drawCircle(cx, cy, r, nodeFillPaint)

            nodeStrokePaint.color = when {
                isSelected -> primaryColor
                st.isHub -> inkPrimary
                else -> st.line.colorInt()
            }
            nodeStrokePaint.alpha = if (dim) 80 else 255
            nodeStrokePaint.strokeWidth = (if (st.isHub) 3.0f else 2.4f) * scale
            canvas.drawCircle(cx, cy, r, nodeStrokePaint)

            labelPaint.color = if (isSelected) primaryColor else inkPrimary
            labelPaint.alpha = if (dim) 70 else 255
            labelPaint.textAlign = st.labelAlign
            labelPaint.textSize = (if (st.isHub) 10.2f else 8.8f) * scale
            canvas.drawText(st.name, (st.nx + st.labelDx) * sx, (st.ny + st.labelDy) * sy, labelPaint)
        }

        // Draw LIVE MOVING TRAINS along corridors & record tap targets!
        val accentMagenta = ContextCompat.getColor(context, R.color.poros_accent)
        renderedTrainPoints.clear()
        for (lt in liveTrains) {
            if (lineFilter != KrlLine.ALL && lt.train.line != lineFilter) continue
            val pos = resolveLivePoint(lt) ?: continue
            val tx = pos.first * sx
            val ty = pos.second * sy
            renderedTrainPoints.add(lt to (tx to ty))

            val isMyTrain = activeTripTrainId != null && lt.train.id == activeTripTrainId
            val isTappedTrain = selectedTrainId != null && lt.train.id == selectedTrainId
            val color = if (isMyTrain) accentMagenta else lt.train.line.colorInt()

            if (isMyTrain || isTappedTrain) {
                trainHaloPaint.color = color
                trainHaloPaint.alpha = 95
                canvas.drawCircle(tx, ty, 13.5f * scale, trainHaloPaint)
            }

            trainHaloPaint.color = color
            trainHaloPaint.alpha = if (isMyTrain) 140 else 70
            canvas.drawCircle(tx, ty, (if (isMyTrain) 9.5f else 8.0f) * scale, trainHaloPaint)

            trainDotPaint.color = color
            trainDotPaint.alpha = 255
            canvas.drawCircle(tx, ty, (if (isMyTrain || isTappedTrain) 6.0f else 4.6f) * scale, trainDotPaint)

            canvas.drawCircle(tx, ty, (if (isMyTrain) 2.8f else 2.0f) * scale, trainCorePaint)
        }

        canvas.restore()
    }

    private fun resolveLivePoint(lt: LiveTrainPosition): Pair<Float, Float>? {
        val exactFrom = stationByCode[lt.fromCode]
        val exactTo = stationByCode[lt.toCode]
        if (exactFrom != null && exactTo != null) {
            val x = exactFrom.nx + (exactTo.nx - exactFrom.nx) * lt.segmentProgress
            val y = exactFrom.ny + (exactTo.ny - exactFrom.ny) * lt.segmentProgress
            return x to y
        }
        // Resolve nearest mapped stop before and after currentStopIndex in train.stops
        val stops = lt.train.stops
        var prevIdx = lt.currentStopIndex
        while (prevIdx >= 0 && !stationByCode.containsKey(stops[prevIdx].stationCode)) prevIdx--
        var nextIdx = lt.currentStopIndex + 1
        while (nextIdx < stops.size && !stationByCode.containsKey(stops[nextIdx].stationCode)) nextIdx++

        val a = if (prevIdx >= 0) stationByCode[stops[prevIdx].stationCode] else null
        val b = if (nextIdx < stops.size) stationByCode[stops[nextIdx].stationCode] else null
        if (a != null && b != null && nextIdx > prevIdx) {
            val frac = ((lt.currentStopIndex - prevIdx) + lt.segmentProgress) / (nextIdx - prevIdx).toFloat()
            val t = frac.coerceIn(0f, 1f)
            return (a.nx + (b.nx - a.nx) * t) to (a.ny + (b.ny - a.ny) * t)
        }
        return (a ?: b)?.let { it.nx to it.ny }
    }

    private fun handleTap(screenX: Float, screenY: Float) {
        val mapX = (screenX - panX) / zoomScale
        val mapY = (screenY - panY) / zoomScale
        val sx = width / 460f
        val sy = height / 520f

        // 1. Check live train dot tap first (if within 22px in map space)
        val hitTrain = renderedTrainPoints.minByOrNull { (_, pt) ->
            hypot(mapX - pt.first, mapY - pt.second)
        }
        val trainDist = hitTrain?.let { hypot(mapX - it.second.first, mapY - it.second.second) } ?: Float.MAX_VALUE

        // 2. Check station tap
        val hitStation = stations.minByOrNull { st ->
            hypot(mapX - st.nx * sx, mapY - st.ny * sy)
        }
        val stationDist = hitStation?.let { hypot(mapX - it.nx * sx, mapY - it.ny * sy) } ?: Float.MAX_VALUE

        if (hitTrain != null && trainDist <= 24f * sx && trainDist <= stationDist) {
            selectedTrainId = hitTrain.first.train.id
            invalidate()
            onTrainSelected?.invoke(hitTrain.first)
            performClick()
            return
        }

        if (hitStation != null && stationDist <= 34f * sx) {
            selectedCode = hitStation.code
            selectedTrainId = null
            invalidate()
            onStationSelected?.invoke(hitStation)
            performClick()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = false
                if (zoomScale > 1.02f) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && zoomScale > 1.02f) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    if (hypot(dx, dy) > 3f) isDragging = true
                    if (isDragging) {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        panX += dx
                        panY += dy
                        clampPan()
                        invalidate()
                    }
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
