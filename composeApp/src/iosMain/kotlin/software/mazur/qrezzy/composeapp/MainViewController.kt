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
import software.mazur.qrezzy.composeapp.feature.history.DebugHistoryFixtureSeeder
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryNavHost
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeScreen
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.di.IosAppGraph
import software.mazur.qrezzy.di.createIosAppGraph
import software.mazur.qrezzy.domain.settings.model.AppLanguage

private object IosAppContainer {
    val graph: IosAppGraph by lazy { createIosAppGraph() }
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

    if (seedDebugFixture) {
        LaunchedEffect(Unit) {
            val fixtureId = DebugHistoryFixtureSeeder.seedOnceIfMissing(
                observeQrItemsUseCase = graph.observeQrItemsUseCase,
                saveQrUseCase = graph.saveQrUseCase
            )
            NSLog("QREZZY_DEBUG_FIXTURE_ID=$fixtureId")
        }
    }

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
        initializeAppSettingsUseCase = graph.initializeAppSettingsUseCase,
        observeAppSettingsUseCase = graph.observeAppSettingsUseCase,
        setOnboardingCompletedUseCase = graph.setOnboardingCompletedUseCase,
        onThemeChanged = { theme, isDarkTheme ->
            resolvedDarkTheme = isDarkTheme
            tabBarBridge?.updateTheme(theme)
        },
        onLanguageChanged = { language ->
            resolvedLanguage = language
        },
        homeContent = {
            if (tabBarBridge != null) {
                DisposableEffect(tabBarBridge) {
                    tabBarBridge.updateHomeVisibility(true)
                    onDispose {
                        tabBarBridge.updateHomeVisibility(false)
                    }
                }
            }

            SharedHomeScreen(
                initialTab = SharedHomeTab.HISTORY,
                showBottomBar = tabBarBridge == null,
                externalTabRequests = tabBarBridge?.tabSelectionRequests,
                onSelectedTabChanged = tabBarBridge?.let { bridge ->
                    { tab -> bridge.updateSelectedTab(tab) }
                },
                tabContent = mapOf(
                    SharedHomeTab.HISTORY to {
                        SharedHistoryNavHost(
                            observeQrItemsUseCase = graph.observeQrItemsUseCase,
                            getQrByIdUseCase = graph.getQrByIdUseCase,
                            modifier = Modifier.fillMaxSize(),
                            initialDebugHistoryId = initialDebugHistoryId,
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
