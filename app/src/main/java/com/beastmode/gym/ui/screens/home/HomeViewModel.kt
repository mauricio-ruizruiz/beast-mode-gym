package com.beastmode.gym.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.CompletedSessionWithSets
import com.beastmode.gym.domain.model.FinishedWorkoutDetail
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.LoggedSetDetail
import com.beastmode.gym.domain.model.RoutineCardModel
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class RestDayType(
    val coverDrawable: String,
    val label: String,
    val title: String,
    val subtitle: String
) {
    RECOVERY(
        "cover_rest_recovery",
        "Descanso",
        "Recovery · Descanso Total",
        "Sueño profundo, hidratación y supercompensación muscular."
    ),
    CARDIO(
        "cover_rest_cardio",
        "Cardio",
        "Cardio Moderado · Zona 2",
        "30–40 min de ritmo aeróbico ligero para capacidad oxidativa."
    ),
    YOGA(
        "cover_rest_yoga",
        "Yoga",
        "Yoga y Flexibilidad",
        "Respiración controlada, descompresión espinal y rango articular."
    ),
    MOBILITY(
        "cover_mobility",
        "Movilidad",
        "Movilidad Activa",
        "Trabajo de cadera, hombro torácico y recuperación articular."
    )
}

data class WeeklyArenaSlot(
    val dayIndex: Int, // 0..6 (Lun..Dom)
    val calendarDateLabel: String,
    val isToday: Boolean,
    val isRestDay: Boolean,
    val savedRestType: RestDayType = RestDayType.RECOVERY,
    val displayedRoutine: RoutineCardModel? = null,
    val completionDetail: FinishedWorkoutDetail? = null
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val userSettings: UserSettings? = null,
    val activeWeekCycle: String = "A",
    val gyms: List<GymModel> = emptyList(),
    val weeklySlots: List<WeeklyArenaSlot> = emptyList(),
    val allRoutines: List<RoutineCardModel> = emptyList(),
    val todaySlotIndex: Int = 0
)

class HomeViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    private val slotRoutineOverrides = MutableStateFlow<Map<Int, String>>(emptyMap())

    private val _editingSession = MutableStateFlow<CompletedSessionWithSets?>(null)
    val editingSession: StateFlow<CompletedSessionWithSets?> = _editingSession.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeUserSettings(),
        repository.observeGyms(),
        repository.observeRoutines(),
        repository.observeCompletionsByEpochDay(),
        combine(
            slotRoutineOverrides,
            repository.observeSavedRestModalities(),
            repository.observeActiveWeekCycle()
        ) { ov, restSaved, cycle -> Triple(ov, restSaved, cycle) }
    ) { settings, gyms, routines, completionsByDay, (overrides, savedRestMap, weekCycle) ->
        val cycleBaseRoutines = routines
            .filter { it.isBase && (it.weekCycle == weekCycle || (weekCycle == "A" && it.weekCycle == null)) }
            .sortedBy { it.rotationOrder }
            .ifEmpty { routines.filter { it.isBase }.sortedBy { it.rotationOrder } }

        val routineById = routines.associateBy { it.id }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val todayIdx = (today.dayOfWeek.value - 1).coerceIn(0, 6)

        val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es"))

        // Only 3-1-2-1 and 2-1-3-1 are supported in v4
        val patternMap: List<Int?> = if (settings?.weeklyPattern == "2-1-3-1") {
            listOf(0, 1, null, 2, 3, 4, null)
        } else {
            listOf(0, 1, 2, null, 3, 4, null) // 3-1-2-1
        }

        val slots = (0..6).map { dayIdx ->
            val date = monday.plusDays(dayIdx.toLong())
            val rawLabel = date.format(dateFmt).replace(".", "")
            val formattedDate = rawLabel.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
            }
            val completion = completionsByDay[date.toEpochDay()]
            val baseSlotIdx = patternMap.getOrNull(dayIdx)
            val overrideId = overrides[dayIdx]

            val defaultRest = if (dayIdx == 6) RestDayType.MOBILITY else RestDayType.RECOVERY
            val savedRest = savedRestMap[dayIdx]?.let { key ->
                RestDayType.entries.firstOrNull { it.name == key }
            } ?: defaultRest

            if (baseSlotIdx == null && overrideId == null) {
                WeeklyArenaSlot(
                    dayIndex = dayIdx,
                    calendarDateLabel = formattedDate,
                    isToday = dayIdx == todayIdx,
                    isRestDay = completion == null,
                    savedRestType = savedRest,
                    displayedRoutine = null,
                    completionDetail = completion
                )
            } else {
                val fallbackRoutine = baseSlotIdx?.let { cycleBaseRoutines.getOrNull(it) }
                    ?: cycleBaseRoutines.firstOrNull()
                val displayed = overrideId?.let { routineById[it] } ?: fallbackRoutine
                WeeklyArenaSlot(
                    dayIndex = dayIdx,
                    calendarDateLabel = formattedDate,
                    isToday = dayIdx == todayIdx,
                    isRestDay = false,
                    savedRestType = savedRest,
                    displayedRoutine = displayed,
                    completionDetail = completion
                )
            }
        }

        HomeUiState(
            isLoading = routines.isEmpty() && settings == null,
            userSettings = settings,
            activeWeekCycle = weekCycle,
            gyms = gyms,
            weeklySlots = slots,
            allRoutines = routines,
            todaySlotIndex = todayIdx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleWeekCycle() {
        val next = if (uiState.value.activeWeekCycle == "A") "B" else "A"
        viewModelScope.launch {
            repository.setActiveWeekCycle(next)
        }
    }

    fun overrideSlotRoutine(dayIndex: Int, chosenRoutineId: String) {
        slotRoutineOverrides.update { it + (dayIndex to chosenRoutineId) }
    }

    fun confirmRestDayModality(dayIndex: Int, type: RestDayType) {
        viewModelScope.launch {
            repository.saveRestDayModality(dayIndex, type.name)
        }
    }

    fun selectActiveGym(gymId: String) {
        viewModelScope.launch {
            repository.selectActiveGym(gymId)
        }
    }

    fun openSessionEditor(sessionId: Long) {
        viewModelScope.launch {
            _editingSession.value = repository.loadCompletedSessionWithSets(sessionId)
        }
    }

    fun closeSessionEditor() {
        _editingSession.value = null
    }

    fun saveEditedSessionSets(sets: List<LoggedSetDetail>) {
        val current = _editingSession.value ?: return
        viewModelScope.launch {
            repository.updateCompletedSessionSets(current.summary.sessionId, sets)
            _editingSession.value = null
        }
    }

    fun deleteEditedSession() {
        val current = _editingSession.value ?: return
        viewModelScope.launch {
            repository.deleteWorkoutSession(current.summary.sessionId)
            _editingSession.value = null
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
