package com.example.fawrikapl.main_activity

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

internal class NotificationPermissionController(
    private val context: Context,
    private val userVm: UserDataViewModel,
    private val launchSystemPrompt: (String) -> Unit
) {
    fun runWithPermission(
        isCurrentlyEnabled: Boolean = false,
        pendingAction: PendingNotificationAction,
        executeImmediately: () -> Unit
    ) {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        if (isCurrentlyEnabled || hasPermission) {
            executeImmediately()
        } else {
            userVm.setPendingNotificationAction(pendingAction)
            launchSystemPrompt(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
internal fun rememberNotificationPermissionController(
    userVm: UserDataViewModel
): NotificationPermissionController {
    val context = LocalContext.current
    val activity = context as? Activity

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            userVm.consumePendingNotificationAction()
        } else {
            userVm.setPendingNotificationAction(null)
            val permanentlyDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS
                    )

            if (permanentlyDenied) {
                Toast.makeText(
                    context,
                    "تم رفض إذن الإشعارات نهائياً. يرجى تفعيله من إعدادات التطبيق",
                    Toast.LENGTH_LONG
                ).show()
                openAppNotificationSettings(context)
            } else {
                Toast.makeText(
                    context,
                    "⚠️ يجب السماح بإذن الإشعارات لتفعيل التنبيهات",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    return remember(context, userVm, launcher) {
        NotificationPermissionController(
            context = context,
            userVm = userVm,
            launchSystemPrompt = { permission -> launcher.launch(permission) }
        )
    }
}

internal fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(intent)
}

internal fun ensureExactAlarmPermission(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (am.canScheduleExactAlarms()) return
    Toast.makeText(
        context,
        "فعّل المنبهات والتذكيرات عشان تنبيه الديدلاين ييجي في وقته",
        Toast.LENGTH_LONG
    ).show()
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}