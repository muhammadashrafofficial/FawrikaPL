package com.fawrika.app.features.home.analysis

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object SharePosterHelper {

    suspend fun shareState(
        context: Context,
        state: AnalyzeUiState,
        isArabic: Boolean = false,
        targetPackage: String? = null
    ) {
        try {
            val chooser = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val bitmap = renderPosterBitmap(state, isArabic)
                try {
                    buildShareChooserIntent(context, bitmap, isArabic, targetPackage)
                } finally {
                    bitmap.recycle()
                }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                context.startActivity(chooser)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("SharePosterHelper", "Share state failed", e)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (isArabic) "تعذرت المشاركة: ${e.localizedMessage ?: "خطأ غير معروف"}"
                    else "Share failed: ${e.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    suspend fun saveStateToGallery(
        context: Context,
        state: AnalyzeUiState,
        isArabic: Boolean = false
    ) {
        try {
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val bitmap = renderPosterBitmap(state, isArabic)
                try {
                    saveBitmapToGalleryInternal(context, bitmap, "FPL_GW${state.currentGw}")
                } finally {
                    bitmap.recycle()
                }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (saved) {
                        if (isArabic) "تم حفظ الصورة في المعرض" else "Saved to Gallery"
                    } else {
                        if (isArabic) "تعذر حفظ الصورة" else "Save failed"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("SharePosterHelper", "Save poster failed", e)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (isArabic) "تعذر حفظ الصورة: ${e.localizedMessage ?: "خطأ غير معروف"}"
                    else "Save failed: ${e.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun buildShareChooserIntent(
        context: Context,
        bitmap: Bitmap,
        isArabic: Boolean = false,
        targetPackage: String? = null
    ): Intent {
        val postersDir = File(context.cacheDir, "shared_posters").apply { mkdirs() }
        postersDir.listFiles()
            ?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60_000L }
            ?.forEach { it.delete() }

        val file = File(postersDir, "fpl_gw_poster_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            require(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                "Failed to encode poster PNG"
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("FPL Poster", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
        }

        val chooserTitle = if (isArabic) "مشاركة ملخص الجولة" else "Share FPL Poster"
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun saveBitmapToGalleryInternal(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${fileName}_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FawrikaPL")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        val out = context.contentResolver.openOutputStream(uri)
        if (out == null) {
            context.contentResolver.delete(uri, null, null)
            return false
        }
        val compressed = out.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (!compressed) {
            context.contentResolver.delete(uri, null, null)
        }
        return compressed
    }

    private fun renderPosterBitmap(state: AnalyzeUiState, isArabic: Boolean): Bitmap {
        val w = 1080
        val h = 1350
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgDark = Color.parseColor("#0A1417")
        val innerBg = Color.parseColor("#162A31")
        val borderSubtle = Color.parseColor("#243E47")
        val neonGreen = Color.parseColor("#00F07A")
        val neonCyan = Color.parseColor("#00D2FF")
        val amber = Color.parseColor("#FFB020")
        val magenta = Color.parseColor("#FF3B8D")
        val textMuted = Color.parseColor("#8BA3AB")

        canvas.drawColor(bgDark)

        val outerRect = RectF(44f, 44f, w - 44f, h - 44f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 44f, 0f, h - 44f,
                Color.parseColor("#12242B"),
                Color.parseColor("#0B161A"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(outerRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = neonGreen
        }
        canvas.drawRoundRect(outerRect, 48f, 48f, borderPaint)

        // Badge
        val badgeW = 360f
        val badgeH = 64f
        val badgeRect = RectF((w - badgeW) / 2f, 96f, (w + badgeW) / 2f, 96f + badgeH)
        canvas.drawRoundRect(badgeRect, 32f, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = neonGreen })

        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#042012")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeLabel = if (isArabic) "ملخص الجولة ${state.currentGw}" else "GW${state.currentGw} SUMMARY"
        canvas.drawText(badgeLabel, w / 2f, 139f, badgeTextPaint)

        // Team Name
        val teamPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val safeTeamName = TextUtils.ellipsize(state.teamName, teamPaint, w - 160f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(safeTeamName, w / 2f, 232f, teamPaint)

        // Points
        val ptsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            textSize = 168f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${state.gwPoints}", w / 2f, 415f, ptsPaint)

        val ptsUnitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonGreen
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText(if (isArabic) "نقاط الجولة" else "GAMEWEEK POINTS", w / 2f, 468f, ptsUnitPaint)

        // Rank
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (isArabic) "الترتيب العام" else "OVERALL RANK", w / 2f, 545f, labelPaint)

        val numFormat = NumberFormat.getNumberInstance(Locale.US)
        val rankPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 56f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(numFormat.format(state.overallRank), w / 2f, 612f, rankPaint)

        val isUp = state.rankDelta >= 0
        val deltaColor = if (isUp) neonGreen else magenta
        val arrow = if (isUp) "▲ +" else "▼ "
        val deltaPillRect = RectF(w / 2f - 160f, 636f, w / 2f + 160f, 694f)
        canvas.drawRoundRect(
            deltaPillRect,
            20f,
            20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(42, Color.red(deltaColor), Color.green(deltaColor), Color.blue(deltaColor))
            }
        )

        val deltaTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = deltaColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$arrow${numFormat.format(abs(state.rankDelta))}", w / 2f, 675f, deltaTextPaint)

        // Stat Boxes
        val boxTop = 740f
        val boxH = 205f
        val gap = 24f
        val leftBox = RectF(84f, boxTop, (w - gap) / 2f, boxTop + boxH)
        val rightBox = RectF((w + gap) / 2f, boxTop, w - 84f, boxTop + boxH)

        drawStatBox(
            canvas = canvas,
            rect = leftBox,
            bgColor = innerBg,
            strokeColor = borderSubtle,
            accent = neonCyan,
            title = if (isArabic) "★ نجم الجولة" else "★ MVP",
            main = "${state.mvpName} (${state.mvpPoints})",
            sub = state.mvpNote.ifBlank { if (isArabic) "الأعلى نقاطاً" else "Top scorer" }
        )

        drawStatBox(
            canvas = canvas,
            rect = rightBox,
            bgColor = innerBg,
            strokeColor = borderSubtle,
            accent = amber,
            title = if (isArabic) "★ الكابتن" else "★ CAPTAIN",
            main = "${state.captainName} (${state.captainGwPoints})",
            sub = if (isArabic) "عائد شارة القيادة" else "Captaincy return"
        )

        val bottomBox = RectF(84f, boxTop + boxH + 24f, w - 84f, boxTop + boxH + 24f + 175f)
        drawStatBox(
            canvas = canvas,
            rect = bottomBox,
            bgColor = innerBg,
            strokeColor = borderSubtle,
            accent = magenta,
            title = if (isArabic) "الدكة وجاهزية التشكيلة" else "ON BENCH & SQUAD",
            main = if (isArabic) "الدكة: ${state.benchPoints} نقطة  •  الجاهزية: ${state.healthScore}%"
            else "Bench: ${state.benchPoints} pts  •  Health: ${state.healthScore}%",
            sub = if (isArabic) "القيمة: £${"%.1f".format(Locale.US, state.teamValue)}m  •  البنك: £${"%.1f".format(Locale.US, state.inBank)}m"
            else "Team Value: £${"%.1f".format(Locale.US, state.teamValue)}m  •  Bank: £${"%.1f".format(Locale.US, state.inBank)}m"
        )

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("FAWRIKA PL • FANTASY ANALYTICS", w / 2f, h - 88f, footerPaint)

        return bitmap
    }

    private fun drawStatBox(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        strokeColor: Int,
        accent: Int,
        title: String,
        main: String,
        sub: String
    ) {
        canvas.drawRoundRect(rect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        canvas.drawRoundRect(
            rect,
            28f,
            28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = strokeColor
            }
        )

        val maxTextW = rect.width() - 48f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, rect.left + 24f, rect.top + 46f, titlePaint)

        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 31f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            TextUtils.ellipsize(main, mainPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            rect.left + 24f,
            rect.top + 98f,
            mainPaint
        )

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8BA3AB")
            textSize = 24f
        }
        canvas.drawText(
            TextUtils.ellipsize(sub, subPaint, maxTextW, TextUtils.TruncateAt.END).toString(),
            rect.left + 24f,
            rect.top + 144f,
            subPaint
        )
    }
}