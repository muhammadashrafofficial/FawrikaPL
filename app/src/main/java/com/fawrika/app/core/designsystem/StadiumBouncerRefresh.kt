package com.fawrika.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.localization.tr
import kotlinx.coroutines.delay

/**
 * مؤشر تحديث مخصص بنمط «الكرة المرتدّة على خط الملعب» (Proposal 4).
 * يعمل بسلاسة في الثيم الداكن والنهاري ويعرض ومضة اكتمال عند انتهاء التحديث.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StadiumBouncerRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState,
    modifier: Modifier = Modifier
) {
    var wasRefreshing by remember { mutableStateOf(false) }
    var showDoneSpark by remember { mutableStateOf(false) }

    LaunchedEffect(isRefreshing) {
        if (wasRefreshing && !isRefreshing) {
            showDoneSpark = true
            delay(750)
            showDoneSpark = false
        }
        wasRefreshing = isRefreshing
    }

    val pullFraction = state.distanceFraction.coerceIn(0f, 1.35f)
    val isVisible = isRefreshing || showDoneSpark || pullFraction > 0.04f

    val stageAlpha by animateFloatAsState(
        targetValue = if (isVisible) {
            if (isRefreshing || showDoneSpark) 1f else (pullFraction * 1.4f).coerceIn(0f, 1f)
        } else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "bouncerAlpha"
    )

    val stageOffsetY by animateFloatAsState(
        targetValue = when {
            isRefreshing || showDoneSpark -> 0f
            else -> (-24f + pullFraction.coerceAtMost(1f) * 24f)
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "bouncerOffsetY"
    )

    // فيزياء الارتداد المستمر أثناء التحديث
    val infiniteTransition = rememberInfiniteTransition(label = "ballBounceTransition")
    val bounceProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ballBounceProgress"
    )

    // دوران خفيف للكرة أثناء السحب
    val pullRotation = (pullFraction * 260f)

    // إزاحة رأسية ومطاطية (squash & stretch)
    val ballOffsetY = when {
        isRefreshing -> -bounceProgress * 20f
        showDoneSpark -> -6f
        else -> -(1f - pullFraction.coerceAtMost(1f)) * 8f
    }
    val ballScaleX = when {
        isRefreshing -> 1.08f - bounceProgress * 0.14f
        else -> 0.85f + pullFraction.coerceAtMost(1f) * 0.18f
    }
    val ballScaleY = when {
        isRefreshing -> 0.90f + bounceProgress * 0.18f
        else -> 0.85f + pullFraction.coerceAtMost(1f) * 0.18f
    }

    val statusText = when {
        showDoneSpark -> tr("تم التحديث ✨", "Updated ✨")
        isRefreshing -> tr("جاري جلب البيانات...", "Refreshing data...")
        pullFraction >= 1f -> tr("أفلت!", "Release!")
        else -> tr("اسحب لإطلاق الكرة", "Pull to kick off")
    }

    if (stageAlpha > 0.01f) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(88.dp)
                .alpha(stageAlpha)
                .graphicsLayer { translationY = stageOffsetY.dp.toPx() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // ومضة النجوم الخفيفة عند اكتمال التحديث
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDoneSpark,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(300)),
                        modifier = Modifier.offset(y = (-22).dp)
                    ) {
                        Text(
                            text = "✨   ✨",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "⚽",
                        fontSize = 23.sp,
                        modifier = Modifier.graphicsLayer {
                            translationY = ballOffsetY.dp.toPx()
                            scaleX = ballScaleX
                            scaleY = ballScaleY
                            rotationZ = if (isRefreshing) bounceProgress * 22f else pullRotation
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // خط الملعب المضيء بتدرج أخضر -> ذهبي -> أخضر
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    FplGreen,
                                    FplGold,
                                    FplGreen,
                                    Color.Transparent
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = statusText,
                    color = if (showDoneSpark) FplGreen else FplText.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
