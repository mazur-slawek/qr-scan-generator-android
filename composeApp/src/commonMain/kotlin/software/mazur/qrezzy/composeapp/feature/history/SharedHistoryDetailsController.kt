@file:Suppress("LongParameterList", "TooManyFunctions")

package software.mazur.qrezzy.composeapp.feature.history

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.components.qr.SharedQrStyleEditorState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiEvent
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedQrActions
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase
import software.mazur.qrezzy.domain.qr.usecase.UpdateQrStyleUseCase

class SharedHistoryDetailsController(
    private val historyId: Long,
    private val getQrByIdUseCase: GetQrByIdUseCase,
    private val deleteQrItemsUseCase: DeleteQrItemsUseCase,
    private val toggleQrFavoriteUseCase: ToggleQrFavoriteUseCase,
    private val updateQrStyleUseCase: UpdateQrStyleUseCase,
    private val qrRenderer: SharedQrRenderer,
    private val qrActions: SharedQrActions,
    private val scope: CoroutineScope,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    private val _uiState = MutableStateFlow(SharedHistoryDetailsUiState())
    val uiState: StateFlow<SharedHistoryDetailsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SharedHistoryDetailsUiEvent>()
    val events: SharedFlow<SharedHistoryDetailsUiEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null
    private var saveJob: Job? = null
    private var isPersistingStyle = false
    private var editorSessionId = 0L
    private var pendingPreview: PendingPreview? = null
    private var renderedPreview: RenderedPreview? = null

    fun load() {
        loadJob?.cancel()
        saveJob?.cancel()
        saveJob = null
        isPersistingStyle = false
        editorSessionId++
        pendingPreview?.deferred?.cancel()
        pendingPreview = null
        renderedPreview = null
        loadJob = scope.launch {
            loadQr()
        }
    }

    fun onRetryLoad() {
        load()
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun loadQr() {
        errorReporter.log("SharedHistoryDetails: load QR requested")
        _uiState.update {
            it.copy(
                isLoading = true,
                isMissing = false,
                hasReadError = false
            )
        }

        if (historyId <= 0L) {
            _uiState.update { it.copy(qr = null, qrImage = null, isLoading = false, isMissing = true) }
            return
        }

        val qr = try {
            getQrByIdUseCase(historyId)
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
            _uiState.update { it.copy(qr = null, qrImage = null, isLoading = false, hasReadError = true) }
            return
        }

        if (qr == null) {
            errorReporter.log("SharedHistoryDetails: QR not found")
            _uiState.update { it.copy(qr = null, qrImage = null, isLoading = false, isMissing = true) }
            return
        }

        _uiState.update {
            it.copy(
                qr = qr,
                isLoading = true,
                isMissing = false,
                hasReadError = false,
                qrStyleEditor = SharedQrStyleEditorState(appliedStyle = qr.style, draftStyle = qr.style)
            )
        }

        val rendered = renderSafely(content = qr.content, style = qr.style)
        renderedPreview = rendered?.let { image ->
            RenderedPreview(content = qr.content, style = qr.style, image = image)
        }
        _uiState.update { it.copy(qrImage = rendered, isLoading = false) }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onShareQrCodeClick() {
        val shareData = getShareData() ?: return

        scope.launch {
            try {
                val shared = qrActions.shareQr(image = shareData.image, fileName = shareData.fileName)
                if (!shared) {
                    _events.emit(SharedHistoryDetailsUiEvent.ShareError)
                }
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                _events.emit(SharedHistoryDetailsUiEvent.ShareError)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onDownloadQrCodeClick() {
        val shareData = getShareData() ?: return

        scope.launch {
            try {
                val saved = qrActions.saveQr(image = shareData.image, fileName = shareData.fileName)
                _events.emit(
                    if (saved) SharedHistoryDetailsUiEvent.SaveSuccess else SharedHistoryDetailsUiEvent.SaveError
                )
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                _events.emit(SharedHistoryDetailsUiEvent.SaveError)
            }
        }
    }

    fun onDeleteQrCodeClick() {
        _uiState.update { it.copy(isDeleteConfirmationVisible = true) }
    }

    fun onDeleteConfirmationDismiss() {
        _uiState.update { it.copy(isDeleteConfirmationVisible = false) }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onDeleteConfirmationConfirm() {
        errorReporter.log("SharedHistoryDetails: delete QR confirmed")
        scope.launch {
            try {
                deleteQrItemsUseCase(ids = listOf(historyId))
                _uiState.update { it.copy(isDeleteConfirmationVisible = false) }
                _events.emit(SharedHistoryDetailsUiEvent.OnBack)
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                _uiState.update { it.copy(isDeleteConfirmationVisible = false) }
                _events.emit(SharedHistoryDetailsUiEvent.DeleteFailed)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onFavoriteClick() {
        val currentQr = _uiState.value.qr ?: return
        val updatedQr = currentQr.copy(isFavorite = !currentQr.isFavorite)

        _uiState.update { state -> state.copy(qr = updatedQr) }

        scope.launch {
            try {
                toggleQrFavoriteUseCase(id = updatedQr.id, isFavorite = updatedQr.isFavorite)
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                _uiState.update { state -> state.copy(qr = currentQr) }
                _events.emit(SharedHistoryDetailsUiEvent.FavoriteUpdateFailed)
            }
        }
    }

    fun onCustomizeQrClick() {
        val qr = _uiState.value.qr ?: return
        editorSessionId++
        val currentImage = _uiState.value.qrImage
        if (currentImage != null) {
            renderedPreview = RenderedPreview(content = qr.content, style = qr.style, image = currentImage)
        }
        _uiState.update { state ->
            state.copy(qrStyleEditor = state.qrStyleEditor.open(), editPreviewImage = state.qrImage)
        }
        generateEditPreview(content = qr.content)
    }

    fun onDismissCustomizeQrDialog() {
        if (!isPersistingStyle) {
            saveJob?.cancel()
            saveJob = null
        }
        pendingPreview?.deferred?.cancel()
        pendingPreview = null
        _uiState.update { state ->
            state.copy(qrStyleEditor = state.qrStyleEditor.dismiss(), editPreviewImage = null)
        }
    }

    fun onQrColorSelected(color: Long) {
        updateQrStyleEditor { it.updateQrColor(color) }
    }

    fun onBackgroundColorSelected(color: Long) {
        updateQrStyleEditor { it.updateBackgroundColor(color) }
    }

    fun onPatternStyleSelected(patternStyle: QrPatternStyle) {
        updateQrStyleEditor { it.updatePatternStyle(patternStyle) }
    }

    fun onErrorCorrectionSelected(errorCorrection: QrErrorCorrection) {
        updateQrStyleEditor { it.updateErrorCorrection(errorCorrection) }
    }

    fun onResetQrStyleClick() {
        updateQrStyleEditor { it.resetDraft() }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onSaveQrStyleClick() {
        if (isPersistingStyle) return
        val currentState = _uiState.value
        if (!currentState.qrStyleEditor.canApply) return
        val currentQr = currentState.qr ?: return
        val saveEditorSessionId = editorSessionId
        val newStyle = currentState.qrStyleEditor.draftStyle
        val cachedImage = renderedPreview
            ?.takeIf { it.content == currentQr.content && it.style == newStyle }
            ?.image
        val matchingPending = pendingPreview
            ?.takeIf { it.content == currentQr.content && it.style == newStyle }
        if (matchingPending == null) {
            pendingPreview?.deferred?.cancel()
            pendingPreview = null
        }

        saveJob?.cancel()
        saveJob = scope.launch {
            val renderedImage = when {
                cachedImage != null -> cachedImage
                matchingPending != null -> matchingPending.deferred.await()
                else -> renderSafely(content = currentQr.content, style = newStyle)
            }

            if (renderedImage == null) {
                dismissEditorWithSaveFailure(saveEditorSessionId)
                return@launch
            }

            isPersistingStyle = true
            try {
                updateQrStyleUseCase(id = currentQr.id, style = newStyle)
                val isSameEditorSession = editorSessionId == saveEditorSessionId
                if (isSameEditorSession || !_uiState.value.qrStyleEditor.isDialogVisible) {
                    renderedPreview = RenderedPreview(
                        content = currentQr.content,
                        style = newStyle,
                        image = renderedImage
                    )
                }
                _uiState.update { state ->
                    val latestQr = state.qr ?: currentQr
                    val preserveReopenedEditor = !isSameEditorSession && state.qrStyleEditor.isDialogVisible
                    state.copy(
                        qr = latestQr.copy(style = newStyle),
                        qrImage = renderedImage,
                        editPreviewImage = if (preserveReopenedEditor) state.editPreviewImage else null,
                        qrStyleEditor = state.qrStyleEditor.copy(
                            appliedStyle = newStyle,
                            draftStyle = if (preserveReopenedEditor) state.qrStyleEditor.draftStyle else newStyle,
                            isDialogVisible = preserveReopenedEditor
                        )
                    )
                }
                _events.emit(SharedHistoryDetailsUiEvent.QrStyleSaved)
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                dismissEditorWithSaveFailure(saveEditorSessionId)
            } finally {
                isPersistingStyle = false
            }
        }
    }

    private suspend fun dismissEditorWithSaveFailure(saveEditorSessionId: Long) {
        if (editorSessionId == saveEditorSessionId) {
            _uiState.update { state ->
                state.copy(
                    editPreviewImage = null,
                    qrStyleEditor = state.qrStyleEditor.dismiss()
                )
            }
        }
        _events.emit(SharedHistoryDetailsUiEvent.QrStyleSaveFailed)
    }

    private fun updateQrStyleEditor(update: (SharedQrStyleEditorState) -> SharedQrStyleEditorState) {
        val qr = _uiState.value.qr ?: return
        if (!isPersistingStyle) {
            saveJob?.cancel()
            saveJob = null
        }
        _uiState.update { state -> state.copy(qrStyleEditor = update(state.qrStyleEditor)) }
        generateEditPreview(content = qr.content)
    }

    private fun generateEditPreview(content: String) {
        val draftStyle = _uiState.value.qrStyleEditor.draftStyle
        pendingPreview?.deferred?.cancel()
        val deferred = scope.async {
            renderSafely(content = content, style = draftStyle)
        }
        val pending = PendingPreview(content = content, style = draftStyle, deferred = deferred)
        pendingPreview = pending
        scope.launch {
            val rendered = deferred.await()
            if (pendingPreview === pending) {
                pendingPreview = null
            }
            if (rendered != null) {
                renderedPreview = RenderedPreview(content = content, style = draftStyle, image = rendered)
            } else if (renderedPreview?.content == content && renderedPreview?.style == draftStyle) {
                renderedPreview = null
            }
            _uiState.update { state ->
                if (state.qrStyleEditor.isDialogVisible && state.qrStyleEditor.draftStyle == draftStyle) {
                    state.copy(editPreviewImage = rendered)
                } else {
                    state
                }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun renderSafely(content: String, style: QrStyle): SharedQrRenderedImage? = try {
        qrRenderer.render(content = content, style = style)
    } catch (cancellationException: CancellationException) {
        throw cancellationException
    } catch (error: Throwable) {
        errorReporter.recordException(error)
        null
    }

    private fun getShareData(): ShareData? {
        val state = _uiState.value
        val qr = state.qr ?: return null
        val image = state.qrImage ?: return null
        return ShareData(fileName = qr.content.toQrFileName(), image = image)
    }

    private fun String.toQrFileName(): String = trim()
        .take(QR_SHARE_TITLE_MAX_LENGTH)
        .replace(Regex("\\s+"), "_")
        .ifBlank { DEFAULT_FILE_NAME }

    private data class ShareData(val fileName: String, val image: SharedQrRenderedImage)

    private data class RenderedPreview(val content: String, val style: QrStyle, val image: SharedQrRenderedImage)

    private data class PendingPreview(val content: String, val style: QrStyle, val deferred: Deferred<SharedQrRenderedImage?>)

    private companion object {
        const val QR_SHARE_TITLE_MAX_LENGTH = 10
        const val DEFAULT_FILE_NAME = "qrezzy_qr_code"
    }
}
