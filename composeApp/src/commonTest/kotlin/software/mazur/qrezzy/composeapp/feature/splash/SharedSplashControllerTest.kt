package software.mazur.qrezzy.composeapp.feature.splash

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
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

    @Test
    fun `should resolve splash on fresh install without persisting intro shown before intro is displayed`() = runTest {
        val repository = FakeAppSettingsRepository(initialSettings = null)
        val controller = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        assertEquals(SharedStartupUiState.Loading, controller.uiState.value)

        controller.resolveInitialDestination()

        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.SPLASH),
            controller.uiState.value
        )
        val persisted = repository.observeSettings().first()
        assertFalse(persisted.introShown)
        assertFalse(persisted.onboardingCompleted)

        // If startup is interrupted before the intro is displayed, the next launch still shows the intro.
        val nextLaunchController = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        nextLaunchController.resolveInitialDestination()
        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.SPLASH),
            nextLaunchController.uiState.value
        )
    }

    @Test
    fun `should route directly to home after interrupted first launch once intro was shown`() = runTest {
        val repository = FakeAppSettingsRepository(initialSettings = null)
        val firstLaunchController = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        firstLaunchController.resolveInitialDestination()
        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.SPLASH),
            firstLaunchController.uiState.value
        )

        val splashController = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
            setIntroShownUseCase = SetIntroShownUseCase(repository)
        )
        splashController.markIntroShown()

        val relaunchController = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )
        relaunchController.resolveInitialDestination()

        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.HOME),
            relaunchController.uiState.value
        )
        val persisted = repository.observeSettings().first()
        assertTrue(persisted.introShown)
        assertFalse(persisted.onboardingCompleted)
    }

    @Test
    fun `should route returning upgraded user directly to home even when intro flag is false`() = runTest {
        val repository = FakeAppSettingsRepository(
            initialSettings = AppSettings(onboardingCompleted = true, introShown = false)
        )
        val controller = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        controller.resolveInitialDestination()

        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.HOME),
            controller.uiState.value
        )
    }

    @Test
    fun `should surface error record exception and recover on retry when persisting intro shown fails`() = runTest {
        var shouldFail = true
        val recordedErrors = mutableListOf<Throwable>()
        val errorReporter = object : SharedErrorReporter {
            override fun log(message: String) = Unit

            override fun recordException(throwable: Throwable) {
                recordedErrors += throwable
            }
        }
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings()) {
            override suspend fun setIntroShown(value: Boolean) {
                if (shouldFail) {
                    error("Failed to persist intro flag")
                }
                super.setIntroShown(value)
            }
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
            setIntroShownUseCase = SetIntroShownUseCase(repository),
            errorReporter = errorReporter
        )
        val destinations = mutableListOf<SharedStartDestination>()

        controller.markIntroShown()
        assertEquals(SharedSplashUiState.Error, controller.uiState.value)
        assertEquals(1, recordedErrors.size)
        assertFalse(repository.observeSettings().first().introShown)

        shouldFail = false
        controller.checkStartDestination { destinations += it }
        assertEquals(listOf(SharedStartDestination.ONBOARDING), destinations)
        assertTrue(repository.observeSettings().first().introShown)
        assertFalse(repository.observeSettings().first().onboardingCompleted)
    }

    @Test
    fun `should preserve coroutine cancellation when marking intro shown`() = runTest {
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings()) {
            override suspend fun setIntroShown(value: Boolean): Unit = throw CancellationException("Intro persist cancelled")
        }
        val controller = SharedSplashController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
            setIntroShownUseCase = SetIntroShownUseCase(repository)
        )

        assertFailsWith<CancellationException> {
            controller.markIntroShown()
        }
        assertFalse(repository.observeSettings().first().introShown)
    }

    @Test
    fun `should surface error and recover on retry when reading settings fails during startup`() = runTest {
        var shouldFail = true
        val recordedErrors = mutableListOf<Throwable>()
        val errorReporter = object : SharedErrorReporter {
            override fun log(message: String) = Unit

            override fun recordException(throwable: Throwable) {
                recordedErrors += throwable
            }
        }
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(onboardingCompleted = true)) {
            override fun observeSettings(): Flow<AppSettings> = if (shouldFail) {
                flow { error("Database read failed") }
            } else {
                super.observeSettings()
            }
        }
        val controller = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
            errorReporter = errorReporter
        )

        controller.resolveInitialDestination()
        assertEquals(SharedStartupUiState.Error, controller.uiState.value)
        assertEquals(1, recordedErrors.size)

        shouldFail = false
        controller.resolveInitialDestination()
        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.HOME),
            controller.uiState.value
        )
    }

    @Test
    fun `should ignore repeated startup calls while resolution is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var initializeCalls = 0
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings(introShown = true)) {
            override suspend fun initializeSettingsIfNeeded(language: AppLanguage) {
                initializeCalls++
                gate.await()
                super.initializeSettingsIfNeeded(language)
            }
        }
        val controller = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        val firstJob = launch { controller.resolveInitialDestination() }
        val secondJob = launch { controller.resolveInitialDestination() }
        advanceUntilIdle()

        assertEquals(SharedStartupUiState.Loading, controller.uiState.value)
        assertEquals(1, initializeCalls)

        gate.complete(Unit)
        firstJob.join()
        secondJob.join()

        controller.resolveInitialDestination()

        assertEquals(1, initializeCalls)
        assertEquals(
            SharedStartupUiState.Ready(SharedInitialRootDestination.HOME),
            controller.uiState.value
        )
    }

    @Test
    fun `should preserve coroutine cancellation during startup resolution`() = runTest {
        val repository = object : FakeAppSettingsRepository(initialSettings = AppSettings()) {
            override suspend fun initializeSettingsIfNeeded(language: AppLanguage): Unit = throw CancellationException("Startup cancelled")
        }
        val controller = SharedStartupController(
            initializeAppSettingsUseCase = InitializeAppSettingsUseCase(repository),
            observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository)
        )

        assertFailsWith<CancellationException> {
            controller.resolveInitialDestination()
        }
    }
}
