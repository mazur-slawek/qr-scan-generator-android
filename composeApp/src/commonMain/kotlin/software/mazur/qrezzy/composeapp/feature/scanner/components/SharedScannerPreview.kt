package software.mazur.qrezzy.composeapp.feature.scanner.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.qrezzy.composeapp.platform.SharedScannerHostBindings
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qr_frame

@Suppress("LongParameterList")
@Composable
fun SharedScannerPreview(
    isScanning: Boolean,
    isTorchEnabled: Boolean,
    torchRequestId: Long,
    hostBindings: SharedScannerHostBindings,
    onQrCodeScanned: (String) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
    onTorchStateChanged: (requestId: Long, isEnabled: Boolean, isAvailable: Boolean, failed: Boolean) -> Unit =
        { _, _, _, _ -> }
) {
    Card(
        modifier = modifier,
        shape = ShapeDefaults.Medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = SharedScannerPreviewDefaults.Container.elevation)
    ) {
        BrutalAnimatedStars(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isScanning) {
                    hostBindings.LiveCameraPreview(
                        isTorchEnabled = isTorchEnabled,
                        torchRequestId = torchRequestId,
                        onQrCodeScanned = onQrCodeScanned,
                        onCameraUnavailable = onCameraUnavailable,
                        modifier = Modifier.matchParentSize(),
                        onTorchStateChanged = onTorchStateChanged
                    )
                }
                Image(
                    modifier = Modifier.width(maxWidth * SharedScannerPreviewDefaults.FOCUS_INDICATOR_WIDTH_RATIO),
                    contentDescription = null,
                    painter = painterResource(QrezzyRes.drawable.qr_frame)
                )
            }
        }
    }
}

private object SharedScannerPreviewDefaults {
    object Container {
        val elevation = 2.dp
    }

    const val FOCUS_INDICATOR_WIDTH_RATIO = 0.7f
}
