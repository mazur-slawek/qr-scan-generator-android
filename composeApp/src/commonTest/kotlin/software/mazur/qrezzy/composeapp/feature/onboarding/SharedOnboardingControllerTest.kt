package software.mazur.qrezzy.composeapp.feature.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SharedOnboardingControllerTest {
    @Test
    fun `should persist onboarding completion before invoking navigation callback`() = runTest {
        val repository = FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false))
        val controller = SharedOnboardingController(
            setOnboardingCompletedUseCase = SetOnboardingCompletedUseCase(repository)
        )
        var completedDuringCallback = false
        var navigationCount = 0

        controller.completeOnboarding {
            navigationCount++
            completedDuringCallback = true
        }

        assertEquals(1, navigationCount)
        assertTrue(completedDuringCallback)
        assertTrue(repository.observeSettings().first().onboardingCompleted)
    }

    @Test
    fun `should surface error without navigating and recover on retry when save fails`() = runTest {
        var shouldFail = true
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false)) {
            override suspend fun setOnboardingCompleted(value: Boolean) {
                if (shouldFail) {
                    error("Database write failed")
                }
                super.setOnboardingCompleted(value)
            }
        }
        val controller = SharedOnboardingController(
            setOnboardingCompletedUseCase = SetOnboardingCompletedUseCase(repository)
        )
        var navigationCount = 0

        controller.completeOnboarding { navigationCount++ }
        assertEquals(SharedOnboardingUiState.Error, controller.uiState.value)
        assertEquals(0, navigationCount)
        assertFalse(repository.observeSettings().first().onboardingCompleted)

        shouldFail = false
        controller.completeOnboarding { navigationCount++ }
        assertEquals(1, navigationCount)
        assertTrue(repository.observeSettings().first().onboardingCompleted)
    }

    @Test
    fun `should ignore repeated calls while save is in flight or already completed`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var saveCalls = 0
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false)) {
            override suspend fun setOnboardingCompleted(value: Boolean) {
                saveCalls++
                gate.await()
                super.setOnboardingCompleted(value)
            }
        }
        val controller = SharedOnboardingController(
            setOnboardingCompletedUseCase = SetOnboardingCompletedUseCase(repository)
        )
        var navigationCount = 0

        val firstJob = launch { controller.completeOnboarding { navigationCount++ } }
        val secondJob = launch { controller.completeOnboarding { navigationCount++ } }
        advanceUntilIdle()

        assertEquals(SharedOnboardingUiState.Saving, controller.uiState.value)
        assertEquals(1, saveCalls)

        gate.complete(Unit)
        firstJob.join()
        secondJob.join()

        controller.completeOnboarding { navigationCount++ }

        assertEquals(1, saveCalls)
        assertEquals(1, navigationCount)
    }
}
