package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class ClearHistoryUseCase(private val repository: QrRepository) {
    suspend operator fun invoke() {
        repository.deleteAll()
    }
}
