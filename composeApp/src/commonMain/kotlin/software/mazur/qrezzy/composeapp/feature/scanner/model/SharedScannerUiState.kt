package software.mazur.qrezzy.composeapp.feature.scanner.model

import software.mazur.qrezzy.domain.qr.model.Qr

data class SharedScannerUiState(
    val mode: Mode = Mode.Idle,
    val isTorchEnabled: Boolean = false,
    val torchRequestId: Long = 0L,
    val isTorchSupported: Boolean = true,
    val detectedQr: Qr? = null,
    val autoSaveScans: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val isSaveBlockedByHistoryLimit: Boolean = false,
    val showHistoryLimitReachedPopup: Boolean = false
) {
    enum class Mode {
        Idle,
        Scanning,
        PermissionDenied
    }

    val isScanning: Boolean
        get() = mode == Mode.Scanning
}
