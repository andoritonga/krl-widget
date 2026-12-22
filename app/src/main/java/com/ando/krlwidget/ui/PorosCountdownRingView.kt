package com.ando.krlwidget.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator

/**
 * Poros-inspired animated radial countdown gauge with Cobalt -> Magenta gradient arc.
 */
class PorosCountdownRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#2A94A3D6")
    }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val rect = RectF()
    private var currentProgress = 0f
    private var animator: ValueAnimator? = null
    private val porosEase = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    fun setProgressAnimated(target: Float) {
        val clamped = target.coerceIn(0.05f, 1f)
        animator?.cancel()
        animator = ValueAnimator.ofFloat(currentProgress, clamped).apply {
            duration = 680L
            interpolator = porosEase
            addUpdateListener {
                currentProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val stroke = resources.displayMetrics.density * 6f
        trackPaint.strokeWidth = stroke
        arcPaint.strokeWidth = stroke
        val pad = stroke / 2f + 2f
        rect.set(pad, pad, w - pad, h - pad)
        arcPaint.shader = SweepGradient(
            w / 2f,
            h / 2f,
            intArrayOf(
                Color.parseColor("#4F5BFF"),
                Color.parseColor("#9B26B0"),
                Color.parseColor("#FF3B93"),
                Color.parseColor("#4F5BFF")
            ),
            null
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawOval(rect, trackPaint)
        canvas.drawArc(rect, -90f, 360f * currentProgress, false, arcPaint)
    }
}
