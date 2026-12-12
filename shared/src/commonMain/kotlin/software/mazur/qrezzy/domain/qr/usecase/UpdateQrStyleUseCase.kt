package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class UpdateQrStyleUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(id: Long, style: QrStyle) {
        repository.updateStyle(id = id, style = style)
    }
}
