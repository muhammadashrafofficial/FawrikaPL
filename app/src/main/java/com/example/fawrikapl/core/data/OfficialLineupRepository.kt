package com.example.fawrikapl.core.data

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.PlayerDto
import com.example.fawrikapl.core.model.TeamDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class OfficialMatchLineupResult(
    val homeFormation: String?,
    val awayFormation: String?,
    val homeStarters: List<PlayerDto>,
    val homeSubs: List<PlayerDto>,
    val awayStarters: List<PlayerDto>,
    val awaySubs: List<PlayerDto>
) {
    val isOfficial: Boolean
        get() = homeStarters.size >= 8 && awayStarters.size >= 8
}

object OfficialLineupRepository {

    private class CacheEntry(val data: OfficialMatchLineupResult?, val savedAt: Long)

    private val lineupCache = ConcurrentHashMap<Int, CacheEntry>()

    // ربط أكواد أندية FPL الرسمية بالكلمات المفتاحية واختصارات ESPN
    private val fplTeamCodeToAliases: Map<Int, Set<String>> = mapOf(
        3 to setOf("ars", "arsenal"),
        7 to setOf("avl", "aston villa", "villa"),
        91 to setOf("bou", "bournemouth", "afc bournemouth"),
        94 to setOf("bre", "brentford"),
        36 to setOf("bha", "brighton", "brighton hove albion"),
        8 to setOf("che", "chelsea"),
        31 to setOf("cry", "crystal palace", "palace"),
        11 to setOf("eve", "everton"),
        54 to setOf("ful", "fulham"),
        14 to setOf("liv", "liverpool"),
        43 to setOf("mci", "mnc", "manchester city", "man city"),
        1 to setOf("mun", "man", "manchester united", "man utd", "man united"),
        4 to setOf("new", "newcastle", "newcastle united"),
        17 to setOf("nfo", "nottm forest", "nottingham forest", "forest"),
        6 to setOf("tot", "tottenham", "tottenham hotspur", "spurs"),
        111 to setOf("sun", "sunderland"),
        2 to setOf("lee", "leeds", "leeds united"),
        40 to setOf("ips", "ipswich", "ipswich town"),
        90 to setOf("bur", "burnley"),
        39 to setOf("wol", "wolves", "wolverhampton", "wolverhampton wanderers"),
        21 to setOf("whu", "west ham", "west ham united"),
        13 to setOf("lei", "leicester", "leicester city"),
        20 to setOf("sou", "southampton")
    )

    suspend fun getOfficialLineup(
        fixture: FixtureDto,
        homeTeam: TeamDto?,
        awayTeam: TeamDto?,
        allPlayers: List<PlayerDto>
    ): OfficialMatchLineupResult? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = lineupCache[fixture.id]
        if (cached != null) {
            val ttl = if (cached.data?.isOfficial == true) 120_000L else 20_000L
            if (now - cached.savedAt < ttl) return@withContext cached.data
        }

        val kickoffIso = fixture.kickoffTime ?: return@withContext null
        val dateCandidates = buildDateCandidates(kickoffIso)
        if (dateCandidates.isEmpty()) return@withContext null

        val result = try {
            var matchedEventId: String? = null
            for (dateStr in dateCandidates) {
                val scoreboardJson = fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=$dateStr")
                    ?: continue
                matchedEventId = findMatchingEspnEventId(
                    scoreboardJson = scoreboardJson,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam
                )
                if (matchedEventId != null) break
            }

            val espnEventId = matchedEventId ?: return@withContext null

            val summaryJson = fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/summary?event=$espnEventId")
                ?: return@withContext null

            parseSummaryLineups(
                summaryJson = summaryJson,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                allPlayers = allPlayers
            )
        } catch (_: Exception) {
            null
        }

        lineupCache[fixture.id] = CacheEntry(result, now)
        result
    }

    private fun fetchJson(urlString: String): JSONObject? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        return try {
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } else null
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchEspnMatchStatuses(
        fixtures: List<FixtureDto>,
        teamsMap: Map<Int, TeamDto>
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        if (fixtures.isEmpty()) return@withContext emptyMap()

        val allDates = fixtures.mapNotNull { it.kickoffTime }
            .flatMap { buildDateCandidates(it) }
            .distinct()

        val espnEvents = mutableListOf<JSONObject>()
        for (dateStr in allDates) {
            val json = fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=$dateStr")
                ?: continue
            val events = json.optJSONArray("events") ?: continue
            for (i in 0 until events.length()) {
                events.optJSONObject(i)?.let { espnEvents.add(it) }
            }
        }

        if (espnEvents.isEmpty()) return@withContext emptyMap()

        val result = HashMap<Int, String>()
        for (fix in fixtures) {
            val homeTeam = teamsMap[fix.teamH]
            val awayTeam = teamsMap[fix.teamA]

            for (event in espnEvents) {
                val comp = event.optJSONArray("competitions")?.optJSONObject(0) ?: continue
                val competitors = comp.optJSONArray("competitors") ?: continue

                var hName = ""; var hAbbr = ""
                var aName = ""; var aAbbr = ""
                for (c in 0 until competitors.length()) {
                    val item = competitors.optJSONObject(c) ?: continue
                    val teamObj = item.optJSONObject("team") ?: continue
                    if (item.optString("homeAway") == "home") {
                        hName = teamObj.optString("displayName")
                        hAbbr = teamObj.optString("abbreviation")
                    } else if (item.optString("homeAway") == "away") {
                        aName = teamObj.optString("displayName")
                        aAbbr = teamObj.optString("abbreviation")
                    }
                }

                if (teamMatchesEspn(homeTeam, hName, hAbbr) && teamMatchesEspn(awayTeam, aName, aAbbr)) {
                    val statusName = comp.optJSONObject("status")
                        ?.optJSONObject("type")
                        ?.optString("name")
                        .orEmpty()
                    if (statusName.isNotBlank()) {
                        result[fix.id] = statusName
                    }
                    break
                }
            }
        }
        result
    }

    private fun buildDateCandidates(iso: String): List<String> {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: return listOfNotNull(iso.take(10).replace("-", "").takeIf { it.length == 8 })
            val formatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val sameDay = formatter.format(date)
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                time = date
                add(Calendar.DAY_OF_MONTH, -1)
            }
            val prevDay = formatter.format(cal.time)
            listOf(sameDay, prevDay).distinct()
        } catch (_: Exception) {
            listOfNotNull(iso.take(10).replace("-", "").takeIf { it.length == 8 })
        }
    }

    private fun teamMatchesEspn(team: TeamDto?, espnName: String, espnAbbr: String): Boolean {
        if (team == null) return false
        val normEspnName = normalizeName(espnName)
        val normEspnAbbr = espnAbbr.trim().lowercase(Locale.US)

        val aliases = fplTeamCodeToAliases[team.code].orEmpty() +
                setOf(normalizeName(team.name), team.shortName.trim().lowercase(Locale.US))

        return aliases.any { alias ->
            alias.isNotEmpty() && (
                    alias == normEspnAbbr ||
                            alias == normEspnName ||
                            normEspnName.contains(alias) ||
                            alias.contains(normEspnName)
                    )
        }
    }

    private fun findMatchingEspnEventId(
        scoreboardJson: JSONObject,
        homeTeam: TeamDto?,
        awayTeam: TeamDto?
    ): String? {
        val events = scoreboardJson.optJSONArray("events") ?: return null

        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val eventId = event.optString("id").takeIf { it.isNotBlank() } ?: continue
            val competitions = event.optJSONArray("competitions") ?: continue
            val comp = competitions.optJSONObject(0) ?: continue
            val competitors = comp.optJSONArray("competitors") ?: continue

            var espnHomeName = ""
            var espnHomeAbbr = ""
            var espnAwayName = ""
            var espnAwayAbbr = ""

            for (c in 0 until competitors.length()) {
                val item = competitors.optJSONObject(c) ?: continue
                val homeAway = item.optString("homeAway")
                val teamObj = item.optJSONObject("team") ?: continue
                val displayName = teamObj.optString("displayName")
                val abbr = teamObj.optString("abbreviation")

                if (homeAway == "home") {
                    espnHomeName = displayName
                    espnHomeAbbr = abbr
                } else if (homeAway == "away") {
                    espnAwayName = displayName
                    espnAwayAbbr = abbr
                }
            }

            if (teamMatchesEspn(homeTeam, espnHomeName, espnHomeAbbr) &&
                teamMatchesEspn(awayTeam, espnAwayName, espnAwayAbbr)
            ) {
                return eventId
            }
        }
        return null
    }

    private fun parseSummaryLineups(
        summaryJson: JSONObject,
        homeTeam: TeamDto?,
        awayTeam: TeamDto?,
        allPlayers: List<PlayerDto>
    ): OfficialMatchLineupResult? {
        val rosters = summaryJson.optJSONArray("rosters") ?: return null
        if (rosters.length() < 2) return null

        val homePool = allPlayers.filter { it.teamCode == homeTeam?.code }
        val awayPool = allPlayers.filter { it.teamCode == awayTeam?.code }

        var homeFormation: String? = null
        var awayFormation: String? = null
        var homeStarters: List<PlayerDto> = emptyList()
        var homeSubs: List<PlayerDto> = emptyList()
        var awayStarters: List<PlayerDto> = emptyList()
        var awaySubs: List<PlayerDto> = emptyList()

        for (i in 0 until rosters.length()) {
            val rosterObj = rosters.optJSONObject(i) ?: continue
            val homeAway = rosterObj.optString("homeAway")
            val formation = rosterObj.optString("formation").takeIf { it.isNotBlank() && it != "null" }
            val rosterEntries = rosterObj.optJSONArray("roster") ?: continue

            val isHome = homeAway == "home"
            val pool = if (isHome) homePool else awayPool

            val startersList = mutableListOf<PlayerDto>()
            val subsList = mutableListOf<PlayerDto>()

            for (p in 0 until rosterEntries.length()) {
                val entry = rosterEntries.optJSONObject(p) ?: continue
                val isStarter = entry.optBoolean("starter", false)
                val athlete = entry.optJSONObject("athlete") ?: continue
                val fullName = athlete.optString("displayName")
                val shortName = athlete.optString("shortName")

                val matchedPlayer = matchFplPlayer(
                    espnFullName = fullName,
                    espnShortName = shortName,
                    teamPlayers = pool
                ) ?: continue

                if (isStarter) {
                    if (startersList.none { it.id == matchedPlayer.id }) {
                        startersList.add(matchedPlayer)
                    }
                } else {
                    if (subsList.none { it.id == matchedPlayer.id }) {
                        subsList.add(matchedPlayer)
                    }
                }
            }

            if (isHome) {
                homeFormation = formation
                homeStarters = startersList
                homeSubs = subsList
            } else {
                awayFormation = formation
                awayStarters = startersList
                awaySubs = subsList
            }
        }

        if (homeStarters.isEmpty() && awayStarters.isEmpty()) return null

        return OfficialMatchLineupResult(
            homeFormation = homeFormation,
            awayFormation = awayFormation,
            homeStarters = homeStarters,
            homeSubs = homeSubs,
            awayStarters = awayStarters,
            awaySubs = awaySubs
        )
    }

    private fun matchFplPlayer(
        espnFullName: String,
        espnShortName: String,
        teamPlayers: List<PlayerDto>
    ): PlayerDto? {
        if (teamPlayers.isEmpty()) return null
        val normFull = normalizeName(espnFullName)
        val normShort = normalizeName(espnShortName)
        val tokens = normFull.split(" ").filter { it.length >= 3 }

        // 1. مطابقة تامة للاسم المعروض في FPL
        teamPlayers.firstOrNull {
            val fpl = normalizeName(it.name)
            fpl == normFull || fpl == normShort
        }?.let { return it }

        // 2. مطابقة بجزء من الاسم (مثلاً اسم العائلة أو الاسم الأول المشهور مثل Rodri / Bruno / Gabriel)
        for (token in tokens.reversed()) {
            val matches = teamPlayers.filter {
                val fpl = normalizeName(it.name)
                fpl == token || fpl.split(" ").contains(token)
            }
            if (matches.size == 1) return matches.first()
        }

        return null
    }

    private fun normalizeName(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return decomposed
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase(Locale.US)
            .replace("[^a-z0-9 ]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }
}