// ==========================================
// File: FawrikaApp.kt
// ==========================================

package com.example.fawrikapl

import com.example.fawrikapl.core.notifications.FplNotificationHelper
import android.app.Application
import com.example.fawrikapl.core.notifications.NotificationChannels


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.registerAll(this)
        FplNotificationHelper.schedulePeriodicChecks(this)
    }
}
