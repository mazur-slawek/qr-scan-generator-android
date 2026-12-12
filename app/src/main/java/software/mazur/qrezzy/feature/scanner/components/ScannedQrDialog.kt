package software.mazur.qrezzy.feature.scanner.components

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_close
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.components.qrezzyQrDetails.QrezzyQrInfo
import software.mazur.qrezzy.domain.qr.model.Qr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannedQrDialog(qr: Qr, showSaveButton: Boolean, isSaveEnabled: Boolean, onSaveClick: () -> Unit, onCancelClick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = ScannedQrDialogDefaults.outerVerticalPadding,
                    horizontal = ScannedQrDialogDefaults.outerHorizontalPadding
                )
                .background(color = MaterialTheme.colorScheme.background, shape = ScannedQrDialogDefaults.shape)
                .border(
                    width = ScannedQrDialogDefaults.Border.width,
                    color = MaterialTheme.colorScheme.surfaceDim,
                    shape = ScannedQrDialogDefaults.shape
                )
                .clip(ScannedQrDialogDefaults.shape)
                .padding(ScannedQrDialogDefaults.padding)
        ) {
            BrutalTopBar(
                title = stringResource(R.string.scanner_dialog_title),
                subtitle = stringResource(R.string.scanner_dialog_subtitle),
                titleIcon = painterResource(R.drawable.qrezzy_sparkles)
            ) {
                BrutalTopBarButton(
                    label = stringResource(R.string.common_close),
                    onClick = onCancelClick,
                    iconPainter = brutalPainterResource(BrutalResources.drawable.ic_close),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(ScannedQrDialogDefaults.contentSpacing))
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    QrezzyAnimatedStars(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ScannedQrDialogDefaults.Image.size)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.qrezzy_mascot_detected),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                item { QrezzyQrInfo(qr = qr) }
            }
            Spacer(modifier = Modifier.height(ScannedQrDialogDefaults.contentSpacing))
            if (showSaveButton) {
                BrutalButton(
                    text = stringResource(R.string.common_save),
                    onClick = onSaveClick,
                    enabled = isSaveEnabled,
                    elevation = 0.dp
                )
            }
        }
    }
}

private object ScannedQrDialogDefaults {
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
