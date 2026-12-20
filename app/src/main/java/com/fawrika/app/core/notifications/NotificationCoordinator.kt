// ==========================================
// File: NotificationCoordinator.kt
// ==========================================

package com.fawrika.app.core.notifications

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.MainPrefsKeys
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.data.cacheMyTeamIds
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.network.FplNativeNetwork
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NotificationCoordinator {
    suspend fun evaluate(
        context: Context,
        players: List<PlayerDto>,
        currentGwId: Int,
        fetchMissingTeamIds: Boolean
    ) = withContext(Dispatchers.Default) {
        val prefs = AppDataStores.main.awaitLoaded(context)
        val userPrefs = UserPrefs(context).apply { awaitLoaded() }

        val myTeamAlertsEnabled = userPrefs.myTeamNotificationsEnabled
        val allPricesEnabled = userPrefs.allPricesNotificationsEnabled
        val watchedIds = userPrefs.watchedPlayerIds
        val favoriteIds = userPrefs.favoriteIds
        val managerId = userPrefs.savedManagerId

        val myTeamIds: Set<Int> =
            if (myTeamAlertsEnabled && managerId != null) {
                val key = MainPrefsKeys.cachedTeamIdsKey(managerId, currentGwId)
                val cached = prefs[key].orEmpty()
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

        val finishedTeamIds: Set<Int>? = if (currentGwId > 0) {
            try {
                val fixtures = FixturesRepository.getGameweek(currentGwId)
                val teamIds = (fixtures.map { it.teamH } + fixtures.map { it.teamA }).toSet()
                teamIds.filter { tId ->
                    val teamFixes = fixtures.filter { it.teamH == tId || it.teamA == tId }
                    teamFixes.isNotEmpty() && teamFixes.all { it.finished || it.finishedProvisional }
                }.toSet()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } else null

        evaluateAndSendNotifications(
            context = context,
            freshPlayers = players,
            myTeamIds = myTeamIds,
            watchedIds = watchedIds,
            favoriteIds = favoriteIds,
            trackAllPlayersPrices = allPricesEnabled,
            currentGwId = currentGwId,
            finishedTeamIds = finishedTeamIds
        )
    }
}

/**
 * المفتاح مربوط بالجولة (cached_team_ids_{manager}_gw_{gw})، فأول كل جولة بيبقى فاضي.
 * بترجع آخر لاعبين محفوظين لنفس المدير من أي جولة عشان تنبيهات الفريق ما تتوقفش صامتة.
 */
private fun latestCachedTeamIds(prefs: Preferences, managerId: Int): Set<Int> {
    val prefix = "${MainPrefsKeys.CACHED_TEAM_IDS_PREFIX}${managerId}_gw_"
    val newestKeyName = prefs.asMap().keys
        .map { it.name }
        .filter { it.startsWith(prefix) }
        .mapNotNull { key -> key.removePrefix(prefix).toIntOrNull()?.let { gw -> gw to key } }
        .maxByOrNull { it.first }
        ?.second
        ?: return emptySet()
    return prefs[stringSetPreferencesKey(newestKeyName)].orEmpty()
        .mapNotNull { it.toIntOrNull() }
        .toSet()
}
