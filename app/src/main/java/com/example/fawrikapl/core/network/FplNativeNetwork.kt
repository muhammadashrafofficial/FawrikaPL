package com.example.fawrikapl.core.network

import android.util.Log
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.LeagueSummaryDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object FplNativeNetwork {

    private const val TAG = "FplNativeNetwork"

    // 1. تحسين قراءة الـ Network مع منع تسريب الذاكرة (Memory Leaks)
    private fun getJsonString(urlString: String): String {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            setRequestProperty("Accept", "application/json")
        }

        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw Exception("HTTP Error: $code")
            }
            // استخدام use و bufferedReader().useText للحماية وسرعة الأداء
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchTeamMatchStatuses(eventId: Int): Map<Int, MatchStatus> =
        withContext(Dispatchers.IO) {
            val statusMap = mutableMapOf<Int, MatchStatus>()
            try {
                // سطر واحد فقط لجلب البيانات من السيرفر وتحويلها لمصفوفة من FixtureDto!!
                val fixtures = RetrofitClient.api.getFixtures(eventId)

                fixtures.forEach { fixture ->
                    val isFinished = fixture.finished || fixture.finishedProvisional
                    val currentStatus = when {
                        fixture.started && !isFinished -> MatchStatus.LIVE
                        isFinished -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }

                    listOf(fixture.teamH, fixture.teamA).forEach { teamId ->
                        if (statusMap[teamId] != MatchStatus.LIVE) {
                            statusMap[teamId] = currentStatus
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("Network", "Error fetching match statuses", e)
            }
            statusMap
        }

    suspend fun fetchBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) {
            // سطر واحد يجلب اللاعبين والفرق والجولات ويحولهم لكائنات جاهزة!!
            val response = RetrofitClient.api.getBootstrap()

            // تحويل مصفوفة الفرق إلى Map للبحث السريع
            val teamsMap = response.teams.associateBy { it.id }

            // استخراج الجولة الحالية
            val currentGw = response.events.find { it.isCurrent }
                ?: response.events.find { it.isPrevious }
                ?: response.events.firstOrNull()

            // ترتيب اللاعبين
            val sortedPlayers = response.elements.sortedByDescending { it.totalPoints }

            Triple(sortedPlayers, teamsMap, currentGw)
        }
    suspend fun fetchManagerAndPicks(managerId: Int, fallbackGw: Int): Pair<ManagerDto, List<PickDto>> =
        withContext(Dispatchers.IO) {
            val rawManager = getJsonString("https://fantasy.premierleague.com/api/entry/$managerId/")
            val mgrObj = JSONObject(rawManager)
            val currentEvent = mgrObj.optInt("current_event", fallbackGw).let { if (it <= 0) fallbackGw else it }

            val leaguesList = mutableListOf<LeagueSummaryDto>()
            val leaguesObj = mgrObj.optJSONObject("leagues")

            leaguesObj?.optJSONArray("classic")?.let { classicArr ->
                for (i in 0 until classicArr.length()) {
                    val lObj = classicArr.optJSONObject(i) ?: continue
                    val id = lObj.optInt("id", 0)
                    val name = lObj.optString("name", "")
                    val leagueType = lObj.optString("league_type", "x")

                    if (id > 0 && name.isNotEmpty() && leagueType != "s" || id <= 314) {
                        leaguesList.add(
                            LeagueSummaryDto(
                                id = id,
                                name = name,
                                entryRank = lObj.optInt("entry_rank", 0),
                                entryLastRank = lObj.optInt("entry_last_rank", 0)
                            )
                        )
                    }
                }
            }

            val manager = ManagerDto(
                id = mgrObj.optInt("id", managerId),
                firstName = mgrObj.optString("player_first_name", ""),
                lastName = mgrObj.optString("player_last_name", ""),
                teamName = mgrObj.optString("name", "My Team"),
                overallPoints = mgrObj.optInt("summary_overall_points", 0),
                overallRank = mgrObj.optInt("summary_overall_rank", 0),
                eventPoints = mgrObj.optInt("summary_event_points", 0),
                currentEvent = currentEvent,
                classicLeagues = leaguesList
            )

            val picksList = mutableListOf<PickDto>()
            try {
                val rawPicks = getJsonString("https://fantasy.premierleague.com/api/entry/$managerId/event/$currentEvent/picks/")
                val picksObj = JSONObject(rawPicks)
                picksObj.optJSONArray("picks")?.let { picksArr ->
                    for (i in 0 until picksArr.length()) {
                        val p = picksArr.optJSONObject(i) ?: continue
                        picksList.add(
                            PickDto(
                                playerId = p.optInt("element", 0),
                                pitchPosition = p.optInt("position", 1),
                                isCaptain = p.optBoolean("is_captain", false)
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e // حماية Coroutine
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching manager picks", e)
            }

            Pair(manager, picksList)
        }
}