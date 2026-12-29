package software.mazur.qrezzy.composeapp.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalSwitch
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.qrezzy.composeapp.components.SharedOverlayTopBarContainer
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedCopyright
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedSettingsListFooterCard
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedSettingsListHeaderCard
import software.mazur.qrezzy.composeapp.feature.settings.mapper.displayName
import software.mazur.qrezzy.composeapp.feature.settings.model.SharedSettingsUiState
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.donate_screen_title
import software.mazur.qrezzy.composeapp.resources.navigation_subtitle_settings
import software.mazur.qrezzy.composeapp.resources.navigation_title_settings
import software.mazur.qrezzy.composeapp.resources.qrezzy_autosave
import software.mazur.qrezzy.composeapp.resources.qrezzy_contact
import software.mazur.qrezzy.composeapp.resources.qrezzy_donate
import software.mazur.qrezzy.composeapp.resources.qrezzy_history_limit
import software.mazur.qrezzy.composeapp.resources.qrezzy_language
import software.mazur.qrezzy.composeapp.resources.qrezzy_open_source_licenses
import software.mazur.qrezzy.composeapp.resources.qrezzy_permission
import software.mazur.qrezzy.composeapp.resources.qrezzy_privacy
import software.mazur.qrezzy.composeapp.resources.qrezzy_rate
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.composeapp.resources.qrezzy_theme
import software.mazur.qrezzy.composeapp.resources.qrezzy_vibro
import software.mazur.qrezzy.composeapp.resources.settings_auto_save_scanned_qr
import software.mazur.qrezzy.composeapp.resources.settings_clear_all_history
import software.mazur.qrezzy.composeapp.resources.settings_contact
import software.mazur.qrezzy.composeapp.resources.settings_language
import software.mazur.qrezzy.composeapp.resources.settings_max_history_items
import software.mazur.qrezzy.composeapp.resources.settings_open_source_licenses
import software.mazur.qrezzy.composeapp.resources.settings_permission
import software.mazur.qrezzy.composeapp.resources.settings_privacy
import software.mazur.qrezzy.composeapp.resources.settings_rate_app
import software.mazur.qrezzy.composeapp.resources.settings_section_general
import software.mazur.qrezzy.composeapp.resources.settings_section_history
import software.mazur.qrezzy.composeapp.resources.settings_section_scanner
import software.mazur.qrezzy.composeapp.resources.settings_section_support
import software.mazur.qrezzy.composeapp.resources.settings_theme
import software.mazur.qrezzy.composeapp.resources.settings_vibrate_on_scan

@Suppress("LongMethod", "LongParameterList")
@Composable
fun SharedSettingsScreen(
    uiState: SharedSettingsUiState,
    appVersionName: String,
    isDarkTheme: Boolean,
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
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    SharedOverlayTopBarContainer(
        horizontalPadding = SettingsScreenDefaults.horizontalPadding,
        topBar = {
            BrutalTopBar(
                title = stringResource(QrezzyRes.string.navigation_title_settings),
                subtitle = stringResource(QrezzyRes.string.navigation_subtitle_settings),
                titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
            ) {
                SharedTopBarButton(
                    label = stringResource(QrezzyRes.string.donate_screen_title),
                    onClick = onDonateClick,
                    iconPainter = painterResource(QrezzyRes.drawable.qrezzy_donate)
                )
            }
        }
    ) { topContentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(SettingsScreenDefaults.sectionSpacing),
            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomOverlayPadding)
        ) {
            item {
                SharedSettingsListHeaderCard(
                    appVersionName = appVersionName,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.padding(top = SettingsScreenDefaults.topPadding)
                )
            }

            item {
                BrutalListSection(title = stringResource(QrezzyRes.string.settings_section_general)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_language),
                            title = stringResource(QrezzyRes.string.settings_language),
                            value = uiState.language.displayName(),
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark,
                            onClick = onLanguageClick
                        )
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_theme),
                            title = stringResource(QrezzyRes.string.settings_theme),
                            value = uiState.theme.displayName(),
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark,
                            showDivider = false,
                            onClick = onThemeClick
                        )
                    }
                }
            }

            item {
                BrutalListSection(title = stringResource(QrezzyRes.string.settings_section_scanner)) {
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Column {
                            BrutalListItem(
                                iconPainter = painterResource(QrezzyRes.drawable.qrezzy_autosave),
                                title = stringResource(QrezzyRes.string.settings_auto_save_scanned_qr),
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
                                iconPainter = painterResource(QrezzyRes.drawable.qrezzy_vibro),
                                title = stringResource(QrezzyRes.string.settings_vibrate_on_scan),
                                trailing = {
                                    BrutalSwitch(
                                        checked = uiState.vibrationEnabled,
                                        onCheckedChange = onVibrationEnabledChanged
                                    )
                                },
                                iconSize = BrutalIconSize.Size40,
                                iconBackgroundColor = BrutalTheme.accents.purpleDark,
                                showDivider = false
                            )
                        }
                    }
                }
            }

            item {
                BrutalListSection(title = stringResource(QrezzyRes.string.settings_section_history)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_history_limit),
                            title = stringResource(QrezzyRes.string.settings_max_history_items),
                            value = uiState.historyLimit.displayName(),
                            onClick = onMaximumHistoryItemsClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(BrutalResources.drawable.ic_delete),
                            title = stringResource(QrezzyRes.string.settings_clear_all_history),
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
                BrutalListSection(title = stringResource(QrezzyRes.string.settings_section_support)) {
                    Column {
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_privacy),
                            title = stringResource(QrezzyRes.string.settings_privacy),
                            onClick = onPrivacyClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_permission),
                            title = stringResource(QrezzyRes.string.settings_permission),
                            onClick = onPermissionsClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.purpleDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_rate),
                            title = stringResource(QrezzyRes.string.settings_rate_app),
                            onClick = onRateAppClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.yellowDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_contact),
                            title = stringResource(QrezzyRes.string.settings_contact),
                            onClick = onContactClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.mintDark
                        )
                        BrutalListItem(
                            iconPainter = painterResource(QrezzyRes.drawable.qrezzy_open_source_licenses),
                            title = stringResource(QrezzyRes.string.settings_open_source_licenses),
                            onClick = onOpenSourceLicensesClick,
                            iconSize = BrutalIconSize.Size40,
                            iconBackgroundColor = BrutalTheme.accents.purpleDark,
                            showDivider = false
                        )
                    }
                }
            }

            item {
                SharedSettingsListFooterCard(
                    onClick = onDonateClick,
                    modifier = Modifier.padding(bottom = SettingsScreenDefaults.bottomPadding)
                )
                SharedCopyright(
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
}
