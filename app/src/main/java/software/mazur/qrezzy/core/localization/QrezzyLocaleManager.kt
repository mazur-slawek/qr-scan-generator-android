package software.mazur.qrezzy.core.localization

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import software.mazur.qrezzy.domain.settings.mapper.toLanguageTag
import software.mazur.qrezzy.domain.settings.model.AppLanguage

@SingleIn(AppScope::class)
@Inject
class QrezzyLocaleManager {
    fun applyLanguage(language: AppLanguage) {
        val locales = LocaleListCompat.forLanguageTags(language.toLanguageTag())
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
