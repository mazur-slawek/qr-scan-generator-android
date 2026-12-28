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
import software.mazur.brutalkit.resources.qrezzy_mascot_theme
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.theme_mode_dark
import software.mazur.qrezzy.composeapp.resources.theme_mode_light
import software.mazur.qrezzy.composeapp.resources.theme_mode_system
import software.mazur.qrezzy.composeapp.resources.theme_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.theme_screen_title
import software.mazur.qrezzy.domain.settings.model.AppTheme

@Composable
fun SharedThemeScreen(selectedTheme: AppTheme, onThemeSelected: (AppTheme) -> Unit, onBackClick: () -> Unit) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.theme_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_theme,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.theme_screen_subtitle)) {
                Column(modifier = Modifier.selectableGroup()) {
                    ThemeOptions.forEachIndexed { index, option ->
                        val isSelected = selectedTheme == option.theme
                        BrutalListItem(
                            iconPainter = painterResource(option.icon),
                            iconSize = BrutalIconSize.Size40,
                            title = stringResource(option.title),
                            modifier = Modifier.selectable(
                                selected = isSelected,
                                onClick = { onThemeSelected(option.theme) },
                                role = Role.RadioButton
                            ),
                            trailing = { BrutalRadioButton(selected = isSelected, onClick = null) },
                            iconBackgroundColor = if (isSelected) {
                                BrutalTheme.accents.mintDark
                            } else {
                                MaterialTheme.colorScheme.surfaceTint.copy(alpha = UNSELECTED_ICON_ALPHA)
                            },
                            showDivider = index != ThemeOptions.lastIndex
                        )
                    }
                }
            }
        }
    }
}

private const val UNSELECTED_ICON_ALPHA = 0.5f

private data class ThemeOption(val theme: AppTheme, val title: StringResource, val icon: DrawableResource)

private val ThemeOptions = listOf(
    ThemeOption(AppTheme.SYSTEM, QrezzyRes.string.theme_mode_system, QrezzyRes.drawable.theme_mode_system),
    ThemeOption(AppTheme.LIGHT, QrezzyRes.string.theme_mode_light, QrezzyRes.drawable.theme_mode_light),
    ThemeOption(AppTheme.DARK, QrezzyRes.string.theme_mode_dark, QrezzyRes.drawable.theme_mode_dark)
)
