package software.mazur.qrezzy.composeapp.platform

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSLog
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.writeToURL
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetChangeRequest
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
class IosSharedQrActions : SharedQrActions {
    override suspend fun shareQr(image: SharedQrRenderedImage, fileName: String): Boolean = withContext(Dispatchers.Main) {
        val payload = image.platformPayload as? IosQrPayload ?: return@withContext false
        val presenter = findTopViewController() ?: return@withContext false
        val fileUrl = writeTempPng(payload = payload, fileName = fileName)
        val activityItems: List<Any> = if (fileUrl != null) listOf(fileUrl) else listOf(payload.uiImage)
        val controller = UIActivityViewController(activityItems = activityItems, applicationActivities = null)
        controller.popoverPresentationController?.let { popover ->
            popover.sourceView = presenter.view
            popover.sourceRect = CGRectMake(0.0, 0.0, 1.0, 1.0)
        }
        presenter.presentViewController(controller, animated = true, completion = null)
        true
    }

    override suspend fun saveQr(image: SharedQrRenderedImage, fileName: String): Boolean {
        val payload = image.platformPayload as? IosQrPayload ?: return false
        val authorized = requestAddOnlyPhotoAuthorization()
        if (!authorized) return false

        return suspendCancellableCoroutine { continuation ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = {
                    PHAssetChangeRequest.creationRequestForAssetFromImage(payload.uiImage)
                },
                completionHandler = { success, error ->
                    if (error != null) {
                        NSLog("QREZZY iOS saveQr failed: ${error.localizedDescription}")
                    }
                    if (continuation.isActive) {
                        continuation.resume(success)
                    }
                }
            )
        }
    }

    private suspend fun requestAddOnlyPhotoAuthorization(): Boolean = suspendCancellableCoroutine { continuation ->
        PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { status ->
            val granted = status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited
            if (continuation.isActive) {
                continuation.resume(granted)
            }
        }
    }

    private fun writeTempPng(payload: IosQrPayload, fileName: String): NSURL? {
        val sanitized = fileName
            .trim()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(MAX_FILE_NAME_LENGTH)
            .ifBlank { DEFAULT_FILE_NAME }
        val path = "${NSTemporaryDirectory()}$sanitized.png"
        val url = NSURL.fileURLWithPath(path)
        return if (payload.pngData.writeToURL(url, atomically = true)) url else null
    }

    private fun findTopViewController(): UIViewController? {
        val keyWindow = UIApplication.sharedApplication.connectedScenes
            .mapNotNull { scene -> scene as? UIWindowScene }
            .flatMap { scene -> scene.windows.mapNotNull { it as? UIWindow } }
            .firstOrNull { window -> window.isKeyWindow() }
            ?: UIApplication.sharedApplication.keyWindow

        var topController = keyWindow?.rootViewController
        while (topController?.presentedViewController != null) {
            topController = topController.presentedViewController
        }
        return topController
    }

    private companion object {
        const val DEFAULT_FILE_NAME = "qrezzy_qr_code"
        const val MAX_FILE_NAME_LENGTH = 48
    }
}

class IosSharedErrorReporter : SharedErrorReporter {
    override fun log(message: String) {
        NSLog("QREZZY: $message")
    }

    override fun recordException(throwable: Throwable) {
        NSLog("QREZZY ERROR: ${throwable.message ?: throwable::class.simpleName}")
    }
}
