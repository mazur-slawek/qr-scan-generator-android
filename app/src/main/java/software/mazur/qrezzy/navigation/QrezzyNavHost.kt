package software.mazur.qrezzy.navigation

import androidx.compose.runtime.Composable
import software.mazur.qrezzy.composeapp.navigation.SharedRootNavHost
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.feature.home.HomeScreen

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
        homeContent = { HomeScreen() }
    )
}
