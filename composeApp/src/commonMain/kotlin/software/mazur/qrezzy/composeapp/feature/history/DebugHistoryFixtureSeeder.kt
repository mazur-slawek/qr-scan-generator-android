package software.mazur.qrezzy.composeapp.feature.history

import kotlinx.coroutines.flow.first
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase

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
