package com.fawrika.app.features.hub.leagues

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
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
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.CupMatchDto
import com.fawrika.app.core.model.CupStatus
import com.fawrika.app.core.model.CupSummaryDto
import com.fawrika.app.core.model.ManagerDto

@Composable
internal fun CupsOverviewList(
    managerInfo: ManagerDto,
    onGoToAccount: () -> Unit,
    onSelectCup: (CupSummaryDto) -> Unit
) {
    val sections = listOf(
        Triple(
            CupStatus.ACTIVE,
            tr("الكؤوس النشطة", "Active Cups"),
            tr("البطولات التي ما زلت تنافس فيها", "Cups you are still competing in")
        ),
        Triple(
            CupStatus.UPCOMING,
            tr("كؤوس قادمة", "Upcoming Cups"),
            tr("بطولات لم تبدأ جولاتها بعد", "Cups awaiting qualification or kickoff")
        ),
        Triple(
            CupStatus.ELIMINATED,
            tr("خرجت من المنافسة", "Eliminated"),
            tr("كؤوس انتهى مشوارك فيها", "Cups where you were knocked out")
        ),
        Triple(
            CupStatus.NOT_QUALIFIED,
            tr("لم تتأهل", "Not Qualified"),
            tr("كؤوس لم تتأهل لأدوارها الإقصائية", "Cups you did not qualify for")
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("كؤوس ${managerInfo.teamName}", "${managerInfo.teamName} Cups"),
                        color = FplGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr("اضغط على أي كأس لعرض المواجهات والخصوم", "Tap a cup to view ties and opponents"),
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = FplSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = tr("${managerInfo.cups.size} كأس", "${managerInfo.cups.size} cups"),
                        color = FplGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (managerInfo.cups.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = FplCyan.copy(alpha = 0.8f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = tr("لا توجد كؤوس متاحة حالياً", "No Cups Available Yet"),
                            color = FplText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "ستظهر هنا الكؤوس بمجرد تفعيلها في دورياتك أو بدء كأس الفانتازي العام. يمكنك تحديث بياناتك من تبويب (حسابي).",
                                "Cups will appear here once active in your leagues or when the FPL Overall Cup begins. You can also refresh your data from the Account tab."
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
                            Text(
                                text = tr("تحديث من حسابي", "Refresh from Account"),
                                color = FplPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            val grouped = managerInfo.cups.groupBy { it.statusFor(managerInfo.id) }
            sections.forEach { (status, title, subtitle) ->
                val list = grouped[status].orEmpty()
                if (list.isNotEmpty()) {
                    item(key = "cup_header_${status.name}") {
                        LeagueSectionHeader(title = title, subtitle = subtitle, count = list.size)
                    }
                    items(
                        items = list,
                        key = { cup -> "cup_${cup.cupLeagueId}_${cup.parentLeagueId}_${cup.name}" }
                    ) { cup ->
                        CupCardItem(
                            cup = cup,
                            managerId = managerInfo.id,
                            onClick = { onSelectCup(cup) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CupCardItem(
    cup: CupSummaryDto,
    managerId: Int,
    onClick: () -> Unit
) {
    val status = cup.statusFor(managerId)
    val statusColor = when (status) {
        CupStatus.ACTIVE -> FplGreen
        CupStatus.UPCOMING -> FplCyan
        CupStatus.ELIMINATED -> FplPink
        CupStatus.NOT_QUALIFIED -> FplText.copy(alpha = 0.55f)
    }
    val statusLabel = when (status) {
        CupStatus.ACTIVE -> tr("مستمر", "Active")
        CupStatus.UPCOMING -> tr("قريباً", "Upcoming")
        CupStatus.ELIMINATED -> tr("خرجت", "Out")
        CupStatus.NOT_QUALIFIED -> tr("لم يتأهل", "DNQ")
    }
    val wins = cup.winsCount(managerId)
    val latest = cup.latestMatch

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = if (status == CupStatus.ACTIVE) {
            BorderStroke(1.dp, FplGreen.copy(alpha = 0.25f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cup.name,
                            color = FplText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val metaText = when {
                            latest != null && latest.knockoutName.isNotBlank() ->
                                "GW${latest.event} • ${latest.knockoutName}"
                            latest != null ->
                                tr("آخر جولة: GW${latest.event}", "Latest: GW${latest.event}")
                            cup.qualificationEvent != null ->
                                tr("التأهل في GW${cup.qualificationEvent}", "Qualifies in GW${cup.qualificationEvent}")
                            else ->
                                tr("بطولة خروج المغلوب", "Knockout Cup")
                        }
                        Text(
                            text = metaText,
                            color = FplText.copy(alpha = 0.6f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (wins > 0 && status == CupStatus.ACTIVE) {
                                "$statusLabel • ${tr("$wins فوز", "${wins}W")}"
                            } else {
                                statusLabel
                            },
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = FplText.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (latest != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val isEntry1 = latest.entry1Id == managerId
                val myPts = if (isEntry1) latest.entry1Points else latest.entry2Points
                val oppPts = if (isEntry1) latest.entry2Points else latest.entry1Points
                val oppName = if (isEntry1) latest.entry2Name else latest.entry1Name

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(FplDarkBg.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (latest.isBye) {
                            tr("GW${latest.event} • تأهل تلقائي (Bye)", "GW${latest.event} • Bye")
                        } else {
                            tr("GW${latest.event} • ضد $oppName", "GW${latest.event} • vs $oppName")
                        },
                        color = FplText.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!latest.isBye) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val scoreColor = when {
                            latest.winnerId == managerId -> FplGreen
                            latest.winnerId != null -> FplPink
                            else -> FplCyan
                        }
                        Text(
                            text = "$myPts - $oppPts",
                            color = scoreColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CupDetailView(
    cup: CupSummaryDto,
    managerId: Int,
    roundMatches: List<CupMatchDto>,
    isLoadingRoundMatches: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onManagerClick: (Int) -> Unit
) {
    val status = cup.statusFor(managerId)
    val wins = cup.winsCount(managerId)
    val statusSubtitle = when (status) {
        CupStatus.ACTIVE -> if (wins > 0) {
            tr("متأهل ومستمر • $wins انتصارات", "Active • $wins wins")
        } else {
            tr("متأهل ومستمر في المنافسة", "Active in competition")
        }
        CupStatus.UPCOMING -> tr("لم تبدأ مواجهات الكأس بعد", "Cup ties have not started yet")
        CupStatus.ELIMINATED -> tr("خرجت من البطولة • $wins انتصارات", "Eliminated • $wins wins")
        CupStatus.NOT_QUALIFIED -> tr("لم تتأهل لهذا الكأس", "Did not qualify for this cup")
    }
    val subtitleColor = when (status) {
        CupStatus.ACTIVE -> FplGreen
        CupStatus.UPCOMING -> FplCyan
        CupStatus.ELIMINATED -> FplPink
        CupStatus.NOT_QUALIFIED -> FplText.copy(alpha = 0.6f)
    }

    val otherRoundMatches = roundMatches.filter { match ->
        match.entry1Id != managerId && match.entry2Id != managerId
    }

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
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("رجوع", "Back"),
                        tint = FplGreen
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = cup.name,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusSubtitle,
                        color = subtitleColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (cup.cupLeagueId > 0) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplSurface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = tr("تحديث", "Refresh"),
                        tint = FplCyan
                    )
                }
            }
        }

        if (isLoadingRoundMatches) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .height(3.dp)
                    .clip(CircleShape),
                color = FplCyan,
                trackColor = FplSurface
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cup.matches.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Default.EmojiEvents,
                        title = when (status) {
                            CupStatus.NOT_QUALIFIED -> tr(
                                "لم تتأهل لأدوار هذا الكأس هذا الموسم.",
                                "You did not qualify for this cup this season."
                            )
                            else -> tr(
                                "لا توجد مواجهات مسجلة في هذا الكأس حتى الآن.",
                                "No matches recorded in this cup yet."
                            )
                        }
                    )
                }
            } else {
                item(key = "my_cup_matches_header") {
                    LeagueSectionHeader(
                        title = tr("مواجهاتك في الكأس", "Your Cup Ties"),
                        subtitle = tr("اضغط على اسم الخصم لعرض تشكيلته", "Tap opponent to inspect their squad"),
                        count = cup.matches.size
                    )
                }
                items(
                    items = cup.matches,
                    key = { match -> "my_match_${match.cupLeagueId}_${match.event}_${match.id}" }
                ) { match ->
                    CupMatchCard(
                        match = match,
                        highlightManagerId = managerId,
                        onManagerClick = onManagerClick
                    )
                }
            }

            if (otherRoundMatches.isNotEmpty()) {
                val latestEvent = otherRoundMatches.firstOrNull()?.event
                item(key = "other_cup_matches_header") {
                    LeagueSectionHeader(
                        title = if (latestEvent != null) {
                            tr("مواجهات أخرى في GW$latestEvent", "Other GW$latestEvent Ties")
                        } else {
                            tr("مواجهات أخرى في الكأس", "Other Cup Ties")
                        },
                        subtitle = tr("اضغط على أي فريق لعرض تشكيلته", "Tap any team to inspect their squad"),
                        count = otherRoundMatches.size
                    )
                }
                items(
                    items = otherRoundMatches.take(25),
                    key = { match -> "other_match_${match.cupLeagueId}_${match.event}_${match.id}" }
                ) { match ->
                    CupMatchCard(
                        match = match,
                        highlightManagerId = managerId,
                        onManagerClick = onManagerClick
                    )
                }
            }
        }
    }
}

@Composable
private fun CupMatchCard(
    match: CupMatchDto,
    highlightManagerId: Int,
    onManagerClick: (Int) -> Unit
) {
    val isUserInMatch = match.entry1Id == highlightManagerId || match.entry2Id == highlightManagerId
    val (resultLabel, resultColor) = when {
        match.isBye -> tr("تأهل تلقائي", "Bye") to FplCyan
        isUserInMatch && match.winnerId == highlightManagerId -> tr("فوز", "Won") to FplGreen
        isUserInMatch && match.winnerId != null -> tr("خسارة", "Lost") to FplPink
        match.winnerId != null -> tr("انتهت", "FT") to FplText.copy(alpha = 0.7f)
        else -> tr("جاري / قادم", "Live / Next") to FplCyan
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = if (isUserInMatch) {
            BorderStroke(1.dp, resultColor.copy(alpha = 0.35f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (match.knockoutName.isNotBlank()) {
                        "GW${match.event} • ${match.knockoutName}"
                    } else {
                        "GW${match.event}"
                    },
                    color = FplCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = resultColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = resultLabel,
                        color = resultColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (match.isBye) {
                Text(
                    text = tr(
                        "تأهلت تلقائياً للدور التالي بدون منافس في هذه الجولة.",
                        "Advanced automatically to the next round with a bye."
                    ),
                    color = FplText.copy(alpha = 0.8f),
                    fontSize = 12.5.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CupTeamSide(
                        teamName = match.entry1Name,
                        playerName = match.entry1PlayerName,
                        isWinner = match.winnerId != null && match.winnerId == match.entry1Id,
                        isCurrentUser = match.entry1Id == highlightManagerId,
                        alignEnd = false,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = match.entry1Id > 0) { onManagerClick(match.entry1Id) }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FplDarkBg)
                            .border(1.dp, FplText.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${match.entry1Points} - ${match.entry2Points}",
                            color = FplText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    CupTeamSide(
                        teamName = match.entry2Name,
                        playerName = match.entry2PlayerName,
                        isWinner = match.winnerId != null && match.winnerId == match.entry2Id,
                        isCurrentUser = match.entry2Id == highlightManagerId,
                        alignEnd = true,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = match.entry2Id > 0) { onManagerClick(match.entry2Id) }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )
                }

                val tiebreakText = formatTiebreak(match.tiebreak)
                if (tiebreakText != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr("كسر التعادل: $tiebreakText", "Tiebreak: $tiebreakText"),
                        color = FplText.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CupTeamSide(
    teamName: String,
    playerName: String,
    isWinner: Boolean,
    isCurrentUser: Boolean,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = teamName,
            color = when {
                isWinner -> FplGreen
                isCurrentUser -> FplCyan
                else -> FplText
            },
            fontSize = 13.sp,
            fontWeight = if (isWinner || isCurrentUser) FontWeight.ExtraBold else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
        )
        if (playerName.isNotBlank()) {
            Text(
                text = playerName,
                color = FplText.copy(alpha = 0.6f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
            )
        }
    }
}

@Composable
private fun formatTiebreak(tiebreak: String?): String? {
    val clean = tiebreak?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        clean.contains("goal") && clean.contains("conced") -> tr("أقل أهداف مستقبَلة", "Fewest goals conceded")
        clean.contains("goal") -> tr("أكثر أهداف مسجَّلة", "Most goals scored")
        clean.contains("coin") || clean.contains("virtual") -> tr("قرعة افتراضية", "Virtual coin toss")
        else -> tiebreak
    }
}
