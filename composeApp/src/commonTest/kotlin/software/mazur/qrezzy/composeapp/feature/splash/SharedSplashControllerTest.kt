package software.mazur.qrezzy.composeapp.feature.splash

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SharedSplashControllerTest {
    @Test
    fun `should route to onboarding when onboarding is not completed`() = runTest {
        val repository = FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false))
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        val destinations = mutableListOf<SharedStartDestination>()

        controller.checkStartDestination { destinations += it }

        assertEquals(listOf(SharedStartDestination.ONBOARDING), destinations)
    }

    @Test
    fun `should route to home when onboarding is already completed`() = runTest {
        val repository = FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = true))
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        val destinations = mutableListOf<SharedStartDestination>()

        controller.checkStartDestination { destinations += it }

        assertEquals(listOf(SharedStartDestination.HOME), destinations)
    }

    @Test
    fun `should initialize settings before observing start destination`() = runTest {
        val calls = mutableListOf<String>()
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false)) {
            override suspend fun initializeSettingsIfNeeded(language: AppLanguage) {
                calls += "initialize"
                super.initializeSettingsIfNeeded(language)
            }

            override fun observeSettings(): Flow<AppSettings> {
                calls += "observe"
                return super.observeSettings()
            }
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        controller.checkStartDestination {}

        assertEquals(listOf("initialize", "observe"), calls)
    }

    @Test
    fun `should surface error and recover on retry when settings initialization fails`() = runTest {
        var shouldFail = true
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = true)) {
            override suspend fun initializeSettingsIfNeeded(language: AppLanguage) {
                if (shouldFail) {
                    error("Database init failed")
                }
                super.initializeSettingsIfNeeded(language)
            }
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        val destinations = mutableListOf<SharedStartDestination>()

        controller.checkStartDestination { destinations += it }
        assertEquals(SharedSplashUiState.Error, controller.uiState.value)
        assertEquals(emptyList(), destinations)

        shouldFail = false
        controller.checkStartDestination { destinations += it }
        assertEquals(listOf(SharedStartDestination.HOME), destinations)
    }

    @Test
    fun `should surface error and recover on retry when settings observation fails`() = runTest {
        var shouldFail = true
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = false)) {
            override fun observeSettings(): Flow<AppSettings> = if (shouldFail) {
                flow { error("Database read failed") }
            } else {
                super.observeSettings()
            }
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        val destinations = mutableListOf<SharedStartDestination>()

        controller.checkStartDestination { destinations += it }
        assertEquals(SharedSplashUiState.Error, controller.uiState.value)
        assertEquals(emptyList(), destinations)

        shouldFail = false
        controller.checkStartDestination { destinations += it }
        assertEquals(listOf(SharedStartDestination.ONBOARDING), destinations)
    }

    @Test
    fun `should ignore repeated calls while check is in flight or already navigated`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var initializeCalls = 0
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = true)) {
            override suspend fun initializeSettingsIfNeeded(language: AppLanguage) {
                initializeCalls++
                gate.await()
                super.initializeSettingsIfNeeded(language)
            }
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        val destinations = mutableListOf<SharedStartDestination>()

        val firstJob = launch { controller.checkStartDestination { destinations += it } }
        val secondJob = launch { controller.checkStartDestination { destinations += it } }
        advanceUntilIdle()

        assertEquals(SharedSplashUiState.Checking, controller.uiState.value)
        assertEquals(1, initializeCalls)

        gate.complete(Unit)
        firstJob.join()
        secondJob.join()

        controller.checkStartDestination { destinations += it }

        assertEquals(1, initializeCalls)
        assertEquals(listOf(SharedStartDestination.HOME), destinations)
    }
}
