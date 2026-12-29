package software.mazur.qrezzy.domain.settings.mapper

import java.util.Locale

internal actual fun defaultSystemLanguageTag(): String = Locale.getDefault().toLanguageTag()
