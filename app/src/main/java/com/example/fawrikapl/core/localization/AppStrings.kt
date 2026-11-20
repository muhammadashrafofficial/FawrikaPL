package com.example.fawrikapl.core.localization

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.find { it.code == code } ?: ENGLISH
    }
}

data class AppStrings(
    // التنقل السفلي (Bottom Navigation)
    val navHome: String,
    val navMarket: String,
    val navHub: String,
    val navPitch: String,
    val navAccount: String,

    // الشاشة الرئيسية (Home)
    val homeTitle: String,
    val awayTitle: String,
    val oneMatchCenterTitle: String,
    val oneElseMatchCenterTitle: String,
    val viewTeamDetails: String,
    val upcomingBadge: String,
    val finalBadge: String,
    val matchCenterTitle: String,
    val matchCenterSubtitle: String,
    val liveBadge: String,
    val liveNowBadge: String,
    val idBadge: String,
    val overallRank: String,
    val showLess: String,
    val showAllMatches: (Int) -> String,
    val noFixturesAvailable: (Int) -> String,
    val captainRadarTitle: String,
    val yourPoints: String,
    val displayTeam: String,
    val captainRadarSubtitle: String,

    // نافذة تفاصيل المباراة (Match Sheet)
    val liveMatchTitle: String,
    val matchCenterSheetTitle: String,
    val tabGame: String,
    val tabLineup: String,
    val matchEvents: String,
    val goals: String,
    val assists: String,
    val penaltiesSaved: String,
    val penaltiesMissed: String,
    val ownGoals: String,
    val redCards: String,
    val yellowCards: String,
    val liveBpsTitle: String,
    val tapPlayerForStats: String,
    val inSquadBadge: String,
    val viewClub: String,
    val probableBadge: String,
    val benchCandidates: String,
    val substitutesUsed: String,
    val upcomingStatus: String,
    val finalStatus: String,

    // بروفايل النادي (Team Profile)
    val clubProfileTitle: String,
    val recentForm: String,
    val tabFixtures: String,
    val tabTable: String,
    val tabSquad: String,
    val upcomingFixturesCount: (Int) -> String,
    val noUpcomingFixtures: String,
    val goalkeepers: String,
    val defenders: String,
    val midfielders: String,
    val forwards: String,

    // تفاصيل اللاعب (Player Dialog)
    val price: String,
    val totalPts: String,
    val gwPts: String,
    val bonus: String,
    val form: String,
    val selected: String,
    val upcomingFixturesFdr: String,
    val recentGameweeks: String,
    val addToBoard: String,
    val close: String,
    val tryAgain: String,

    // الحساب والإعدادات (Account & Settings)
    val appLanguage: String,
    val appLanguageSubtitle: String,
    val deadlineReminderOn: String,
    val deadlineReminderOff: String,
    val priceAlertsTitle: String,
    val myTeamAlertsTitle: String,
    val priceAlertsReminderOff: String,
    val priceAlertsReminderOn: String,
    val themeState: String,
    val chooseTheme: String,
    val fdrTitle: String,
    val fdrSubtitle: String,
    val stateOfAccount: String,
    val stateOfID: String,
    val autoSaveState: String,
    val changeID: String,
    val linkState: String,
    val autoSaveID: String,
    val saveTeam: String,
    val displayMyTeam :String,
    val totalPointWord  :String,
    val gwPointWord     :String,
    val overallRankWord :String,


    )