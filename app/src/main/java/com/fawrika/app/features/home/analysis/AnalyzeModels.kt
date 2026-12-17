package com.fawrika.app.features.home.analysis

enum class AnalyzeTab(val title: String) {
    DECISIONS("Decisions"),
    HEALTH("Squad"),
    RANK_HISTORY("Season"),
    SHARE_CARD("Share");

    fun localizedTitle(isArabic: Boolean): String = if (!isArabic) title else when (this) {
        DECISIONS -> "القرارات"
        HEALTH -> "التشكيلة"
        RANK_HISTORY -> "الموسم"
        SHARE_CARD -> "المشاركة"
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

data class CaptainGwAudit(
    val gw: Int,
    val captainId: Int,
    val captainName: String,
    val captainPoints: Int,
    val optimalPlayerId: Int,
    val optimalPlayerName: String,
    val optimalPoints: Int,
    val missedPoints: Int,
    val wasOptimal: Boolean,
    val wasTripleCaptain: Boolean = false
)

data class BenchGwPoint(
    val gw: Int,
    val points: Int,
    val usedBenchBoost: Boolean = false
)

data class TransferAuditItem(
    val gw: Int,
    val playerInId: Int,
    val playerInName: String,
    val playerInTeam: String,
    val playerOutId: Int,
    val playerOutName: String,
    val playerOutTeam: String,
    val pointsIn: Int,
    val pointsOut: Int,
    val netDiff: Int,
    val gwsEvaluated: Int
)

data class DecisionAuditUi(
    val overallScore: Int = 0,
    val overallGrade: String = "-",
    val analyzedGwsCount: Int = 0,
    // Captaincy Efficiency
    val captainPointsTotal: Int = 0,
    val optimalCaptainPointsTotal: Int = 0,
    val missedCaptainPoints: Int = 0,
    val optimalCaptainHits: Int = 0,
    val captainAudits: List<CaptainGwAudit> = emptyList(),
    val bestCaptainHit: CaptainGwAudit? = null,
    val worstCaptainMiss: CaptainGwAudit? = null,
    // Bench Regret (Full Season)
    val totalBenchPoints: Int = 0,
    val avgBenchPoints: Double = 0.0,
    val worstBenchGw: BenchGwPoint? = null,
    val recentBenchGws: List<BenchGwPoint> = emptyList(),
    val benchBoostGw: Int? = null,
    val benchBoostPoints: Int = 0,
    // Transfer ROI
    val totalSeasonTransfers: Int = 0,
    val totalSeasonHits: Int = 0,
    val evaluatedTransfersCount: Int = 0,
    val grossTransferRoi: Int = 0,
    val hitsInEvaluatedWindow: Int = 0,
    val netTransferRoi: Int = 0,
    val bestTransfer: TransferAuditItem? = null,
    val worstTransfer: TransferAuditItem? = null,
    val recentTransfers: List<TransferAuditItem> = emptyList()
) {
    val captainEfficiency: Float
        get() = if (optimalCaptainPointsTotal > 0) {
            (captainPointsTotal.toFloat() / optimalCaptainPointsTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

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
    val totalPoints: Int = 0,
    val overallRank: Int = 0,
    val rankDelta: Int = 0,
    val peakRank: Int = 0,
    val greenArrowsCount: Int = 0,
    val redArrowsCount: Int = 0,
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
    val benchPoints: Int = 0,
    val decisionAudit: DecisionAuditUi = DecisionAuditUi()
) {
    val captainEfficiency: Float
        get() = if (optimalCaptainPointsTotal > 0) {
            (captainPointsTotal.toFloat() / optimalCaptainPointsTotal.toFloat()).coerceIn(0f, 1f)
        } else 0f
}
