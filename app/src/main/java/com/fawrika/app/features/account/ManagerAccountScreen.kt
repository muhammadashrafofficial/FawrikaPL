package com.fawrika.app.features.account

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fawrika.app.core.designsystem.bottomBarContentPadding
import com.fawrika.app.core.localization.AppLanguage
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.ManagerDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.model.TeamDto
import com.fawrika.app.core.model.resolveGwPoints
import com.fawrika.app.core.notifications.BackgroundDeliveryHelper
import com.fawrika.app.widget.LiveWidgetStorage

@Composable
fun ManagerAccountScreen(
    savedManagerId: Int?,
    managerInfo: ManagerDto?,
    isManagerLoading: Boolean,
    managerError: String?,
    onLoadManager: (String) -> Unit,
    onClearManager: () -> Unit,
    players: List<PlayerDto> = emptyList(),
    teamsMap: Map<Int, TeamDto> = emptyMap(),
    watchedPlayerIds: Set<Int> = emptySet(),
    onToggleWatchPlayer: (PlayerDto) -> Unit = {},
    myTeamNotificationsEnabled: Boolean = false,
    onToggleMyTeamNotifications: () -> Unit = {},
    priceAlertsEnabled: Boolean = false,
    onTogglePriceAlerts: () -> Unit = {},
    deadlineAlertsEnabled: Boolean = false,
    onClearAllWatchedPlayers: () -> Unit = {},
    onToggleDeadlineAlerts: () -> Unit = {},
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    onGoToMyTeamPitch: () -> Unit,
) {
    val context = LocalContext.current

    // نفس رقم الجولة اللي الهوم بيعرضه: آخر snapshot لايف لنفس المدير ونفس الجولة، وإلا الرقم الرسمي.
    val liveGwPoints: Int? = remember(managerInfo, savedManagerId) {
        val info = managerInfo ?: return@remember null
        val snapshot = LiveWidgetStorage.loadSnapshot(context)
        snapshot?.liveGwPoints?.takeIf {
            snapshot.managerId == info.id && snapshot.gwId == info.currentEvent
        }
    }
    val displayedGwPoints: Int? = managerInfo?.let { resolveGwPoints(liveGwPoints, it.eventPoints) }

    var isEditingCode by remember(savedManagerId) { mutableStateOf(savedManagerId == null) }
    var managerIdInput by remember(savedManagerId) {
        mutableStateOf(savedManagerId?.toString() ?: "")
    }

    var showFollowedNotificationsSheet by remember { mutableStateOf(false) }
    var showAlertsDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFdrDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDisclaimerDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isUnrestrictedBg by remember {
        mutableStateOf(BackgroundDeliveryHelper.isUnrestrictedInBackground(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isUnrestrictedBg = BackgroundDeliveryHelper.isUnrestrictedInBackground(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val playersById = remember(players) { players.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = bottomBarContentPadding(), top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ─── 1. بطاقة الحساب الرئيسية (بيانات المدير + الإحصائيات + التحكم بالـ ID) ───
        item {
            ManagerProfileCard(
                savedManagerId = savedManagerId,
                managerInfo = managerInfo,
                displayedGwPoints = displayedGwPoints,
                isManagerLoading = isManagerLoading,
                managerError = managerError,
                isEditingCode = isEditingCode,
                managerIdInput = managerIdInput,
                onManagerIdInputChange = { managerIdInput = it },
                onStartEditing = { isEditingCode = true },
                onCancelEditing = {
                    managerIdInput = savedManagerId?.toString() ?: ""
                    isEditingCode = false
                },
                onLoadManager = onLoadManager,
                onClearManager = {
                    onClearManager()
                    managerIdInput = ""
                    isEditingCode = true
                },
                onGoToMyTeamPitch = onGoToMyTeamPitch,
            )
        }

        // ─── 2. الإشعارات والمتابعة ───
        item {
            AccountNotificationsSection(
                hasManager = savedManagerId != null,
                myTeamNotificationsEnabled = myTeamNotificationsEnabled,
                priceAlertsEnabled = priceAlertsEnabled,
                deadlineAlertsEnabled = deadlineAlertsEnabled,
                watchedPlayersCount = watchedPlayerIds.size,
                onOpenAlertsDialog = { showAlertsDialog = true },
                onOpenFollowedNotificationsSheet = { showFollowedNotificationsSheet = true },
            )
        }

        // ─── 3. التفضيلات والمظهر ───
        item {
            AccountPreferencesSection(
                currentLanguage = currentLanguage,
                onOpenLanguageDialog = { showLanguageDialog = true },
                onOpenThemeDialog = { showThemeDialog = true },
                onOpenFdrDialog = { showFdrDialog = true },
            )
        }

        // ─── 4. الأداء والكاش المحلي وسجل التشخيص ───
        item {
            AccountPerformanceSection()
        }

        // ─── 5. عن التطبيق والخصوصية ───
        item {
            AccountLegalSection(
                onOpenPrivacyDialog = { showPrivacyDialog = true },
                onOpenDisclaimerDialog = { showDisclaimerDialog = true },
            )
        }
    }

    // ─── Dialogs & BottomSheet ───

    if (showPrivacyDialog) {
        AccountPrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDisclaimerDialog) {
        AccountDisclaimerDialog(onDismiss = { showDisclaimerDialog = false })
    }

    if (showFollowedNotificationsSheet) {
        FollowedNotificationsBottomSheet(
            followedPlayerIds = watchedPlayerIds,
            playersById = playersById,
            teamsMap = teamsMap,
            onTogglePlayerNotification = { playerId ->
                playersById[playerId]?.let { player ->
                    onToggleWatchPlayer(player)
                }
            },
            onClearAllNotifications = {
                val clearedCount = watchedPlayerIds.size
                if (clearedCount > 0) {
                    onClearAllWatchedPlayers()
                    Toast.makeText(
                        context,
                        tr(context, "🔕 تم إلغاء إشعارات جميع اللاعبين ($clearedCount)", "🔕 Cleared alerts for all players ($clearedCount)"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showFollowedNotificationsSheet = false }
        )
    }

    if (showAlertsDialog) {
        AccountAlertsDialog(
            hasManager = savedManagerId != null,
            myTeamNotificationsEnabled = myTeamNotificationsEnabled,
            onToggleMyTeamNotifications = onToggleMyTeamNotifications,
            priceAlertsEnabled = priceAlertsEnabled,
            onTogglePriceAlerts = onTogglePriceAlerts,
            deadlineAlertsEnabled = deadlineAlertsEnabled,
            onToggleDeadlineAlerts = onToggleDeadlineAlerts,
            isUnrestrictedBg = isUnrestrictedBg,
            onDismiss = { showAlertsDialog = false },
        )
    }

    if (showLanguageDialog) {
        AccountLanguageDialog(
            currentLanguage = currentLanguage,
            onLanguageSelected = onLanguageSelected,
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showThemeDialog) {
        AccountThemeDialog(onDismiss = { showThemeDialog = false })
    }

    if (showFdrDialog) {
        AccountFdrDialog(onDismiss = { showFdrDialog = false })
    }
}
