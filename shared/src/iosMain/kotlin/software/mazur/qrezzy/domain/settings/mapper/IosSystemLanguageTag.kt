package software.mazur.qrezzy.domain.settings.mapper

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageCode
import platform.Foundation.preferredLanguages

internal actual fun defaultSystemLanguageTag(): String = (NSLocale.preferredLanguages.firstOrNull() as? String)
    ?: NSLocale.currentLocale.languageCode
