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
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readValue
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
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
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.ImageIO.CGImagePropertyOrientation
import platform.ImageIO.kCGImagePropertyOrientationDown
import platform.ImageIO.kCGImagePropertyOrientationDownMirrored
import platform.ImageIO.kCGImagePropertyOrientationLeft
import platform.ImageIO.kCGImagePropertyOrientationLeftMirrored
import platform.ImageIO.kCGImagePropertyOrientationRight
import platform.ImageIO.kCGImagePropertyOrientationRightMirrored
import platform.ImageIO.kCGImagePropertyOrientationUp
import platform.ImageIO.kCGImagePropertyOrientationUpMirrored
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
import platform.UIKit.UIImage
import platform.UIKit.UIImageOrientation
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
                                is IosImagePickResult.Loaded -> {
                                    decodeScope.launch {
                                        val scanResult = withContext(Dispatchers.Default) {
                                            IosQrVisionDecoder.decodeFromImageData(pickResult.data)
                                        }
                                        currentOnResult(scanResult)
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
    fun decodeFromImageData(data: NSData): SharedImageScanResult {
        if (data.length.toInt() <= 0) {
            return SharedImageScanResult.Failed(IllegalStateException("Selected image data is empty"))
        }
        val image = UIImage.imageWithData(data)
            ?: return SharedImageScanResult.Failed(IllegalStateException("Failed to decode selected image into UIImage"))
        val cgImage = image.CGImage
            ?: return SharedImageScanResult.Failed(IllegalStateException("Selected UIImage does not contain a CGImage"))
        return decodeFromCgImage(
            cgImage = cgImage,
            orientation = image.imageOrientation.toCgImagePropertyOrientation()
        )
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
        return if (revision1Fallback is SharedImageScanResult.Decoded) {
            revision1Fallback
        } else {
            primary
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

private fun UIImageOrientation.toCgImagePropertyOrientation(): CGImagePropertyOrientation = when (this) {
    UIImageOrientation.UIImageOrientationUp -> kCGImagePropertyOrientationUp
    UIImageOrientation.UIImageOrientationDown -> kCGImagePropertyOrientationDown
    UIImageOrientation.UIImageOrientationLeft -> kCGImagePropertyOrientationLeft
    UIImageOrientation.UIImageOrientationRight -> kCGImagePropertyOrientationRight
    UIImageOrientation.UIImageOrientationUpMirrored -> kCGImagePropertyOrientationUpMirrored
    UIImageOrientation.UIImageOrientationDownMirrored -> kCGImagePropertyOrientationDownMirrored
    UIImageOrientation.UIImageOrientationLeftMirrored -> kCGImagePropertyOrientationLeftMirrored
    UIImageOrientation.UIImageOrientationRightMirrored -> kCGImagePropertyOrientationRightMirrored
}

private sealed interface IosImagePickResult {
    data object Cancelled : IosImagePickResult

    data class Loaded(val data: NSData) : IosImagePickResult

    data class Failed(val throwable: Throwable) : IosImagePickResult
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
        provider.loadDataRepresentationForTypeIdentifier(IOS_IMAGE_TYPE_IDENTIFIER) { data, error ->
            val outcome = when {
                error != null -> IosImagePickResult.Failed(
                    IllegalStateException(
                        "Failed to load selected image: ${error.localizedDescription} " +
                            "(domain=${error.domain}, code=${error.code})"
                    )
                )

                data == null || data.length.toInt() <= 0 -> IosImagePickResult.Failed(
                    IllegalStateException("Selected photo returned empty image data")
                )

                else -> IosImagePickResult.Loaded(data)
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
