// ==========================================
// File: FawrikaApp.kt
// ==========================================

package com.fawrika.app

import android.app.Application
import com.fawrika.app.core.data.AppDataStores
import com.fawrika.app.core.di.AppContainer
import com.fawrika.app.core.notifications.FplAlertsScheduler
import com.fawrika.app.core.notifications.FplNotificationHelper
import com.fawrika.app.core.notifications.NotificationChannels


class FawrikaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
        AppDataStores.preloadAll(this)
        NotificationChannels.registerAll(this)
        FplNotificationHelper.schedulePeriodicChecks(this)
        FplAlertsScheduler.scheduleAll(this)
    }
}
