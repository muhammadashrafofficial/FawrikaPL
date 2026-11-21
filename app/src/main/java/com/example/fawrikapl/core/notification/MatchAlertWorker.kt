package com.example.fawrikapl.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fawrikapl.core.data.FixturesRepository
import com.example.fawrikapl.core.data.OfficialLineupRepository
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MatchAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val subscribed = MatchAlertManager.getSubscribedFixtureIds(applicationContext)
        if (subscribed.isEmpty()) return Result.success()

        return try {
            val (currentGw, teamsMap, playersById) = fetchMinimalBootstrap()
                ?: return Result.retry()

            val fixtures = FixturesRepository.getGameweek(currentGw, force = true)

            val espnStatuses = OfficialLineupRepository.fetchEspnMatchStatuses(
                fixtures = fixtures.filter { it.id in subscribed },
                teamsMap = teamsMap
            )

            MatchAlertManager.evaluateAndNotify(
                context = applicationContext,
                fixtures = fixtures,
                teamsMap = teamsMap,
                playersById = playersById,
                espnStatuses = espnStatuses
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun fetchMinimalBootstrap(): Triple<Int, Map<Int, TeamDto>, Map<Int, PlayerDto>>? =
        withContext(Dispatchers.IO) {
            val url = URL("https://fantasy.premierleague.com/api/bootstrap-static/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val body = try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val root = JSONObject(body)

            // 1. استخراج الجولة الحالية أو القادمة
            val events = root.getJSONArray("events")
            var currentGw: Int? = null
            var nextGw: Int? = null
            for (i in 0 until events.length()) {
                val ev = events.getJSONObject(i)
                if (ev.optBoolean("is_current", false)) currentGw = ev.getInt("id")
                if (nextGw == null && ev.optBoolean("is_next", false)) nextGw = ev.getInt("id")
            }
            val targetGw = currentGw ?: nextGw ?: return@withContext null

            // 2. استخراج الأندية (id -> TeamDto)
            val teamsArr = root.getJSONArray("teams")
            val teamsMap = HashMap<Int, TeamDto>(teamsArr.length())
            for (i in 0 until teamsArr.length()) {
                val t = teamsArr.getJSONObject(i)
                val id = t.getInt("id")
                teamsMap[id] = TeamDto(
                    id = id,
                    code = t.optInt("code", 0),
                    name = t.optString("name", ""),
                    shortName = t.optString("short_name", "")
                )
            }

            // 3. استخراج أسماء اللاعبين (id -> PlayerDto)
            val elementsArr = root.getJSONArray("elements")
            val playersMap = HashMap<Int, PlayerDto>(elementsArr.length())
            for (i in 0 until elementsArr.length()) {
                val el = elementsArr.getJSONObject(i)
                val id = el.getInt("id")
                playersMap[id] = PlayerDto(
                    id = id,
                    name = el.optString("web_name", "#$id"),
                    teamId = el.optInt("team", 0),
                    teamCode = el.optInt("team_code", 0),
                    position = el.optInt("element_type", 3)
                )
            }

            Triple(targetGw, teamsMap, playersMap)
        }
}