package com.fawrika.app.core.data

import com.fawrika.app.core.network.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object SetPieceNotesRepository {

    private const val TTL_MS = 60 * 60_000L

    private class CacheEntry(
        val notesByTeamId: Map<Int, List<String>>,
        val savedAt: Long
    )

    @Volatile
    private var cache: CacheEntry? = null
    private val mutex = Mutex()

    fun peekTeamNotes(teamId: Int): List<String>? = cache?.notesByTeamId?.get(teamId)

    suspend fun getTeamNotes(teamId: Int, force: Boolean = false): List<String> {
        val all = getAllNotes(force)
        return all[teamId].orEmpty()
    }

    private suspend fun getAllNotes(force: Boolean): Map<Int, List<String>> = mutex.withLock {
        val now = System.currentTimeMillis()
        val cached = cache
        if (!force && cached != null && now - cached.savedAt < TTL_MS) {
            return@withLock cached.notesByTeamId
        }
        try {
            val response = withContext(Dispatchers.IO) { RetrofitClient.api.getSetPieceNotes() }
            val mapped = response.teams.orEmpty().associate { team ->
                val messages = team.notes.orEmpty()
                    .mapNotNull { it.infoMessage?.trim()?.takeIf { msg -> msg.isNotEmpty() } }
                team.id to messages
            }
            cache = CacheEntry(mapped, now)
            mapped
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cached?.notesByTeamId ?: emptyMap()
        }
    }
}
