package com.example.fawrikapl.features.home.home_cards.match_center

import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.FixtureStatEntryDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal fun FixtureDto.isMatchFinished(): Boolean =
    finished || finishedProvisional

internal fun FixtureDto.isLiveNow(): Boolean =
    started == true && !isMatchFinished()

internal data class FixtureDaySection(
    val dayKey: String,
    val dayTitle: String,
    val matches: List<FixtureDto>,
    val hasLiveMatch: Boolean
)

internal fun List<FixtureDto>.sortedLiveFirst(): List<FixtureDto> = sortedWith(
    compareByDescending<FixtureDto> { it.isLiveNow() }
        .thenBy { it.kickoffTime ?: "9999" }
)

internal fun groupFixturesByDay(fixtures: List<FixtureDto>): List<FixtureDaySection> {
    val locale = Locale.getDefault()
    val isArabic = locale.language == "ar"
    val utcZone = TimeZone.getTimeZone("UTC")
    val localZone = TimeZone.getDefault()

    val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
        timeZone = utcZone
    }
    val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = localZone
    }
    val dayDisplayFormatter = SimpleDateFormat(
        if (isArabic) "EEEE، d MMM" else "EEE, d MMM",
        locale
    ).apply {
        timeZone = localZone
    }

    val now = Calendar.getInstance(localZone)
    val todayKey = keyFormatter.format(now.time)
    val tomorrowKey = keyFormatter.format((now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.time)
    val yesterdayKey = keyFormatter.format((now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }.time)

    val grouped = linkedMapOf<String, MutableList<FixtureDto>>()
    val titlesByKey = mutableMapOf<String, String>()

    for (fix in fixtures) {
        val rawKickoff = fix.kickoffTime?.take(19)
        val parsedDate = if (!rawKickoff.isNullOrBlank()) {
            try {
                isoParser.parse(rawKickoff)
            } catch (_: Exception) {
                null
            }
        } else null

        val (key, title) = if (parsedDate != null) {
            val dayKey = keyFormatter.format(parsedDate)
            val formattedDate = dayDisplayFormatter.format(parsedDate)
            val dayTitle = when (dayKey) {
                todayKey -> if (isArabic) "اليوم • $formattedDate" else "Today • $formattedDate"
                tomorrowKey -> if (isArabic) "غداً • $formattedDate" else "Tomorrow • $formattedDate"
                yesterdayKey -> if (isArabic) "أمس • $formattedDate" else "Yesterday • $formattedDate"
                else -> formattedDate
            }
            dayKey to dayTitle
        } else {
            "TBD" to if (isArabic) "لم يحدد الموعد بعد" else "Date TBD"
        }

        titlesByKey[key] = title
        grouped.getOrPut(key) { mutableListOf() }.add(fix)
    }

    return grouped.map { (key, dayMatches) ->
        val sortedDayMatches = dayMatches.sortedLiveFirst()
        FixtureDaySection(
            dayKey = key,
            dayTitle = titlesByKey[key] ?: key,
            matches = sortedDayMatches,
            hasLiveMatch = sortedDayMatches.any { it.isLiveNow() }
        )
    }.sortedByDescending { it.hasLiveMatch }
}

internal fun formatFixtureTime12h(iso: String?): String {
    if (iso.isNullOrBlank()) return "TBD"
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso) ?: return "TBD"
        SimpleDateFormat("hh:mm a", Locale.ENGLISH).apply {
            timeZone = TimeZone.getDefault()
        }.format(date)
    } catch (_: Exception) {
        "TBD"
    }
}

/**
 * Computes projected FPL bonus points (3, 2, 1) from BPS entries following FPL tie-breaking rules:
 * - Ties for 1st (3+) award 3 to all tied players and no 2/1.
 * - Tie of 2 for 1st awards 3 to both and 1 to the 2nd-highest group (skipping 2).
 * - Single 1st awards 3, and ties of 2+ for 2nd award 2 to all tied players (skipping 1).
 */
internal fun computeProjectedBonusMap(bpsEntries: List<FixtureStatEntryDto>): Map<Int, Int> {
    val tiers = bpsEntries
        .filter { it.value > 0 }
        .groupBy { it.value }
        .toSortedMap(compareByDescending { it })
        .values
        .toList()

    if (tiers.isEmpty()) return emptyMap()

    val result = mutableMapOf<Int, Int>()
    val first = tiers[0]
    first.forEach { result[it.element] = 3 }

    if (first.size >= 3) return result

    val second = tiers.getOrNull(1) ?: return result
    if (first.size == 2) {
        second.forEach { result[it.element] = 1 }
        return result
    }

    second.forEach { result[it.element] = 2 }
    if (second.size >= 2) return result

    tiers.getOrNull(2)?.forEach { result[it.element] = 1 }
    return result
}
