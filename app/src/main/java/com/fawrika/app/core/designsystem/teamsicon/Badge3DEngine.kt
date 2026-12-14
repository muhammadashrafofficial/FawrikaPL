package com.fawrika.app.core.designsystem.teamsicon

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.graphics.PathParser
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * شكل الإطار الخارجي لشعار النادي ثلاثي الأبعاد (على شبكة 96×96).
 */
enum class Badge3DShape(
    val outerPathData: String,
    val innerPathData: String,
    val glossPathData: String
) {
    SHIELD(
        outerPathData = "M13,13 Q48,5 83,13 L83,52 C83,74 65,86 48,92 C31,86 13,74 13,52 Z",
        innerPathData = "M17.5,16.8 Q48,9.8 78.5,16.8 L78.5,51.5 C78.5,70.8 62.8,81.8 48,87.2 C33.2,81.8 17.5,70.8 17.5,51.5 Z",
        glossPathData = "M17.5,16.8 Q48,9.8 78.5,16.8 L78.5,31 C60,39 36,44 17.5,53 Z"
    ),
    SHIELD_FLAT_TOP(
        outerPathData = "M13,12 L83,12 L83,52 C83,74 65,86 48,92 C31,86 13,74 13,52 Z",
        innerPathData = "M17.5,16.2 L78.5,16.2 L78.5,51.5 C78.5,70.8 62.8,81.8 48,87.2 C33.2,81.8 17.5,70.8 17.5,51.5 Z",
        glossPathData = "M17.5,16.2 L78.5,16.2 L78.5,30 C60,38 36,43 17.5,52 Z"
    ),
    CIRCLE(
        outerPathData = "M48,48 m-43,0 a43,43 0 1,0 86,0 a43,43 0 1,0 -86,0",
        innerPathData = "M48,48 m-38.5,0 a38.5,38.5 0 1,0 77,0 a38.5,38.5 0 1,0 -77,0",
        glossPathData = "M10,32 C22,12 72,8 86,28 C66,37 36,44 12,56 Z"
    ),
    HEXAGON(
        outerPathData = "M28,11 L68,11 L88,48 L68,85 L28,85 L8,48 Z",
        innerPathData = "M31.5,16.5 L64.5,16.5 L81.5,48 L64.5,79.5 L31.5,79.5 L14.5,48 Z",
        glossPathData = "M31.5,16.5 L64.5,16.5 L78,40 C58,42 36,47 16,52 L14.5,48 Z"
    )
}

/**
 * طبقة رسم داخلية للشعار (خلفية أو رمز بارز ثلاثي الأبعاد).
 */
data class BadgeLayer3D(
    val pathData: String,
    val fillColor: Int? = null,
    val strokeColor: Int? = null,
    val strokeWidth: Float = 0f,
    val roundCap: Boolean = true,
    val embossed: Boolean = false,
    val metallic: Boolean = false
)

/**
 * تعريف كامل لشعار نادٍ ثلاثي الأبعاد.
 */
data class TeamBadge3D(
    val id: String,
    val teamShort: String,
    val shape: Badge3DShape,
    val rimColor: Int,
    val baseColor: Int,
    val backgroundLayers: List<BadgeLayer3D> = emptyList(),
    val emblemLayers: List<BadgeLayer3D> = emptyList()
)

object Badge3DRenderer {

    private val pathCache = ConcurrentHashMap<String, Path>()

    private fun cachedPath(pathData: String): Path =
        pathCache.getOrPut(pathData) { PathParser.createPathFromPathData(pathData) }

    fun draw(
        canvas: Canvas,
        badge: TeamBadge3D,
        left: Float,
        top: Float,
        width: Float,
        height: Float
    ) {
        if (width <= 0f || height <= 0f) return
        val size = minOf(width, height)
        val dx = left + (width - size) / 2f
        val dy = top + (height - size) / 2f
        val scale = size / 96f

        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)

        val outerPath = cachedPath(badge.shape.outerPathData)
        val innerPath = cachedPath(badge.shape.innerPathData)
        val glossPath = cachedPath(badge.shape.glossPathData)

        // 1. ظل أرضي ناعم ثلاثي الأبعاد خلف الشعار
        drawDropShadow(canvas, outerPath)

        // 2. الإطار المعدني ثلاثي الأبعاد (Beveled Rim)
        drawBeveledRim(canvas, outerPath, badge.rimColor)

        // 3. جسم الشعار المقوّس + الأنماط الخلفية داخل القناع
        canvas.save()
        canvas.clipPath(innerPath)

        // خلفية مقوّسة بإضاءة دائرية (3D Dome Base)
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                36f,
                28f,
                72f,
                intArrayOf(
                    lightenColor(badge.baseColor, 0.22f),
                    badge.baseColor,
                    darkenColor(badge.baseColor, 0.30f)
                ),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 96f, 96f, basePaint)

        // طبقات الخلفية (خطوط، أشرطة، حلقات)
        badge.backgroundLayers.forEach { layer ->
            drawLayer(canvas, layer, withEmbossShadow = false)
        }

        // طبقة التظليل المقوّس فوق الخلفية لإعطاء عمق مجسّم موحّد
        val domeShadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                38f,
                30f,
                64f,
                intArrayOf(0x1EFFFFFF, 0x00000000, 0x42000000),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 96f, 96f, domeShadePaint)

        // حفر داخلي خفيف حول حافة الإطار (Inner Bezel Groove)
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = 0x55000000
        }
        canvas.drawPath(innerPath, groovePaint)

        // 4. الرمز البارز ثلاثي الأبعاد (Emblem with Cast Shadow + 3D Gradient)
        badge.emblemLayers.forEach { layer ->
            drawLayer(canvas, layer, withEmbossShadow = layer.embossed)
        }

        // 5. لمعة الزجاج/المينا المقوّسة (3D Specular Gloss Dome)
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                22f,
                10f,
                56f,
                54f,
                intArrayOf(0x4AFFFFFF, 0x16FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(glossPath, glossPaint)

        // انعكاس حافة سفلية خفيف (Rim Bounce Light)
        val bottomBouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            shader = LinearGradient(
                20f,
                64f,
                76f,
                92f,
                intArrayOf(0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(innerPath, bottomBouncePaint)

        canvas.restore()

        // 6. لمعة رفيعة على الحافة العلوية اليسرى للإطار الخارجي
        val rimHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
            shader = LinearGradient(
                10f,
                8f,
                68f,
                66f,
                intArrayOf(0x88FFFFFF.toInt(), 0x22FFFFFF, 0x00000000),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(outerPath, rimHighlightPaint)

        canvas.restore()
    }

    private fun drawDropShadow(canvas: Canvas, outerPath: Path) {
        val shadowPaintOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24000000 }
        val shadowPaintInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3D000000 }

        canvas.save()
        canvas.translate(0.8f, 3.6f)
        canvas.drawPath(outerPath, shadowPaintOuter)
        canvas.restore()

        canvas.save()
        canvas.translate(0.4f, 2.0f)
        canvas.drawPath(outerPath, shadowPaintInner)
        canvas.restore()
    }

    private fun drawBeveledRim(canvas: Canvas, outerPath: Path, rimColor: Int) {
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                12f,
                8f,
                84f,
                88f,
                intArrayOf(
                    lightenColor(rimColor, 0.48f),
                    rimColor,
                    darkenColor(rimColor, 0.14f),
                    lightenColor(rimColor, 0.22f),
                    darkenColor(rimColor, 0.46f)
                ),
                floatArrayOf(0f, 0.28f, 0.55f, 0.74f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(outerPath, rimPaint)
    }

    private fun drawLayer(
        canvas: Canvas,
        layer: BadgeLayer3D,
        withEmbossShadow: Boolean
    ) {
        val path = cachedPath(layer.pathData)

        // ظل مسقط أسفل العنصر البارز ليظهر مجسّماً فوق الدرع
        if (withEmbossShadow) {
            canvas.save()
            canvas.translate(1.3f, 2.1f)
            if (layer.fillColor != null) {
                val shadowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x5C000000 }
                canvas.drawPath(path, shadowFill)
            }
            if (layer.strokeColor != null && layer.strokeWidth > 0f) {
                val shadowStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = layer.strokeWidth
                    strokeCap = if (layer.roundCap) Paint.Cap.ROUND else Paint.Cap.BUTT
                    strokeJoin = if (layer.roundCap) Paint.Join.ROUND else Paint.Join.MITER
                    color = 0x5C000000
                }
                canvas.drawPath(path, shadowStroke)
            }
            canvas.restore()
        }

        if (layer.fillColor != null) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                if (layer.embossed || layer.metallic) {
                    val hiBoost = if (layer.metallic) 0.42f else 0.24f
                    val loDrop = if (layer.metallic) 0.34f else 0.22f
                    shader = LinearGradient(
                        24f,
                        18f,
                        72f,
                        78f,
                        intArrayOf(
                            lightenColor(layer.fillColor, hiBoost),
                            layer.fillColor,
                            darkenColor(layer.fillColor, loDrop)
                        ),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    color = layer.fillColor
                }
            }
            canvas.drawPath(path, fillPaint)

            // إضاءة حافة خفيفة للعناصر البارزة
            if (layer.embossed && Color.alpha(layer.fillColor) > 200) {
                val edgeHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.7f
                    shader = LinearGradient(
                        24f,
                        18f,
                        72f,
                        78f,
                        intArrayOf(0x55FFFFFF, 0x00FFFFFF, 0x33000000),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawPath(path, edgeHighlight)
            }
        }

        if (layer.strokeColor != null && layer.strokeWidth > 0f) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = layer.strokeWidth
                strokeCap = if (layer.roundCap) Paint.Cap.ROUND else Paint.Cap.BUTT
                strokeJoin = if (layer.roundCap) Paint.Join.ROUND else Paint.Join.MITER
                if (layer.embossed || layer.metallic) {
                    shader = LinearGradient(
                        22f,
                        18f,
                        74f,
                        76f,
                        intArrayOf(
                            lightenColor(layer.strokeColor, 0.32f),
                            layer.strokeColor,
                            darkenColor(layer.strokeColor, 0.28f)
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    color = layer.strokeColor
                }
            }
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun lightenColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) + (255 - Color.red(color)) * factor).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * factor).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * factor).roundToInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * (1f - factor)).roundToInt().coerceIn(0, 255)
        val g = (Color.green(color) * (1f - factor)).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(color) * (1f - factor)).roundToInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }
}

@Composable
fun TeamBadge3DView(
    badge: TeamBadge3D,
    modifier: Modifier = Modifier
) {
    val stableBadge = remember(badge.id) { badge }
    ComposeCanvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            Badge3DRenderer.draw(
                canvas = canvas.nativeCanvas,
                badge = stableBadge,
                left = 0f,
                top = 0f,
                width = size.width,
                height = size.height
            )
        }
    }
}
