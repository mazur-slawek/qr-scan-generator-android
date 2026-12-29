package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class ToggleQrFavoriteUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(id: Long, isFavorite: Boolean) {
        repository.updateFavoriteStatus(id = id, isFavorite = isFavorite)
    }
}
