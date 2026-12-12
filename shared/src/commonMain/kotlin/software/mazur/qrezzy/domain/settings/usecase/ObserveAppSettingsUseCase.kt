package software.mazur.qrezzy.domain.settings.usecase

import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

class ObserveAppSettingsUseCase(private val repository: AppSettingsRepository) {
    operator fun invoke() = repository.observeSettings()
}
