package software.mazur.qrezzy.composeapp.feature.generator

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.components.qr.QrStyleContrast
import software.mazur.qrezzy.composeapp.feature.generator.mapper.maxLength
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorDraft
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedGeneratorUiEvent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrFieldError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrGenerationError
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInputField
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrPreviewState
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderResult
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.repository.QrRepository
import software.mazur.qrezzy.domain.qr.usecase.CreateGeneratedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.HistoryLimit
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.FakeTimeProvider
import software.mazur.qrezzy.test.createQr

@OptIn(ExperimentalCoroutinesApi::class)
class SharedGeneratorControllerTest {
    @Test
    fun `should update qr content when text input changes`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, " Hello QREZZY ")

        assertEquals("Hello QREZZY", controller.uiState.value.qrContent)
    }

    @Test
    fun `should not save blank qr`() = runTest {
        val qrRepository = FakeQrRepository()
        val controller = createController(qrRepository = qrRepository)

        controller.onFormEvent(SharedQrInputField.Text, "   ")
        controller.saveQrCode()
        runCurrent()

        assertTrue(qrRepository.savedItems.isEmpty())
    }

    @Test
    fun `should save valid qr with applied custom style and reset form`() = runTest {
        val qrRepository = FakeQrRepository()
        val controller = createController(qrRepository = qrRepository)

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        controller.onCustomizeQrClick()
        controller.onQrColorSelected(0xFF1A237E)
        controller.onBackgroundColorSelected(0xFFFFF8E1)
        controller.onPatternStyleSelected(QrPatternStyle.ROUNDED)
        controller.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        controller.onApplyQrStyleClick()
        runCurrent()

        controller.saveQrCode()
        runCurrent()

        assertEquals(1, qrRepository.savedItems.size)
        val saved = qrRepository.savedItems.first()
        assertEquals("Hello QREZZY", saved.content)
        assertEquals(QrType.TEXT, saved.type)
        assertEquals(QrSource.GENERATED, saved.source)
        assertEquals(0xFF1A237E, saved.style.qrColor)
        assertEquals(0xFFFFF8E1, saved.style.backgroundColor)
        assertEquals(QrPatternStyle.ROUNDED, saved.style.patternStyle)
        assertEquals(QrErrorCorrection.HIGH, saved.style.errorCorrection)
        assertEquals("", controller.uiState.value.qrContent)
    }

    @Test
    fun `should preserve entered values when switching qr input tabs`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, "Saved Text")
        controller.onQrInputSelected(SharedQrInput.Wifi())
        controller.onFormEvent(SharedQrInputField.WifiSsid, "OfficeNet")
        controller.onFormEvent(SharedQrInputField.WifiPassword, "Secret123")
        assertEquals("WIFI:T:WPA;S:OfficeNet;P:Secret123;H:false;;", controller.uiState.value.qrContent)

        controller.onQrInputSelected(SharedQrInput.Text())
        assertEquals("Saved Text", controller.uiState.value.qrContent)

        controller.onQrInputSelected(SharedQrInput.Wifi())
        assertEquals("WIFI:T:WPA;S:OfficeNet;P:Secret123;H:false;;", controller.uiState.value.qrContent)
    }

    @Test
    fun `should show history limit popup when limit is reached`() = runTest {
        val qrRepository = FakeQrRepository(
            initialItems = List(50) { index -> createQr(id = index.toLong()) }
        )
        val settingsRepository = FakeAppSettingsRepository(
            initialSettings = AppSettings(historyLimit = HistoryLimit.ITEMS_50)
        )
        val controller = createController(
            qrRepository = qrRepository,
            settingsRepository = settingsRepository
        )

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        controller.saveQrCode()
        runCurrent()

        assertTrue(controller.uiState.value.isSaveBlockedByHistoryLimit)
        assertTrue(controller.uiState.value.showHistoryLimitReachedPopup)
        assertTrue(qrRepository.savedItems.isEmpty())
    }

    @Test
    fun `should set max length field error when input exceeds max length`() = runTest {
        val controller = createController()
        val tooLong = "a".repeat(SharedQrInputField.Text.maxLength + 1)

        controller.onFormEvent(SharedQrInputField.Text, tooLong)

        assertEquals(
            SharedQrFieldError.MaxLength(SharedQrInputField.Text.maxLength),
            controller.uiState.value.fieldErrors[SharedQrInputField.Text]
        )
        assertFalse(controller.uiState.value.canSave)
    }

    @Test
    fun `should mark preview as generating immediately when content changes`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")

        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Generating)
        assertFalse(controller.uiState.value.canSave)

        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Ready)
        assertTrue(controller.uiState.value.canSave)
    }

    @Test
    fun `should set qrPreview to CannotEncode when renderer reports capacity exceeded`() = runTest {
        val renderer = FakeSharedQrRenderer(
            resultFor = { content, style ->
                if (style.errorCorrection == QrErrorCorrection.HIGH && content.length > 1273) {
                    SharedQrRenderResult.CannotEncode
                } else {
                    SharedQrRenderResult.Success(SharedQrRenderedImage())
                }
            }
        )
        val controller = createController(qrRenderer = renderer)
        val tooLongForHighCorrection = "https://example.com/" + "a".repeat(1500)

        controller.onCustomizeQrClick()
        controller.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        controller.onApplyQrStyleClick()
        controller.onFormEvent(SharedQrInputField.Url, tooLongForHighCorrection)
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertEquals(
            SharedQrPreviewState.Error(SharedQrGenerationError.CannotEncode),
            controller.uiState.value.qrPreview
        )
        assertFalse(controller.uiState.value.canSave)
    }

    @Test
    fun `should record exception and expose Unknown error when renderer fails unexpectedly`() = runTest {
        val errorReporter = RecordingErrorReporter()
        val renderer = FakeSharedQrRenderer(
            resultFor = { _, _ -> SharedQrRenderResult.Failed(IllegalStateException("Render boom")) }
        )
        val controller = createController(qrRenderer = renderer, errorReporter = errorReporter)

        controller.onFormEvent(SharedQrInputField.Text, "Hello")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertEquals(
            SharedQrPreviewState.Error(SharedQrGenerationError.Unknown),
            controller.uiState.value.qrPreview
        )
        assertEquals(1, errorReporter.exceptions.size)
        assertFalse(controller.uiState.value.canSave)
    }

    @Test
    fun `should mark qrPreview as generating immediately when style is applied`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()
        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Ready)

        controller.onCustomizeQrClick()
        controller.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        runCurrent()
        controller.onApplyQrStyleClick()

        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Generating)
        runCurrent()
        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Ready)
    }

    @Test
    fun `should not publish stale evaluation when content changes rapidly to blank`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Url, "https://example.com")
        controller.onFormEvent(SharedQrInputField.Url, "")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertEquals(SharedQrPreviewState.Idle, controller.uiState.value.qrPreview)
    }

    @Test
    fun `should generate edit preview immediately when customize dialog opens and stay idle when closed`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()
        assertEquals(SharedQrPreviewState.Idle, controller.uiState.value.editPreview)

        controller.onCustomizeQrClick()
        assertTrue(controller.uiState.value.editPreview is SharedQrPreviewState.Generating)

        runCurrent()
        assertTrue(controller.uiState.value.editPreview is SharedQrPreviewState.Ready)
    }

    @Test
    fun `should emit QrSaved when qr is saved`() = runTest {
        val controller = createController()
        val events = mutableListOf<SharedGeneratorUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        controller.saveQrCode()
        runCurrent()

        assertEquals(listOf<SharedGeneratorUiEvent>(SharedGeneratorUiEvent.QrSaved), events)
    }

    @Test
    fun `should emit QrSaveFailed when save fails`() = runTest {
        val errorReporter = RecordingErrorReporter()
        val controller = createController(
            qrRepository = FailingQrRepository(),
            errorReporter = errorReporter
        )
        val events = mutableListOf<SharedGeneratorUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        controller.saveQrCode()
        runCurrent()

        assertEquals(listOf<SharedGeneratorUiEvent>(SharedGeneratorUiEvent.QrSaveFailed), events)
        assertEquals(1, errorReporter.exceptions.size)
    }

    @Test
    fun `should preserve serialized draft across controller recreation`() = runTest {
        var persistedDraft = SharedGeneratorDraft.Empty
        val firstController = createController(
            initialDraft = persistedDraft,
            onDraftChanged = { persistedDraft = it }
        )

        firstController.onFormEvent(SharedQrInputField.Text, "Draft before tab switch")
        firstController.onQrInputSelected(SharedQrInput.Wifi())
        firstController.onFormEvent(SharedQrInputField.WifiSsid, "QrezzyWifi")
        firstController.onCustomizeQrClick()
        firstController.onPatternStyleSelected(QrPatternStyle.ROUNDED)
        firstController.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        firstController.onApplyQrStyleClick()

        val serialized = persistedDraft.serialize()
        val restoredDraft = SharedGeneratorDraft.deserialize(serialized)

        val recreatedController = createController(initialDraft = restoredDraft)
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertEquals(SharedQrInput.Wifi(ssid = "QrezzyWifi"), recreatedController.uiState.value.selectedQrInput)
        assertEquals(QrPatternStyle.ROUNDED, recreatedController.uiState.value.qrStyle.patternStyle)
        assertEquals(QrErrorCorrection.HIGH, recreatedController.uiState.value.qrStyle.errorCorrection)
        assertTrue(recreatedController.uiState.value.qrPreview is SharedQrPreviewState.Ready)

        recreatedController.onQrInputSelected(SharedQrInput.Text())
        assertEquals(SharedQrInput.Text(text = "Draft before tab switch"), recreatedController.uiState.value.selectedQrInput)
    }

    @Test
    fun `should clear persisted draft after successful save`() = runTest {
        var persistedDraft = SharedGeneratorDraft.Empty
        val controller = createController(
            initialDraft = persistedDraft,
            onDraftChanged = { persistedDraft = it }
        )

        controller.onFormEvent(SharedQrInputField.Text, "Temporary draft")
        assertEquals(
            SharedQrInput.Text(text = "Temporary draft"),
            persistedDraft.qrInputs.filterIsInstance<SharedQrInput.Text>().first()
        )

        controller.saveQrCode()
        runCurrent()

        assertEquals(SharedGeneratorDraft.Empty, persistedDraft)
    }

    @Test
    fun `should finish preview and re-enable save after quick undo within debounce window`() = runTest {
        val alphaImage = SharedQrRenderedImage(platformPayload = "Alpha")
        val renderer = FakeSharedQrRenderer(
            resultFor = { content, _ ->
                if (content == "Alpha") {
                    SharedQrRenderResult.Success(alphaImage)
                } else {
                    SharedQrRenderResult.Success(SharedQrRenderedImage(platformPayload = content))
                }
            }
        )
        val controller = createController(qrRenderer = renderer)

        controller.onFormEvent(SharedQrInputField.Text, "Alpha")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()
        assertEquals(SharedQrPreviewState.Ready(alphaImage), controller.uiState.value.qrPreview)
        assertTrue(controller.uiState.value.canSave)

        // Alpha -> Alphab -> Alpha within the 300 ms debounce window.
        controller.onFormEvent(SharedQrInputField.Text, "Alphab")
        advanceTimeBy(100L)
        assertTrue(controller.uiState.value.qrPreview is SharedQrPreviewState.Generating)
        assertFalse(controller.uiState.value.canSave)

        controller.onFormEvent(SharedQrInputField.Text, "Alpha")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        assertEquals(SharedQrPreviewState.Ready(alphaImage), controller.uiState.value.qrPreview)
        assertTrue(controller.uiState.value.canSave)
    }

    @Test
    fun `should cancel outdated preview render and publish only for current content and style`() = runTest {
        val firstRenderStarted = CompletableDeferred<Unit>()
        val firstRenderGate = CompletableDeferred<Unit>()
        var firstRenderCancelled = false
        val betaImage = SharedQrRenderedImage(platformPayload = "Beta")
        val styledBetaImage = SharedQrRenderedImage(platformPayload = "Beta-HIGH")
        val renderer = FakeSharedQrRenderer(
            resultFor = { content, style ->
                when {
                    content == "Alpha" -> {
                        firstRenderStarted.complete(Unit)
                        try {
                            firstRenderGate.await()
                        } finally {
                            firstRenderCancelled = true
                        }
                        SharedQrRenderResult.Success(SharedQrRenderedImage(platformPayload = "Alpha"))
                    }

                    style.errorCorrection == QrErrorCorrection.HIGH -> SharedQrRenderResult.Success(styledBetaImage)
                    else -> SharedQrRenderResult.Success(betaImage)
                }
            }
        )
        val controller = createController(qrRenderer = renderer)

        controller.onFormEvent(SharedQrInputField.Text, "Alpha")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()
        assertTrue(firstRenderStarted.isCompleted)

        controller.onFormEvent(SharedQrInputField.Text, "Beta")
        runCurrent()
        assertTrue(firstRenderCancelled)

        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()
        assertEquals(SharedQrPreviewState.Ready(betaImage), controller.uiState.value.qrPreview)

        controller.onCustomizeQrClick()
        controller.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        controller.onApplyQrStyleClick()
        runCurrent()
        assertEquals(SharedQrPreviewState.Ready(styledBetaImage), controller.uiState.value.qrPreview)
    }

    @Test
    fun `should reject low-contrast color pair until passing contrast pair is selected`() = runTest {
        val controller = createController()

        controller.onFormEvent(SharedQrInputField.Text, "Hello QREZZY")
        advanceTimeBy(DEBOUNCE_SETTLE_MS)
        runCurrent()

        controller.onCustomizeQrClick()
        controller.onQrColorSelected(0xFFFFEB3B)
        controller.onBackgroundColorSelected(0xFFFFFDE7)

        assertFalse(QrStyleContrast.hasSufficientContrast(0xFFFFEB3B, 0xFFFFFDE7))
        assertTrue(controller.uiState.value.qrStyleEditor.hasLowContrast)
        assertFalse(controller.uiState.value.qrStyleEditor.canApply)

        controller.onApplyQrStyleClick()
        assertTrue(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertEquals(QrStyle(), controller.uiState.value.qrStyle)

        controller.onQrColorSelected(0xFF1A237E)
        assertTrue(QrStyleContrast.hasSufficientContrast(0xFF1A237E, 0xFFFFFDE7))
        assertFalse(controller.uiState.value.qrStyleEditor.hasLowContrast)
        assertTrue(controller.uiState.value.qrStyleEditor.canApply)

        controller.onApplyQrStyleClick()
        runCurrent()
        assertFalse(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertEquals(0xFF1A237E, controller.uiState.value.qrStyle.qrColor)
        assertEquals(0xFFFFFDE7, controller.uiState.value.qrStyle.backgroundColor)
    }

    private fun TestScope.createController(
        qrRepository: QrRepository = FakeQrRepository(),
        settingsRepository: FakeAppSettingsRepository = FakeAppSettingsRepository(),
        qrRenderer: SharedQrRenderer = FakeSharedQrRenderer(),
        errorReporter: SharedErrorReporter = RecordingErrorReporter(),
        initialDraft: SharedGeneratorDraft = SharedGeneratorDraft.Empty,
        onDraftChanged: (SharedGeneratorDraft) -> Unit = {}
    ): SharedGeneratorController {
        val observeAppSettingsUseCase = ObserveAppSettingsUseCase(settingsRepository)
        val getHistoryLimitStatusUseCase = GetHistoryLimitStatusUseCase(
            qrRepository = qrRepository,
            observeAppSettingsUseCase = observeAppSettingsUseCase
        )
        return SharedGeneratorController(
            scope = backgroundScope,
            createGeneratedQrUseCase = CreateGeneratedQrUseCase(FakeTimeProvider()),
            saveQrUseCase = SaveQrUseCase(qrRepository),
            observeAppSettingsUseCase = observeAppSettingsUseCase,
            canSaveQrUseCase = CanSaveQrUseCase(getHistoryLimitStatusUseCase),
            getHistoryLimitStatusUseCase = getHistoryLimitStatusUseCase,
            qrRenderer = qrRenderer,
            errorReporter = errorReporter,
            initialDraft = initialDraft,
            onDraftChanged = onDraftChanged
        )
    }

    private class FakeSharedQrRenderer(
        private val resultFor: suspend (String, QrStyle) -> SharedQrRenderResult = { content, _ ->
            if (content.isBlank()) {
                SharedQrRenderResult.Blank
            } else {
                SharedQrRenderResult.Success(SharedQrRenderedImage())
            }
        }
    ) : SharedQrRenderer {
        override suspend fun render(content: String, style: QrStyle, sizePx: Int): SharedQrRenderedImage? =
            (renderResult(content = content, style = style, sizePx = sizePx) as? SharedQrRenderResult.Success)?.image

        override suspend fun renderResult(content: String, style: QrStyle, sizePx: Int): SharedQrRenderResult = resultFor(content, style)
    }

    private class FailingQrRepository : FakeQrRepository() {
        override suspend fun save(item: Qr): Long = error("Save failed")
    }

    private class RecordingErrorReporter : SharedErrorReporter {
        val logs = mutableListOf<String>()
        val exceptions = mutableListOf<Throwable>()

        override fun log(message: String) {
            logs += message
        }

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }
    }

    private companion object {
        const val DEBOUNCE_SETTLE_MS = 350L
    }
}
