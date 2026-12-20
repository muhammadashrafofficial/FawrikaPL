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

/**
 * مؤثر احتفال الهدف (الاقتراح 3): هالة ذهبية-خضراء، شرارات ضوئية،
 * وشارات نقاط وكرات طائرة للأعلى فوق الفقاعة العائمة بدون قصّ.
 */
internal class GoalCelebrationFxView(
    context: Context,
    private val badgeLabel: String = "GOAL!",
    private val pointsLabel: String? = null,
    private val onFinished: () -> Unit = {}
) : View(context) {

    private val goldColor = "#F59E0B".toColorInt()
    private val emeraldColor = "#059669".toColorInt()
    private val brightEmerald = "#10B981".toColorInt()

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldColor
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = emeraldColor
        style = Paint.Style.FILL
    }
    private val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#66FFFFFF".toColorInt()
        style = Paint.Style.STROKE
    }
    private val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldColor
        style = Paint.Style.FILL
    }
    private val pillRect = RectF()

    private var progress: Float = 0f
    private var animator: android.animation.ValueAnimator? = null

    private val density = context.resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private data class FloatingChip(
        val text: String,
        val startDelay: Float,
        val xOffsetStartDp: Float,
        val xOffsetEndDp: Float,
        val isPill: Boolean
    )

    private val chips: List<FloatingChip> = buildList {
        if (!pointsLabel.isNullOrBlank()) {
            add(FloatingChip(pointsLabel, 0.02f, -26f, -44f, isPill = true))
            add(FloatingChip("⚽", 0.08f, 16f, 28f, isPill = false))
            add(FloatingChip(badgeLabel, 0.16f, 24f, 38f, isPill = true))
            add(FloatingChip("✨", 0.22f, -14f, -18f, isPill = false))
        } else {
            add(FloatingChip(badgeLabel, 0.02f, -16f, -26f, isPill = true))
            add(FloatingChip("⚽", 0.10f, 20f, 30f, isPill = false))
            add(FloatingChip("✨", 0.20f, -6f, -10f, isPill = false))
        }
    }

    fun start() {
        animator?.cancel()
        animator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1750L
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { anim ->
                progress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    onFinished()
                }
            })
            start()
        }
    }

    fun cancelFx() {
        animator?.cancel()
        animator = null
    }

    override fun onDetachedFromWindow() {
        cancelFx()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cx = w / 2f
        val cy = h * 0.68f

        // 1. الهالة الذهبية-الخضراء
        val haloT = (progress / 0.65f).coerceIn(0f, 1f)
        if (haloT < 1f) {
            val haloAlpha = ((1f - haloT) * (1f - haloT) * 145f).toInt().coerceIn(0, 255)
            val haloRadius = dp(32f) + haloT * dp(54f)
            haloPaint.shader = android.graphics.RadialGradient(
                cx, cy, haloRadius,
                intArrayOf(
                    Color.argb(haloAlpha, 245, 158, 11),
                    Color.argb((haloAlpha * 0.55f).toInt(), 5, 150, 105),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, haloRadius, haloPaint)
        }

        // 2. شرارات ضوئية ذهبية شعاعية
        val rayT = (progress / 0.52f).coerceIn(0f, 1f)
        if (rayT < 1f) {
            val rayAlpha = ((1f - rayT) * 230f).toInt().coerceIn(0, 255)
            rayPaint.alpha = rayAlpha
            rayPaint.strokeWidth = dp(2.4f) * (1f - rayT * 0.45f)
            val innerR = dp(28f) + rayT * dp(32f)
            val outerR = innerR + dp(12f) + (1f - rayT) * dp(6f)
            for (i in 0 until 12) {
                val angle = Math.toRadians(i * 30.0)
                val cosA = Math.cos(angle).toFloat()
                val sinA = Math.sin(angle).toFloat()
                canvas.drawLine(
                    cx + cosA * innerR,
                    cy + sinA * innerR,
                    cx + cosA * outerR,
                    cy + sinA * outerR,
                    rayPaint
                )
            }
        }

        // 3. شارات النقاط والكرات الطائرة لأعلى
        pillTextPaint.textSize = dp(11f)
        pillStrokePaint.strokeWidth = dp(1f)
        for (chip in chips) {
            val localT = ((progress - chip.startDelay) / 0.72f).coerceIn(0f, 1f)
            if (localT <= 0f || localT >= 1f) continue

            val easeOut = 1f - (1f - localT) * (1f - localT)
            val alpha = when {
                localT < 0.16f -> (localT / 0.16f)
                localT > 0.72f -> (1f - localT) / 0.28f
                else -> 1f
            }.coerceIn(0f, 1f)

            val x = cx + dp(chip.xOffsetStartDp + (chip.xOffsetEndDp - chip.xOffsetStartDp) * easeOut)
            val y = cy - dp(22f) - easeOut * dp(96f)
            val alphaInt = (alpha * 255f).toInt().coerceIn(0, 255)

            if (chip.isPill) {
                val tw = pillTextPaint.measureText(chip.text)
                val pw = tw + dp(16f)
                val ph = dp(22f)
                pillRect.set(x - pw / 2f, y - ph / 2f, x + pw / 2f, y + ph / 2f)
                pillBgPaint.color = if (chip.text.contains("PTS", ignoreCase = true)) emeraldColor else brightEmerald
                pillBgPaint.alpha = alphaInt
                pillStrokePaint.alpha = (alpha * 110f).toInt().coerceIn(0, 255)
                pillTextPaint.alpha = alphaInt
                val rad = ph / 2f
                canvas.drawRoundRect(pillRect, rad, rad, pillBgPaint)
                canvas.drawRoundRect(pillRect, rad, rad, pillStrokePaint)
                val fm = pillTextPaint.fontMetrics
                canvas.drawText(chip.text, x, y - (fm.ascent + fm.descent) / 2f, pillTextPaint)
            } else {
                pillTextPaint.textSize = dp(15f)
                pillTextPaint.alpha = alphaInt
                sparklePaint.alpha = (alpha * 90f).toInt().coerceIn(0, 255)
                canvas.drawCircle(x, y, dp(10f), sparklePaint)
                val fm = pillTextPaint.fontMetrics
                canvas.drawText(chip.text, x, y - (fm.ascent + fm.descent) / 2f, pillTextPaint)
                pillTextPaint.textSize = dp(11f)
            }
        }
    }
}
