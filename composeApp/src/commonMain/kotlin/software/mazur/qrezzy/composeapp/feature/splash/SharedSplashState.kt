package software.mazur.qrezzy.composeapp.feature.splash

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase

enum class SharedInitialRootDestination {
    SPLASH,
    HOME
}

sealed interface SharedStartupUiState {
    data object Loading : SharedStartupUiState

    data class Ready(val destination: SharedInitialRootDestination) : SharedStartupUiState

    data object Error : SharedStartupUiState
}

class SharedStartupController(
    private val initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    private val _uiState = MutableStateFlow<SharedStartupUiState>(SharedStartupUiState.Loading)
    val uiState: StateFlow<SharedStartupUiState> = _uiState.asStateFlow()

    private var isInFlight = false

    @Suppress("TooGenericExceptionCaught")
    suspend fun resolveInitialDestination() {
        if (isInFlight || _uiState.value is SharedStartupUiState.Ready) return

        isInFlight = true
        _uiState.value = SharedStartupUiState.Loading
        try {
            initializeAppSettingsUseCase()
            val settings = observeAppSettingsUseCase().first()
            val destination = if (settings.introShown || settings.onboardingCompleted) {
                SharedInitialRootDestination.HOME
            } else {
                SharedInitialRootDestination.SPLASH
            }
            _uiState.value = SharedStartupUiState.Ready(destination)
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
            _uiState.value = SharedStartupUiState.Error
        } finally {
            isInFlight = false
        }
    }
}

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
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    private val setIntroShownUseCase: SetIntroShownUseCase? = null,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    private val _uiState = MutableStateFlow<SharedSplashUiState>(SharedSplashUiState.Idle)
    val uiState: StateFlow<SharedSplashUiState> = _uiState.asStateFlow()

    private var isInFlight = false
    private var hasNavigated = false
    private var isPersistingIntro = false
    private var hasPersistedIntro = false

    @Suppress("TooGenericExceptionCaught")
    suspend fun markIntroShown() {
        val persistIntro = setIntroShownUseCase ?: return
        if (isPersistingIntro || hasPersistedIntro || hasNavigated) return

        isPersistingIntro = true
        try {
            persistIntro(true)
            hasPersistedIntro = true
            if (_uiState.value is SharedSplashUiState.Error) {
                _uiState.value = SharedSplashUiState.Idle
            }
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
            if (!hasNavigated) {
                _uiState.value = SharedSplashUiState.Error
            }
        } finally {
            isPersistingIntro = false
        }
    }

    @Suppress("TooGenericExceptionCaught")
    suspend fun checkStartDestination(onDestinationResolved: (SharedStartDestination) -> Unit) {
        if (isInFlight || hasNavigated) return

        isInFlight = true
        _uiState.value = SharedSplashUiState.Checking
        try {
            initializeAppSettingsUseCase()
            val settings = observeAppSettingsUseCase().first()
            if (!settings.introShown && setIntroShownUseCase != null) {
                setIntroShownUseCase(true)
                hasPersistedIntro = true
            }
            val destination = if (settings.onboardingCompleted) {
                SharedStartDestination.HOME
            } else {
                SharedStartDestination.ONBOARDING
            }
            hasNavigated = true
            onDestinationResolved(destination)
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
            _uiState.value = SharedSplashUiState.Error
        } finally {
            isInFlight = false
        }
    }
}
