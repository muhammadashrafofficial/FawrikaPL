package com.example.fawrikapl.core.network

import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.LeagueStandingEntryDto
import com.example.fawrikapl.core.model.LeagueSummaryDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object FplNativeNetwork {
    private fun getJsonString(urlString: String): String {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw Exception("HTTP Error: $code")
            }
            BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }
                return sb.toString()
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchTeamMatchStatuses(eventId: Int): Map<Int, MatchStatus> =
        withContext(Dispatchers.IO) {
            val statusMap = mutableMapOf<Int, MatchStatus>()
            try {
                val raw = getJsonString("https://fantasy.premierleague.com/api/fixtures/?event=$eventId")
                val arr = org.json.JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val teamH = obj.optInt("team_h", 0)
                    val teamA = obj.optInt("team_a", 0)
                    val started = obj.optBoolean("started", false)
                    val finished = obj.optBoolean("finished", false) || obj.optBoolean("finished_provisional", false)

                    val currentStatus = when {
                        started && !finished -> MatchStatus.LIVE
                        finished -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }

                    // تحديث حالة الفريق (مع إعطاء الأولوية لـ LIVE في حال وجود مباراتين بالجولة DGW)
                    listOf(teamH, teamA).forEach { teamId ->
                        val existing = statusMap[teamId]
                        if (existing != MatchStatus.LIVE) {
                            statusMap[teamId] = currentStatus
                        }
                    }
                }
            } catch (_: Throwable) {
                // في حال عدم توفر بيانات المباريات
            }
            statusMap
        }
    suspend fun fetchBootstrap(): Triple<List<PlayerDto>, Map<Int, TeamDto>, GameweekDto?> =
        withContext(Dispatchers.IO) {
            val raw = getJsonString("https://fantasy.premierleague.com/api/bootstrap-static/")
            val root = JSONObject(raw)

            val teamsMap = mutableMapOf<Int, TeamDto>()
            val teamsArr = root.optJSONArray("teams")
            if (teamsArr != null) {
                for (i in 0 until teamsArr.length()) {
                    val obj = teamsArr.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", 0)
                    teamsMap[id] = TeamDto(
                        id = id,
                        name = obj.optString("name", ""),
                        shortName = obj.optString("short_name", "")
                    )
                }
            }

            val eventsList = mutableListOf<GameweekDto>()
            val eventsArr = root.optJSONArray("events")
            if (eventsArr != null) {
                for (i in 0 until eventsArr.length()) {
                    val obj = eventsArr.optJSONObject(i) ?: continue
                    eventsList.add(
                        GameweekDto(
                            id = obj.optInt("id", 1),
                            name = obj.optString("name", "Gameweek"),
                            isCurrent = obj.optBoolean("is_current", false),
                            isPrevious = obj.optBoolean("is_previous", false),
                            averageScore = obj.optInt("average_entry_score", 0),
                            highestScore = obj.optInt("highest_score", 0)
                        )
                    )
                }
            }
            val currentGw = eventsList.find { it.isCurrent }
                ?: eventsList.find { it.isPrevious }
                ?: eventsList.firstOrNull()

            val playersList = mutableListOf<PlayerDto>()
            val elementsArr = root.optJSONArray("elements")
            if (elementsArr != null) {
                for (i in 0 until elementsArr.length()) {
                    val obj = elementsArr.optJSONObject(i) ?: continue
                    playersList.add(
                        PlayerDto(
                            id = obj.optInt("id", 0),
                            name = obj.optString("web_name", "Unknown"),
                            teamId = obj.optInt("team", 0),
                            position = obj.optInt("element_type", 1),
                            rawCost = obj.optInt("now_cost", 0),
                            totalPoints = obj.optInt("total_points", 0),
                            gwPoints = obj.optInt("event_points", 0),
                            ownership = obj.optString("selected_by_percent", "0.0"),
                            form = obj.optString("form", "0.0"),

                            costChangeEvent = obj.optInt("cost_change_event", 0),
                            costChangeStart = obj.optInt("cost_change_start", 0),
                            transfersInEvent = obj.optInt("transfers_in_event", 0),
                            transfersOutEvent = obj.optInt("transfers_out_event", 0)
                        )
                    )
                }
            }

            playersList.sortByDescending { it.totalPoints }
            Triple(playersList, teamsMap, currentGw)
        }

    suspend fun fetchLeagueStandings(leagueId: Int): Pair<String, List<LeagueStandingEntryDto>> =
        withContext(Dispatchers.IO) {
            val raw = getJsonString("https://fantasy.premierleague.com/api/leagues-classic/$leagueId/standings/")
            val root = org.json.JSONObject(raw)
            val leagueName = root.optJSONObject("league")?.optString("name", "League Standings") ?: "League"

            val standingsList = mutableListOf<LeagueStandingEntryDto>()
            val resultsArr = root.optJSONObject("standings")?.optJSONArray("results")
            if (resultsArr != null) {
                for (i in 0 until resultsArr.length()) {
                    val obj = resultsArr.optJSONObject(i) ?: continue
                    standingsList.add(
                        LeagueStandingEntryDto(
                            id = obj.optInt("id", 0),
                            entryId = obj.optInt("entry", 0),
                            playerName = obj.optString("player_name", ""),
                            teamName = obj.optString("entry_name", ""),
                            rank = obj.optInt("rank", 0),
                            lastRank = obj.optInt("last_rank", 0),
                            eventPoints = obj.optInt("event_total", 0),
                            totalPoints = obj.optInt("total", 0)
                        )
                    )
                }
            }
            Pair(leagueName, standingsList)
        }
    suspend fun fetchManagerAndPicks(managerId: Int, fallbackGw: Int): Pair<ManagerDto, List<PickDto>> =
        withContext(Dispatchers.IO) {
            val rawManager = getJsonString("https://fantasy.premierleague.com/api/entry/$managerId/")
            val mgrObj = JSONObject(rawManager)
            val currentEvent = mgrObj.optInt("current_event", fallbackGw).let { if (it <= 0) fallbackGw else it }

            val leaguesList = mutableListOf<LeagueSummaryDto>()
            val leaguesObj = mgrObj.optJSONObject("leagues")

            val classicArr = leaguesObj?.optJSONArray("classic")
            if (classicArr != null) {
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
                val picksArr = picksObj.optJSONArray("picks")
                if (picksArr != null) {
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
            } catch (_: Throwable) {
            }

            Pair(manager, picksList)
        }
}

