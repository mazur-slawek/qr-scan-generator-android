package software.mazur.qrezzy.composeapp.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.coroutines.test.runTest
import platform.AVFoundation.AVCaptureTorchMode
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVMetadataObjectTypeEAN13Code
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextSetInterpolationQuality
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGInterpolationNone
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.numberWithInt
import platform.Foundation.writeToURL
import platform.ImageIO.CGImageDestinationAddImage
import platform.ImageIO.CGImageDestinationCreateWithURL
import platform.ImageIO.CGImageDestinationFinalize
import platform.ImageIO.kCGImagePropertyOrientation
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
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

    @Test
    fun `should copy picker file before source disappears and clean up temporary file`() = runTest {
        val payload = "https://qrezzy.app/file-lifetime"
        val rendered = renderQrPayload(payload)
        val sourceUrl = createTempFileUrl("source", "png")
        assertTrue(rendered.pngData.writeToURL(sourceUrl, atomically = true))

        val copiedResult = copyPickerFileToTemporaryImport(sourceUrl)
        assertTrue(copiedResult is IosImagePickResult.LoadedFile, "Expected LoadedFile copy result")
        val copiedUrl = copiedResult.fileUrl

        // Simulate iOS deleting the picker-provided file URL immediately after the callback returns.
        deleteTemporaryImportFile(sourceUrl)
        val fileManager = NSFileManager.defaultManager
        assertFalse(fileManager.fileExistsAtPath(sourceUrl.path!!))
        assertTrue(fileManager.fileExistsAtPath(copiedUrl.path!!))

        try {
            val downsampled = IosQrVisionDecoder.createDownsampledCgImageFromFileUrl(copiedUrl)
            assertNotNull(downsampled)
            CGImageRelease(downsampled)

            if (IosQrRoundTripVerifier.probeDecoderBackend()) {
                val decoded = IosQrVisionDecoder.decodeFromFileUrl(copiedUrl)
                assertEquals(SharedImageScanResult.Decoded(payload), decoded)
            }
        } finally {
            deleteTemporaryImportFile(copiedUrl)
        }
        assertFalse(fileManager.fileExistsAtPath(copiedUrl.path!!))
    }

    @Test
    fun `should downsample large photo and preserve EXIF orientation and decode small QR within large photo`() = runTest {
        val backendAvailable = IosQrRoundTripVerifier.probeDecoderBackend()

        // 1. Large photo (4096x3072) with centered QR.
        val largePayload = "https://qrezzy.app/large-photo"
        val largeQr = renderQrPayload(largePayload)
        val largePhotoUrl = createTempFileUrl("large-photo", "jpg")
        try {
            writeComposedJpeg(
                destinationUrl = largePhotoUrl,
                canvasWidth = 4096,
                canvasHeight = 3072,
                qrCgImage = requireNotNull(largeQr.uiImage.CGImage),
                qrX = 1448,
                qrY = 936,
                qrSize = 1200,
                exifOrientation = EXIF_ORIENTATION_UP
            )
            val downsampled = IosQrVisionDecoder.createDownsampledCgImageFromFileUrl(largePhotoUrl)
            assertNotNull(downsampled)
            try {
                val width = CGImageGetWidth(downsampled).toInt()
                val height = CGImageGetHeight(downsampled).toInt()
                assertTrue(
                    maxOf(width, height) <= IosQrVisionDecoder.MAX_IMPORT_IMAGE_PIXEL_SIZE,
                    "Expected downsampled photo <= ${IosQrVisionDecoder.MAX_IMPORT_IMAGE_PIXEL_SIZE}, got ${width}x$height"
                )
            } finally {
                CGImageRelease(downsampled)
            }
            if (backendAvailable) {
                assertEquals(
                    SharedImageScanResult.Decoded(largePayload),
                    IosQrVisionDecoder.decodeFromFileUrl(largePhotoUrl)
                )
            }
        } finally {
            deleteTemporaryImportFile(largePhotoUrl)
        }

        // 2. Rotated photo (1600x1200 raw pixels tagged with EXIF Orientation 6 = Right / 90 deg CW).
        val rotatedPayload = "https://qrezzy.app/rotated-photo"
        val rotatedQr = renderQrPayload(rotatedPayload)
        val rotatedPhotoUrl = createTempFileUrl("rotated-photo", "jpg")
        try {
            writeComposedJpeg(
                destinationUrl = rotatedPhotoUrl,
                canvasWidth = 1600,
                canvasHeight = 1200,
                qrCgImage = requireNotNull(rotatedQr.uiImage.CGImage),
                qrX = 400,
                qrY = 200,
                qrSize = 800,
                exifOrientation = EXIF_ORIENTATION_RIGHT
            )
            val downsampled = IosQrVisionDecoder.createDownsampledCgImageFromFileUrl(rotatedPhotoUrl)
            assertNotNull(downsampled)
            try {
                val width = CGImageGetWidth(downsampled).toInt()
                val height = CGImageGetHeight(downsampled).toInt()
                // EXIF orientation 6 rotates 1600x1200 landscape into 1200x1600 portrait.
                assertTrue(height > width, "Expected EXIF orientation transform to rotate 1600x1200 into portrait, got ${width}x$height")
            } finally {
                CGImageRelease(downsampled)
            }
            if (backendAvailable) {
                assertEquals(
                    SharedImageScanResult.Decoded(rotatedPayload),
                    IosQrVisionDecoder.decodeFromFileUrl(rotatedPhotoUrl)
                )
            }
        } finally {
            deleteTemporaryImportFile(rotatedPhotoUrl)
        }

        // 3. Small QR (420x420) placed off-center inside a large 4096x3072 photo.
        val smallQrPayload = "https://qrezzy.app/small-qr-in-large-photo"
        val smallQr = renderQrPayload(smallQrPayload)
        val smallQrPhotoUrl = createTempFileUrl("small-qr-photo", "jpg")
        try {
            writeComposedJpeg(
                destinationUrl = smallQrPhotoUrl,
                canvasWidth = 4096,
                canvasHeight = 3072,
                qrCgImage = requireNotNull(smallQr.uiImage.CGImage),
                qrX = 3200,
                qrY = 2200,
                qrSize = 420,
                exifOrientation = EXIF_ORIENTATION_UP
            )
            val downsampled = IosQrVisionDecoder.createDownsampledCgImageFromFileUrl(smallQrPhotoUrl)
            assertNotNull(downsampled)
            try {
                val width = CGImageGetWidth(downsampled).toInt()
                val height = CGImageGetHeight(downsampled).toInt()
                assertTrue(maxOf(width, height) <= IosQrVisionDecoder.MAX_IMPORT_IMAGE_PIXEL_SIZE)
            } finally {
                CGImageRelease(downsampled)
            }
            if (backendAvailable) {
                assertEquals(
                    SharedImageScanResult.Decoded(smallQrPayload),
                    IosQrVisionDecoder.decodeFromFileUrl(smallQrPhotoUrl)
                )
            }
        } finally {
            deleteTemporaryImportFile(smallQrPhotoUrl)
        }
    }

    @Test
    fun `should retry dense and compact QR in large photo with bounded higher-resolution pass`() = runTest {
        val backendAvailable = IosQrRoundTripVerifier.probeDecoderBackend()

        // Dense long-URL QR in a 420x420 region inside a 4096x3072 photo: 2048 px first pass misses it,
        // bounded 4096 px retry decodes the exact payload.
        val denseLongUrl = "https://example.com/" + "a".repeat(1100)
        val denseQr = renderQrPayload(denseLongUrl)
        val denseInLargePhotoUrl = createTempFileUrl("dense-in-large-photo", "jpg")
        try {
            writeComposedJpeg(
                destinationUrl = denseInLargePhotoUrl,
                canvasWidth = 4096,
                canvasHeight = 3072,
                qrCgImage = requireNotNull(denseQr.uiImage.CGImage),
                qrX = 1838,
                qrY = 1326,
                qrSize = 420,
                exifOrientation = EXIF_ORIENTATION_UP
            )
            val fallbackDownsampled = IosQrVisionDecoder.createDownsampledCgImageFromFileUrl(
                url = denseInLargePhotoUrl,
                maxPixelSize = IosQrVisionDecoder.FALLBACK_IMPORT_IMAGE_PIXEL_SIZE
            )
            assertNotNull(fallbackDownsampled)
            try {
                val width = CGImageGetWidth(fallbackDownsampled).toInt()
                val height = CGImageGetHeight(fallbackDownsampled).toInt()
                assertTrue(maxOf(width, height) <= IosQrVisionDecoder.FALLBACK_IMPORT_IMAGE_PIXEL_SIZE)
            } finally {
                CGImageRelease(fallbackDownsampled)
            }
            if (backendAvailable) {
                // Single-pass 2048 px misses the dense QR in a 420x420 patch; two-pass production decode recovers it.
                assertEquals(
                    SharedImageScanResult.NoQrFound,
                    IosQrVisionDecoder.decodeFromFileUrl(
                        url = denseInLargePhotoUrl,
                        maxPixelSize = IosQrVisionDecoder.MAX_IMPORT_IMAGE_PIXEL_SIZE,
                        fallbackMaxPixelSize = IosQrVisionDecoder.MAX_IMPORT_IMAGE_PIXEL_SIZE
                    )
                )
                assertEquals(
                    SharedImageScanResult.Decoded(denseLongUrl),
                    IosQrVisionDecoder.decodeFromFileUrl(denseInLargePhotoUrl)
                )
            }
        } finally {
            deleteTemporaryImportFile(denseInLargePhotoUrl)
        }

        // Denser small QR (224x224) inside a 4096x3072 photo recovered by the bounded 4096 px retry.
        val compactUrl = "https://qrezzy.app/dense-small-qr?ref=ios-import-check&v=2"
        val compactQr = renderQrPayload(compactUrl)
        val tinyQrPhotoUrl = createTempFileUrl("tiny-qr-photo", "jpg")
        try {
            writeComposedJpeg(
                destinationUrl = tinyQrPhotoUrl,
                canvasWidth = 4096,
                canvasHeight = 3072,
                qrCgImage = requireNotNull(compactQr.uiImage.CGImage),
                qrX = 1936,
                qrY = 1424,
                qrSize = 224,
                exifOrientation = EXIF_ORIENTATION_UP
            )
            if (backendAvailable) {
                assertEquals(
                    SharedImageScanResult.Decoded(compactUrl),
                    IosQrVisionDecoder.decodeFromFileUrl(tinyQrPhotoUrl)
                )
            }
        } finally {
            deleteTemporaryImportFile(tinyQrPhotoUrl)
        }
    }

    private suspend fun renderQrPayload(payload: String): IosQrPayload {
        val result = IosSharedQrRenderer().renderResult(content = payload, style = QrStyle(), sizePx = 512)
        assertTrue(result is SharedQrRenderResult.Success)
        return requireNotNull(result.image.platformPayload as? IosQrPayload)
    }

    private fun createTempFileUrl(prefix: String, extension: String): NSURL {
        val tempDir = NSURL.fileURLWithPath(NSTemporaryDirectory(), isDirectory = true)
        return requireNotNull(tempDir.URLByAppendingPathComponent("qrezzy-test-$prefix-${NSUUID().UUIDString}.$extension"))
    }

    @Suppress("LongParameterList")
    private fun writeComposedJpeg(
        destinationUrl: NSURL,
        canvasWidth: Int,
        canvasHeight: Int,
        qrCgImage: CGImageRef,
        qrX: Int,
        qrY: Int,
        qrSize: Int,
        exifOrientation: Int
    ) {
        val colorSpace = requireNotNull(CGColorSpaceCreateDeviceRGB())
        val context = CGBitmapContextCreate(
            data = null,
            width = canvasWidth.toULong(),
            height = canvasHeight.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = (canvasWidth * 4).toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value
        )
        CGColorSpaceRelease(colorSpace)
        requireNotNull(context)

        val composed = try {
            CGContextSetRGBFillColor(context, 0.85, 0.88, 0.92, 1.0)
            CGContextFillRect(context, CGRectMake(0.0, 0.0, canvasWidth.toDouble(), canvasHeight.toDouble()))
            CGContextSetInterpolationQuality(context, kCGInterpolationNone)
            CGContextDrawImage(
                context,
                CGRectMake(qrX.toDouble(), qrY.toDouble(), qrSize.toDouble(), qrSize.toDouble()),
                qrCgImage
            )
            requireNotNull(CGBitmapContextCreateImage(context))
        } finally {
            CGContextRelease(context)
        }

        val cfUrl = requireNotNull(CFBridgingRetain(destinationUrl))
        val jpegUti = requireNotNull(CFStringCreateWithCString(null, "public.jpeg", kCFStringEncodingUTF8))
        val props = requireNotNull(
            CFDictionaryCreateMutable(
                allocator = null,
                capacity = 1,
                keyCallBacks = kCFTypeDictionaryKeyCallBacks.ptr,
                valueCallBacks = kCFTypeDictionaryValueCallBacks.ptr
            )
        )
        val orientationNumber = requireNotNull(CFBridgingRetain(NSNumber.numberWithInt(exifOrientation)))
        try {
            CFDictionarySetValue(props, kCGImagePropertyOrientation, orientationNumber)
            val destination = requireNotNull(
                CGImageDestinationCreateWithURL(cfUrl.reinterpret(), jpegUti, 1u, null)
            )
            try {
                CGImageDestinationAddImage(destination, composed, props)
                assertTrue(CGImageDestinationFinalize(destination), "Failed to finalize test JPEG")
            } finally {
                CFRelease(destination)
            }
        } finally {
            CFRelease(orientationNumber)
            CFRelease(props)
            CFRelease(jpegUti)
            CFRelease(cfUrl)
            CGImageRelease(composed)
        }
    }

    private companion object {
        const val EXIF_ORIENTATION_UP = 1
        const val EXIF_ORIENTATION_RIGHT = 6
    }
}
