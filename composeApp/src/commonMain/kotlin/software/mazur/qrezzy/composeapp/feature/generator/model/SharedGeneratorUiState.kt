package software.mazur.qrezzy.composeapp.feature.generator.model

import software.mazur.qrezzy.composeapp.components.qr.SharedQrStyleEditorState
import software.mazur.qrezzy.composeapp.feature.generator.mapper.fields
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

data class SharedGeneratorUiState(
    val selectedQrInput: SharedQrInput = SharedQrInput.Text(),
    val qrContent: String = "",
    val qrInputs: List<SharedQrInput> = listOf(
        SharedQrInput.Text(),
        SharedQrInput.Url(),
        SharedQrInput.Wifi(),
        SharedQrInput.Contact(),
        SharedQrInput.Email(),
        SharedQrInput.Phone(),
        SharedQrInput.Sms(),
        SharedQrInput.GeoLocation()
    ),
    val fieldErrors: Map<SharedQrInputField, SharedQrFieldError> = emptyMap(),
    val qrStyleEditor: SharedQrStyleEditorState = SharedQrStyleEditorState(),
    val qrPreview: SharedQrPreviewState = SharedQrPreviewState.Idle,
    val editPreview: SharedQrPreviewState = SharedQrPreviewState.Idle,
    val isSaveBlockedByHistoryLimit: Boolean = false,
    val showHistoryLimitReachedPopup: Boolean = false
) {
    val canSave: Boolean
        get() = currentFieldErrors.isEmpty() && !isSaveBlockedByHistoryLimit && qrPreview is SharedQrPreviewState.Ready

    val currentFieldErrors: Map<SharedQrInputField, SharedQrFieldError>
        get() = fieldErrors.filterKeys { field -> field in selectedQrInput.fields }

    val qrStyle: QrStyle
        get() = qrStyleEditor.appliedStyle
}
