package com.fawrika.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

private fun TextStyle.fpl() = copy(fontFamily = CairoFontFamily, letterSpacing = 0.sp)

private val base = Typography()

val FplTypography = Typography(
    displayLarge = base.displayLarge.fpl(),
    displayMedium = base.displayMedium.fpl(),
    displaySmall = base.displaySmall.fpl(),
    headlineLarge = base.headlineLarge.fpl(),
    headlineMedium = base.headlineMedium.fpl(),
    headlineSmall = base.headlineSmall.fpl(),
    titleLarge = base.titleLarge.fpl(),
    titleMedium = base.titleMedium.fpl(),
    titleSmall = base.titleSmall.fpl(),
    bodyLarge = base.bodyLarge.fpl(),
    bodyMedium = base.bodyMedium.fpl(),
    bodySmall = base.bodySmall.fpl(),
    labelLarge = base.labelLarge.fpl(),
    labelMedium = base.labelMedium.fpl(),
    labelSmall = base.labelSmall.fpl()
)