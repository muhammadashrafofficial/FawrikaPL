package com.example.fawrikapl.features.home.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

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

    fun loadAnalysis() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            uiState.value = AnalyzeScreenState.Loading
            try {
                val bundle = AnalyzeRepository.loadFullAnalysis(
                    managerId = managerId,
                    requestedGameweek = gameweek
                )
                val mapped = AnalyzeMapper.toUiState(managerId = managerId, bundle = bundle)
                uiState.value = AnalyzeScreenState.Success(mapped)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState.value = AnalyzeScreenState.Error(
                    e.localizedMessage ?: "Failed to load team analysis"
                )
            }
        }
    }

    class Factory(
        private val managerId: Int,
        private val gameweek: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnalyzeViewModel(managerId = managerId, gameweek = gameweek) as T
        }
    }
}