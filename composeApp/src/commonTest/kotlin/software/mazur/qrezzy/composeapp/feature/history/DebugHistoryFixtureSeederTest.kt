package software.mazur.qrezzy.composeapp.feature.history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

class DebugHistoryFixtureSeederTest {
    @Test
    fun `should insert fixture once preserve existing history and avoid duplicates`() = runTest {
        val existingQr = createQr(id = 1L, content = "Existing user record")
        val repository = FakeQrRepository(initialItems = listOf(existingQr))
        val observeQrItemsUseCase = ObserveQrItemsUseCase(repository)
        val saveQrUseCase = SaveQrUseCase(repository)

        val firstId = DebugHistoryFixtureSeeder.seedOnceIfMissing(observeQrItemsUseCase, saveQrUseCase)
        val secondId = DebugHistoryFixtureSeeder.seedOnceIfMissing(observeQrItemsUseCase, saveQrUseCase)
        val items = observeQrItemsUseCase().first()

        assertTrue(firstId > existingQr.id)
        assertEquals(firstId, secondId)
        assertEquals(2, items.size)
        assertTrue(items.any { it.id == existingQr.id && it.content == existingQr.content })
        assertTrue(items.any { it.id == firstId && it.content == DebugHistoryFixtureSeeder.FIXTURE_CONTENT })
    }
}
