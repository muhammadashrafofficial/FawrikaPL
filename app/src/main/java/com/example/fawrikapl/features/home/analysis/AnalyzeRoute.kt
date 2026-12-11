package com.example.fawrikapl.features.home.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fawrikapl.core.localization.AppLanguage
import com.example.fawrikapl.core.localization.LocalAppLanguage
import com.example.fawrikapl.ui.theme.FplDarkBg
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplSurface
import com.example.fawrikapl.ui.theme.FplText

@Composable
fun AnalyzeRoute(
    managerId: Int,
    gameweek: Int,
    onBack: () -> Unit,
    onPlayerClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel: AnalyzeViewModel = viewModel(
        key = "analyze_${managerId}_$gameweek",
        factory = AnalyzeViewModel.Factory(managerId = managerId, gameweek = gameweek)
    )
    val screenState by viewModel.uiState.collectAsStateWithLifecycle()
    val isArabic = LocalAppLanguage.current == AppLanguage.ARABIC

    when (val state = screenState) {
        is AnalyzeScreenState.Success -> {
            AnalyzeScreen(
                state = state.data,
                onBack = onBack,
                onPlayerClick = onPlayerClick,
                modifier = modifier
            )
        }

        is AnalyzeScreenState.Loading,
        is AnalyzeScreenState.Error -> {
            AnalyzeStatusScaffold(
                isLoading = state is AnalyzeScreenState.Loading,
                errorMessage = (state as? AnalyzeScreenState.Error)?.message,
                isArabic = isArabic,
                onBack = onBack,
                onRetry = viewModel::loadAnalysis,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AnalyzeStatusScaffold(
    isLoading: Boolean,
    errorMessage: String?,
    isArabic: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FplDarkBg)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FplSurface)
                .border(1.dp, FplText.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = if (isArabic) "رجوع" else "Back",
                tint = Color.White
            )
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = FplGreen)
                    Text(
                        text = if (isArabic) "جاري تحليل التشكيلة وسجل الموسم..." else "Analyzing squad & season history...",
                        color = FplText.copy(alpha = 0.65f),
                        fontSize = 13.sp
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errorMessage ?: if (isArabic) "تعذر تحميل التحليل" else "Unable to load analysis",
                        color = FplPink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FplGreen,
                            contentColor = Color(0xFF052113)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isArabic) "إعادة المحاولة" else "Retry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}