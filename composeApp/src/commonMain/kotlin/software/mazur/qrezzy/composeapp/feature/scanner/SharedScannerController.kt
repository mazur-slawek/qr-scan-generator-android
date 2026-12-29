package software.mazur.qrezzy.composeapp.feature.scanner

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiEvent
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiState
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiState.Mode
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedCameraPermissionStatus
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedImageScanResult
import software.mazur.qrezzy.composeapp.platform.SharedScannerPlatformServices
import software.mazur.qrezzy.domain.qr.usecase.CreateScannedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase

@Suppress("LongParameterList", "TooManyFunctions")
class SharedScannerController(
    private val scope: CoroutineScope,
    private val createScannedQrUseCase: CreateScannedQrUseCase,
    private val saveQrUseCase: SaveQrUseCase,
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    private val canSaveQrUseCase: CanSaveQrUseCase,
    private val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    private val platformServices: SharedScannerPlatformServices,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    private val _uiState = MutableStateFlow(
        SharedScannerUiState(isTorchSupported = platformServices.isTorchAvailable())
    )
    val uiState: StateFlow<SharedScannerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SharedScannerUiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SharedScannerUiEvent> = _events.asSharedFlow()

    private var torchRequestSequence = 0L

    init {
        observeSettings()
    }

    private fun observeSettings() {
        observeAppSettingsUseCase()
            .onEach { settings ->
                val limitStatus = runCatching { getHistoryLimitStatusUseCase() }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        errorReporter.recordException(error)
                    }
                    .getOrNull()

                _uiState.update { state ->
                    state.copy(
                        autoSaveScans = settings.autoSaveScans,
                        vibrationEnabled = settings.vibrationEnabled,
                        isSaveBlockedByHistoryLimit = limitStatus?.isLimitReached ?: state.isSaveBlockedByHistoryLimit,
                        showHistoryLimitReachedPopup = limitStatus?.isLimitReached ?: state.showHistoryLimitReachedPopup
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
            }
            .launchIn(scope)
    }

    fun onScreenOpened() {
        syncPermissionStatus()
        scope.launch {
            refreshHistoryLimitState()
        }
    }

    fun onLifecycleResume() {
        syncPermissionStatus()
    }

    fun onLifecyclePause() {
        val nextRequestId = ++torchRequestSequence
        _uiState.update { state ->
            val nextMode = if (state.mode == Mode.PermissionDenied) Mode.PermissionDenied else Mode.Idle
            state.copy(mode = nextMode, isTorchEnabled = false, torchRequestId = nextRequestId)
        }
    }

    fun onStartScanning() {
        val nextRequestId = ++torchRequestSequence
        if (!platformServices.isCameraAvailable()) {
            errorReporter.log("Scanner: camera unavailable on this device")
            _uiState.update { state ->
                state.copy(mode = Mode.Idle, isTorchEnabled = false, torchRequestId = nextRequestId, isTorchSupported = false)
            }
            _events.tryEmit(SharedScannerUiEvent.CameraUnavailable)
            return
        }

        errorReporter.log("Scanner: scanning started")
        _uiState.update { state ->
            state.copy(
                mode = Mode.Scanning,
                isTorchEnabled = false,
                torchRequestId = nextRequestId,
                isTorchSupported = platformServices.isTorchAvailable()
            )
        }
    }

    fun onStopScanning() {
        val nextRequestId = ++torchRequestSequence
        _uiState.update { state ->
            val nextMode = if (state.mode == Mode.PermissionDenied) Mode.PermissionDenied else Mode.Idle
            state.copy(mode = nextMode, isTorchEnabled = false, torchRequestId = nextRequestId, detectedQr = null)
        }
    }

    fun onPermissionDenied() {
        val nextRequestId = ++torchRequestSequence
        _uiState.update { state ->
            state.copy(mode = Mode.PermissionDenied, isTorchEnabled = false, torchRequestId = nextRequestId)
        }
    }

    fun onPermissionRestored() {
        _uiState.update { state ->
            if (state.mode == Mode.PermissionDenied) {
                state.copy(mode = Mode.Idle)
            } else {
                state
            }
        }
    }

    fun onCameraUnavailable() {
        errorReporter.log("Scanner: camera unavailable callback")
        val nextRequestId = ++torchRequestSequence
        _uiState.update { state ->
            state.copy(mode = Mode.Idle, isTorchEnabled = false, torchRequestId = nextRequestId, isTorchSupported = false)
        }
        _events.tryEmit(SharedScannerUiEvent.CameraUnavailable)
    }

    fun onTorchClick() {
        if (!_uiState.value.isScanning) return
        val nextRequestId = ++torchRequestSequence
        if (!platformServices.isTorchAvailable()) {
            _uiState.update { it.copy(isTorchEnabled = false, torchRequestId = nextRequestId, isTorchSupported = false) }
            _events.tryEmit(SharedScannerUiEvent.TorchUnavailable)
            return
        }

        _uiState.update { state ->
            state.copy(isTorchEnabled = !state.isTorchEnabled, torchRequestId = nextRequestId)
        }
    }

    fun onTorchStateChanged(requestId: Long, isEnabled: Boolean, isAvailable: Boolean, failed: Boolean) {
        if (requestId != _uiState.value.torchRequestId) return
        _uiState.update { state ->
            if (requestId != state.torchRequestId) {
                state
            } else {
                state.copy(
                    isTorchEnabled = if (state.isScanning) isEnabled else false,
                    isTorchSupported = isAvailable
                )
            }
        }
        if (failed) {
            _events.tryEmit(SharedScannerUiEvent.TorchUnavailable)
        }
    }

    fun onOpenAppSettingsClick() {
        if (!platformServices.openAppSettings()) {
            _events.tryEmit(SharedScannerUiEvent.OpenSettingsUnavailable)
        }
    }

    fun onQrCodeScanned(content: String) {
        if (!_uiState.value.isScanning) return
        handleDetectedQr(content)
    }

    fun onImageScanResult(result: SharedImageScanResult) {
        if (_uiState.value.detectedQr != null) return
        when (result) {
            SharedImageScanResult.Cancelled -> Unit
            SharedImageScanResult.NoQrFound -> {
                errorReporter.log("Scanner: no QR found in selected image")
                _events.tryEmit(SharedScannerUiEvent.NoQrFoundInImage)
            }

            is SharedImageScanResult.Failed -> {
                errorReporter.log("Scanner: image scan failed: ${result.throwable.message ?: result.throwable::class.simpleName}")
                errorReporter.recordException(result.throwable)
                _events.tryEmit(SharedScannerUiEvent.ImageScanFailed)
            }

            is SharedImageScanResult.Decoded -> {
                errorReporter.log("Scanner: QR decoded from selected image")
                handleDetectedQr(result.content)
            }
        }
    }

    fun onSaveScannedQrClick() {
        val detectedQr = _uiState.value.detectedQr ?: return
        errorReporter.log("Scanner: manual save requested")
        scope.launch {
            val canSave = runCatching { canSaveQrUseCase() }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    errorReporter.recordException(error)
                }
                .getOrElse {
                    _events.emit(SharedScannerUiEvent.QrSaveFailed)
                    return@launch
                }

            if (!canSave) {
                errorReporter.log("Scanner: manual save blocked by history limit")
                _uiState.update { state ->
                    state.copy(
                        isSaveBlockedByHistoryLimit = true,
                        showHistoryLimitReachedPopup = true
                    )
                }
                return@launch
            }

            runCatching {
                saveQrUseCase(detectedQr)
            }.onSuccess {
                errorReporter.log("Scanner: manual save completed")
                clearScannedQr()
                refreshHistoryLimitState()
                _events.emit(SharedScannerUiEvent.QrSaved)
            }.onFailure { exception ->
                if (exception is CancellationException) throw exception
                errorReporter.log("Scanner: manual save failed")
                errorReporter.recordException(exception)
                _events.emit(SharedScannerUiEvent.QrSaveFailed)
            }
        }
    }

    fun clearScannedQr() {
        val nextRequestId = ++torchRequestSequence
        _uiState.update { state ->
            val nextMode = if (state.mode == Mode.PermissionDenied) Mode.PermissionDenied else Mode.Idle
            state.copy(mode = nextMode, isTorchEnabled = false, torchRequestId = nextRequestId, detectedQr = null)
        }
    }

    private fun handleDetectedQr(content: String) {
        val trimmedContent = content.trim()
        if (trimmedContent.isBlank()) {
            errorReporter.log("Scanner: blank QR ignored")
            return
        }
        if (_uiState.value.detectedQr != null) return
        errorReporter.log("Scanner: QR detected")
        val detectedQr = createScannedQrUseCase(trimmedContent)
        val nextRequestId = ++torchRequestSequence

        _uiState.update { state ->
            val nextMode = if (state.mode == Mode.PermissionDenied) Mode.PermissionDenied else Mode.Idle
            state.copy(
                mode = nextMode,
                isTorchEnabled = false,
                torchRequestId = nextRequestId,
                detectedQr = detectedQr
            )
        }

        scope.launch {
            val settings = runCatchingNonCancellation { observeAppSettingsUseCase().first() }
                .onFailure(errorReporter::recordException)
                .getOrNull()

            val vibrationEnabled = settings?.vibrationEnabled ?: _uiState.value.vibrationEnabled
            if (vibrationEnabled) {
                platformServices.vibrateShort()
            }

            val canSave = runCatchingNonCancellation { canSaveQrUseCase() }
                .onFailure(errorReporter::recordException)
                .getOrElse {
                    _events.emit(SharedScannerUiEvent.QrSaveFailed)
                    return@launch
                }

            if (!canSave) {
                errorReporter.log("Scanner: save blocked by history limit")
                _uiState.update { state ->
                    state.copy(
                        isSaveBlockedByHistoryLimit = true,
                        showHistoryLimitReachedPopup = true
                    )
                }
                return@launch
            }

            if (settings?.autoSaveScans == true) {
                errorReporter.log("Scanner: auto-save requested")
                runCatchingNonCancellation {
                    saveQrUseCase(detectedQr)
                }.onSuccess {
                    errorReporter.log("Scanner: auto-save completed")
                    refreshHistoryLimitState()
                    _events.emit(SharedScannerUiEvent.QrSaved)
                }.onFailure { exception ->
                    errorReporter.log("Scanner: auto-save failed")
                    errorReporter.recordException(exception)
                    _events.emit(SharedScannerUiEvent.QrSaveFailed)
                }
            } else {
                _uiState.update { state ->
                    state.copy(
                        isSaveBlockedByHistoryLimit = false,
                        showHistoryLimitReachedPopup = false
                    )
                }
            }
        }
    }

    private inline fun <T> runCatchingNonCancellation(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private fun syncPermissionStatus() {
        when (platformServices.cameraPermissionStatus()) {
            SharedCameraPermissionStatus.Granted -> onPermissionRestored()
            SharedCameraPermissionStatus.Denied -> onPermissionDenied()
            SharedCameraPermissionStatus.NotDetermined -> Unit
        }
    }

    private suspend fun refreshHistoryLimitState() {
        val status = runCatching { getHistoryLimitStatusUseCase() }
            .onFailure { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
            }
            .getOrNull() ?: return
        _uiState.update { state ->
            state.copy(
                isSaveBlockedByHistoryLimit = status.isLimitReached,
                showHistoryLimitReachedPopup = status.isLimitReached
            )
        }
    }
}
