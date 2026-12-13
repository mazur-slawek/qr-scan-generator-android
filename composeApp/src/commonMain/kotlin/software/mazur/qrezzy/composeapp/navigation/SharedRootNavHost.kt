package software.mazur.qrezzy.composeapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.feature.onboarding.SharedOnboardingController
import software.mazur.qrezzy.composeapp.feature.onboarding.SharedOnboardingScreen
import software.mazur.qrezzy.composeapp.feature.splash.SharedSplashController
import software.mazur.qrezzy.composeapp.feature.splash.SharedSplashScreen
import software.mazur.qrezzy.composeapp.feature.splash.SharedStartDestination
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

@Suppress("LongParameterList")
@Composable
fun SharedRootNavHost(
    initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase,
    isDarkTheme: Boolean,
    homeContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = SharedRootRoute.Splash.route,
        modifier = modifier
    ) {
        composable(SharedRootRoute.Splash.route) {
            val controller = remember(initializeAppSettingsUseCase, observeAppSettingsUseCase) {
                SharedSplashController(
                    initializeAppSettingsUseCase = initializeAppSettingsUseCase,
                    observeAppSettingsUseCase = observeAppSettingsUseCase
                )
            }
            val uiState by controller.uiState.collectAsState()
            val scope = rememberCoroutineScope()

            SharedSplashScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onGetStartedClick = {
                    scope.launch {
                        controller.checkStartDestination { destination ->
                            val targetRoute = when (destination) {
                                SharedStartDestination.ONBOARDING -> SharedRootRoute.Onboarding.route
                                SharedStartDestination.HOME -> SharedRootRoute.Home.route
                            }
                            navController.navigate(targetRoute) {
                                popUpTo(SharedRootRoute.Splash.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
        }

        composable(SharedRootRoute.Onboarding.route) {
            val controller = remember(setOnboardingCompletedUseCase) {
                SharedOnboardingController(setOnboardingCompletedUseCase = setOnboardingCompletedUseCase)
            }
            val uiState by controller.uiState.collectAsState()
            val scope = rememberCoroutineScope()

            SharedOnboardingScreen(
                uiState = uiState,
                onGetStartedClick = {
                    scope.launch {
                        controller.completeOnboarding {
                            navController.navigate(SharedRootRoute.Home.route) {
                                popUpTo(SharedRootRoute.Onboarding.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
        }

        composable(SharedRootRoute.Home.route) {
            homeContent()
        }
    }
}
