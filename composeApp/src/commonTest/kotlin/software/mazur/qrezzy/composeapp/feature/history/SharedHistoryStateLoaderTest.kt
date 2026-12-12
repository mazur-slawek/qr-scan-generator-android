package software.mazur.qrezzy.composeapp.feature.history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.repository.QrRepository
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

class SharedHistoryStateLoaderTest {
    @Test
    fun `should emit loading then empty when repository has no items`() = runTest {
        val repository = FakeQrRepository()
        val states = observeSharedHistoryListState(ObserveQrItemsUseCase(repository))
            .take(2)
            .toList()

        assertEquals(
            listOf(
                SharedHistoryListUiState.Loading,
                SharedHistoryListUiState.Empty
            ),
            states
        )
    }

    @Test
    fun `should emit loading then content when repository has saved items`() = runTest {
        val savedQr = createQr(id = 42L, type = QrType.URL, content = "https://qrezzy.app")
        val repository = FakeQrRepository(initialItems = listOf(savedQr))

        val states = observeSharedHistoryListState(ObserveQrItemsUseCase(repository))
            .take(2)
            .toList()

        assertEquals(
            listOf(
                SharedHistoryListUiState.Loading,
                SharedHistoryListUiState.Content(listOf(savedQr))
            ),
            states
        )
    }

    @Test
    fun `should emit loading then error when repository observation fails and recover on retry`() = runTest {
        val savedQr = createQr(id = 12L, type = QrType.URL, content = "https://qrezzy.app/recovered")
        var shouldFail = true
        val repository = FailingQrRepository(
            observeAllBlock = {
                if (shouldFail) {
                    flow { throw IllegalStateException("Simulated Room read error") }
                } else {
                    flow { emit(listOf(savedQr)) }
                }
            }
        )
        val observeQrItemsUseCase = ObserveQrItemsUseCase(repository)

        val failedStates = observeSharedHistoryListState(observeQrItemsUseCase).toList()
        assertEquals(
            listOf(
                SharedHistoryListUiState.Loading,
                SharedHistoryListUiState.Error
            ),
            failedStates
        )

        shouldFail = false
        val recoveredStates = observeSharedHistoryListState(observeQrItemsUseCase).toList()
        assertEquals(
            listOf(
                SharedHistoryListUiState.Loading,
                SharedHistoryListUiState.Content(listOf(savedQr))
            ),
            recoveredStates
        )
    }

    @Test
    fun `should emit error when observeAll throws synchronously`() = runTest {
        val repository = FailingQrRepository(
            observeAllBlock = { throw IllegalStateException("Synchronous database open failure") }
        )

        val states = observeSharedHistoryListState(ObserveQrItemsUseCase(repository)).toList()

        assertEquals(
            listOf(
                SharedHistoryListUiState.Loading,
                SharedHistoryListUiState.Error
            ),
            states
        )
    }

    @Test
    fun `should return content when details record exists`() = runTest {
        val savedQr = createQr(id = 7L, type = QrType.TEXT, content = "Saved QR")
        val repository = FakeQrRepository(initialItems = listOf(savedQr))

        val result = loadSharedHistoryDetailsState(
            historyId = 7L,
            getQrByIdUseCase = GetQrByIdUseCase(repository)
        )

        assertEquals(SharedHistoryDetailsUiState.Content(savedQr), result)
    }

    @Test
    fun `should return not found when details record is missing or id is invalid`() = runTest {
        val repository = FakeQrRepository()
        val getQrByIdUseCase = GetQrByIdUseCase(repository)

        assertEquals(
            SharedHistoryDetailsUiState.NotFound(999L),
            loadSharedHistoryDetailsState(historyId = 999L, getQrByIdUseCase = getQrByIdUseCase)
        )
        assertEquals(
            SharedHistoryDetailsUiState.NotFound(0L),
            loadSharedHistoryDetailsState(historyId = 0L, getQrByIdUseCase = getQrByIdUseCase)
        )
        assertEquals(
            SharedHistoryDetailsUiState.NotFound(-1L),
            loadSharedHistoryDetailsState(historyId = -1L, getQrByIdUseCase = getQrByIdUseCase)
        )
    }

    @Test
    fun `should return error rather than not found when details read throws`() = runTest {
        val repository = FailingQrRepository(
            getByIdBlock = { throw IllegalStateException("Simulated Room getById failure") }
        )

        val result = loadSharedHistoryDetailsState(
            historyId = 7L,
            getQrByIdUseCase = GetQrByIdUseCase(repository)
        )

        assertEquals(SharedHistoryDetailsUiState.Error(7L), result)
    }

    @Test
    fun `should format history details route with historyId`() {
        assertEquals("history_details/42", SharedHistoryRoute.Details.createRoute(42L))
    }

    private class FailingQrRepository(
        private val observeAllBlock: () -> Flow<List<Qr>> = { flow { emit(emptyList()) } },
        private val getByIdBlock: suspend (Long) -> Qr? = { null }
    ) : QrRepository {
        override fun observeAll(): Flow<List<Qr>> = observeAllBlock()

        override suspend fun save(item: Qr): Long = error("Not used in test")

        override suspend fun getById(id: Long): Qr? = getByIdBlock(id)

        override suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean) = Unit

        override suspend fun updateStyle(id: Long, style: QrStyle) = Unit

        override suspend fun deleteByIds(ids: List<Long>) = Unit

        override suspend fun getCount(): Int = 0

        override suspend fun getLatestCreatedAt(): Long? = null

        override suspend fun deleteAll() = Unit
    }
}
