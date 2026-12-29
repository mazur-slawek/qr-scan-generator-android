package software.mazur.qrezzy.composeapp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.ComposeUIViewController
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSLog
import platform.UIKit.UIViewController
import software.mazur.brutalkit.BrutalAccents
import software.mazur.qrezzy.composeapp.feature.generator.SharedGeneratorDependencies
import software.mazur.qrezzy.composeapp.feature.generator.SharedGeneratorScreen
import software.mazur.qrezzy.composeapp.feature.history.DebugHistoryFixtureSeeder
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryDependencies
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryNavHost
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryEmptyAction
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeScreen
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.composeapp.feature.scanner.SharedScannerDependencies
import software.mazur.qrezzy.composeapp.feature.scanner.SharedScannerScreen
import software.mazur.qrezzy.composeapp.feature.settings.SharedSettingsDependencies
import software.mazur.qrezzy.composeapp.feature.settings.SharedSettingsNavHost
import software.mazur.qrezzy.composeapp.platform.IosSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.IosSharedQrActions
import software.mazur.qrezzy.composeapp.platform.IosSharedQrRenderer
import software.mazur.qrezzy.composeapp.platform.IosSharedScannerHostBindings
import software.mazur.qrezzy.composeapp.platform.IosSharedScannerPlatformServices
import software.mazur.qrezzy.composeapp.platform.IosSharedSettingsPlatformServices
import software.mazur.qrezzy.di.IosAppGraph
import software.mazur.qrezzy.di.createIosAppGraph
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

private object IosAppContainer {
    val graph: IosAppGraph by lazy { createIosAppGraph() }
    val initializeAppSettingsUseCase: InitializeAppSettingsUseCase by lazy { graph.initializeAppSettingsUseCase }
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase by lazy { graph.observeAppSettingsUseCase }
    val setIntroShownUseCase: SetIntroShownUseCase by lazy { graph.setIntroShownUseCase }
    val setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase by lazy { graph.setOnboardingCompletedUseCase }
    val qrRenderer: IosSharedQrRenderer by lazy { IosSharedQrRenderer() }
    val errorReporter: IosSharedErrorReporter by lazy { IosSharedErrorReporter() }
    val scannerDependencies: SharedScannerDependencies by lazy {
        SharedScannerDependencies(
            createScannedQrUseCase = graph.createScannedQrUseCase,
            saveQrUseCase = graph.saveQrUseCase,
            observeAppSettingsUseCase = graph.observeAppSettingsUseCase,
            canSaveQrUseCase = graph.canSaveQrUseCase,
            getHistoryLimitStatusUseCase = graph.getHistoryLimitStatusUseCase,
            platformServices = IosSharedScannerPlatformServices(),
            hostBindings = IosSharedScannerHostBindings(errorReporter = errorReporter),
            errorReporter = errorReporter
        )
    }
    val generatorDependencies: SharedGeneratorDependencies by lazy {
        SharedGeneratorDependencies(
            createGeneratedQrUseCase = graph.createGeneratedQrUseCase,
            saveQrUseCase = graph.saveQrUseCase,
            observeAppSettingsUseCase = graph.observeAppSettingsUseCase,
            canSaveQrUseCase = graph.canSaveQrUseCase,
            getHistoryLimitStatusUseCase = graph.getHistoryLimitStatusUseCase,
            qrRenderer = qrRenderer,
            errorReporter = errorReporter
        )
    }
    val historyDependencies: SharedHistoryDependencies by lazy {
        SharedHistoryDependencies(
            observeQrItemsUseCase = graph.observeQrItemsUseCase,
            getQrByIdUseCase = graph.getQrByIdUseCase,
            deleteQrItemsUseCase = graph.deleteQrItemsUseCase,
            toggleQrFavoriteUseCase = graph.toggleQrFavoriteUseCase,
            updateQrStyleUseCase = graph.updateQrStyleUseCase,
            qrRenderer = qrRenderer,
            qrActions = IosSharedQrActions(),
            errorReporter = errorReporter
        )
    }
    val settingsDependencies: SharedSettingsDependencies by lazy {
        SharedSettingsDependencies(
            observeAppSettingsUseCase = graph.observeAppSettingsUseCase,
            setAppLanguageUseCase = graph.setAppLanguageUseCase,
            setAppThemeUseCase = graph.setAppThemeUseCase,
            setAutoSaveScansUseCase = graph.setAutoSaveScansUseCase,
            setVibrationEnabledUseCase = graph.setVibrationEnabledUseCase,
            setHistoryLimitUseCase = graph.setHistoryLimitUseCase,
            getHistoryLimitStatusUseCase = graph.getHistoryLimitStatusUseCase,
            getHistorySummaryUseCase = graph.getHistorySummaryUseCase,
            clearHistoryUseCase = graph.clearHistoryUseCase,
            platformServices = IosSharedSettingsPlatformServices(),
            errorReporter = errorReporter
        )
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController = createMainViewController(
    seedDebugFixture = false,
    initialDebugHistoryId = null,
    tabBarBridge = null
)

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewControllerWithNativeTabBar(tabBarBridge: IosTabBarHostBridge): UIViewController = createMainViewController(
    seedDebugFixture = false,
    initialDebugHistoryId = null,
    tabBarBridge = tabBarBridge
)

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun DebugMainViewController(seedFixture: Boolean, hasInitialHistoryId: Boolean, initialHistoryId: Long): UIViewController =
    createMainViewController(
        seedDebugFixture = seedFixture,
        initialDebugHistoryId = if (hasInitialHistoryId) initialHistoryId else null,
        tabBarBridge = null
    )

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun DebugMainViewControllerWithNativeTabBar(
    seedFixture: Boolean,
    hasInitialHistoryId: Boolean,
    initialHistoryId: Long,
    tabBarBridge: IosTabBarHostBridge
): UIViewController = createMainViewController(
    seedDebugFixture = seedFixture,
    initialDebugHistoryId = if (hasInitialHistoryId) initialHistoryId else null,
    tabBarBridge = tabBarBridge
)

private fun createMainViewController(
    seedDebugFixture: Boolean,
    initialDebugHistoryId: Long?,
    tabBarBridge: IosTabBarHostBridge?
): UIViewController = ComposeUIViewController {
    val graph = IosAppContainer.graph
    val scannerDependencies = IosAppContainer.scannerDependencies
    val generatorDependencies = IosAppContainer.generatorDependencies
    val historyDependencies = IosAppContainer.historyDependencies
    val settingsDependencies = IosAppContainer.settingsDependencies

    if (seedDebugFixture) {
        LaunchedEffect(Unit) {
            val fixtureId = DebugHistoryFixtureSeeder.seedOnceIfMissing(
                observeQrItemsUseCase = graph.observeQrItemsUseCase,
                saveQrUseCase = graph.saveQrUseCase
            )
            NSLog("QREZZY_DEBUG_FIXTURE_ID=$fixtureId")
        }
    }

    val settingsPlatformServices = settingsDependencies.platformServices
    var resolvedDarkTheme by remember { mutableStateOf(false) }
    var resolvedLanguage by remember { mutableStateOf<AppLanguage?>(null) }

    if (tabBarBridge != null) {
        SyncIosNativeTabItems(
            tabBarBridge = tabBarBridge,
            isDarkTheme = resolvedDarkTheme,
            language = resolvedLanguage
        )
    }

    QrezzyRootApp(
        initializeAppSettingsUseCase = IosAppContainer.initializeAppSettingsUseCase,
        observeAppSettingsUseCase = IosAppContainer.observeAppSettingsUseCase,
        setIntroShownUseCase = IosAppContainer.setIntroShownUseCase,
        setOnboardingCompletedUseCase = IosAppContainer.setOnboardingCompletedUseCase,
        errorReporter = IosAppContainer.errorReporter,
        onThemeChanged = { theme, isDarkTheme ->
            resolvedDarkTheme = isDarkTheme
            tabBarBridge?.updateTheme(theme)
        },
        onLanguageChanged = { language ->
            settingsPlatformServices.applyLanguage(language)
            resolvedLanguage = language
        },
        homeContent = { isDarkTheme ->
            if (tabBarBridge != null) {
                DisposableEffect(tabBarBridge) {
                    tabBarBridge.updateHomeVisibility(true)
                    onDispose {
                        tabBarBridge.updateHomeVisibility(false)
                    }
                }
            }

            SharedHomeScreen(
                initialTab = if (initialDebugHistoryId != null) SharedHomeTab.HISTORY else SharedHomeTab.SCAN,
                showBottomBar = tabBarBridge == null,
                externalTabRequests = tabBarBridge?.tabSelectionRequests,
                onSelectedTabChanged = tabBarBridge?.let { bridge ->
                    { tab -> bridge.updateSelectedTab(tab) }
                },
                tabContent = mapOf(
                    SharedHomeTab.SCAN to {
                        SharedScannerScreen(
                            dependencies = scannerDependencies,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    SharedHomeTab.GENERATE to {
                        SharedGeneratorScreen(
                            dependencies = generatorDependencies,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    SharedHomeTab.HISTORY to {
                        SharedHistoryNavHost(
                            dependencies = historyDependencies,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.fillMaxSize(),
                            onEmptyActionClick = { action ->
                                when (action) {
                                    SharedHistoryEmptyAction.Scan -> selectTab(SharedHomeTab.SCAN)
                                    SharedHistoryEmptyAction.Generate -> selectTab(SharedHomeTab.GENERATE)
                                }
                            },
                            initialDebugHistoryId = initialDebugHistoryId,
                            reselectTick = reselectTick
                        )
                    },
                    SharedHomeTab.SETTINGS to {
                        SharedSettingsNavHost(
                            dependencies = settingsDependencies,
                            isDarkTheme = isDarkTheme,
                            modifier = Modifier.fillMaxSize(),
                            reselectTick = reselectTick
                        )
                    }
                )
            )
        }
    )
}

@Composable
private fun SyncIosNativeTabItems(tabBarBridge: IosTabBarHostBridge, isDarkTheme: Boolean, language: AppLanguage?) {
    val icons = SharedHomeTab.entries.map { tab -> rememberIosTabBarIcon(tab.icon) }
    val titles = key(language) {
        SharedHomeTab.entries.map { tab -> stringResource(tab.titleRes) }
    }

    LaunchedEffect(tabBarBridge, isDarkTheme, titles, icons) {
        if (titles.any { it.isBlank() }) return@LaunchedEffect
        val tabItems = SharedHomeTab.entries.mapIndexed { index, tab ->
            IosNativeTabItem(
                title = titles[index],
                icon = icons[index],
                selectedIconColorArgb = tab.nativeSelectedIconColorArgb(isDarkTheme = isDarkTheme)
            )
        }
        tabBarBridge.updateTabItems(tabItems)
    }
}

private fun SharedHomeTab.nativeSelectedIconColorArgb(isDarkTheme: Boolean): Long {
    val color = if (this == SharedHomeTab.SETTINGS && !isDarkTheme) {
        BrutalAccents.Default.yellowDark
    } else {
        selectedIconColor
    }
    return color.toArgb().toLong() and ARGB_COLOR_MASK
}

private const val ARGB_COLOR_MASK = 0xFFFFFFFFL
