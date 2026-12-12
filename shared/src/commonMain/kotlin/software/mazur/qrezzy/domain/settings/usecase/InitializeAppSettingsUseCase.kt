package software.mazur.qrezzy.domain.settings.usecase

import software.mazur.qrezzy.domain.settings.mapper.defaultSystemLanguageTag
import software.mazur.qrezzy.domain.settings.mapper.toAppLanguage
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

class InitializeAppSettingsUseCase(private val repository: AppSettingsRepository) {
    suspend operator fun invoke(languageTag: String = defaultSystemLanguageTag()) {
        repository.initializeSettingsIfNeeded(language = languageTag.toAppLanguage())
    }
}
