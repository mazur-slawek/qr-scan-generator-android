package software.mazur.qrezzy.domain.settings.usecase

import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

class SetOnboardingCompletedUseCase(private val repository: AppSettingsRepository) {
    suspend operator fun invoke(value: Boolean) {
        repository.setOnboardingCompleted(value)
    }
}
