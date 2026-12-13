package software.mazur.qrezzy.composeapp.feature.generator

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_edit
import software.mazur.qrezzy.composeapp.components.SharedFeedbackSnackbarHost
import software.mazur.qrezzy.composeapp.components.qr.SharedCustomizeQrDialog
import software.mazur.qrezzy.composeapp.components.qr.SharedQrPreview
import software.mazur.qrezzy.composeapp.feature.generator.components.SharedQrTypeForm
import software.mazur.qrezzy.composeapp.feature.generator.components.SharedQrTypeTabs
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorDraft
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorDraftSaver
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorUiEvent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorUiState
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrGenerationError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInputField
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrPreviewState
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeTopBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalIosOverlayChromeVisible
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedHistoryLimitPopup
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.customize_qr_dense_pattern_fallback_notice
import software.mazur.qrezzy.composeapp.resources.customize_qr_title
import software.mazur.qrezzy.composeapp.resources.generator_qr_cannot_encode
import software.mazur.qrezzy.composeapp.resources.generator_qr_generation_failed
import software.mazur.qrezzy.composeapp.resources.generator_qr_save_failed_message
import software.mazur.qrezzy.composeapp.resources.generator_qr_saved_message
import software.mazur.qrezzy.composeapp.resources.generator_save_qr_code
import software.mazur.qrezzy.composeapp.resources.navigation_subtitle_generate
import software.mazur.qrezzy.composeapp.resources.navigation_title_generate
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.domain.qr.usecase.CreateGeneratedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase

data class SharedGeneratorDependencies(
    val createGeneratedQrUseCase: CreateGeneratedQrUseCase,
    val saveQrUseCase: SaveQrUseCase,
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    val canSaveQrUseCase: CanSaveQrUseCase,
    val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    val qrRenderer: SharedQrRenderer,
    val feedbackNotifier: SharedFeedbackNotifier? = null,
    val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
)

@Composable
fun SharedGeneratorScreen(dependencies: SharedGeneratorDependencies, modifier: Modifier = Modifier) {
    val controllerScope = rememberCoroutineScope()
    var savedDraft by rememberSaveable(stateSaver = SharedGeneratorDraftSaver) {
        mutableStateOf(SharedGeneratorDraft.Empty)
    }
    val controller = remember(dependencies) {
        SharedGeneratorController(
            scope = controllerScope,
            createGeneratedQrUseCase = dependencies.createGeneratedQrUseCase,
            saveQrUseCase = dependencies.saveQrUseCase,
            observeAppSettingsUseCase = dependencies.observeAppSettingsUseCase,
            canSaveQrUseCase = dependencies.canSaveQrUseCase,
            getHistoryLimitStatusUseCase = dependencies.getHistoryLimitStatusUseCase,
            qrRenderer = dependencies.qrRenderer,
            errorReporter = dependencies.errorReporter,
            initialDraft = savedDraft,
            onDraftChanged = { savedDraft = it }
        )
    }
    val uiState by controller.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()

    val qrSavedMessage = stringResource(QrezzyRes.string.generator_qr_saved_message)
    val qrSaveFailedMessage = stringResource(QrezzyRes.string.generator_qr_save_failed_message)

    val showFeedback: (String) -> Unit = remember(dependencies.feedbackNotifier, snackbarHostState, feedbackScope) {
        { message ->
            val notifier = dependencies.feedbackNotifier
            if (notifier != null) {
                notifier.showMessage(message)
            } else {
                feedbackScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    LaunchedEffect(controller) {
        controller.onScreenOpened()
    }

    LaunchedEffect(controller, qrSavedMessage, qrSaveFailedMessage) {
        controller.events.collect { event ->
            when (event) {
                SharedGeneratorUiEvent.QrSaved -> showFeedback(qrSavedMessage)
                SharedGeneratorUiEvent.QrSaveFailed -> showFeedback(qrSaveFailedMessage)
            }
        }
    }

    SharedGeneratorCustomizeQrDialog(uiState = uiState, controller = controller)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(dismissKeyboard) { detectTapGestures(onTap = { dismissKeyboard() }) }
    ) {
        CompositionLocalProvider(LocalIosOverlayChromeVisible provides !uiState.qrStyleEditor.isDialogVisible) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = LocalHomeTopBarOverlayPadding.current)
                    .padding(horizontal = SharedGeneratorScreenDefaults.screenHorizontalPadding)
            ) {
                BrutalTopBar(
                    title = stringResource(QrezzyRes.string.navigation_title_generate),
                    subtitle = stringResource(QrezzyRes.string.navigation_subtitle_generate),
                    titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
                ) {
                    SharedTopBarButton(
                        label = stringResource(QrezzyRes.string.customize_qr_title),
                        enabled = uiState.canSave,
                        iconPainter = painterResource(BrutalResources.drawable.ic_edit),
                        onClick = {
                            dismissKeyboard()
                            controller.onCustomizeQrClick()
                        }
                    )
                }
                SharedQrPreview(imageBitmap = uiState.qrPreview.displayImageBitmap())
                val previewError = (uiState.qrPreview as? SharedQrPreviewState.Error)?.error
                val usedDenseSquareFallback = (uiState.qrPreview as? SharedQrPreviewState.Ready)?.image?.usedSquarePatternFallback == true
                if (previewError != null) {
                    Text(
                        text = stringResource(previewError.toMessageRes()),
                        color = BrutalTheme.accents.pinkDark,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = SharedGeneratorScreenDefaults.errorTopPadding)
                    )
                } else if (usedDenseSquareFallback) {
                    Text(
                        text = stringResource(QrezzyRes.string.customize_qr_dense_pattern_fallback_notice),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = SharedGeneratorScreenDefaults.errorTopPadding)
                    )
                }
                SharedGeneratorContent(
                    uiState = uiState,
                    onQrInputSelected = { input ->
                        dismissKeyboard()
                        controller.onQrInputSelected(input)
                    },
                    onFormEvent = controller::onFormEvent,
                    onSaveClick = {
                        dismissKeyboard()
                        controller.saveQrCode()
                    },
                    onDismissKeyboard = dismissKeyboard
                )
            }
        }

        if (dependencies.feedbackNotifier == null) {
            SharedFeedbackSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalHomeBottomBarOverlayPadding.current)
            )
        }
    }
}

@Composable
private fun SharedGeneratorCustomizeQrDialog(uiState: SharedGeneratorUiState, controller: SharedGeneratorController) {
    if (!uiState.qrStyleEditor.isDialogVisible) return

    SharedCustomizeQrDialog(
        imageBitmap = uiState.editPreview.displayImageBitmap(),
        style = uiState.qrStyleEditor.draftStyle,
        isEditMode = false,
        onQrColorSelected = controller::onQrColorSelected,
        onBackgroundColorSelected = controller::onBackgroundColorSelected,
        onPatternStyleSelected = controller::onPatternStyleSelected,
        onErrorCorrectionSelected = controller::onErrorCorrectionSelected,
        onCancelClick = controller::onDismissCustomizeQrDialog,
        onResetClick = controller::onResetQrStyleClick,
        onApplyClick = controller::onApplyQrStyleClick,
        isApplyEnabled = uiState.qrStyleEditor.canApply,
        showDensePatternFallbackNotice = (uiState.editPreview as? SharedQrPreviewState.Ready)?.image?.usedSquarePatternFallback == true
    )
}

@Composable
private fun SharedGeneratorContent(
    uiState: SharedGeneratorUiState,
    onQrInputSelected: (SharedQrInput) -> Unit,
    onFormEvent: (SharedQrInputField, String) -> Unit,
    onSaveClick: () -> Unit,
    onDismissKeyboard: () -> Unit
) {
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    LazyColumn(
        modifier = Modifier
            .fillMaxHeight()
            .imePadding()
            .pointerInput(onDismissKeyboard) { detectTapGestures(onTap = { onDismissKeyboard() }) },
        verticalArrangement = Arrangement.spacedBy(SharedGeneratorScreenDefaults.sectionSpacing),
        contentPadding = PaddingValues(bottom = bottomOverlayPadding)
    ) {
        item {
            Spacer(modifier = Modifier.height(SharedGeneratorScreenDefaults.sectionSpacing))
            SharedQrTypeTabs(
                qrInputs = uiState.qrInputs,
                selectedQrInput = uiState.selectedQrInput,
                onQrInputSelected = onQrInputSelected
            )
        }
        item {
            SharedQrTypeForm(
                qrInput = uiState.selectedQrInput,
                fieldErrors = uiState.fieldErrors,
                onChange = onFormEvent
            )
        }
        if (uiState.showHistoryLimitReachedPopup) {
            item { SharedHistoryLimitPopup() }
        }
        item {
            BrutalButton(
                modifier = Modifier.padding(
                    top = SharedGeneratorScreenDefaults.saveButtonTopPadding,
                    bottom = SharedGeneratorScreenDefaults.saveButtonBottomPadding
                ),
                elevation = SharedGeneratorScreenDefaults.saveButtonElevation,
                text = stringResource(QrezzyRes.string.generator_save_qr_code),
                enabled = uiState.canSave,
                onClick = onSaveClick
            )
        }
    }
}

private fun SharedQrPreviewState.displayImageBitmap(): ImageBitmap? = when (this) {
    is SharedQrPreviewState.Ready -> image.imageBitmap
    is SharedQrPreviewState.Generating -> staleImage?.imageBitmap
    SharedQrPreviewState.Idle, is SharedQrPreviewState.Error -> null
}

private fun SharedQrGenerationError.toMessageRes(): StringResource = when (this) {
    SharedQrGenerationError.CannotEncode -> QrezzyRes.string.generator_qr_cannot_encode
    SharedQrGenerationError.Unknown -> QrezzyRes.string.generator_qr_generation_failed
}

private object SharedGeneratorScreenDefaults {
    val screenHorizontalPadding = BrutalSpacing.Space16
    val sectionSpacing = BrutalSpacing.Space16
    val saveButtonTopPadding = BrutalSpacing.Space10
    val saveButtonBottomPadding = BrutalSpacing.Space16
    val saveButtonElevation = 0.dp
    val errorTopPadding = BrutalSpacing.Space8
}
