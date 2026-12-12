package software.mazur.qrezzy.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalRadioButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.theme.QrezzyMintDark
import software.mazur.qrezzy.domain.settings.model.AppTheme

@Composable
fun ThemeScreen(selectedTheme: AppTheme, onThemeSelected: (AppTheme) -> Unit, onBackClick: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = ThemeScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.theme_screen_title),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles),
            navigation = {
                BrutalTopBarButton(
                    onClick = onBackClick,
                    iconPainter = brutalPainterResource(BrutalResources.drawable.ic_back),
                    label = stringResource(R.string.accessibility_back),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
        )
        QrezzyAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = ThemeScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(ThemeScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_theme),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = ThemeScreenDefaults.imageTopPadding)
                            .height(ThemeScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.theme_screen_subtitle)) {
                        Column(modifier = Modifier.selectableGroup()) {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.theme_mode_system),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.theme_mode_system),
                                modifier = Modifier.selectable(
                                    selected = selectedTheme == AppTheme.SYSTEM,
                                    onClick = { onThemeSelected(AppTheme.SYSTEM) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedTheme == AppTheme.SYSTEM, onClick = null) },
                                iconBackgroundColor = if (selectedTheme == AppTheme.SYSTEM) {
                                    QrezzyMintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.theme_mode_light),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.theme_mode_light),
                                modifier = Modifier.selectable(
                                    selected = selectedTheme == AppTheme.LIGHT,
                                    onClick = { onThemeSelected(AppTheme.LIGHT) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedTheme == AppTheme.LIGHT, onClick = null) },
                                iconBackgroundColor = if (selectedTheme == AppTheme.LIGHT) {
                                    QrezzyMintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.theme_mode_dark),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.theme_mode_dark),
                                modifier = Modifier.selectable(
                                    selected = selectedTheme == AppTheme.DARK,
                                    onClick = { onThemeSelected(AppTheme.DARK) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedTheme == AppTheme.DARK, onClick = null) },
                                iconBackgroundColor = if (selectedTheme == AppTheme.DARK) {
                                    QrezzyMintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(ThemeScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private object ThemeScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
