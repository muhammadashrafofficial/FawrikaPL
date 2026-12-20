package com.fawrika.app.core.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.util.Locale

/**
 * مساعد لفتح شاشة التفعيل التلقائي (Auto-Start / Background Management)
 * للهواتف ذات الواجهات المخصصة (Xiaomi, POCO, Redmi, OPPO, Realme, VIVO, Huawei, Honor).
 */
object AutoStartHelper {

    /**
     * يتحقق هل هاتف المستخدم ينتمي للشركات التي تفرض قيود Auto-Start أوتوماتيكياً.
     */
    fun isAutoStartRelevant(): Boolean {
        val brand = Build.BRAND.lowercase(Locale.ENGLISH)
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ENGLISH)
        return listOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "huawei", "honor", "asus", "oneplus")
            .any { brand.contains(it) || manufacturer.contains(it) }
    }

    /**
     * يحاول فتح شاشة الـ Auto-Start المخصصة للهاتف، وإذا فشل يفتح شاشة إعدادات التطبيق الأساسية.
     */
    fun openAutoStartSettings(context: Context): Boolean {
        val brand = Build.BRAND.lowercase(Locale.ENGLISH)
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ENGLISH)

        val intents = mutableListOf<Intent>()

        // Xiaomi / Redmi / POCO (MIUI & HyperOS)
        if (brand.contains("xiaomi") || manufacturer.contains("xiaomi") ||
            brand.contains("redmi") || manufacturer.contains("redmi") ||
            brand.contains("poco") || manufacturer.contains("poco")
        ) {
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                )
            )
        }

        // OPPO / Realme
        if (brand.contains("oppo") || manufacturer.contains("oppo") ||
            brand.contains("realme") || manufacturer.contains("realme")
        ) {
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                    )
                )
            )
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.oppo.safe",
                        "com.oppo.safe.permission.startup.StartupAppListActivity"
                    )
                )
            )
        }

        // VIVO
        if (brand.contains("vivo") || manufacturer.contains("vivo")) {
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.iqoo.secure",
                        "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                    )
                )
            )
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.vivo.permissionmanager",
                        "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                    )
                )
            )
        }

        // Huawei / Honor
        if (brand.contains("huawei") || manufacturer.contains("huawei") ||
            brand.contains("honor") || manufacturer.contains("honor")
        ) {
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                    )
                )
            )
            intents.add(
                Intent().setComponent(
                    ComponentName(
                        "com.huawei.systemmanager",
                        "com.huawei.systemmanager.optimize.process.ProtectActivity"
                    )
                )
            )
        }

        // تجربة فتح المكونات المخصصة أولاً
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // الاستمرار للتالي في حالة الفشل
            }
        }

        // الخيار الاحتياطي (Fallback): فتح شاشة إعدادات التطبيق
        return try {
            val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
