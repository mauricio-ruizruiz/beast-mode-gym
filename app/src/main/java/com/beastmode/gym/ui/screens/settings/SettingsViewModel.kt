package com.beastmode.gym.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.model.GymModel
import com.beastmode.gym.domain.model.UserSettings
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings? = null,
    val gyms: List<GymModel> = emptyList(),
    val equipmentCatalog: List<EquipmentItemModel> = emptyList(),
    val selectedEquipmentCategory: String? = null,
    val devSampleCount: Int = 0
)

sealed interface SettingsMessageEvent {
    data class ToastMessage(val text: String) : SettingsMessageEvent
    data class ExportJsonReady(val json: String) : SettingsMessageEvent
}

class SettingsViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<SettingsMessageEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsMessageEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeUserSettings(),
        repository.observeGyms(),
        repository.observeEquipmentCatalog(),
        selectedCategory,
        repository.observeDevSampleSessionCount()
    ) { settings, gyms, equipment, category, devCount ->
        SettingsUiState(
            settings = settings,
            gyms = gyms,
            equipmentCatalog = equipment,
            selectedEquipmentCategory = category,
            devSampleCount = devCount
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun selectEquipmentCategory(category: String?) {
        selectedCategory.value = category
    }

    fun selectActiveGym(gymId: String) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(activeGymId = gymId) }
        }
    }

    fun createNewGym(name: String) {
        viewModelScope.launch {
            repository.createOrSelectGym(name)
            _events.tryEmit(SettingsMessageEvent.ToastMessage("Gimnasio creado y activado"))
        }
    }

    fun renameActiveGym(newName: String) {
        val gymId = uiState.value.settings?.activeGymId ?: return
        renameGymById(gymId, newName)
    }

    fun renameGymById(gymId: String, newName: String) {
        viewModelScope.launch {
            repository.renameGym(gymId, newName)
            _events.tryEmit(SettingsMessageEvent.ToastMessage("Nombre de gimnasio actualizado"))
        }
    }

    fun toggleEquipmentInActiveGym(equipmentId: String) {
        val activeGymId = uiState.value.settings?.activeGymId ?: return
        toggleEquipmentInGym(activeGymId, equipmentId)
    }

    fun toggleEquipmentInGym(gymId: String, equipmentId: String) {
        viewModelScope.launch {
            repository.toggleGymEquipment(gymId, equipmentId)
        }
    }

    fun updateWeeklyPattern(pattern: String) {
        val valid = if (pattern == "2-1-3-1") "2-1-3-1" else "3-1-2-1"
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(weeklyPattern = valid) }
        }
    }

    fun updatePreferredUnit(unit: String) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(preferredUnit = unit) }
        }
    }

    fun updateBodyWeight(weight: Double) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(bodyWeight = weight.coerceIn(30.0, 250.0)) }
        }
    }

    fun updateKgIncrement(increment: Double) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(kgIncrement = increment.coerceIn(0.5, 25.0)) }
        }
    }

    fun updateLbsIncrement(increment: Double) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(lbsIncrement = increment.coerceIn(1.0, 50.0)) }
        }
    }

    fun updateDefaultRestSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(defaultRestSeconds = seconds.coerceIn(15, 600)) }
        }
    }

    fun updateAutoStartRest(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(autoStartRest = enabled) }
        }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(hapticFeedback = enabled) }
        }
    }

    fun updateHapticIntensity(intensityKey: String) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(hapticIntensity = intensityKey) }
        }
    }

    fun updateSoundEffects(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(soundEffects = enabled) }
        }
    }

    fun updateSoundTone(toneKey: String) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(soundTone = toneKey) }
        }
    }

    fun updateStandbyTimeout(seconds: Int) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(standbyTimeoutSeconds = seconds) }
        }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(keepScreenOn = enabled) }
        }
    }

    fun updateSleepBehavior(behavior: String) {
        viewModelScope.launch {
            repository.updateUserSettings { it.copy(sleepBehavior = behavior) }
        }
    }

    fun requestExportBackup() {
        viewModelScope.launch {
            val json = repository.exportBackupJson()
            _events.emit(SettingsMessageEvent.ExportJsonReady(json))
        }
    }

    fun importBackup(json: String) {
        viewModelScope.launch {
            val ok = repository.importBackupJson(json)
            val msg = if (ok) "Respaldo importado correctamente" else "Error al leer archivo JSON"
            _events.emit(SettingsMessageEvent.ToastMessage(msg))
        }
    }

    fun toggleDevSampleData(enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                repository.generateDevSampleData()
                _events.emit(SettingsMessageEvent.ToastMessage("1 mes de historial DEBUG generado"))
            } else {
                repository.clearDevSampleData()
                _events.emit(SettingsMessageEvent.ToastMessage("Historial DEBUG eliminado"))
            }
        }
    }

    companion object {
        fun factory(repository: BeastModeRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(repository) as T
                }
            }
        }
    }
}
