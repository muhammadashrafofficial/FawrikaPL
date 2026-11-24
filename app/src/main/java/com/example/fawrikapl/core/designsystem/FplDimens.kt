// ==========================================
// File: FplDimens.kt
// ==========================================

package com.example.fawrikapl.core.designsystem

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object FplDimens {
    val BottomBarHeight: Dp = 72.dp
    val BottomBarMargin: Dp = 16.dp
    val ContentBottomGap: Dp = 12.dp
}

/** المسافة اللي المحتوى القابل للتمرير يسيبها تحت عشان الشريط العائم ما يغطيش آخر عنصر. */
@Composable
fun bottomBarContentPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return FplDimens.BottomBarHeight + FplDimens.BottomBarMargin + navInset + FplDimens.ContentBottomGap
}
