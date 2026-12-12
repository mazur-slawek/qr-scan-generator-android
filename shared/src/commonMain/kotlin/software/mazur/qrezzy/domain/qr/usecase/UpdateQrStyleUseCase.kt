package software.mazur.qrezzy.domain.qr.usecase

import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.qr.repository.QrRepository

class UpdateQrStyleUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(id: Long, style: QrStyle) {
        repository.updateStyle(id = id, style = style)
    }
}
