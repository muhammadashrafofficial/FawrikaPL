// ==========================================
// File: NotificationKitBitmapGenerator.kt
// ==========================================

package com.example.fawrikapl.core.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.example.fawrikapl.R
import com.example.fawrikapl.core.designsystem.KitPattern
import com.example.fawrikapl.core.designsystem.resolveClubKitSpec
import androidx.core.graphics.createBitmap

object NotificationKitBitmapGenerator {

    private val bitmapCache = LruCache<String, Bitmap>(30)

    fun getKitBitmap(
        context: Context,
        teamCode: Int?,
        teamShort: String,
        isGoalkeeper: Boolean,
        sizePx: Int = 128
    ): Bitmap? {
        val cacheKey = "${teamCode}_${teamShort.uppercase()}_${isGoalkeeper}_$sizePx"
        bitmapCache.get(cacheKey)?.let { return it }

        val drawable = ContextCompat.getDrawable(context, R.drawable.dkit) ?: return null
        val spec = resolveClubKitSpec(teamCode, teamShort, isGoalkeeper)

        val baseBitmap = createBitmap(sizePx, sizePx)
        val baseCanvas = Canvas(baseBitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(baseCanvas)

        val resultBitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(resultBitmap)
        canvas.drawBitmap(baseBitmap, 0f, 0f, null)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        }

        val w = sizePx.toFloat()
        val h = sizePx.toFloat()

        when (spec.pattern) {
            KitPattern.SOLID -> {
                paint.color = spec.primary.toArgb()
                canvas.drawRect(0f, 0f, w, h, paint)
            }

            KitPattern.RAGLAN_SLEEVES -> {
                paint.color = spec.secondary.toArgb()
                canvas.drawRect(0f, 0f, w * 0.26f, h, paint)
                canvas.drawRect(w * 0.74f, 0f, w, h, paint)

                paint.color = spec.primary.toArgb()
                canvas.drawRect(w * 0.26f, 0f, w * 0.74f, h, paint)
            }

            KitPattern.STRIPES -> {
                paint.color = spec.primary.toArgb()
                canvas.drawRect(0f, 0f, w * 0.24f, h, paint)
                canvas.drawRect(w * 0.76f, 0f, w, h, paint)

                val torsoLeft = w * 0.24f
                val torsoWidth = w * 0.52f
                val stripeCount = 5
                val stripeWidth = torsoWidth / stripeCount
                for (i in 0 until stripeCount) {
                    paint.color = if (i % 2 == 0) spec.primary.toArgb() else spec.secondary.toArgb()
                    canvas.drawRect(
                        torsoLeft + i * stripeWidth,
                        0f,
                        torsoLeft + (i + 1) * stripeWidth,
                        h,
                        paint
                    )
                }
            }
        }

        baseBitmap.recycle()
        bitmapCache.put(cacheKey, resultBitmap)
        return resultBitmap
    }
}
