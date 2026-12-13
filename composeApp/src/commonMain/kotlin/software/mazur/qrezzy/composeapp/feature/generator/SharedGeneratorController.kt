package software.mazur.qrezzy.composeapp.feature.generator

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.components.qr.SharedQrStyleEditorState
import software.mazur.qrezzy.composeapp.feature.generator.mapper.maxLength
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrContent
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrType
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorDraft
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorUiEvent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorUiState
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrFieldError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrGenerationError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInputField
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrPreviewState
import software.mazur.qrezzy.composeapp.feature.generator.model.defaultGeneratorQrInputs
import software.mazur.qrezzy.composeapp.feature.generator.model.isSameTypeAs
import software.mazur.qrezzy.composeapp.feature.generator.model.toDraft
import software.mazur.qrezzy.composeapp.feature.generator.model.toPendingState
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderResult
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.usecase.CreateGeneratedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase

@Suppress("LongParameterList", "TooManyFunctions")
class SharedGeneratorController(
    private val scope: CoroutineScope,
    private val createGeneratedQrUseCase: CreateGeneratedQrUseCase,
    private val saveQrUseCase: SaveQrUseCase,
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    private val canSaveQrUseCase: CanSaveQrUseCase,
    private val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    private val qrRenderer: SharedQrRenderer,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter,
    initialDraft: SharedGeneratorDraft = SharedGeneratorDraft.Empty,
    private val onDraftChanged: (SharedGeneratorDraft) -> Unit = {}
) {
    private val _uiState = MutableStateFlow(createInitialState(initialDraft))
    val uiState: StateFlow<SharedGeneratorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SharedGeneratorUiEvent>()
    val events: SharedFlow<SharedGeneratorUiEvent> = _events.asSharedFlow()

    init {
        observeHistoryLimit()
        observeQrPreview()
        observeEditPreview()
    }

    private fun observeHistoryLimit() {
        observeAppSettingsUseCase()
            .onEach { refreshHistoryLimitState() }
            .catch { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
            }
            .launchIn(scope)
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeQrPreview() {
        val debouncedContent = uiState
            .map { it.qrContent }
            .distinctUntilChanged()
            .debounce(QR_CONTENT_DEBOUNCE_MS)
        val style = uiState.map { it.qrStyle }.distinctUntilChanged()

        combine(debouncedContent, style) { content, qrStyle -> content to qrStyle }
            .distinctUntilChanged()
            .mapLatest { (content, qrStyle) -> renderPreview(content = content, style = qrStyle) }
            .onEach { preview -> updateUiState { it.copy(qrPreview = preview) } }
            .launchIn(scope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeEditPreview() {
        uiState
            .filter { it.qrStyleEditor.isDialogVisible }
            .map { it.qrContent to it.qrStyleEditor.draftStyle }
            .distinctUntilChanged()
            .mapLatest { (content, style) -> renderPreview(content = content, style = style) }
            .onEach { preview -> updateUiState { it.copy(editPreview = preview) } }
            .launchIn(scope)
    }

    private suspend fun renderPreview(content: String, style: QrStyle): SharedQrPreviewState {
        if (content.isBlank()) return SharedQrPreviewState.Idle

        return when (val result = qrRenderer.renderResult(content = content, style = style)) {
            SharedQrRenderResult.Blank -> SharedQrPreviewState.Idle
            is SharedQrRenderResult.Success -> SharedQrPreviewState.Ready(result.image)
            SharedQrRenderResult.CannotEncode -> SharedQrPreviewState.Error(SharedQrGenerationError.CannotEncode)
            is SharedQrRenderResult.Failed -> {
                errorReporter.recordException(result.throwable)
                SharedQrPreviewState.Error(SharedQrGenerationError.Unknown)
            }
        }
    }

    fun onFormEvent(field: SharedQrInputField, value: String) {
        val fieldErrors = updateFieldError(field = field, value = value)

        when (field) {
            SharedQrInputField.Text -> updateSelectedQrInput(
                qrInput = SharedQrInput.Text(text = value),
                fieldErrors = fieldErrors
            )

            SharedQrInputField.Url -> updateSelectedQrInput(
                qrInput = SharedQrInput.Url(url = value),
                fieldErrors = fieldErrors
            )

            SharedQrInputField.Phone -> updateSelectedQrInput(
                qrInput = SharedQrInput.Phone(phoneNumber = value),
                fieldErrors = fieldErrors
            )

            SharedQrInputField.EmailAddress,
            SharedQrInputField.EmailSubject,
            SharedQrInputField.EmailBody -> updateEmailInput(field = field, value = value, fieldErrors = fieldErrors)

            SharedQrInputField.WifiSsid,
            SharedQrInputField.WifiPassword -> updateWifiInput(field = field, value = value, fieldErrors = fieldErrors)

            SharedQrInputField.ContactFirstName,
            SharedQrInputField.ContactLastName,
            SharedQrInputField.ContactPhone,
            SharedQrInputField.ContactEmail,
            SharedQrInputField.ContactCompany -> updateContactInput(field = field, value = value, fieldErrors = fieldErrors)

            SharedQrInputField.SmsPhone,
            SharedQrInputField.SmsMessage -> updateSmsInput(field = field, value = value, fieldErrors = fieldErrors)

            SharedQrInputField.GeoLatitude,
            SharedQrInputField.GeoLongitude -> updateGeoLocationInput(field = field, value = value, fieldErrors = fieldErrors)
        }
    }

    fun onQrInputSelected(qrInput: SharedQrInput) {
        val existingInput = uiState.value.qrInputs.firstOrNull { input -> input.isSameTypeAs(qrInput) } ?: qrInput
        updateSelectedQrInput(qrInput = existingInput)
    }

    fun onCustomizeQrClick() {
        updateQrStyleEditor { editor -> editor.open() }
    }

    fun onDismissCustomizeQrDialog() {
        updateQrStyleEditor { editor -> editor.dismiss() }
    }

    fun onQrColorSelected(color: Long) {
        updateQrStyleEditor { editor -> editor.updateQrColor(color) }
    }

    fun onBackgroundColorSelected(color: Long) {
        updateQrStyleEditor { editor -> editor.updateBackgroundColor(color) }
    }

    fun onPatternStyleSelected(patternStyle: QrPatternStyle) {
        updateQrStyleEditor { editor -> editor.updatePatternStyle(patternStyle) }
    }

    fun onErrorCorrectionSelected(errorCorrection: QrErrorCorrection) {
        updateQrStyleEditor { editor -> editor.updateErrorCorrection(errorCorrection) }
    }

    fun onResetQrStyleClick() {
        updateQrStyleEditor { editor -> editor.resetDraft() }
    }

    fun onApplyQrStyleClick() {
        updateQrStyleEditor { editor -> editor.applyDraft() }
    }

    fun onScreenOpened() {
        scope.launch {
            refreshHistoryLimitState()
        }
    }

    fun saveQrCode() {
        val selectedQrInput = uiState.value.selectedQrInput
        val qrContent = uiState.value.qrContent

        if (qrContent.isBlank()) return

        errorReporter.log("Generator: save QR requested")

        scope.launch {
            val canSave = runCatching { canSaveQrUseCase() }
                .onFailure { error ->
                    if (error is CancellationException) throw error
                    errorReporter.recordException(error)
                }
                .getOrElse {
                    _events.emit(SharedGeneratorUiEvent.QrSaveFailed)
                    return@launch
                }

            if (!canSave) {
                errorReporter.log("Generator: save blocked by history limit")
                updateUiState { it.copy(isSaveBlockedByHistoryLimit = true, showHistoryLimitReachedPopup = true) }
                return@launch
            }

            val qr = createGeneratedQrUseCase(
                type = selectedQrInput.toQrType(),
                content = qrContent,
                style = uiState.value.qrStyle
            )

            runCatching {
                saveQrUseCase(qr)
            }.onSuccess {
                errorReporter.log("Generator: QR saved successfully")
                resetForm()
                _events.emit(SharedGeneratorUiEvent.QrSaved)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                errorReporter.log("Generator: QR save failed")
                errorReporter.recordException(error)
                _events.emit(SharedGeneratorUiEvent.QrSaveFailed)
            }
        }
    }

    private fun updateEmailInput(field: SharedQrInputField, value: String, fieldErrors: Map<SharedQrInputField, SharedQrFieldError>) {
        val currentInput = uiState.value.selectedQrInput as? SharedQrInput.Email ?: SharedQrInput.Email()
        val updatedInput = when (field) {
            SharedQrInputField.EmailAddress -> currentInput.copy(email = value)
            SharedQrInputField.EmailSubject -> currentInput.copy(subject = value)
            SharedQrInputField.EmailBody -> currentInput.copy(body = value)
            else -> currentInput
        }
        updateSelectedQrInput(qrInput = updatedInput, fieldErrors = fieldErrors)
    }

    private fun updateWifiInput(field: SharedQrInputField, value: String, fieldErrors: Map<SharedQrInputField, SharedQrFieldError>) {
        val currentInput = uiState.value.selectedQrInput as? SharedQrInput.Wifi ?: SharedQrInput.Wifi()
        val updatedInput = when (field) {
            SharedQrInputField.WifiSsid -> currentInput.copy(ssid = value)
            SharedQrInputField.WifiPassword -> currentInput.copy(password = value)
            else -> currentInput
        }
        updateSelectedQrInput(qrInput = updatedInput, fieldErrors = fieldErrors)
    }

    private fun updateContactInput(field: SharedQrInputField, value: String, fieldErrors: Map<SharedQrInputField, SharedQrFieldError>) {
        val currentInput = uiState.value.selectedQrInput as? SharedQrInput.Contact ?: SharedQrInput.Contact()
        val updatedInput = when (field) {
            SharedQrInputField.ContactFirstName -> currentInput.copy(firstName = value)
            SharedQrInputField.ContactLastName -> currentInput.copy(lastName = value)
            SharedQrInputField.ContactPhone -> currentInput.copy(phone = value)
            SharedQrInputField.ContactEmail -> currentInput.copy(email = value)
            SharedQrInputField.ContactCompany -> currentInput.copy(company = value)
            else -> currentInput
        }
        updateSelectedQrInput(qrInput = updatedInput, fieldErrors = fieldErrors)
    }

    private fun updateSmsInput(field: SharedQrInputField, value: String, fieldErrors: Map<SharedQrInputField, SharedQrFieldError>) {
        val currentInput = uiState.value.selectedQrInput as? SharedQrInput.Sms ?: SharedQrInput.Sms()
        val updatedInput = when (field) {
            SharedQrInputField.SmsPhone -> currentInput.copy(phoneNumber = value)
            SharedQrInputField.SmsMessage -> currentInput.copy(message = value)
            else -> currentInput
        }
        updateSelectedQrInput(qrInput = updatedInput, fieldErrors = fieldErrors)
    }

    private fun updateGeoLocationInput(field: SharedQrInputField, value: String, fieldErrors: Map<SharedQrInputField, SharedQrFieldError>) {
        val currentInput = uiState.value.selectedQrInput as? SharedQrInput.GeoLocation ?: SharedQrInput.GeoLocation()
        val updatedInput = when (field) {
            SharedQrInputField.GeoLatitude -> currentInput.copy(latitude = value)
            SharedQrInputField.GeoLongitude -> currentInput.copy(longitude = value)
            else -> currentInput
        }
        updateSelectedQrInput(qrInput = updatedInput, fieldErrors = fieldErrors)
    }

    private fun updateQrStyleEditor(update: (SharedQrStyleEditorState) -> SharedQrStyleEditorState) {
        updateUiState { state -> state.copy(qrStyleEditor = update(state.qrStyleEditor)) }
    }

    private suspend fun resetForm() {
        val status = runCatching { getHistoryLimitStatusUseCase() }
            .onFailure { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
            }
            .getOrNull()
        updateUiState {
            createInitialState().copy(
                isSaveBlockedByHistoryLimit = status?.isLimitReached ?: false,
                showHistoryLimitReachedPopup = status?.isLimitReached ?: false
            )
        }
    }

    private fun createInitialState(draft: SharedGeneratorDraft = SharedGeneratorDraft.Empty): SharedGeneratorUiState {
        val inputs = draft.qrInputs.ifEmpty { defaultGeneratorQrInputs() }
        val initialQrInput = inputs.firstOrNull { it.toQrType() == draft.selectedQrType } ?: inputs.first()
        val content = initialQrInput.toQrContent()
        return SharedGeneratorUiState(
            selectedQrInput = initialQrInput,
            qrContent = content,
            qrInputs = inputs,
            fieldErrors = validateAllInputs(inputs),
            qrStyleEditor = SharedQrStyleEditorState(
                appliedStyle = draft.qrStyle,
                draftStyle = draft.qrStyle
            ),
            qrPreview = if (content.isNotBlank()) SharedQrPreviewState.Generating(null) else SharedQrPreviewState.Idle
        )
    }

    private fun validateAllInputs(inputs: List<SharedQrInput>): Map<SharedQrInputField, SharedQrFieldError> = buildMap {
        inputs.flatMap(::fieldValuesFor).forEach { (field, value) ->
            validateField(field, value)?.let { put(field, it) }
        }
    }

    private fun fieldValuesFor(input: SharedQrInput): List<Pair<SharedQrInputField, String>> = when (input) {
        is SharedQrInput.Text -> listOf(SharedQrInputField.Text to input.text)
        is SharedQrInput.Url -> listOf(SharedQrInputField.Url to input.url)
        is SharedQrInput.Phone -> listOf(SharedQrInputField.Phone to input.phoneNumber)
        is SharedQrInput.Wifi -> listOf(
            SharedQrInputField.WifiSsid to input.ssid,
            SharedQrInputField.WifiPassword to input.password
        )

        is SharedQrInput.Email -> listOf(
            SharedQrInputField.EmailAddress to input.email,
            SharedQrInputField.EmailSubject to input.subject,
            SharedQrInputField.EmailBody to input.body
        )

        is SharedQrInput.Contact -> listOf(
            SharedQrInputField.ContactFirstName to input.firstName,
            SharedQrInputField.ContactLastName to input.lastName,
            SharedQrInputField.ContactPhone to input.phone,
            SharedQrInputField.ContactEmail to input.email,
            SharedQrInputField.ContactCompany to input.company
        )

        is SharedQrInput.Sms -> listOf(
            SharedQrInputField.SmsPhone to input.phoneNumber,
            SharedQrInputField.SmsMessage to input.message
        )

        is SharedQrInput.GeoLocation -> listOf(
            SharedQrInputField.GeoLatitude to input.latitude,
            SharedQrInputField.GeoLongitude to input.longitude
        )
    }

    private fun validateField(field: SharedQrInputField, value: String): SharedQrFieldError? = when {
        value.length > field.maxLength -> SharedQrFieldError.MaxLength(field.maxLength)
        else -> null
    }

    private fun updateFieldError(field: SharedQrInputField, value: String): Map<SharedQrInputField, SharedQrFieldError> {
        val error = validateField(field = field, value = value)
        return if (error == null) uiState.value.fieldErrors - field else uiState.value.fieldErrors + (field to error)
    }

    private fun updateSelectedQrInput(
        qrInput: SharedQrInput,
        fieldErrors: Map<SharedQrInputField, SharedQrFieldError> = uiState.value.fieldErrors
    ) {
        updateUiState { state ->
            state.copy(
                selectedQrInput = qrInput,
                qrContent = qrInput.toQrContent(),
                fieldErrors = fieldErrors,
                qrInputs = state.qrInputs.map { currentInput ->
                    if (currentInput.isSameTypeAs(qrInput)) qrInput else currentInput
                }
            )
        }
    }

    private suspend fun refreshHistoryLimitState() {
        val status = runCatching { getHistoryLimitStatusUseCase() }
            .onFailure { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
            }
            .getOrNull() ?: return
        updateUiState {
            it.copy(
                isSaveBlockedByHistoryLimit = status.isLimitReached,
                showHistoryLimitReachedPopup = status.isLimitReached
            )
        }
    }

    private fun updateUiState(transform: (SharedGeneratorUiState) -> SharedGeneratorUiState) {
        var previousDraft: SharedGeneratorDraft? = null
        var nextDraft: SharedGeneratorDraft? = null
        _uiState.update { state ->
            previousDraft = state.toDraft()
            val next = transform(state)
            val qrPreview = if (next.qrContent != state.qrContent || next.qrStyle != state.qrStyle) {
                next.qrPreview.toPendingState(next.qrContent)
            } else {
                next.qrPreview
            }

            val dialogJustOpened = next.qrStyleEditor.isDialogVisible && !state.qrStyleEditor.isDialogVisible
            val draftChanged = next.qrContent != state.qrContent || next.qrStyleEditor.draftStyle != state.qrStyleEditor.draftStyle
            val editPreview = if (next.qrStyleEditor.isDialogVisible && (dialogJustOpened || draftChanged)) {
                next.editPreview.toPendingState(next.qrContent)
            } else {
                next.editPreview
            }
            val updated = next.copy(qrPreview = qrPreview, editPreview = editPreview)
            nextDraft = updated.toDraft()
            updated
        }
        val latestDraft = nextDraft
        if (latestDraft != null && latestDraft != previousDraft) {
            onDraftChanged(latestDraft)
        }
    }

    private companion object {
        const val QR_CONTENT_DEBOUNCE_MS = 300L
    }
}
