package com.fawrika.app.core.di

import android.content.Context
import com.fawrika.app.core.data.BootstrapRepository
import com.fawrika.app.core.data.FawrikaLocalDb
import com.fawrika.app.core.data.FixturesRepository
import com.fawrika.app.core.data.FplRepository
import com.fawrika.app.core.data.UserPrefs
import com.fawrika.app.core.diagnostics.AppDiagnostics
import com.fawrika.app.core.network.FplApiCallable
import com.fawrika.app.core.network.RetrofitClient

/**
 * حاوية حقن الاعتماديات المركزية للتطبيق (App-wide Dependency Container).
 * توحّد إنشاء وإدارة قواعد البيانات المحلية، المستودعات، والتفضيلات في نقطة واحدة
 * بدون الحاجة لإعادة إنشاء الكائنات داخل كل ViewModel أو شاشة.
 */
object AppContainer {

    @Volatile
    private var appContext: Context? = null

    val localDb: FawrikaLocalDb by lazy {
        FawrikaLocalDb(requireContext())
    }

    val api: FplApiCallable
        get() = RetrofitClient.api

    val bootstrapRepository: BootstrapRepository by lazy {
        FplRepository(requireContext())
    }

    val userPrefs: UserPrefs by lazy {
        UserPrefs(requireContext())
    }

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        FixturesRepository.attachLocalDb(localDb)
        AppDiagnostics.install(localDb)
    }

    fun isInitialized(): Boolean = appContext != null

    fun localDbOrNull(): FawrikaLocalDb? = if (appContext != null) localDb else null

    private fun requireContext(): Context =
        appContext ?: error("AppContainer.init(context) must be called in FawrikaApp.onCreate()")
}
