package software.mazur.qrezzy.feature.scanner

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.provider.Settings
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import software.mazur.qrezzy.composeapp.feature.scanner.SharedScannerDependencies
import software.mazur.qrezzy.composeapp.platform.SharedCameraPermissionStatus
import software.mazur.qrezzy.composeapp.platform.SharedImageScanResult
import software.mazur.qrezzy.composeapp.platform.SharedScannerHostBindings
import software.mazur.qrezzy.composeapp.platform.SharedScannerPlatformServices
import software.mazur.qrezzy.core.common.vibration.VibrationService
import software.mazur.qrezzy.core.qr.decoder.QrImageDecoder
import software.mazur.qrezzy.di.AndroidAppGraph
import software.mazur.qrezzy.feature.history.AndroidSharedErrorReporter
import software.mazur.qrezzy.feature.history.AndroidSharedFeedbackNotifier
import software.mazur.qrezzy.feature.scanner.analyzer.QrCodeAnalyzer

fun createAndroidSharedScannerDependencies(appGraph: AndroidAppGraph, context: Context): SharedScannerDependencies {
    val platformServices = AndroidSharedScannerPlatformServices(
        context = context,
        vibrationService = appGraph.vibrationService
    )
    return SharedScannerDependencies(
        createScannedQrUseCase = appGraph.createScannedQrUseCase,
        saveQrUseCase = appGraph.saveQrUseCase,
        observeAppSettingsUseCase = appGraph.observeAppSettingsUseCase,
        canSaveQrUseCase = appGraph.canSaveQrUseCase,
        getHistoryLimitStatusUseCase = appGraph.getHistoryLimitStatusUseCase,
        platformServices = platformServices,
        hostBindings = AndroidSharedScannerHostBindings(
            qrImageDecoder = appGraph.qrImageDecoder,
            onPermissionDenied = platformServices::markPermissionDenied
        ),
        feedbackNotifier = AndroidSharedFeedbackNotifier(context = context.applicationContext),
        errorReporter = AndroidSharedErrorReporter(crashReporter = appGraph.crashReporter)
    )
}

private class AndroidSharedScannerPlatformServices(private val context: Context, private val vibrationService: VibrationService) :
    SharedScannerPlatformServices {
    private var hasBeenDenied = false

    override fun cameraPermissionStatus(): SharedCameraPermissionStatus {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            hasBeenDenied = false
            return SharedCameraPermissionStatus.Granted
        }
        return if (hasBeenDenied) SharedCameraPermissionStatus.Denied else SharedCameraPermissionStatus.NotDetermined
    }

    override fun isCameraAvailable(): Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    override fun isTorchAvailable(): Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    override fun openAppSettings(): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    override fun vibrateShort() {
        vibrationService.vibrateShort()
    }

    fun markPermissionDenied() {
        hasBeenDenied = true
    }
}

private class AndroidSharedScannerHostBindings(private val qrImageDecoder: QrImageDecoder, private val onPermissionDenied: () -> Unit) :
    SharedScannerHostBindings {
    @Composable
    override fun ObserveLifecycle(onResume: () -> Unit, onPause: () -> Unit) {
        val lifecycleOwner = LocalLifecycleOwner.current
        val currentOnResume by rememberUpdatedState(onResume)
        val currentOnPause by rememberUpdatedState(onPause)

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> currentOnResume()
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> currentOnPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    @Composable
    override fun rememberCameraPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
        val currentOnResult by rememberUpdatedState(onResult)
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (!isGranted) onPermissionDenied()
            currentOnResult(isGranted)
        }
        return remember(launcher) {
            { launcher.launch(Manifest.permission.CAMERA) }
        }
    }

    @Composable
    override fun rememberImageScannerLauncher(onResult: (SharedImageScanResult) -> Unit): () -> Unit {
        val currentOnResult by rememberUpdatedState(onResult)
        val decodeScope = rememberCoroutineScope()
        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri == null) {
                currentOnResult(SharedImageScanResult.Cancelled)
                return@rememberLauncherForActivityResult
            }
            decodeScope.launch {
                val scanResult = withContext(Dispatchers.Default) {
                    try {
                        val decoded = qrImageDecoder.decode(uri)?.trim()
                        if (decoded.isNullOrBlank()) {
                            SharedImageScanResult.NoQrFound
                        } else {
                            SharedImageScanResult.Decoded(decoded)
                        }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Throwable) {
                        SharedImageScanResult.Failed(error)
                    }
                }
                currentOnResult(scanResult)
            }
        }
        return remember(launcher) {
            {
                launchImagePicker(
                    launch = { launcher.launch("image/*") },
                    onFailure = { error -> currentOnResult(SharedImageScanResult.Failed(error)) }
                )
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
        val lifecycleOwner = LocalLifecycleOwner.current
        val currentOnQrCodeScanned by rememberUpdatedState(onQrCodeScanned)
        val currentOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)
        var camera by remember { mutableStateOf<Camera?>(null) }
        var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
        var previewUseCase by remember { mutableStateOf<Preview?>(null) }
        var imageAnalysisUseCase by remember { mutableStateOf<ImageAnalysis?>(null) }
        var qrCodeAnalyzer by remember { mutableStateOf<QrCodeAnalyzer?>(null) }
        val isDisposed = remember { AtomicBoolean(false) }

        AndroidView(
            modifier = modifier,
            factory = { previewContext ->
                val container = FrameLayout(previewContext).apply {
                    clipChildren = true
                    clipToPadding = true
                    setBackgroundColor(Color.TRANSPARENT)
                }
                val previewView = PreviewView(previewContext).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    setBackgroundColor(Color.TRANSPARENT)
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                container.addView(previewView)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(previewContext)

                cameraProviderFuture.addListener(
                    {
                        if (isDisposed.get()) return@addListener
                        val provider = runCatching { cameraProviderFuture.get() }.getOrNull()
                        if (provider == null) {
                            currentOnCameraUnavailable()
                            return@addListener
                        }
                        val preview = Preview.Builder()
                            .build()
                            .also { cameraPreview -> cameraPreview.surfaceProvider = previewView.surfaceProvider }
                        val analyzer = QrCodeAnalyzer { content ->
                            currentOnQrCodeScanned(content)
                        }
                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { analysis ->
                                analysis.setAnalyzer(
                                    ContextCompat.getMainExecutor(previewContext),
                                    analyzer
                                )
                            }

                        cameraProvider = provider
                        previewUseCase = preview
                        imageAnalysisUseCase = imageAnalysis
                        qrCodeAnalyzer = analyzer

                        val boundCamera = runCatching {
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        }.getOrNull()

                        if (boundCamera == null) {
                            currentOnCameraUnavailable()
                        } else {
                            camera = boundCamera
                        }
                    },
                    ContextCompat.getMainExecutor(previewContext)
                )

                container
            }
        )

        LaunchedEffect(camera, isTorchEnabled) {
            camera?.cameraControl?.enableTorch(isTorchEnabled)
        }

        DisposableEffect(lifecycleOwner) {
            isDisposed.set(false)
            onDispose {
                isDisposed.set(true)
                camera?.cameraControl?.enableTorch(false)
                imageAnalysisUseCase?.clearAnalyzer()
                val provider = cameraProvider
                val preview = previewUseCase
                val imageAnalysis = imageAnalysisUseCase
                if (provider != null && preview != null && imageAnalysis != null) {
                    provider.unbind(preview, imageAnalysis)
                }
                qrCodeAnalyzer?.close()
                camera = null
                cameraProvider = null
                previewUseCase = null
                imageAnalysisUseCase = null
                qrCodeAnalyzer = null
            }
        }
    }
}

internal fun launchImagePicker(launch: () -> Unit, onFailure: (Throwable) -> Unit) {
    try {
        launch()
    } catch (exception: ActivityNotFoundException) {
        onFailure(exception)
    }
}
