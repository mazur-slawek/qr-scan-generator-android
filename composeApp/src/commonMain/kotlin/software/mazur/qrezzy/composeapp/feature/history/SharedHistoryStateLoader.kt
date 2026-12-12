package software.mazur.qrezzy.composeapp.feature.history

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase

fun observeSharedHistoryListState(observeQrItemsUseCase: ObserveQrItemsUseCase): Flow<SharedHistoryListUiState> = flow {
    emitAll(observeQrItemsUseCase())
}
    .map { items ->
        if (items.isEmpty()) {
            SharedHistoryListUiState.Empty
        } else {
            SharedHistoryListUiState.Content(items)
        }
    }
    .onStart { emit(SharedHistoryListUiState.Loading) }
    .catch { error ->
        if (error is CancellationException) throw error
        emit(SharedHistoryListUiState.Error)
    }

suspend fun loadSharedHistoryDetailsState(historyId: Long, getQrByIdUseCase: GetQrByIdUseCase): SharedHistoryDetailsUiState {
    if (historyId <= 0L) {
        return SharedHistoryDetailsUiState.NotFound(historyId)
    }

    return try {
        val qr = getQrByIdUseCase(historyId)
        if (qr != null) {
            SharedHistoryDetailsUiState.Content(qr)
        } else {
            SharedHistoryDetailsUiState.NotFound(historyId)
        }
    } catch (cancellationException: CancellationException) {
        throw cancellationException
    } catch (_: Exception) {
        SharedHistoryDetailsUiState.Error(historyId)
    }
}

object DebugHistoryFixtureSeeder {
    const val FIXTURE_CONTENT = "https://qrezzy.app/ios-history-fixture"
    private const val FIXTURE_CREATED_AT_MILLIS = 1_700_000_000_000L

    fun createFixture(): Qr = Qr(
        type = QrType.URL,
        source = QrSource.GENERATED,
        content = FIXTURE_CONTENT,
        createdAt = FIXTURE_CREATED_AT_MILLIS
    )

    suspend fun seedOnceIfMissing(observeQrItemsUseCase: ObserveQrItemsUseCase, saveQrUseCase: SaveQrUseCase): Long {
        val existing = observeQrItemsUseCase().first().firstOrNull { qr ->
            qr.content == FIXTURE_CONTENT && qr.type == QrType.URL && qr.source == QrSource.GENERATED
        }
        return existing?.id ?: saveQrUseCase(createFixture())
    }
}
