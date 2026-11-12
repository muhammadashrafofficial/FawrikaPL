package com.example.fawrikapl.features.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fawrikapl.core.designsystem.StatColumn
import com.example.fawrikapl.core.model.ManagerDto
import com.example.fawrikapl.ui.theme.FplCyan
import com.example.fawrikapl.ui.theme.FplGreen
import com.example.fawrikapl.ui.theme.FplPink
import com.example.fawrikapl.ui.theme.FplPurple
import com.example.fawrikapl.ui.theme.FplSurface

@Composable
fun ManagerAccountScreen(
    savedManagerId: Int?,
    managerInfo: ManagerDto?,
    isManagerLoading: Boolean,
    managerError: String?,
    onLoadManager: (String) -> Unit,
    onClearManager: () -> Unit,
    myTeamNotificationsEnabled: Boolean = false,
    onToggleMyTeamNotifications: () -> Unit = {},
    onGoToMyTeamPitch: () -> Unit,
) {
    var isEditingCode by remember(savedManagerId) { mutableStateOf(savedManagerId == null) }
    var managerIdInput by remember(savedManagerId) {
        mutableStateOf(savedManagerId?.toString() ?: "")
    }

    // Add FocusManager to handle keyboard dismissal
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 110.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Manager ID Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = FplSurface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (savedManagerId != null && !isEditingCode) "Current account" else "Manager ID",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        if (savedManagerId != null && !isEditingCode) {
                            Surface(
                                color = FplGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "ID: #$savedManagerId",
                                    color = FplGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!isEditingCode && savedManagerId != null) {
                        Text(
                            text = "Auto save for code",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { isEditingCode = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = FplPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Change ID",
                                    color = FplPurple,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onClearManager()
                                    managerIdInput = ""
                                    isEditingCode = true
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, FplPink)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = FplPink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Unlink",
                                    color = FplPink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Auto save ID",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = managerIdInput,
                            onValueChange = { newValue ->
                                // Filter out non-numeric characters immediately
                                if (newValue.all { it.isDigit() }) {
                                    managerIdInput = newValue
                                }
                            },
                            label = { Text("Write ID here (ex: 123456)") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done // Add Done action
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (managerIdInput.isNotBlank()) {
                                        onLoadManager(managerIdInput)
                                        isEditingCode = false
                                    }
                                }
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FplGreen,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    if (managerIdInput.isNotBlank()) {
                                        onLoadManager(managerIdInput)
                                        isEditingCode = false
                                    }
                                },
                                // Disable button if input is empty
                                enabled = managerIdInput.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                            ) {
                                if (isManagerLoading) {
                                    CircularProgressIndicator(
                                        color = FplPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Save team",
                                        color = FplCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            if (savedManagerId != null) {
                                OutlinedButton(
                                    onClick = {
                                        managerIdInput = savedManagerId.toString()
                                        isEditingCode = false
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier.height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        Color.White.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Text("Cancel", color = Color.White)
                                }
                            }
                        }

                        managerError?.let { err ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = err,
                                color = FplPink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        if (managerInfo != null) {
            item {
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (myTeamNotificationsEnabled) FplGreen.copy(alpha = 0.15f) else FplSurface)
                        .border(
                            width = 1.dp,
                            color = if (myTeamNotificationsEnabled) FplGreen else Color.White.copy(
                                alpha = 0.15f
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onToggleMyTeamNotifications() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (myTeamNotificationsEnabled) {
                                androidx.compose.material.icons.Icons.Default.NotificationsActive
                            } else {
                                androidx.compose.material.icons.Icons.Default.NotificationsNone
                            },
                            contentDescription = "My Team Alerts",
                            tint = if (myTeamNotificationsEnabled) FplGreen else Color.White.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (myTeamNotificationsEnabled) "My Team Alerts: ON 🔔" else "Enable My Team Live Alerts",
                                color = if (myTeamNotificationsEnabled) FplGreen else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Goals, assists, bonus points & injury alerts for your squad",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp
                            )
                        }
                    }

                    androidx.compose.material3.Switch(
                        checked = myTeamNotificationsEnabled,
                        onCheckedChange = { onToggleMyTeamNotifications() },
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = FplPurple,
                            checkedTrackColor = FplGreen
                        )
                    )
                }
            }
        }

        // 3. Manager Stats Card
        managerInfo?.let { manager ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = FplSurface),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        FplGreen.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = manager.teamName,
                            color = FplGreen,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "Manager: ${manager.playerName}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatColumn(
                                label = "Total points",
                                value = "${manager.overallPoints}",
                                highlight = true
                            )
                            StatColumn(label = "GW points", value = "${manager.eventPoints}")
                            StatColumn(label = "Overall rank", value = "#${manager.overallRank}")
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onGoToMyTeamPitch,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(
                                    alpha = 0.1f
                                )
                            )
                        ) {
                            Icon(
                                Icons.Default.Home,
                                contentDescription = null,
                                tint = FplGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Display my team", color = FplGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}