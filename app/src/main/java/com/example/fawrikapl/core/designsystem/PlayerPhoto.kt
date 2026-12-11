package com.example.fawrikapl.core.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage

@Composable
fun PlayerKitOrPhoto(
    playerCode: Int?,
    teamCode: Int?,
    teamShort: String,
    isGoalkeeper: Boolean,
    modifier: Modifier = Modifier
) {
    if (USE_SAFE_MODE || playerCode == null || playerCode <= 0) {
        TeamKitIcon(teamCode, teamShort, isGoalkeeper, modifier)
        return
    }
    val url = remember(playerCode) {
        "https://resources.premierleague.com/premierleague/photos/players/110x140/p$playerCode.png"
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        alignment = Alignment.TopCenter,
        modifier = modifier,
        loading = { TeamKitIcon(teamCode, teamShort, isGoalkeeper, Modifier.fillMaxSize()) },
        error = { TeamKitIcon(teamCode, teamShort, isGoalkeeper, Modifier.fillMaxSize()) }
    )
}
