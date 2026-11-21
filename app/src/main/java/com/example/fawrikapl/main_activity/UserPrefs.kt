package com.example.fawrikapl.main_activity

import android.content.Context
import androidx.core.content.edit
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * المكان الوحيد اللي بيقرأ ويكتب في "fpl_prefs" الخاصة بالمستخدم.
 * أسماء المفاتيح هي نفسها القديمة، فبيانات المستخدمين الحاليين (والـ Worker) مش هتتأثر.
 */
class UserPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    var savedManagerId: Int?
        get() = prefs.getInt(KEY_MANAGER_ID, -1).takeIf { it > 0 }
        set(value) {
            prefs.edit {
                if (value == null) remove(KEY_MANAGER_ID) else putInt(KEY_MANAGER_ID, value)
            }
        }

    var favoriteIds: Set<Int>
        get() = readIntSet(KEY_FAVORITES)
        set(value) = writeIntSet(KEY_FAVORITES, value)

    var watchedPlayerIds: Set<Int>
        get() = readIntSet(KEY_WATCHED)
        set(value) = writeIntSet(KEY_WATCHED, value)

    var myTeamNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_MY_TEAM, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFY_MY_TEAM, value) }

    var allPricesNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_PRICES, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFY_PRICES, value) }

    var deadlineNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_DEADLINE, false)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFY_DEADLINE, value) }

    fun loadBoards(): List<PlayerBoardDto> {
        val json = prefs.getString(KEY_BOARDS, null) ?: return defaultBoards()
        return try {
            gson.fromJson<List<PlayerBoardDto>>(json, boardsType) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveBoards(boards: List<PlayerBoardDto>) {
        prefs.edit { putString(KEY_BOARDS, gson.toJson(boards)) }
    }

    private fun readIntSet(key: String): Set<Int> =
        prefs.getStringSet(key, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    private fun writeIntSet(key: String, value: Set<Int>) {
        prefs.edit { putStringSet(key, value.map { it.toString() }.toSet()) }
    }

    private fun defaultBoards() = listOf(
        PlayerBoardDto("captains", "Captain Picks"),
        PlayerBoardDto("differentials", "Differentials"),
        PlayerBoardDto("watchlist", "GW Targets")
    )

    private companion object {
        const val PREFS_NAME = "fpl_prefs"
        const val KEY_MANAGER_ID = "saved_manager_id"
        const val KEY_FAVORITES = "favorite_player_ids"
        const val KEY_WATCHED = "watched_player_ids"
        const val KEY_BOARDS = "saved_player_boards"
        const val KEY_NOTIFY_MY_TEAM = "notify_my_team_enabled"
        const val KEY_NOTIFY_PRICES = "notify_all_prices_enabled"
        const val KEY_NOTIFY_DEADLINE = "notify_deadline_enabled"
        val boardsType = object : TypeToken<List<PlayerBoardDto>>() {}.type
    }
}