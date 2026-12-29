package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class DeleteQrItemsUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(ids: List<Long>) = repository.deleteByIds(ids)
}
