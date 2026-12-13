package software.mazur.qrezzy.composeapp.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFoundation.AVCaptureTorchMode
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVMetadataObjectTypeEAN13Code
import platform.AVFoundation.AVMetadataObjectTypeQRCode

@OptIn(ExperimentalForeignApi::class)
class IosSharedScannerPlatformServicesTest {
    @Test
    fun `should verify QR metadata support before assigning metadataObjectTypes`() {
        assertFalse(isQrMetadataTypeSupported(null))
        assertFalse(isQrMetadataTypeSupported(emptyList<Any>()))
        assertFalse(isQrMetadataTypeSupported(listOf(AVMetadataObjectTypeEAN13Code)))
        assertTrue(isQrMetadataTypeSupported(listOf(AVMetadataObjectTypeEAN13Code, AVMetadataObjectTypeQRCode)))
    }

    @Test
    fun `should report camera and torch unavailable on iOS simulator`() {
        val services = IosSharedScannerPlatformServices()
        assertFalse(services.isCameraAvailable())
        assertFalse(services.isTorchAvailable())
    }

    @Test
    fun `should skip lock and report failure when torch is unavailable or mode unsupported`() {
        var lockCalls = 0
        var setCalls = 0
        var unlockCalls = 0

        val unavailableResult = applyIosTorchMode(
            requestedEnabled = true,
            hasTorch = true,
            isTorchAvailable = false,
            isModeSupported = { true },
            currentTorchEnabled = { false },
            lockForConfiguration = {
                lockCalls++
                true
            },
            setTorchMode = { setCalls++ },
            unlockForConfiguration = { unlockCalls++ }
        )

        assertFalse(unavailableResult.applied)
        assertFalse(unavailableResult.isEnabled)
        assertFalse(unavailableResult.isAvailable)
        assertEquals(0, lockCalls)
        assertEquals(0, setCalls)
        assertEquals(0, unlockCalls)

        val unsupportedModeResult = applyIosTorchMode(
            requestedEnabled = true,
            hasTorch = true,
            isTorchAvailable = true,
            isModeSupported = { mode -> mode == AVCaptureTorchModeOff },
            currentTorchEnabled = { false },
            lockForConfiguration = {
                lockCalls++
                true
            },
            setTorchMode = { setCalls++ },
            unlockForConfiguration = { unlockCalls++ }
        )

        assertFalse(unsupportedModeResult.applied)
        assertFalse(unsupportedModeResult.isEnabled)
        assertFalse(unsupportedModeResult.isAvailable)
        assertEquals(0, lockCalls)
        assertEquals(0, setCalls)
        assertEquals(0, unlockCalls)
    }

    @Test
    fun `should release configuration lock on every path including setTorchMode failure`() {
        var torchOn = false
        var lockCalls = 0
        var unlockCalls = 0
        var appliedMode: AVCaptureTorchMode? = null

        val success = applyIosTorchMode(
            requestedEnabled = true,
            hasTorch = true,
            isTorchAvailable = true,
            isModeSupported = { true },
            currentTorchEnabled = { torchOn },
            lockForConfiguration = {
                lockCalls++
                true
            },
            setTorchMode = { mode ->
                appliedMode = mode
                torchOn = (mode == AVCaptureTorchModeOn)
            },
            unlockForConfiguration = { unlockCalls++ }
        )

        assertTrue(success.applied)
        assertTrue(success.isEnabled)
        assertTrue(success.isAvailable)
        assertEquals(AVCaptureTorchModeOn, appliedMode)
        assertEquals(1, lockCalls)
        assertEquals(1, unlockCalls)

        val errors = mutableListOf<Throwable>()
        val failedSet = applyIosTorchMode(
            requestedEnabled = false,
            hasTorch = true,
            isTorchAvailable = true,
            isModeSupported = { true },
            currentTorchEnabled = { torchOn },
            lockForConfiguration = {
                lockCalls++
                true
            },
            setTorchMode = { error("Torch hardware failure") },
            unlockForConfiguration = { unlockCalls++ },
            onError = { errors += it }
        )

        // Lock was still released via finally, error recorded, and UI sync reflects actual hardware state (still ON).
        assertFalse(failedSet.applied)
        assertTrue(failedSet.isEnabled)
        assertEquals(1, errors.size)
        assertEquals(2, lockCalls)
        assertEquals(2, unlockCalls)

        val failedLock = applyIosTorchMode(
            requestedEnabled = false,
            hasTorch = true,
            isTorchAvailable = true,
            isModeSupported = { true },
            currentTorchEnabled = { torchOn },
            lockForConfiguration = {
                lockCalls++
                false
            },
            setTorchMode = { error("Should not run when lock fails") },
            unlockForConfiguration = { unlockCalls++ }
        )

        assertFalse(failedLock.applied)
        assertTrue(failedLock.isEnabled)
        assertEquals(3, lockCalls)
        assertEquals(2, unlockCalls)
    }
}
