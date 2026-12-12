package software.mazur.qrezzy.composeapp.feature.history.model

import software.mazur.qrezzy.domain.qr.model.Qr

sealed interface SharedHistoryDetailsUiState {
    data object Loading : SharedHistoryDetailsUiState

    data class Content(val qr: Qr) : SharedHistoryDetailsUiState

    data class NotFound(val requestedId: Long) : SharedHistoryDetailsUiState

    data class Error(val requestedId: Long) : SharedHistoryDetailsUiState
}
