package com.example.fawrikapl.core.network

import android.util.Log
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.GameweekDto
import com.example.fawrikapl.core.model.LeagueSummaryDto
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.core.model.MatchStatus
import com.example.fawrikapl.core.model.PickDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import com.example.fawrikapl.core.model.UpcomingFixtureUi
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

    data class FixturesBundle(
        val statuses: Map<Int, MatchStatus> = emptyMap(),
        val upcoming: List<FixtureDto> = emptyList()
    )

    suspend fun fetchFixturesBundle(currentEventId: Int): FixturesBundle =
        withContext(Dispatchers.IO) {
            try {
                val allFixtures = RetrofitClient.api.getFixtures(null)
                val statusMap = mutableMapOf<Int, MatchStatus>()

                allFixtures.filter { it.event == currentEventId }.forEach { fixture ->
                    val isFinished = fixture.finished || fixture.finishedProvisional
                    val status = when {
                        fixture.started == true && !isFinished -> MatchStatus.LIVE
                        isFinished -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }
                    listOf(fixture.teamH, fixture.teamA).forEach { teamId ->
                        if (statusMap[teamId] != MatchStatus.LIVE) {
                            statusMap[teamId] = status
                        }
                    }
                }

                val upcoming = allFixtures.filter { !it.finished && it.event != null }
                FixturesBundle(statuses = statusMap, upcoming = upcoming)
            } catch (_: Exception) {
                FixturesBundle()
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
                        fixture.started == true && !isFinished -> MatchStatus.LIVE // <-- استخدام == true لأن started من نوع Boolean?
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

    suspend fun fetchAllUpcomingFixtures(): List<FixtureDto> =
        withContext(Dispatchers.IO) {
            try {
                // جلب كل المباريات التي لم تنتهِ بعد ولها جولة محددة
                RetrofitClient.api.getFixtures(null).filter { !it.finished && it.event != null }
            } catch (_: Exception) {
                emptyList()
            }
        }

    fun getNextFixturesForTeam(
        teamId: Int,
        allFixtures: List<FixtureDto>,
        teamsMap: Map<Int, TeamDto>,
        limit: Int = 5
    ): List<UpcomingFixtureUi> {
        return allFixtures
            .filter { it.teamH == teamId || it.teamA == teamId }
            .sortedBy { it.event ?: 99 }
            .take(limit)
            .map { fix ->
                val isHome = fix.teamH == teamId
                val opponentId = if (isHome) fix.teamA else fix.teamH
                val difficulty = if (isHome) fix.teamHDifficulty else fix.teamADifficulty
                val opponentShort = teamsMap[opponentId]?.shortName ?: "PL"

                UpcomingFixtureUi(
                    event = fix.event ?: 0,
                    opponentShortName = opponentShort,
                    isHome = isHome,
                    difficulty = difficulty
                )
            }
    }

    private val playerHistoryCache = java.util.concurrent.ConcurrentHashMap<Int, List<com.example.fawrikapl.core.model.PlayerHistoryRawDto>>()

    suspend fun fetchPlayerRecentHistory(playerId: Int): List<com.example.fawrikapl.core.model.PlayerHistoryRawDto> =
        withContext(Dispatchers.IO) {
            playerHistoryCache[playerId]?.let { return@withContext it }
            try {
                val res = RetrofitClient.api.getPlayerSummary(playerId)
                val list = res.history?.takeLast(5)?.reversed() ?: emptyList()
                if (list.isNotEmpty()) playerHistoryCache[playerId] = list
                list
            } catch (_: Exception) {
                emptyList()
            }
        }
    suspend fun fetchManagerAndPicks(managerId: Int, eventId: Int): Pair<ManagerDto, List<PickDto>> =
        withContext(Dispatchers.IO) {
            val entryRes = RetrofitClient.api.getManagerEntry(managerId)
            val picksRes = try {
                RetrofitClient.api.getManagerPicks(managerId, eventId)
            } catch (_: Exception) {
                null
            }

            val classicLeagues = entryRes.leagues?.classic?.map {
                LeagueSummaryDto(
                    id = it.id,
                    name = it.name ?: "League",
                    entryRank = it.entryRank,
                    entryLastRank = it.entryLastRank
                )
            } ?: emptyList()

            val managerDto = ManagerDto(
                id = entryRes.id,
                playerName = "${entryRes.firstName.orEmpty()} ${entryRes.lastName.orEmpty()}".trim(),
                teamName = entryRes.teamName ?: "FPL Team",
                overallPoints = picksRes?.entryHistory?.totalPoints?.takeIf { it > 0 } ?: entryRes.overallPoints,
                overallRank = picksRes?.entryHistory?.overallRank?.takeIf { it > 0 } ?: entryRes.overallRank,
                eventPoints = picksRes?.entryHistory?.points ?: entryRes.eventPoints, // تم التصحيح لتطابق ManagerDto
                currentEvent = eventId, // تم إضافة رقم الجولة الحالية
                classicLeagues = classicLeagues,
                activeChip = picksRes?.activeChip
            )

            val picksList = picksRes?.picks?.map {
                PickDto(
                    playerId = it.element,       // ربط element بـ playerId
                    pitchPosition = it.position, // ربط position بـ pitchPosition
                    multiplier = it.multiplier,
                    isCaptain = it.isCaptain,
                    isViceCaptain = it.isViceCaptain
                )
            } ?: emptyList()
            Pair(managerDto, picksList)
        }}

@Volatile
private var cachedFixturesByGw: Map<Int, Map<Int, String>>? = null

suspend fun fetchAllSeasonFixtures(teamsMap: Map<Int, TeamDto>): Map<Int, Map<Int, String>> =
    withContext(Dispatchers.IO) {
        cachedFixturesByGw?.let { if (it.isNotEmpty()) return@withContext it }

        try {
            val url = java.net.URL("https://fantasy.premierleague.com/api/fixtures/")
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }

            val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
            val jsonArray = org.json.JSONArray(jsonText)

            // Map<GwId, MutableMap<TeamId, MutableList<String>>> (لدعم الـ Double Gameweek أيضاً)
            val tempMap = mutableMapOf<Int, MutableMap<Int, MutableList<String>>>()

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                if (obj.isNull("event")) continue // مباراة مؤجلة لم يحدد لها جولة بعد

                val gw = obj.getInt("event")
                val teamH = obj.getInt("team_h")
                val teamA = obj.getInt("team_a")

                val shortH = teamsMap[teamH]?.shortName ?: "PL"
                val shortA = teamsMap[teamA]?.shortName ?: "PL"

                val gwMap = tempMap.getOrPut(gw) { mutableMapOf() }

                // الفريق صاحب الأرض (Home) سيلاعب الفريق الضيف (H)
                gwMap.getOrPut(teamH) { mutableListOf() }.add("$shortA (H)")
                // الفريق الضيف (Away) سيلاعب صاحب الأرض (A)
                gwMap.getOrPut(teamA) { mutableListOf() }.add("$shortH (A)")
            }

            val finalMap = tempMap.mapValues { (_, teamMap) ->
                teamMap.mapValues { (_, matches) -> matches.joinToString(", ") }
            }

            cachedFixturesByGw = finalMap
            finalMap
        } catch (e: Exception) {
            e.printStackTrace()
            emptyMap()
        }
    }