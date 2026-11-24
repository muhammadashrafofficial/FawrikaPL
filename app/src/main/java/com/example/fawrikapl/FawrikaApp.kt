// ==========================================
// File: FawrikaApp.kt
// ==========================================

package com.example.fawrikapl

import com.example.fawrikapl.core.notification.FplNotificationHelper
import android.app.Application
import com.example.fawrikapl.core.network.RetrofitClient
import com.example.fawrikapl.core.notification.NotificationChannels


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.registerAll(this)
        FplNotificationHelper.schedulePeriodicChecks(this)
    }
}
