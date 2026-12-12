package software.mazur.qrezzy.domain.settings.usecase

import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

class SetAutoSaveScansUseCase(private val repository: AppSettingsRepository) {
    suspend operator fun invoke(value: Boolean) {
        repository.setAutoSaveScans(value)
    }
}
