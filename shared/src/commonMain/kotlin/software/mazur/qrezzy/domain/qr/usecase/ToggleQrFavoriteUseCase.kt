package software.mazur.qrezzy.domain.qr.usecase

import software.mazur.qrezzy.domain.qr.repository.QrRepository

class ToggleQrFavoriteUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(id: Long, isFavorite: Boolean) {
        repository.updateFavoriteStatus(id = id, isFavorite = isFavorite)
    }
}
