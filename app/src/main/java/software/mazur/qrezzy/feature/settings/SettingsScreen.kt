package software.mazur.qrezzy.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalSwitch
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyCopyright
import software.mazur.qrezzy.feature.settings.components.SettingsListFooterCard
import software.mazur.qrezzy.feature.settings.components.SettingsListHeaderCard
import software.mazur.qrezzy.feature.settings.mapper.displayName
import software.mazur.qrezzy.feature.settings.model.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onLanguageClick: () -> Unit,
    onThemeClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onPermissionsClick: () -> Unit,
    onMaximumHistoryItemsClick: () -> Unit,
    onClearAllHistoryClick: () -> Unit,
    onRateAppClick: () -> Unit,
    onContactClick: () -> Unit,
    onOpenSourceLicensesClick: () -> Unit,
    onDonateClick: () -> Unit,
    onAutoSaveScansChanged: (Boolean) -> Unit,
    onVibrationEnabledChanged: (Boolean) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = SettingsScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.navigation_title_settings),
            subtitle = stringResource(R.string.navigation_subtitle_settings),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles)
        ) {
            BrutalTopBarButton(
                label = stringResource(R.string.donate_screen_title),
                onClick = onDonateClick,
                iconPainter = painterResource(R.drawable.qrezzy_donate)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(SettingsScreenDefaults.LIST_WEIGHT),
            verticalArrangement = Arrangement.spacedBy(SettingsScreenDefaults.sectionSpacing)
        ) {
            item { SettingsListHeaderCard(modifier = Modifier.padding(top = SettingsScreenDefaults.topPadding)) }

            item {
                BrutalListSection(title = stringResource(R.string.settings_section_general)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_language),
                            title = stringResource(R.string.settings_language),
                            value = uiState.language.displayName(),
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark,
                            onClick = onLanguageClick
                        )
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_theme),
                            title = stringResource(R.string.settings_theme),
                            value = uiState.theme.displayName(),
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark,
                            onClick = onThemeClick
                        )
                    }
                }
            }

            item {
                BrutalListSection(title = stringResource(R.string.settings_section_scanner)) {
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Column {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_autosave),
                                title = stringResource(R.string.settings_auto_save_scanned_qr),
                                trailing = {
                                    BrutalSwitch(
                                        checked = uiState.autoSaveScans,
                                        onCheckedChange = onAutoSaveScansChanged
                                    )
                                },
                                iconSize = BrutalIconSize.Size40,
                                iconBackgroundColor = BrutalTheme.accents.mintDark
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_vibro),
                                title = stringResource(R.string.settings_vibrate_on_scan),
                                trailing = {
                                    BrutalSwitch(
                                        checked = uiState.vibrationEnabled,
                                        onCheckedChange = onVibrationEnabledChanged
                                    )
                                },
                                iconSize = BrutalIconSize.Size40,
                                iconBackgroundColor = BrutalTheme.accents.purpleDark
                            )
                        }
                    }
                }
            }

            item {
                BrutalListSection(title = stringResource(R.string.settings_section_history)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_history_limit),
                            title = stringResource(R.string.settings_max_history_items),
                            value = uiState.historyLimit.displayName(),
                            onClick = onMaximumHistoryItemsClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark
                        )
                        BrutalListItem(
                            iconPainter = brutalPainterResource(BrutalResources.drawable.ic_delete),
                            title = stringResource(R.string.settings_clear_all_history),
                            titleColor = BrutalTheme.accents.pinkDark,
                            showDivider = false,
                            onClick = onClearAllHistoryClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.pinkDark
                        )
                    }
                }
            }

            item {
                BrutalListSection(title = stringResource(R.string.settings_section_support)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_privacy),
                            title = stringResource(R.string.settings_privacy),
                            onClick = onPrivacyClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_permission),
                            title = stringResource(R.string.settings_permission),
                            onClick = onPermissionsClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.purpleDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_rate),
                            title = stringResource(R.string.settings_rate_app),
                            onClick = onRateAppClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_contact),
                            title = stringResource(R.string.settings_contact),
                            onClick = onContactClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(R.drawable.qrezzy_open_source_licenses),
                            title = stringResource(R.string.settings_open_source_licenses),
                            onClick = onOpenSourceLicensesClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.purpleDark,
                            showDivider = false
                        )
                    }
                }
            }
            item {
                SettingsListFooterCard(
                    onClick = onDonateClick,
                    modifier = Modifier.padding(bottom = SettingsScreenDefaults.bottomPadding)
                )
                QrezzyCopyright(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = SettingsScreenDefaults.bottomPadding)
                )
            }
        }
    }
}

private object SettingsScreenDefaults {
    val horizontalPadding = BrutalSpacing.Space16
    val sectionSpacing = BrutalSpacing.Space14
    val topPadding = BrutalSpacing.Space16
    val bottomPadding = BrutalSpacing.Space16
    const val LIST_WEIGHT = 1f
    val imageHeight = 90.dp
}
