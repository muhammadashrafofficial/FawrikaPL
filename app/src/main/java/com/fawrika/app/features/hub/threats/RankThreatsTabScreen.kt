package com.fawrika.app.features.hub.threats

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.FplHomeSkeleton
import com.fawrika.app.core.designsystem.TeamKitIcon
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.localization.tr
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

private const val DEFAULT_FALLBACK_RANK = 1_500_000

private data class MyThreatContext(
    val playerIds: Set<Int> = emptySet(),
    val overallRank: Int = DEFAULT_FALLBACK_RANK
)

// ==============================================
//               (Rank Threats)
// ==============================================
@Composable
fun RankThreatsTabScreen(
    players: List<PlayerDto>,
    teamsMap: Map<Int, TeamDto>,
    managerInfo: ManagerDto?,
    onGoToAccount: () -> Unit,
    onPlayerClick: (PlayerDto) -> Unit,
    managerPicks: List<PickDto> = emptyList()
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(false) }
    var fetchedContext by remember { mutableStateOf<MyThreatContext?>(null) }

    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    val effectiveManagerId = remember(managerInfo) {
        managerInfo?.id?.takeIf { it > 0 } ?: UserPrefs(context).savedManagerId
    }

    val preloadedPlayerIds = remember(managerPicks) {
        managerPicks.map { it.playerId }.toSet()
    }

    LaunchedEffect(effectiveManagerId, preloadedPlayerIds, managerInfo) {
        if (effectiveManagerId == null || effectiveManagerId <= 0) {
            fetchedContext = null
            isLoading = false
            return@LaunchedEffect
        }

        // استخدام التشكيلة المحمّلة مسبقاً دون إعادة طلب الشبكة
        if (preloadedPlayerIds.isNotEmpty()) {
            fetchedContext = null
            isLoading = false
            return@LaunchedEffect
        }

        isLoading = true
        fetchedContext = fetchMyThreatContext(
            managerId = effectiveManagerId,
            knownManagerInfo = managerInfo?.takeIf { it.id == effectiveManagerId }
        )
        isLoading = false
    }

    val myPlayerIds = if (preloadedPlayerIds.isNotEmpty()) {
        preloadedPlayerIds
    } else {
        fetchedContext?.playerIds.orEmpty()
    }

    val myOverallRank = remember(managerInfo, fetchedContext) {
        managerInfo?.overallRank?.takeIf { it > 0 }
            ?: fetchedContext?.overallRank?.takeIf { it > 0 }
            ?: DEFAULT_FALLBACK_RANK
    }

    // تجهيز قائمة التاب الأول (Highest Ownership)
    val highestOwnershipPlayers = remember(players, myPlayerIds) {
        players
            .asSequence()
            .filter { it.id !in myPlayerIds }
            .filter { (it.ownership.toDoubleOrNull() ?: 0.0) >= 12.0 }
            .sortedWith(
                compareByDescending<PlayerDto> { it.ownership.toDoubleOrNull() ?: 0.0 }
                    .thenByDescending { it.gwPoints }
            )
            .take(30)
            .toList()
    }

    // تجهيز قائمة التاب الثاني (Scoring Big This GW)
    val scoringBigPlayers = remember(players, myPlayerIds) {
        players
            .asSequence()
            .filter { it.id !in myPlayerIds }
            .filter { player ->
                val own = player.ownership.toDoubleOrNull() ?: 0.0
                own >= 10.0 && player.gwPoints >= 5
            }
            .sortedWith(
                compareByDescending<PlayerDto> { it.gwPoints }
                    .thenByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }
            )
            .take(30)
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        RankThreatsHeader(
            hasSquadLoaded = myPlayerIds.isNotEmpty(),
            isManagerLinked = effectiveManagerId != null && effectiveManagerId > 0,
            selectedPage = pagerState.targetPage,
            onSelectPage = { page -> coroutineScope.launch { pagerState.animateScrollToPage(page) } },
            onGoToAccount = onGoToAccount
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FplHomeSkeleton()
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 0,
                flingBehavior = com.fawrika.app.core.designsystem.rememberSmoothPagerFlingBehavior(pagerState)
            ) { page ->
                val currentList = if (page == 0) highestOwnershipPlayers else scoringBigPlayers

                if (currentList.isEmpty()) {
                    EmptyState(
                        icon = Icons.Default.Shield,
                        title = tr("لا توجد تهديدات نشطة للترتيب في هذا الفلتر.", "No active rank threats found for this filter.")
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(currentList, key = { _, p -> p.id }) { index, player ->
                            RankThreatPlayerCard(
                                rankIndex = index + 1,
                                player = player,
                                team = teamsMap[player.teamId],
                                userOverallRank = myOverallRank,
                                onClick = { onPlayerClick(player) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankThreatsHeader(
    hasSquadLoaded: Boolean,
    isManagerLinked: Boolean,
    selectedPage: Int,
    onSelectPage: (Int) -> Unit,
    onGoToAccount: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplSurface)
            .border(1.dp, FplPink.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("⚠️ رادار تهديدات الترتيب", "⚠️ Rank Threat Radar"),
                    color = FplPink,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Text(
                    text = if (hasSquadLoaded) {
                        tr(
                            "لاعبون خارج تشكيلتك\nوتأثيرهم المتوقع على ترتيبك",
                            "Players NOT in your squad &\nestimated rank impact"
                        )
                    } else {
                        tr(
                            "أكثر اللاعبين امتلاكاً في الفانتازي\nممن قد يؤثرون على ترتيبك",
                            "Most owned FPL players\ncapable of dropping your rank"
                        )
                    },
                    color = FplText.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }

            if (!isManagerLinked) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplGreen)
                        .clickable { onGoToAccount() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tr("ربط ID", "Link ID"),
                        color = FplPurple,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(FplDarkBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selectedPage == 0) FplPink else Color.Transparent)
                    .clickable { onSelectPage(0) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("الأعلى ملكية", "Highest Ownership"),
                    color = if (selectedPage == 0) Color.White else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selectedPage == 1) FplGreen else Color.Transparent)
                    .clickable { onSelectPage(1) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("متألقون هذه الجولة 🔥", "Scoring Big This GW 🔥"),
                    color = if (selectedPage == 1) FplPurple else FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun RankThreatPlayerCard(
    rankIndex: Int,
    player: PlayerDto,
    team: TeamDto?,
    userOverallRank: Int,
    onClick: () -> Unit
) {
    val ownershipVal = player.ownership.toDoubleOrNull() ?: 0.0
    val isSevereThreat = ownershipVal >= 35.0 || (ownershipVal >= 20.0 && player.gwPoints >= 6)
    val accentColor = when {
        ownershipVal >= 40.0 -> FplPink
        ownershipVal >= 25.0 -> Color(0xFFFF9800)
        else -> FplCyan
    }

    val threatLabel = when {
        ownershipVal >= 40.0 -> tr("خطر شديد", "EXTREME")
        ownershipVal >= 25.0 -> tr("مرتفع", "HIGH")
        else -> tr("متوسط", "MEDIUM")
    }

    val rankPainPoints = (player.gwPoints * ownershipVal) / 100.0
    val placesPerEffectivePoint = remember(userOverallRank) {
        estimatePlacesPerEffectivePoint(userOverallRank)
    }
    val estimatedPlacesLost = (rankPainPoints * placesPerEffectivePoint).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(
                width = 1.dp,
                color = if (isSevereThreat) FplPink.copy(alpha = 0.5f) else FplText.copy(alpha = 0.07f),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(FplDarkBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rankIndex",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                TeamKitIcon(
                    teamCode = (player.teamCode.takeIf { it > 0 } ?: (team?.code ?: 0)).takeIf { it > 0 },
                    teamShort = team?.shortName ?: "FPL",
                    isGoalkeeper = player.position == 1,
                    modifier = Modifier.size(42.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            color = FplText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(accentColor.copy(alpha = 0.18f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = threatLabel,
                                color = accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    val formattedPrice = String.format(Locale.US, "£%.1fm", player.price)
                    Text(
                        text = "${team?.shortName ?: ""} • ${player.positionName} • $formattedPrice • ${tr("فورمة", "Form")} ${player.form}",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { (ownershipVal.toFloat() / 70f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                            color = accentColor,
                            trackColor = FplDarkBg
                        )
                        Text(
                            text = tr("ملكية ${player.ownership}%", "${player.ownership}% Owned"),
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplDarkBg)
                    .border(
                        1.dp,
                        if (player.gwPoints >= 6) FplPink.copy(alpha = 0.5f) else FplText.copy(alpha = 0.08f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr("${player.gwPoints} نقطة", "${player.gwPoints} PTS"),
                    color = if (player.gwPoints >= 6) FplPink else FplGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = tr(
                        "خسارة: -${String.format(Locale.US, "%.1f", rankPainPoints)} ن",
                        "Loss: -${String.format(Locale.US, "%.1f", rankPainPoints)} P"
                    ),
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (estimatedPlacesLost > 0) FplPink.copy(alpha = 0.16f)
                            else FplText.copy(alpha = 0.06f)
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (estimatedPlacesLost > 0) {
                            "▼ -${formatRankPlaces(estimatedPlacesLost)}"
                        } else {
                            tr("0 مراكز", "0 ranks")
                        },
                        color = if (estimatedPlacesLost > 0) FplPink else FplText.copy(alpha = 0.5f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * استيفاء خطي متصل لعدد المراكز المتأثرة بكل نقطة صافية لتجنب القفزات الحادة عند الحدود.
 */
private fun estimatePlacesPerEffectivePoint(overallRank: Int): Double {
    val rank = overallRank.coerceAtLeast(1).toDouble()
    return when {
        rank <= 10_000.0 -> lerp(400.0, 1_800.0, (rank - 1.0) / 9_999.0)
        rank <= 50_000.0 -> lerp(1_800.0, 5_500.0, (rank - 10_000.0) / 40_000.0)
        rank <= 250_000.0 -> lerp(5_500.0, 18_000.0, (rank - 50_000.0) / 200_000.0)
        rank <= 1_000_000.0 -> lerp(18_000.0, 45_000.0, (rank - 250_000.0) / 750_000.0)
        rank <= 3_000_000.0 -> lerp(45_000.0, 75_000.0, (rank - 1_000_000.0) / 2_000_000.0)
        else -> 75_000.0
    }
}

private fun lerp(start: Double, stop: Double, fraction: Double): Double =
    start + (stop - start) * fraction.coerceIn(0.0, 1.0)

private fun formatRankPlaces(places: Int): String = when {
    places >= 1_000_000 -> String.format(Locale.US, "%.2fM", places / 1_000_000.0)
    places >= 1_000 -> String.format(Locale.US, "%.1fK", places / 1_000.0)
    else -> places.toString()
}

private suspend fun fetchMyThreatContext(
    managerId: Int,
    knownManagerInfo: ManagerDto? = null
): MyThreatContext = try {
    val currentEvent: Int
    val overallRank: Int
    if (knownManagerInfo != null && knownManagerInfo.currentEvent > 0) {
        currentEvent = knownManagerInfo.currentEvent
        overallRank = knownManagerInfo.overallRank.takeIf { it > 0 } ?: DEFAULT_FALLBACK_RANK
    } else {
        val entry = RetrofitClient.api.getManagerEntry(managerId)
        currentEvent = entry.currentEvent.coerceAtLeast(1)
        overallRank = entry.overallRank.takeIf { it > 0 } ?: DEFAULT_FALLBACK_RANK
    }

    val picks = RetrofitClient.api.getManagerPicks(managerId, currentEvent)
    MyThreatContext(
        playerIds = picks.picks?.map { it.element }?.toSet().orEmpty(),
        overallRank = overallRank
    )
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.e("Threats", "failed to load threat context", e)
    MyThreatContext()
}