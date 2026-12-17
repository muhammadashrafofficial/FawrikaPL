package com.fawrika.app.features.home.matchcenter

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fawrika.app.core.designsystem.FdrPalette
import com.fawrika.app.core.designsystem.TeamBadgeIcon
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.notifications.FplAlertManager
import com.fawrika.app.features.home.cards.MatchShareImage
import com.fawrika.app.features.home.cards.buildMatchShareSummary
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MatchDetailBottomSheet(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>,
    onPlayerClick: (PlayerDto) -> Unit,
    onDismiss: () -> Unit,
    onTeamClick: (TeamDto) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFinished = fixture.isMatchFinished()
    val isLive = fixture.isLiveNow()

    var selectedTab by remember(fixture.id) { mutableIntStateOf(0) }
    var showHomeLineup by remember(fixture.id) { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FplDarkBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FplText.copy(alpha = 0.25f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MatchDetailTopBar(
                fixtureId = fixture.id,
                title = if (isLive) strings.oneMatchCenterTitle else strings.oneElseMatchCenterTitle,
                homeShort = homeTeam?.shortName,
                awayShort = awayTeam?.shortName,
                onDismiss = onDismiss
            )

            if (isFinished && fixture.teamHScore != null && fixture.teamAScore != null) {
                MatchShareSummaryButton(
                    fixture = fixture,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    playersById = playersById,
                    myTeamPlayerIds = myTeamPlayerIds
                )
            }

            MatchScoreboardHeaderCard(
                fixture = fixture,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                isLive = isLive,
                isFinished = isFinished,
                onTeamClick = onTeamClick
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MatchSheetPillTab(
                    title = tr("المباراة", "Game"),
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                MatchSheetPillTab(
                    title = tr("التشكيلة", "Line-up"),
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedTab == 0) {
                if (fixture.started != true && !isFinished) {
                    UpcomingFixtureFdrCard(
                        homeShort = homeTeam?.shortName ?: "Home",
                        awayShort = awayTeam?.shortName ?: "Away",
                        homeDifficulty = fixture.teamHDifficulty,
                        awayDifficulty = fixture.teamADifficulty
                    )
                } else {
                    MatchStatsAndEventsSection(
                        fixture = fixture,
                        homeTeam = homeTeam,
                        awayTeam = awayTeam,
                        playersById = playersById,
                        myTeamPlayerIds = myTeamPlayerIds,
                        onPlayerClick = onPlayerClick
                    )
                }
            } else {
                MatchOfficialLineupsSection(
                    fixture = fixture,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam,
                    playersById = playersById,
                    myTeamPlayerIds = myTeamPlayerIds,
                    showHomeLineup = showHomeLineup,
                    onToggleTeamLineup = { showHomeLineup = it },
                    onPlayerClick = onPlayerClick
                )
            }
        }
    }
}

@Composable
private fun MatchDetailTopBar(
    fixtureId: Int,
    title: String,
    homeShort: String?,
    awayShort: String?,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.12f), CircleShape)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = tr("إغلاق", "Close"),
                tint = FplText,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            text = title,
            color = FplText,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )

        MatchAlertBellButton(
            fixtureId = fixtureId,
            homeShort = homeShort,
            awayShort = awayShort
        )
    }
}

@Composable
private fun MatchAlertBellButton(
    fixtureId: Int,
    homeShort: String?,
    awayShort: String?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAlertEnabled by remember(fixtureId) {
        mutableStateOf(FplAlertManager.isSubscribed(context, fixtureId))
    }
    var pendingEnable by remember(fixtureId) { mutableStateOf(false) }
    var showSettingsDialog by remember(fixtureId) { mutableStateOf(false) }

    fun enableNow() {
        isAlertEnabled = if (!FplAlertManager.isSubscribed(context, fixtureId)) {
            FplAlertManager.toggleSubscription(context = context, fixtureId = fixtureId)
        } else {
            true
        }
        if (isAlertEnabled) {
            Toast.makeText(
                context,
                tr(context, "🔔 تم تفعيل تنبيهات المباراة ($homeShort ضد $awayShort)", "🔔 Match alerts ON ($homeShort vs $awayShort)"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // استكمال تفعيل الجرس تلقائياً إذا عاد المستخدم من إعدادات النظام بعد منح الإذن
    DisposableEffect(lifecycleOwner, fixtureId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                pendingEnable &&
                hasPostNotificationsPermission(context)
            ) {
                pendingEnable = false
                enableNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingEnable = false
            enableNow()
        } else {
            val activity = context as? Activity
            val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (permanentlyDenied) {
                showSettingsDialog = true
            } else {
                pendingEnable = false
                Toast.makeText(context, tr(context, "⚠️ تم رفض إذن الإشعارات", "⚠️ Notification permission denied"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showSettingsDialog) {
        NotificationPermissionSettingsDialog(
            onOpenSettings = {
                showSettingsDialog = false
                val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(settingsIntent)
            },
            onDismiss = {
                showSettingsDialog = false
                pendingEnable = false
            }
        )
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isAlertEnabled) FplGreen.copy(alpha = 0.2f) else FplSurface)
            .border(
                width = 1.dp,
                color = if (isAlertEnabled) FplGreen else FplText.copy(alpha = 0.12f),
                shape = CircleShape
            )
            .clickable {
                if (!isAlertEnabled && !hasPostNotificationsPermission(context)) {
                    pendingEnable = true
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val nextState = FplAlertManager.toggleSubscription(
                        context = context,
                        fixtureId = fixtureId
                    )
                    isAlertEnabled = nextState
                    val msg = if (nextState) {
                        tr(context, "🔔 تم تفعيل تنبيهات المباراة ($homeShort ضد $awayShort)", "🔔 Match alerts ON ($homeShort vs $awayShort)")
                    } else {
                        tr(context, "🔕 تم إيقاف تنبيهات المباراة", "🔕 Match alerts OFF")
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isAlertEnabled) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
            contentDescription = tr("تنبيهات المباراة", "Match Alerts"),
            tint = if (isAlertEnabled) FplGreen else FplText.copy(alpha = 0.75f),
            modifier = Modifier.size(19.dp)
        )
    }
}

private fun hasPostNotificationsPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

@Composable
private fun NotificationPermissionSettingsDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Text(
                text = tr("تفعيل الإشعارات", "Enable Notifications"),
                color = FplText,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Text(
                text = tr(
                    "تم رفض إذن الإشعارات نهائياً. افتح إعدادات التطبيق لتفعيل الإشعارات واستلام تنبيهات المباراة.",
                    "Notification permission was permanently denied. Open app settings to enable match alerts."
                ),
                color = FplText.copy(alpha = 0.85f),
                fontSize = 13.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) {
                Text(tr("الإعدادات", "Settings"), color = FplGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إلغاء", "Cancel"), color = FplText.copy(alpha = 0.7f))
            }
        }
    )
}

@Composable
private fun MatchShareSummaryButton(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    playersById: Map<Int, PlayerDto>,
    myTeamPlayerIds: Set<Int>
) {
    val context = LocalContext.current
    val shareScope = rememberCoroutineScope()
    var isPreparingShare by remember(fixture.id) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FplGreen.copy(alpha = 0.14f))
            .border(1.dp, FplGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(enabled = !isPreparingShare) {
                shareScope.launch {
                    isPreparingShare = true
                    try {
                        val summary = buildMatchShareSummary(fixture, homeTeam, awayTeam, playersById, myTeamPlayerIds)
                        if (summary == null) {
                            Toast.makeText(context, tr(context, "ملخص المباراة غير متاح", "Match summary not available"), Toast.LENGTH_SHORT).show()
                        } else {
                            MatchShareImage.share(context, summary, tr(context, "مشاركة ملخص المباراة", "Share match summary"))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Toast.makeText(context, tr(context, "تعذر إنشاء البطاقة", "Could not create the card"), Toast.LENGTH_SHORT).show()
                    } finally {
                        isPreparingShare = false
                    }
                }
            }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isPreparingShare) "…" else tr("مشاركة ملخص المباراة", "Share match summary"),
            color = FplGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun MatchScoreboardHeaderCard(
    fixture: FixtureDto,
    homeTeam: TeamDto?,
    awayTeam: TeamDto?,
    isLive: Boolean,
    isFinished: Boolean,
    onTeamClick: (TeamDto) -> Unit
) {
    val strings = LocalAppStrings.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(FplPurple.copy(alpha = 0.9f), FplSurface, FplDarkBg)
                )
            )
            .border(
                width = 1.dp,
                color = if (isLive) FplGreen.copy(alpha = 0.55f) else FplText.copy(alpha = 0.12f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 16.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ScoreboardTeamColumn(
                team = homeTeam,
                fallbackShort = "HOME",
                fallbackName = "Home",
                viewDetailsLabel = strings.viewTeamDetails,
                onTeamClick = onTeamClick,
                modifier = Modifier.weight(1f)
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(FplPink)
                        )
                    }
                    Text(
                        text = when {
                            isLive -> strings.liveBadge
                            isFinished -> strings.finalBadge
                            else -> strings.upcomingBadge
                        },
                        color = when {
                            isLive -> FplGreen
                            isFinished -> FplText.copy(alpha = 0.7f)
                            else -> FplCyan
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = when {
                        isLive && fixture.minutes <= 45 -> "1ST"
                        isLive -> "2ND"
                        fixture.finishedProvisional && !fixture.finished -> "FT (PROV)"
                        isFinished -> "FT"
                        else -> "GW${fixture.event ?: ""}"
                    },
                    color = FplText.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(FplDarkBg.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            isLive -> "${fixture.minutes}'"
                            isFinished -> "90'"
                            else -> formatFixtureTime12h(fixture.kickoffTime)
                        },
                        color = if (isLive) FplGreen else FplCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (fixture.started == true || isFinished) {
                    Text(
                        text = "${fixture.teamHScore ?: 0}:${fixture.teamAScore ?: 0}",
                        color = FplText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                } else {
                    Text(
                        text = "VS",
                        color = FplCyan,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            ScoreboardTeamColumn(
                team = awayTeam,
                fallbackShort = "AWAY",
                fallbackName = "Away",
                viewDetailsLabel = strings.viewTeamDetails,
                onTeamClick = onTeamClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ScoreboardTeamColumn(
    team: TeamDto?,
    fallbackShort: String,
    fallbackName: String,
    viewDetailsLabel: String,
    onTeamClick: (TeamDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = team != null) { team?.let(onTeamClick) }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TeamBadgeIcon(
            teamCode = team?.code,
            teamShort = team?.shortName ?: fallbackShort,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = team?.shortName ?: team?.name ?: fallbackName,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = viewDetailsLabel,
            color = FplCyan.copy(alpha = 0.8f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun UpcomingFixtureFdrCard(
    homeShort: String,
    awayShort: String,
    homeDifficulty: Int,
    awayDifficulty: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FplSurface)
            .border(1.dp, FplText.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tr("تقييم صعوبة المباراة (FDR)", "Fixture Difficulty Rating (FDR)"),
                color = FplCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FdrBadgePill(label = "$homeShort FDR", difficulty = homeDifficulty)
                Text("VS", color = FplText.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                FdrBadgePill(label = "$awayShort FDR", difficulty = awayDifficulty)
            }
        }
    }
}

@Composable
private fun FdrBadgePill(label: String, difficulty: Int) {
    val bg = FdrPalette.bg(difficulty)
    val txt = FdrPalette.text(difficulty)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = FplText.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(bg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(text = "FDR $difficulty", color = txt, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun MatchSheetPillTab(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) {
                    Brush.horizontalGradient(listOf(FplPurple, FplPurple.copy(alpha = 0.8f)))
                } else {
                    Brush.horizontalGradient(listOf(FplSurface, FplSurface))
                }
            )
            .border(
                width = 1.dp,
                color = if (isSelected) FplGreen.copy(alpha = 0.8f) else FplText.copy(alpha = 0.1f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) FplText else FplText.copy(alpha = 0.65f),
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}
