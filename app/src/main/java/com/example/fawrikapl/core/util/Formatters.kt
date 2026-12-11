package com.example.fawrikapl.core.util

import java.util.Locale
import kotlin.math.abs

object FplFormatters {
    fun moneyTenths(tenths: Int): String =
        String.format(Locale.US, "£%.1fm", tenths / 10.0)

    fun oneDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value)

    fun signedDecimal(value: Double): String =
        (if (value >= 0) "+" else "") + oneDecimal(value)

    fun compactCount(number: Int): String {
        val absNum = abs(number)
        return when {
            absNum >= 1_000_000 -> String.format(Locale.US, "%.1fM", absNum / 1_000_000.0)
            absNum >= 1_000 -> String.format(Locale.US, "%.1fK", absNum / 1_000.0)
            else -> absNum.toString()
        }
    }

    /** تقدير سلس لعدد المراكز مقابل كل نقطة مؤثرة دون قفزات حادة عند الحدود */
    fun placesPerEffectivePoint(overallRank: Int): Double {
        val safeRank = overallRank.coerceAtLeast(1)
        return (safeRank * 0.065).coerceIn(1_200.0, 85_000.0)
    }
}