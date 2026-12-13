package software.mazur.qrezzy.composeapp.feature.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.settings.model.SharedSettingsUiEvent
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedSettingsPlatformServices
import software.mazur.qrezzy.domain.qr.usecase.ClearHistoryUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetHistorySummaryUseCase
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppLanguageUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppThemeUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAutoSaveScansUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetHistoryLimitUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetVibrationEnabledUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.createQr

@OptIn(ExperimentalCoroutinesApi::class)
class SharedSettingsControllerTest {
    @Test
    fun `should save language and apply locale when language is selected`() = runTest {
        val platformServices = FakeSettingsPlatformServices()
        val controller = createController(platformServices = platformServices)
        collectState(controller)
        runCurrent()

        controller.onLanguageSelected(AppLanguage.POLISH)
        runCurrent()

        assertEquals(AppLanguage.POLISH, controller.uiState.value.language)
        assertEquals(listOf(AppLanguage.POLISH), platformServices.appliedLanguages)
    }

    @Test
    fun `should save theme when theme is selected`() = runTest {
        val controller = createController()
        collectState(controller)
        runCurrent()

        controller.onThemeSelected(AppTheme.DARK)
        runCurrent()

        assertEquals(AppTheme.DARK, controller.uiState.value.theme)
    }

    @Test
    fun `should emit auto save enabled and disabled events`() = runTest {
        val controller = createController()
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onAutoSaveScansChanged(true)
        runCurrent()
        assertTrue(controller.uiState.value.autoSaveScans)

        controller.onAutoSaveScansChanged(false)
        runCurrent()
        assertFalse(controller.uiState.value.autoSaveScans)
        assertEquals(
            listOf<SharedSettingsUiEvent>(
                SharedSettingsUiEvent.AutoSaveEnabled,
                SharedSettingsUiEvent.AutoSaveDisabled
            ),
            events
        )
    }

    @Test
    fun `should emit vibration events and vibrate only when enabled`() = runTest {
        val platformServices = FakeSettingsPlatformServices()
        val controller = createController(
            settingsRepository = FakeAppSettingsRepository(AppSettings(vibrationEnabled = false)),
            platformServices = platformServices
        )
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onVibrationEnabledChanged(true)
        runCurrent()
        assertTrue(controller.uiState.value.vibrationEnabled)
        assertEquals(1, platformServices.vibrationCount)

        controller.onVibrationEnabledChanged(false)
        runCurrent()
        assertFalse(controller.uiState.value.vibrationEnabled)
        assertEquals(1, platformServices.vibrationCount)
        assertEquals(
            listOf<SharedSettingsUiEvent>(
                SharedSettingsUiEvent.VibrationEnabled,
                SharedSettingsUiEvent.VibrationDisabled
            ),
            events
        )
    }

    @Test
    fun `should show history limit popup when selected limit is reached`() = runTest {
        val qrRepository = FakeQrRepository(
            initialItems = List(50) { index -> createQr(id = index.toLong() + 1L) }
        )
        val controller = createController(qrRepository = qrRepository)
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onHistoryLimitSelected(HistoryLimit.ITEMS_50)
        runCurrent()

        assertEquals(HistoryLimit.ITEMS_50, controller.uiState.value.historyLimit)
        assertTrue(controller.uiState.value.showHistoryLimitReachedPopup)
        assertEquals(listOf<SharedSettingsUiEvent>(SharedSettingsUiEvent.HistoryLimitChanged), events)
    }

    @Test
    fun `should preserve history on cancel and clear history on confirm`() = runTest {
        val qrRepository = FakeQrRepository(
            initialItems = listOf(createQr(id = 1L, createdAt = 1_000L), createQr(id = 2L, createdAt = 2_000L))
        )
        val controller = createController(qrRepository = qrRepository)
        val events = collectEvents(controller)
        collectState(controller)
        controller.refreshHistorySummary()
        runCurrent()

        assertEquals(2, controller.uiState.value.historyItemsCount)

        controller.onClearHistoryClick()
        runCurrent()
        assertTrue(controller.uiState.value.showClearHistoryDialog)

        controller.onClearHistoryDialogDismissed()
        runCurrent()
        assertFalse(controller.uiState.value.showClearHistoryDialog)
        assertFalse(qrRepository.deletedAll)

        controller.onClearHistoryClick()
        controller.onClearHistoryConfirmed()
        runCurrent()

        assertTrue(qrRepository.deletedAll)
        assertFalse(controller.uiState.value.showClearHistoryDialog)
        assertEquals(0, controller.uiState.value.historyItemsCount)
        assertEquals(listOf<SharedSettingsUiEvent>(SharedSettingsUiEvent.HistoryCleared), events)
    }

    @Test
    fun `should emit clear history failed when repository delete fails`() = runTest {
        val failingQrRepository = object : FakeQrRepository(initialItems = listOf(createQr(id = 1L))) {
            override suspend fun deleteAll() {
                error("Delete failed")
            }
        }
        val controller = createController(qrRepository = failingQrRepository)
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onClearHistoryClick()
        controller.onClearHistoryConfirmed()
        runCurrent()

        assertFalse(controller.uiState.value.showClearHistoryDialog)
        assertEquals(listOf<SharedSettingsUiEvent>(SharedSettingsUiEvent.ClearHistoryFailed), events)
    }

    @Test
    fun `should emit history cleared even when follow-up summary or limit reads fail`() = runTest {
        val qrRepository = object : FakeQrRepository(initialItems = listOf(createQr(id = 1L))) {
            override suspend fun getCount(): Int = error("Count refresh failed")

            override suspend fun getLatestCreatedAt(): Long? = error("Latest timestamp refresh failed")
        }
        val errorReporter = RecordingErrorReporter()
        val controller = createController(qrRepository = qrRepository, errorReporter = errorReporter)
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onClearHistoryClick()
        controller.onClearHistoryConfirmed()
        runCurrent()

        assertTrue(qrRepository.deletedAll)
        assertFalse(controller.uiState.value.showClearHistoryDialog)
        assertEquals(0, controller.uiState.value.historyItemsCount)
        assertFalse(controller.uiState.value.showHistoryLimitReachedPopup)
        assertEquals(listOf<SharedSettingsUiEvent>(SharedSettingsUiEvent.HistoryCleared), events)
        assertEquals(2, errorReporter.exceptions.size)
    }

    @Test
    fun `should preserve coroutine cancellation during clear history and follow-up refresh`() = runTest {
        val cancelledDeleteRepo = object : FakeQrRepository(initialItems = listOf(createQr(id = 1L))) {
            override suspend fun deleteAll(): Unit = throw CancellationException("Cancelled delete")
        }
        val deleteErrorReporter = RecordingErrorReporter()
        val deleteController = createController(qrRepository = cancelledDeleteRepo, errorReporter = deleteErrorReporter)
        val deleteEvents = collectEvents(deleteController)
        collectState(deleteController)
        runCurrent()

        deleteController.onClearHistoryClick()
        deleteController.onClearHistoryConfirmed()
        runCurrent()

        assertTrue(deleteEvents.isEmpty())
        assertTrue(deleteErrorReporter.exceptions.isEmpty())

        val cancelledRefreshRepo = object : FakeQrRepository(initialItems = listOf(createQr(id = 1L))) {
            override suspend fun getCount(): Int = throw CancellationException("Cancelled refresh")
        }
        val refreshErrorReporter = RecordingErrorReporter()
        val refreshController = createController(qrRepository = cancelledRefreshRepo, errorReporter = refreshErrorReporter)
        val refreshEvents = collectEvents(refreshController)
        collectState(refreshController)
        runCurrent()

        refreshController.onClearHistoryClick()
        refreshController.onClearHistoryConfirmed()
        runCurrent()

        assertTrue(cancelledRefreshRepo.deletedAll)
        assertTrue(refreshEvents.isEmpty())
        assertTrue(refreshErrorReporter.exceptions.isEmpty())
    }

    @Test
    fun `should surface read error and recover on retry`() = runTest {
        var shouldFail = true
        val repository = object : FakeAppSettingsRepository(AppSettings(theme = AppTheme.DARK)) {
            override fun observeSettings(): Flow<AppSettings> = if (shouldFail) {
                flow { error("Settings DB failure") }
            } else {
                super.observeSettings()
            }
        }
        val controller = createController(settingsRepository = repository)
        collectState(controller)
        runCurrent()

        assertTrue(controller.uiState.value.hasReadError)
        assertFalse(controller.uiState.value.isLoading)

        shouldFail = false
        controller.onRetryLoad()
        runCurrent()

        assertFalse(controller.uiState.value.hasReadError)
        assertEquals(AppTheme.DARK, controller.uiState.value.theme)
    }

    @Test
    fun `should emit explicit unavailable events when platform actions cannot execute`() = runTest {
        val platformServices = FakeSettingsPlatformServices(
            canOpenSettings = false,
            canOpenUrl = false,
            canSendEmail = false,
            canRateApp = false
        )
        val controller = createController(platformServices = platformServices)
        val events = collectEvents(controller)
        collectState(controller)
        runCurrent()

        controller.onOpenAppSettingsClick()
        controller.onOpenExternalUrlClick("https://buymeacoffee.com/slawek_mazur")
        controller.onSendEmailClick("slawek.mazur.software@gmail.com", "QREZZY support")
        controller.onOpenStoreRatingClick()
        runCurrent()

        assertEquals(
            listOf<SharedSettingsUiEvent>(
                SharedSettingsUiEvent.OpenAppSettingsUnavailable,
                SharedSettingsUiEvent.ExternalLinkUnavailable,
                SharedSettingsUiEvent.EmailUnavailable,
                SharedSettingsUiEvent.StoreRatingUnavailable
            ),
            events
        )
    }

    private fun TestScope.createController(
        qrRepository: FakeQrRepository = FakeQrRepository(),
        settingsRepository: FakeAppSettingsRepository = FakeAppSettingsRepository(),
        platformServices: FakeSettingsPlatformServices = FakeSettingsPlatformServices(),
        errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
    ): SharedSettingsController {
        val observeAppSettingsUseCase = ObserveAppSettingsUseCase(settingsRepository)
        return SharedSettingsController(
            observeAppSettingsUseCase = observeAppSettingsUseCase,
            setAppLanguageUseCase = SetAppLanguageUseCase(settingsRepository),
            setAppThemeUseCase = SetAppThemeUseCase(settingsRepository),
            setAutoSaveScansUseCase = SetAutoSaveScansUseCase(settingsRepository),
            setVibrationEnabledUseCase = SetVibrationEnabledUseCase(settingsRepository),
            setHistoryLimitUseCase = SetHistoryLimitUseCase(settingsRepository),
            getHistoryLimitStatusUseCase = GetHistoryLimitStatusUseCase(
                qrRepository = qrRepository,
                observeAppSettingsUseCase = observeAppSettingsUseCase
            ),
            getHistorySummaryUseCase = GetHistorySummaryUseCase(qrRepository),
            clearHistoryUseCase = ClearHistoryUseCase(qrRepository),
            platformServices = platformServices,
            scope = backgroundScope,
            errorReporter = errorReporter
        )
    }

    private fun TestScope.collectState(controller: SharedSettingsController) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.uiState.collect {}
        }
    }

    private fun TestScope.collectEvents(controller: SharedSettingsController): MutableList<SharedSettingsUiEvent> {
        val events = mutableListOf<SharedSettingsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }
        return events
    }

    private class FakeSettingsPlatformServices(
        private val canOpenSettings: Boolean = true,
        private val canOpenUrl: Boolean = true,
        private val canSendEmail: Boolean = true,
        private val canRateApp: Boolean = true
    ) : SharedSettingsPlatformServices {
        override val appVersionName: String = "2.0.1"
        val appliedLanguages = mutableListOf<AppLanguage>()
        var vibrationCount = 0
            private set

        override fun applyLanguage(language: AppLanguage) {
            appliedLanguages += language
        }

        override fun vibrateShort() {
            vibrationCount++
        }

        override fun openAppSettings(): Boolean = canOpenSettings

        override fun openExternalUrl(url: String): Boolean = canOpenUrl

        override fun sendEmail(address: String, subject: String): Boolean = canSendEmail

        override fun shareText(text: String, chooserTitle: String): Boolean = true

        override fun openStoreRating(): Boolean = canRateApp
    }

    private class RecordingErrorReporter : SharedErrorReporter {
        val exceptions = mutableListOf<Throwable>()

        override fun log(message: String) = Unit

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }
    }
}
