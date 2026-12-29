package software.mazur.qrezzy.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import software.mazur.qrezzy.QrezzyApplication
import software.mazur.qrezzy.composeapp.feature.generator.SharedGeneratorScreen
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryNavHost
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryEmptyAction
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeScreen
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.composeapp.feature.scanner.SharedScannerScreen
import software.mazur.qrezzy.composeapp.feature.settings.SharedSettingsNavHost
import software.mazur.qrezzy.composeapp.navigation.SharedRootNavHost
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.feature.generator.createAndroidSharedGeneratorDependencies
import software.mazur.qrezzy.feature.history.createAndroidSharedHistoryDependencies
import software.mazur.qrezzy.feature.scanner.createAndroidSharedScannerDependencies
import software.mazur.qrezzy.feature.settings.createAndroidSharedSettingsDependencies

@Suppress("LongParameterList")
@Composable
fun QrezzyNavHost(
    initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    setIntroShownUseCase: SetIntroShownUseCase,
    setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase,
    isDarkTheme: Boolean,
    errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    SharedRootNavHost(
        initializeAppSettingsUseCase = initializeAppSettingsUseCase,
        observeAppSettingsUseCase = observeAppSettingsUseCase,
        setIntroShownUseCase = setIntroShownUseCase,
        setOnboardingCompletedUseCase = setOnboardingCompletedUseCase,
        isDarkTheme = isDarkTheme,
        homeContent = { AndroidHomeScreen(isDarkTheme = isDarkTheme) },
        errorReporter = errorReporter
    )
}

@Composable
private fun AndroidHomeScreen(isDarkTheme: Boolean) {
    val context = LocalContext.current
    val scannerDependencies = remember(context) {
        val appGraph = (context.applicationContext as QrezzyApplication).appGraph
        createAndroidSharedScannerDependencies(appGraph = appGraph, context = context)
    }
    val generatorDependencies = remember(context) {
        val appGraph = (context.applicationContext as QrezzyApplication).appGraph
        createAndroidSharedGeneratorDependencies(appGraph = appGraph, context = context)
    }
    val historyDependencies = remember(context) {
        val appGraph = (context.applicationContext as QrezzyApplication).appGraph
        createAndroidSharedHistoryDependencies(appGraph = appGraph, context = context)
    }
    val settingsDependencies = remember(context) {
        val appGraph = (context.applicationContext as QrezzyApplication).appGraph
        createAndroidSharedSettingsDependencies(appGraph = appGraph, context = context)
    }

    SharedHomeScreen(
        initialTab = SharedHomeTab.SCAN,
        tabContent = mapOf(
            SharedHomeTab.SCAN to { SharedScannerScreen(dependencies = scannerDependencies) },
            SharedHomeTab.GENERATE to { SharedGeneratorScreen(dependencies = generatorDependencies) },
            SharedHomeTab.HISTORY to {
                SharedHistoryNavHost(
                    dependencies = historyDependencies,
                    isDarkTheme = isDarkTheme,
                    reselectTick = reselectTick,
                    onEmptyActionClick = { action ->
                        when (action) {
                            SharedHistoryEmptyAction.Scan -> selectTab(SharedHomeTab.SCAN)
                            SharedHistoryEmptyAction.Generate -> selectTab(SharedHomeTab.GENERATE)
                        }
                    }
                )
            },
            SharedHomeTab.SETTINGS to {
                SharedSettingsNavHost(
                    dependencies = settingsDependencies,
                    isDarkTheme = isDarkTheme,
                    reselectTick = reselectTick
                )
            }
        )
    )
}
