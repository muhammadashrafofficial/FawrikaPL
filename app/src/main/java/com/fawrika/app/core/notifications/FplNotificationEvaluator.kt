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
import com.fawrika.app.core.localization.tr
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
    val playerPushEventType: String? = null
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

    val ukCycleFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("Europe/London")
    }
    // طرح ساعتين يوحّد تاريخ الدورة قبل وبعد منتصف الليل حتى موعد التحديث الرسمي 01:30 UK
    val todayDateKey = ukCycleFormat.format(Date(System.currentTimeMillis() - 2 * 60 * 60 * 1000L))
    val dedicatedPriceAlertsEnabled = FplAlertNotificationHelper.isPriceAlertsEnabled(context)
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
        val isInjuredNow = player.status != "a"
        val isPriorityPlayer = player.id in priorityIds
        val isPointsAndInjuryWatched = player.id in myTeamIds || player.id in watchedIds

        val netTransfers = player.transfersInEvent - player.transfersOutEvent
        val own = (player.ownership.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.5)
        val priceTargetPercent = if (netTransfers >= 0) {
            val threshold = (maxNetRise * 0.62) + (own * 900.0)
            ((netTransfers / threshold) * 100.0).coerceIn(0.0, 130.0)
        } else {
            val injuryFactor = if (isInjuredNow && currentNews.isNotEmpty()) 1.25 else 1.0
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
            val oldGwPts = oldObj.optInt("gwPts", player.gwPoints)
            val oldNews = oldObj.optString("news", "")
            val oldStatus = oldObj.optString("status", if (oldNews.isNotEmpty()) "d" else player.status)
            val oldNowCost = oldObj.optInt("nowCost", player.nowCost)
            lastPriceAlertDate = oldObj.optString("priceAlertDate", "")
            val wasInjured = oldStatus != "a"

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
                val diffStr = String.format(Locale.ENGLISH, "%.1f", diff)
                val newPriceStr = String.format(Locale.ENGLISH, "%.1f", newPrice)
                val oldPriceStr = String.format(Locale.ENGLISH, "%.1f", oldPrice)
                val tag = if (player.id in myTeamIds) tr(context, " (في تشكيلتك)", " (In Your Squad)") else ""

                if (player.nowCost > oldNowCost) {
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "📈 ارتفاع سعر ${player.name}$tag", "📈 Price Rise: ${player.name}$tag"),
                            message = tr(
                                context,
                                "ارتفع سعر ${player.name} بمقدار +£${diffStr}m ليصبح £${newPriceStr}m (كان £${oldPriceStr}m).",
                                "${player.name} rose by +£${diffStr}m to £${newPriceStr}m (was £${oldPriceStr}m)."
                            ),
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                } else {
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "📉 انخفاض سعر ${player.name}$tag", "📉 Price Fall: ${player.name}$tag"),
                            message = tr(
                                context,
                                "انخفض سعر ${player.name} بمقدار -£${diffStr}m ليصبح £${newPriceStr}m (كان £${oldPriceStr}m).",
                                "${player.name} dropped by -£${diffStr}m to £${newPriceStr}m (was £${oldPriceStr}m)."
                            ),
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                }
            }

            if (!dedicatedPriceAlertsEnabled && isPriorityPlayer && lastPriceAlertDate != todayDateKey) {
                if (priceTargetPercent >= 95.0 && player.priceChangeEvent < 3) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) + 0.1)
                    val pctStr = String.format(Locale.ENGLISH, "%.0f", priceTargetPercent)
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "🔥 ${player.name} على وشك الزيادة الليلة!", "🔥 ${player.name} is close to rising tonight!"),
                            message = tr(
                                context,
                                "وصل مؤشر ${player.name} إلى +${pctStr}% ومن المتوقع ارتفاع سعره إلى £${expectedPrice}m!",
                                "${player.name} reached +${pctStr}% and is expected to rise to £${expectedPrice}m!"
                            ),
                            player = player,
                            channelId = NotificationChannels.PRICE_CHANGES
                        )
                    )
                    lastPriceAlertDate = todayDateKey
                } else if (priceTargetPercent <= -95.0 && player.priceChangeEvent > -3) {
                    val expectedPrice =
                        String.format(Locale.ENGLISH, "%.1f", (player.nowCost / 10.0) - 0.1)
                    val pctStr = String.format(Locale.ENGLISH, "%.0f", priceTargetPercent)
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "⚠️ تحذير: سعر ${player.name} سينخفض الليلة!", "⚠️ Warning: ${player.name} is set to fall tonight!"),
                            message = tr(
                                context,
                                "وصل مؤشر ${player.name} إلى ${pctStr}% ومن المتوقع هبوط سعره إلى £${expectedPrice}m.",
                                "${player.name} reached ${pctStr}% and is expected to drop to £${expectedPrice}m."
                            ),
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
                            title = tr(context, "✅ اللاعب أصبح متاحاً: ${player.name}", "✅ Player Available: ${player.name}"),
                            message = tr(
                                context,
                                "تعافى ${player.name} من الإصابة وأصبح جاهزاً للمشاركة (السعر: £${player.nowCost / 10.0}m)!",
                                "${player.name} recovered and is available to play (Price: £${player.nowCost / 10.0}m)!"
                            ),
                            player = player,
                            channelId = NotificationChannels.INJURIES_AND_NEWS
                        )
                    )
                } else if ((!wasInjured && isInjuredNow) ||
                    (wasInjured && isInjuredNow && player.status != oldStatus)
                ) {
                    val detail = currentNews.ifBlank { player.status }
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "⚠️ تنبيه إصابة / غياب: ${player.name}", "⚠️ Injury / Absence Alert: ${player.name}"),
                            message = tr(
                                context,
                                "تحديث حالة ${player.name}: $detail",
                                "${player.name} status update: $detail"
                            ),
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

                // الأهداف تأتي من السيرفر (FCM) فقط لتجنب تكرار الإشعار؛ أبقينا التنبيه الاحتياطي للأسيست فقط
                if (sameGameweek && player.assists > oldAssists &&
                    !FawrikaFirebaseMessagingService.wasPlayerRecentlyNotified(context, player.id, "assist")
                ) {
                    val assistsDiff = player.assists - oldAssists
                    val assistWordAr = if (assistsDiff > 1) "$assistsDiff أسيست" else "أسيست"
                    val assistWordEn = if (assistsDiff > 1) "$assistsDiff assists" else "an assist"
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "🎯 أسيست لـ ${player.name}!", "🎯 Assist for ${player.name}!"),
                            message = tr(
                                context,
                                "صنع ${player.name} $assistWordAr! نقاطه في الجولة الآن: ${player.gwPoints} نقطة.",
                                "${player.name} provided $assistWordEn! GW points now: ${player.gwPoints} pts."
                            ),
                            player = player,
                            channelId = NotificationChannels.LIVE_MATCHES_AND_GOALS,
                            playerPushEventType = "assist"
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
                            title = tr(context, "⭐ نقاط بونص لـ ${player.name}!", "⭐ Bonus Points for ${player.name}!"),
                            message = tr(
                                context,
                                "حصل ${player.name} على +${player.gwBonus} نقاط بونص! نقاطه في الجولة الآن: ${player.gwPoints} نقطة",
                                "${player.name} earned +${player.gwBonus} bonus points! GW points now: ${player.gwPoints} pts"
                            ),
                            player = player,
                            bonusKey = bonusKey
                        )
                    )
                } else if (sameGameweek && player.gwPoints > oldGwPts && player.goalsScored == oldGoals && player.assists == oldAssists) {
                    val diff = player.gwPoints - oldGwPts
                    pendingNotifications.add(
                        PendingNotification(
                            title = tr(context, "📈 زيادة نقاط لـ ${player.name}", "📈 Points Update for ${player.name}"),
                            message = tr(
                                context,
                                "ارتفعت نقاط ${player.name} بمقدار +$diff لتصبح ${player.gwPoints} نقطة في هذه الجولة!",
                                "${player.name} gained +$diff pts, now on ${player.gwPoints} pts this gameweek!"
                            ),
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
            put("status", player.status)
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
        if (sent && notif.playerPushEventType != null && notif.player != null) {
            FawrikaFirebaseMessagingService.markPlayerNotified(context, notif.player.id, notif.playerPushEventType)
        }
    }

    val (risersSent, fallersSent) = sendPriceSummaryDetailed(context, risers, fallers)
    if (!risersSent) {
        risers.forEach { failedPlayerKeys.add("player_${it.id}") }
    }
    if (!fallersSent) {
        fallers.forEach { failedPlayerKeys.add("player_${it.id}") }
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
        val ukCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/London"))
        val ukDay = ukCal.get(Calendar.YEAR) * 1000 + ukCal.get(Calendar.DAY_OF_YEAR)
        AppDataStores.main.editSync(context) { mutable ->
            mutable[MainPrefsKeys.LAST_PRICE_CHANGE_UTC_DAY] = ukDay
        }
    }
}

private fun sendPriceSummaryDetailed(
    context: Context,
    risers: List<PlayerDto>,
    fallers: List<PlayerDto>
): Pair<Boolean, Boolean> {
    fun describe(list: List<PlayerDto>): String {
        val top = list.sortedByDescending { it.ownership.toDoubleOrNull() ?: 0.0 }.take(5)
        val sep = tr(context, "، ", ", ")
        val names = top.joinToString(sep) {
            "${it.name} (£${String.format(Locale.ENGLISH, "%.1f", it.nowCost / 10.0)}m)"
        }
        val rest = list.size - top.size
        return if (rest > 0) tr(context, "$names + $rest آخرين", "$names + $rest more") else names
    }

    val risersSent = if (risers.isNotEmpty()) {
        FplNotificationHelper.sendNotification(
            context = context,
            title = tr(context, "📈 ارتفع سعر ${risers.size} لاعب", "📈 ${risers.size} Player Price Rises"),
            message = describe(risers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
    } else true

    val fallersSent = if (fallers.isNotEmpty()) {
        FplNotificationHelper.sendNotification(
            context = context,
            title = tr(context, "📉 انخفض سعر ${fallers.size} لاعب", "📉 ${fallers.size} Player Price Falls"),
            message = describe(fallers),
            channelId = NotificationChannels.PRICE_CHANGES
        )
    } else true

    return risersSent to fallersSent
}

fun sendPriceSummary(
    context: Context,
    risers: List<PlayerDto>,
    fallers: List<PlayerDto>
): Boolean {
    val (risersSent, fallersSent) = sendPriceSummaryDetailed(context, risers, fallers)
    return risersSent && fallersSent
}
