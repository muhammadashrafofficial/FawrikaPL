package com.fawrika.app.core.designsystem

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3DRegistry
import com.fawrika.app.core.designsystem.teamsicon.TeamBadge3DView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private val badgeBitmapCache = ConcurrentHashMap<Int, ImageBitmap?>()

internal enum class CrestPattern {
    SOLID,
    HALVES,
    STRIPES,
    DIAGONAL_SASH,
    TOP_BAND
}

internal data class ClubCrestSpec(
    val primary: Color,
    val secondary: Color,
    val rimColor: Color = Color(0xFFE2E8F0),
    val pattern: CrestPattern = CrestPattern.SOLID
)

internal fun resolveClubCrestSpec(teamCode: Int?, teamShort: String): ClubCrestSpec = when (teamCode) {
    3 -> ClubCrestSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.HALVES)       // ARS
    7 -> ClubCrestSpec(Color(0xFF670E36), Color(0xFF95BFE5), Color(0xFF95BFE5), CrestPattern.HALVES)       // AVL
    91 -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFF111111), Color(0xFFD4AF37), CrestPattern.STRIPES)     // BOU
    94 -> ClubCrestSpec(Color(0xFFE30613), Color(0xFFFFFFFF), Color(0xFF111111), CrestPattern.STRIPES)     // BRE
    36 -> ClubCrestSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), Color(0xFFFFCD00), CrestPattern.STRIPES)     // BHA
    90 -> ClubCrestSpec(Color(0xFF6C1D45), Color(0xFF99D6EA), Color(0xFFF5D061), CrestPattern.HALVES)      // BUR
    8 -> ClubCrestSpec(Color(0xFF034694), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.TOP_BAND)     // CHE
    31 -> ClubCrestSpec(Color(0xFF1B458F), Color(0xFFC4122E), Color(0xFFFFFFFF), CrestPattern.HALVES)      // CRY
    11 -> ClubCrestSpec(Color(0xFF003399), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)    // EVE
    54 -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFFCC0000), CrestPattern.HALVES)      // FUL
    14 -> ClubCrestSpec(Color(0xFFC8102E), Color(0xFF00B2A9), Color(0xFFD4AF37), CrestPattern.SOLID)       // LIV
    43 -> ClubCrestSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), Color(0xFFD4AF37), CrestPattern.DIAGONAL_SASH) // MCI
    1 -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFFFBE122), Color(0xFF111111), CrestPattern.TOP_BAND)     // MUN
    4 -> ClubCrestSpec(Color(0xFF111111), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)      // NEW
    17 -> ClubCrestSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.SOLID)       // NFO
    6 -> ClubCrestSpec(Color(0xFF132257), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)     // TOT
    56, 111 -> ClubCrestSpec(Color(0xFFEB172B), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)// SUN
    2 -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), Color(0xFF1D428A), CrestPattern.DIAGONAL_SASH)// LEE
    40 -> ClubCrestSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)    // IPS
    21 -> ClubCrestSpec(Color(0xFF7A263A), Color(0xFF1BB1E7), Color(0xFFF5D061), CrestPattern.TOP_BAND)    // WHU
    39 -> ClubCrestSpec(Color(0xFFFDB913), Color(0xFF111111), Color(0xFF111111), CrestPattern.SOLID)       // WOL
    96 -> ClubCrestSpec(Color(0xFF77BBFF), Color(0xFF1B365D), Color(0xFFFFFFFF), CrestPattern.STRIPES)     // COV
    88 -> ClubCrestSpec(Color(0xFFF59E0B), Color(0xFF111111), Color(0xFF111111), CrestPattern.STRIPES)     // HUL
    else -> when (teamShort.uppercase()) {
        "ARS" -> ClubCrestSpec(Color(0xFFEF0107), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.HALVES)
        "AVL" -> ClubCrestSpec(Color(0xFF670E36), Color(0xFF95BFE5), Color(0xFF95BFE5), CrestPattern.HALVES)
        "BOU" -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFF111111), Color(0xFFD4AF37), CrestPattern.STRIPES)
        "BRE" -> ClubCrestSpec(Color(0xFFE30613), Color(0xFFFFFFFF), Color(0xFF111111), CrestPattern.STRIPES)
        "BHA" -> ClubCrestSpec(Color(0xFF0057B8), Color(0xFFFFFFFF), Color(0xFFFFCD00), CrestPattern.STRIPES)
        "BUR" -> ClubCrestSpec(Color(0xFF6C1D45), Color(0xFF99D6EA), Color(0xFFF5D061), CrestPattern.HALVES)
        "CHE" -> ClubCrestSpec(Color(0xFF034694), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.TOP_BAND)
        "CRY" -> ClubCrestSpec(Color(0xFF1B458F), Color(0xFFC4122E), Color(0xFFFFFFFF), CrestPattern.HALVES)
        "EVE" -> ClubCrestSpec(Color(0xFF003399), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
        "FUL" -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFFCC0000), CrestPattern.HALVES)
        "LIV" -> ClubCrestSpec(Color(0xFFC8102E), Color(0xFF00B2A9), Color(0xFFD4AF37), CrestPattern.SOLID)
        "MCI" -> ClubCrestSpec(Color(0xFF6CABDD), Color(0xFF1C2C5B), Color(0xFFD4AF37), CrestPattern.DIAGONAL_SASH)
        "MUN" -> ClubCrestSpec(Color(0xFFDA291C), Color(0xFFFBE122), Color(0xFF111111), CrestPattern.TOP_BAND)
        "NEW" -> ClubCrestSpec(Color(0xFF111111), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)
        "NFO" -> ClubCrestSpec(Color(0xFFDD0000), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.SOLID)
        "TOT" -> ClubCrestSpec(Color(0xFF132257), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
        "SUN" -> ClubCrestSpec(Color(0xFFEB172B), Color(0xFFFFFFFF), Color(0xFFD4AF37), CrestPattern.STRIPES)
        "LEE" -> ClubCrestSpec(Color(0xFFFFFFFF), Color(0xFFFFCD00), Color(0xFF1D428A), CrestPattern.DIAGONAL_SASH)
        "IPS" -> ClubCrestSpec(Color(0xFF0044A9), Color(0xFFFFFFFF), Color(0xFFFFFFFF), CrestPattern.TOP_BAND)
        "WHU" -> ClubCrestSpec(Color(0xFF7A263A), Color(0xFF1BB1E7), Color(0xFFF5D061), CrestPattern.TOP_BAND)
        "WOL" -> ClubCrestSpec(Color(0xFFFDB913), Color(0xFF111111), Color(0xFF111111), CrestPattern.SOLID)
        "COV" -> ClubCrestSpec(Color(0xFF77BBFF), Color(0xFF1B365D), Color(0xFFFFFFFF), CrestPattern.STRIPES)
        "HUL", "HULL" -> ClubCrestSpec(Color(0xFFF59E0B), Color(0xFF111111), Color(0xFF111111), CrestPattern.STRIPES)
        else -> ClubCrestSpec(FplPurple, FplGreen, FplCyan, CrestPattern.DIAGONAL_SASH)
    }
}

@Composable
fun SafeVectorClubBadge(
    teamCode: Int?,
    teamShort: String,
    modifier: Modifier = Modifier
) {
    val badge3D = remember(teamCode, teamShort) {
        TeamBadge3DRegistry.resolve(teamCode, teamShort)
    }
    if (badge3D != null) {
        TeamBadge3DView(
            badge = badge3D,
            modifier = modifier
        )
        return
    }

    val spec = remember(teamCode, teamShort) { resolveClubCrestSpec(teamCode, teamShort) }
    val codeLabel = remember(teamShort) { teamShort.trim().uppercase().take(3).ifEmpty { "FC" } }
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.06f

        // مسار الدرع متوافق مع جميع إصدارات Compose و Layoutlib
        val shieldPath = Path().apply {
            moveTo(pad, h * 0.14f)
            quadraticTo(w * 0.5f, pad * 0.4f, w - pad, h * 0.14f)
            lineTo(w - pad, h * 0.54f)
            cubicTo(
                w - pad, h * 0.78f,
                w * 0.68f, h * 0.90f,
                w * 0.5f, h - pad
            )
            cubicTo(
                w * 0.32f, h * 0.90f,
                pad, h * 0.78f,
                pad, h * 0.54f
            )
            close()
        }

        clipPath(shieldPath) {
            drawRect(color = spec.primary)

            when (spec.pattern) {
                CrestPattern.SOLID -> Unit

                CrestPattern.HALVES -> {
                    drawRect(
                        color = spec.secondary,
                        topLeft = Offset(w * 0.5f, 0f),
                        size = Size(w * 0.5f, h)
                    )
                }

                CrestPattern.STRIPES -> {
                    val stripeCount = 5
                    val sw = w / stripeCount
                    for (i in 0 until stripeCount) {
                        if (i % 2 == 1) {
                            drawRect(
                                color = spec.secondary,
                                topLeft = Offset(i * sw, 0f),
                                size = Size(sw, h)
                            )
                        }
                    }
                }

                CrestPattern.DIAGONAL_SASH -> {
                    val sash = Path().apply {
                        moveTo(0f, h * 0.75f)
                        lineTo(w * 0.75f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h * 0.25f)
                        lineTo(w * 0.25f, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(sash, color = spec.secondary)
                }

                CrestPattern.TOP_BAND -> {
                    drawRect(
                        color = spec.secondary,
                        topLeft = Offset(0f, 0f),
                        size = Size(w, h * 0.32f)
                    )
                }
            }

            val bandTop = h * 0.36f
            val bandHeight = h * 0.30f
            drawRect(
                color = Color(0xFF0B0F19).copy(alpha = 0.84f),
                topLeft = Offset(0f, bandTop),
                size = Size(w, bandHeight)
            )
            drawLine(
                color = spec.rimColor.copy(alpha = 0.75f),
                start = Offset(0f, bandTop),
                end = Offset(w, bandTop),
                strokeWidth = (h * 0.022f).coerceAtLeast(1f)
            )
            drawLine(
                color = spec.rimColor.copy(alpha = 0.75f),
                start = Offset(0f, bandTop + bandHeight),
                end = Offset(w, bandTop + bandHeight),
                strokeWidth = (h * 0.022f).coerceAtLeast(1f)
            )
        }

        drawPath(
            path = shieldPath,
            color = spec.rimColor,
            style = Stroke(width = (w * 0.065f).coerceAtLeast(1.5f))
        )

        val fontSizeSp = (w.toDp().value * 0.24f).coerceIn(7f, 22f).sp
        val measured = textMeasurer.measure(
            text = codeLabel,
            style = TextStyle(
                color = Color.White,
                fontSize = fontSizeSp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                x = (w - measured.size.width) / 2f,
                y = (h * 0.51f) - (measured.size.height / 2f)
            )
        )
    }
}

@Composable
fun TeamBadgeIcon(
    teamCode: Int?,
    teamShort: String,
    modifier: Modifier = Modifier
) {
    if (USE_SAFE_MODE || teamCode == null || teamCode <= 0) {
        SafeVectorClubBadge(
            teamCode = teamCode,
            teamShort = teamShort,
            modifier = modifier
        )
        return
    }

    var loadedBitmap by remember(teamCode) {
        mutableStateOf(badgeBitmapCache[teamCode])
    }
    var loadFailed by remember(teamCode) { mutableStateOf(false) }

    LaunchedEffect(teamCode) {
        if (loadedBitmap == null && !loadFailed) {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    val url = URL("https://resources.premierleague.com/premierleague/badges/70/t${teamCode}.png")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                        conn.inputStream.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                badgeBitmapCache[teamCode] = bmp
                loadedBitmap = bmp
            } else {
                loadFailed = true
            }
        }
    }

    val currentBmp = loadedBitmap
    if (currentBmp != null) {
        Image(
            bitmap = currentBmp,
            contentDescription = "$teamShort Badge",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        SafeVectorClubBadge(
            teamCode = teamCode,
            teamShort = teamShort,
            modifier = modifier
        )
    }
}

@Preview(
    name = "All Club Badges Preview",
    showBackground = true,
    backgroundColor = 0xFF0A0A0A,
    widthDp = 380,
    heightDp = 640
)
@Composable
private fun AllClubBadgesPreview() {
    val clubs = listOf(
        3 to "ARS",
        7 to "AVL",
        91 to "BOU",
        94 to "BRE",
        36 to "BHA",
        90 to "BUR",
        8 to "CHE",
        31 to "CRY",
        11 to "EVE",
        54 to "FUL",
        40 to "IPS",
        2 to "LEE",
        14 to "LIV",
        43 to "MCI",
        1 to "MUN",
        4 to "NEW",
        17 to "NFO",
        56 to "SUN",
        6 to "TOT",
        21 to "WHU",
        39 to "WOL",
        96 to "COV",
        88 to "HUL"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "معاينة دروع الأندية (Safe Mode Canvas)",
            color = FplGreen,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )

        clubs.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                rowItems.forEach { (code, shortName) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SafeVectorClubBadge(
                            teamCode = code,
                            teamShort = shortName,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = shortName,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
