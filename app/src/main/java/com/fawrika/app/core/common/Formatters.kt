package com.fawrika.app.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** أدوات تنسيق موحّدة للأرقام والترتيب والتوقيت داخل Fawrika PL. */
object AppFormatters {
    private val kickoff12hFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    fun formatCompactRank(rank: Int): String = when {
        rank >= 1_000_000 -> String.format(Locale.US, "%.1fM", rank / 1_000_000f)
        rank >= 1_000 -> String.format(Locale.US, "%.1fK", rank / 1_000f)
        rank > 0 -> rank.toString()
        else -> "-"
    }

    fun formatKickoff12h(isoTime: String?): String? {
        if (isoTime.isNullOrBlank()) return null
        return try {
            Instant.parse(isoTime)
                .atZone(ZoneId.systemDefault())
                .format(kickoff12hFormatter)
        } catch (_: Exception) {
            null
        }
    }

    fun formatSignedDelta(delta: Int): String = when {
        delta > 0 -> "+$delta"
        else -> delta.toString()
    }
}
