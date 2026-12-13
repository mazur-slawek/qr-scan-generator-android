package software.mazur.qrezzy.composeapp.feature.scanner.model

sealed interface SharedScannerUiEvent {
    data object QrSaved : SharedScannerUiEvent

    data object QrSaveFailed : SharedScannerUiEvent

    data object NoQrFoundInImage : SharedScannerUiEvent

    data object ImageScanFailed : SharedScannerUiEvent

    data object CameraUnavailable : SharedScannerUiEvent

    data object TorchUnavailable : SharedScannerUiEvent

    data object OpenSettingsUnavailable : SharedScannerUiEvent
}
