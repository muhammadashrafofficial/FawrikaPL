// ==========================================
// File: NotificationCoordinator.kt
// ==========================================

package com.example.fawrikapl.core.notification

import android.content.Context
import com.example.fawrikapl.core.data.cacheMyTeamIds
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.network.FplNativeNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NotificationCoordinator {

    /**
     * @param fetchMissingTeamIds لو true ولاعبي الفريق مش متخزنين، يجيبهم من الشبكة (للـ Worker).
     *        لو false ومش متخزنين، يتخطى التقييم عشان ما نستهلكش الـ snapshot من غير ما نبعت.
     */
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
        val managerId = prefs.getInt("saved_manager_id", -1).takeIf { it > 0 }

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
                    else -> emptySet()
                }
            } else emptySet()

        // إشعارات الفريق مفعّلة ومعرفناش اللاعبين: نسيب الـ snapshot لمرة جاية
        if (myTeamAlertsEnabled && myTeamIds.isEmpty()) return@withContext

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
