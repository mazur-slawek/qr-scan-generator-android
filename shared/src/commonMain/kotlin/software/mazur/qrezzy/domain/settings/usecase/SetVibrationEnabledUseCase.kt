package software.mazur.qrezzy.domain.settings.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

@Inject
class SetVibrationEnabledUseCase(private val repository: AppSettingsRepository) {
    suspend operator fun invoke(value: Boolean) {
        repository.setVibrationEnabled(value)
    }
}
