package com.beastmode.gym.ui.screens.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.CoverOptionModel
import com.beastmode.gym.domain.model.ExerciseCatalogItem
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.RoutineExerciseSummary
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoutinesListUiState(
    val weekARoutines: List<RoutineCardModel> = emptyList(),
    val weekBRoutines: List<RoutineCardModel> = emptyList(),
    val extraRoutines: List<RoutineCardModel> = emptyList()
)

data class RoutineEditorUiState(
    val isLoading: Boolean = true,
    val routineId: String? = null,
    val isBase: Boolean = false,
    val name: String = "",
    val description: String = "",
    val selectedCoverId: String = "cover_fullbody",
    val exercises: List<RoutineExerciseSummary> = emptyList(),
    val availableCovers: List<CoverOptionModel> = emptyList(),
    val exerciseCatalog: List<ExerciseCatalogItem> = emptyList(),
    val savedCompleted: Boolean = false
)

class RoutinesViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    val listState: StateFlow<RoutinesListUiState> = repository.observeRoutines()
        .map { routines ->
            RoutinesListUiState(
                weekARoutines = routines
                    .filter { it.isBase && (it.weekCycle == "A" || it.weekCycle == null) }
                    .sortedBy { it.rotationOrder },
                weekBRoutines = routines
                    .filter { it.isBase && it.weekCycle == "B" }
                    .sortedBy { it.rotationOrder },
                extraRoutines = routines
                    .filter { !it.isBase }
                    .sortedBy { it.rotationOrder }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RoutinesListUiState()
        )

    private val _editorState = MutableStateFlow(RoutineEditorUiState())
    val editorState: StateFlow<RoutineEditorUiState> = _editorState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeRoutineCovers(),
                repository.observeExerciseCatalog()
            ) { covers, catalog ->
                covers to catalog
            }.collect { (covers, catalog) ->
                _editorState.update {
                    it.copy(
                        availableCovers = covers,
                        exerciseCatalog = catalog
                    )
                }
            }
        }
    }

    fun openEditor(routineId: String?) {
        viewModelScope.launch {
            _editorState.update { it.copy(isLoading = true, savedCompleted = false) }
            if (routineId == null || routineId == "new") {
                _editorState.update {
                    it.copy(
                        isLoading = false,
                        routineId = null,
                        isBase = false,
                        name = "Nueva Rutina Beast",
                        description = "Sesión personalizada de hipertrofia y fuerza.",
                        selectedCoverId = "cover_fullbody",
                        exercises = emptyList()
                    )
                }
            } else {
                val loaded = repository.loadRoutineForEditor(routineId)
                if (loaded != null) {
                    _editorState.update {
                        it.copy(
                            isLoading = false,
                            routineId = loaded.id,
                            isBase = loaded.isBase,
                            name = loaded.name,
                            description = loaded.description,
                            selectedCoverId = loaded.coverId,
                            exercises = loaded.exercisesPreview
                        )
                    }
                } else {
                    _editorState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun updateName(name: String) {
        _editorState.update { it.copy(name = name) }
    }

    fun selectCover(coverId: String) {
        _editorState.update { it.copy(selectedCoverId = coverId) }
    }

    fun addExerciseFromCatalog(item: ExerciseCatalogItem) {
        val defaultRepRange = if (item.trackingType == "TIME_SECONDS" || item.trackingType == "DISTANCE_OR_TIME_LOAD") {
            "40s"
        } else {
            "8-12"
        }
        val summary = RoutineExerciseSummary(
            exerciseId = item.id,
            name = item.name,
            drawable = item.drawable,
            sets = 3,
            repRange = defaultRepRange,
            targetRir = 1,
            restSeconds = item.defaultRestSeconds,
            modifier = item.defaultModifier
        )
        _editorState.update { it.copy(exercises = it.exercises + summary) }
    }

    fun removeExerciseAt(index: Int) {
        _editorState.update { state ->
            state.copy(
                exercises = state.exercises.filterIndexed { i, _ -> i != index }
            )
        }
    }

    fun moveExercise(index: Int, direction: Int) {
        _editorState.update { state ->
            val target = index + direction
            if (index !in state.exercises.indices || target !in state.exercises.indices) {
                state
            } else {
                val mutable = state.exercises.toMutableList()
                val tmp = mutable[index]
                mutable[index] = mutable[target]
                mutable[target] = tmp
                state.copy(exercises = mutable)
            }
        }
    }

    fun updateExerciseSets(index: Int, sets: Int) {
        _editorState.update { state ->
            state.copy(
                exercises = state.exercises.mapIndexed { i, ex ->
                    if (i == index) ex.copy(sets = sets.coerceIn(1, 15)) else ex
                }
            )
        }
    }

    fun updateExerciseReps(index: Int, reps: Int) {
        _editorState.update { state ->
            state.copy(
                exercises = state.exercises.mapIndexed { i, ex ->
                    if (i == index) ex.copy(repRange = "${reps.coerceAtLeast(1)}") else ex
                }
            )
        }
    }

    fun updateExerciseRir(index: Int, rir: Int) {
        _editorState.update { state ->
            state.copy(
                exercises = state.exercises.mapIndexed { i, ex ->
                    if (i == index) ex.copy(targetRir = rir.coerceIn(0, 5)) else ex
                }
            )
        }
    }

    fun updateExerciseRest(index: Int, restSeconds: Int) {
        _editorState.update { state ->
            state.copy(
                exercises = state.exercises.mapIndexed { i, ex ->
                    if (i == index) ex.copy(restSeconds = restSeconds.coerceIn(15, 600)) else ex
                }
            )
        }
    }

    fun saveRoutine() {
        val s = _editorState.value
        viewModelScope.launch {
            repository.saveRoutineEdits(
                routineId = s.routineId,
                name = s.name,
                description = s.description,
                coverId = s.selectedCoverId,
                exercises = s.exercises
            )
            _editorState.update { it.copy(savedCompleted = true) }
        }
    }

    fun deleteCurrentCustomRoutine() {
        val id = _editorState.value.routineId ?: return
        if (_editorState.value.isBase) return
        viewModelScope.launch {
            repository.deleteCustomRoutine(id)
            _editorState.update { it.copy(savedCompleted = true) }
        }
    }

    companion object {
        fun factory(repository: BeastModeRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RoutinesViewModel(repository) as T
                }
            }
        }
    }
}
