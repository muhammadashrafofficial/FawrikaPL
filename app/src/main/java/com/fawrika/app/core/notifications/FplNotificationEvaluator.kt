package com.fawrika.app.core.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.model.PlayerDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import org.json.JSONObject

private val KEY_BONUS_NOTIFIED = stringSetPreferencesKey("bonus_notified")

private val evaluationLock = Any()

fun evaluateAndSendNotifications(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet(),
    trackAllPlayersPrices: Boolean = true,
    currentGwId: Int? = null,
    finishedTeamIds: Set<Int>? = null
) = synchronized(evaluationLock) {
    evaluateAndSendNotificationsLocked(
        context,
        freshPlayers,
        myTeamIds,
        watchedIds,
        favoriteIds,
        trackAllPlayersPrices,
        currentGwId,
        finishedTeamIds
    )
}

private data class PendingNotification(
    val title: String,
    val message: String,
    val player: PlayerDto? = null,
    val channelId: String = NotificationChannels.LIVE_MATCHES_AND_GOALS,
    val bonusKey: String? = null,
    val markPlayerPushDedupe: Boolean = false
)

/** true لو كل ماتشات الفريق في الجولة خلصت (finished أو finishedProvisional) من الكاش بدون حجز الـ lock بالشبكة. */
private fun isTeamFinishedInGw(teamId: Int, gwId: Int): Boolean {
    if (gwId <= 0 || teamId <= 0) return false
    val fixtures = FixturesRepository.peekGameweek(gwId)
        ?.filter { it.teamH == teamId || it.teamA == teamId }
        .orEmpty()
    return fixtures.isNotEmpty() && fixtures.all { it.finished || it.finishedProvisional }
}

private fun evaluateAndSendNotificationsLocked(
    context: Context,
    freshPlayers: List<PlayerDto>,
    myTeamIds: Set<Int>,
    watchedIds: Set<Int>,
    favoriteIds: Set<Int> = emptySet(),
    trackAllPlayersPrices: Boolean = true,
    currentGwId: Int? = null,
    finishedTeamIds: Set<Int>? = null
) {
    // 1. خروج مبكر قبل لمس الـ Snapshots لو الإذن مسحوب أو الإشعارات مقفولة من النظام
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        return
    }

    val snapPrefs = AppDataStores.notifSnapshots.read(context)
    val priorityIds = myTeamIds + watchedIds + favoriteIds

    val targetPlayers = if (trackAllPlayersPrices) {
        freshPlayers
    } else {
        freshPlayers.filter { it.id in priorityIds }
    }

    if (targetPlayers.isEmpty()) return

    val maxNetRise = freshPlayers
        .maxOfOrNull { (it.transfersInEvent - it.transfersOutEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(45_000) ?: 60_000

    val maxNetFall = freshPlayers
        .maxOfOrNull { (it.transfersOutEvent - it.transfersInEvent).coerceAtLeast(1) }
        ?.coerceAtLeast(35_000) ?: 50_000

    val todayDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
    val risers = mutableListOf<PlayerDto>()
    val fallers = mutableListOf<PlayerDto>()
    val pendingNotifications = mutableListOf<PendingNotification>()
    val pendingSnapshots = mutableMapOf<String, String>()
    // بونص: إشعار واحد بس لكل لاعب في كل جولة (playerId + gwId)
    val bonusNotified = snapPrefs[KEY_BONUS_NOTIFIED].orEmpty().toMutableSet()
    val newBonusNotified = mutableSetOf<String>()
    var detectedAnyPriceChange = false

    targetPlayers.forEach { player ->
        val key = "player_${player.id}"
        val oldJsonStr = snapPrefs[stringPreferencesKey(key)]

        val currentNews = player.news.trim()
        val isInjuredNow = currentNews.isNotEmpty()
        val isPriorityPlayer = player.id in priorityIds
        val isPointsAndInjuryWatched = player.id in myTeamIds || player.id in watchedIds

        val netTransfers = player.transfersInEvent - player.transfersOutEvent
        val own = (player.ownership.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
        val priceTargetPercent = if (netTransfers >= 0) {
            val threshold = (maxNetRise * 0.62) + (own * 900.0)
            ((netTransfers / threshold) * 100.0).coerceIn(0.0, 130.0)
        } else {
            val injuryFactor = if (player.status != "a" && isInjuredNow) 1.25 else 1.0
            val threshold = ((maxNetFall * 0.52) + (own * 1_200.0)) * injuryFactor
            ((netTransfers / threshold) * 100.0).coerceIn(-130.0, 0.0)
        }

        var lastPriceAlertDate = ""

        val oldObj = oldJsonStr?.let { raw ->
            runCatching { JSONObject(raw) }.getOrNull()
        }

        if (oldObj != null) {
            val oldGoals = oldObj.optInt("goals", player.goalsScored)
            val oldAssists = oldObj.optInt("assists", player.assists)
            val oldBonus = oldObj.optInt("bonus", player.gwBonus)
            val oldGwPts = oldObj.optInt("gwPts", player.gwPoints)
            val oldNews = oldObj.optString("news", "")
            val oldNowCost = oldObj.optInt("nowCost", player.nowCost)
            lastPriceAlertDate = oldObj.optString("priceAlertDate", "")
            val wasInjured = oldNews.isNotEmpty()

            if (player.nowCost != oldNowCost && oldNowCost > 0) {
                detectedAnyPriceChange = true
                if (!isPriorityPlayer) {
                    if (player.nowCost > oldNowCost) risers.add(player) else fallers.add(player)
                }
            }

            if (player.nowCost != oldNowCost && oldNowCost > 0 && isPriorityPlayer) {
                val oldPrice = oldNowCost / 10.0
                val newPrice = player.nowCost / 10.0
                val diff = abs(newPrice - oldPrice)
                val tag = if (player.id in myTeamIds) " (في تشكيلتك)" else ""

                if (player.nowCost > oldNowCost) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📈 ارتفاع سعر ${player.name}$tag",
                            message = "ارتفع سعر ${player.name} بمقدار +£${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    diff
                                )
                            }m ليصبح £${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    newPrice
                                )
                            }m (كان £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m).",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                } else {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📉 انخفاض سعر ${player.name}$tag",
                            message = "انخفض سعر ${player.name} بمقدار -£${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    diff
                                )
                            }m ليصبح £${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.1f",
                                    newPrice
                                )
                            }m (كان £${String.format(Locale.ENGLISH, "%.1f", oldPrice)}m).",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                }
            }

            if (isPriorityPlayer && lastPriceAlertDate != todayDateKey) {
                if (priceTargetPercent >= 95.0) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) + 0.1)
                    pendingNotifications.add(
                        PendingNotification(
                            title = "🔥 ${player.name} على وشك الزيادة الليلة!",
                            message = "وصل مؤشر ${player.name} إلى +${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع ارتفاع سعره إلى £${expectedPrice}m!",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                    lastPriceAlertDate = todayDateKey
                } else if (priceTargetPercent <= -95.0) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) - 0.1)
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⚠️ تحذير: سعر ${player.name} سينخفض الليلة!",
                            message = "وصل مؤشر ${player.name} إلى ${
                                String.format(
                                    Locale.ENGLISH,
                                    "%.0f",
                                    priceTargetPercent
                                )
                            }% ومن المتوقع هبوط سعره إلى £${expectedPrice}m.",
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                    lastPriceAlertDate = todayDateKey
                }
            }

            if (isPointsAndInjuryWatched) {
                if (wasInjured && !isInjuredNow) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "✅ اللاعب أصبح متاحاً: ${player.name}",
                            message = "تعافى ${player.name} من الإصابة وأصبح جاهزاً للمشاركة (السعر: £${player.nowCost / 10.0}m)!",
                            player = player,
                            channelId = NotificationChannels.INJURIES_AND_NEWS
                        )
                    )
                } else if (!wasInjured && isInjuredNow) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⚠️ تنبيه إصابة / غياب: ${player.name}",
                            message = "تحديث حالة ${player.name}: $currentNews",
                            player = player,
                            channelId = NotificationChannels.INJURIES_AND_NEWS
                        )
                    )
                }

                val sameGameweek = currentGwId == null || oldObj.optInt("gwId", -1) == currentGwId
                val resolvedGwId = currentGwId ?: oldObj.optInt("gwId", -1)
                val bonusKey = "${resolvedGwId}_${player.id}"
                val teamFinished = finishedTeamIds?.contains(player.teamId)
                    ?: isTeamFinishedInGw(player.teamId, resolvedGwId)

                // تنبيه احتياطي للأهداف والأسيست من العامل الخلفي في حال كان التطبيق ممسوحاً من الخلفية ولم توقظه رسالة FCM
                if (sameGameweek && player.goalsScored > oldGoals &&
                    !FawrikaFirebaseMessagingService.wasPlayerRecentlyNotified(context, player.id)
                ) {
                    val goalsDiff = player.goalsScored - oldGoals
                    val goalWord = if (goalsDiff > 1) "$goalsDiff أهداف" else "هدفاً"
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⚽ هدف! ${player.name}",
                            message = "سجّل ${player.name} $goalWord! نقاطه في الجولة الآن: ${player.gwPoints} نقطة.",
                            player = player,
                            channelId = NotificationChannels.LIVE_MATCHES_AND_GOALS,
                            markPlayerPushDedupe = true
                        )
                    )
                } else if (sameGameweek && player.assists > oldAssists &&
                    !FawrikaFirebaseMessagingService.wasPlayerRecentlyNotified(context, player.id)
                ) {
                    val assistsDiff = player.assists - oldAssists
                    val assistWord = if (assistsDiff > 1) "$assistsDiff أسيست" else "أسيست"
                    pendingNotifications.add(
                        PendingNotification(
                            title = "🎯 أسيست لـ ${player.name}!",
                            message = "صنع ${player.name} $assistWord! نقاطه في الجولة الآن: ${player.gwPoints} نقطة.",
                            player = player,
                            channelId = NotificationChannels.LIVE_MATCHES_AND_GOALS,
                            markPlayerPushDedupe = true
                        )
                    )
                }

                // بونص: مرة واحدة بس لكل لاعب في الجولة، وبعد ما كل ماتشات فريقه تخلص (القيمة النهائية).
                val bonusReady = sameGameweek && player.gwBonus > 0 &&
                    bonusKey !in bonusNotified &&
                    teamFinished
                if (bonusReady) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = "⭐ نقاط بونص لـ ${player.name}!",
                            message = "حصل ${player.name} على +${player.gwBonus} نقاط بونص! نقاطه في الجولة الآن: ${player.gwPoints} pts",
                            player = player,
                            bonusKey = bonusKey
                        )
                    )
                } else if (sameGameweek && player.gwBonus <= oldBonus && player.gwPoints > oldGwPts && player.goalsScored == oldGoals && player.assists == oldAssists) {
                    val diff = player.gwPoints - oldGwPts
                    pendingNotifications.add(
                        PendingNotification(
                            title = "📈 زيادة نقاط لـ ${player.name}",
                            message = "ارتفعت نقاط ${player.name} بمقدار +$diff لتصبح ${player.gwPoints} نقطة في هذه الجولة!",
                            player = player
                        )
                    )
                }
            }
        }

        val newSnapshot = JSONObject().apply {
            put("goals", player.goalsScored)
            put("assists", player.assists)
            put("bonus", player.gwBonus)
            put("gwPts", player.gwPoints)
            put("gwId", currentGwId ?: oldObj?.optInt("gwId", -1) ?: -1)
            put("news", currentNews)
            put("nowCost", player.nowCost)
            put("priceAlertDate", lastPriceAlertDate)
        }
        pendingSnapshots[key] = newSnapshot.toString()
    }

    val failedPlayerKeys = mutableSetOf<String>()
    pendingNotifications.forEach { notif ->
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = notif.title,
            message = notif.message,
            player = notif.player,
            channelId = notif.channelId
        )
        if (!sent && notif.player != null) {
            failedPlayerKeys.add("player_${notif.player.id}")
        }
        if (sent && notif.bonusKey != null) newBonusNotified.add(notif.bonusKey)
        if (sent && notif.markPlayerPushDedupe && notif.player != null) {
            FawrikaFirebaseMessagingService.markPlayerNotified(context, notif.player.id)
        }
    }

    val summarySent = sendPriceSummary(context, risers, fallers)
    if (!summarySent) {
        (risers + fallers).forEach { failedPlayerKeys.add("player_${it.id}") }
    }

    // 4. نحفظ فقط الـ Snapshots اللي اتبعتت بنجاح (أو اللي مكنش ليها إشعار)
    val mergedBonus = if (newBonusNotified.isNotEmpty()) HashSet(bonusNotified + newBonusNotified) else null
    AppDataStores.notifSnapshots.editSync(context) { mutable ->
        pendingSnapshots.forEach { (key, jsonValue) ->
            if (key !in failedPlayerKeys) {
                mutable[stringPreferencesKey(key)] = jsonValue
            }
        }
        if (mergedBonus != null) {
            mutable[KEY_BONUS_NOTIFIED] = mergedBonus
        }
    }

    if (detectedAnyPriceChange && failedPlayerKeys.isEmpty()) {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val utcDay = utcCal.get(Calendar.YEAR) * 1000 + utcCal.get(Calendar.DAY_OF_YEAR)
        AppDataStores.main.editSync(context) { mutable ->
            mutable[MainPrefsKeys.LAST_PRICE_CHANGE_UTC_DAY] = utcDay
        }
    }
}

fun sendPriceSummary(
    context: Context,
    risers: List<PlayerDto>,
    fallers: List<PlayerDto>
): Boolean {
    fun describe(list: List<PlayerDto>): String {
        val top = list.sortedByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }.take(5)
        val names = top.joinToString("، ") {
            "${it.name} (£${String.format(Locale.ENGLISH, "%.1f", it.nowCost / 10.0)}m)"
        }
        val rest = list.size - top.size
        return if (rest > 0) "$names + $rest آخرين" else names
    }

    var allSent = true
    if (risers.isNotEmpty()) {
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = "📈 ارتفع سعر ${risers.size} لاعب",
            message = describe(risers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
        if (!sent) allSent = false
    }
    if (fallers.isNotEmpty()) {
        val sent = FplNotificationHelper.sendNotification(
            context = context,
            title = "📉 انخفض سعر ${fallers.size} لاعب",
            message = describe(fallers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
        if (!sent) allSent = false
    }
    return allSent
}
