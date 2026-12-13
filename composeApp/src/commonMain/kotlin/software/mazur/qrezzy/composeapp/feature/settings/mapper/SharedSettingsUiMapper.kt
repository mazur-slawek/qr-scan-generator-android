package software.mazur.qrezzy.composeapp.feature.settings.mapper

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_limit_unlimited
import software.mazur.qrezzy.composeapp.resources.theme_mode_dark
import software.mazur.qrezzy.composeapp.resources.theme_mode_light
import software.mazur.qrezzy.composeapp.resources.theme_mode_system
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

fun AppLanguage.displayName(): String = when (this) {
    AppLanguage.ENGLISH -> "English"
    AppLanguage.POLISH -> "Polski"
    AppLanguage.GERMAN -> "Deutsch"
    AppLanguage.UKRAINIAN -> "Українська"
    AppLanguage.ITALIAN -> "Italiano"
}

@Composable
fun AppTheme.displayName(): String = when (this) {
    AppTheme.SYSTEM -> stringResource(QrezzyRes.string.theme_mode_system)
    AppTheme.LIGHT -> stringResource(QrezzyRes.string.theme_mode_light)
    AppTheme.DARK -> stringResource(QrezzyRes.string.theme_mode_dark)
}

@Composable
fun HistoryLimit.displayName(): String = when (this) {
    HistoryLimit.ITEMS_50 -> "50"
    HistoryLimit.ITEMS_100 -> "100"
    HistoryLimit.ITEMS_200 -> "200"
    HistoryLimit.ITEMS_500 -> "500"
    HistoryLimit.ITEMS_1000 -> "1000"
    HistoryLimit.UNLIMITED -> stringResource(QrezzyRes.string.history_limit_unlimited)
}
