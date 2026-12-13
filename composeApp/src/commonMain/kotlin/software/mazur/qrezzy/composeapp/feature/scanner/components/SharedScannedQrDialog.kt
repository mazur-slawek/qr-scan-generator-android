package software.mazur.qrezzy.composeapp.feature.scanner.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_close
import software.mazur.qrezzy.composeapp.components.qr.SharedQrInfo
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.common_close
import software.mazur.qrezzy.composeapp.resources.common_save
import software.mazur.qrezzy.composeapp.resources.qrezzy_mascot_detected
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.composeapp.resources.scanner_dialog_subtitle
import software.mazur.qrezzy.composeapp.resources.scanner_dialog_title
import software.mazur.qrezzy.domain.qr.model.Qr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedScannedQrDialog(qr: Qr, showSaveButton: Boolean, isSaveEnabled: Boolean, onSaveClick: () -> Unit, onCancelClick: () -> Unit) {
    BasicAlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = SharedScannedQrDialogDefaults.outerVerticalPadding,
                    horizontal = SharedScannedQrDialogDefaults.outerHorizontalPadding
                )
                .background(color = MaterialTheme.colorScheme.background, shape = SharedScannedQrDialogDefaults.shape)
                .border(
                    width = SharedScannedQrDialogDefaults.Border.width,
                    color = MaterialTheme.colorScheme.surfaceDim,
                    shape = SharedScannedQrDialogDefaults.shape
                )
                .clip(SharedScannedQrDialogDefaults.shape)
                .padding(SharedScannedQrDialogDefaults.padding)
        ) {
            BrutalTopBar(
                title = stringResource(QrezzyRes.string.scanner_dialog_title),
                subtitle = stringResource(QrezzyRes.string.scanner_dialog_subtitle),
                titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
            ) {
                BrutalTopBarButton(
                    label = stringResource(QrezzyRes.string.common_close),
                    onClick = onCancelClick,
                    iconPainter = painterResource(BrutalResources.drawable.ic_close),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(SharedScannedQrDialogDefaults.contentSpacing))
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    BrutalAnimatedStars(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(SharedScannedQrDialogDefaults.Image.size)
                    ) {
                        Image(
                            painter = painterResource(QrezzyRes.drawable.qrezzy_mascot_detected),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                item { SharedQrInfo(qr = qr) }
            }
            Spacer(modifier = Modifier.height(SharedScannedQrDialogDefaults.contentSpacing))
            if (showSaveButton) {
                BrutalButton(
                    text = stringResource(QrezzyRes.string.common_save),
                    onClick = onSaveClick,
                    enabled = isSaveEnabled,
                    elevation = 0.dp
                )
            }
        }
    }
}

private object SharedScannedQrDialogDefaults {
    val shape = ShapeDefaults.Large
    val outerHorizontalPadding = BrutalSpacing.Space16
    val outerVerticalPadding = 5.dp
    val padding = BrutalSpacing.Space16
    val contentSpacing = BrutalSpacing.Space16

    object Image {
        val size = 110.dp
    }

    object Border {
        val width = 2.dp
    }
}
