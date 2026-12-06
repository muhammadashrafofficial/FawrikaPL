// ==========================================
// File: NotificationCoordinator.kt
// ==========================================

package com.example.fawrikapl.core.notification

import android.content.Context
import android.content.SharedPreferences
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.data.cacheMyTeamIds
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NotificationCoordinator {
    suspend fun evaluate(
        context: Context,
        players: List<PlayerDto>,
        currentGwId: Int,
        fetchMissingTeamIds: Boolean
    ) = withContext(Dispatchers.Default) {
        val prefs = context.getSharedPreferences("fpl_prefs", Context.MODE_PRIVATE)

        val myTeamAlertsEnabled = prefs.getBoolean("notify_my_team_enabled", false)
        val allPricesEnabled = prefs.getBoolean("notify_all_prices_enabled", false)
        val watchedIds = prefs.getStringSet("watched_player_ids", emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }.toSet()
        val favoriteIds = prefs.getStringSet("favorite_player_ids", emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }.toSet()
        val managerId = UserPrefs(context).savedManagerId

        val myTeamIds: Set<Int> =
            if (myTeamAlertsEnabled && managerId != null) {
                val key = "cached_team_ids_${managerId}_gw_$currentGwId"
                val cached = prefs.getStringSet(key, null).orEmpty()
                    .mapNotNull { it.toIntOrNull() }.toSet()
                when {
                    cached.isNotEmpty() -> cached
                    fetchMissingTeamIds -> {
                        val (_, picks) = FplNativeNetwork.fetchManagerAndPicks(managerId, currentGwId)
                        cacheMyTeamIds(context, managerId, currentGwId, picks)
                        picks.map { it.playerId }.toSet()
                    }
                    else -> latestCachedTeamIds(prefs, managerId)
                }
            } else emptySet()

        // إشعارات الفريق مفعّلة ومعرفناش اللاعبين: منسجلش snapshot للفريق،
        // بس مانمنعش تنبيهات الأسعار أو اللاعبين المتابعين/المفضلة لو دول السبب الوحيد للتقييم.
        if (myTeamAlertsEnabled && myTeamIds.isEmpty() &&
            watchedIds.isEmpty() && favoriteIds.isEmpty() && !allPricesEnabled
        ) return@withContext

        evaluateAndSendNotifications(
            context = context,
            freshPlayers = players,
            myTeamIds = myTeamIds,
            watchedIds = watchedIds,
            favoriteIds = favoriteIds,
            trackAllPlayersPrices = allPricesEnabled,
            currentGwId = currentGwId
        )
    }
}

/**
 * المفتاح مربوط بالجولة (cached_team_ids_{manager}_gw_{gw})، فأول كل جولة بيبقى فاضي.
 * بترجع آخر لاعبين محفوظين لنفس المدير من أي جولة عشان تنبيهات الفريق ما تتوقفش صامتة.
 */
private fun latestCachedTeamIds(prefs: SharedPreferences, managerId: Int): Set<Int> {
    val prefix = "cached_team_ids_${managerId}_gw_"
    val newestKey = prefs.all.keys
        .filter { it.startsWith(prefix) }
        .mapNotNull { key -> key.removePrefix(prefix).toIntOrNull()?.let { gw -> gw to key } }
        .maxByOrNull { it.first }
        ?.second
        ?: return emptySet()
    return prefs.getStringSet(newestKey, null).orEmpty()
        .mapNotNull { it.toIntOrNull() }
        .toSet()
}
