package software.mazur.qrezzy.composeapp.feature.history.model

import software.mazur.qrezzy.domain.qr.model.Qr

sealed interface SharedHistoryListUiState {
    data object Loading : SharedHistoryListUiState

    data object Empty : SharedHistoryListUiState

    data object Error : SharedHistoryListUiState

    data class Content(val items: List<Qr>) : SharedHistoryListUiState
}
