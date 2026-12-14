package com.fawrika.app.features.home.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.LocalAppLanguage
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import kotlinx.coroutines.launch

@Composable
fun AnalyzeScreen(
    state: AnalyzeUiState,
    onBack: () -> Unit,
    onPlayerClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tabs = remember { AnalyzeTab.entries }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val borderSubtle = FplText.copy(alpha = 0.14f)
    val textMuted = FplText.copy(alpha = 0.65f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FplDarkBg)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FplSurface)
                    .border(1.dp, borderSubtle, RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                    tint = Color.White
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "تحليل الفريق" else "Analyze",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "GW${state.currentGw} • ${state.teamName}",
                    color = textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = { scope.launch { SharePosterHelper.shareState(context, state, isArabic) } },
                colors = ButtonDefaults.buttonColors(
                    containerColor = FplGreen,
                    contentColor = Color(0xFF052113)
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "مشاركة GW${state.currentGw}" else "Share GW${state.currentGw}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .border(1.dp, borderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) FplGreen else Color.Transparent)
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.localizedTitle(isArabic),
                        color = if (isSelected) Color(0xFF052113) else textMuted,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Pager Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.dp + navBarBottom
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tabs[page]) {
                    AnalyzeTab.OVERVIEW -> {
                        item { SquadHealthCard(state, compact = true, isArabic = isArabic, onPlayerClick = onPlayerClick) }
                        item { SeasonRankCard(state, compact = true, isArabic = isArabic) }
                        item {
                            ShareSummaryBanner(
                                state = state,
                                isArabic = isArabic,
                                onOpenShareCard = {
                                    scope.launch { pagerState.animateScrollToPage(AnalyzeTab.SHARE_CARD.ordinal) }
                                }
                            )
                        }
                    }

                    AnalyzeTab.HEALTH -> {
                        item { SquadHealthCard(state, compact = false, isArabic = isArabic, onPlayerClick = onPlayerClick) }
                    }

                    AnalyzeTab.RANK_HISTORY -> {
                        item { SeasonRankCard(state, compact = false, isArabic = isArabic) }
                        item {
                            Text(
                                text = if (isArabic) "الجولات السابقة" else "RECENT GAMEWEEKS",
                                color = textMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(state.rankHistory.reversed(), key = { it.gw }) { gw ->
                            RecentGwRow(gw = gw, isArabic = isArabic)
                        }
                    }

                    AnalyzeTab.SHARE_CARD -> {
                        item { ShareCardTabContent(state = state, isArabic = isArabic) }
                    }
                }
            }
        }
    }
}