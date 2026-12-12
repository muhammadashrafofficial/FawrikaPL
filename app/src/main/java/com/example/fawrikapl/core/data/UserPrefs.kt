// ==========================================
// File: UserPrefs.kt
// ==========================================

package com.example.fawrikapl.core.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.fawrikapl.core.model.PlayerBoardDto
import com.example.fawrikapl.core.model.validManagerId
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

// ==========================================
// مخزن إعدادات المستخدم
// ==========================================
// المفاتيح دي بس هي اللي بتتنقل. حالة التشغيل (next_deadline_*, cached_team_ids_*)
// بتفضل في SharedPreferences زي ما هي عشان العامل والريسيفر بيقروها متزامن.

private const val USER_PREFS_STORE_NAME = "fpl_prefs"

private val MIGRATED_KEYS = setOf(
    "saved_manager_id",
    "favorite_player_ids",
    "watched_player_ids",
    "saved_player_boards",
    "notify_my_team_enabled",
    "notify_all_prices_enabled",
    "notify_deadline_enabled",
    "saved_transfer_plan"
)

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = USER_PREFS_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = USER_PREFS_STORE_NAME,
                keysToMigrate = MIGRATED_KEYS
            )
        )
    }
)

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
}

/**
 * المصدر الموحد الوحيد لقراءة وكتابة بيانات المستخدم عبر كل طبقات التطبيق.
 *
 * التهيئة تتم في الخلفية على Dispatchers.IO بدون حجب الخيط الرئيسي (بدون runBlocking)،
 * مع إتاحة [awaitLoaded] للكوروتينات للانتظار اللطيف عند الإقلاع البارد.
 */
class UserPrefs(context: Context) {

    private val appContext = context.applicationContext

    // لسه بنستخدمها لحالة التشغيل القديمة (cached_team_ids) وللمفاتيح القديمة
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    init {
        ensureStarted(appContext)
    }

    val isLoaded: Boolean
        get() = initDeferred.isCompleted

    suspend fun awaitLoaded() {
        initDeferred.await()
    }

    // ---------- القراءة والكتابة ----------

    private val cache: Preferences
        get() = sharedCache

    private fun write(block: (MutablePreferences) -> Unit) {
        inFlightWrites.incrementAndGet()
        synchronized(cacheLock) {
            val mutable = sharedCache.toMutablePreferences()
            block(mutable)
            sharedCache = mutable
        }
        writeScope.launch {
            try {
                val committed = appContext.userPrefsDataStore.edit { block(it) }
                synchronized(cacheLock) {
                    if (inFlightWrites.decrementAndGet() == 0) {
                        sharedCache = committed
                    }
                }
            } catch (e: Exception) {
                inFlightWrites.decrementAndGet()
                Log.w(TAG, "Failed to persist UserPrefs update", e)
            }
        }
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

            val legacyId = migrateLegacyManagerId()
            if (legacyId > 0) write { it[K.managerId] = legacyId }
            return validManagerId(legacyId)
        }
        set(value) {
            clearLegacyManagerIds()
            write {
                if (value != null && value > 0) it[K.managerId] = value
                else it.remove(K.managerId)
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

    fun saveBoards(boards: List<PlayerBoardDto>) {
        write { it[K.boards] = gson.toJson(boards) }
    }

    // ---------- تنظيف الكاش القديم (لسه في SharedPreferences) ----------

    fun clearManagerCache() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("cached_team_ids_") }.forEach { editor.remove(it) }
        editor.apply()

        appContext.getSharedPreferences("fawrika_match_alerts", Context.MODE_PRIVATE)
            .edit().remove("latest_squad_cache").apply()
    }

    private fun clearLegacyManagerIds() {
        for (name in listOf(PREFS_NAME, "fawrika_prefs", "fawrika_match_alerts_prefs", "${appContext.packageName}_preferences")) {
            val editor = appContext.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            listOf("manager_id", "fpl_manager_id", "entry_id", "team_id", "account_code", "last_manager_id")
                .forEach { editor.remove(it) }
            editor.apply()
        }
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
                    targetPrefs.edit().remove(key).apply()
                    return idStr
                }
            }
        }
        return -1
    }

    private fun readIntSet(key: Preferences.Key<Set<String>>): Set<Int> =
        cache[key].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()

    private fun writeIntSet(key: Preferences.Key<Set<String>>, value: Set<Int>) {
        write { it[key] = value.map { v -> v.toString() }.toSet() }
    }

    private fun defaultBoards() = listOf(
        PlayerBoardDto("captains", "Captain Picks"),
        PlayerBoardDto("differentials", "Differentials"),
        PlayerBoardDto("watchlist", "GW Targets")
    )

    companion object {
        private const val TAG = "UserPrefs"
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

        // كاش واحد مشترك بين كل النسخ من الكلاس يتم تحميله في الخلفية بدون حجب الخيط الرئيسي
        private val writeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val cacheLock = Any()
        private val inFlightWrites = AtomicInteger(0)
        private val initDeferred = CompletableDeferred<Unit>()

        @Volatile
        private var sharedCache: Preferences = emptyPreferences()

        @Volatile
        private var started = false

        fun preload(context: Context) {
            ensureStarted(context.applicationContext)
        }

        private fun ensureStarted(context: Context) {
            if (started) return
            synchronized(this) {
                if (started) return
                started = true
                val ctx = context.applicationContext
                writeScope.launch {
                    try {
                        ctx.userPrefsDataStore.data
                            .catch { e ->
                                if (e is IOException) emit(emptyPreferences()) else throw e
                            }
                            .collect { prefsFromDisk ->
                                synchronized(cacheLock) {
                                    if (inFlightWrites.get() == 0) {
                                        sharedCache = prefsFromDisk
                                    }
                                }
                                initDeferred.complete(Unit)
                            }
                    } catch (e: Exception) {
                        Log.w(TAG, "UserPrefs initial DataStore load failed", e)
                        initDeferred.complete(Unit)
                    }
                }
            }
        }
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
