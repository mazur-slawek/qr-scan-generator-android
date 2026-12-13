package software.mazur.qrezzy.composeapp.feature.history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

@OptIn(ExperimentalCoroutinesApi::class)
class SharedHistoryListControllerTest {
    @Test
    fun `should filter items by scanned and generated tabs`() = runTest {
        val scannedQr = createQr(id = 1L, source = QrSource.SCANNED, content = "scanned")
        val generatedQr = createQr(id = 2L, source = QrSource.GENERATED, content = "generated")
        val controller = createController(
            repository = FakeQrRepository(initialItems = listOf(scannedQr, generatedQr))
        )
        collectState(controller)
        runCurrent()

        controller.onTabSelected(SharedHistoryTab.SCANNED)
        runCurrent()
        assertEquals(listOf(scannedQr), controller.uiState.value.regularItems())

        controller.onTabSelected(SharedHistoryTab.GENERATED)
        runCurrent()
        assertEquals(listOf(generatedQr), controller.uiState.value.regularItems())

        controller.onTabSelected(SharedHistoryTab.ALL)
        runCurrent()
        assertEquals(listOf(scannedQr, generatedQr), controller.uiState.value.regularItems())
    }

    @Test
    fun `should filter items by search query and ignore queries shorter than two chars`() = runTest {
        val matchingQr = createQr(id = 1L, content = "https://qrezzy.app/path")
        val otherQr = createQr(id = 2L, content = "https://example.com")
        val controller = createController(
            repository = FakeQrRepository(initialItems = listOf(matchingQr, otherQr))
        )
        collectState(controller)
        runCurrent()

        controller.onSearchQueryChange("q")
        runCurrent()
        assertEquals(listOf(matchingQr, otherQr), controller.uiState.value.regularItems())

        controller.onSearchQueryChange("qrezzy")
        runCurrent()
        assertEquals(listOf(matchingQr), controller.uiState.value.regularItems())

        controller.onClearSearchQuery()
        runCurrent()
        assertEquals(listOf(matchingQr, otherQr), controller.uiState.value.regularItems())
    }

    @Test
    fun `should separate favorites from date grouped sections`() = runTest {
        val favoriteQr = createQr(id = 1L, isFavorite = true, createdAt = 1_000L, content = "fav")
        val dayOneQr = createQr(id = 2L, isFavorite = false, createdAt = 1_000L, content = "day1")
        val dayTwoQr = createQr(id = 3L, isFavorite = false, createdAt = 2_000L, content = "day2")
        val controller = createController(
            repository = FakeQrRepository(initialItems = listOf(favoriteQr, dayOneQr, dayTwoQr)),
            sectionDateFormatter = { millis -> if (millis == 1_000L) "01.01.2026" else "02.01.2026" }
        )
        collectState(controller)
        runCurrent()

        assertEquals(listOf(favoriteQr), controller.uiState.value.favoriteItems)
        assertEquals(2, controller.uiState.value.sections.size)
        assertEquals("01.01.2026", controller.uiState.value.sections[0].date)
        assertEquals(listOf(dayOneQr), controller.uiState.value.sections[0].items)
        assertEquals("02.01.2026", controller.uiState.value.sections[1].date)
        assertEquals(listOf(dayTwoQr), controller.uiState.value.sections[1].items)
    }

    @Test
    fun `should toggle favorite when not in delete mode`() = runTest {
        val qr = createQr(id = 1L, isFavorite = false)
        val repository = FakeQrRepository(initialItems = listOf(qr))
        val controller = createController(repository = repository)
        collectState(controller)
        runCurrent()

        controller.onFavoriteClick(qr)
        runCurrent()

        assertEquals(1L to true, repository.updatedFavorite)
        assertEquals(listOf(qr.copy(isFavorite = true)), controller.uiState.value.favoriteItems)
    }

    @Test
    fun `should select items cancel confirmation and delete on confirm`() = runTest {
        val firstQr = createQr(id = 1L, content = "first")
        val secondQr = createQr(id = 2L, content = "second")
        val repository = FakeQrRepository(initialItems = listOf(firstQr, secondQr))
        val controller = createController(repository = repository)
        collectState(controller)
        runCurrent()

        controller.onEnterDeleteMode()
        controller.onHistoryItemToggleSelection(1L)
        runCurrent()
        assertTrue(controller.uiState.value.isDeleteModeEnabled)
        assertEquals(setOf(1L), controller.uiState.value.selectedItemIds)

        // Tab and search changes are ignored in delete mode.
        controller.onTabSelected(SharedHistoryTab.SCANNED)
        controller.onSearchQueryChange("second")
        runCurrent()
        assertEquals(SharedHistoryTab.ALL, controller.uiState.value.selectedTab)
        assertEquals("", controller.uiState.value.searchQuery)

        // Show confirmation and cancel -> records preserved.
        controller.onDeleteSelected()
        runCurrent()
        assertTrue(controller.uiState.value.isDeleteConfirmationVisible)
        controller.onDeleteConfirmationDismiss()
        runCurrent()
        assertFalse(controller.uiState.value.isDeleteConfirmationVisible)
        assertEquals(listOf(firstQr, secondQr), controller.uiState.value.regularItems())

        // Confirm delete -> selected item removed and delete mode exited.
        controller.onDeleteSelected()
        controller.onDeleteConfirmationConfirm()
        runCurrent()
        assertEquals(listOf(1L), repository.deletedIds)
        assertFalse(controller.uiState.value.isDeleteModeEnabled)
        assertEquals(listOf(secondQr), controller.uiState.value.regularItems())
    }

    @Test
    fun `should surface read error and recover on retry`() = runTest {
        var shouldFail = true
        val savedQr = createQr(id = 1L, content = "recovered")
        val repository = object : FakeQrRepository(initialItems = listOf(savedQr)) {
            override fun observeAll(): Flow<List<Qr>> = if (shouldFail) {
                flow { error("Room read failure") }
            } else {
                super.observeAll()
            }
        }
        val controller = createController(repository = repository)
        collectState(controller)
        runCurrent()

        assertTrue(controller.uiState.value.hasReadError)
        assertFalse(controller.uiState.value.isInitialLoading)

        shouldFail = false
        controller.onRetryLoad()
        runCurrent()

        assertFalse(controller.uiState.value.hasReadError)
        assertEquals(listOf(savedQr), controller.uiState.value.regularItems())
    }

    private fun TestScope.createController(
        repository: FakeQrRepository = FakeQrRepository(),
        sectionDateFormatter: (Long) -> String = { "01.01.2026" }
    ): SharedHistoryListController = SharedHistoryListController(
        observeQrItemsUseCase = ObserveQrItemsUseCase(repository),
        deleteQrItemsUseCase = DeleteQrItemsUseCase(repository),
        toggleQrFavoriteUseCase = ToggleQrFavoriteUseCase(repository),
        scope = backgroundScope,
        sectionDateFormatter = sectionDateFormatter
    )

    private fun TestScope.collectState(controller: SharedHistoryListController) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.uiState.collect {}
        }
    }

    private fun SharedHistoryListUiState.regularItems(): List<Qr> = sections.flatMap { it.items }
}
