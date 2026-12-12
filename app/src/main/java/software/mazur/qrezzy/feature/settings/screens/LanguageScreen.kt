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
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalRadioButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.R
import software.mazur.qrezzy.domain.settings.model.AppLanguage

@Composable
fun LanguageScreen(selectedLanguage: AppLanguage, onLanguageSelected: (AppLanguage) -> Unit, onBackClick: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = LanguageScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.language_screen_title),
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
        BrutalAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = LanguageScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(LanguageScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_language),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = LanguageScreenDefaults.imageTopPadding)
                            .height(LanguageScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.language_screen_subtitle)) {
                        Column(modifier = Modifier.selectableGroup()) {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.language_english),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.language_english),
                                modifier = Modifier.selectable(
                                    selected = selectedLanguage == AppLanguage.ENGLISH,
                                    onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedLanguage == AppLanguage.ENGLISH, onClick = null) },
                                iconBackgroundColor = if (selectedLanguage == AppLanguage.ENGLISH) {
                                    BrutalTheme.accents.mintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.language_polish),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.language_polish),
                                modifier = Modifier.selectable(
                                    selected = selectedLanguage == AppLanguage.POLISH,
                                    onClick = { onLanguageSelected(AppLanguage.POLISH) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedLanguage == AppLanguage.POLISH, onClick = null) },
                                iconBackgroundColor = if (selectedLanguage == AppLanguage.POLISH) {
                                    BrutalTheme.accents.mintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.language_german),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.language_german),
                                modifier = Modifier.selectable(
                                    selected = selectedLanguage == AppLanguage.GERMAN,
                                    onClick = { onLanguageSelected(AppLanguage.GERMAN) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedLanguage == AppLanguage.GERMAN, onClick = null) },
                                iconBackgroundColor = if (selectedLanguage == AppLanguage.GERMAN) {
                                    BrutalTheme.accents.mintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.language_ukrainian),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.language_ukrainian),
                                modifier = Modifier.selectable(
                                    selected = selectedLanguage == AppLanguage.UKRAINIAN,
                                    onClick = { onLanguageSelected(AppLanguage.UKRAINIAN) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedLanguage == AppLanguage.UKRAINIAN, onClick = null) },
                                iconBackgroundColor = if (selectedLanguage == AppLanguage.UKRAINIAN) {
                                    BrutalTheme.accents.mintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.language_italian),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.language_italian),
                                modifier = Modifier.selectable(
                                    selected = selectedLanguage == AppLanguage.ITALIAN,
                                    onClick = { onLanguageSelected(AppLanguage.ITALIAN) },
                                    role = Role.RadioButton
                                ),
                                trailing = { BrutalRadioButton(selected = selectedLanguage == AppLanguage.ITALIAN, onClick = null) },
                                iconBackgroundColor = if (selectedLanguage == AppLanguage.ITALIAN) {
                                    BrutalTheme.accents.mintDark
                                } else {
                                    MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.5f)
                                }
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(LanguageScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private object LanguageScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
