@file:Suppress("TooManyFunctions")

package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readValue
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusDenied
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVAuthorizationStatusRestricted
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureTorchMode
import platform.AVFoundation.AVCaptureTorchModeOff
import platform.AVFoundation.AVCaptureTorchModeOn
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.hasTorch
import platform.AVFoundation.isTorchAvailable
import platform.AVFoundation.isTorchModeSupported
import platform.AVFoundation.requestAccessForMediaType
import platform.AVFoundation.torchMode
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryGetValue
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberGetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFBooleanFalse
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberSInt32Type
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectZero
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.numberWithInt
import platform.ImageIO.CGImagePropertyOrientation
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.CGImageSourceCreateWithURL
import platform.ImageIO.CGImageSourceRef
import platform.ImageIO.kCGImagePropertyOrientationUp
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceShouldCache
import platform.ImageIO.kCGImageSourceShouldCacheImmediately
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIView
import platform.Vision.VNBarcodeObservation
import platform.Vision.VNBarcodeSymbologyQR
import platform.Vision.VNDetectBarcodesRequest
import platform.Vision.VNDetectBarcodesRequestRevision1
import platform.Vision.VNImageRequestHandler
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create

@OptIn(ExperimentalForeignApi::class)
class IosSharedScannerPlatformServices : SharedScannerPlatformServices {
    override fun cameraPermissionStatus(): SharedCameraPermissionStatus =
        when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
            AVAuthorizationStatusAuthorized -> SharedCameraPermissionStatus.Granted
            AVAuthorizationStatusNotDetermined -> SharedCameraPermissionStatus.NotDetermined
            AVAuthorizationStatusDenied, AVAuthorizationStatusRestricted -> SharedCameraPermissionStatus.Denied
            else -> SharedCameraPermissionStatus.NotDetermined
        }

    override fun isCameraAvailable(): Boolean = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) != null

    override fun isTorchAvailable(): Boolean {
        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) ?: return false
        return device.hasTorch &&
            device.isTorchAvailable() &&
            device.isTorchModeSupported(AVCaptureTorchModeOn) &&
            device.isTorchModeSupported(AVCaptureTorchModeOff)
    }

    override fun openAppSettings(): Boolean {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return false
        val app = UIApplication.sharedApplication
        if (!app.canOpenURL(url)) return false
        app.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        return true
    }

    override fun vibrateShort() {
        IosHaptics.vibrateSuccess()
    }
}

@OptIn(ExperimentalForeignApi::class)
class IosSharedScannerHostBindings(private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter) : SharedScannerHostBindings {
    @Composable
    override fun ObserveLifecycle(onResume: () -> Unit, onPause: () -> Unit) {
        val currentOnResume by rememberUpdatedState(onResume)
        val currentOnPause by rememberUpdatedState(onPause)

        DisposableEffect(Unit) {
            val center = NSNotificationCenter.defaultCenter
            val resumeObserver = center.addObserverForName(
                name = UIApplicationDidBecomeActiveNotification,
                `object` = null,
                queue = null
            ) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    currentOnResume()
                }
            }
            val resignObserver = center.addObserverForName(
                name = UIApplicationWillResignActiveNotification,
                `object` = null,
                queue = null
            ) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    currentOnPause()
                }
            }
            val backgroundObserver = center.addObserverForName(
                name = UIApplicationDidEnterBackgroundNotification,
                `object` = null,
                queue = null
            ) { _ ->
                dispatch_async(dispatch_get_main_queue()) {
                    currentOnPause()
                }
            }

            onDispose {
                center.removeObserver(resumeObserver)
                center.removeObserver(resignObserver)
                center.removeObserver(backgroundObserver)
            }
        }
    }

    @Composable
    override fun rememberCameraPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
        val currentOnResult by rememberUpdatedState(onResult)
        return remember {
            {
                AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        currentOnResult(granted)
                    }
                }
            }
        }
    }

    @Composable
    override fun rememberImageScannerLauncher(onResult: (SharedImageScanResult) -> Unit): () -> Unit {
        val currentOnResult by rememberUpdatedState(onResult)
        val decodeScope = rememberCoroutineScope()
        val activeDelegate = remember { mutableStateOf<IosQrImagePickerDelegate?>(null) }

        return remember(decodeScope) {
            {
                val presenter = findTopIosViewController()
                if (presenter == null) {
                    currentOnResult(SharedImageScanResult.Cancelled)
                } else {
                    val configuration = PHPickerConfiguration().apply {
                        selectionLimit = 1
                        filter = PHPickerFilter.imagesFilter()
                    }
                    val picker = PHPickerViewController(configuration = configuration)
                    val delegate = IosQrImagePickerDelegate(
                        onFinished = { pickResult ->
                            activeDelegate.value = null
                            when (pickResult) {
                                IosImagePickResult.Cancelled -> currentOnResult(SharedImageScanResult.Cancelled)
                                is IosImagePickResult.Failed -> currentOnResult(SharedImageScanResult.Failed(pickResult.throwable))
                                is IosImagePickResult.LoadedFile -> {
                                    if (!decodeScope.isActive) {
                                        deleteTemporaryImportFile(pickResult.fileUrl)
                                    } else {
                                        decodeScope.launch {
                                            val scanResult = try {
                                                withContext(Dispatchers.Default) {
                                                    IosQrVisionDecoder.decodeFromFileUrl(pickResult.fileUrl)
                                                }
                                            } finally {
                                                deleteTemporaryImportFile(pickResult.fileUrl)
                                            }
                                            currentOnResult(scanResult)
                                        }
                                    }
                                }
                            }
                        }
                    )
                    activeDelegate.value = delegate
                    picker.delegate = delegate
                    presenter.presentViewController(picker, animated = true, completion = null)
                }
            }
        }
    }

    @Suppress("LongParameterList")
    @Composable
    override fun LiveCameraPreview(
        isTorchEnabled: Boolean,
        torchRequestId: Long,
        onQrCodeScanned: (String) -> Unit,
        onCameraUnavailable: () -> Unit,
        modifier: Modifier,
        onTorchStateChanged: (requestId: Long, isEnabled: Boolean, isAvailable: Boolean, failed: Boolean) -> Unit
    ) {
        val currentOnQrCodeScanned by rememberUpdatedState(onQrCodeScanned)
        val currentOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)
        val currentOnTorchStateChanged by rememberUpdatedState(onTorchStateChanged)
        val controller = remember(errorReporter) {
            IosLiveCameraSessionController(
                onQrDetected = { content -> currentOnQrCodeScanned(content) },
                errorReporter = errorReporter
            )
        }

        LaunchedEffect(controller) {
            if (!controller.start()) {
                currentOnCameraUnavailable()
            }
        }

        // Key on torchRequestId (not isTorchEnabled) so reverting UI state on failure does not re-send a camera command.
        LaunchedEffect(controller, torchRequestId) {
            controller.setTorchEnabled(requestId = torchRequestId, enabled = isTorchEnabled) { result ->
                currentOnTorchStateChanged(torchRequestId, result.isEnabled, result.isAvailable, !result.applied)
            }
        }

        DisposableEffect(controller) {
            onDispose {
                controller.stop()
            }
        }

        UIKitView(
            modifier = modifier,
            factory = { controller.createPreviewView() },
            onRelease = { controller.stop() }
        )
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal object IosQrVisionDecoder {
    const val MAX_IMPORT_IMAGE_PIXEL_SIZE = 2048
    const val FALLBACK_IMPORT_IMAGE_PIXEL_SIZE = 4096

    fun decodeFromFileUrl(
        url: NSURL,
        maxPixelSize: Int = MAX_IMPORT_IMAGE_PIXEL_SIZE,
        fallbackMaxPixelSize: Int = FALLBACK_IMPORT_IMAGE_PIXEL_SIZE
    ): SharedImageScanResult {
        val cfUrl = CFBridgingRetain(url)
            ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to bridge selected image URL"))
        val sourceOptions = createImageSourceOptions()
        return try {
            val source = CGImageSourceCreateWithURL(cfUrl.reinterpret(), sourceOptions)
                ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to open selected image file"))
            try {
                decodeFromImageSource(
                    source = source,
                    maxPixelSize = maxPixelSize,
                    fallbackMaxPixelSize = fallbackMaxPixelSize
                )
            } finally {
                CFRelease(source)
            }
        } finally {
            if (sourceOptions != null) {
                CFRelease(sourceOptions)
            }
            CFRelease(cfUrl)
        }
    }

    fun decodeFromImageData(
        data: NSData,
        maxPixelSize: Int = MAX_IMPORT_IMAGE_PIXEL_SIZE,
        fallbackMaxPixelSize: Int = FALLBACK_IMPORT_IMAGE_PIXEL_SIZE
    ): SharedImageScanResult {
        if (data.length.toInt() <= 0) {
            return SharedImageScanResult.Failed(IllegalStateException("Selected image data is empty"))
        }
        val cfData = CFBridgingRetain(data)
            ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to bridge selected image data"))
        val sourceOptions = createImageSourceOptions()
        return try {
            val source = CGImageSourceCreateWithData(cfData.reinterpret(), sourceOptions)
                ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to read selected image data"))
            try {
                decodeFromImageSource(
                    source = source,
                    maxPixelSize = maxPixelSize,
                    fallbackMaxPixelSize = fallbackMaxPixelSize
                )
            } finally {
                CFRelease(source)
            }
        } finally {
            if (sourceOptions != null) {
                CFRelease(sourceOptions)
            }
            CFRelease(cfData)
        }
    }

    internal fun createDownsampledCgImageFromFileUrl(url: NSURL, maxPixelSize: Int = MAX_IMPORT_IMAGE_PIXEL_SIZE): CGImageRef? {
        val cfUrl = CFBridgingRetain(url) ?: return null
        val sourceOptions = createImageSourceOptions()
        return try {
            val source = CGImageSourceCreateWithURL(cfUrl.reinterpret(), sourceOptions) ?: return null
            try {
                createDownsampledCgImage(source = source, maxPixelSize = maxPixelSize)
            } finally {
                CFRelease(source)
            }
        } finally {
            if (sourceOptions != null) {
                CFRelease(sourceOptions)
            }
            CFRelease(cfUrl)
        }
    }

    private fun decodeFromImageSource(source: CGImageSourceRef, maxPixelSize: Int, fallbackMaxPixelSize: Int): SharedImageScanResult {
        val firstResult = decodeDownsampledPass(source = source, maxPixelSize = maxPixelSize)
        if (firstResult != SharedImageScanResult.NoQrFound) {
            return firstResult
        }
        if (fallbackMaxPixelSize <= maxPixelSize || !hasLargerSourceDimension(source = source, thresholdPx = maxPixelSize)) {
            return firstResult
        }
        // First pass CGImage has already been released inside decodeDownsampledPass before allocating the bounded retry.
        return decodeDownsampledPass(source = source, maxPixelSize = fallbackMaxPixelSize)
    }

    private fun decodeDownsampledPass(source: CGImageSourceRef, maxPixelSize: Int): SharedImageScanResult {
        val cgImage = createDownsampledCgImage(source = source, maxPixelSize = maxPixelSize)
            ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to downsample selected image with ImageIO"))
        return try {
            // kCGImageSourceCreateThumbnailWithTransform already applies EXIF orientation to the thumbnail pixels.
            decodeFromCgImage(cgImage = cgImage, orientation = kCGImagePropertyOrientationUp)
        } finally {
            CGImageRelease(cgImage)
        }
    }

    private fun hasLargerSourceDimension(source: CGImageSourceRef, thresholdPx: Int): Boolean {
        val props = CGImageSourceCopyPropertiesAtIndex(source, 0u, null) ?: return true
        return try {
            val width = cfDictionaryIntValue(props, kCGImagePropertyPixelWidth)
            val height = cfDictionaryIntValue(props, kCGImagePropertyPixelHeight)
            if (width == null || height == null) {
                true
            } else {
                maxOf(width, height) > thresholdPx
            }
        } finally {
            CFRelease(props)
        }
    }

    private fun cfDictionaryIntValue(dict: CFDictionaryRef, key: CFStringRef?): Int? {
        if (key == null) return null
        val raw = CFDictionaryGetValue(dict, key) ?: return null
        return memScoped {
            val value = alloc<IntVar>()
            if (CFNumberGetValue(raw.reinterpret(), kCFNumberSInt32Type, value.ptr)) {
                value.value
            } else {
                null
            }
        }
    }

    private fun createDownsampledCgImage(source: CGImageSourceRef, maxPixelSize: Int): CGImageRef? {
        val options = createThumbnailOptions(maxPixelSize = maxPixelSize) ?: return null
        return try {
            CGImageSourceCreateThumbnailAtIndex(source, 0u, options)
        } finally {
            CFRelease(options)
        }
    }

    private fun createImageSourceOptions(): CFDictionaryRef? {
        val dict = CFDictionaryCreateMutable(
            allocator = null,
            capacity = 1,
            keyCallBacks = kCFTypeDictionaryKeyCallBacks.ptr,
            valueCallBacks = kCFTypeDictionaryValueCallBacks.ptr
        ) ?: return null
        CFDictionarySetValue(dict, kCGImageSourceShouldCache, kCFBooleanFalse)
        return dict
    }

    private fun createThumbnailOptions(maxPixelSize: Int): CFDictionaryRef? {
        val dict = CFDictionaryCreateMutable(
            allocator = null,
            capacity = 4,
            keyCallBacks = kCFTypeDictionaryKeyCallBacks.ptr,
            valueCallBacks = kCFTypeDictionaryValueCallBacks.ptr
        ) ?: return null
        val maxSizeNumber = CFBridgingRetain(NSNumber.numberWithInt(maxPixelSize))
        try {
            CFDictionarySetValue(dict, kCGImageSourceCreateThumbnailFromImageAlways, kCFBooleanTrue)
            CFDictionarySetValue(dict, kCGImageSourceCreateThumbnailWithTransform, kCFBooleanTrue)
            CFDictionarySetValue(dict, kCGImageSourceShouldCacheImmediately, kCFBooleanTrue)
            if (maxSizeNumber != null) {
                CFDictionarySetValue(dict, kCGImageSourceThumbnailMaxPixelSize, maxSizeNumber)
            }
            return dict
        } finally {
            if (maxSizeNumber != null) {
                CFRelease(maxSizeNumber)
            }
        }
    }

    fun decodeFromCgImage(
        cgImage: CGImageRef,
        orientation: CGImagePropertyOrientation = kCGImagePropertyOrientationUp
    ): SharedImageScanResult {
        val primary = performBarcodeRequest(
            cgImage = cgImage,
            orientation = orientation,
            revisionOverride = null
        )
        if (primary is SharedImageScanResult.Decoded) {
            return primary
        }
        val revision1Fallback = performBarcodeRequest(
            cgImage = cgImage,
            orientation = orientation,
            revisionOverride = VNDetectBarcodesRequestRevision1
        )
        return when {
            revision1Fallback is SharedImageScanResult.Decoded -> revision1Fallback
            primary is SharedImageScanResult.Failed && revision1Fallback == SharedImageScanResult.NoQrFound -> revision1Fallback
            else -> primary
        }
    }

    private fun performBarcodeRequest(
        cgImage: CGImageRef,
        orientation: CGImagePropertyOrientation,
        revisionOverride: ULong?
    ): SharedImageScanResult = runCatching {
        val request = VNDetectBarcodesRequest().apply {
            if (revisionOverride != null) {
                revision = revisionOverride
            }
            symbologies = listOf(VNBarcodeSymbologyQR)
        }
        val handler = VNImageRequestHandler(
            cGImage = cgImage,
            orientation = orientation,
            options = emptyMap<Any?, Any>()
        )
        val visionError = memScoped {
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()
            val performed = handler.performRequests(listOf(request), error = errorPtr.ptr)
            val nsError = errorPtr.value
            if (!performed || nsError != null) {
                formatVisionError(nsError)
            } else {
                null
            }
        }
        if (visionError != null) {
            return SharedImageScanResult.Failed(IllegalStateException(visionError))
        }
        val observations = request.results?.mapNotNull { it as? VNBarcodeObservation }.orEmpty()
        val payload = observations.firstOrNull()?.payloadStringValue?.trim()?.takeIf { it.isNotBlank() }
        if (payload != null) {
            SharedImageScanResult.Decoded(payload)
        } else {
            SharedImageScanResult.NoQrFound
        }
    }.getOrElse { error ->
        SharedImageScanResult.Failed(error)
    }

    private fun formatVisionError(nsError: NSError?): String = if (nsError != null) {
        "Vision QR decode failed: ${nsError.localizedDescription} (domain=${nsError.domain}, code=${nsError.code})"
    } else {
        "Vision QR decode failed without NSError details"
    }
}

internal sealed interface IosImagePickResult {
    data object Cancelled : IosImagePickResult

    data class LoadedFile(val fileUrl: NSURL) : IosImagePickResult

    data class Failed(val throwable: Throwable) : IosImagePickResult
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun copyPickerFileToTemporaryImport(sourceUrl: NSURL): IosImagePickResult {
    val fileManager = NSFileManager.defaultManager
    val extension = sourceUrl.pathExtension?.takeIf { it.isNotBlank() } ?: "img"
    val tempDirectory = NSURL.fileURLWithPath(NSTemporaryDirectory(), isDirectory = true)
    val destinationUrl = tempDirectory.URLByAppendingPathComponent("qrezzy-import-${NSUUID().UUIDString}.$extension")
        ?: return IosImagePickResult.Failed(IllegalStateException("Failed to create temporary import file URL"))

    return memScoped {
        val errorPtr = alloc<ObjCObjectVar<NSError?>>()
        val copied = fileManager.copyItemAtURL(srcURL = sourceUrl, toURL = destinationUrl, error = errorPtr.ptr)
        val nsError = errorPtr.value
        if (!copied || nsError != null) {
            deleteTemporaryImportFile(destinationUrl)
            IosImagePickResult.Failed(
                IllegalStateException(
                    "Failed to copy selected photo file: ${nsError?.localizedDescription ?: "unknown error"} " +
                        "(domain=${nsError?.domain}, code=${nsError?.code})"
                )
            )
        } else {
            IosImagePickResult.LoadedFile(destinationUrl)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun deleteTemporaryImportFile(fileUrl: NSURL) {
    NSFileManager.defaultManager.removeItemAtURL(fileUrl, error = null)
}

@OptIn(ExperimentalForeignApi::class)
private class IosQrImagePickerDelegate(private val onFinished: (IosImagePickResult) -> Unit) :
    NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(flag = true, completion = null)
        val result = didFinishPicking.firstOrNull() as? PHPickerResult
        if (result == null) {
            onFinished(IosImagePickResult.Cancelled)
            return
        }
        val provider = result.itemProvider
        if (!provider.hasItemConformingToTypeIdentifier(IOS_IMAGE_TYPE_IDENTIFIER)) {
            onFinished(
                IosImagePickResult.Failed(
                    IllegalStateException("Selected photo item does not conform to $IOS_IMAGE_TYPE_IDENTIFIER")
                )
            )
            return
        }
        provider.loadFileRepresentationForTypeIdentifier(IOS_IMAGE_TYPE_IDENTIFIER) { fileUrl, error ->
            // Copy synchronously before this callback returns because iOS deletes fileUrl upon return.
            val outcome = when {
                error != null -> IosImagePickResult.Failed(
                    IllegalStateException(
                        "Failed to load selected image: ${error.localizedDescription} " +
                            "(domain=${error.domain}, code=${error.code})"
                    )
                )

                fileUrl == null -> IosImagePickResult.Failed(
                    IllegalStateException("Selected photo returned no image file URL")
                )

                else -> copyPickerFileToTemporaryImport(fileUrl)
            }
            dispatch_async(dispatch_get_main_queue()) {
                onFinished(outcome)
            }
        }
    }
}

private const val IOS_IMAGE_TYPE_IDENTIFIER = "public.image"

@OptIn(ExperimentalForeignApi::class)
internal fun isQrMetadataTypeSupported(availableMetadataObjectTypes: List<*>?): Boolean =
    availableMetadataObjectTypes?.any { it == AVMetadataObjectTypeQRCode } == true

internal data class IosTorchApplyResult(val isEnabled: Boolean, val isAvailable: Boolean, val applied: Boolean)

@Suppress("LongParameterList", "TooGenericExceptionCaught")
internal fun applyIosTorchMode(
    requestedEnabled: Boolean,
    hasTorch: Boolean,
    isTorchAvailable: Boolean,
    isModeSupported: (AVCaptureTorchMode) -> Boolean,
    currentTorchEnabled: () -> Boolean,
    lockForConfiguration: () -> Boolean,
    setTorchMode: (AVCaptureTorchMode) -> Unit,
    unlockForConfiguration: () -> Unit,
    onError: (Throwable) -> Unit = {}
): IosTorchApplyResult {
    val targetMode = if (requestedEnabled) AVCaptureTorchModeOn else AVCaptureTorchModeOff
    val torchCanBeUsed = hasTorch && isTorchAvailable && isModeSupported(AVCaptureTorchModeOn)
    val initialEnabled = if (hasTorch) currentTorchEnabled() else false
    if (!hasTorch || !isTorchAvailable || !isModeSupported(targetMode)) {
        return IosTorchApplyResult(
            isEnabled = initialEnabled,
            isAvailable = torchCanBeUsed,
            applied = initialEnabled == requestedEnabled
        )
    }

    if (!lockForConfiguration()) {
        val actualEnabled = currentTorchEnabled()
        return IosTorchApplyResult(
            isEnabled = actualEnabled,
            isAvailable = torchCanBeUsed,
            applied = actualEnabled == requestedEnabled
        )
    }

    try {
        setTorchMode(targetMode)
    } catch (error: Throwable) {
        onError(error)
    } finally {
        unlockForConfiguration()
    }

    val actualEnabled = currentTorchEnabled()
    return IosTorchApplyResult(
        isEnabled = actualEnabled,
        isAvailable = torchCanBeUsed,
        applied = actualEnabled == requestedEnabled
    )
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosLiveCameraSessionController(
    private val onQrDetected: (String) -> Unit,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) : NSObject(),
    AVCaptureMetadataOutputObjectsDelegateProtocol {
    private val sessionQueue = dispatch_queue_create("software.mazur.qrezzy.camera", null)
    private var captureSession: AVCaptureSession? = null
    private var captureDevice: AVCaptureDevice? = null
    private var previewLayer: AVCaptureVideoPreviewLayer? = null
    private var previewView: IosCameraPreviewView? = null
    private var isStopped = false
    private var latestTorchRequestId = -1L

    fun createPreviewView(): UIView {
        val view = IosCameraPreviewView()
        previewView = view
        previewLayer?.let { layer ->
            view.attachPreviewLayer(layer)
        }
        return view
    }

    @Suppress("ReturnCount")
    fun start(): Boolean {
        val device = AVCaptureDevice.defaultDeviceWithMediaType(AVMediaTypeVideo) ?: return false
        val input = memScoped {
            val errorPtr = alloc<ObjCObjectVar<NSError?>>()
            val created = AVCaptureDeviceInput.deviceInputWithDevice(device, error = errorPtr.ptr)
            val nsError = errorPtr.value
            if (nsError != null) {
                errorReporter.recordException(
                    IllegalStateException(
                        "iOS camera input failed: ${nsError.localizedDescription} " +
                            "(domain=${nsError.domain}, code=${nsError.code})"
                    )
                )
            }
            created
        } ?: return false
        val session = AVCaptureSession().apply {
            // Video-only QR capture should not reconfigure the shared audio session or suppress haptics.
            automaticallyConfiguresApplicationAudioSession = false
        }
        if (!session.canAddInput(input)) return false
        session.addInput(input)

        val metadataOutput = AVCaptureMetadataOutput()
        if (!session.canAddOutput(metadataOutput)) return false
        session.addOutput(metadataOutput)
        if (!isQrMetadataTypeSupported(metadataOutput.availableMetadataObjectTypes)) {
            errorReporter.log("Scanner: iOS camera does not support QR metadata output")
            return false
        }
        metadataOutput.setMetadataObjectsDelegate(this, queue = dispatch_get_main_queue())
        metadataOutput.metadataObjectTypes = listOf(AVMetadataObjectTypeQRCode)

        val layer = AVCaptureVideoPreviewLayer.layerWithSession(session).apply {
            videoGravity = AVLayerVideoGravityResizeAspectFill
        }

        captureDevice = device
        captureSession = session
        previewLayer = layer
        previewView?.attachPreviewLayer(layer)
        isStopped = false
        IosHaptics.prepare()

        dispatch_async(sessionQueue) {
            if (!isStopped && !session.isRunning()) {
                session.startRunning()
            }
        }
        return true
    }

    fun setTorchEnabled(requestId: Long, enabled: Boolean, onResult: (IosTorchApplyResult) -> Unit) {
        latestTorchRequestId = requestId
        val device = captureDevice
        if (device == null) {
            if (enabled) {
                onResult(IosTorchApplyResult(isEnabled = false, isAvailable = false, applied = false))
            }
            return
        }
        dispatch_async(sessionQueue) {
            if (isStopped || requestId != latestTorchRequestId) return@dispatch_async
            val result = applyDeviceTorch(device = device, requestedEnabled = enabled)
            dispatch_async(dispatch_get_main_queue()) {
                if (!isStopped && requestId == latestTorchRequestId) {
                    onResult(result)
                }
            }
        }
    }

    fun stop() {
        if (isStopped) return
        isStopped = true
        latestTorchRequestId = -1L
        val session = captureSession
        val device = captureDevice
        captureSession = null
        captureDevice = null
        previewLayer = null
        previewView = null

        dispatch_async(sessionQueue) {
            if (device != null && device.hasTorch) {
                applyDeviceTorch(device = device, requestedEnabled = false)
            }
            if (session != null && session.isRunning()) {
                session.stopRunning()
            }
        }
    }

    private fun applyDeviceTorch(device: AVCaptureDevice, requestedEnabled: Boolean): IosTorchApplyResult = applyIosTorchMode(
        requestedEnabled = requestedEnabled,
        hasTorch = device.hasTorch,
        isTorchAvailable = device.isTorchAvailable(),
        isModeSupported = { mode -> device.isTorchModeSupported(mode) },
        currentTorchEnabled = { device.torchMode == AVCaptureTorchModeOn },
        lockForConfiguration = { lockDeviceForConfiguration(device) },
        setTorchMode = { mode -> device.torchMode = mode },
        unlockForConfiguration = { device.unlockForConfiguration() },
        onError = errorReporter::recordException
    )

    private fun lockDeviceForConfiguration(device: AVCaptureDevice): Boolean = memScoped {
        val errorPtr = alloc<ObjCObjectVar<NSError?>>()
        val locked = device.lockForConfiguration(errorPtr.ptr)
        val nsError = errorPtr.value
        if (!locked || nsError != null) {
            if (nsError != null) {
                errorReporter.recordException(
                    IllegalStateException(
                        "iOS torch lock failed: ${nsError.localizedDescription} " +
                            "(domain=${nsError.domain}, code=${nsError.code})"
                    )
                )
            }
            if (locked) {
                device.unlockForConfiguration()
            }
            false
        } else {
            true
        }
    }

    override fun captureOutput(output: AVCaptureOutput, didOutputMetadataObjects: List<*>, fromConnection: AVCaptureConnection) {
        if (isStopped) return
        val content = didOutputMetadataObjects
            .asSequence()
            .filterIsInstance<AVMetadataMachineReadableCodeObject>()
            .firstOrNull { it.type == AVMetadataObjectTypeQRCode }
            ?.stringValue
            ?.trim()
            .orEmpty()
        if (content.isNotBlank()) {
            onQrDetected(content)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private class IosCameraPreviewView : UIView(frame = CGRectZero.readValue()) {
    private var attachedLayer: AVCaptureVideoPreviewLayer? = null

    fun attachPreviewLayer(previewLayer: AVCaptureVideoPreviewLayer) {
        attachedLayer?.removeFromSuperlayer()
        attachedLayer = previewLayer
        previewLayer.frame = bounds
        layer.addSublayer(previewLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        attachedLayer?.frame = bounds
    }
}
