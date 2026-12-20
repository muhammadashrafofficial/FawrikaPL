package com.fawrika.app.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable

/**
 * سلوك سحب موحّد وخفيف لجميع التابات الرئيسية والفرعية في التطبيق:
 * - يستجيب لسحب خفيف (28% بدلاً من 50% الافتراضية).
 * - يمنع القفز العشوائي لأكثر من صفحة أثناء السحب السريع.
 * - حركة ارتداد صفرية ناعمة (NoBouncy) للاستقرار بسرعة وسلاسة.
 */
@Composable
fun rememberSmoothPagerFlingBehavior(
    state: PagerState
): TargetedFlingBehavior = PagerDefaults.flingBehavior(
    state = state,
    pagerSnapDistance = PagerSnapDistance.atMost(1),
    snapAnimationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    ),
    snapPositionalThreshold = 0.28f
)
