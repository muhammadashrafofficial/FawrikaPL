package com.example.fawrikapl.features.home.analysis

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.toArgb
import com.example.fawrikapl.R
import com.example.fawrikapl.core.designsystem.USE_SAFE_MODE
import com.example.fawrikapl.core.designsystem.KitPattern
import com.example.fawrikapl.core.designsystem.resolveClubKitSpec
import com.example.fawrikapl.ui.theme.*
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Compact local summary, not a screenshot of the full analysis cards. No uploads. */
object TeamAnalysisImageShare {
    data class Cell(
        val label: String,
        val player: String,
        val value: String,
        val option: Boolean,
        val tie: String?,
        val teamCode: Int? = null,
        val teamShort: String = "?",
        val isGoalkeeper: Boolean = false
    )

    data class Summary(
        val title: String,
        val teamName: String?,
        val meta: String,
        val rows: List<List<Cell>>,
        val note: String,
        val arabic: Boolean
    )

    @Suppress("DEPRECATION")
    private fun layout(
        text: String,
        width: Int,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        return StaticLayout(text, paint, width, Layout.Alignment.ALIGN_NORMAL, 1.08f, 0f, false)
    }

    private fun draw(canvas: Canvas, text: StaticLayout, x: Float, y: Float) {
        canvas.save(); canvas.translate(x, y); text.draw(canvas); canvas.restore()
    }

    suspend fun share(context: Context, summary: Summary, chooserTitle: String) {
        // Snapshot the app palette before changing dispatcher, so one export has one theme.
        val bg = FplDarkBg.toArgb()
        val surface = FplSurface.toArgb()
        val green = FplGreen.toArgb()
        val cyan = FplCyan.toArgb()
        val white = FplText.toArgb()
        val gray = FplText.copy(alpha = .68f).toArgb()
        val safeMode = USE_SAFE_MODE
        val specs = summary.rows.flatten()
            .map { c -> resolveClubKitSpec(c.teamCode, c.teamShort, c.isGoalkeeper) }
        val send = withContext(Dispatchers.IO) {
            val width = 1080
            val pad = 48
            val gap = 64
            val cellWidth = (width - 2 * pad - gap) / 2
            val kitWidth = 112
            val kitHeight = 126
            val textWidth = cellWidth - 40 - kitWidth - 16
            val headers = listOfNotNull(
                layout(summary.title, width - 2 * pad, 38f, green, true),
                summary.teamName?.let { layout(it, width - 2 * pad, 30f, white, true) },
                layout(summary.meta, width - 2 * pad, 25f, gray)
            )
            val cells = summary.rows.map { row ->
                row.map { c ->
                    listOf(
                        layout(c.label, textWidth, 26f, if (c.option) cyan else green, true),
                        layout(c.player, textWidth, 32f, white, true),
                        layout(c.value, textWidth, 29f, if (c.option) cyan else white, true)
                    ) +
                            listOfNotNull(c.tie?.let { layout(it, textWidth, 23f, gray) })
                }
            }
            val heights = cells.map { row ->
                maxOf(
                    kitHeight + 36,
                    row.maxOfOrNull { lines -> lines.sumOf { it.height } + lines.size * 12 + 28 }
                        ?: 0)
            }
            val officialCache = mutableMapOf<Pair<Int, Boolean>, Bitmap?>()
            val kits = summary.rows.mapIndexed { ri, row ->
                row.mapIndexed { ci, c ->
                    if (c.teamCode == null && c.teamShort == "?") null else {
                        val spec = specs[summary.rows.take(ri).sumOf { it.size } + ci]
                        if (!safeMode && (c.teamCode
                                ?: 0) > 0
                        ) officialCache.getOrPut(c.teamCode!! to c.isGoalkeeper) {
                            officialKit(
                                c.teamCode,
                                c.isGoalkeeper
                            )
                        }
                            ?: safeKit(
                                context,
                                spec.primary.toArgb(),
                                spec.secondary.toArgb(),
                                spec.pattern,
                                kitWidth,
                                kitHeight
                            )
                        else safeKit(
                            context,
                            spec.primary.toArgb(),
                            spec.secondary.toArgb(),
                            spec.pattern,
                            kitWidth,
                            kitHeight
                        )
                    }
                }
            }
            val note = layout(summary.note, width - 2 * pad, 24f, gray)
            val height =
                pad * 2 + headers.sumOf { it.height + 16 } + heights.sum() + heights.size * 20 + note.height + 20
            require(height in 1..5000)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap); canvas.drawColor(bg)
                var y = pad.toFloat()
                headers.forEach { draw(canvas, it, pad.toFloat(), y); y += it.height + 16 }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                cells.forEachIndexed { rowIndex, row ->
                    val h = heights[rowIndex].toFloat()
                    row.forEachIndexed { col, lines ->
                        val visualCol = if (summary.arabic) 1 - col else col
                        val x = (pad + visualCol * (cellWidth + gap)).toFloat()
                        paint.color = surface
                        canvas.drawRoundRect(
                            android.graphics.RectF(x, y, x + cellWidth, y + h),
                            20f,
                            20f,
                            paint
                        )
                        val kitOnLeft = summary.arabic
                        val textX = x + 20 + if (kitOnLeft) kitWidth + 16 else 0
                        var lineY = y + 18
                        lines.forEach { draw(canvas, it, textX, lineY); lineY += it.height + 12 }
                        kits[rowIndex][col]?.let { kit ->
                            val left = if (kitOnLeft) x + 20 else x + cellWidth - 20 - kitWidth
                            val scale = minOf(
                                kitWidth.toFloat() / kit.width,
                                kitHeight.toFloat() / kit.height
                            )
                            val dw = kit.width * scale;
                            val dh = kit.height * scale
                            val top = y + (h - dh) / 2
                            paint.color = Color.WHITE
                            canvas.drawBitmap(
                                kit,
                                null,
                                android.graphics.RectF(
                                    left + (kitWidth - dw) / 2,
                                    top,
                                    left + (kitWidth + dw) / 2,
                                    top + dh
                                ),
                                paint
                            )
                        }
                    }
                    if (rowIndex > 0) {
                        paint.color = cyan; paint.strokeWidth = 5f; paint.strokeCap =
                            Paint.Cap.ROUND
                        val center = width / 2f;
                        val cy = y + h / 2
                        val direction = if (summary.arabic) -1 else 1
                        val start = center - 20 * direction;
                        val end = center + 20 * direction
                        canvas.drawLine(start, cy, end, cy, paint)
                        canvas.drawLine(end - 12 * direction, cy - 11, end, cy, paint)
                        canvas.drawLine(end - 12 * direction, cy + 11, end, cy, paint)
                    }
                    y += h + 20
                }
                draw(canvas, note, pad.toFloat(), y + 10)
                val directory = File(context.cacheDir, "shared_pitch").apply { mkdirs() }
                directory.listFiles()
                    ?.filter { it.name.startsWith("team_analysis_") && System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60_000L }
                    ?.forEach { it.delete() }
                val file = File(directory, "team_analysis_${System.currentTimeMillis()}.png")
                file.outputStream()
                    .use { require(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                val uri =
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = android.content.ClipData.newRawUri("Team analysis summary", uri)
                }
            } finally {
                bitmap.recycle(); kits.flatten().filterNotNull().distinct().forEach { it.recycle() }
            }
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    /** Uses the same local dkit drawable and club colour/pattern resolver as SafeVectorKitIcon. */
    private fun safeKit(
        context: Context,
        primary: Int,
        secondary: Int,
        pattern: KitPattern,
        width: Int,
        height: Int
    ): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, R.drawable.dkit)?.mutate() ?: return null
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        // Multiply RGB exactly as the safe Compose kit does, retaining the drawable alpha mask.
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        for (y in 0 until height) for (x in 0 until width) {
            val fraction = x.toFloat() / width
            val tint = when (pattern) {
                KitPattern.SOLID -> primary
                KitPattern.RAGLAN_SLEEVES -> if (fraction < .26f || fraction >= .74f) secondary else primary
                KitPattern.STRIPES -> if (fraction < .24f || fraction >= .76f) primary
                else if ((((fraction - .24f) / .52f * 5).toInt()
                        .coerceIn(0, 4)) % 2 == 0
                ) primary else secondary
            }
            val i = y * width + x;
            val original = pixels[i]
            pixels[i] = Color.argb(
                Color.alpha(original),
                Color.red(original) * Color.red(tint) / 255,
                Color.green(original) * Color.green(tint) / 255,
                Color.blue(original) * Color.blue(tint) / 255
            )
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    /** Same official asset route as TeamKitIcon. Never used while USE_SAFE_MODE is true. */
    private fun officialKit(teamCode: Int, goalkeeper: Boolean): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            val suffix = if (goalkeeper) "_1" else ""
            connection =
                URL("https://fantasy.premierleague.com/dist/img/shirts/standard/shirt_${teamCode}${suffix}-110.png").openConnection() as HttpURLConnection
            connection.connectTimeout = 7000; connection.readTimeout = 7000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) null
            else connection.inputStream.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

}
