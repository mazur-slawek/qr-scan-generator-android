package software.mazur.qrezzy.composeapp.feature.scanner

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiEvent
import software.mazur.qrezzy.composeapp.feature.scanner.model.SharedScannerUiState.Mode
import software.mazur.qrezzy.composeapp.platform.SharedCameraPermissionStatus
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedImageScanResult
import software.mazur.qrezzy.composeapp.platform.SharedScannerPlatformServices
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.repository.QrRepository
import software.mazur.qrezzy.domain.qr.usecase.CreateScannedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.HistoryLimit
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository
import software.mazur.qrezzy.test.FakeQrRepository
import software.mazur.qrezzy.test.FakeTimeProvider
import software.mazur.qrezzy.test.createQr

@OptIn(ExperimentalCoroutinesApi::class)
class SharedScannerControllerTest {
    @Test
    fun `should set mode to scanning when start scanning and camera is available`() = runTest {
        val controller = createController()

        controller.onStartScanning()

        assertEquals(Mode.Scanning, controller.uiState.value.mode)
        assertTrue(controller.uiState.value.isScanning)
    }

    @Test
    fun `should emit CameraUnavailable and stay idle when camera is unavailable`() = runTest {
        val platformServices = FakeScannerPlatformServices(cameraAvailable = false, torchAvailable = false)
        val controller = createController(platformServices = platformServices)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        runCurrent()

        assertEquals(Mode.Idle, controller.uiState.value.mode)
        assertFalse(controller.uiState.value.isTorchSupported)
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.CameraUnavailable), events)
    }

    @Test
    fun `should ignore blank qr content`() = runTest {
        val qrRepository = FakeQrRepository()
        val platformServices = FakeScannerPlatformServices()
        val controller = createController(qrRepository = qrRepository, platformServices = platformServices)

        controller.onStartScanning()
        controller.onQrCodeScanned("   ")
        runCurrent()

        assertEquals(Mode.Scanning, controller.uiState.value.mode)
        assertNull(controller.uiState.value.detectedQr)
        assertTrue(qrRepository.savedItems.isEmpty())
        assertEquals(0, platformServices.vibrationCount)
    }

    @Test
    fun `should set detected qr and ignore repeated detections while dialog is open`() = runTest {
        val controller = createController()

        controller.onStartScanning()
        controller.onQrCodeScanned("https://qrezzy.app")
        controller.onQrCodeScanned("https://second-qr.example")
        runCurrent()

        val detectedQr = controller.uiState.value.detectedQr
        assertEquals(Mode.Idle, controller.uiState.value.mode)
        assertEquals("https://qrezzy.app", detectedQr?.content)
        assertEquals(QrType.URL, detectedQr?.type)
        assertEquals(QrSource.SCANNED, detectedQr?.source)
    }

    @Test
    fun `should auto save scanned qr when auto save is enabled`() = runTest {
        val qrRepository = FakeQrRepository()
        val settingsRepository = FakeAppSettingsRepository(initialSettings = AppSettings(autoSaveScans = true))
        val controller = createController(qrRepository = qrRepository, settingsRepository = settingsRepository)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onQrCodeScanned("https://qrezzy.app")
        runCurrent()

        assertEquals(1, qrRepository.savedItems.size)
        assertEquals("https://qrezzy.app", qrRepository.savedItems.first().content)
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.QrSaved), events)
    }

    @Test
    fun `should manually save scanned qr when auto save is disabled`() = runTest {
        val qrRepository = FakeQrRepository()
        val settingsRepository = FakeAppSettingsRepository(initialSettings = AppSettings(autoSaveScans = false))
        val controller = createController(qrRepository = qrRepository, settingsRepository = settingsRepository)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onQrCodeScanned("WIFI:T:WPA;S:Office;P:Secret;;")
        runCurrent()
        assertTrue(qrRepository.savedItems.isEmpty())
        assertEquals(QrType.WIFI, controller.uiState.value.detectedQr?.type)

        controller.onSaveScannedQrClick()
        runCurrent()

        assertEquals(1, qrRepository.savedItems.size)
        assertEquals("WIFI:T:WPA;S:Office;P:Secret;;", qrRepository.savedItems.first().content)
        assertNull(controller.uiState.value.detectedQr)
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.QrSaved), events)
    }

    @Test
    fun `should not auto save scanned qr when history limit is reached`() = runTest {
        val qrRepository = FakeQrRepository(initialItems = List(50) { index -> createQr(id = index.toLong()) })
        val settingsRepository = FakeAppSettingsRepository(
            initialSettings = AppSettings(autoSaveScans = true, historyLimit = HistoryLimit.ITEMS_50)
        )
        val controller = createController(qrRepository = qrRepository, settingsRepository = settingsRepository)

        controller.onStartScanning()
        controller.onQrCodeScanned("https://qrezzy.app")
        runCurrent()

        assertTrue(qrRepository.savedItems.isEmpty())
        assertTrue(controller.uiState.value.isSaveBlockedByHistoryLimit)
        assertTrue(controller.uiState.value.showHistoryLimitReachedPopup)
    }

    @Test
    fun `should vibrate only when vibration setting is enabled`() = runTest {
        val enabledServices = FakeScannerPlatformServices()
        val enabledController = createController(
            settingsRepository = FakeAppSettingsRepository(initialSettings = AppSettings(vibrationEnabled = true)),
            platformServices = enabledServices
        )
        enabledController.onStartScanning()
        enabledController.onQrCodeScanned("https://qrezzy.app")
        runCurrent()
        assertEquals(1, enabledServices.vibrationCount)

        val disabledServices = FakeScannerPlatformServices()
        val disabledController = createController(
            settingsRepository = FakeAppSettingsRepository(initialSettings = AppSettings(vibrationEnabled = false)),
            platformServices = disabledServices
        )
        disabledController.onStartScanning()
        disabledController.onQrCodeScanned("https://qrezzy.app")
        runCurrent()
        assertEquals(0, disabledServices.vibrationCount)
    }

    @Test
    fun `should toggle torch while scanning and stop torch on pause`() = runTest {
        val controller = createController()

        controller.onTorchClick()
        assertFalse(controller.uiState.value.isTorchEnabled)

        controller.onStartScanning()
        controller.onTorchClick()
        assertTrue(controller.uiState.value.isTorchEnabled)

        controller.onLifecyclePause()
        assertEquals(Mode.Idle, controller.uiState.value.mode)
        assertFalse(controller.uiState.value.isTorchEnabled)
    }

    @Test
    fun `should emit TorchUnavailable when torch is not supported`() = runTest {
        val platformServices = FakeScannerPlatformServices(cameraAvailable = true, torchAvailable = false)
        val controller = createController(platformServices = platformServices)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onTorchClick()
        runCurrent()

        assertFalse(controller.uiState.value.isTorchEnabled)
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.TorchUnavailable), events)
    }

    @Test
    fun `should sync ui torch state and emit TorchUnavailable when hardware torch fails to apply`() = runTest {
        val controller = createController()
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onTorchClick()
        assertTrue(controller.uiState.value.isTorchEnabled)

        controller.onTorchStateChanged(
            requestId = controller.uiState.value.torchRequestId,
            isEnabled = false,
            isAvailable = false,
            failed = true
        )
        runCurrent()

        assertFalse(controller.uiState.value.isTorchEnabled)
        assertFalse(controller.uiState.value.isTorchSupported)
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.TorchUnavailable), events)
    }

    @Test
    fun `should ignore stale torch response after newer torch toggle`() = runTest {
        val controller = createController()
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()

        // Enable torch, then immediately disable it before the enable confirmation returns.
        controller.onTorchClick()
        val enableRequestId = controller.uiState.value.torchRequestId
        assertTrue(controller.uiState.value.isTorchEnabled)

        controller.onTorchClick()
        val disableRequestId = controller.uiState.value.torchRequestId
        assertFalse(controller.uiState.value.isTorchEnabled)
        assertTrue(disableRequestId > enableRequestId)

        // Late response for the earlier ON request must not flip state back to enabled or emit failure.
        controller.onTorchStateChanged(
            requestId = enableRequestId,
            isEnabled = true,
            isAvailable = true,
            failed = false
        )
        runCurrent()

        assertFalse(controller.uiState.value.isTorchEnabled)
        assertEquals(disableRequestId, controller.uiState.value.torchRequestId)
        assertTrue(events.isEmpty())

        // Latest response is applied normally.
        controller.onTorchStateChanged(
            requestId = disableRequestId,
            isEnabled = false,
            isAvailable = true,
            failed = false
        )
        runCurrent()
        assertFalse(controller.uiState.value.isTorchEnabled)
        assertTrue(controller.uiState.value.isTorchSupported)
    }

    @Test
    fun `should recover from camera permission denial after granting in settings`() = runTest {
        val platformServices = FakeScannerPlatformServices(permissionStatus = SharedCameraPermissionStatus.Denied)
        val controller = createController(platformServices = platformServices)

        controller.onPermissionDenied()
        assertEquals(Mode.PermissionDenied, controller.uiState.value.mode)

        controller.onOpenAppSettingsClick()
        assertEquals(1, platformServices.openSettingsCalls)

        controller.onLifecyclePause()
        assertEquals(Mode.PermissionDenied, controller.uiState.value.mode)

        // Returning without granting keeps PermissionDenied.
        controller.onLifecycleResume()
        assertEquals(Mode.PermissionDenied, controller.uiState.value.mode)

        // Returning after granting recovers cleanly to Idle.
        platformServices.permissionStatus = SharedCameraPermissionStatus.Granted
        controller.onLifecycleResume()
        assertEquals(Mode.Idle, controller.uiState.value.mode)
    }

    @Test
    fun `should ignore cancelled image picker and emit NoQrFoundInImage when image has no qr`() = runTest {
        val controller = createController()
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onImageScanResult(SharedImageScanResult.Cancelled)
        runCurrent()
        assertTrue(events.isEmpty())
        assertNull(controller.uiState.value.detectedQr)

        controller.onImageScanResult(SharedImageScanResult.NoQrFound)
        runCurrent()
        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.NoQrFoundInImage), events)
        assertNull(controller.uiState.value.detectedQr)

        controller.onImageScanResult(SharedImageScanResult.Decoded("tel:+48123456789"))
        runCurrent()
        assertEquals(QrType.PHONE, controller.uiState.value.detectedQr?.type)
        assertEquals("tel:+48123456789", controller.uiState.value.detectedQr?.content)
    }

    @Test
    fun `should emit ImageScanFailed and keep scanner open and usable when image decoding or picker fails`() = runTest {
        val errorReporter = RecordingErrorReporter()
        val controller = createController(errorReporter = errorReporter)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        assertTrue(controller.uiState.value.isScanning)

        val decodeError = IllegalStateException("Vision QR decode failed (code=-1)")
        controller.onImageScanResult(SharedImageScanResult.Failed(decodeError))
        runCurrent()

        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.ImageScanFailed), events)
        assertEquals(listOf<Throwable>(decodeError), errorReporter.exceptions)
        assertNull(controller.uiState.value.detectedQr)
        assertTrue(controller.uiState.value.isScanning)

        // Live scanning continues to work after a picker or decode failure.
        controller.onQrCodeScanned("https://qrezzy.app")
        runCurrent()
        assertEquals("https://qrezzy.app", controller.uiState.value.detectedQr?.content)
    }

    @Test
    fun `should emit QrSaveFailed and record exception when auto save fails`() = runTest {
        val errorReporter = RecordingErrorReporter()
        val controller = createController(
            qrRepository = FailingQrRepository(),
            settingsRepository = FakeAppSettingsRepository(initialSettings = AppSettings(autoSaveScans = true)),
            errorReporter = errorReporter
        )
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onQrCodeScanned("https://qrezzy.app")
        runCurrent()

        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.QrSaveFailed), events)
        assertEquals(1, errorReporter.exceptions.size)
    }

    @Test
    fun `should emit QrSaveFailed and record exception when manual save fails`() = runTest {
        val errorReporter = RecordingErrorReporter()
        val controller = createController(qrRepository = FailingQrRepository(), errorReporter = errorReporter)
        val events = mutableListOf<SharedScannerUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            controller.events.collect { events += it }
        }

        controller.onStartScanning()
        controller.onQrCodeScanned("https://qrezzy.app")
        runCurrent()
        controller.onSaveScannedQrClick()
        runCurrent()

        assertEquals(listOf<SharedScannerUiEvent>(SharedScannerUiEvent.QrSaveFailed), events)
        assertEquals(1, errorReporter.exceptions.size)
    }

    private fun TestScope.createController(
        qrRepository: QrRepository = FakeQrRepository(),
        settingsRepository: FakeAppSettingsRepository = FakeAppSettingsRepository(),
        platformServices: FakeScannerPlatformServices = FakeScannerPlatformServices(),
        errorReporter: SharedErrorReporter = RecordingErrorReporter()
    ): SharedScannerController {
        val observeAppSettingsUseCase = ObserveAppSettingsUseCase(settingsRepository)
        val getHistoryLimitStatusUseCase = GetHistoryLimitStatusUseCase(
            qrRepository = qrRepository,
            observeAppSettingsUseCase = observeAppSettingsUseCase
        )
        return SharedScannerController(
            scope = backgroundScope,
            createScannedQrUseCase = CreateScannedQrUseCase(FakeTimeProvider()),
            saveQrUseCase = SaveQrUseCase(qrRepository),
            observeAppSettingsUseCase = observeAppSettingsUseCase,
            canSaveQrUseCase = CanSaveQrUseCase(getHistoryLimitStatusUseCase),
            getHistoryLimitStatusUseCase = getHistoryLimitStatusUseCase,
            platformServices = platformServices,
            errorReporter = errorReporter
        )
    }

    private class FakeScannerPlatformServices(
        var permissionStatus: SharedCameraPermissionStatus = SharedCameraPermissionStatus.Granted,
        var cameraAvailable: Boolean = true,
        var torchAvailable: Boolean = true,
        var openSettingsSucceeds: Boolean = true
    ) : SharedScannerPlatformServices {
        var vibrationCount = 0
            private set
        var openSettingsCalls = 0
            private set

        override fun cameraPermissionStatus(): SharedCameraPermissionStatus = permissionStatus

        override fun isCameraAvailable(): Boolean = cameraAvailable

        override fun isTorchAvailable(): Boolean = torchAvailable

        override fun openAppSettings(): Boolean {
            openSettingsCalls++
            return openSettingsSucceeds
        }

        override fun vibrateShort() {
            vibrationCount++
        }
    }

    private class FailingQrRepository : FakeQrRepository() {
        override suspend fun save(item: Qr): Long = error("Save failed")
    }

    private class RecordingErrorReporter : SharedErrorReporter {
        val exceptions = mutableListOf<Throwable>()

        override fun log(message: String) = Unit

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }
    }
}
