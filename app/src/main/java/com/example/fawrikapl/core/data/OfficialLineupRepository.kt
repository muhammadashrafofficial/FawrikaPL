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

data class LineupSlot(
    val place: Int,
    val abbreviation: String
)

data class OfficialMatchLineupResult(
    val homeFormation: String?,
    val awayFormation: String?,
    val homeStarters: List<PlayerDto>,
    val homeSubs: List<PlayerDto>,
    val awayStarters: List<PlayerDto>,
    val awaySubs: List<PlayerDto>,
    val homeSlots: Map<Int, LineupSlot> = emptyMap(),
    val awaySlots: Map<Int, LineupSlot> = emptyMap()
) {
    val isOfficial: Boolean
        get() = homeStarters.map { it.id }.distinct().size == 11 &&
                awayStarters.map { it.id }.distinct().size == 11
}

object OfficialLineupRepository {

    private class CacheEntry(val data: OfficialMatchLineupResult?, val savedAt: Long)

    private val lineupCache = ConcurrentHashMap<Int, CacheEntry>()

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
                val scoreboardJson =
                    fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=$dateStr")
                        ?: continue
                matchedEventId = findMatchingEspnEventId(
                    scoreboardJson = scoreboardJson,
                    homeTeam = homeTeam,
                    awayTeam = awayTeam
                )
                if (matchedEventId != null) break
            }

            val espnEventId = matchedEventId ?: return@withContext null

            val summaryJson =
                fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/summary?event=$espnEventId")
                    ?: return@withContext null

            parseSummaryLineups(
                summaryJson = summaryJson,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                allPlayers = allPlayers
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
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

    private fun buildDateCandidates(iso: String): List<String> {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: return listOfNotNull(
                iso.take(10).replace("-", "").takeIf { it.length == 8 })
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
        if (normEspnName.isBlank() && normEspnAbbr.isBlank()) return false

        val aliases = fplTeamCodeToAliases[team.code].orEmpty() +
                setOf(normalizeName(team.name), team.shortName.trim().lowercase(Locale.US))

        return aliases.any { alias ->
            alias.isNotEmpty() && (
                    alias == normEspnAbbr ||
                            alias == normEspnName ||
                            normEspnName == alias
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
        var homeSlots: Map<Int, LineupSlot> = emptyMap()
        var awaySlots: Map<Int, LineupSlot> = emptyMap()

        for (i in 0 until rosters.length()) {
            val rosterObj = rosters.optJSONObject(i) ?: continue
            val homeAway = rosterObj.optString("homeAway")
            val formation =
                rosterObj.optString("formation").takeIf { it.isNotBlank() && it != "null" }
            val rosterEntries = rosterObj.optJSONArray("roster") ?: continue

            if (homeAway != "home" && homeAway != "away") continue
            val isHome = homeAway == "home"
            val pool = if (isHome) homePool else awayPool

            val startersList = mutableListOf<PlayerDto>()
            val subsList = mutableListOf<PlayerDto>()
            val slotsMap = mutableMapOf<Int, LineupSlot>()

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
                        val place = entry.optInt("formationPlace", 0)
                        val abbr =
                            entry.optJSONObject("position")?.optString("abbreviation").orEmpty()
                        if (place > 0 && abbr.isNotBlank()) {
                            slotsMap[matchedPlayer.id] = LineupSlot(place, abbr)
                        }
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
                homeSlots = slotsMap
            } else {
                awayFormation = formation
                awayStarters = startersList
                awaySubs = subsList
                awaySlots = slotsMap
            }
        }

        if (homeStarters.isEmpty() && awayStarters.isEmpty()) return null

        return OfficialMatchLineupResult(
            homeFormation = homeFormation,
            awayFormation = awayFormation,
            homeStarters = homeStarters,
            homeSubs = homeSubs,
            awayStarters = awayStarters,
            awaySubs = awaySubs,
            homeSlots = homeSlots,
            awaySlots = awaySlots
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

    // الصق هذا الجزء داخل object OfficialLineupRepository (قبل آخر قوس }) .
// يستخدم الدوال الخاصة الموجودة فيه: fetchJson, buildDateCandidates, findMatchingEspnEventId, teamMatchesEspn, matchFplPlayer.

    data class GoalTimelineEntry(
        val minute: String,
        val scorer: String,
        val assist: String?,
        val isHome: Boolean,
        val ownGoal: Boolean
    )

    /** أهداف المباراة بدقائقها من ESPN keyEvents. يرجع null لو لم نجد المباراة أو لو عدد الأهداف لا يطابق نتيجة FPL. */
    suspend fun getGoalTimeline(
        fixture: FixtureDto,
        homeTeam: TeamDto?,
        awayTeam: TeamDto?,
        allPlayers: List<PlayerDto>
    ): List<GoalTimelineEntry>? = withContext(Dispatchers.IO) {
        try {
            val kickoffIso = fixture.kickoffTime ?: return@withContext null
            var espnId: String? = null
            for (d in buildDateCandidates(kickoffIso)) {
                val sb =
                    fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=$d")
                        ?: continue
                espnId = findMatchingEspnEventId(sb, homeTeam, awayTeam)
                if (espnId != null) break
            }
            val id = espnId ?: return@withContext null
            val summary =
                fetchJson("https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/summary?event=$id")
                    ?: return@withContext null
            val events = summary.optJSONArray("keyEvents") ?: return@withContext null
            val out = mutableListOf<GoalTimelineEntry>()
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                if (!ev.optBoolean("scoringPlay")) continue
                val team = ev.optJSONObject("team")
                val tName = team?.optString("displayName").orEmpty()
                val tAbbr = team?.optString("abbreviation").orEmpty()
                val isHome = when {
                    teamMatchesEspn(homeTeam, tName, tAbbr) -> true
                    teamMatchesEspn(awayTeam, tName, tAbbr) -> false
                    else -> return@withContext null
                }
                val own = ev.optJSONObject("type")?.optString("text").orEmpty()
                    .contains("own", ignoreCase = true)
                val parts = ev.optJSONArray("participants")
                fun athlete(idx: Int): org.json.JSONObject? =
                    parts?.optJSONObject(idx)?.optJSONObject("athlete")

                fun nameOf(a: org.json.JSONObject?, scorerSideIsHome: Boolean): String? {
                    a ?: return null
                    val full = a.optString("displayName")
                    if (full.isBlank()) return null
                    val team = if (scorerSideIsHome) homeTeam else awayTeam
                    val pool = allPlayers.filter { it.teamId == team?.id }
                    return matchFplPlayer(full, a.optString("shortName"), pool)?.name
                        ?: full.trim().split(" ").last()
                }
                // الهدف العكسي: اللاعب من الفريق المنافس لصاحب الهدف
                val scorer = nameOf(athlete(0), if (own) !isHome else isHome) ?: continue
                val assist = if (own) null else nameOf(athlete(1), isHome)
                out += GoalTimelineEntry(
                    ev.optJSONObject("clock")?.optString("displayValue").orEmpty().ifBlank { "" },
                    scorer,
                    assist,
                    isHome,
                    own
                )
            }
            val h = out.count { it.isHome };
            val a = out.count { !it.isHome }
            if (h != (fixture.teamHScore ?: -1) || a != (fixture.teamAScore ?: -1)) null else out
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }


}
