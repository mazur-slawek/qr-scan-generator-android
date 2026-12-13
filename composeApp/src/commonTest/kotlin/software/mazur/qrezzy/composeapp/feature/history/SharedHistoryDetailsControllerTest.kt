package software.mazur.qrezzy.composeapp.feature.history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiEvent
import software.mazur.qrezzy.composeapp.platform.SharedQrActions
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase
import software.mazur.qrezzy.domain.qr.usecase.UpdateQrStyleUseCase
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

@OptIn(ExperimentalCoroutinesApi::class)
class SharedHistoryDetailsControllerTest {
    @Test
    fun `should load qr by id and render preview`() = runTest {
        val qr = createQr(id = 7L, content = "https://qrezzy.app")
        val renderer = FakeQrRenderer()
        val controller = createController(
            historyId = 7L,
            repository = FakeQrRepository(initialItems = listOf(qr)),
            renderer = renderer
        )

        controller.load()
        advanceUntilIdle()

        assertFalse(controller.uiState.value.isLoading)
        assertFalse(controller.uiState.value.isMissing)
        assertFalse(controller.uiState.value.hasReadError)
        assertEquals(qr, controller.uiState.value.qr)
        assertNotNull(controller.uiState.value.qrImage)
        assertEquals(listOf("https://qrezzy.app" to qr.style), renderer.requests)
    }

    @Test
    fun `should mark missing when id is invalid or record does not exist`() = runTest {
        val invalidController = createController(historyId = -1L)
        invalidController.load()
        advanceUntilIdle()
        assertTrue(invalidController.uiState.value.isMissing)
        assertFalse(invalidController.uiState.value.hasReadError)
        assertNull(invalidController.uiState.value.qr)

        val missingController = createController(historyId = 404L)
        missingController.load()
        advanceUntilIdle()
        assertTrue(missingController.uiState.value.isMissing)
        assertFalse(missingController.uiState.value.hasReadError)
    }

    @Test
    fun `should surface read error distinct from missing and recover on retry`() = runTest {
        var shouldFail = true
        val qr = createQr(id = 3L, content = "recovered")
        val repository = object : FakeQrRepository(initialItems = listOf(qr)) {
            override suspend fun getById(id: Long): Qr? {
                if (shouldFail) error("Database read failed")
                return super.getById(id)
            }
        }
        val controller = createController(historyId = 3L, repository = repository)

        controller.load()
        advanceUntilIdle()

        assertTrue(controller.uiState.value.hasReadError)
        assertFalse(controller.uiState.value.isMissing)

        shouldFail = false
        controller.onRetryLoad()
        advanceUntilIdle()

        assertFalse(controller.uiState.value.hasReadError)
        assertEquals(qr, controller.uiState.value.qr)
    }

    @Test
    fun `should optimistically toggle favorite and rollback on failure`() = runTest {
        val qr = createQr(id = 1L, isFavorite = false)
        val okRepo = FakeQrRepository(initialItems = listOf(qr))
        val okController = createController(historyId = 1L, repository = okRepo)
        okController.load()
        advanceUntilIdle()

        okController.onFavoriteClick()
        advanceUntilIdle()
        assertTrue(okController.uiState.value.qr!!.isFavorite)
        assertEquals(1L to true, okRepo.updatedFavorite)

        val failRepo = object : FakeQrRepository(initialItems = listOf(qr)) {
            override suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean) {
                error("Favorite failed")
            }
        }
        val failController = createController(historyId = 1L, repository = failRepo)
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { failController.events.collect { events += it } }
        failController.load()
        advanceUntilIdle()

        failController.onFavoriteClick()
        advanceUntilIdle()
        assertFalse(failController.uiState.value.qr!!.isFavorite)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.FavoriteUpdateFailed), events)
    }

    @Test
    fun `should customize style save and rollback on failure`() = runTest {
        val originalStyle = QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM)
        val qr = createQr(id = 1L, style = originalStyle)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val controller = createController(historyId = 1L, repository = repository)
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.DOTS)
        controller.onErrorCorrectionSelected(QrErrorCorrection.HIGH)
        advanceUntilIdle()
        controller.onSaveQrStyleClick()
        advanceUntilIdle()

        val expectedStyle = originalStyle.copy(patternStyle = QrPatternStyle.DOTS, errorCorrection = QrErrorCorrection.HIGH)
        assertEquals(expectedStyle, controller.uiState.value.qr!!.style)
        assertEquals(1L to expectedStyle, repository.updatedStyle)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.QrStyleSaved), events)

        // Failure path rolls back style and emits QrStyleSaveFailed.
        val failingRepo = object : FakeQrRepository(initialItems = listOf(qr)) {
            override suspend fun updateStyle(id: Long, style: QrStyle) {
                error("Style update failed")
            }
        }
        val failingController = createController(historyId = 1L, repository = failingRepo)
        val failEvents = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { failingController.events.collect { failEvents += it } }
        failingController.load()
        advanceUntilIdle()

        failingController.onCustomizeQrClick()
        failingController.onPatternStyleSelected(QrPatternStyle.ROUNDED)
        failingController.onSaveQrStyleClick()
        advanceUntilIdle()

        assertEquals(originalStyle, failingController.uiState.value.qr!!.style)
        assertFalse(failingController.uiState.value.qrStyleEditor.isDialogVisible)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.QrStyleSaveFailed), failEvents)
    }

    @Test
    fun `should wait for pending render before saving so style and images agree`() = runTest {
        val originalStyle = QrStyle(patternStyle = QrPatternStyle.SQUARE)
        val newStyle = originalStyle.copy(patternStyle = QrPatternStyle.DOTS)
        val qr = createQr(id = 1L, content = "https://qrezzy.app", style = originalStyle)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val pendingDotsRender = CompletableDeferred<SharedQrRenderedImage?>()
        val dotsImage = SharedQrRenderedImage(imageBitmap = null, platformPayload = newStyle)
        val renderer = FakeQrRenderer { _, style ->
            if (style == newStyle) pendingDotsRender.await() else SharedQrRenderedImage(platformPayload = style)
        }
        val actions = FakeQrActions()
        val controller = createController(
            historyId = 1L,
            repository = repository,
            renderer = renderer,
            actions = actions
        )
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.DOTS)
        runCurrent()
        controller.onSaveQrStyleClick()
        runCurrent()

        // Before the new-style render completes, stored style and all images still agree on originalStyle.
        assertNull(repository.updatedStyle)
        assertEquals(originalStyle, controller.uiState.value.qr!!.style)
        assertEquals(originalStyle, controller.uiState.value.qrImage?.platformPayload)
        controller.onShareQrCodeClick()
        controller.onDownloadQrCodeClick()
        runCurrent()
        assertEquals(listOf<Any?>(originalStyle), actions.sharedImages.map { it.platformPayload })
        assertEquals(listOf<Any?>(originalStyle), actions.savedImages.map { it.platformPayload })

        // Completing the render saves the exact draft style and updates displayed, shared, and downloaded images together.
        pendingDotsRender.complete(dotsImage)
        advanceUntilIdle()

        assertEquals(1L to newStyle, repository.updatedStyle)
        assertEquals(newStyle, controller.uiState.value.qr!!.style)
        assertEquals(dotsImage, controller.uiState.value.qrImage)
        assertFalse(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertTrue(SharedHistoryDetailsUiEvent.QrStyleSaved in events)

        controller.onShareQrCodeClick()
        controller.onDownloadQrCodeClick()
        advanceUntilIdle()
        assertEquals(dotsImage, actions.sharedImages.last())
        assertEquals(dotsImage, actions.savedImages.last())
    }

    @Test
    fun `should not save style when pending or draft render fails`() = runTest {
        val originalStyle = QrStyle(patternStyle = QrPatternStyle.SQUARE)
        val pendingStyle = originalStyle.copy(patternStyle = QrPatternStyle.DOTS)
        val failedStyle = originalStyle.copy(patternStyle = QrPatternStyle.ROUNDED)
        val qr = createQr(id = 1L, content = "https://qrezzy.app", style = originalStyle)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val pendingRender = CompletableDeferred<SharedQrRenderedImage?>()
        val renderer = FakeQrRenderer { _, style ->
            when (style) {
                pendingStyle -> pendingRender.await()
                failedStyle -> error("Render failed")
                else -> SharedQrRenderedImage(platformPayload = style)
            }
        }
        val actions = FakeQrActions()
        val controller = createController(
            historyId = 1L,
            repository = repository,
            renderer = renderer,
            actions = actions
        )
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()
        val originalImage = controller.uiState.value.qrImage!!

        // 1. Pending render fails with null result after Save is tapped.
        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.DOTS)
        runCurrent()
        controller.onSaveQrStyleClick()
        runCurrent()
        pendingRender.complete(null)
        advanceUntilIdle()

        assertNull(repository.updatedStyle)
        assertEquals(originalStyle, controller.uiState.value.qr!!.style)
        assertEquals(originalImage, controller.uiState.value.qrImage)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.QrStyleSaveFailed), events)

        // 2. Preview render already threw before Save is tapped.
        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.ROUNDED)
        advanceUntilIdle()
        controller.onSaveQrStyleClick()
        advanceUntilIdle()

        assertNull(repository.updatedStyle)
        assertEquals(originalStyle, controller.uiState.value.qr!!.style)
        assertEquals(originalImage, controller.uiState.value.qrImage)
        assertEquals(
            listOf<SharedHistoryDetailsUiEvent>(
                SharedHistoryDetailsUiEvent.QrStyleSaveFailed,
                SharedHistoryDetailsUiEvent.QrStyleSaveFailed
            ),
            events
        )

        controller.onShareQrCodeClick()
        controller.onDownloadQrCodeClick()
        advanceUntilIdle()
        assertEquals(listOf(originalImage), actions.sharedImages)
        assertEquals(listOf(originalImage), actions.savedImages)
    }

    @Test
    fun `should update qr and image when editor is dismissed during in-flight style persistence`() = runTest {
        val originalStyle = QrStyle(patternStyle = QrPatternStyle.SQUARE)
        val newStyle = originalStyle.copy(patternStyle = QrPatternStyle.DOTS)
        val qr = createQr(id = 1L, content = "https://qrezzy.app", style = originalStyle)
        val persistGate = CompletableDeferred<Unit>()
        val repository = object : FakeQrRepository(initialItems = listOf(qr)) {
            override suspend fun updateStyle(id: Long, style: QrStyle) {
                super.updateStyle(id, style)
                persistGate.await()
            }
        }
        val dotsImage = SharedQrRenderedImage(imageBitmap = null, platformPayload = newStyle)
        val renderer = FakeQrRenderer { _, style ->
            if (style == newStyle) dotsImage else SharedQrRenderedImage(platformPayload = style)
        }
        val actions = FakeQrActions()
        val controller = createController(
            historyId = 1L,
            repository = repository,
            renderer = renderer,
            actions = actions
        )
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.DOTS)
        advanceUntilIdle()

        // Persistence starts (and writes to repo) before the user dismisses the dialog.
        controller.onSaveQrStyleClick()
        runCurrent()
        assertEquals(1L to newStyle, repository.updatedStyle)

        controller.onDismissCustomizeQrDialog()
        runCurrent()
        assertFalse(controller.uiState.value.qrStyleEditor.isDialogVisible)

        // Completing persistence still updates screen state and shared/downloaded image even though dialog was dismissed.
        persistGate.complete(Unit)
        advanceUntilIdle()

        assertEquals(newStyle, controller.uiState.value.qr!!.style)
        assertEquals(dotsImage, controller.uiState.value.qrImage)
        assertEquals(newStyle, controller.uiState.value.qrStyleEditor.appliedStyle)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.QrStyleSaved), events)

        controller.onShareQrCodeClick()
        controller.onDownloadQrCodeClick()
        advanceUntilIdle()
        assertEquals(listOf(dotsImage), actions.sharedImages)
        assertEquals(listOf(dotsImage), actions.savedImages)
    }

    @Test
    fun `should apply completed save while preserving reopened editor and new draft`() = runTest {
        val originalStyle = QrStyle(patternStyle = QrPatternStyle.SQUARE)
        val firstStyle = originalStyle.copy(patternStyle = QrPatternStyle.DOTS)
        val secondStyle = originalStyle.copy(patternStyle = QrPatternStyle.ROUNDED)
        val qr = createQr(id = 1L, content = "https://qrezzy.app", style = originalStyle)
        val firstSaveGate = CompletableDeferred<Unit>()
        val repository = object : FakeQrRepository(initialItems = listOf(qr)) {
            override suspend fun updateStyle(id: Long, style: QrStyle) {
                super.updateStyle(id, style)
                if (style == firstStyle) {
                    firstSaveGate.await()
                }
            }
        }
        val firstImage = SharedQrRenderedImage(imageBitmap = null, platformPayload = firstStyle)
        val secondImage = SharedQrRenderedImage(imageBitmap = null, platformPayload = secondStyle)
        val renderer = FakeQrRenderer { _, style ->
            when (style) {
                firstStyle -> firstImage
                secondStyle -> secondImage
                else -> SharedQrRenderedImage(platformPayload = style)
            }
        }
        val controller = createController(
            historyId = 1L,
            repository = repository,
            renderer = renderer
        )
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        // Start first save (DOTS) and pause persistence.
        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.DOTS)
        advanceUntilIdle()
        controller.onSaveQrStyleClick()
        runCurrent()

        // Close and reopen editor, then select a different draft style (ROUNDED).
        controller.onDismissCustomizeQrDialog()
        controller.onCustomizeQrClick()
        controller.onPatternStyleSelected(QrPatternStyle.ROUNDED)
        advanceUntilIdle()

        assertTrue(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertEquals(secondStyle, controller.uiState.value.qrStyleEditor.draftStyle)
        assertEquals(secondImage, controller.uiState.value.editPreviewImage)

        // Complete the first save while the reopened editor is open with the second draft.
        firstSaveGate.complete(Unit)
        advanceUntilIdle()

        assertEquals(firstStyle, controller.uiState.value.qr!!.style)
        assertEquals(firstImage, controller.uiState.value.qrImage)
        assertEquals(firstStyle, controller.uiState.value.qrStyleEditor.appliedStyle)
        assertTrue(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertEquals(secondStyle, controller.uiState.value.qrStyleEditor.draftStyle)
        assertEquals(secondImage, controller.uiState.value.editPreviewImage)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.QrStyleSaved), events)
    }

    @Test
    fun `should keep existing low-contrast qr viewable and block saving low-contrast edits until passing pair is chosen`() = runTest {
        val storedLowContrastStyle = QrStyle(qrColor = 0xFFFFEB3B, backgroundColor = 0xFFFFFDE7)
        val qr = createQr(id = 4L, content = "https://qrezzy.app", style = storedLowContrastStyle)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val controller = createController(historyId = 4L, repository = repository)

        controller.load()
        advanceUntilIdle()

        // Stored low-contrast style stays viewable and untouched in repository.
        assertEquals(storedLowContrastStyle, controller.uiState.value.qr!!.style)
        assertEquals(storedLowContrastStyle, repository.getById(4L)!!.style)
        assertNull(repository.updatedStyle)

        controller.onCustomizeQrClick()
        advanceUntilIdle()
        assertTrue(controller.uiState.value.qrStyleEditor.isDialogVisible)
        assertTrue(controller.uiState.value.qrStyleEditor.hasLowContrast)
        assertFalse(controller.uiState.value.qrStyleEditor.canApply)

        controller.onSaveQrStyleClick()
        advanceUntilIdle()
        assertNull(repository.updatedStyle)
        assertTrue(controller.uiState.value.qrStyleEditor.isDialogVisible)

        // Switching to a passing pair re-enables save and persists.
        controller.onQrColorSelected(0xFF1A237E)
        advanceUntilIdle()
        assertTrue(controller.uiState.value.qrStyleEditor.canApply)

        controller.onSaveQrStyleClick()
        advanceUntilIdle()
        val expectedStyle = storedLowContrastStyle.copy(qrColor = 0xFF1A237E)
        assertEquals(4L to expectedStyle, repository.updatedStyle)
        assertEquals(expectedStyle, controller.uiState.value.qr!!.style)
        assertFalse(controller.uiState.value.qrStyleEditor.isDialogVisible)
    }

    @Test
    fun `should delete on confirm and emit OnBack while cancel preserves record`() = runTest {
        val qr = createQr(id = 9L)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val controller = createController(historyId = 9L, repository = repository)
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        controller.onDeleteQrCodeClick()
        assertTrue(controller.uiState.value.isDeleteConfirmationVisible)
        controller.onDeleteConfirmationDismiss()
        assertFalse(controller.uiState.value.isDeleteConfirmationVisible)
        assertTrue(repository.deletedIds.isEmpty())

        controller.onDeleteQrCodeClick()
        controller.onDeleteConfirmationConfirm()
        advanceUntilIdle()

        assertEquals(listOf(9L), repository.deletedIds)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.OnBack), events)
    }

    @Test
    fun `should share and save rendered qr image via platform actions`() = runTest {
        val qr = createQr(id = 1L, content = "Hello World QR")
        val actions = FakeQrActions()
        val controller = createController(
            historyId = 1L,
            repository = FakeQrRepository(initialItems = listOf(qr)),
            actions = actions
        )
        val events = mutableListOf<SharedHistoryDetailsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.events.collect { events += it } }

        controller.load()
        advanceUntilIdle()

        controller.onShareQrCodeClick()
        controller.onDownloadQrCodeClick()
        advanceUntilIdle()

        assertEquals(listOf("Hello_Worl"), actions.sharedFileNames)
        assertEquals(listOf("Hello_Worl"), actions.savedFileNames)
        assertEquals(listOf<SharedHistoryDetailsUiEvent>(SharedHistoryDetailsUiEvent.SaveSuccess), events)
    }

    private fun TestScope.createController(
        historyId: Long = 1L,
        repository: FakeQrRepository = FakeQrRepository(),
        renderer: FakeQrRenderer = FakeQrRenderer(),
        actions: FakeQrActions = FakeQrActions()
    ): SharedHistoryDetailsController = SharedHistoryDetailsController(
        historyId = historyId,
        getQrByIdUseCase = GetQrByIdUseCase(repository),
        deleteQrItemsUseCase = DeleteQrItemsUseCase(repository),
        toggleQrFavoriteUseCase = ToggleQrFavoriteUseCase(repository),
        updateQrStyleUseCase = UpdateQrStyleUseCase(repository),
        qrRenderer = renderer,
        qrActions = actions,
        scope = this
    )

    private class FakeQrRenderer(
        private val onRender: suspend (String, QrStyle) -> SharedQrRenderedImage? = { content, _ ->
            SharedQrRenderedImage(imageBitmap = null, platformPayload = content)
        }
    ) : SharedQrRenderer {
        val requests = mutableListOf<Pair<String, QrStyle>>()

        override suspend fun render(content: String, style: QrStyle, sizePx: Int): SharedQrRenderedImage? {
            requests += content to style
            return onRender(content, style)
        }
    }

    private class FakeQrActions(var saveResult: Boolean = true, var shareResult: Boolean = true) : SharedQrActions {
        val sharedFileNames = mutableListOf<String>()
        val savedFileNames = mutableListOf<String>()
        val sharedImages = mutableListOf<SharedQrRenderedImage>()
        val savedImages = mutableListOf<SharedQrRenderedImage>()

        override suspend fun shareQr(image: SharedQrRenderedImage, fileName: String): Boolean {
            sharedFileNames += fileName
            sharedImages += image
            return shareResult
        }

        override suspend fun saveQr(image: SharedQrRenderedImage, fileName: String): Boolean {
            savedFileNames += fileName
            savedImages += image
            return saveResult
        }
    }
}
