package com.fawrika.app.features.hub.leagues

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.EmptyState
import com.fawrika.app.core.designsystem.ErrorView
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplHomeSkeleton
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.LeagueCategory
import com.fawrika.app.core.model.LeagueSortMode
import com.fawrika.app.core.model.LeagueStandingEntryDto
import com.fawrika.app.core.model.LeagueSummaryDto
import com.fawrika.app.core.model.ManagerDto

@Composable
internal fun LeaguesNoManagerCard(
    onGoToAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface),
            border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = tr("لم يتم ربط كود الفريق", "Team ID Not Linked"),
                    color = FplText,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr(
                        "يرجى إدخال كود فريقك (Manager ID) في قسم (حسابي) أولاً لعرض الدوريات المشترك بها وترتيبك فيها.",
                        "Please enter your Manager ID in the Account tab first to view your leagues and standings."
                    ),
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onGoToAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("الذهاب إلى حسابي", "Go to my account"), color = FplPurple, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
internal fun LeagueStandingsDetailView(
    currentLeague: LeagueSummaryDto,
    managerId: Int,
    activeGwId: Int,
    rawStandingsCount: Int,
    displayedStandings: List<LeagueStandingEntryDto>,
    filteredStandings: List<LeagueStandingEntryDto>,
    sortMode: LeagueSortMode,
    selectedMonth: FplMonthPhase,
    searchQuery: String,
    isLoadingStandings: Boolean,
    standingsError: String?,
    standingsComplete: Boolean,
    hasFailedPages: Boolean,
    isCalculatingLiveGw: Boolean,
    isLiveGwCalculated: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectSortMode: (LeagueSortMode) -> Unit,
    onSelectMonth: (FplMonthPhase) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onManagerClick: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("رجوع", "Back"), tint = FplGreen)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = currentLeague.name,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val monthLabel = tr(selectedMonth.titleAr, selectedMonth.nameAr.trim())
                    val subTitle = when {
                        hasFailedPages ->
                            tr("⚠ قائمة جزئية: تعذر تحميل بعض الصفحات", "⚠ Partial list: some pages failed to load")
                        !standingsComplete ->
                            tr("أفضل $rawStandingsCount مدرب", "Top $rawStandingsCount managers")
                        sortMode == LeagueSortMode.WEEKLY && isCalculatingLiveGw ->
                            tr("جاري حساب النقاط المباشرة والبونص والتبديلات...", "Calculating live GW points, BPS & auto-subs...")
                        sortMode == LeagueSortMode.WEEKLY && isLiveGwCalculated ->
                            tr("ترتيب جولة $activeGwId المباشر (بونص + تبديلات + خصم)", "Live GW$activeGwId Rank (BPS + Auto-Subs + Hits)")
                        sortMode == LeagueSortMode.WEEKLY ->
                            tr("ترتيب حسب نقاط الجولة الحالية", "Sort by points for the current GW")
                        sortMode == LeagueSortMode.MONTHLY ->
                            tr("الترتيب لشهر $monthLabel", "Rank for $monthLabel")
                        else ->
                            if (currentLeague.entryRank > 0) tr("الترتيب العام: #${currentLeague.entryRank}", "Overall rank: #${currentLeague.entryRank}") else tr("الترتيب العام للموسم", "Overall season rank")
                    }
                    Text(
                        text = subTitle,
                        color = when {
                            hasFailedPages -> FplPink
                            sortMode == LeagueSortMode.WEEKLY && isLiveGwCalculated -> FplCyan
                            else -> FplGreen
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(FplSurface)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = tr("تحديث", "Refresh"), tint = FplCyan)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(FplSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LeagueSortMode.entries.forEach { mode ->
                val isSelected = sortMode == mode
                val modeLabel = when (mode) {
                    LeagueSortMode.OVERALL -> tr("العام", "Overall")
                    LeagueSortMode.MONTHLY -> tr("الشهري", "Monthly")
                    LeagueSortMode.WEEKLY -> tr("الجولة", "Gameweek")
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) FplGreen else Color.Transparent)
                        .clickable { onSelectSortMode(mode) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = modeLabel,
                        color = if (isSelected) FplPurple else FplText.copy(alpha = 0.7f),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (sortMode == LeagueSortMode.WEEKLY && isCalculatingLiveGw) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = FplCyan,
                trackColor = FplSurface
            )
        }

        if (sortMode == LeagueSortMode.MONTHLY) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(fplMonthsList, key = { it.phaseId }) { monthItem ->
                    val isMonthSelected = selectedMonth.phaseId == monthItem.phaseId
                    FilterChip(
                        selected = isMonthSelected,
                        onClick = {
                            if (!isMonthSelected) {
                                onSelectMonth(monthItem)
                            }
                        },
                        label = {
                            Text(
                                text = tr(monthItem.titleAr, monthItem.nameAr.trim()),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FplCyan,
                            selectedLabelColor = FplPurple,
                            containerColor = FplSurface,
                            labelColor = FplText
                        )
                    )
                }
            }
        }

        // --- شريط البحث السريع داخل الدوري ---
        if (!isLoadingStandings && standingsError == null && displayedStandings.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = {
                    Text(
                        text = tr("ابحث عن مدرب أو فريق...", "Search manager or team..."),
                        color = FplText.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = tr("بحث", "Search"),
                        tint = FplGreen,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("مسح", "Clear"),
                                tint = FplText.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FplSurface,
                    unfocusedContainerColor = FplSurface,
                    focusedBorderColor = FplGreen,
                    unfocusedBorderColor = FplText.copy(alpha = 0.12f),
                    focusedTextColor = FplText,
                    unfocusedTextColor = FplText,
                    cursorColor = FplGreen
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isLoadingStandings) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                FplHomeSkeleton()
            }
        } else if (standingsError != null) {
            ErrorView(
                message = standingsError,
                onRetry = onRetry
            )
        } else if (displayedStandings.isEmpty()) {
            EmptyState(
                icon = Icons.Default.EmojiEvents,
                title = tr("لا توجد نقاط مسجلة في هذه الفترة حتى الآن.", "No points recorded for this period yet.")
            )
        } else if (filteredStandings.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Search,
                title = tr("لم يتم العثور على مدرب أو فريق مطابق.", "No matching manager or team found.")
            )
        } else {
            val localizedMonthName = tr(selectedMonth.titleAr, selectedMonth.nameAr.trim())
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomBarContentPadding()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(items = filteredStandings, key = { _, entry -> entry.entryId }) { index, entry ->
                    val isCurrentUser = entry.entryId == managerId && entry.entryId > 0
                    StandingRowItem(
                        entry = entry,
                        fallbackRank = index + 1,
                        isCurrentUser = isCurrentUser,
                        sortMode = sortMode,
                        monthName = localizedMonthName,
                        onClick = { onManagerClick(entry.entryId) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun LeaguesOverviewList(
    managerInfo: ManagerDto,
    onGoToAccount: () -> Unit,
    onSelectLeague: (LeagueSummaryDto) -> Unit
) {
    val sections = listOf(
        Triple(LeagueCategory.INVITATIONAL, tr("دوريات الدعوة الخاصة", "Invitational Classic Leagues"), tr("الدوريات الخاصة بالأصدقاء", "Private & mini leagues")),
        Triple(LeagueCategory.GENERAL, tr("الدوريات العامة", "General Leagues"), tr("الترتيب العام والدول والأندية", "Global, country & club leagues")),
        Triple(LeagueCategory.BROADCASTER, tr("دوريات القنوات", "Broadcaster Leagues"), tr("دوريات الشبكات الرسمية", "Official broadcaster leagues"))
    )
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("دوريات ${managerInfo.teamName}", "${managerInfo.teamName} Leagues"),
                        color = FplGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = tr("اضغط على أي دوري لعرض الترتيب", "Tap a league to view standings"),
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = FplSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = tr("${managerInfo.classicLeagues.size} دوري", "${managerInfo.classicLeagues.size} leagues"),
                        color = FplGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (managerInfo.classicLeagues.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tr("لم يتم العثور على دوريات محملة", "No Leagues Loaded"),
                            color = FplText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "اذهب إلى تبويب (حسابي) واضغط على حفظ الكود مرة أخرى لتحديث قائمة الدوريات الخاصة بك.",
                                "Go to the Account tab and save your Team ID again to refresh your leagues list."
                            ),
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onGoToAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(tr("تحديث من حسابي", "Refresh from Account"), color = FplPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val grouped = managerInfo.classicLeagues.groupBy { it.category }
            sections.forEach { (cat, title, subtitle) ->
                val list = grouped[cat].orEmpty()
                if (list.isNotEmpty()) {
                    item(key = "header_${cat.name}") {
                        LeagueSectionHeader(title = title, subtitle = subtitle, count = list.size)
                    }
                    items(items = list, key = { league -> "${cat.name}_${league.id}" }) { league ->
                        LeagueCardItem(
                            league = league,
                            onClick = { onSelectLeague(league) }
                        )
                    }
                }
            }
        }
    }
}
