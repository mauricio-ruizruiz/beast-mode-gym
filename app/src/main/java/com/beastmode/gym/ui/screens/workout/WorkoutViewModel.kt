package com.beastmode.gym.ui.screens.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.ExerciseHistorySessionTable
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
    val routineCoverDrawable: String = "cover_fullbody",
    val userSettings: UserSettings? = null,
    val exercises: List<WorkoutExercisePlan> = emptyList(),
    val exerciseHistoryByExId: Map<String, List<ExerciseHistorySessionTable>> = emptyMap(),
    val elapsedSeconds: Int = 0,
    val restTimer: RestTimerState = RestTimerState(),
    val isStandbyActive: Boolean = false
) {
    val totalSetsCount: Int
        get() = exercises.sumOf { it.sets.size }

    val completedSetsCount: Int
        get() = exercises.sumOf { it.completedSetsCount }
}

sealed interface WorkoutEvent {
    data object RestTimerFinished : WorkoutEvent
    data object SetCompletedTick : WorkoutEvent
    data object ExerciseCompletedCelebrateAndReturn : WorkoutEvent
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
    private var lastInteractionMillis: Long = System.currentTimeMillis()
    private var isStandbyPausedByModal: Boolean = false
    private var elapsedJob: Job? = null
    private var restJob: Job? = null

    init {
        loadWorkout()
        observeLiveUserSettings()
    }

    private fun observeLiveUserSettings() {
        viewModelScope.launch {
            repository.observeUserSettings().collect { liveSettings ->
                if (liveSettings != null) {
                    _uiState.update { state ->
                        val shouldDisableStandby = liveSettings.standbyTimeoutSeconds < 15
                        state.copy(
                            userSettings = liveSettings,
                            isStandbyActive = if (shouldDisableStandby) false else state.isStandbyActive
                        )
                    }
                }
            }
        }
    }

    fun registerUserInteraction() {
        lastInteractionMillis = System.currentTimeMillis()
        if (_uiState.value.isStandbyActive) {
            _uiState.update { it.copy(isStandbyActive = false) }
        }
    }

    fun setStandbyPaused(paused: Boolean) {
        isStandbyPausedByModal = paused
        if (paused) {
            registerUserInteraction()
        }
    }

    private fun loadWorkout() {
        viewModelScope.launch {
            val plan = repository.loadWorkoutSessionPlan(routineId)
            if (plan == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }
            startedAtMillis = System.currentTimeMillis()
            lastInteractionMillis = startedAtMillis
            _uiState.update {
                it.copy(
                    isLoading = false,
                    routineId = plan.routineId,
                    blockId = plan.blockId,
                    routineName = plan.routineName,
                    routineCoverDrawable = plan.coverDrawable,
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
                val now = System.currentTimeMillis()
                _uiState.update { state ->
                    val timeoutSec = state.userSettings?.standbyTimeoutSeconds ?: 30
                    val shouldActivateStandby = !state.isStandbyActive &&
                        !isStandbyPausedByModal &&
                        timeoutSec >= 15 &&
                        (now - lastInteractionMillis) >= timeoutSec * 1_000L
                    state.copy(
                        elapsedSeconds = state.elapsedSeconds + 1,
                        isStandbyActive = if (shouldActivateStandby) true else state.isStandbyActive
                    )
                }
            }
        }
    }

    fun ensureExerciseHistoryLoaded(exerciseId: String) {
        if (_uiState.value.exerciseHistoryByExId.containsKey(exerciseId)) return
        viewModelScope.launch {
            val tables = repository.loadExerciseHistoryTables(exerciseId)
            _uiState.update {
                it.copy(exerciseHistoryByExId = it.exerciseHistoryByExId + (exerciseId to tables))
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
            ensureExerciseHistoryLoaded(newExerciseId)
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
                                val converted = kotlin.math.round((s.weight * factor) * 2.0) / 2.0
                                s.copy(unit = nextUnit, weight = converted)
                            }
                        )
                    }
                }
            )
        }
    }

    fun updateSetWeight(planKey: String, setNumber: Int, newWeight: Double) {
        registerUserInteraction()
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
        registerUserInteraction()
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
        registerUserInteraction()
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

    fun updateSetRir(planKey: String, setNumber: Int, newRir: Int) {
        registerUserInteraction()
        val clamped = newRir.coerceIn(0, 5)
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey) ex else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == setNumber) s.copy(rir = clamped) else s
                        }
                    )
                }
            )
        }
    }

    fun toggleSetCompleted(planKey: String, setNumber: Int) {
        registerUserInteraction()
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
            val updatedState = _uiState.value
            val currentExercise = updatedState.exercises.firstOrNull { it.planKey == planKey }
            val thisExerciseCompleted = currentExercise != null &&
                currentExercise.sets.isNotEmpty() &&
                currentExercise.sets.all { it.isCompleted }

            val entireSessionCompleted = updatedState.exercises.isNotEmpty() &&
                updatedState.exercises.all { ex -> ex.sets.isNotEmpty() && ex.sets.all { it.isCompleted } }

            when {
                entireSessionCompleted -> {
                    skipRestTimer()
                    _events.tryEmit(WorkoutEvent.ExerciseCompletedCelebrateAndReturn)
                }
                thisExerciseCompleted -> {
                    if (updatedState.userSettings?.autoStartRest == true) {
                        startRestTimer(restSecondsForEx)
                    }
                    _events.tryEmit(WorkoutEvent.ExerciseCompletedCelebrateAndReturn)
                }
                else -> {
                    if (updatedState.userSettings?.hapticFeedback == true) {
                        _events.tryEmit(WorkoutEvent.SetCompletedTick)
                    }
                    if (updatedState.userSettings?.autoStartRest == true) {
                        startRestTimer(restSecondsForEx)
                    }
                }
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
                            rir = last?.rir ?: ex.targetRir,
                            isCompleted = false
                        )
                        ex.copy(sets = ex.sets + newSet)
                    }
                }
            )
        }
    }

    fun removeSet(planKey: String, setNumber: Int) {
        _uiState.update { state ->
            state.copy(
                exercises = state.exercises.map { ex ->
                    if (ex.planKey != planKey || ex.sets.size <= 1) {
                        ex
                    } else {
                        val remaining = ex.sets
                            .filter { it.setNumber != setNumber }
                            .mapIndexed { idx, s -> s.copy(setNumber = idx + 1) }
                        ex.copy(sets = remaining)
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
                    _events.tryEmit(WorkoutEvent.RestTimerFinished)
                    break
                }
            }
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        registerUserInteraction()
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
        registerUserInteraction()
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
