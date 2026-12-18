package com.beastmode.gym.ui.screens.equipment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.beastmode.gym.domain.model.EquipmentItemModel
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EquipmentCategoryFilter(val categoryKey: String?, val label: String) {
    ALL(null, "Todos"),
    FREE_WEIGHT("FREE_WEIGHT", "Peso Libre"),
    CABLES("CABLES", "Poleas"),
    ATTACHMENTS("ATTACHMENTS", "Agarres"),
    MACHINES("MACHINES", "Máquinas"),
    CALISTHENICS("CALISTHENICS", "Calistenia")
}

data class EquipmentUiState(
    val selectedFilter: EquipmentCategoryFilter = EquipmentCategoryFilter.ALL,
    val items: List<EquipmentItemModel> = emptyList(),
    val totalCount: Int = 0
)

class EquipmentViewModel(
    private val repository: BeastModeRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(EquipmentCategoryFilter.ALL)

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<EquipmentUiState> = combine(
        repository.observeEquipmentCatalog(),
        selectedFilter
    ) { allItems, filter ->
        val filtered = if (filter.categoryKey == null) {
            allItems
        } else {
            allItems.filter { it.category == filter.categoryKey }
        }
        EquipmentUiState(
            selectedFilter = filter,
            items = filtered,
            totalCount = allItems.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EquipmentUiState()
    )

    fun selectFilter(filter: EquipmentCategoryFilter) {
        selectedFilter.value = filter
    }

    companion object {
        fun factory(repository: BeastModeRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EquipmentViewModel(repository) as T
                }
            }
        }
    }
}
