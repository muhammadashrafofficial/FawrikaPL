// ==========================================
// File: UserPrefs.kt
// ==========================================

package com.fawrika.app.core.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fawrika.app.core.model.PlayerBoardDto
import com.fawrika.app.core.model.validManagerId
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

private object K {
    val managerId = intPreferencesKey("saved_manager_id")
    val managerIdLong = longPreferencesKey("saved_manager_id")
    val managerIdString = stringPreferencesKey("saved_manager_id")
    val favorites = stringSetPreferencesKey("favorite_player_ids")
    val watched = stringSetPreferencesKey("watched_player_ids")
    val boards = stringPreferencesKey("saved_player_boards")
    val notifyMyTeam = booleanPreferencesKey("notify_my_team_enabled")
    val notifyPrices = booleanPreferencesKey("notify_all_prices_enabled")
    val notifyDeadline = booleanPreferencesKey("notify_deadline_enabled")
    val transferPlan = stringPreferencesKey("saved_transfer_plan")
    val latestSquadCache = stringSetPreferencesKey("latest_squad_cache")
}

/**
 * المصدر الموحد الوحيد لقراءة وكتابة بيانات المستخدم عبر كل طبقات التطبيق باستخدام Jetpack DataStore.
 *
 * التهيئة تتم في الخلفية على Dispatchers.IO بدون حجب الخيط الرئيسي (بدون runBlocking)،
 * مع إتاحة [awaitLoaded] للكوروتينات للانتظار اللطيف عند الإقلاع البارد.
 */
class UserPrefs(context: Context) {

    private val appContext = context.applicationContext
    private val gson = Gson()

    init {
        AppDataStores.main.preload(appContext)
    }

    val isLoaded: Boolean
        get() = AppDataStores.main.isLoaded

    suspend fun awaitLoaded() {
        AppDataStores.main.awaitLoaded(appContext)
    }

    // ---------- القراءة والكتابة ----------

    private val cache: Preferences
        get() = AppDataStores.main.read(appContext)

    private fun write(block: (MutablePreferences) -> Unit) {
        AppDataStores.main.editAsync(appContext, block)
    }

    var savedManagerId: Int?
        get() {
            val p = cache
            val current = p[K.managerId]
                ?: p[K.managerIdLong]?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
                ?: p[K.managerIdString]?.toIntOrNull()
                ?: -1
            if (current > 0) return current
            if (!isLoaded) return null

            for (legacyKey in LEGACY_MANAGER_KEYS) {
                val idInt = p[intPreferencesKey(legacyKey)] ?: -1
                val idStr = if (idInt <= 0) {
                    p[stringPreferencesKey(legacyKey)]?.toIntOrNull() ?: -1
                } else idInt
                if (idStr > 0) {
                    write {
                        it[K.managerId] = idStr
                        it.remove(intPreferencesKey(legacyKey))
                        it.remove(stringPreferencesKey(legacyKey))
                    }
                    return validManagerId(idStr)
                }
            }
            return null
        }
        set(value) {
            write { prefs ->
                LEGACY_MANAGER_KEYS.forEach { legacyKey ->
                    prefs.remove(intPreferencesKey(legacyKey))
                    prefs.remove(stringPreferencesKey(legacyKey))
                }
                if (value != null && value > 0) prefs[K.managerId] = value
                else prefs.remove(K.managerId)
            }
        }

    var favoriteIds: Set<Int>
        get() = readIntSet(K.favorites)
        set(value) = writeIntSet(K.favorites, value)

    var watchedPlayerIds: Set<Int>
        get() = readIntSet(K.watched)
        set(value) = writeIntSet(K.watched, value)

    var myTeamNotificationsEnabled: Boolean
        get() = cache[K.notifyMyTeam] ?: false
        set(value) = write { it[K.notifyMyTeam] = value }

    var allPricesNotificationsEnabled: Boolean
        get() = cache[K.notifyPrices] ?: false
        set(value) = write { it[K.notifyPrices] = value }

    var deadlineNotificationsEnabled: Boolean
        get() = cache[K.notifyDeadline] ?: false
        set(value) = write { it[K.notifyDeadline] = value }

    /**
     * خطة التحويلات المحفوظة (على الورق) عشان تفضل موجودة بعد الخروج من الشاشة أو قفل التطبيق.
     */
    var transferPlan: TransferPlanDraft?
        get() {
            val json = cache[K.transferPlan] ?: return null
            return try {
                gson.fromJson(json, TransferPlanDraft::class.java)
            } catch (_: Exception) {
                null
            }
        }
        set(value) {
            write {
                if (value == null) it.remove(K.transferPlan)
                else it[K.transferPlan] = gson.toJson(value)
            }
        }

    fun loadBoards(): List<PlayerBoardDto> {
        val json = cache[K.boards] ?: return defaultBoards()
        return try {
            gson.fromJson<List<PlayerBoardDto>>(json, boardsType) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveBoards(boards: List<PlayerBoardDto>) = write { it[K.boards] = gson.toJson(boards) }

    // ---------- تنظيف الكاش ----------

    fun clearManagerCache() {
        write { prefs ->
            val keysToRemove = prefs.asMap().keys.filter {
                it.name.startsWith(MainPrefsKeys.CACHED_TEAM_IDS_PREFIX)
            }
            keysToRemove.forEach { prefs.remove(it) }
        }
        AppDataStores.matchAlerts.editAsync(appContext) { prefs ->
            prefs.remove(K.latestSquadCache)
        }
    }

    private fun readIntSet(key: Preferences.Key<Set<String>>): Set<Int> =
        cache[key].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    private fun writeIntSet(key: Preferences.Key<Set<String>>, value: Set<Int>) =
        write { it[key] = value.map { v -> v.toString() }.toSet() }

    private fun defaultBoards() = listOf(
        PlayerBoardDto("captains", "Captain Picks"),
        PlayerBoardDto("differentials", "Differentials"),
        PlayerBoardDto("watchlist", "GW Targets")
    )

    companion object {
        const val PREFS_NAME = "fpl_prefs"
        private val LEGACY_MANAGER_KEYS = listOf(
            "manager_id", "fpl_manager_id", "entry_id", "team_id", "account_code", "last_manager_id"
        )
        private val boardsType = object : TypeToken<List<PlayerBoardDto>>() {}.type

        fun preload(context: Context) = AppDataStores.preloadAll(context.applicationContext)
    }
}

/** مسودة خطة التحويلات: بتتحفظ كـJSON في إعدادات المستخدم. */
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
