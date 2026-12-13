package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class SharedCameraPermissionStatus {
    Granted,
    Denied,
    NotDetermined
}

sealed interface SharedImageScanResult {
    data class Decoded(val content: String) : SharedImageScanResult

    data object NoQrFound : SharedImageScanResult

    data class Failed(val throwable: Throwable) : SharedImageScanResult

    data object Cancelled : SharedImageScanResult
}

interface SharedScannerPlatformServices {
    fun cameraPermissionStatus(): SharedCameraPermissionStatus

    fun isCameraAvailable(): Boolean

    fun isTorchAvailable(): Boolean

    fun openAppSettings(): Boolean

    fun vibrateShort()
}

interface SharedScannerHostBindings {
    @Composable
    fun ObserveLifecycle(onResume: () -> Unit, onPause: () -> Unit)

    @Composable
    fun rememberCameraPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit

    @Composable
    fun rememberImageScannerLauncher(onResult: (SharedImageScanResult) -> Unit): () -> Unit

    @Composable
    fun LiveCameraPreview(
        isTorchEnabled: Boolean,
        torchRequestId: Long,
        onQrCodeScanned: (String) -> Unit,
        onCameraUnavailable: () -> Unit,
        modifier: Modifier,
        onTorchStateChanged: (requestId: Long, isEnabled: Boolean, isAvailable: Boolean, failed: Boolean) -> Unit =
            { _, _, _, _ -> }
    )
}
