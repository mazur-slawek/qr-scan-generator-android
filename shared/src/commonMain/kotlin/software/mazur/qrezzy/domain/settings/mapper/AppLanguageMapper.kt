package software.mazur.qrezzy.domain.settings.mapper

import software.mazur.qrezzy.domain.settings.model.AppLanguage

fun String.toAppLanguage(): AppLanguage {
    val primaryLanguage = trim()
        .substringBefore('-')
        .substringBefore('_')
        .lowercase()

    return when (primaryLanguage) {
        "pl" -> AppLanguage.POLISH
        "de" -> AppLanguage.GERMAN
        "uk" -> AppLanguage.UKRAINIAN
        "it" -> AppLanguage.ITALIAN
        "en" -> AppLanguage.ENGLISH
        else -> AppLanguage.ENGLISH
    }
}

fun AppLanguage.toLanguageTag(): String = when (this) {
    AppLanguage.ENGLISH -> "en"
    AppLanguage.POLISH -> "pl"
    AppLanguage.GERMAN -> "de"
    AppLanguage.UKRAINIAN -> "uk"
    AppLanguage.ITALIAN -> "it"
}
