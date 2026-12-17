package com.fawrika.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fawrika.app.core.designsystem.teamsicon.TeamKit3DView
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.UpcomingFixtureUi

const val USE_SAFE_MODE = true

@Composable
fun SafeVectorKitIcon(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    TeamKit3DView(
        teamCode = teamCode,
        teamShort = teamShort,
        isGoalkeeper = isGoalkeeper,
        modifier = modifier
    )
}

@Composable
fun TeamKitIcon(
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    if (USE_SAFE_MODE) {
        SafeVectorKitIcon(
            teamCode = teamCode,
            teamShort = teamShort,
            isGoalkeeper = isGoalkeeper,
            modifier = modifier
        )
        return
    }

    val kitUrl = remember(teamCode, isGoalkeeper) {
        if (teamCode != null && teamCode > 0) {
            val gkSuffix = if (isGoalkeeper) "_1" else ""
            "https://fantasy.premierleague.com/dist/img/shirts/standard/shirt_${teamCode}${gkSuffix}-110.png"
        } else null
    }

    if (kitUrl != null) {
        AsyncImage(
            model = kitUrl,
            contentDescription = "$teamShort Kit",
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        SafeVectorKitIcon(
            teamCode = teamCode,
            teamShort = teamShort,
            isGoalkeeper = isGoalkeeper,
            modifier = modifier
        )
    }
}

@Composable
fun PlayerListItem(
    player: PlayerDto,
    teamName: String,
    teamCode: Int? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                TeamKitIcon(
                    teamCode = teamCode ?: player.teamCode.takeIf { it > 0 },
                    teamShort = teamName.take(3).uppercase(),
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = player.name,
                        color = FplText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$teamName • ${player.positionName}",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "£${player.price}m",
                        color = FplCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("الفورمة: ${player.form}", "Form: ${player.form}"),
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplGreen.copy(alpha = 0.15f))
                        .border(1.dp, FplGreen.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("${player.totalPoints} نقطة", "${player.totalPoints} pts"),
                        color = FplGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun MiniStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.6f), fontSize = 11.sp)
        Text(text = value, color = FplText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun StatColumn(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.75f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            color = if (highlight) FplGreen else FplText,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp
        )
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = message, color = FplText, fontSize = 15.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
            ) {
                Text(tr("حاول مجدداً", "Try Again"), color = FplPurple, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FdrFixturesRow(fixtures: List<UpcomingFixtureUi>) {
    if (fixtures.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = tr("المباريات القادمة (FDR)", "Upcoming Fixtures (FDR)"),
            color = FplText.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fixtures.forEach { fix ->
                val bgColor = FdrPalette.bg(fix.difficulty)
                val textColor = FdrPalette.text(fix.difficulty)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor)
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "GW${fix.event}",
                        color = textColor.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${fix.opponentShortName} (${if (fix.isHome) "H" else "A"})",
                        color = textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Preview(
    name = "All Club Kits Preview",
    showBackground = true,
    backgroundColor = 0xFF12071A,
    widthDp = 380,
    heightDp = 620
)
@Composable
private fun AllKitsPreview() {
    val sampleClubs = listOf(
        Triple(3, "ARS", false),
        Triple(7, "AVL", false),
        Triple(91, "BOU", false),
        Triple(94, "BRE", false),
        Triple(36, "BHA", false),
        Triple(90, "BUR", false),
        Triple(8, "CHE", false),
        Triple(31, "CRY", false),
        Triple(11, "EVE", false),
        Triple(54, "FUL", false),
        Triple(40, "IPS", false),
        Triple(2, "LEE", false),
        Triple(14, "LIV", false),
        Triple(43, "MCI", false),
        Triple(1, "MUN", false),
        Triple(4, "NEW", false),
        Triple(17, "NFO", false),
        Triple(56, "SUN", false),
        Triple(6, "TOT", false),
        Triple(21, "WHU", false),
        Triple(39, "WOL", false),
        Triple(96, "COV", false),
        Triple(88, "HUL", false),
        Triple(14, "LIV", true),
        Triple(43, "MCI", true),
        Triple(4, "NEW", true)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "معاينة أطقم الأندية (Compose Canvas)",
            color = FplGreen,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp
        )

        sampleClubs.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                rowItems.forEach { (code, shortName, isGk) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SafeVectorKitIcon(
                            teamCode = code,
                            teamShort = shortName,
                            isGoalkeeper = isGk,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = shortName,
                            color = FplText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
