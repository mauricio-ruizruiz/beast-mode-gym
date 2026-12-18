package com.beastmode.gym.ui.screens.finish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FinishUiState(
    val isLoading: Boolean = true,
    val detail: FinishedWorkoutDetail? = null
)

class FinishViewModel(
    private val sessionId: Long,
    private val repository: BeastModeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinishUiState())
    val uiState: StateFlow<FinishUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val detail = repository.getFinishedWorkoutDetail(sessionId)
            _uiState.value = FinishUiState(isLoading = false, detail = detail)
        }
    }

    companion object {
        fun factory(
            sessionId: Long,
            repository: BeastModeRepository
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FinishViewModel(sessionId, repository) as T
                }
            }
        }
    }
}
