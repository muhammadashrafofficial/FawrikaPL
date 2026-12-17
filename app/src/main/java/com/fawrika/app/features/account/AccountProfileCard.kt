package com.fawrika.app.features.account

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fawrika.app.core.designsystem.FplDarkBg
import com.fawrika.app.core.designsystem.FplGreen
import com.fawrika.app.core.designsystem.FplPink
import com.fawrika.app.core.designsystem.FplPurple
import com.fawrika.app.core.designsystem.FplSurface
import com.fawrika.app.core.designsystem.FplText
import com.fawrika.app.core.designsystem.StatColumn
import com.fawrika.app.core.localization.LocalAppStrings
import com.fawrika.app.core.localization.tr
import com.fawrika.app.core.model.ManagerDto

@Composable
internal fun ManagerProfileCard(
    savedManagerId: Int?,
    managerInfo: ManagerDto?,
    displayedGwPoints: Int?,
    isManagerLoading: Boolean,
    managerError: String?,
    isEditingCode: Boolean,
    managerIdInput: String,
    onManagerIdInputChange: (String) -> Unit,
    onStartEditing: () -> Unit,
    onCancelEditing: () -> Unit,
    onLoadManager: (String) -> Unit,
    onClearManager: () -> Unit,
    onGoToMyTeamPitch: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = FplSurface),
        border = BorderStroke(
            width = 1.dp,
            color = if (managerInfo != null && !isEditingCode) {
                FplGreen.copy(alpha = 0.35f)
            } else {
                FplText.copy(alpha = 0.12f)
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (managerInfo != null && !isEditingCode) {
                        Brush.verticalGradient(
                            colors = listOf(
                                FplPurple.copy(alpha = 0.32f),
                                FplSurface
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(FplSurface, FplSurface))
                    }
                )
                .padding(18.dp)
        ) {
            if (!isEditingCode && savedManagerId != null) {
                Column {
                    if (managerInfo != null) {
                        // اسم الفريق + اسم المدير + شارة الـ ID القابلة للنسخ
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = managerInfo.teamName,
                                    color = FplGreen,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 21.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = tr("المدرب: ${managerInfo.playerName}", "Manager: ${managerInfo.playerName}"),
                                    color = FplText.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FplDarkBg.copy(alpha = 0.8f))
                                    .border(
                                        1.dp,
                                        FplText.copy(alpha = 0.14f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        clipboardManager.setText(
                                            AnnotatedString(savedManagerId.toString())
                                        )
                                        Toast.makeText(
                                            context,
                                            tr(context, "تم نسخ المعرّف: #$savedManagerId", "Copied ID: #$savedManagerId"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "ID: #$savedManagerId",
                                    color = FplText,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = tr("نسخ المعرّف", "Copy ID"),
                                    tint = FplText.copy(alpha = 0.65f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // شريط الإحصائيات الثلاثي
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(FplDarkBg.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    FplText.copy(alpha = 0.06f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatColumn(
                                label = strings.totalPointWord,
                                value = "${managerInfo.overallPoints}",
                                highlight = true
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(FplText.copy(alpha = 0.1f))
                            )
                            StatColumn(
                                label = strings.gwPointWord,
                                value = "${displayedGwPoints ?: 0}"
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(FplText.copy(alpha = 0.1f))
                            )
                            StatColumn(
                                label = strings.overallRank,
                                value = "#${managerInfo.overallRank}"
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // زر عرض التشكيلة الرئيسي
                        Button(
                            onClick = onGoToMyTeamPitch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = null,
                                tint = FplPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.displayMyTeam,
                                color = FplPurple,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = FplPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        // حالة حفظ الـ ID قبل اكتمال تحميل بيانات المدير
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.stateOfAccount,
                                color = FplText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(FplGreen.copy(alpha = 0.15f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ID: #$savedManagerId",
                                    color = FplGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                if (isManagerLoading) {
                                    CircularProgressIndicator(
                                        color = FplGreen,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = strings.autoSaveState,
                            color = FplText.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // أزرار التحكم بالحساب (تغيير الـ ID / فك الربط)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplDarkBg.copy(alpha = 0.75f))
                                .border(
                                    1.dp,
                                    FplText.copy(alpha = 0.12f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onStartEditing() }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = FplText.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.changeID,
                                color = FplText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FplPink.copy(alpha = 0.1f))
                                .border(
                                    1.dp,
                                    FplPink.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onClearManager() }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = FplPink,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.linkState,
                                color = FplPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                // وضع إدخال أو تعديل الـ ID
                Column {
                    Text(
                        text = strings.stateOfID,
                        color = FplText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.autoSaveID,
                        color = FplText.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = managerIdInput,
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() }) {
                                onManagerIdInputChange(newValue)
                            }
                        },
                        label = { Text(tr("اكتب رقم المعرّف هنا (مثال: 123456)", "Write ID here (ex: 123456)")) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (managerIdInput.isNotBlank()) {
                                    onLoadManager(managerIdInput)
                                }
                            }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FplGreen,
                            unfocusedBorderColor = FplText.copy(alpha = 0.3f),
                            focusedTextColor = FplText,
                            unfocusedTextColor = FplText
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
                                }
                            },
                            enabled = managerIdInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FplGreen)
                        ) {
                            if (isManagerLoading) {
                                CircularProgressIndicator(
                                    color = FplPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = strings.saveTeam,
                                    color = FplPurple,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        if (savedManagerId != null) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onCancelEditing()
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    FplText.copy(alpha = 0.3f)
                                )
                            ) {
                                Text(tr("إلغاء", "Cancel"), color = FplText)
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
}
