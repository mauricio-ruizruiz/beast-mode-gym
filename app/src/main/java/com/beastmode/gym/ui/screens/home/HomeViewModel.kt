package com.beastmode.gym.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val userSettings: UserSettings? = null,
    val activeRoutine: RoutineCardModel? = null,
    val baseRoutines: List<RoutineCardModel> = emptyList(),
    val extraRoutines: List<RoutineCardModel> = emptyList()
)

class HomeViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeUserSettings(),
        repository.observeRoutines()
    ) { settings, routines ->
        val active = routines.firstOrNull { it.isActive } ?: routines.firstOrNull()
        val base = routines.filter { it.isBase }.sortedBy { it.rotationOrder }
        val extra = routines.filter { !it.isBase }.sortedBy { it.rotationOrder }
        HomeUiState(
            isLoading = routines.isEmpty() && settings == null,
            userSettings = settings,
            activeRoutine = active,
            baseRoutines = base,
            extraRoutines = extra
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun setActiveRoutine(routineId: String) {
        viewModelScope.launch {
            repository.setActiveRoutine(routineId)
        }
    }

    companion object {
        fun factory(repository: BeastModeRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository) as T
                }
            }
        }
    }
}
