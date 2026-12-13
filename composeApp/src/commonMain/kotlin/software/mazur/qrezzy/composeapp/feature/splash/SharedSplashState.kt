package software.mazur.qrezzy.composeapp.feature.splash

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase

enum class SharedStartDestination {
    ONBOARDING,
    HOME
}

sealed interface SharedSplashUiState {
    data object Idle : SharedSplashUiState

    data object Checking : SharedSplashUiState

    data object Error : SharedSplashUiState
}

class SharedSplashController(
    private val initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase
) {
    private val _uiState = MutableStateFlow<SharedSplashUiState>(SharedSplashUiState.Idle)
    val uiState: StateFlow<SharedSplashUiState> = _uiState.asStateFlow()

    private var isInFlight = false
    private var hasNavigated = false

    @Suppress("TooGenericExceptionCaught")
    suspend fun checkStartDestination(onDestinationResolved: (SharedStartDestination) -> Unit) {
        if (isInFlight || hasNavigated) return

        isInFlight = true
        _uiState.value = SharedSplashUiState.Checking
        try {
            initializeAppSettingsUseCase()
            val settings = observeAppSettingsUseCase().first()
            val destination = if (settings.onboardingCompleted) {
                SharedStartDestination.HOME
            } else {
                SharedStartDestination.ONBOARDING
            }
            hasNavigated = true
            onDestinationResolved(destination)
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (_: Throwable) {
            _uiState.value = SharedSplashUiState.Error
        } finally {
            isInFlight = false
        }
    }
}
