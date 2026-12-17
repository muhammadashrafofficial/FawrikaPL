package com.fawrika.app.core.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import androidx.core.graphics.toColorInt
import com.fawrika.app.core.designsystem.teamsicon.Badge3DRenderer
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3D
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3DRegistry

/** عرض شعار النادي ثلاثي الأبعاد مباشرة على Canvas داخل الـ Overlay. */
internal class Badge3DCanvasView(context: Context) : View(context) {
    private var badge3D: TeamBadge3D? = null
    private var fallbackShort: String = "FC"
    private val fallbackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#1E293B".toColorInt()
    }
    private val fallbackStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#8000FF87".toColorInt()
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val fallbackTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    fun setClub(teamShort: String) {
        fallbackShort = teamShort.take(3).ifEmpty { "FC" }
        badge3D = TeamBadge3DRegistry.resolve(null, teamShort)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val b = badge3D
        if (b != null) {
            Badge3DRenderer.draw(canvas, b, 0f, 0f, w, h)
        } else {
            val r = minOf(w, h) / 2f - 2f
            canvas.drawCircle(w / 2f, h / 2f, r, fallbackBgPaint)
            canvas.drawCircle(w / 2f, h / 2f, r, fallbackStrokePaint)
            fallbackTextPaint.textSize = minOf(w, h) * 0.30f
            val fm = fallbackTextPaint.fontMetrics
            canvas.drawText(
                fallbackShort,
                w / 2f,
                h / 2f - (fm.ascent + fm.descent) / 2f,
                fallbackTextPaint
            )
        }
    }
}

/** شريط تقدّم وقت المباراة بتدرّج أخضر نيوني ونقطة مؤشر وردية. */
internal class MatchTimelineBarView(context: Context) : View(context) {
    private var progress: Float = 0f
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#2EFFFFFF".toColorInt()
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = OVERLAY_FPL_PINK
    }
    private val dotGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#55E90052".toColorInt()
    }
    private val trackRect = RectF()
    private val fillRect = RectF()

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val barH = h * 0.38f
        val cy = h / 2f
        val pad = h * 0.45f
        val trackStart = pad
        val trackEnd = (w - pad).coerceAtLeast(trackStart)
        val radius = barH / 2f

        trackRect.set(trackStart, cy - radius, trackEnd, cy + radius)
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val fillEnd = trackStart + (trackEnd - trackStart) * progress
        if (fillEnd > trackStart) {
            fillPaint.shader = LinearGradient(
                trackStart, 0f, fillEnd, 0f,
                OVERLAY_NEON_GREEN, "#00E676".toColorInt(),
                Shader.TileMode.CLAMP
            )
            fillRect.set(trackStart, cy - radius, fillEnd, cy + radius)
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        }

        if (progress > 0f) {
            canvas.drawCircle(fillEnd, cy, h * 0.42f, dotGlowPaint)
            canvas.drawCircle(fillEnd, cy, h * 0.28f, dotPaint)
        }
    }
}
