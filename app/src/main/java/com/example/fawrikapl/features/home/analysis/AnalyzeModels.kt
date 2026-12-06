package com.example.fawrikapl.features.home.analysis

enum class AnalyzeTab(val title: String) {
    OVERVIEW("Overview"),
    HEALTH("Health"),
    RANK_HISTORY("Rank History"),
    SHARE_CARD("Share Card")
}

enum class AlertSeverity { WARNING, DANGER }

data class SquadAlert(
    val title: String,
    val subtitle: String,
    val badge: String,
    val severity: AlertSeverity,
    val playerId: Int = 0
)

data class ClubExposure(
    val clubShortName: String,
    val count: Int,
    val maxLimit: Int = 3
)

data class GwRankPoint(
    val gw: Int,
    val overallRank: Int,
    val gwPoints: Int,
    val rankDelta: Int, // موجب = سهم أخضر (صعود)، سالب = سهم أحمر (هبوط)
    val chipUsed: String? = null, // "WC", "TC", "BB", "FH"
    val subNote: String = ""
)

data class AnalyzeUiState(
    val teamName: String = "Fawrika FC",
    val managerId: Int = 0,
    val currentGw: Int = 14,
    val gwPoints: Int = 74,
    val overallRank: Int = 303_132,
    val rankDelta: Int = 120_205,
    val peakRank: Int = 142_000,
    // Squad Health & Financials
    val healthScore: Int = 88,
    val healthLabel: String = "Optimal",
    val teamValue: Double = 103.4,
    val sellValue: Double = 101.8,
    val inBank: Double = 1.6,
    val alerts: List<SquadAlert> = emptyList(),
    val clubExposure: List<ClubExposure> = emptyList(),
    // Season Rank & Captaincy
    val rankHistory: List<GwRankPoint> = emptyList(),
    val captainPointsTotal: Int = 142,
    val optimalCaptainPointsTotal: Int = 178,
    // Share Card Summary
    val mvpName: String = "Wirtz",
    val mvpPoints: Int = 16,
    val mvpNote: String = "Goal + Assist",
    val captainName: String = "Salah",
    val captainGwPoints: Int = 14,
    val benchPoints: Int = 11
) {
    val captainEfficiency: Float
        get() = if (optimalCaptainPointsTotal > 0) {
            (captainPointsTotal.toFloat() / optimalCaptainPointsTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f
}