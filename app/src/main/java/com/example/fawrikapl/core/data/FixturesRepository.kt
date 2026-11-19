package com.example.fawrikapl.core.data

import android.util.Log
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object FixturesRepository {

    private const val TAG = "FixturesRepo"
    private const val SEASON_TTL_MS = 10 * 60_000L
    private const val GW_TTL_IDLE_MS = 5 * 60_000L
    private const val GW_TTL_LIVE_MS = 45_000L

    private class Entry(val data: List<FixtureDto>, val savedAt: Long)

    @Volatile
    private var seasonEntry: Entry? = null
    private val gwEntries = ConcurrentHashMap<Int, Entry>()
    private val seasonMutex = Mutex()
    private val gwMutex = Mutex()

    private fun now() = System.currentTimeMillis()

    private fun List<FixtureDto>.hasLive() =
        any { it.started == true && !it.finished && !it.finishedProvisional }

    /** آخر نسخة محفوظة (حتى لو قديمة) لعرض فوري من غير انتظار. */
    fun peekSeason(): List<FixtureDto>? = seasonEntry?.data

    suspend fun getSeason(force: Boolean = false): List<FixtureDto> {
        return seasonMutex.withLock {
            val cached = seasonEntry
            if (!force && cached != null && now() - cached.savedAt < SEASON_TTL_MS) {
                Log.d(TAG, "season: cache")
                return@withLock cached.data
            }
            try {
                Log.d(TAG, "season: network")
                val fresh = withContext(Dispatchers.IO) { RetrofitClient.api.getFixtures(null) }
                seasonEntry = Entry(fresh, now())
                fresh
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cached?.data ?: throw e
            }
        }
    }

    suspend fun getGameweek(gw: Int, force: Boolean = false): List<FixtureDto> {
        return gwMutex.withLock {
            val cached = gwEntries[gw]
            if (!force && cached != null) {
                val ttl = if (cached.data.hasLive()) GW_TTL_LIVE_MS else GW_TTL_IDLE_MS
                if (now() - cached.savedAt < ttl) {
                    Log.d(TAG, "gw$gw: cache")
                    return@withLock cached.data
                }
            }
            try {
                Log.d(TAG, "gw$gw: network")
                val fresh = withContext(Dispatchers.IO) { RetrofitClient.api.getFixtures(gw) }
                gwEntries[gw] = Entry(fresh, now())
                fresh
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                cached?.data ?: throw e
            }
        }
    }

    /** يعلّم كل الكاش "قديم" (من غير ما يمسح البيانات) فالطلب الجاي يروح للشبكة. */
    fun invalidate() {
        seasonEntry = seasonEntry?.let { Entry(it.data, 0L) }
        gwEntries.replaceAll { _, e -> Entry(e.data, 0L) }
    }
}