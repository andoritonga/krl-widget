package com.ando.krlwidget.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

data class PidsStop(
    val code: String,
    val name: String,
    val timeWib: String,
    val isAlightTarget: Boolean = false
)

/**
 * CRRC CLI-125 inspired Passenger Information Display System (PIDS) strip view.
 * Renders a horizontal station-by-station route strip with an animated KRL train
 * gliding toward the pulsing Next Station node and directional forward chevrons.
 */
class TrainPidsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var stops: List<PidsStop> = emptyList()
    private var activeFromIdx: Int = 0
    private var segmentProgress: Float = 0.35f
    private var lineColor: Int = Color.parseColor("#3B82F6")
    private var pulseStep: Int = 0
    private var isArrived: Boolean = false
    private var isBoarding: Boolean = false

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#30000000")
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val bgRect = RectF()
    private val trainPath = Path()

    fun updatePids(
        stops: List<PidsStop>,
        activeFromIdx: Int,
        segmentProgress: Float,
        lineColor: Int,
        pulseStep: Int,
        isBoarding: Boolean = false,
        isArrived: Boolean = false
    ) {
        this.stops = stops
        this.activeFromIdx = activeFromIdx
        this.segmentProgress = segmentProgress.coerceIn(0f, 1f)
        this.lineColor = lineColor
        this.pulseStep = pulseStep
        this.isBoarding = isBoarding
        this.isArrived = isArrived
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || stops.isEmpty()) return

        val dp = resources.displayMetrics.density

        // 1. Sleek dark PIDS LCD housing strip
        bgRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(bgRect, 12f * dp, 12f * dp, bgPaint)

        val padX = 28f * dp
        val railY = h * 0.56f
        val count = stops.size
        val stepX = if (count > 1) (w - padX * 2f) / (count - 1) else 0f
        fun nodeX(idx: Int): Float = if (count > 1) padX + idx * stepX else w * 0.5f

        val nextIdx = when {
            isBoarding -> 0
            isArrived -> count - 1
            else -> (activeFromIdx + 1).coerceAtMost(count - 1)
        }

        // 2. Draw rail segments (passed / active / upcoming)
        for (i in 0 until count - 1) {
            val x1 = nodeX(i)
            val x2 = nodeX(i + 1)
            val isPassedSeg = !isBoarding && (isArrived || i < activeFromIdx)
            val isActiveSeg = !isBoarding && !isArrived && i == activeFromIdx

            linePaint.color = Color.WHITE
            linePaint.strokeWidth = if (isActiveSeg) 3.4f * dp else 2.6f * dp
            linePaint.alpha = when {
                isPassedSeg -> 90
                isActiveSeg -> 240
                else -> 165
            }
            canvas.drawLine(x1, railY, x2, railY, linePaint)

            // Animated forward PIDS chevrons (» ») along the active segment
            if (isActiveSeg) {
                val chevPaint = strokePaint
                chevPaint.color = Color.WHITE
                chevPaint.strokeWidth = 1.6f * dp
                chevPaint.strokeCap = Paint.Cap.ROUND
                val phase = (pulseStep % 3)
                for (c in 0..2) {
                    val frac = 0.25f + c * 0.25f
                    val cx = x1 + (x2 - x1) * frac
                    chevPaint.alpha = if (c == phase) 255 else 105
                    val sz = 2.8f * dp
                    canvas.drawLine(cx - sz, railY - sz, cx, railY, chevPaint)
                    canvas.drawLine(cx - sz, railY + sz, cx, railY, chevPaint)
                }
            }
        }

        // 3. Draw station nodes & PIDS labels
        for (i in 0 until count) {
            val st = stops[i]
            val cx = nodeX(i)
            val isPassed = !isBoarding && (isArrived && i < count - 1 || i < activeFromIdx)
            val isNext = i == nextIdx
            val isAlight = st.isAlightTarget

            // Pulsing halo on Next Station (CRRC PIDS blinking next-stop indicator)
            if (isNext && !isArrived) {
                val pulseR = if (pulseStep % 2 == 0) 11f * dp else 8.5f * dp
                fillPaint.color = Color.WHITE
                fillPaint.alpha = if (pulseStep % 2 == 0) 85 else 45
                canvas.drawCircle(cx, railY, pulseR, fillPaint)
            }

            // Outer node ring
            val r = when {
                isNext || isAlight -> 5.6f * dp
                isPassed -> 4.0f * dp
                else -> 4.6f * dp
            }
            fillPaint.color = when {
                isPassed -> Color.parseColor("#88FFFFFF")
                isNext -> Color.WHITE
                isAlight -> Color.parseColor("#FDE047")
                else -> Color.parseColor("#D8FFFFFF")
            }
            fillPaint.alpha = if (isPassed) 120 else 255
            canvas.drawCircle(cx, railY, r, fillPaint)

            if (!isPassed) {
                fillPaint.color = if (isNext) lineColor else Color.parseColor("#18181B")
                fillPaint.alpha = 255
                canvas.drawCircle(cx, railY, r * 0.45f, fillPaint)
            }

            // Small "TURUN" badge above alighting target station
            if (isAlight) {
                tagPaint.textSize = 8.5f * dp
                tagPaint.color = Color.parseColor("#FDE047")
                canvas.drawText("TURUN", cx, railY - 12f * dp, tagPaint)
            }

            // Station name below node (abbreviated cleanly so 5 stations never collide)
            val shortName = if (st.name.length > 10) st.name.take(9) + "…" else st.name
            labelPaint.textSize = (if (isNext || isAlight) 10.5f else 9.5f) * dp
            labelPaint.typeface = if (isNext || isAlight) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            labelPaint.color = when {
                isPassed -> Color.parseColor("#99FFFFFF")
                isAlight -> Color.parseColor("#FEF08A")
                isNext -> Color.WHITE
                else -> Color.parseColor("#E2E8F0")
            }
            canvas.drawText(shortName, cx, railY + 17f * dp, labelPaint)

            // Small arrival time under next & alight stations
            if (isNext || isAlight) {
                labelPaint.textSize = 8.5f * dp
                labelPaint.typeface = Typeface.MONOSPACE
                labelPaint.color = Color.parseColor("#CBD5E1")
                canvas.drawText(st.timeWib, cx, railY + 27.5f * dp, labelPaint)
            }
        }

        // 4. Draw sleek animated CRRC-style KRL train gliding above the rail!
        val trainX = when {
            isBoarding -> nodeX(0)
            isArrived -> nodeX(count - 1)
            activeFromIdx < count - 1 -> {
                val x1 = nodeX(activeFromIdx)
                val x2 = nodeX(activeFromIdx + 1)
                x1 + (x2 - x1) * segmentProgress
            }
            else -> nodeX(count - 1)
        }
        drawMiniKrlTrain(canvas, trainX, railY - 7.5f * dp, dp)
    }

    private fun drawMiniKrlTrain(canvas: Canvas, centerX: Float, bottomY: Float, dp: Float) {
        val tw = 34f * dp
        val th = 12.5f * dp
        val left = (centerX - tw * 0.5f).coerceIn(8f * dp, width - tw - 8f * dp)
        val top = bottomY - th
        val right = left + tw

        // Subtle forward headlight glow cone
        if (!isArrived) {
            fillPaint.color = Color.parseColor("#FEF08A")
            fillPaint.alpha = if (pulseStep % 2 == 0) 95 else 55
            canvas.drawCircle(right + 1.5f * dp, bottomY - th * 0.34f, 4.2f * dp, fillPaint)
        }

        // Aerodynamic modern KRL body (slanted right nose)
        trainPath.reset()
        trainPath.moveTo(left + 2.5f * dp, top)
        trainPath.lineTo(right - 6f * dp, top)
        trainPath.quadTo(right - 1.5f * dp, top, right, bottomY - 3f * dp)
        trainPath.lineTo(right, bottomY - 1.5f * dp)
        trainPath.quadTo(right, bottomY, right - 2f * dp, bottomY)
        trainPath.lineTo(left + 2f * dp, bottomY)
        trainPath.quadTo(left, bottomY, left, bottomY - 2f * dp)
        trainPath.lineTo(left, top + 2.5f * dp)
        trainPath.quadTo(left, top, left + 2.5f * dp, top)
        trainPath.close()

        fillPaint.color = Color.WHITE
        fillPaint.alpha = 255
        canvas.drawPath(trainPath, fillPaint)

        // Corridor livery accent stripe along lower body
        fillPaint.color = lineColor
        fillPaint.alpha = 255
        canvas.drawRoundRect(
            left + 1.2f * dp, bottomY - 3.6f * dp,
            right - 1.2f * dp, bottomY - 1.4f * dp,
            1f * dp, 1f * dp, fillPaint
        )

        // Dark cabin windows + slanted front cab glass
        fillPaint.color = Color.parseColor("#18181B")
        fillPaint.alpha = 230
        val winTop = top + 2.4f * dp
        val winBot = top + 6.8f * dp
        canvas.drawRoundRect(left + 3.2f * dp, winTop, left + 9.2f * dp, winBot, 1.1f * dp, 1.1f * dp, fillPaint)
        canvas.drawRoundRect(left + 11.2f * dp, winTop, left + 17.2f * dp, winBot, 1.1f * dp, 1.1f * dp, fillPaint)
        canvas.drawRoundRect(left + 19.2f * dp, winTop, left + 25.2f * dp, winBot, 1.1f * dp, 1.1f * dp, fillPaint)
        // Cab windshield
        canvas.drawRoundRect(right - 6.8f * dp, winTop, right - 2.4f * dp, winBot, 1.2f * dp, 1.2f * dp, fillPaint)

        // Crisp glowing headlight dot
        fillPaint.color = Color.parseColor("#FDE047")
        fillPaint.alpha = 255
        canvas.drawCircle(right - 2.0f * dp, bottomY - 4.2f * dp, 1.3f * dp, fillPaint)
    }
}
