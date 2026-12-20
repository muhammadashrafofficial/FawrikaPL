package com.fawrika.app.core.designsystem.teamsicon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import com.fawrika.app.R
import kotlin.math.roundToInt

enum class KitPattern3D {
    SOLID,
    RAGLAN_SLEEVES,
    STRIPES,
    SHOULDER_ACCENT,
    SASH
}

data class TeamKit3DSpec(
    val id: String,
    val primary: Int,
    val secondary: Int,
    val collar: Int,
    val cuff: Int,
    val trim: Int,
    val pattern: KitPattern3D,
    val isGoalkeeper: Boolean = false
)

object TeamKit3DRegistry {

    private val defaultSpec = TeamKit3DSpec(
        id = "default",
        primary = 0xFF24293F.toInt(),
        secondary = 0xFF059669.toInt(),
        collar = 0xFF059669.toInt(),
        cuff = 0xFF059669.toInt(),
        trim = 0xFFFFFFFF.toInt(),
        pattern = KitPattern3D.SOLID
    )

    private val ars = TeamKit3DSpec("ars", 0xFFEF0107.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFEF0107.toInt(), 0xFFD4AF37.toInt(), KitPattern3D.RAGLAN_SLEEVES)
    private val avl = TeamKit3DSpec("avl", 0xFF670E36.toInt(), 0xFF95BFE5.toInt(), 0xFF95BFE5.toInt(), 0xFF670E36.toInt(), 0xFFFEE505.toInt(), KitPattern3D.RAGLAN_SLEEVES)
    private val bou = TeamKit3DSpec("bou", 0xFFDA291C.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFFD4AF37.toInt(), 0xFFD4AF37.toInt(), KitPattern3D.STRIPES)
    private val bre = TeamKit3DSpec("bre", 0xFFE30613.toInt(), 0xFFFFFFFF.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), KitPattern3D.STRIPES)
    private val bha = TeamKit3DSpec("bha", 0xFF0057B8.toInt(), 0xFFFFFFFF.toInt(), 0xFF0057B8.toInt(), 0xFFFFCD00.toInt(), 0xFFFFCD00.toInt(), KitPattern3D.STRIPES)
    private val bur = TeamKit3DSpec("bur", 0xFF6C1D45.toInt(), 0xFF99D6EA.toInt(), 0xFF99D6EA.toInt(), 0xFF6C1D45.toInt(), 0xFFF5D061.toInt(), KitPattern3D.RAGLAN_SLEEVES)
    private val che = TeamKit3DSpec("che", 0xFF034694.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFD4AF37.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val cry = TeamKit3DSpec("cry", 0xFF1B458F.toInt(), 0xFFC4122E.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFF5D061.toInt(), KitPattern3D.STRIPES)
    private val eve = TeamKit3DSpec("eve", 0xFF003399.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFF5D061.toInt(), KitPattern3D.SOLID)
    private val ful = TeamKit3DSpec("ful", 0xFFF8FAFC.toInt(), 0xFF171717.toInt(), 0xFF171717.toInt(), 0xFFCC0000.toInt(), 0xFFCC0000.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val ips = TeamKit3DSpec("ips", 0xFF0044A9.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFDC2626.toInt(), KitPattern3D.RAGLAN_SLEEVES)
    private val lee = TeamKit3DSpec("lee", 0xFFF8FAFC.toInt(), 0xFF1D428A.toInt(), 0xFF1D428A.toInt(), 0xFFFFCD00.toInt(), 0xFFFFCD00.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val liv = TeamKit3DSpec("liv", 0xFFC8102E.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFF5D061.toInt(), KitPattern3D.SOLID)
    private val mci = TeamKit3DSpec("mci", 0xFF6CABDD.toInt(), 0xFF1C2C5B.toInt(), 0xFFFFFFFF.toInt(), 0xFF1C2C5B.toInt(), 0xFFFFFFFF.toInt(), KitPattern3D.SASH)
    private val mun = TeamKit3DSpec("mun", 0xFFDA291C.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFFFBE122.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val newc = TeamKit3DSpec("new", 0xFF141414.toInt(), 0xFFFFFFFF.toInt(), 0xFF141414.toInt(), 0xFFD4AF37.toInt(), 0xFFD4AF37.toInt(), KitPattern3D.STRIPES)
    private val nfo = TeamKit3DSpec("nfo", 0xFFDD0000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), KitPattern3D.SOLID)
    private val sun = TeamKit3DSpec("sun", 0xFFEB172B.toInt(), 0xFFFFFFFF.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFFD4AF37.toInt(), KitPattern3D.STRIPES)
    private val tot = TeamKit3DSpec("tot", 0xFFF8FAFC.toInt(), 0xFF132257.toInt(), 0xFF132257.toInt(), 0xFF132257.toInt(), 0xFF132257.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val whu = TeamKit3DSpec("whu", 0xFF7A263A.toInt(), 0xFF1BB1E7.toInt(), 0xFF1BB1E7.toInt(), 0xFF1BB1E7.toInt(), 0xFFF5D061.toInt(), KitPattern3D.RAGLAN_SLEEVES)
    private val wol = TeamKit3DSpec("wol", 0xFFFDB913.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), KitPattern3D.SHOULDER_ACCENT)
    private val cov = TeamKit3DSpec("cov", 0xFF77BBFF.toInt(), 0xFF1B365D.toInt(), 0xFF1B365D.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), KitPattern3D.STRIPES)
    private val hul = TeamKit3DSpec("hul", 0xFFF59E0B.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), 0xFF141414.toInt(), KitPattern3D.STRIPES)

    fun resolve(
        teamCode: Int?,
        teamShort: String,
        isGoalkeeper: Boolean
    ): TeamKit3DSpec {
        val short = teamShort.trim().uppercase()
        if (isGoalkeeper) {
            return when {
                short in setOf("ARS", "LIV", "BHA", "BRE", "IPS") || teamCode in setOf(3, 14, 36, 94, 40) ->
                    TeamKit3DSpec("gk_emerald", 0xFF10B981.toInt(), 0xFF064E3B.toInt(), 0xFF064E3B.toInt(), 0xFF064E3B.toInt(), 0xFFA7F3D0.toInt(), KitPattern3D.SASH, true)

                short in setOf("MCI", "CHE", "EVE", "LEI", "LEE") || teamCode in setOf(43, 8, 11, 13, 2) ->
                    TeamKit3DSpec("gk_orange", 0xFFF97316.toInt(), 0xFF7C2D12.toInt(), 0xFF7C2D12.toInt(), 0xFF7C2D12.toInt(), 0xFFFED7AA.toInt(), KitPattern3D.SASH, true)

                short in setOf("NEW", "MUN", "NFO", "WHU", "COV", "SOU") || teamCode in setOf(4, 1, 17, 21, 96, 20) ->
                    TeamKit3DSpec("gk_yellow", 0xFFFACC15.toInt(), 0xFF713F12.toInt(), 0xFF713F12.toInt(), 0xFF713F12.toInt(), 0xFFFEF08A.toInt(), KitPattern3D.SASH, true)

                short in setOf("TOT", "AVL", "CRY", "BUR", "WOL") || teamCode in setOf(6, 7, 31, 90, 39) ->
                    TeamKit3DSpec("gk_sky", 0xFF0EA5E9.toInt(), 0xFF0C4A6E.toInt(), 0xFF0C4A6E.toInt(), 0xFF0C4A6E.toInt(), 0xFFBAE6FD.toInt(), KitPattern3D.SASH, true)

                else ->
                    TeamKit3DSpec("gk_purple", 0xFFA855F7.toInt(), 0xFF4C1D95.toInt(), 0xFF4C1D95.toInt(), 0xFF4C1D95.toInt(), 0xFFE9D5FF.toInt(), KitPattern3D.SASH, true)
            }
        }

        when (short) {
            "ARS" -> return ars
            "AVL" -> return avl
            "BOU" -> return bou
            "BRE" -> return bre
            "BHA" -> return bha
            "BUR" -> return bur
            "CHE" -> return che
            "CRY" -> return cry
            "EVE" -> return eve
            "FUL" -> return ful
            "IPS" -> return ips
            "LEE" -> return lee
            "LIV" -> return liv
            "MCI" -> return mci
            "MUN" -> return mun
            "NEW" -> return newc
            "NFO" -> return nfo
            "SUN" -> return sun
            "TOT" -> return tot
            "WHU" -> return whu
            "WOL" -> return wol
            "COV" -> return cov
            "HUL", "HULL" -> return hul
        }

        return when (teamCode) {
            3 -> ars
            7 -> avl
            91 -> bou
            94 -> bre
            36 -> bha
            90 -> bur
            8 -> che
            31 -> cry
            11 -> eve
            54 -> ful
            40 -> ips
            2 -> lee
            14 -> liv
            43 -> mci
            1 -> mun
            4 -> newc
            17 -> nfo
            56, 111 -> sun
            6 -> tot
            21 -> whu
            39 -> wol
            96 -> cov
            88 -> hul
            else -> defaultSpec
        }
    }
}

private const val DKIT_DEFAULT_W = 284f
private const val DKIT_DEFAULT_H = 353f

// قص الهوامش الشفافة في dkit.png + تعريض رياضي متوازن للأكتاف والصدر (Option 2)
private const val DKIT_CROP_LEFT = 0.125f
private const val DKIT_CROP_TOP = 0.098f
private const val DKIT_CROP_W = 0.750f
private const val DKIT_CROP_H = 0.735f
private const val DKIT_FIT_SCALE_X = 1.14f
private const val DKIT_FIT_SCALE_Y = 0.98f
private const val DKIT_SLOT_FILL = 0.96f

private data class KitLayoutBounds(
    val visLeft: Float,
    val visTop: Float,
    val visW: Float,
    val visH: Float,
    val fullLeft: Float,
    val fullTop: Float,
    val fullW: Float,
    val fullH: Float
)

private fun computeKitLayoutBounds(
    slotW: Float,
    slotH: Float,
    srcW: Float,
    srcH: Float
): KitLayoutBounds {
    val croppedAspect = ((srcW * DKIT_CROP_W) * DKIT_FIT_SCALE_X) /
        ((srcH * DKIT_CROP_H) * DKIT_FIT_SCALE_Y)

    val visW: Float
    val visH: Float
    if (slotW / slotH > croppedAspect) {
        visH = slotH * DKIT_SLOT_FILL
        visW = visH * croppedAspect
    } else {
        visW = slotW * DKIT_SLOT_FILL
        visH = visW / croppedAspect
    }
    val visLeft = (slotW - visW) / 2f
    val visTop = (slotH - visH) / 2f

    val fullW = visW / DKIT_CROP_W
    val fullH = visH / DKIT_CROP_H
    val fullLeft = visLeft - fullW * DKIT_CROP_LEFT
    val fullTop = visTop - fullH * DKIT_CROP_TOP

    return KitLayoutBounds(
        visLeft = visLeft,
        visTop = visTop,
        visW = visW,
        visH = visH,
        fullLeft = fullLeft,
        fullTop = fullTop,
        fullW = fullW,
        fullH = fullH
    )
}

/**
 * عرض التيشيرت ثلاثي الأبعاد باستخدام خامة dkit.png الأصلية مع أنماط النادي
 * وتطعيم الياقة والأكمام وشعار النادي الـ 3D على الصدر بأبعاد رياضية متوازنة.
 */
@Composable
fun TeamKit3DView(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    val spec = remember(teamCode, teamShort, isGoalkeeper) {
        TeamKit3DRegistry.resolve(teamCode, teamShort, isGoalkeeper)
    }
    val clubBadge = remember(teamCode, teamShort) {
        TeamBadge3DRegistry.resolve(teamCode, teamShort)
    }
    val dkitImage = ImageBitmap.imageResource(id = R.drawable.dkit)

    ComposeCanvas(
        modifier = modifier.graphicsLayer(
            compositingStrategy = CompositingStrategy.Offscreen
        )
    ) {
        if (size.width <= 0f || size.height <= 0f) return@ComposeCanvas

        val srcW = dkitImage.width.takeIf { it > 0 }?.toFloat() ?: DKIT_DEFAULT_W
        val srcH = dkitImage.height.takeIf { it > 0 }?.toFloat() ?: DKIT_DEFAULT_H
        val bounds = computeKitLayoutBounds(size.width, size.height, srcW, srcH)

        val dstX = bounds.visLeft.roundToInt()
        val dstY = bounds.visTop.roundToInt()
        val dstW = bounds.visW.roundToInt().coerceAtLeast(1)
        val dstH = bounds.visH.roundToInt().coerceAtLeast(1)

        // 1 & 2. رسم طبقة الألوان مقصوصة داخل المساحة الفعلية ثم دمجها مع الجزء المقصوص من dkit.png
        clipRect(
            left = dstX.toFloat(),
            top = dstY.toFloat(),
            right = (dstX + dstW).toFloat(),
            bottom = (dstY + dstH).toFloat()
        ) {
            drawKitPatternCompose(spec, bounds.fullLeft, bounds.fullTop, bounds.fullW, bounds.fullH)

            drawImage(
                image = dkitImage,
                srcOffset = IntOffset(
                    (srcW * DKIT_CROP_LEFT).roundToInt(),
                    (srcH * DKIT_CROP_TOP).roundToInt()
                ),
                srcSize = IntSize(
                    (srcW * DKIT_CROP_W).roundToInt().coerceAtLeast(1),
                    (srcH * DKIT_CROP_H).roundToInt().coerceAtLeast(1)
                ),
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(dstW, dstH),
                blendMode = BlendMode.Modulate
            )
        }

        // 3. شعار النادي الـ 3D مصغّراً على الصدر الأيسر بنسبة 1:1 بدون أي مطّ
        if (clubBadge != null) {
            val badgeSize = bounds.fullW * 0.16f
            val bx = bounds.fullLeft + bounds.fullW * 0.535f
            val by = bounds.fullTop + bounds.fullH * 0.255f
            drawIntoCanvas { canvas ->
                Badge3DRenderer.draw(
                    canvas = canvas.nativeCanvas,
                    badge = clubBadge,
                    left = bx,
                    top = by,
                    width = badgeSize,
                    height = badgeSize
                )
            }
        } else if (spec.isGoalkeeper) {
            val radius = bounds.fullW * 0.058f
            val cx = bounds.fullLeft + bounds.fullW * 0.615f
            val cy = bounds.fullTop + bounds.fullH * 0.34f
            drawCircle(
                color = Color(0x44000000),
                radius = radius,
                center = Offset(cx + 1.5f, cy + 1.5f)
            )
            drawCircle(
                color = Color(spec.trim),
                radius = radius,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawKitPatternCompose(
    spec: TeamKit3DSpec,
    left: Float,
    top: Float,
    w: Float,
    h: Float
) {
    val primary = Color(spec.primary)
    val secondary = Color(spec.secondary)
    val collarColor = Color(spec.collar)
    val cuffColor = Color(spec.cuff)

    drawRect(color = primary, topLeft = Offset(left, top), size = Size(w, h))

    when (spec.pattern) {
        KitPattern3D.SOLID -> Unit

        KitPattern3D.RAGLAN_SLEEVES -> {
            val leftSleeve = Path().apply {
                moveTo(left, top)
                lineTo(left + w * 0.37f, top)
                quadraticTo(left + w * 0.33f, top + h * 0.25f, left + w * 0.30f, top + h * 0.44f)
                lineTo(left + w * 0.29f, top + h)
                lineTo(left, top + h)
                close()
            }
            val rightSleeve = Path().apply {
                moveTo(left + w, top)
                lineTo(left + w * 0.64f, top)
                quadraticTo(left + w * 0.68f, top + h * 0.25f, left + w * 0.71f, top + h * 0.44f)
                lineTo(left + w * 0.72f, top + h)
                lineTo(left + w, top + h)
                close()
            }
            drawPath(leftSleeve, color = secondary)
            drawPath(rightSleeve, color = secondary)
        }

        KitPattern3D.STRIPES -> {
            val tx = left + w * 0.295f
            val tw = w * 0.415f
            val count = 5
            val sw = tw / count
            for (i in 0 until count) {
                if (i % 2 == 1) {
                    drawRect(
                        color = secondary,
                        topLeft = Offset(tx + i * sw, top),
                        size = Size(sw, h)
                    )
                }
            }
        }

        KitPattern3D.SHOULDER_ACCENT -> {
            val lShoulder = Path().apply {
                moveTo(left + w * 0.40f, top + h * 0.11f)
                lineTo(left + w * 0.22f, top + h * 0.19f)
                lineTo(left + w * 0.22f, top + h * 0.235f)
                lineTo(left + w * 0.39f, top + h * 0.155f)
                close()
            }
            val rShoulder = Path().apply {
                moveTo(left + w * 0.61f, top + h * 0.11f)
                lineTo(left + w * 0.79f, top + h * 0.19f)
                lineTo(left + w * 0.79f, top + h * 0.235f)
                lineTo(left + w * 0.62f, top + h * 0.155f)
                close()
            }
            drawPath(lShoulder, color = secondary)
            drawPath(rShoulder, color = secondary)
            drawRect(
                color = secondary,
                topLeft = Offset(left + w * 0.29f, top + h * 0.44f),
                size = Size(w * 0.045f, h * 0.40f)
            )
            drawRect(
                color = secondary,
                topLeft = Offset(left + w * 0.675f, top + h * 0.44f),
                size = Size(w * 0.045f, h * 0.40f)
            )
        }

        KitPattern3D.SASH -> {
            val sashColor = secondary.copy(alpha = if (spec.isGoalkeeper) 0.40f else 0.23f)
            val sash = Path().apply {
                moveTo(left + w * 0.28f, top + h * 0.20f)
                lineTo(left + w * 0.42f, top + h * 0.12f)
                lineTo(left + w * 0.73f, top + h * 0.78f)
                lineTo(left + w * 0.59f, top + h * 0.85f)
                close()
            }
            drawPath(sash, color = sashColor)
            if (spec.isGoalkeeper) {
                val chevron = Path().apply {
                    moveTo(left + w * 0.29f, top + h * 0.36f)
                    lineTo(left + w * 0.505f, top + h * 0.47f)
                    lineTo(left + w * 0.72f, top + h * 0.36f)
                    lineTo(left + w * 0.72f, top + h * 0.42f)
                    lineTo(left + w * 0.505f, top + h * 0.53f)
                    lineTo(left + w * 0.29f, top + h * 0.42f)
                    close()
                }
                drawPath(chevron, color = sashColor)
            }
        }
    }

    // أطراف الأكمام (Wrist Cuffs)
    drawRect(
        color = cuffColor,
        topLeft = Offset(left + w * 0.12f, top + h * 0.735f),
        size = Size(w * 0.12f, h * 0.08f)
    )
    drawRect(
        color = cuffColor,
        topLeft = Offset(left + w * 0.76f, top + h * 0.745f),
        size = Size(w * 0.12f, h * 0.08f)
    )

    // تطعيم ياقة الـ V
    val collar = Path().apply {
        moveTo(left + w * 0.405f, top + h * 0.112f)
        quadraticTo(left + w * 0.455f, top + h * 0.185f, left + w * 0.505f, top + h * 0.206f)
        quadraticTo(left + w * 0.555f, top + h * 0.185f, left + w * 0.605f, top + h * 0.112f)
    }
    drawPath(
        path = collar,
        color = collarColor,
        style = Stroke(
            width = (w * 0.032f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * مولّد Bitmap مطابق تماماً لـ TeamKit3DView لاستخدامه في كروت المشاركة (مثل TeamAnalysisImageShare).
 */
object TeamKit3DRenderer {

    fun renderBitmap(
        context: Context,
        teamCode: Int?,
        teamShort: String,
        isGoalkeeper: Boolean,
        width: Int,
        height: Int
    ): Bitmap? {
        if (width <= 0 || height <= 0) return null
        val dkitDrawable = ContextCompat.getDrawable(context, R.drawable.dkit)?.mutate() ?: return null
        val spec = TeamKit3DRegistry.resolve(teamCode, teamShort, isGoalkeeper)
        val clubBadge = TeamBadge3DRegistry.resolve(teamCode, teamShort)

        val dkitBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val patternBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        try {
            val intrinsicW = dkitDrawable.intrinsicWidth.takeIf { it > 0 }?.toFloat() ?: DKIT_DEFAULT_W
            val intrinsicH = dkitDrawable.intrinsicHeight.takeIf { it > 0 }?.toFloat() ?: DKIT_DEFAULT_H
            val bounds = computeKitLayoutBounds(width.toFloat(), height.toFloat(), intrinsicW, intrinsicH)

            // 1. رسم dkit.png بالأبعاد الرياضية المقصوصة (Option 2)
            val dkitCanvas = Canvas(dkitBitmap)
            dkitCanvas.clipRect(
                bounds.visLeft,
                bounds.visTop,
                bounds.visLeft + bounds.visW,
                bounds.visTop + bounds.visH
            )
            dkitDrawable.setBounds(
                bounds.fullLeft.roundToInt(),
                bounds.fullTop.roundToInt(),
                (bounds.fullLeft + bounds.fullW).roundToInt(),
                (bounds.fullTop + bounds.fullH).roundToInt()
            )
            dkitDrawable.draw(dkitCanvas)

            // 2. رسم طبقة الألوان والأنماط بنفس إحداثيات TeamKit3DView
            val patCanvas = Canvas(patternBitmap)
            patCanvas.clipRect(
                bounds.visLeft,
                bounds.visTop,
                bounds.visLeft + bounds.visW,
                bounds.visTop + bounds.visH
            )
            drawKitPatternAndroid(patCanvas, spec, bounds.fullLeft, bounds.fullTop, bounds.fullW, bounds.fullH)

            // 3. دمج Multiply دقيق بين خامة dkit وطبقة الألوان
            val count = width * height
            val dkitPx = IntArray(count)
            val patPx = IntArray(count)
            val outPx = IntArray(count)
            dkitBitmap.getPixels(dkitPx, 0, width, 0, 0, width, height)
            patternBitmap.getPixels(patPx, 0, width, 0, 0, width, height)

            for (i in 0 until count) {
                val base = dkitPx[i]
                val a = (base ushr 24) and 0xFF
                if (a == 0) continue
                val pat = patPx[i]
                val r = (((base ushr 16) and 0xFF) * ((pat ushr 16) and 0xFF)) / 255
                val g = (((base ushr 8) and 0xFF) * ((pat ushr 8) and 0xFF)) / 255
                val b = ((base and 0xFF) * (pat and 0xFF)) / 255
                outPx[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
            outBitmap.setPixels(outPx, 0, width, 0, 0, width, height)

            // 4. رسم شعار النادي الـ 3D على الصدر الأيسر بنسبة 1:1 بدون مطّ
            val outCanvas = Canvas(outBitmap)
            if (clubBadge != null) {
                val badgeSize = bounds.fullW * 0.16f
                Badge3DRenderer.draw(
                    canvas = outCanvas,
                    badge = clubBadge,
                    left = bounds.fullLeft + bounds.fullW * 0.535f,
                    top = bounds.fullTop + bounds.fullH * 0.255f,
                    width = badgeSize,
                    height = badgeSize
                )
            } else if (spec.isGoalkeeper) {
                val radius = bounds.fullW * 0.058f
                val cx = bounds.fullLeft + bounds.fullW * 0.615f
                val cy = bounds.fullTop + bounds.fullH * 0.34f
                outCanvas.drawCircle(cx + 1.5f, cy + 1.5f, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44000000 })
                outCanvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.trim })
            }
            return outBitmap
        } finally {
            dkitBitmap.recycle()
            patternBitmap.recycle()
        }
    }

    private fun drawKitPatternAndroid(
        c: Canvas,
        spec: TeamKit3DSpec,
        left: Float,
        top: Float,
        w: Float,
        h: Float
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        fillPaint.color = spec.primary
        c.drawRect(left, top, left + w, top + h, fillPaint)

        when (spec.pattern) {
            KitPattern3D.SOLID -> Unit

            KitPattern3D.RAGLAN_SLEEVES -> {
                fillPaint.color = spec.secondary
                val leftSleeve = AndroidPath().apply {
                    moveTo(left, top)
                    lineTo(left + w * 0.37f, top)
                    quadTo(left + w * 0.33f, top + h * 0.25f, left + w * 0.30f, top + h * 0.44f)
                    lineTo(left + w * 0.29f, top + h)
                    lineTo(left, top + h)
                    close()
                }
                val rightSleeve = AndroidPath().apply {
                    moveTo(left + w, top)
                    lineTo(left + w * 0.64f, top)
                    quadTo(left + w * 0.68f, top + h * 0.25f, left + w * 0.71f, top + h * 0.44f)
                    lineTo(left + w * 0.72f, top + h)
                    lineTo(left + w, top + h)
                    close()
                }
                c.drawPath(leftSleeve, fillPaint)
                c.drawPath(rightSleeve, fillPaint)
            }

            KitPattern3D.STRIPES -> {
                fillPaint.color = spec.secondary
                val tx = left + w * 0.295f
                val tw = w * 0.415f
                val count = 5
                val sw = tw / count
                for (i in 0 until count) {
                    if (i % 2 == 1) {
                        c.drawRect(tx + i * sw, top, tx + (i + 1) * sw, top + h, fillPaint)
                    }
                }
            }

            KitPattern3D.SHOULDER_ACCENT -> {
                fillPaint.color = spec.secondary
                val lShoulder = AndroidPath().apply {
                    moveTo(left + w * 0.40f, top + h * 0.11f)
                    lineTo(left + w * 0.22f, top + h * 0.19f)
                    lineTo(left + w * 0.22f, top + h * 0.235f)
                    lineTo(left + w * 0.39f, top + h * 0.155f)
                    close()
                }
                val rShoulder = AndroidPath().apply {
                    moveTo(left + w * 0.61f, top + h * 0.11f)
                    lineTo(left + w * 0.79f, top + h * 0.19f)
                    lineTo(left + w * 0.79f, top + h * 0.235f)
                    lineTo(left + w * 0.62f, top + h * 0.155f)
                    close()
                }
                c.drawPath(lShoulder, fillPaint)
                c.drawPath(rShoulder, fillPaint)
                c.drawRect(left + w * 0.29f, top + h * 0.44f, left + w * 0.335f, top + h * 0.84f, fillPaint)
                c.drawRect(left + w * 0.675f, top + h * 0.44f, left + w * 0.72f, top + h * 0.84f, fillPaint)
            }

            KitPattern3D.SASH -> {
                val alpha = if (spec.isGoalkeeper) 0x66 else 0x3B
                fillPaint.color = AndroidColor.argb(
                    alpha,
                    AndroidColor.red(spec.secondary),
                    AndroidColor.green(spec.secondary),
                    AndroidColor.blue(spec.secondary)
                )
                val sash = AndroidPath().apply {
                    moveTo(left + w * 0.28f, top + h * 0.20f)
                    lineTo(left + w * 0.42f, top + h * 0.12f)
                    lineTo(left + w * 0.73f, top + h * 0.78f)
                    lineTo(left + w * 0.59f, top + h * 0.85f)
                    close()
                }
                c.drawPath(sash, fillPaint)
                if (spec.isGoalkeeper) {
                    val chevron = AndroidPath().apply {
                        moveTo(left + w * 0.29f, top + h * 0.36f)
                        lineTo(left + w * 0.505f, top + h * 0.47f)
                        lineTo(left + w * 0.72f, top + h * 0.36f)
                        lineTo(left + w * 0.72f, top + h * 0.42f)
                        lineTo(left + w * 0.505f, top + h * 0.53f)
                        lineTo(left + w * 0.29f, top + h * 0.42f)
                        close()
                    }
                    c.drawPath(chevron, fillPaint)
                }
            }
        }

        // أطراف الأكمام
        fillPaint.color = spec.cuff
        c.drawRect(left + w * 0.12f, top + h * 0.735f, left + w * 0.24f, top + h * 0.815f, fillPaint)
        c.drawRect(left + w * 0.76f, top + h * 0.745f, left + w * 0.88f, top + h * 0.825f, fillPaint)

        // تطعيم ياقة الـ V
        val collarPath = AndroidPath().apply {
            moveTo(left + w * 0.405f, top + h * 0.112f)
            quadTo(left + w * 0.455f, top + h * 0.185f, left + w * 0.505f, top + h * 0.206f)
            quadTo(left + w * 0.555f, top + h * 0.185f, left + w * 0.605f, top + h * 0.112f)
        }
        val collarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = spec.collar
            strokeWidth = (w * 0.032f).coerceAtLeast(1.2f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        c.drawPath(collarPath, collarPaint)
    }
}
