package com.fawrika.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.fawrika.app.R
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.localization.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object FplAlertNotificationHelper {

    const val CHANNEL_PRICE_ALERTS = "fpl_price_alerts"
    const val CHANNEL_LIVE_DEFCON = "fpl_live_defcon"

    private val KEY_PRICE_ENABLED = booleanPreferencesKey("alerts_price_enabled")
    private val KEY_DEFCON_ENABLED = booleanPreferencesKey("alerts_defcon_enabled")
    private val alertDedupeLock = Any()

    fun isPriceAlertsEnabled(context: Context): Boolean =
        AppDataStores.smartAlerts.read(context)[KEY_PRICE_ENABLED] ?: false

    @Suppress("unused")
    fun setPriceAlertsEnabled(context: Context, enabled: Boolean) =
        AppDataStores.smartAlerts.editAsync(context) { mutable ->
            mutable[KEY_PRICE_ENABLED] = enabled
        }

    fun isDefconAlertsEnabled(context: Context): Boolean =
        AppDataStores.smartAlerts.read(context)[KEY_DEFCON_ENABLED] ?: true

    @Suppress("unused")
    fun setDefconAlertsEnabled(context: Context, enabled: Boolean) =
        AppDataStores.smartAlerts.editAsync(context) { mutable ->
            mutable[KEY_DEFCON_ENABLED] = enabled
        }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val priceChannel = NotificationChannel(
                CHANNEL_PRICE_ALERTS,
                tr(context, "توقعات تغير أسعار اللاعبين", "Price Change Predictions"),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = tr(
                    context,
                    "تنبيهات باحتمالية ارتفاع أو انخفاض أسعار لاعبي الفانتازي",
                    "Alerts for likely FPL player price rises and falls"
                )
            }

            val defconChannel = NotificationChannel(
                CHANNEL_LIVE_DEFCON,
                tr(context, "نقاط DEFCON المباشرة", "Live DEFCON Points"),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = tr(
                    context,
                    "تنبيهات فورية عند اقتراب أو تحقيق لاعبيك لنقاط المساهمات الدفاعية (+2)",
                    "Instant alerts when your players approach or hit defensive contribution (+2) points"
                )
            }

            manager.createNotificationChannel(priceChannel)
            manager.createNotificationChannel(defconChannel)
        }
    }

    /**
     * إشعار احتمالية ارتفاع أو انخفاض السعر (مرة واحدة لكل دورة تحديث يومية بتوقيت بريطانيا)
     */
    fun notifyPricePrediction(
        context: Context,
        playerId: Int,
        playerName: String,
        teamShort: String,
        currentPriceMillions: Double,
        isRise: Boolean,
        probabilityPercent: Int,
        isOwnedByUser: Boolean
    ) = synchronized(alertDedupeLock) {
        if (!isPriceAlertsEnabled(context) || !hasNotificationPermission(context)) return@synchronized

        val ukCycleFormat = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Europe/London")
        }
        // طرح ساعتين يوحّد تاريخ الدورة قبل وبعد منتصف الليل حتى موعد التحديث الرسمي 01:30 UK
        val todayKey = ukCycleFormat.format(Date(System.currentTimeMillis() - 2 * 60 * 60 * 1000L))
        val direction = if (isRise) "RISE" else "FALL"
        val dedupKey = booleanPreferencesKey("price_${todayKey}_${direction}_$playerId")

        val prefs = AppDataStores.smartAlerts.read(context)
        if (prefs[dedupKey] == true) return@synchronized

        ensureChannels(context)

        val priceFormatted = String.format(Locale.US, "£%.1fm", currentPriceMillions)
        val nextPriceFormatted = String.format(
            Locale.US,
            "£%.1fm",
            if (isRise) currentPriceMillions + 0.1 else currentPriceMillions - 0.1
        )

        val title = if (isRise) {
            tr(
                context,
                "📈 مرشح للارتفاع الليلة: $playerName ($teamShort)",
                "📈 Set to Rise Tonight: $playerName ($teamShort)"
            )
        } else {
            val ownedTag = if (isOwnedByUser) tr(context, "⚠️ في تشكيلتك • ", "⚠️ In Your Squad • ") else ""
            tr(
                context,
                "📉 ${ownedTag}مرشح للانخفاض: $playerName ($teamShort)",
                "📉 ${ownedTag}Set to Fall: $playerName ($teamShort)"
            )
        }

        val body = if (isRise) {
            tr(
                context,
                "نسبة احتمالية الارتفاع $probabilityPercent% • السعر الحالي $priceFormatted (قد يصبح $nextPriceFormatted)",
                "Rise probability $probabilityPercent% • Current price $priceFormatted (may rise to $nextPriceFormatted)"
            )
        } else {
            tr(
                context,
                "نسبة احتمالية الانخفاض $probabilityPercent% • السعر الحالي $priceFormatted (قد ينخفض إلى $nextPriceFormatted)",
                "Fall probability $probabilityPercent% • Current price $priceFormatted (may drop to $nextPriceFormatted)"
            )
        }

        val shown = showNotification(
            context = context,
            channelId = CHANNEL_PRICE_ALERTS,
            notificationId = 10_000 + (playerId * 2) + (if (isRise) 1 else 0),
            title = title,
            body = body
        )
        if (!shown) return@synchronized

        val todayPrefix = "price_${todayKey}_"
        AppDataStores.smartAlerts.editSync(context) { mutable ->
            val staleKeys = mutable.asMap().keys.filter {
                it.name.startsWith("price_") && !it.name.startsWith(todayPrefix)
            }
            staleKeys.forEach { mutable.remove(it) }
            mutable[dedupKey] = true
        }
    }

    /**
     * إشعار المساهمات الدفاعية DEFCON أثناء المباراة (مرة واحدة لكل مرحلة في الجولة)
     */
    fun notifyLiveDefcon(
        context: Context,
        gwId: Int,
        playerId: Int,
        playerName: String,
        teamShort: String,
        currentActions: Int,
        targetThreshold: Int,
        isCompleted: Boolean
    ) = synchronized(alertDedupeLock) {
        if (!isDefconAlertsEnabled(context) || !hasNotificationPermission(context)) return@synchronized

        val stage = if (isCompleted) "HIT" else "NEAR"
        val dedupKey = booleanPreferencesKey("defcon_gw${gwId}_${stage}_$playerId")

        val prefs = AppDataStores.smartAlerts.read(context)
        if (prefs[dedupKey] == true) return@synchronized

        ensureChannels(context)

        val title = if (isCompleted) {
            tr(
                context,
                "🛡️ +2 نقطة DEFCON! $playerName ($teamShort)",
                "🛡️ +2 DEFCON Points! $playerName ($teamShort)"
            )
        } else {
            tr(
                context,
                "🔥 على بُعد تدخل واحد من DEFCON: $playerName ($teamShort)",
                "🔥 1 Action Away from DEFCON: $playerName ($teamShort)"
            )
        }

        val body = if (isCompleted) {
            tr(
                context,
                "أكمل $currentActions/$targetThreshold مساهمة دفاعية وحصل على +2 نقطة إضافية رسمياً!",
                "Completed $currentActions/$targetThreshold defensive actions and officially earned +2 bonus points!"
            )
        } else {
            tr(
                context,
                "وصل إلى $currentActions/$targetThreshold مساهمة دفاعية — متبقي تدخل واحد فقط للحصول على +2 نقطة.",
                "Reached $currentActions/$targetThreshold defensive actions — just 1 more needed for +2 points."
            )
        }

        val shown = showNotification(
            context = context,
            channelId = CHANNEL_LIVE_DEFCON,
            notificationId = 50_000 + (playerId * 2) + (if (isCompleted) 1 else 0),
            title = title,
            body = body
        )
        if (!shown) return@synchronized

        val currentGwPrefix = "defcon_gw${gwId}_"
        AppDataStores.smartAlerts.editSync(context) { mutable ->
            val staleKeys = mutable.asMap().keys.filter {
                it.name.startsWith("defcon_gw") && !it.name.startsWith(currentGwPrefix)
            }
            staleKeys.forEach { mutable.remove(it) }
            mutable[dedupKey] = true
        }
    }

    private fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                notificationId,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_LIVE_DEFCON) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
}
