package software.mazur.qrezzy.composeapp.feature.scanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_camera_permission_denied
import software.mazur.brutalkit.resources.qrezzy_mascot_scanner
import software.mazur.qrezzy.composeapp.components.SharedFeedbackSnackbarHost
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeTopBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalIosOverlayChromeVisible
import software.mazur.qrezzy.composeapp.feature.scanner.components.SharedScannedQrDialog
import software.mazur.qrezzy.composeapp.feature.scanner.components.SharedScannerPreview
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiEvent
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiState.Mode
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedHistoryLimitPopup
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedCameraPermissionStatus
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedScannerHostBindings
import software.mazur.qrezzy.composeapp.platform.SharedScannerPlatformServices
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_torch_off
import software.mazur.qrezzy.composeapp.resources.accessibility_torch_on
import software.mazur.qrezzy.composeapp.resources.navigation_subtitle_scan
import software.mazur.qrezzy.composeapp.resources.navigation_title_scan
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.composeapp.resources.qrezzy_torch_off
import software.mazur.qrezzy.composeapp.resources.qrezzy_torch_on
import software.mazur.qrezzy.composeapp.resources.scanner_action_open_settings
import software.mazur.qrezzy.composeapp.resources.scanner_action_scan
import software.mazur.qrezzy.composeapp.resources.scanner_action_select_image
import software.mazur.qrezzy.composeapp.resources.scanner_action_stop
import software.mazur.qrezzy.composeapp.resources.scanner_camera_unavailable
import software.mazur.qrezzy.composeapp.resources.scanner_image_scan_failed
import software.mazur.qrezzy.composeapp.resources.scanner_no_qr_found_in_image
import software.mazur.qrezzy.composeapp.resources.scanner_popup_idle_desc
import software.mazur.qrezzy.composeapp.resources.scanner_popup_idle_title
import software.mazur.qrezzy.composeapp.resources.scanner_popup_permission_denied_desc
import software.mazur.qrezzy.composeapp.resources.scanner_popup_permission_denied_title
import software.mazur.qrezzy.composeapp.resources.scanner_qr_save_failed_message
import software.mazur.qrezzy.composeapp.resources.scanner_qr_saved
import software.mazur.qrezzy.composeapp.resources.scanner_torch_unavailable
import software.mazur.qrezzy.composeapp.resources.settings_open_settings_unavailable
import software.mazur.qrezzy.domain.qr.usecase.CreateScannedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase

data class SharedScannerDependencies(
    val createScannedQrUseCase: CreateScannedQrUseCase,
    val saveQrUseCase: SaveQrUseCase,
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    val canSaveQrUseCase: CanSaveQrUseCase,
    val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    val platformServices: SharedScannerPlatformServices,
    val hostBindings: SharedScannerHostBindings,
    val feedbackNotifier: SharedFeedbackNotifier? = null,
    val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
)

@Composable
fun SharedScannerScreen(dependencies: SharedScannerDependencies, modifier: Modifier = Modifier) {
    val controllerScope = rememberCoroutineScope()
    val controller = remember(dependencies) {
        SharedScannerController(
            scope = controllerScope,
            createScannedQrUseCase = dependencies.createScannedQrUseCase,
            saveQrUseCase = dependencies.saveQrUseCase,
            observeAppSettingsUseCase = dependencies.observeAppSettingsUseCase,
            canSaveQrUseCase = dependencies.canSaveQrUseCase,
            getHistoryLimitStatusUseCase = dependencies.getHistoryLimitStatusUseCase,
            platformServices = dependencies.platformServices,
            errorReporter = dependencies.errorReporter
        )
    }
    val uiState by controller.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()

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

    val requestCameraPermission = dependencies.hostBindings.rememberCameraPermissionRequester { isGranted ->
        if (isGranted) controller.onStartScanning() else controller.onPermissionDenied()
    }
    val launchImageScanner = dependencies.hostBindings.rememberImageScannerLauncher(
        onResult = controller::onImageScanResult
    )

    dependencies.hostBindings.ObserveLifecycle(
        onResume = controller::onLifecycleResume,
        onPause = controller::onLifecyclePause
    )

    DisposableEffect(controller) {
        onDispose {
            controller.onStopScanning()
        }
    }

    LaunchedEffect(controller) {
        controller.onScreenOpened()
        if (
            dependencies.platformServices.isCameraAvailable() &&
            dependencies.platformServices.cameraPermissionStatus() == SharedCameraPermissionStatus.NotDetermined
        ) {
            requestCameraPermission()
        }
    }

    SharedScannerEventsEffect(controller = controller, showFeedback = showFeedback)

    uiState.detectedQr?.let { qr ->
        SharedScannedQrDialog(
            qr = qr,
            showSaveButton = !uiState.autoSaveScans,
            isSaveEnabled = !uiState.isSaveBlockedByHistoryLimit,
            onSaveClick = controller::onSaveScannedQrClick,
            onCancelClick = controller::clearScannedQr
        )
    }

    val popupContent = SharedScannerPopupContent.resolve(isPermissionDenied = uiState.mode == Mode.PermissionDenied)
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current

    Box(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalIosOverlayChromeVisible provides (uiState.detectedQr == null)) {
            Column(
                modifier = Modifier
                    .padding(top = LocalHomeTopBarOverlayPadding.current)
                    .padding(horizontal = SharedScannerScreenDefaults.horizontalPadding)
            ) {
                BrutalTopBar(
                    title = stringResource(QrezzyRes.string.navigation_title_scan),
                    subtitle = stringResource(QrezzyRes.string.navigation_subtitle_scan),
                    titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
                ) {
                    SharedTopBarButton(
                        label = stringResource(
                            if (uiState.isTorchEnabled) {
                                QrezzyRes.string.accessibility_torch_off
                            } else {
                                QrezzyRes.string.accessibility_torch_on
                            }
                        ),
                        onClick = controller::onTorchClick,
                        enabled = uiState.isScanning && uiState.isTorchSupported,
                        iconPainter = painterResource(
                            if (uiState.isTorchEnabled) {
                                QrezzyRes.drawable.qrezzy_torch_on
                            } else {
                                QrezzyRes.drawable.qrezzy_torch_off
                            }
                        )
                    )
                }
                Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.topBarPreviewSpacing))
                SharedScannerPreview(
                    modifier = Modifier.weight(SharedScannerScreenDefaults.PREVIEW_WEIGHT),
                    isTorchEnabled = uiState.isTorchEnabled,
                    torchRequestId = uiState.torchRequestId,
                    isScanning = uiState.isScanning,
                    hostBindings = dependencies.hostBindings,
                    onQrCodeScanned = controller::onQrCodeScanned,
                    onCameraUnavailable = controller::onCameraUnavailable,
                    onTorchStateChanged = controller::onTorchStateChanged
                )
                if (uiState.showHistoryLimitReachedPopup) {
                    Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.previewButtonSpacing))
                    SharedHistoryLimitPopup()
                }
                if (uiState.mode == Mode.Idle) {
                    Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.previewButtonSpacing))
                    BrutalButton(
                        onClick = {
                            when (dependencies.platformServices.cameraPermissionStatus()) {
                                SharedCameraPermissionStatus.Granted -> controller.onStartScanning()
                                SharedCameraPermissionStatus.NotDetermined -> {
                                    if (dependencies.platformServices.isCameraAvailable()) {
                                        requestCameraPermission()
                                    } else {
                                        controller.onStartScanning()
                                    }
                                }
                                SharedCameraPermissionStatus.Denied -> controller.onPermissionDenied()
                            }
                        },
                        text = stringResource(QrezzyRes.string.scanner_action_scan),
                        elevation = 0.dp
                    )
                } else if (uiState.mode == Mode.Scanning) {
                    Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.previewButtonSpacing))
                    BrutalButton(
                        onClick = controller::onStopScanning,
                        text = stringResource(QrezzyRes.string.scanner_action_stop),
                        containerColor = BrutalTheme.accents.pink,
                        depthColor = BrutalTheme.accents.yellow,
                        elevation = 0.dp
                    )
                }
                Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.buttonsSpacing))
                BrutalButton(
                    onClick = launchImageScanner,
                    elevation = 0.dp,
                    containerColor = BrutalTheme.accents.yellow,
                    depthColor = BrutalTheme.accents.purple,
                    text = stringResource(QrezzyRes.string.scanner_action_select_image)
                )
                Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.buttonPopupSpacing))
                BrutalNotice(
                    illustration = painterResource(popupContent.imageRes),
                    title = stringResource(popupContent.titleRes),
                    description = stringResource(popupContent.descriptionRes)
                )
                if (uiState.mode == Mode.PermissionDenied) {
                    Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.buttonPopupSpacing))
                    BrutalButton(
                        onClick = controller::onOpenAppSettingsClick,
                        text = stringResource(QrezzyRes.string.scanner_action_open_settings),
                        containerColor = BrutalTheme.accents.yellow,
                        depthColor = BrutalTheme.accents.mint,
                        elevation = 0.dp
                    )
                }
                Spacer(modifier = Modifier.height(SharedScannerScreenDefaults.bottomSpacing + bottomOverlayPadding))
            }
        }

        if (dependencies.feedbackNotifier == null) {
            SharedFeedbackSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomOverlayPadding)
            )
        }
    }
}

@Composable
private fun SharedScannerEventsEffect(controller: SharedScannerController, showFeedback: (String) -> Unit) {
    val qrSavedMessage = stringResource(QrezzyRes.string.scanner_qr_saved)
    val qrSaveFailedMessage = stringResource(QrezzyRes.string.scanner_qr_save_failed_message)
    val noQrFoundMessage = stringResource(QrezzyRes.string.scanner_no_qr_found_in_image)
    val imageScanFailedMessage = stringResource(QrezzyRes.string.scanner_image_scan_failed)
    val cameraUnavailableMessage = stringResource(QrezzyRes.string.scanner_camera_unavailable)
    val torchUnavailableMessage = stringResource(QrezzyRes.string.scanner_torch_unavailable)
    val openSettingsUnavailableMessage = stringResource(QrezzyRes.string.settings_open_settings_unavailable)

    LaunchedEffect(
        controller,
        qrSavedMessage,
        qrSaveFailedMessage,
        noQrFoundMessage,
        imageScanFailedMessage,
        cameraUnavailableMessage,
        torchUnavailableMessage,
        openSettingsUnavailableMessage
    ) {
        controller.events.collect { event ->
            val message = when (event) {
                SharedScannerUiEvent.QrSaved -> qrSavedMessage
                SharedScannerUiEvent.QrSaveFailed -> qrSaveFailedMessage
                SharedScannerUiEvent.NoQrFoundInImage -> noQrFoundMessage
                SharedScannerUiEvent.ImageScanFailed -> imageScanFailedMessage
                SharedScannerUiEvent.CameraUnavailable -> cameraUnavailableMessage
                SharedScannerUiEvent.TorchUnavailable -> torchUnavailableMessage
                SharedScannerUiEvent.OpenSettingsUnavailable -> openSettingsUnavailableMessage
            }
            showFeedback(message)
        }
    }
}

@Immutable
private data class SharedScannerPopupContent(
    val imageRes: DrawableResource,
    val titleRes: StringResource,
    val descriptionRes: StringResource
) {
    companion object {
        fun resolve(isPermissionDenied: Boolean): SharedScannerPopupContent = if (isPermissionDenied) {
            SharedScannerPopupContent(
                imageRes = BrutalResources.drawable.qrezzy_mascot_camera_permission_denied,
                titleRes = QrezzyRes.string.scanner_popup_permission_denied_title,
                descriptionRes = QrezzyRes.string.scanner_popup_permission_denied_desc
            )
        } else {
            SharedScannerPopupContent(
                imageRes = BrutalResources.drawable.qrezzy_mascot_scanner,
                titleRes = QrezzyRes.string.scanner_popup_idle_title,
                descriptionRes = QrezzyRes.string.scanner_popup_idle_desc
            )
        }
    }
}

private object SharedScannerScreenDefaults {
    val horizontalPadding = BrutalSpacing.Space16
    val topBarPreviewSpacing = BrutalSpacing.Space16
    val previewButtonSpacing = BrutalSpacing.Space20
    val buttonPopupSpacing = BrutalSpacing.Space16
    val buttonsSpacing = BrutalSpacing.Space10
    val bottomSpacing = BrutalSpacing.Space16
    const val PREVIEW_WEIGHT = 1f
}
