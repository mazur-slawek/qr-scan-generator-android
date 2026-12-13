package software.mazur.qrezzy.navigation

import androidx.compose.runtime.Composable
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeScreen
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.composeapp.navigation.SharedRootNavHost
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.feature.generator.GeneratorScreen
import software.mazur.qrezzy.feature.history.HistoryNavHost
import software.mazur.qrezzy.feature.history.components.HistoryEmptyAction
import software.mazur.qrezzy.feature.scanner.ScannerScreen
import software.mazur.qrezzy.feature.settings.navigation.SettingsNavHost

@Composable
fun QrezzyNavHost(
    initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase,
    isDarkTheme: Boolean
) {
    SharedRootNavHost(
        initializeAppSettingsUseCase = initializeAppSettingsUseCase,
        observeAppSettingsUseCase = observeAppSettingsUseCase,
        setOnboardingCompletedUseCase = setOnboardingCompletedUseCase,
        isDarkTheme = isDarkTheme,
        homeContent = { AndroidHomeScreen() }
    )
}

@Composable
private fun AndroidHomeScreen() {
    SharedHomeScreen(
        initialTab = SharedHomeTab.SCAN,
        tabContent = mapOf(
            SharedHomeTab.SCAN to { ScannerScreen() },
            SharedHomeTab.GENERATE to { GeneratorScreen() },
            SharedHomeTab.HISTORY to {
                HistoryNavHost(
                    reselectTick = reselectTick,
                    onEmptyActionClick = { action ->
                        when (action) {
                            HistoryEmptyAction.Scan -> selectTab(SharedHomeTab.SCAN)
                            HistoryEmptyAction.Generate -> selectTab(SharedHomeTab.GENERATE)
                        }
                    }
                )
            },
            SharedHomeTab.SETTINGS to { SettingsNavHost(reselectTick = reselectTick) }
        )
    )
}
