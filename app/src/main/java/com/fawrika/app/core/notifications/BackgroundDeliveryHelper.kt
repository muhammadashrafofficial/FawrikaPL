package com.fawrika.app.core.notifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import com.fawrika.app.core.localization.tr

/**
 * أدوات فحص وتوجيه المستخدم لإلغاء قيود البطارية في الخلفية بشكل متوافق 100% مع سياسات Google Play
 * (بدون استخدام صلاحية REQUEST_IGNORE_BATTERY_OPTIMIZATIONS المحظورة).
 */
object BackgroundDeliveryHelper {

    fun isUnrestrictedInBackground(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openAppBatterySettings(context: Context) {
        Toast.makeText(
            context,
            tr(
                context,
                "اختر البطارية (Battery) ← بدون قيود (Unrestricted) لضمان وصول الإشعارات والتطبيق مغلق",
                "Select Battery → Unrestricted to ensure notifications arrive while the app is closed"
            ),
            Toast.LENGTH_LONG
        ).show()

        val appDetailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launched = runCatching { context.startActivity(appDetailsIntent) }.isSuccess
        if (!launched) {
            runCatching { context.startActivity(batteryListIntent) }
        }
    }
}
