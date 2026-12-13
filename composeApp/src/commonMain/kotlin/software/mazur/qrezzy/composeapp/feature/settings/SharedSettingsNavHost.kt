package software.mazur.qrezzy.composeapp.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.composeapp.components.SharedFeedbackSnackbarHost
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalIosOverlayChromeVisible
import software.mazur.qrezzy.composeapp.feature.settings.model.SharedSettingsUiEvent
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedClearAllHistoryScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedContactScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedDonateScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedLanguageScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedMaxHistoryItemsScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedOpenSourceLicenseScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedPermissionsScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedPrivacyScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedRateAppScreen
import software.mazur.qrezzy.composeapp.feature.settings.screens.SharedThemeScreen
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedSettingsPlatformServices
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.history_cleared
import software.mazur.qrezzy.composeapp.resources.history_limit_changed
import software.mazur.qrezzy.composeapp.resources.settings_auto_save_disabled
import software.mazur.qrezzy.composeapp.resources.settings_auto_save_enabled
import software.mazur.qrezzy.composeapp.resources.settings_clear_history_error
import software.mazur.qrezzy.composeapp.resources.settings_email_unavailable
import software.mazur.qrezzy.composeapp.resources.settings_external_link_unavailable
import software.mazur.qrezzy.composeapp.resources.settings_open_settings_unavailable
import software.mazur.qrezzy.composeapp.resources.settings_read_error
import software.mazur.qrezzy.composeapp.resources.settings_store_rating_unavailable
import software.mazur.qrezzy.composeapp.resources.settings_vibration_disabled
import software.mazur.qrezzy.composeapp.resources.settings_vibration_enabled
import software.mazur.qrezzy.domain.qr.usecase.ClearHistoryUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetHistorySummaryUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppLanguageUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppThemeUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAutoSaveScansUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetHistoryLimitUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetVibrationEnabledUseCase

data class SharedSettingsDependencies(
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    val setAppLanguageUseCase: SetAppLanguageUseCase,
    val setAppThemeUseCase: SetAppThemeUseCase,
    val setAutoSaveScansUseCase: SetAutoSaveScansUseCase,
    val setVibrationEnabledUseCase: SetVibrationEnabledUseCase,
    val setHistoryLimitUseCase: SetHistoryLimitUseCase,
    val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    val getHistorySummaryUseCase: GetHistorySummaryUseCase,
    val clearHistoryUseCase: ClearHistoryUseCase,
    val platformServices: SharedSettingsPlatformServices,
    val feedbackNotifier: SharedFeedbackNotifier? = null,
    val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
)

sealed class SharedSettingsRoute(val route: String) {
    data object Settings : SharedSettingsRoute("settings")

    data object Language : SharedSettingsRoute("language")

    data object Theme : SharedSettingsRoute("theme")

    data object Privacy : SharedSettingsRoute("privacy")

    data object Permissions : SharedSettingsRoute("permissions")

    data object MaxHistoryItems : SharedSettingsRoute("maximum_history_items")

    data object ClearAllHistory : SharedSettingsRoute("clear_all_history")

    data object RateApp : SharedSettingsRoute("rate_app")

    data object Contact : SharedSettingsRoute("contact")

    data object OpenSourceLicenses : SharedSettingsRoute("open_source_license")

    data object Donate : SharedSettingsRoute("donate")
}

@Suppress("LongMethod")
@Composable
fun SharedSettingsNavHost(
    dependencies: SharedSettingsDependencies,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    reselectTick: Int = 0
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val controller = remember(dependencies, scope) {
        SharedSettingsController(
            observeAppSettingsUseCase = dependencies.observeAppSettingsUseCase,
            setAppLanguageUseCase = dependencies.setAppLanguageUseCase,
            setAppThemeUseCase = dependencies.setAppThemeUseCase,
            setAutoSaveScansUseCase = dependencies.setAutoSaveScansUseCase,
            setVibrationEnabledUseCase = dependencies.setVibrationEnabledUseCase,
            setHistoryLimitUseCase = dependencies.setHistoryLimitUseCase,
            getHistoryLimitStatusUseCase = dependencies.getHistoryLimitStatusUseCase,
            getHistorySummaryUseCase = dependencies.getHistorySummaryUseCase,
            clearHistoryUseCase = dependencies.clearHistoryUseCase,
            platformServices = dependencies.platformServices,
            scope = scope,
            errorReporter = dependencies.errorReporter
        )
    }
    val uiState by controller.uiState.collectAsState()

    LaunchedEffect(reselectTick) {
        if (reselectTick > 0) {
            navController.popBackStack(route = SharedSettingsRoute.Settings.route, inclusive = false)
        }
    }

    LaunchedEffect(controller, dependencies.feedbackNotifier) {
        controller.events.collect { event ->
            val message = getString(event.toMessageResource())
            val notifier = dependencies.feedbackNotifier
            if (notifier != null) {
                notifier.showMessage(message)
            } else {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.hasReadError -> {
                SettingsReadErrorContent(onRetryClick = controller::onRetryLoad)
            }

            else -> {
                NavHost(
                    navController = navController,
                    startDestination = SharedSettingsRoute.Settings.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(SharedSettingsRoute.Settings.route) {
                        CompositionLocalProvider(
                            LocalIosOverlayChromeVisible provides (currentRoute == SharedSettingsRoute.Settings.route)
                        ) {
                            SharedSettingsScreen(
                                uiState = uiState,
                                appVersionName = dependencies.platformServices.appVersionName,
                                isDarkTheme = isDarkTheme,
                                onLanguageClick = { navController.navigate(SharedSettingsRoute.Language.route) },
                                onThemeClick = { navController.navigate(SharedSettingsRoute.Theme.route) },
                                onPrivacyClick = { navController.navigate(SharedSettingsRoute.Privacy.route) },
                                onPermissionsClick = { navController.navigate(SharedSettingsRoute.Permissions.route) },
                                onMaximumHistoryItemsClick = { navController.navigate(SharedSettingsRoute.MaxHistoryItems.route) },
                                onClearAllHistoryClick = { navController.navigate(SharedSettingsRoute.ClearAllHistory.route) },
                                onRateAppClick = { navController.navigate(SharedSettingsRoute.RateApp.route) },
                                onContactClick = { navController.navigate(SharedSettingsRoute.Contact.route) },
                                onOpenSourceLicensesClick = { navController.navigate(SharedSettingsRoute.OpenSourceLicenses.route) },
                                onDonateClick = { navController.navigate(SharedSettingsRoute.Donate.route) },
                                onAutoSaveScansChanged = controller::onAutoSaveScansChanged,
                                onVibrationEnabledChanged = controller::onVibrationEnabledChanged
                            )
                        }
                    }

                    composable(SharedSettingsRoute.Language.route) {
                        SharedLanguageScreen(
                            selectedLanguage = uiState.language,
                            onLanguageSelected = controller::onLanguageSelected,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.Theme.route) {
                        SharedThemeScreen(
                            selectedTheme = uiState.theme,
                            onThemeSelected = controller::onThemeSelected,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.Privacy.route) {
                        SharedPrivacyScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable(SharedSettingsRoute.Permissions.route) {
                        SharedPermissionsScreen(
                            onOpenAppSettingsClick = controller::onOpenAppSettingsClick,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.MaxHistoryItems.route) {
                        LaunchedEffect(Unit) {
                            controller.refreshHistoryLimitState()
                        }
                        SharedMaxHistoryItemsScreen(
                            selectedLimit = uiState.historyLimit,
                            showHistoryLimitReachedPopup = uiState.showHistoryLimitReachedPopup,
                            onHistoryLimitSelected = controller::onHistoryLimitSelected,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.ClearAllHistory.route) {
                        LaunchedEffect(Unit) {
                            controller.refreshHistorySummary()
                        }
                        CompositionLocalProvider(LocalIosOverlayChromeVisible provides !uiState.showClearHistoryDialog) {
                            SharedClearAllHistoryScreen(
                                itemsCount = uiState.historyItemsCount,
                                latestCreatedAt = uiState.latestHistoryItemCreatedAt,
                                showClearHistoryDialog = uiState.showClearHistoryDialog,
                                onBackClick = { navController.popBackStack() },
                                onClearAllHistoryClick = controller::onClearHistoryClick,
                                onClearHistoryConfirmed = controller::onClearHistoryConfirmed,
                                onClearHistoryDialogDismissed = controller::onClearHistoryDialogDismissed
                            )
                        }
                    }

                    composable(SharedSettingsRoute.RateApp.route) {
                        SharedRateAppScreen(
                            onRateAppClick = controller::onOpenStoreRatingClick,
                            onShareAppClick = controller::onShareAppClick,
                            onSendFeedbackEmailClick = controller::onSendEmailClick,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.Contact.route) {
                        SharedContactScreen(
                            onSendEmailClick = controller::onSendEmailClick,
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable(SharedSettingsRoute.OpenSourceLicenses.route) {
                        SharedOpenSourceLicenseScreen(onBackClick = { navController.popBackStack() })
                    }

                    composable(SharedSettingsRoute.Donate.route) {
                        SharedDonateScreen(
                            onOpenExternalUrlClick = controller::onOpenExternalUrlClick,
                            onRateAppClick = controller::onOpenStoreRatingClick,
                            onShareAppClick = controller::onShareAppClick,
                            onSendFeedbackEmailClick = controller::onSendEmailClick,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        if (dependencies.feedbackNotifier == null) {
            SharedFeedbackSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalHomeBottomBarOverlayPadding.current)
            )
        }
    }
}

@Composable
private fun SettingsReadErrorContent(onRetryClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = BrutalSpacing.Space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BrutalSpacing.Space16, Alignment.CenterVertically)
    ) {
        Text(
            text = stringResource(QrezzyRes.string.settings_read_error),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        BrutalButton(
            text = stringResource(QrezzyRes.string.common_retry),
            onClick = onRetryClick
        )
    }
}

private fun SharedSettingsUiEvent.toMessageResource() = when (this) {
    SharedSettingsUiEvent.AutoSaveEnabled -> QrezzyRes.string.settings_auto_save_enabled
    SharedSettingsUiEvent.AutoSaveDisabled -> QrezzyRes.string.settings_auto_save_disabled
    SharedSettingsUiEvent.VibrationEnabled -> QrezzyRes.string.settings_vibration_enabled
    SharedSettingsUiEvent.VibrationDisabled -> QrezzyRes.string.settings_vibration_disabled
    SharedSettingsUiEvent.HistoryLimitChanged -> QrezzyRes.string.history_limit_changed
    SharedSettingsUiEvent.HistoryCleared -> QrezzyRes.string.history_cleared
    SharedSettingsUiEvent.ClearHistoryFailed -> QrezzyRes.string.settings_clear_history_error
    SharedSettingsUiEvent.OpenAppSettingsUnavailable -> QrezzyRes.string.settings_open_settings_unavailable
    SharedSettingsUiEvent.EmailUnavailable -> QrezzyRes.string.settings_email_unavailable
    SharedSettingsUiEvent.StoreRatingUnavailable -> QrezzyRes.string.settings_store_rating_unavailable
    SharedSettingsUiEvent.ExternalLinkUnavailable -> QrezzyRes.string.settings_external_link_unavailable
}
