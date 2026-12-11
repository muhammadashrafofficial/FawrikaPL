package com.example.fawrikapl.features.home.analysis

enum class AnalyzeTab(val title: String) {
    OVERVIEW("Overview"),
    HEALTH("Health"),
    RANK_HISTORY("Rank History"),
    SHARE_CARD("Share Card");

    fun localizedTitle(isArabic: Boolean): String = if (!isArabic) title else when (this) {
        OVERVIEW -> "نظرة عامة"
        HEALTH -> "الصحة والمالية"
        RANK_HISTORY -> "سجل الترتيب"
        SHARE_CARD -> "بطاقة المشاركة"
    }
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
    val rankDelta: Int,
    val chipUsed: String? = null,
    val subNote: String = ""
)

sealed interface AnalyzeScreenState {
    data object Loading : AnalyzeScreenState
    data class Error(val message: String) : AnalyzeScreenState
    data class Success(val data: AnalyzeUiState) : AnalyzeScreenState
}

data class AnalyzeUiState(
    val teamName: String = "Fawrika FC",
    val managerId: Int = 0,
    val currentGw: Int = 1,
    val gwPoints: Int = 0,
    val overallRank: Int = 0,
    val rankDelta: Int = 0,
    val peakRank: Int = 0,
    val healthScore: Int = 100,
    val healthLabel: String = "Optimal",
    val teamValue: Double = 100.0,
    val sellValue: Double = 100.0,
    val inBank: Double = 0.0,
    val alerts: List<SquadAlert> = emptyList(),
    val clubExposure: List<ClubExposure> = emptyList(),
    val rankHistory: List<GwRankPoint> = emptyList(),
    val captainPointsTotal: Int = 0,
    val optimalCaptainPointsTotal: Int = 0,
    val mvpName: String = "-",
    val mvpPoints: Int = 0,
    val mvpNote: String = "",
    val captainName: String = "-",
    val captainGwPoints: Int = 0,
    val benchPoints: Int = 0
) {
    val captainEfficiency: Float
        get() = if (optimalCaptainPointsTotal > 0) {
            (captainPointsTotal.toFloat() / optimalCaptainPointsTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f
}