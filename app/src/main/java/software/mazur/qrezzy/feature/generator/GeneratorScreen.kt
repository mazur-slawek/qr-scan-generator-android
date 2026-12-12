package software.mazur.qrezzy.feature.generator

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_edit
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyHistoryLimitPopup
import software.mazur.qrezzy.core.designsystem.components.qrezzyQr.QrezzyCustomizeQrDialog
import software.mazur.qrezzy.core.designsystem.components.qrezzyQr.QrezzyQrPreview
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPinkDark
import software.mazur.qrezzy.feature.generator.components.QrTypeForm
import software.mazur.qrezzy.feature.generator.components.QrTypeTabs
import software.mazur.qrezzy.feature.generator.model.GeneratorUiEvent
import software.mazur.qrezzy.feature.generator.model.GeneratorUiState
import software.mazur.qrezzy.feature.generator.model.QrGenerationError
import software.mazur.qrezzy.feature.generator.model.QrPreviewState

@Composable
fun GeneratorScreen(viewModel: GeneratorViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val qrSavedMessage = stringResource(R.string.generator_qr_saved_message)
    val qrSaveFailedMessage = stringResource(R.string.generator_qr_save_failed_message)
    LaunchedEffect(Unit) {
        viewModel.onScreenOpened()
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                GeneratorUiEvent.QrSaved -> {
                    Toast.makeText(context, qrSavedMessage, Toast.LENGTH_SHORT).show()
                }

                GeneratorUiEvent.QrSaveFailed -> {
                    Toast.makeText(context, qrSaveFailedMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    GeneratorCustomizeQrDialog(uiState = uiState, viewModel = viewModel)

    Column(modifier = Modifier.padding(horizontal = GeneratorScreenDefaults.screenHorizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.navigation_title_generate),
            subtitle = stringResource(R.string.navigation_subtitle_generate),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles)
        ) {
            BrutalTopBarButton(
                label = stringResource(R.string.customize_qr_title),
                enabled = uiState.canSave,
                iconPainter = brutalPainterResource(BrutalResources.drawable.ic_edit),
                onClick = viewModel::onCustomizeQrClick
            )
        }
        QrezzyQrPreview(qrBitmap = uiState.qrPreview.displayBitmap())
        val previewError = (uiState.qrPreview as? QrPreviewState.Error)?.error
        if (previewError != null) {
            Text(
                text = stringResource(previewError.toMessageResId()),
                color = QrezzyPinkDark,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = GeneratorScreenDefaults.errorTopPadding)
            )
        }
        GeneratorContent(
            uiState = uiState,
            onQrInputSelected = viewModel::onQrInputSelected,
            onFormEvent = viewModel::onFormEvent,
            onSaveClick = viewModel::saveQrCode,
            onClearFocus = focusManager::clearFocus
        )
    }
}

@Composable
private fun GeneratorCustomizeQrDialog(uiState: GeneratorUiState, viewModel: GeneratorViewModel) {
    if (!uiState.qrStyleEditor.isDialogVisible) return

    QrezzyCustomizeQrDialog(
        qrBitmap = uiState.editPreview.displayBitmap(),
        style = uiState.qrStyleEditor.draftStyle,
        onQrColorSelected = viewModel::onQrColorSelected,
        onBackgroundColorSelected = viewModel::onBackgroundColorSelected,
        onPatternStyleSelected = viewModel::onPatternStyleSelected,
        onErrorCorrectionSelected = viewModel::onErrorCorrectionSelected,
        onCancelClick = viewModel::onDismissCustomizeQrDialog,
        onResetClick = viewModel::onResetQrStyleClick,
        onApplyClick = viewModel::onApplyQrStyleClick
    )
}

@Composable
private fun GeneratorContent(
    uiState: GeneratorUiState,
    onQrInputSelected: (software.mazur.qrezzy.feature.generator.model.QrInput) -> Unit,
    onFormEvent: (software.mazur.qrezzy.feature.generator.model.QrInputField, String) -> Unit,
    onSaveClick: () -> Unit,
    onClearFocus: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxHeight()
            .imePadding()
            .pointerInput(Unit) { detectTapGestures(onTap = { onClearFocus() }) },
        verticalArrangement = Arrangement.spacedBy(GeneratorScreenDefaults.sectionSpacing)
    ) {
        item {
            Spacer(modifier = Modifier.height(GeneratorScreenDefaults.sectionSpacing))
            QrTypeTabs(
                qrInputs = uiState.qrInputs,
                selectedQrInput = uiState.selectedQrInput,
                onQrInputSelected = onQrInputSelected
            )
        }
        item {
            QrTypeForm(
                qrInput = uiState.selectedQrInput,
                fieldErrors = uiState.fieldErrors,
                onChange = onFormEvent
            )
        }
        if (uiState.showHistoryLimitReachedPopup) item { QrezzyHistoryLimitPopup() }
        item {
            BrutalButton(
                modifier = Modifier.padding(
                    top = GeneratorScreenDefaults.saveButtonTopPadding,
                    bottom = GeneratorScreenDefaults.saveButtonBottomPadding
                ),
                elevation = GeneratorScreenDefaults.saveButtonElevation,
                text = stringResource(R.string.generator_save_qr_code),
                enabled = uiState.canSave,
                onClick = onSaveClick
            )
        }
    }
}

private fun QrPreviewState.displayBitmap(): Bitmap? = when (this) {
    is QrPreviewState.Ready -> bitmap
    is QrPreviewState.Generating -> staleBitmap
    QrPreviewState.Idle, is QrPreviewState.Error -> null
}

private fun QrGenerationError.toMessageResId(): Int = when (this) {
    QrGenerationError.CannotEncode -> R.string.generator_qr_cannot_encode
    QrGenerationError.Unknown -> R.string.generator_qr_generation_failed
}

private object GeneratorScreenDefaults {
    val screenHorizontalPadding = BrutalSpacing.Space16
    val sectionSpacing = BrutalSpacing.Space16
    val saveButtonTopPadding = BrutalSpacing.Space10
    val saveButtonBottomPadding = BrutalSpacing.Space16
    val saveButtonElevation = 0.dp
    val errorTopPadding = BrutalSpacing.Space8
}
