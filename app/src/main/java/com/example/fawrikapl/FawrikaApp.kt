package com.example.fawrikapl

import com.example.fawrikapl.core.notification.FplNotificationHelper
import android.app.Application


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()

        FplNotificationHelper.schedulePeriodicChecks(this)
    }
}