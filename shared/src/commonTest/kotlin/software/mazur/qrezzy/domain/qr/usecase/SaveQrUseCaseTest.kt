package software.mazur.qrezzy.domain.qr.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

class SaveQrUseCaseTest {
    @Test
    fun `should save valid qr`() = runTest {
        val repository = FakeQrRepository()
        val useCase = SaveQrUseCase(repository)
        val qr = createQr(id = 0L, content = "QREZZY")
        useCase(qr)
        assertEquals(listOf(qr.copy(id = 1L)), repository.savedItems)
    }

    @Test
    fun `should throw IllegalArgumentException for blank content`() = runTest {
        val repository = FakeQrRepository()
        val useCase = SaveQrUseCase(repository)
        val qr = createQr(content = "   ")

        assertFailsWith<IllegalArgumentException> {
            useCase(qr)
        }

        assertEquals(emptyList<Qr>(), repository.savedItems)
    }
}
