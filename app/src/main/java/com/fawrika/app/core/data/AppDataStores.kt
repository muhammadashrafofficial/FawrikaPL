package com.fawrika.app.core.data

import android.content.Context
import android.os.Looper
import android.util.Log
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private const val USER_PREFS_STORE_NAME = "fpl_prefs"
private const val MATCH_ALERTS_STORE_NAME = "fawrika_match_alerts_prefs"
private const val LEGACY_MATCH_ALERTS_CACHE_NAME = "fawrika_match_alerts"
private const val SMART_ALERTS_STORE_NAME = "fpl_smart_alerts_prefs"
private const val PUSH_DEDUPE_STORE_NAME = "fawrika_push_dedupe"
private const val NOTIF_SNAPSHOTS_STORE_NAME = "fpl_notif_snapshots"
private const val PLANNER_DRAFT_STORE_NAME = "fawrika_multi_gw_planner"
private const val LIVE_WIDGET_STORE_NAME = "fawrikapl_live_widget_prefs"

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = USER_PREFS_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = USER_PREFS_STORE_NAME
            )
        )
    }
)

val Context.matchAlertsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = MATCH_ALERTS_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = MATCH_ALERTS_STORE_NAME
            ),
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_MATCH_ALERTS_CACHE_NAME
            )
        )
    }
)

val Context.smartAlertsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SMART_ALERTS_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = SMART_ALERTS_STORE_NAME
            )
        )
    }
)

val Context.pushDedupeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PUSH_DEDUPE_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = PUSH_DEDUPE_STORE_NAME
            )
        )
    }
)

val Context.notifSnapshotsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = NOTIF_SNAPSHOTS_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = NOTIF_SNAPSHOTS_STORE_NAME
            )
        )
    }
)

val Context.plannerDraftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = PLANNER_DRAFT_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = PLANNER_DRAFT_STORE_NAME
            )
        )
    }
)

val Context.liveWidgetDataStore: DataStore<Preferences> by preferencesDataStore(
    name = LIVE_WIDGET_STORE_NAME,
    produceMigrations = { context ->
        listOf<DataMigration<Preferences>>(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LIVE_WIDGET_STORE_NAME
            )
        )
    }
)

object MainPrefsKeys {
    val APP_THEME_MODE = intPreferencesKey("app_theme_mode")
    val FDR_PALETTE_MODE = intPreferencesKey("fdr_palette_mode")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val NEXT_DEADLINE_GW_ID = intPreferencesKey("next_deadline_gw_id")
    val NEXT_DEADLINE_ISO = stringPreferencesKey("next_deadline_iso")
    val LAST_ALERTED_DEADLINE_GW = intPreferencesKey("last_alerted_deadline_gw")
    val WORKER_LAST_FULL_SYNC_MS = longPreferencesKey("worker_last_full_sync_ms")
    val LAST_PRICE_CHANGE_UTC_DAY = intPreferencesKey("last_price_change_utc_day")
    const val CACHED_TEAM_IDS_PREFIX = "cached_team_ids_"

    fun cachedTeamIdsKey(managerId: Int, gwId: Int) =
        stringSetPreferencesKey("${CACHED_TEAM_IDS_PREFIX}${managerId}_gw_$gwId")
}

/**
 * غلاف خفيف وآمن للخيوط فوق Jetpack DataStore<Preferences>:
 * - يحمّل البيانات في الخلفية على Dispatchers.IO بدون حجب الخيط الرئيسي (بدون ANR).
 * - يضمن للخيوط الخلفية (WorkManager / FCM / BroadcastReceiver) قراءة وحفظ متزامن ومؤكد على القرص.
 * - يُحدّث الذاكرة فورياً عند الكتابة ويُخطر المستمعين (مثل الثيم واللغة) عند اكتمال التحميل.
 */
class CachedDataStore(
    private val tag: String,
    private val storeProvider: (Context) -> DataStore<Preferences>
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheLock = Any()
    private val inFlightWrites = AtomicInteger(0)
    private val initDeferred = CompletableDeferred<Unit>()
    private val listeners = CopyOnWriteArrayList<(Preferences) -> Unit>()

    @Volatile
    private var cache: Preferences = emptyPreferences()

    @Volatile
    private var started = false

    val isLoaded: Boolean
        get() = initDeferred.isCompleted

    fun addListener(listener: (Preferences) -> Unit) {
        listeners.add(listener)
        if (initDeferred.isCompleted) {
            listener(cache)
        }
    }

    fun preload(context: Context) {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            val appCtx = context.applicationContext
            scope.launch {
                try {
                    storeProvider(appCtx).data
                        .catch { e ->
                            if (e is IOException) emit(emptyPreferences()) else throw e
                        }
                        .collect { prefsFromDisk ->
                            var updated = false
                            synchronized(cacheLock) {
                                if (inFlightWrites.get() == 0) {
                                    cache = prefsFromDisk
                                    updated = true
                                }
                            }
                            initDeferred.complete(Unit)
                            if (updated) {
                                notifyListeners(prefsFromDisk)
                            }
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(tag, "Initial DataStore load failed", e)
                    initDeferred.complete(Unit)
                }
            }
        }
    }

    suspend fun awaitLoaded(context: Context): Preferences {
        preload(context)
        initDeferred.await()
        return cache
    }

    fun read(context: Context): Preferences {
        preload(context)
        if (initDeferred.isCompleted) return cache
        return if (isMainThread()) {
            cache
        } else {
            runBlocking(Dispatchers.IO) { awaitLoaded(context) }
        }
    }

    fun editAsync(context: Context, block: (MutablePreferences) -> Unit) {
        val appCtx = context.applicationContext
        preload(appCtx)
        inFlightWrites.incrementAndGet()
        val optimistic = synchronized(cacheLock) {
            val mutable = cache.toMutablePreferences()
            block(mutable)
            cache = mutable
            mutable
        }
        notifyListeners(optimistic)

        scope.launch {
            try {
                val committed = storeProvider(appCtx).edit { block(it) }
                synchronized(cacheLock) {
                    if (inFlightWrites.decrementAndGet() == 0) {
                        cache = committed
                    }
                }
            } catch (e: CancellationException) {
                inFlightWrites.decrementAndGet()
                throw e
            } catch (e: Exception) {
                inFlightWrites.decrementAndGet()
                Log.w(tag, "Failed to persist DataStore update", e)
            }
        }
    }

    suspend fun editSuspend(context: Context, block: (MutablePreferences) -> Unit): Preferences {
        val appCtx = context.applicationContext
        preload(appCtx)
        inFlightWrites.incrementAndGet()
        val optimistic = synchronized(cacheLock) {
            val mutable = cache.toMutablePreferences()
            block(mutable)
            cache = mutable
            mutable
        }
        notifyListeners(optimistic)

        return try {
            val committed = storeProvider(appCtx).edit { block(it) }
            synchronized(cacheLock) {
                if (inFlightWrites.decrementAndGet() == 0) {
                    cache = committed
                }
            }
            committed
        } catch (e: CancellationException) {
            inFlightWrites.decrementAndGet()
            throw e
        } catch (e: Exception) {
            inFlightWrites.decrementAndGet()
            Log.w(tag, "Failed to persist DataStore update", e)
            optimistic
        }
    }

    fun editSync(context: Context, block: (MutablePreferences) -> Unit) {
        if (isMainThread()) {
            editAsync(context, block)
        } else {
            runBlocking(Dispatchers.IO) { editSuspend(context, block) }
        }
    }

    private fun notifyListeners(prefs: Preferences) {
        for (listener in listeners) {
            try {
                listener(prefs)
            } catch (_: Exception) {
            }
        }
    }

    private fun isMainThread(): Boolean =
        Looper.myLooper() == Looper.getMainLooper()
}

object AppDataStores {
    val main = CachedDataStore("MainPrefs") { it.userPrefsDataStore }
    val matchAlerts = CachedDataStore("MatchAlertsPrefs") { it.matchAlertsDataStore }
    val smartAlerts = CachedDataStore("SmartAlertsPrefs") { it.smartAlertsDataStore }
    val pushDedupe = CachedDataStore("PushDedupePrefs") { it.pushDedupeDataStore }
    val notifSnapshots = CachedDataStore("NotifSnapshotsPrefs") { it.notifSnapshotsDataStore }
    val plannerDraft = CachedDataStore("PlannerDraftPrefs") { it.plannerDraftDataStore }
    val liveWidget = CachedDataStore("LiveWidgetPrefs") { it.liveWidgetDataStore }

    fun preloadAll(context: Context) {
        val appCtx = context.applicationContext
        main.preload(appCtx)
        matchAlerts.preload(appCtx)
        smartAlerts.preload(appCtx)
        liveWidget.preload(appCtx)
        plannerDraft.preload(appCtx)
    }
}
