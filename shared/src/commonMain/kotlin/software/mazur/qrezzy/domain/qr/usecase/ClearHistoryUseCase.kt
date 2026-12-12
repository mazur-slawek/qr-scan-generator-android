package software.mazur.qrezzy.domain.qr.usecase

import software.mazur.qrezzy.domain.qr.repository.QrRepository

class ClearHistoryUseCase(private val repository: QrRepository) {
    suspend operator fun invoke() {
        repository.deleteAll()
    }
}
