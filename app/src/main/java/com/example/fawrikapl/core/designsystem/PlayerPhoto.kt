package com.example.fawrikapl.core.designsystem

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage

/**
 * USE_SAFE_MODE = true  -> نفس الـkit الحالي بالظبط (TeamKitIcon).
 * USE_SAFE_MODE = false -> صورة اللاعب الرسمية من موارد PL (PNG شفاف، مسار opta: p{code})، وأثناء التحميل أو لو فشلت
 *                          أو لو الكود غير متوفر يظهر الـkit.
 * playerCode = PlayerDto.code (حقل "code" في FPL bootstrap-static، مش الـid).
 */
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
