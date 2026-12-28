package com.ando.krlwidget.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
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
        val nx: Float, // normalized on 340x420 schematic grid
        val ny: Float,
        val radius: Float,
        val strokeColor: Int,
        val labelAlign: Paint.Align,
        val labelDx: Float,
        val labelDy: Float,
        val isHub: Boolean = false
    )

    var onStationSelected: ((MapStationNode) -> Unit)? = null
    private var selectedCode: String = "MRI"

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val nodeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val nodeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFakeBoldText = true
    }

    private val bogorColor = ContextCompat.getColor(context, R.color.krl_bogor)
    private val cikarangColor = ContextCompat.getColor(context, R.color.krl_cikarang)
    private val rangkasColor = ContextCompat.getColor(context, R.color.krl_rangkas)
    private val tangerangColor = ContextCompat.getColor(context, R.color.krl_tangerang)
    private val priokColor = ContextCompat.getColor(context, R.color.krl_priok)

    private val stations: List<MapStationNode> = listOf(
        MapStationNode("JAKK", "Jakarta Kota", "Transit: Bogor Line & Tanjung Priok Line", 170f, 40f, 8f, 0, Paint.Align.RIGHT, -14f, 4f, true),
        MapStationNode("TPK", "Tanjung Priok", "Stasiun Akhir Tanjung Priok Line", 275f, 60f, 6.5f, priokColor, Paint.Align.CENTER, 0f, 18f),
        MapStationNode("MRI", "Manggarai", "Stasiun Sentral Transit: Bogor Line & Cikarang Line", 170f, 210f, 10f, 0, Paint.Align.LEFT, 16f, -8f, true),
        MapStationNode("SUD", "Sudirman", "Terintegrasi MRT Dukuh Atas & LRT Jabodebek", 145f, 195f, 6.5f, cikarangColor, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("THB", "Tanah Abang", "Transit: Cikarang Line & Rangkasbitung Line", 118f, 180f, 8f, 0, Paint.Align.RIGHT, -12f, -4f, true),
        MapStationNode("DU", "Duri", "Transit: Cikarang Line, Tangerang Line & KA Bandara", 118f, 138f, 7.5f, 0, Paint.Align.LEFT, 12f, 4f, true),
        MapStationNode("TNG", "Tangerang", "Stasiun Akhir Tangerang Line", 32f, 138f, 6.5f, tangerangColor, Paint.Align.LEFT, -4f, -13f),
        MapStationNode("RU", "Rawa Buntu", "Rangkasbitung Line — Akses BSD City", 72f, 240f, 6.5f, rangkasColor, Paint.Align.LEFT, 12f, 8f),
        MapStationNode("RK", "Rangkasbitung", "Stasiun Akhir Rangkasbitung Line", 32f, 285f, 6.5f, rangkasColor, Paint.Align.LEFT, 4f, 18f),
        MapStationNode("KLDB", "Klender Baru", "Cikarang Line — Jakarta Timur", 222f, 210f, 6f, cikarangColor, Paint.Align.CENTER, 0f, -12f),
        MapStationNode("BKS", "Bekasi", "Cikarang Line — Stasiun Utama Bekasi", 265f, 210f, 6.5f, cikarangColor, Paint.Align.CENTER, 0f, 18f),
        MapStationNode("CKR", "Cikarang", "Stasiun Akhir Cikarang Line", 312f, 210f, 6.5f, cikarangColor, Paint.Align.RIGHT, 4f, -12f),
        MapStationNode("DPB", "Depok Baru", "Bogor Line — Terhubung Terminal Depok", 170f, 305f, 6.5f, bogorColor, Paint.Align.LEFT, 14f, 4f),
        MapStationNode("BOO", "Bogor", "Stasiun Akhir Bogor Line", 170f, 382f, 7.5f, bogorColor, Paint.Align.LEFT, 14f, 4f)
    )

    fun selectStation(code: String) {
        selectedCode = code
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * (420f / 340f)).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width / 340f
        val sy = height / 420f
        val scale = minOf(sx, sy)

        val surfaceColor = ContextCompat.getColor(context, R.color.poros_surface)
        val inkPrimary = ContextCompat.getColor(context, R.color.poros_ink_primary)
        val primaryColor = ContextCompat.getColor(context, R.color.poros_primary)
        gridPaint.color = ContextCompat.getColor(context, R.color.poros_divider)

        // Subtle schematic grid
        var gx = 20f
        while (gx < 340f) {
            canvas.drawLine(gx * sx, 0f, gx * sx, height.toFloat(), gridPaint)
            gx += 20f
        }
        var gy = 20f
        while (gy < 420f) {
            canvas.drawLine(0f, gy * sy, width.toFloat(), gy * sy, gridPaint)
            gy += 20f
        }

        // Bogor Line (Red)
        linePaint.color = bogorColor
        linePaint.strokeWidth = 6f * scale
        canvas.drawLine(170f * sx, 40f * sy, 170f * sx, 382f * sy, linePaint)

        // Tanjung Priok Line (Pink)
        linePaint.color = priokColor
        linePaint.strokeWidth = 5f * scale
        val priokPath = Path().apply {
            moveTo(170f * sx, 40f * sy)
            lineTo(255f * sx, 40f * sy)
            lineTo(275f * sx, 60f * sy)
        }
        canvas.drawPath(priokPath, linePaint)

        // Cikarang Line (Blue)
        linePaint.color = cikarangColor
        linePaint.strokeWidth = 5f * scale
        val cikarangPath = Path().apply {
            moveTo(118f * sx, 118f * sy)
            lineTo(118f * sx, 180f * sy)
            lineTo(170f * sx, 210f * sy)
            lineTo(312f * sx, 210f * sy)
        }
        canvas.drawPath(cikarangPath, linePaint)

        // Tangerang Line (Brown)
        linePaint.color = tangerangColor
        linePaint.strokeWidth = 5f * scale
        canvas.drawLine(32f * sx, 138f * sy, 118f * sx, 138f * sy, linePaint)

        // Rangkasbitung Line (Green)
        linePaint.color = rangkasColor
        linePaint.strokeWidth = 5f * scale
        val rangkasPath = Path().apply {
            moveTo(32f * sx, 285f * sy)
            lineTo(72f * sx, 240f * sy)
            lineTo(118f * sx, 180f * sy)
        }
        canvas.drawPath(rangkasPath, linePaint)

        // Draw station nodes and labels
        for (st in stations) {
            val cx = st.nx * sx
            val cy = st.ny * sy
            val r = st.radius * scale
            val isSelected = st.code == selectedCode

            if (isSelected) {
                haloPaint.color = primaryColor
                haloPaint.alpha = 46
                canvas.drawCircle(cx, cy, r + 6f * scale, haloPaint)
            }

            nodeFillPaint.color = if (isSelected) primaryColor else surfaceColor
            canvas.drawCircle(cx, cy, r, nodeFillPaint)

            nodeStrokePaint.color = when {
                isSelected -> primaryColor
                st.isHub -> inkPrimary
                else -> st.strokeColor
            }
            nodeStrokePaint.strokeWidth = (if (st.isHub) 3.2f else 2.8f) * scale
            canvas.drawCircle(cx, cy, r, nodeStrokePaint)

            labelPaint.color = if (isSelected) primaryColor else inkPrimary
            labelPaint.textAlign = st.labelAlign
            labelPaint.textSize = (if (st.isHub) 10.5f else 9.2f) * scale
            canvas.drawText(st.name, (st.nx + st.labelDx) * sx, (st.ny + st.labelDy) * sy, labelPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val sx = width / 340f
            val sy = height / 420f
            val hit = stations.minByOrNull { st ->
                hypot(event.x - st.nx * sx, event.y - st.ny * sy)
            }
            if (hit != null && hypot(event.x - hit.nx * sx, event.y - hit.ny * sy) <= 36f * sx) {
                selectedCode = hit.code
                invalidate()
                onStationSelected?.invoke(hit)
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
