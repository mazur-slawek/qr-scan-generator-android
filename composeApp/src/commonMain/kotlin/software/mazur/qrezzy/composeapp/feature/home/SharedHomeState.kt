package software.mazur.qrezzy.composeapp.feature.home

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SharedHomeUiState(
    val availableTabs: List<SharedHomeTab>,
    val selectedTab: SharedHomeTab,
    val reselectCounts: Map<SharedHomeTab, Int> = emptyMap()
) {
    fun reselectTickFor(tab: SharedHomeTab): Int = reselectCounts[tab] ?: 0
}

class SharedHomeController(registeredTabs: Set<SharedHomeTab>, initialTab: SharedHomeTab = SharedHomeTab.SCAN) {
    private val orderedTabs: List<SharedHomeTab> = SharedHomeTab.entries.filter { it in registeredTabs }

    init {
        require(orderedTabs.isNotEmpty()) { "At least one Home tab must be registered." }
    }

    private val _uiState = MutableStateFlow(
        SharedHomeUiState(
            availableTabs = orderedTabs,
            selectedTab = initialTab.takeIf { it in orderedTabs } ?: orderedTabs.first()
        )
    )
    val uiState: StateFlow<SharedHomeUiState> = _uiState.asStateFlow()

    fun onTabSelected(tab: SharedHomeTab) {
        if (tab !in orderedTabs) return

        _uiState.update { current ->
            if (current.selectedTab == tab) {
                val nextCount = (current.reselectCounts[tab] ?: 0) + 1
                current.copy(reselectCounts = current.reselectCounts + (tab to nextCount))
            } else {
                current.copy(selectedTab = tab)
            }
        }
    }
}
