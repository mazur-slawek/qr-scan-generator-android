package software.mazur.qrezzy.domain.settings.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.settings.mapper.defaultSystemLanguageTag
import software.mazur.qrezzy.domain.settings.mapper.toAppLanguage
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

@Inject
class InitializeAppSettingsUseCase(private val repository: AppSettingsRepository) {
    suspend operator fun invoke(languageTag: String = defaultSystemLanguageTag()) {
        repository.initializeSettingsIfNeeded(language = languageTag.toAppLanguage())
    }
}
