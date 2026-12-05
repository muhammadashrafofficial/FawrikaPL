// ==========================================
// File: UserPrefs.kt
// ==========================================

package com.example.fawrikapl.core.data

import android.content.Context
import androidx.core.content.edit
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.validManagerId
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * المصدر الموحد الوحيد لقراءة وكتابة بيانات المستخدم في "fpl_prefs" عبر كل طبقات التطبيق.
 */
class UserPrefs(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    var savedManagerId: Int?
        get() {
            val current = when (val stored = prefs.all[KEY_MANAGER_ID]) {
                is Int -> stored
                is Long -> stored.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt() ?: -1
                is String -> stored.toIntOrNull() ?: -1
                else -> -1
            }
            if (current > 0) {
                if (prefs.all[KEY_MANAGER_ID] !is Int) prefs.edit { putInt(KEY_MANAGER_ID, current) }
                return current
            }

            val legacyId = migrateLegacyManagerId()
            if (legacyId > 0) {
                prefs.edit { putInt(KEY_MANAGER_ID, legacyId) }
            }
            return validManagerId(legacyId)
        }
        set(value) {
            clearLegacyManagerIds()
            prefs.edit {
                if (value != null && value > 0) putInt(KEY_MANAGER_ID, value)
                else remove(KEY_MANAGER_ID)
            }
        }

    private fun clearLegacyManagerIds() {
        for (name in listOf(PREFS_NAME, "fawrika_prefs", "fawrika_match_alerts_prefs", "${appContext.packageName}_preferences")) {
            appContext.getSharedPreferences(name, Context.MODE_PRIVATE).edit {
                listOf("manager_id", "fpl_manager_id", "entry_id", "team_id", "account_code", "last_manager_id").forEach { remove(it) }
            }
        }
    }

    fun clearManagerCache() {
        prefs.edit {
            prefs.all.keys.filter { it.startsWith("cached_team_ids_") }.forEach { remove(it) }
        }
        appContext.getSharedPreferences("fawrika_match_alerts", Context.MODE_PRIVATE)
            .edit { remove("latest_squad_cache") }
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

    /**
     * خطة التحويلات المحفوظة (على الورق) عشان تفضل موجودة بعد الخروج من الشاشة أو قفل التطبيق.
     */
    var transferPlan: TransferPlanDraft?
        get() {
            val json = prefs.getString(KEY_TRANSFER_PLAN, null) ?: return null
            return try {
                gson.fromJson(json, TransferPlanDraft::class.java)
            } catch (_: Exception) {
                null
            }
        }
        set(value) {
            prefs.edit {
                if (value == null) remove(KEY_TRANSFER_PLAN)
                else putString(KEY_TRANSFER_PLAN, gson.toJson(value))
            }
        }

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

    /**
     * فحص المفاتيح والملفات القديمة لمرة واحدة فقط وترحيلها للمفتاح الموحد وحذف القديم.
     */
    private fun migrateLegacyManagerId(): Int {
        val legacyKeys = listOf("manager_id", "fpl_manager_id", "entry_id", "team_id", "account_code", "last_manager_id")
        val legacyPrefsNames = listOf(PREFS_NAME, "fawrika_prefs", "fawrika_match_alerts_prefs", "${appContext.packageName}_preferences")

        for (fileName in legacyPrefsNames) {
            val targetPrefs = if (fileName == PREFS_NAME) prefs
            else appContext.getSharedPreferences(fileName, Context.MODE_PRIVATE)

            for (key in legacyKeys) {
                val idInt = runCatching { targetPrefs.getInt(key, -1) }.getOrDefault(-1)
                val idStr = if (idInt <= 0) {
                    runCatching { targetPrefs.getString(key, null)?.toIntOrNull() ?: -1 }.getOrDefault(-1)
                } else idInt

                if (idStr > 0) {
                    targetPrefs.edit { remove(key) }
                    return idStr
                }
            }
        }
        return -1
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

    companion object {
        const val PREFS_NAME = "fpl_prefs"
        const val KEY_MANAGER_ID = "saved_manager_id"
        const val KEY_FAVORITES = "favorite_player_ids"
        const val KEY_WATCHED = "watched_player_ids"
        const val KEY_BOARDS = "saved_player_boards"
        const val KEY_NOTIFY_MY_TEAM = "notify_my_team_enabled"
        const val KEY_NOTIFY_PRICES = "notify_all_prices_enabled"
        const val KEY_NOTIFY_DEADLINE = "notify_deadline_enabled"
        const val KEY_TRANSFER_PLAN = "saved_transfer_plan"
        private val boardsType = object : TypeToken<List<PlayerBoardDto>>() {}.type
    }
}

/** مسودة خطة التحويلات: بتتحفظ كـJSON في fpl_prefs. */
data class TransferPlanDraft(
    val managerId: Int,
    val gw: Int,
    val freeTransfers: Int,
    val moves: List<TransferPlanDraftMove> = emptyList()
)

/** تحويل واحد في المسودة: اللاعب الخارج والبديل (لو اتختار). */
data class TransferPlanDraftMove(
    val outId: Int,
    val inId: Int? = null
)
