package software.mazur.qrezzy.composeapp.feature.history.model

import androidx.compose.runtime.Immutable
import software.mazur.qrezzy.domain.qr.model.Qr

@Immutable
data class SharedHistoryListUiState(
    val favoriteItems: List<Qr> = emptyList(),
    val sections: List<SharedHistorySectionUi> = emptyList(),
    val selectedTab: SharedHistoryTab = SharedHistoryTab.ALL,
    val searchQuery: String = "",
    val isInitialLoading: Boolean = true,
    val hasReadError: Boolean = false,
    val isDeleteModeEnabled: Boolean = false,
    val selectedItemIds: Set<Long> = emptySet(),
    val isDeleteConfirmationVisible: Boolean = false
) {
    val hasItems: Boolean
        get() = favoriteItems.isNotEmpty() || sections.isNotEmpty()

    val canDeleteSelected: Boolean
        get() = selectedItemIds.isNotEmpty()
}

sealed interface SharedHistoryListUiEvent {
    data object DeleteFailed : SharedHistoryListUiEvent

    data object FavoriteUpdateFailed : SharedHistoryListUiEvent
}
