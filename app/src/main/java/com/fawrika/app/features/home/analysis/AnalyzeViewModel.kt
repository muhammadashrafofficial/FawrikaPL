package com.fawrika.app.features.home.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fawrika.app.core.di.AppContainer
import com.fawrika.app.core.diagnostics.AppDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnalyzeViewModel(
    private val managerId: Int,
    private val gameweek: Int
) : ViewModel() {

    val uiState: StateFlow<AnalyzeScreenState>
        field = MutableStateFlow<AnalyzeScreenState>(AnalyzeScreenState.Loading)

    private var loadJob: Job? = null

    init {
        loadAnalysis()
    }

    fun loadAnalysis(forceRefresh: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val db = AppContainer.localDbOrNull()
            val cached = if (!forceRefresh && db != null) {
                withContext(Dispatchers.IO) { db.loadAnalysis(managerId, gameweek) }
            } else null

            if (cached != null) {
                uiState.value = AnalyzeScreenState.Success(cached.state)
                val ageMs = System.currentTimeMillis() - cached.updatedAt
                if (ageMs < FRESH_CACHE_MS) return@launch
            } else {
                uiState.value = AnalyzeScreenState.Loading
            }

            try {
                val mapped = AppDiagnostics.trace("analyze_load_gw$gameweek") {
                    val bundle = AnalyzeRepository.loadFullAnalysis(
                        managerId = managerId,
                        requestedGameweek = gameweek
                    )
                    AnalyzeMapper.toUiState(managerId = managerId, bundle = bundle)
                }
                uiState.value = AnalyzeScreenState.Success(mapped)
                if (db != null) {
                    withContext(Dispatchers.IO) {
                        db.saveAnalysis(managerId, gameweek, mapped)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppDiagnostics.recordNonFatal("AnalyzeViewModel", e, "Failed to load analysis")
                if (cached == null) {
                    uiState.value = AnalyzeScreenState.Error(
                        e.localizedMessage ?: "Failed to load team analysis"
                    )
                }
            }
        }
    }

    class Factory(
        private val managerId: Int,
        private val gameweek: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AnalyzeViewModel(managerId = managerId, gameweek = gameweek) as T
    }

    private companion object {
        const val FRESH_CACHE_MS = 3 * 60_000L
    }
}
