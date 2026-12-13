package software.mazur.qrezzy.composeapp.feature.history.model

import androidx.compose.runtime.Immutable
import software.mazur.qrezzy.composeapp.components.qr.SharedQrStyleEditorState
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage
import software.mazur.qrezzy.domain.qr.model.Qr

@Immutable
data class SharedHistoryDetailsUiState(
    val qr: Qr? = null,
    val qrImage: SharedQrRenderedImage? = null,
    val editPreviewImage: SharedQrRenderedImage? = null,
    val qrStyleEditor: SharedQrStyleEditorState = SharedQrStyleEditorState(),
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val hasReadError: Boolean = false,
    val isDeleteConfirmationVisible: Boolean = false
)

sealed interface SharedHistoryDetailsUiEvent {
    data object SaveSuccess : SharedHistoryDetailsUiEvent

    data object SaveError : SharedHistoryDetailsUiEvent

    data object ShareError : SharedHistoryDetailsUiEvent

    data object QrStyleSaved : SharedHistoryDetailsUiEvent

    data object QrStyleSaveFailed : SharedHistoryDetailsUiEvent

    data object DeleteFailed : SharedHistoryDetailsUiEvent

    data object FavoriteUpdateFailed : SharedHistoryDetailsUiEvent

    data object OnBack : SharedHistoryDetailsUiEvent
}
