package com.example.fawrikapl

import com.example.fawrikapl.core.notification.FplNotificationHelper
import android.app.Application
import com.example.fawrikapl.core.network.RetrofitClient


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
        FplNotificationHelper.schedulePeriodicChecks(this)
    }
}