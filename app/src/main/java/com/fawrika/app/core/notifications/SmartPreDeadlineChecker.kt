package com.fawrika.app.core.notifications

import android.content.Context
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.di.AppContainer
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.PickDto
import com.fawrika.app.core.model.PlayerDto
import com.fawrika.app.core.network.RetrofitClient
import com.fawrika.app.core.network.safeApiCall
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmartDeadlineCheckResult(
    val alerts: List<String>,
    val hasIssues: Boolean,
    val checkedSquad: Boolean
) {
    fun formatBody(
        context: Context,
        minutesLeft: Long,
        formattedDeadline: String
    ): String {
        val header = tr(
            context,
            "متبقي $minutesLeft دقيقة على الديدلاين ($formattedDeadline).",
            "$minutesLeft min left until deadline ($formattedDeadline)."
        )
        return if (hasIssues) {
            buildString {
                append(header)
                append("\n")
                alerts.take(4).forEach { line ->
                    append("• ").append(line).append("\n")
                }
            }.trimEnd()
        } else if (checkedSquad) {
            tr(
                context,
                "$header تشكيلتك جاهزة بدون إصابات أو Blank GW أو خطر نزول سعر قريب.",
                "$header Your squad looks ready — no injuries, Blank GW starters, or imminent price drops."
            )
        } else {
            tr(
                context,
                "متبقي $minutesLeft دقيقة فقط على إغلاق الانتقالات ($formattedDeadline). لا تنسَ حفظ تشكيلتك وتحديد الكابتن!",
                "Only $minutesLeft min left until transfer deadline ($formattedDeadline). Don't forget to save your squad and pick your captain!"
            )
        }
    }
}

/**
 * فحص ذكي للتشكيلة قبل الديدلاين بساعة لاكتشاف:
 * 1) إصابة أو إيقاف أو شك في جاهزية الكابتن أو أحد الأساسيين.
 * 2) وجود لاعب أساسي لديه Blank GW في الجولة القادمة.
 * 3) لاعب في التشكيلة قريب من انخفاض سعره.
 */
object SmartPreDeadlineChecker {

    private const val DEFAULT_TOTAL_PLAYERS = 11_000_000
    private const val FALL_MIN_NET_OUT = -30_000
    private const val FALL_MIN_PROGRESS_OWNED = 85

    suspend fun evaluate(
        context: Context,
        userPrefs: UserPrefs,
        targetGwId: Int
    ): SmartDeadlineCheckResult = withContext(Dispatchers.IO) {
        val managerId = userPrefs.savedManagerId
            ?: return@withContext SmartDeadlineCheckResult(
                alerts = emptyList(),
                hasIssues = false,
                checkedSquad = false
            )

        val bootstrap = safeApiCall("smart_deadline_bootstrap") {
            RetrofitClient.api.getBootstrap()
        } ?: return@withContext SmartDeadlineCheckResult(
            alerts = emptyList(),
            hasIssues = false,
            checkedSquad = false
        )

        val playersById = bootstrap.elements.associateBy { it.id }

        // تحديد آخر جولة لعبها المدير لجلب أحدث تشكيلة، مع الرجوع للنسخة المحلية في SQLite عند الحاجة
        val fallbackGw = bootstrap.events
            .lastOrNull { it.id < targetGwId }?.id
            ?: (targetGwId - 1).coerceAtLeast(1)

        val remotePicks = safeApiCall("smart_deadline_picks_$managerId") {
            RetrofitClient.api.getManagerPicks(managerId, fallbackGw).picks.orEmpty()
        }.orEmpty()

        val picks: List<PickDto> = remotePicks.ifEmpty {
            AppContainer.localDbOrNull()
                ?.loadLatestManagerSnapshot(managerId)
                ?.picks
                .orEmpty()
        }

        if (picks.isEmpty()) {
            return@withContext SmartDeadlineCheckResult(
                alerts = emptyList(),
                hasIssues = false,
                checkedSquad = false
            )
        }

        val upcomingFixtures = safeApiCall("smart_deadline_fixtures_gw$targetGwId") {
            FixturesRepository.getGameweek(targetGwId)
        }.orEmpty()

        val playingTeamIds: Set<Int> = upcomingFixtures
            .flatMap { listOf(it.teamH, it.teamA) }
            .toSet()

        val alerts = mutableListOf<String>()

        // 1) فحص الكابتن أولاً
        val captainPick = picks.firstOrNull { it.isCaptain || it.multiplier >= 2 }
        val captainPlayer = captainPick?.let { playersById[it.playerId] }
        if (captainPlayer != null && captainPlayer.status != "a") {
            val statusLabel = statusText(context, captainPlayer.status)
            alerts += tr(
                context,
                "الكابتن ${captainPlayer.name} $statusLabel!",
                "Captain ${captainPlayer.name} is $statusLabel!"
            )
        }

        // 2) فحص الأساسيين (Blank GW أو إصابة/إيقاف غير الكابتن)
        val starters = picks.filter { it.pitchPosition in 1..11 }
        if (playingTeamIds.isNotEmpty()) {
            val blankStarters = starters.mapNotNull { pick ->
                val p = playersById[pick.playerId] ?: return@mapNotNull null
                p.takeIf { it.teamId !in playingTeamIds }
            }
            if (blankStarters.isNotEmpty()) {
                val names = blankStarters.take(2).joinToString(tr(context, "، ", ", ")) { it.name }
                val extra = if (blankStarters.size > 2) " +${blankStarters.size - 2}" else ""
                alerts += tr(
                    context,
                    "Blank GW أساسي: $names$extra",
                    "Blank GW starter(s): $names$extra"
                )
            }
        }

        val injuredStarters = starters.mapNotNull { pick ->
            val p = playersById[pick.playerId] ?: return@mapNotNull null
            p.takeIf {
                it.id != captainPlayer?.id && it.status in setOf("i", "s", "u")
            }
        }
        if (injuredStarters.isNotEmpty()) {
            val names = injuredStarters.take(2).joinToString(tr(context, "، ", ", ")) { it.name }
            val extra = if (injuredStarters.size > 2) " +${injuredStarters.size - 2}" else ""
            alerts += tr(
                context,
                "أساسي غير جاهز: $names$extra",
                "Unavailable starter(s): $names$extra"
            )
        }

        // 3) فحص لاعبي التشكيلة المهددين بنزول السعر
        val fallRisks = picks.mapNotNull { pick ->
            val p = playersById[pick.playerId] ?: return@mapNotNull null
            val pct = estimatePriceFallProgress(p) ?: return@mapNotNull null
            p to pct
        }.sortedByDescending { it.second }

        if (fallRisks.isNotEmpty()) {
            val topFall = fallRisks.first()
            alerts += if (fallRisks.size == 1) {
                tr(
                    context,
                    "${topFall.first.name} قرب ينزل سعره (${topFall.second}%)",
                    "${topFall.first.name} is close to a price drop (${topFall.second}%)"
                )
            } else {
                tr(
                    context,
                    "${fallRisks.size} لاعبين قربوا ينزل سعرهم (أبرزهم ${topFall.first.name} ${topFall.second}%)",
                    "${fallRisks.size} players near a price drop (top: ${topFall.first.name} ${topFall.second}%)"
                )
            }
        }

        SmartDeadlineCheckResult(
            alerts = alerts,
            hasIssues = alerts.isNotEmpty(),
            checkedSquad = true
        )
    }

    private fun estimatePriceFallProgress(player: PlayerDto): Int? {
        if (player.priceChangeEvent <= -3) return null
        val netTransfers = player.transfersInEvent - player.transfersOutEvent
        if (netTransfers >= FALL_MIN_NET_OUT) return null

        val ownership = player.ownership.toDoubleOrNull() ?: 0.0
        val ownersCount = (ownership / 100.0) * DEFAULT_TOTAL_PLAYERS
        val statusFactor = if (player.status != "a") 0.65 else 1.0
        val fallThreshold = max(45_000.0, ownersCount * 0.075 * statusFactor)
        val progress = ((abs(netTransfers) / fallThreshold) * 100.0).toInt()
        return if (progress >= FALL_MIN_PROGRESS_OWNED) min(progress, 99) else null
    }

    private fun statusText(context: Context, status: String): String = when (status) {
        "i" -> tr(context, "مصاب", "injured")
        "s" -> tr(context, "موقوف", "suspended")
        "u" -> tr(context, "غير متاح", "unavailable")
        "d" -> tr(context, "مشكوك في مشاركته", "doubtful")
        else -> tr(context, "غير جاهز", "flagged")
    }
}
