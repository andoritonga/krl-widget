package com.ando.krlwidget.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R

/**
 * Minimalist mini-rail track scrubber along the bottom edge of the header.
 * A tiny KRL silhouette glides left-to-right along the rail toward the right-hand
 * "Peron" (platform) icon as the countdown to the next departure approaches 0.
 */
class MiniRailClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress: Float = 0.25f
    private var accentColor: Int = ContextCompat.getColor(context, R.color.poros_primary_ink)
    private var trackColor: Int = ContextCompat.getColor(context, R.color.poros_border)
    private var mutedInk: Int = ContextCompat.getColor(context, R.color.poros_ink_muted)
    private var surfaceColor: Int = ContextCompat.getColor(context, R.color.poros_surface_solid)

    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val sleeperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trainRect = RectF()

    fun setThemeColors(accent: Int, track: Int, muted: Int, surface: Int) {
        accentColor = accent
        trackColor = track
        mutedInk = muted
        surfaceColor = surface
        invalidate()
    }

    /**
     * Progress in [0f, 1f]: 0 = far away (left), 1 = arriving at Peron (right).
     */
    fun setTrainProgress(value: Float) {
        val clamped = value.coerceIn(0.04f, 0.98f)
        if (clamped != progress) {
            progress = clamped
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val dp = resources.displayMetrics.density
        val padStart = 18f * dp
        val padEnd = 34f * dp
        val railY = h - 6f * dp
        val railEnd = (w - padEnd).coerceAtLeast(padStart + 24f * dp)
        val trackLen = railEnd - padStart
        val trainCenterX = padStart + trackLen * progress

        // 1. Subtle railway sleepers (ties)
        sleeperPaint.color = trackColor
        sleeperPaint.strokeWidth = 1.2f * dp
        sleeperPaint.alpha = 150
        var sx = padStart
        val step = 8f * dp
        while (sx <= railEnd) {
            canvas.drawLine(sx, railY - 1.8f * dp, sx, railY + 2.2f * dp, sleeperPaint)
            sx += step
        }

        // 2. Base rail line
        railPaint.color = trackColor
        railPaint.strokeWidth = 1.8f * dp
        railPaint.alpha = 220
        canvas.drawLine(padStart, railY, railEnd, railY, railPaint)

        // 3. Active elapsed rail behind the train
        railPaint.color = accentColor
        railPaint.strokeWidth = 2.4f * dp
        railPaint.alpha = 235
        canvas.drawLine(padStart, railY, trainCenterX, railY, railPaint)

        // 4. Right-end minimalist "Peron" (Platform shelter icon)
        val peronX = railEnd + 8f * dp
        val peronW = 14f * dp
        val peronTop = railY - 10f * dp
        // Platform base
        fillPaint.color = mutedInk
        fillPaint.alpha = 210
        canvas.drawRoundRect(
            peronX, railY - 2.2f * dp, peronX + peronW, railY + 1.2f * dp,
            1.5f * dp, 1.5f * dp, fillPaint
        )
        // Platform roof canopy
        fillPaint.color = accentColor
        fillPaint.alpha = 235
        canvas.drawRoundRect(
            peronX - 1f * dp, peronTop, peronX + peronW + 1f * dp, peronTop + 2.4f * dp,
            1.2f * dp, 1.2f * dp, fillPaint
        )
        // Canopy pillar
        railPaint.color = mutedInk
        railPaint.strokeWidth = 1.6f * dp
        railPaint.alpha = 200
        canvas.drawLine(
            peronX + peronW * 0.5f, peronTop + 2.2f * dp,
            peronX + peronW * 0.5f, railY - 2f * dp,
            railPaint
        )

        // 5. Sleek mini KRL silhouette gliding above the rail
        val trainW = 22f * dp
        val trainH = 9.5f * dp
        val left = (trainCenterX - trainW * 0.5f).coerceIn(padStart, railEnd - trainW * 0.35f)
        val top = railY - trainH - 2.2f * dp
        trainRect.set(left, top, left + trainW, top + trainH)

        // Coach body
        fillPaint.color = accentColor
        fillPaint.alpha = 255
        canvas.drawRoundRect(trainRect, 3.2f * dp, 3.2f * dp, fillPaint)

        // Tiny cabin windows
        fillPaint.color = surfaceColor
        fillPaint.alpha = 230
        val winTop = top + 2.2f * dp
        val winBot = top + 5.6f * dp
        canvas.drawRoundRect(left + 3f * dp, winTop, left + 8.5f * dp, winBot, 1.2f * dp, 1.2f * dp, fillPaint)
        canvas.drawRoundRect(left + 10.5f * dp, winTop, left + 16f * dp, winBot, 1.2f * dp, 1.2f * dp, fillPaint)

        // Front nose headlight dot facing right toward Peron
        fillPaint.color = Color.WHITE
        fillPaint.alpha = 245
        canvas.drawCircle(left + trainW - 2.3f * dp, top + trainH * 0.62f, 1.3f * dp, fillPaint)
    }
}
