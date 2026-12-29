package software.mazur.qrezzy.domain.settings.mapper

import java.util.Locale
import software.mazur.qrezzy.domain.settings.model.AppLanguage

fun Locale.toAppLanguage(): AppLanguage = language.toAppLanguage()
