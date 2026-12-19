package com.beastmode.gym.ui.screens.evolution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.EvolutionAnalytics
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EvolutionUiState(
    val analytics: EvolutionAnalytics = EvolutionAnalytics(),
    val showWeeklyVolume: Boolean = false,
    val selectedMuscleFilter: String? = null,
    val selectedExerciseId: String? = null,
    val expandedSessionIds: Set<Long> = emptySet(),
    val sessionSetsBySessionId: Map<Long, List<LoggedSetDetail>> = emptyMap()
)

class EvolutionViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    private val showWeeklyVolume = MutableStateFlow(false)
    private val selectedMuscleFilter = MutableStateFlow<String?>(null)
    private val selectedExerciseId = MutableStateFlow<String?>(null)
    private val expandedSessions = MutableStateFlow<Set<Long>>(emptySet())
    private val loadedSessionSets = MutableStateFlow<Map<Long, List<LoggedSetDetail>>>(emptyMap())

    val uiState: StateFlow<EvolutionUiState> = combine(
        repository.observeEvolutionAnalytics(),
        showWeeklyVolume,
        selectedMuscleFilter,
        selectedExerciseId,
        combine(expandedSessions, loadedSessionSets) { exp, map -> exp to map }
    ) { analytics, weekly, muscle, exId, (expanded, setsMap) ->
        EvolutionUiState(
            analytics = analytics,
            showWeeklyVolume = weekly,
            selectedMuscleFilter = muscle,
            selectedExerciseId = exId,
            expandedSessionIds = expanded,
            sessionSetsBySessionId = setsMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EvolutionUiState()
    )

    fun setVolumeGrouping(weekly: Boolean) {
        showWeeklyVolume.value = weekly
    }

    fun selectMuscleFilter(muscle: String?) {
        selectedMuscleFilter.value = muscle
        selectedExerciseId.value = null
    }

    fun selectExercise(exerciseId: String) {
        selectedExerciseId.value = exerciseId
    }

    fun toggleSessionExpanded(sessionId: Long) {
        val currentlyExpanded = sessionId in expandedSessions.value
        if (currentlyExpanded) {
            expandedSessions.update { it - sessionId }
        } else {
            expandedSessions.update { it + sessionId }
            if (!loadedSessionSets.value.containsKey(sessionId)) {
                viewModelScope.launch {
                    val data = repository.loadCompletedSessionWithSets(sessionId)
                    if (data != null) {
                        loadedSessionSets.update { it + (sessionId to data.sets) }
                    }
                }
            }
        }
    }

    companion object {
        fun factory(repository: BeastModeRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EvolutionViewModel(repository) as T
                }
            }
        }
    }
}
