package software.mazur.qrezzy.domain.settings.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

@Inject
class ObserveAppSettingsUseCase(private val repository: AppSettingsRepository) {
    operator fun invoke() = repository.observeSettings()
}
