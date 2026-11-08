package com.example.fawrikapl.core.model

enum class MatchStatus {
    UPCOMING,
    LIVE,
    FINISHED
}

enum class LeagueSortMode(val title: String) {
    OVERALL("Overall Rank"),
    WEEKLY("GW Rank"),
    MONTHLY("Month Rank")
}


