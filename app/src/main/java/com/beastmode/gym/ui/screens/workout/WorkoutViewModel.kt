package com.beastmode.gym.ui.screens.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.model.WorkoutExercisePlan
import com.beastmode.gym.domain.model.WorkoutSetInput
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RestTimerState(
    val isRunning: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 0
)

data class WorkoutUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val routineId: String = "",
    val blockId: String = "",
    val routineName: String = "",
    val userSettings: UserSettings? = null,
    val exercises: List<WorkoutExercisePlan> = emptyList(),
    val elapsedSeconds: Int = 0,
    val restTimer: RestTimerState = RestTimerState(),
    val plateCalculatorInitialKg: Double? = null
)

sealed interface WorkoutEvent {
    data object RestTimerFinished : WorkoutEvent
    data object SetCompletedTick : WorkoutEvent
    data class WorkoutFinished(val sessionId: Long) : WorkoutEvent
}

class WorkoutViewModel(
    private val routineId: String,
    private val repository: BeastModeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<WorkoutEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<WorkoutEvent> = _events.asSharedFlow()

    private var startedAtMillis: Long = System.currentTimeMillis()
    private var elapsedJob: Job? = null
    private var restJob: Job? = null

    init {
        loadWorkout()
    }

    private fun loadWorkout() {
        viewModelScope.launch {
            val plan = repository.loadWorkoutSessionPlan(routineId)
            if (plan == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            startedAtMillis = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    routineId = plan.routineId,
                    blockId = plan.blockId,
                    routineName = plan.routineName,
                    userSettings = plan.userSettings,
                    exercises = plan.exercises,
                    restTimer = RestTimerState(
                        isRunning = false,
                        totalSeconds = plan.userSettings.defaultRestSeconds,
                        remainingSeconds = 0
                    )
                )
            }
            startElapsedClock()
        }
    }

    private fun startElapsedClock() {
        elapsedJob?.cancel()
        elapsedJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _uiState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    fun selectModifier(planKey: String, modifier: String) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey == planKey) ex.copy(activeModifier = modifier) else ex
                }
            )
        }
    }

    fun swapExercise(planKey: String, newExerciseId: String) {
        val preferredUnit = _uiState.value.userSettings?.preferredUnit ?: "KG"
        val currentEx = _uiState.value.exercises.firstOrNull { it.planKey == planKey } ?: return
        viewModelScope.launch {
            val swapped = repository.loadExerciseSwapPlan(currentEx, newExerciseId, preferredUnit)
                ?: return@launch
            _uiState.update { state ->
                state.copy(
                    exercises = state.exercises.map { ex ->
                        if (ex.planKey == planKey) swapped else ex
                    }
                )
            }
        }
    }

    fun toggleExerciseUnit(planKey: String) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) {
                        ex
                    } else {
                        val nextUnit = if (ex.activeUnit == "KG") "LBS" else "KG"
                        val factor = if (nextUnit == "LBS") KG_TO_LBS else LBS_TO_KG
                        ex.copy(
                            activeUnit = nextUnit,
                            sets = ex.sets.map { s ->
                                val converted = ((s.weight * factor) * 2.0).let { kotlin.math.round(it) / 2.0 }
                                s.copy(unit = nextUnit, weight = converted)
                            }
                        )
                    }
                }
            )
        }
    }

    fun updateSetWeight(planKey: String, setNumber: Int, newWeight: Double) {
        val clamped = newWeight.coerceAtLeast(0.0)
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) ex else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == setNumber) s.copy(weight = clamped) else s
                        }
                    )
                }
            )
        }
    }

    fun updateSetReps(planKey: String, setNumber: Int, newReps: Int) {
        val clamped = newReps.coerceAtLeast(0)
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) ex else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == setNumber) s.copy(reps = clamped) else s
                        }
                    )
                }
            )
        }
    }

    fun updateSetTime(planKey: String, setNumber: Int, newTimeSeconds: Int) {
        val clamped = newTimeSeconds.coerceAtLeast(0)
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) ex else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == setNumber) s.copy(timeSeconds = clamped) else s
                        }
                    )
                }
            )
        }
    }

    fun toggleSetCompleted(planKey: String, setNumber: Int) {
        var becameCompleted = false
        var restSecondsForEx = _uiState.value.userSettings?.defaultRestSeconds ?: 90

        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) {
                        ex
                    } else {
                        restSecondsForEx = ex.restSeconds
                        ex.copy(
                            sets = ex.sets.map { s ->
                                if (s.setNumber == setNumber) {
                                    val next = !s.isCompleted
                                    becameCompleted = next
                                    s.copy(isCompleted = next)
                                } else {
                                    s
                                }
                            }
                        )
                    }
                }
            )
        }

        if (becameCompleted) {
            if (_uiState.value.userSettings?.hapticFeedback == true) {
                _events.tryEmit(WorkoutEvent.SetCompletedTick)
            }
            if (_uiState.value.userSettings?.autoStartRest == true) {
                startRestTimer(restSecondsForEx)
            }
        }
    }

    fun addSet(planKey: String) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) {
                        ex
                    } else {
                        val last = ex.sets.lastOrNull()
                        val nextNumber = (last?.setNumber ?: 0) + 1
                        val newSet = WorkoutSetInput(
                            setNumber = nextNumber,
                            weight = last?.weight ?: 0.0,
                            unit = ex.activeUnit,
                            reps = last?.reps ?: 10,
                            timeSeconds = last?.timeSeconds ?: 45,
                            isCompleted = false
                        )
                        ex.copy(sets = ex.sets + newSet)
                    }
                }
            )
        }
    }

    fun startRestTimer(seconds: Int? = null) {
        val duration = (seconds ?: _uiState.value.userSettings?.defaultRestSeconds ?: 90)
            .coerceAtLeast(5)
        restJob?.cancel()
        _uiState.update {
            it.copy(
                restTimer = RestTimerState(
                    isRunning = true,
                    totalSeconds = duration,
                    remainingSeconds = duration
                )
            )
        }
        restJob = viewModelScope.launch {
            while (_uiState.value.restTimer.remainingSeconds > 0 && _uiState.value.restTimer.isRunning) {
                delay(1_000L)
                var finishedNow = false
                _uiState.update { state ->
                    val next = (state.restTimer.remainingSeconds - 1).coerceAtLeast(0)
                    if (next == 0) {
                        finishedNow = true
                        state.copy(
                            restTimer = state.restTimer.copy(
                                isRunning = false,
                                remainingSeconds = 0
                            )
                        )
                    } else {
                        state.copy(
                            restTimer = state.restTimer.copy(remainingSeconds = next)
                        )
                    }
                }
                if (finishedNow) {
                    if (_uiState.value.userSettings?.hapticFeedback == true) {
                        _events.tryEmit(WorkoutEvent.RestTimerFinished)
                    }
                    break
                }
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _uiState.value.restTimer
        if (!current.isRunning) return
        val next = (current.remainingSeconds + deltaSeconds).coerceAtLeast(1)
        val nextTotal = maxOf(current.totalSeconds, next)
        _uiState.update {
            it.copy(
                restTimer = current.copy(
                    totalSeconds = nextTotal,
                    remainingSeconds = next
                )
            )
        }
    }

    fun skipRestTimer() {
        restJob?.cancel()
        _uiState.update {
            it.copy(
                restTimer = it.restTimer.copy(
                    isRunning = false,
                    remainingSeconds = 0
                )
            )
        }
    }

    fun openPlateCalculator(weightInExerciseUnit: Double, unit: String) {
        val weightKg = if (unit.equals("LBS", ignoreCase = true)) {
            weightInExerciseUnit * LBS_TO_KG
        } else {
            weightInExerciseUnit
        }
        _uiState.update { it.copy(plateCalculatorInitialKg = weightKg.coerceAtLeast(20.0)) }
    }

    fun closePlateCalculator() {
        _uiState.update { it.copy(plateCalculatorInitialKg = null) }
    }

    fun finishWorkout() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        restJob?.cancel()
        elapsedJob?.cancel()

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val sessionId = repository.finishWorkout(
                routineId = state.routineId,
                blockId = state.blockId,
                routineName = state.routineName,
                startedAtMillis = startedAtMillis,
                durationSeconds = state.elapsedSeconds,
                exercises = state.exercises,
                userBodyWeightKg = state.userSettings?.bodyWeight ?: 80.0
            )
            _uiState.update { it.copy(isSaving = false) }
            _events.emit(WorkoutEvent.WorkoutFinished(sessionId))
        }
    }

    override fun onCleared() {
        super.onCleared()
        elapsedJob?.cancel()
        restJob?.cancel()
    }

    companion object {
        private const val KG_TO_LBS = 2.20462262
        private const val LBS_TO_KG = 0.45359237

        fun factory(
            routineId: String,
            repository: BeastModeRepository
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WorkoutViewModel(routineId, repository) as T
                }
            }
        }
    }
}
