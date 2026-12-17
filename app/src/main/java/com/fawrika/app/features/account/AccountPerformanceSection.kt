package com.fawrika.app.features.account

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.data.DiagnosticLogEntry
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.LocalCacheSummary
import com.fawrika.app.core.designsystem.FplCyan
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplOrange
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.di.AppContainer
import com.fawrika.app.core.localization.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AccountPerformanceSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf(LocalCacheSummary()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTrigger) {
        val db = AppContainer.localDbOrNull() ?: return@LaunchedEffect
        summary = withContext(Dispatchers.IO) { db.getCacheSummary() }
    }

    val clearedMsg = tr("تم مسح الكاش المحلي بنجاح", "Offline cache cleared")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccountSectionHeader(title = tr("الأداء والكاش المحلي", "PERFORMANCE & OFFLINE CACHE"))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FplSurface),
            border = BorderStroke(1.dp, FplText.copy(alpha = 0.1f))
        ) {
            Column {
                AccountSettingsRow(
                    icon = Icons.Default.Storage,
                    iconTint = FplGreen,
                    title = tr("الكاش الأوفلاين (SQLite)", "Offline SQLite Cache"),
                    subtitle = tr(
                        "مباريات: ${summary.fixturesEntries} • فرق: ${summary.managerSnapshots} • تحليلات: ${summary.analysisEntries}",
                        "Fixtures: ${summary.fixturesEntries} • Squads: ${summary.managerSnapshots} • Analyses: ${summary.analysisEntries}"
                    ),
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                AppContainer.localDbOrNull()?.clearAllCaches()
                            }
                            FixturesRepository.invalidate()
                            refreshTrigger++
                            Toast.makeText(context, clearedMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    trailingContent = {
                        StatusChipBadge(
                            text = tr("مسح", "Clear"),
                            accentColor = FplOrange,
                            isHighlighted = summary.totalCachedItems > 0
                        )
                    }
                )

                HorizontalDivider(
                    color = FplText.copy(alpha = 0.08f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                AccountSettingsRow(
                    icon = Icons.Default.BugReport,
                    iconTint = FplCyan,
                    title = tr("سجل التشخيص والأداء", "Diagnostics & Crash Log"),
                    subtitle = tr(
                        "مراقبة الأعطال والطلبات البطيئة محلياً",
                        "Local crash & slow-network diagnostics"
                    ),
                    onClick = { showDiagnosticsDialog = true },
                    trailingContent = {
                        StatusChipBadge(
                            text = "${summary.diagnosticsCount}",
                            accentColor = if (summary.diagnosticsCount > 0) FplCyan else FplText.copy(alpha = 0.6f),
                            isHighlighted = summary.diagnosticsCount > 0
                        )
                    }
                )
            }
        }
    }

    if (showDiagnosticsDialog) {
        DiagnosticsLogDialog(
            onDismiss = { showDiagnosticsDialog = false },
            onCleared = { refreshTrigger++ }
        )
    }
}

@Composable
private fun DiagnosticsLogDialog(
    onDismiss: () -> Unit,
    onCleared: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var logs by remember { mutableStateOf<List<DiagnosticLogEntry>>(emptyList()) }
    val timeFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.US) }

    LaunchedEffect(Unit) {
        val db = AppContainer.localDbOrNull() ?: return@LaunchedEffect
        logs = withContext(Dispatchers.IO) { db.loadRecentDiagnostics(30) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FplSurface,
        title = {
            Text(
                text = tr("سجل التشخيص والأداء", "Diagnostics & Crash Log"),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            if (logs.isEmpty()) {
                Text(
                    text = tr("لا توجد أعطال أو تحذيرات مسجلة حالياً.", "No crashes or slow-operation logs recorded."),
                    color = FplText.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(logs, key = { it.id }) { entry ->
                        val accent = when (entry.level) {
                            "CRASH" -> FplPink
                            "ERROR" -> FplOrange
                            else -> FplCyan
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplDarkBg.copy(alpha = 0.8f))
                                .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.level} • ${entry.tag}",
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = timeFormat.format(Date(entry.createdAt)),
                                    color = FplText.copy(alpha = 0.55f),
                                    fontSize = 10.sp
                                )
                            }
                            Text(
                                text = entry.message,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("إغلاق", "Close"), color = FplGreen, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (logs.isNotEmpty()) {
                TextButton(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                AppContainer.localDbOrNull()?.clearDiagnostics()
                            }
                            logs = emptyList()
                            onCleared()
                        }
                    }
                ) {
                    Text(tr("مسح السجل", "Clear Log"), color = FplPink, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
