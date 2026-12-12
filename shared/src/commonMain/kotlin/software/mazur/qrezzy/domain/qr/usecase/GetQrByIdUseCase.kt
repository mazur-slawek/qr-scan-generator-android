package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class GetQrByIdUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(id: Long): Qr? = repository.getById(id)
}
