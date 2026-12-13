package software.mazur.qrezzy.composeapp.feature.onboarding

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

sealed interface SharedOnboardingUiState {
    data object Idle : SharedOnboardingUiState

    data object Saving : SharedOnboardingUiState

    data object Error : SharedOnboardingUiState
}

class SharedOnboardingController(private val setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase) {
    private val _uiState = MutableStateFlow<SharedOnboardingUiState>(SharedOnboardingUiState.Idle)
    val uiState: StateFlow<SharedOnboardingUiState> = _uiState.asStateFlow()

    private var isInFlight = false
    private var hasCompleted = false

    @Suppress("TooGenericExceptionCaught")
    suspend fun completeOnboarding(onCompleted: () -> Unit) {
        if (isInFlight || hasCompleted) return

        isInFlight = true
        _uiState.value = SharedOnboardingUiState.Saving
        try {
            setOnboardingCompletedUseCase(true)
            hasCompleted = true
            onCompleted()
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (_: Throwable) {
            _uiState.value = SharedOnboardingUiState.Error
        } finally {
            isInFlight = false
        }
    }
}
