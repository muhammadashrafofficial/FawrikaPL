package com.fawrika.app.core.data

import android.util.Log
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

object FixturesRepository {

    private const val TAG = "FixturesRepo"
    private const val SEASON_KEY = "season"
    private const val SEASON_TTL_MS = 10 * 60_000L
    private const val GW_TTL_IDLE_MS = 2 * 60_000L
    private const val GW_TTL_LIVE_MS = 45_000L

    private class Entry(val data: List<FixtureDto>, val savedAt: Long)

    @Volatile
    private var localDb: FawrikaLocalDb? = null

    @Volatile
    private var seasonEntry: Entry? = null
    private val gwEntries = ConcurrentHashMap<Int, Entry>()

    private val seasonMutex = Mutex()

    // قفل لكل جولة: طلب جولة مش بيستنى طلب جولة تانية.
    // القفل نفسه بيمنع تكرار نفس الطلب (اللي بعده بيلاقي الكاش جاهز).
    private val gwMutexes = ConcurrentHashMap<Int, Mutex>()
    private fun gwMutex(gw: Int): Mutex = gwMutexes.getOrPut(gw) { Mutex() }

    fun attachLocalDb(db: FawrikaLocalDb) {
        localDb = db
    }

    private fun now() = System.currentTimeMillis()

    private fun List<FixtureDto>.hasLive() =
        any { it.started == true && !it.finished && !it.finishedProvisional }

    private fun List<FixtureDto>.hasJustKickedOff(): Boolean {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        return any {
            it.started != true && !it.finished && !it.finishedProvisional &&
                    it.kickoffTime != null && it.kickoffTime <= nowIso
        }
    }

    /** آخر نسخة محفوظة (حتى لو قديمة) لعرض فوري من غير انتظار. */
    fun peekSeason(): List<FixtureDto>? = seasonEntry?.data

    /** آخر نسخة محفوظة لجولة معينة لعرض فوري من غير انتظار. */
    fun peekGameweek(gw: Int): List<FixtureDto>? = gwEntries[gw]?.data

    suspend fun getSeason(force: Boolean = false): List<FixtureDto> = seasonMutex.withLock {
        var cached = seasonEntry
        if (cached == null) {
            val disk = withContext(Dispatchers.IO) { localDb?.loadFixtures(SEASON_KEY) }
            if (disk != null) {
                cached = Entry(disk.fixtures, disk.updatedAt)
                seasonEntry = cached
            }
        }
        if (!force && cached != null && now() - cached.savedAt < SEASON_TTL_MS) {
            Log.d(TAG, "season: cache")
            return@withLock cached.data
        }
        try {
            Log.d(TAG, "season: network")
            val fresh = withContext(Dispatchers.IO) {
                RetrofitClient.api.getFixtures(null).also { list ->
                    localDb?.saveFixtures(SEASON_KEY, list)
                }
            }
            seasonEntry = Entry(fresh, now())
            fresh
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cached?.data ?: throw e
        }
    }

    suspend fun getGameweek(gw: Int, force: Boolean = false): List<FixtureDto> = gwMutex(gw).withLock {
        val diskKey = "gw_$gw"
        var cached = gwEntries[gw]
        if (cached == null) {
            val disk = withContext(Dispatchers.IO) { localDb?.loadFixtures(diskKey) }
            if (disk != null) {
                cached = Entry(disk.fixtures, disk.updatedAt)
                gwEntries[gw] = cached
            }
        }
        if (!force && cached != null) {
            val fast = cached.data.hasLive() || cached.data.hasJustKickedOff()
            val ttl = if (fast) GW_TTL_LIVE_MS else GW_TTL_IDLE_MS
            if (now() - cached.savedAt < ttl) {
                Log.d(TAG, "gw$gw: cache")
                return@withLock cached.data
            }
        }
        try {
            Log.d(TAG, "gw$gw: network")
            val fresh = withContext(Dispatchers.IO) {
                RetrofitClient.api.getFixtures(gw).also { list ->
                    localDb?.saveFixtures(diskKey, list)
                }
            }
            gwEntries[gw] = Entry(fresh, now())
            fresh
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            cached?.data ?: throw e
        }
    }

    /** يعلّم كل الكاش "قديم" (من غير ما يمسح البيانات) فالطلب الجاي يروح للشبكة. */
    fun invalidate() {
        seasonEntry = seasonEntry?.let { Entry(it.data, 0L) }
        gwEntries.replaceAll { _, e -> Entry(e.data, 0L) }
    }
}
