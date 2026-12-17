package com.fawrika.app.features.home.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val WarningAmber = Color(0xFFFFB020)

@Composable
internal fun ShareSummaryBanner(
    state: AnalyzeUiState,
    isArabic: Boolean,
    onOpenShareCard: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = FplSurface,
        border = BorderStroke(1.5.dp, FplGreen.copy(alpha = 0.55f)),
        modifier = Modifier.clickable { onOpenShareCard() }
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(FplGreen.copy(alpha = 0.12f), FplCyan.copy(alpha = 0.08f))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "ملخص GW${state.currentGw} • ${state.gwPoints} نقطة" else "GW${state.currentGw} SUMMARY • ${state.gwPoints} PTS",
                    color = FplGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(FplGreen.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabic) "افتح البطاقة ←" else "Open Card →",
                        color = FplGreen,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatChip(
                    label = if (isArabic) "النجم" else "MVP",
                    value = "${state.mvpName} (${state.mvpPoints})",
                    accent = FplCyan,
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    label = if (isArabic) "الكابتن" else "CAPT",
                    value = "${state.captainName} (${state.captainGwPoints})",
                    accent = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                MiniStatChip(
                    label = if (isArabic) "الدكة" else "BENCH",
                    value = "${state.benchPoints}",
                    accent = FplPink,
                    modifier = Modifier.weight(0.75f)
                )
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FplDarkBg.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        Text(value, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ShareCardTabContent(state: AnalyzeUiState, isArabic: Boolean) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ShareableGwPoster(state = state, isArabic = isArabic)

        Button(
            onClick = { scope.launch { SharePosterHelper.saveStateToGallery(context, state, isArabic) } },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FplSurface,
                contentColor = FplGreen
            ),
            border = BorderStroke(1.dp, FplGreen.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isArabic) "حفظ الصورة في المعرض" else "Save to Gallery",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ShareableGwPoster(state: AnalyzeUiState, isArabic: Boolean) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    val deltaColor = if (state.rankDelta >= 0) FplGreen else FplPink

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FplSurface,
        border = BorderStroke(1.5.dp, FplGreen.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            FplGreen.copy(alpha = 0.14f),
                            FplCyan.copy(alpha = 0.05f),
                            FplDarkBg.copy(alpha = 0.45f)
                        )
                    )
                )
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(FplGreen, FplCyan)))
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isArabic) "ملخص الجولة ${state.currentGw}" else "GW${state.currentGw} SUMMARY",
                    color = Color(0xFF042012),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Text(state.teamName, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(FplDarkBg.copy(alpha = 0.65f))
                    .border(1.dp, FplGreen.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                    .padding(vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${state.gwPoints}", color = FplGreen, fontSize = 56.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "نقطة" else "PTS",
                        color = FplGreen,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = if (isArabic) "الترتيب العام" else "OVERALL RANK",
                    color = FplText.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(numFormat.format(state.overallRank), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    val arrow = if (state.rankDelta >= 0) "▲ +" else "▼ "
                    Text(
                        text = "$arrow${numFormat.format(abs(state.rankDelta))}",
                        color = deltaColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(deltaColor.copy(alpha = 0.16f))
                            .border(1.dp, deltaColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterStatBox(
                    title = if (isArabic) "نجم الجولة" else "MVP",
                    main = "${state.mvpName} (${state.mvpPoints})",
                    sub = state.mvpNote,
                    accent = FplCyan,
                    modifier = Modifier.weight(1f)
                )
                PosterStatBox(
                    title = if (isArabic) "الكابتن" else "CAPTAIN",
                    main = "${state.captainName} (${state.captainGwPoints})",
                    sub = if (isArabic) "نقاط القيادة" else "Captaincy return",
                    accent = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            PosterStatBox(
                title = if (isArabic) "نقاط الدكة" else "ON BENCH",
                main = if (isArabic) "${state.benchPoints} نقطة" else "${state.benchPoints} pts",
                sub = if (isArabic) "نقاط البدلاء غير المحتسبة" else "Unused bench points",
                accent = FplPink,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PosterStatBox(title: String, main: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(FplDarkBg.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.Star, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            Text(title, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(main, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = FplText.copy(alpha = 0.65f), fontSize = 11.sp)
    }
}
