package com.fawrika.app.core.designsystem

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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

    val codeLabel = remember(teamShort) { teamShort.trim().uppercase().take(3).ifEmpty { "FC" } }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF1E293B))
            .border(1.dp, FplGreen.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = codeLabel,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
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
            text = "معاينة شعارات الأندية (3D Badges)",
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
