package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalRadioButton
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_language
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.language_english
import software.mazur.qrezzy.composeapp.resources.language_german
import software.mazur.qrezzy.composeapp.resources.language_italian
import software.mazur.qrezzy.composeapp.resources.language_polish
import software.mazur.qrezzy.composeapp.resources.language_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.language_screen_title
import software.mazur.qrezzy.composeapp.resources.language_ukrainian
import software.mazur.qrezzy.domain.settings.model.AppLanguage

@Composable
fun SharedLanguageScreen(selectedLanguage: AppLanguage, onLanguageSelected: (AppLanguage) -> Unit, onBackClick: () -> Unit) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.language_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_language,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.language_screen_subtitle)) {
                Column(modifier = Modifier.selectableGroup()) {
                    LanguageOptions.forEachIndexed { index, option ->
                        val isSelected = selectedLanguage == option.language
                        BrutalListItem(
                            iconPainter = painterResource(option.icon),
                            iconSize = BrutalIconSize.Size40,
                            title = stringResource(option.title),
                            modifier = Modifier.selectable(
                                selected = isSelected,
                                onClick = { onLanguageSelected(option.language) },
                                role = Role.RadioButton
                            ),
                            trailing = { BrutalRadioButton(selected = isSelected, onClick = null) },
                            iconBackgroundColor = if (isSelected) {
                                BrutalTheme.accents.mintDark
                            } else {
                                MaterialTheme.colorScheme.surfaceTint.copy(alpha = UNSELECTED_ICON_ALPHA)
                            },
                            showDivider = index != LanguageOptions.lastIndex
                        )
                    }
                }
            }
        }
    }
}

private const val UNSELECTED_ICON_ALPHA = 0.5f

private data class LanguageOption(val language: AppLanguage, val title: StringResource, val icon: DrawableResource)

private val LanguageOptions = listOf(
    LanguageOption(AppLanguage.ENGLISH, QrezzyRes.string.language_english, QrezzyRes.drawable.language_english),
    LanguageOption(AppLanguage.POLISH, QrezzyRes.string.language_polish, QrezzyRes.drawable.language_polish),
    LanguageOption(AppLanguage.GERMAN, QrezzyRes.string.language_german, QrezzyRes.drawable.language_german),
    LanguageOption(AppLanguage.UKRAINIAN, QrezzyRes.string.language_ukrainian, QrezzyRes.drawable.language_ukrainian),
    LanguageOption(AppLanguage.ITALIAN, QrezzyRes.string.language_italian, QrezzyRes.drawable.language_italian)
)
