package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class ObserveQrItemsUseCase(private val repository: QrRepository) {
    operator fun invoke(): Flow<List<Qr>> = repository.observeAll()
}
