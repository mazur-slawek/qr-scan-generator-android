package software.mazur.qrezzy.composeapp.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.composeapp.components.SharedKeyboardArrowRight
import software.mazur.qrezzy.composeapp.feature.onboarding.SharedOnboardingController
import software.mazur.qrezzy.composeapp.feature.onboarding.SharedOnboardingScreen
import software.mazur.qrezzy.composeapp.feature.splash.SharedInitialRootDestination
import software.mazur.qrezzy.composeapp.feature.splash.SharedSplashController
import software.mazur.qrezzy.composeapp.feature.splash.SharedSplashScreen
import software.mazur.qrezzy.composeapp.feature.splash.SharedStartDestination
import software.mazur.qrezzy.composeapp.feature.splash.SharedStartupController
import software.mazur.qrezzy.composeapp.feature.splash.SharedStartupUiState
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.splash_error_description
import software.mazur.qrezzy.composeapp.resources.splash_error_title
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

@Suppress("LongParameterList")
@Composable
fun SharedRootNavHost(
    initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    setIntroShownUseCase: SetIntroShownUseCase,
    setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase,
    isDarkTheme: Boolean,
    homeContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    var savedDestinationName by rememberSaveable { mutableStateOf<String?>(null) }
    val savedDestination = remember(savedDestinationName) {
        savedDestinationName?.let { name ->
            SharedInitialRootDestination.entries.firstOrNull { it.name == name }
        }
    }
    val startupController = remember(
        initializeAppSettingsUseCase,
        observeAppSettingsUseCase,
        setIntroShownUseCase,
        errorReporter
    ) {
        SharedStartupController(
            initializeAppSettingsUseCase = initializeAppSettingsUseCase,
            observeAppSettingsUseCase = observeAppSettingsUseCase,
            setIntroShownUseCase = setIntroShownUseCase,
            errorReporter = errorReporter,
            initialDestination = savedDestination
        )
    }
    val startupUiState by startupController.uiState.collectAsState()
    val startupScope = rememberCoroutineScope()

    LaunchedEffect(startupController) {
        startupController.resolveInitialDestination()
    }

    LaunchedEffect(startupUiState) {
        val readyState = startupUiState as? SharedStartupUiState.Ready ?: return@LaunchedEffect
        savedDestinationName = readyState.destination.name
    }

    when (val state = startupUiState) {
        SharedStartupUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        }

        SharedStartupUiState.Error -> {
            StartupErrorContent(
                onRetryClick = {
                    startupScope.launch {
                        startupController.resolveInitialDestination()
                    }
                },
                modifier = modifier
            )
        }

        is SharedStartupUiState.Ready -> {
            SharedRootDestinationNavHost(
                startDestination = when (state.destination) {
                    SharedInitialRootDestination.SPLASH -> SharedRootRoute.Splash.route
                    SharedInitialRootDestination.HOME -> SharedRootRoute.Home.route
                },
                initializeAppSettingsUseCase = initializeAppSettingsUseCase,
                observeAppSettingsUseCase = observeAppSettingsUseCase,
                setOnboardingCompletedUseCase = setOnboardingCompletedUseCase,
                isDarkTheme = isDarkTheme,
                homeContent = homeContent,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun StartupErrorContent(onRetryClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = BrutalSpacing.Space16),
            verticalArrangement = Arrangement.spacedBy(BrutalSpacing.Space16)
        ) {
            BrutalNotice(
                title = stringResource(QrezzyRes.string.splash_error_title),
                description = stringResource(QrezzyRes.string.splash_error_description)
            )
            BrutalButton(
                text = stringResource(QrezzyRes.string.common_retry),
                onClick = onRetryClick,
                rightIcon = SharedKeyboardArrowRight
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SharedRootDestinationNavHost(
    startDestination: String,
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
        startDestination = startDestination,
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
