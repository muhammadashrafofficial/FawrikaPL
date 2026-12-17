package com.fawrika.app.core.overlay

import androidx.core.graphics.toColorInt
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val OVERLAY_NEON_GREEN = "#00FF87".toColorInt()
internal val OVERLAY_FPL_PINK = "#E90052".toColorInt()

internal data class TrackedFantasyPlayer(
    val playerId: Int,
    val shortName: String,
    var points: Int
)

internal data class TrackedMatch(
    val fixtureId: Int,
    val eventId: Int,
    var homeShort: String,
    var awayShort: String,
    var homeScore: Int,
    var awayScore: Int,
    var statusText: String,
    var scheduledKickoffLabel: String? = null,
    var lastHomeScore: Int? = null,
    var lastAwayScore: Int? = null,
    var myPlayers: MutableList<TrackedFantasyPlayer> = mutableListOf(),
    var lastTotalMyPoints: Int? = null
)

internal data class OverlayStatusStyle(
    val shortLabel: String,
    val expandedLabel: String,
    val accentColor: Int,
    val isLive: Boolean
)

internal fun resolveOverlayStatusStyle(rawStatus: String): OverlayStatusStyle {
    val trimmed = rawStatus.trim()
    return when {
        trimmed.contains("LIVE", ignoreCase = true) -> {
            val minutePart = trimmed.substringBefore("LIVE", "")
                .trim()
                .takeIf { it.isNotEmpty() && it != "0'" }
            OverlayStatusStyle(
                shortLabel = minutePart ?: "LIVE",
                expandedLabel = if (minutePart != null) "LIVE • $minutePart" else "LIVE",
                accentColor = OVERLAY_NEON_GREEN,
                isLive = true
            )
        }
        trimmed.equals("FT", ignoreCase = true) -> OverlayStatusStyle(
            shortLabel = "FT",
            expandedLabel = "FULL TIME",
            accentColor = "#CBD5E1".toColorInt(),
            isLive = false
        )
        else -> {
            val label = trimmed.ifEmpty { "TBD" }
            OverlayStatusStyle(
                shortLabel = label,
                expandedLabel = label,
                accentColor = "#38BDF8".toColorInt(),
                isLive = false
            )
        }
    }
}

internal fun parseOverlayMatchMinute(rawStatus: String): Int {
    val trimmed = rawStatus.trim()
    if (trimmed.equals("FT", ignoreCase = true)) return 90
    if (!trimmed.contains("LIVE", ignoreCase = true) && !trimmed.contains("'")) return 0
    val match = Regex("(\\d+)").find(trimmed) ?: return 0
    return (match.groupValues[1].toIntOrNull() ?: 0).coerceIn(0, 90)
}

internal fun formatOverlayKickoffTime12h(kickoffIso: String?): String? {
    if (kickoffIso.isNullOrBlank()) return null
    return try {
        val zoned = Instant.parse(kickoffIso).atZone(ZoneId.systemDefault())
        val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
        zoned.format(formatter)
    } catch (_: Exception) {
        null
    }
}
