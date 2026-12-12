// ==========================================
// File: FawrikaApp.kt
// ==========================================

package com.example.fawrikapl

import android.app.Application
import com.example.fawrikapl.core.data.UserPrefs
import com.example.fawrikapl.core.notifications.FplNotificationHelper
import com.example.fawrikapl.core.notifications.NotificationChannels


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UserPrefs.preload(this)
        NotificationChannels.registerAll(this)
        FplNotificationHelper.schedulePeriodicChecks(this)
    }
}
