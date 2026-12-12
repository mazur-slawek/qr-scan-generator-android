package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.common.TimeProvider
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@Inject
class CreateGeneratedQrUseCase(private val timeProvider: TimeProvider) {
    operator fun invoke(type: QrType, content: String, style: QrStyle = QrStyle()): Qr = Qr(
        type = type,
        source = QrSource.GENERATED,
        content = content.trim(),
        createdAt = timeProvider.nowMillis(),
        style = style
    )
}
