package software.mazur.qrezzy.composeapp.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.Foundation.NSThread
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
internal object IosHaptics {
    private val notificationGenerator: UINotificationFeedbackGenerator by lazy {
        UINotificationFeedbackGenerator()
    }

    fun prepare() {
        runOnMainThread {
            allowHapticsDuringCapture()
            notificationGenerator.prepare()
        }
    }

    fun vibrateSuccess() {
        runOnMainThread {
            allowHapticsDuringCapture()
            notificationGenerator.prepare()
            notificationGenerator.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            notificationGenerator.prepare()
        }
    }

    private fun allowHapticsDuringCapture() {
        // AVFoundation camera sessions can suppress Taptic Engine haptics unless explicitly allowed.
        runCatching {
            AVAudioSession.sharedInstance().setAllowHapticsAndSystemSoundsDuringRecording(true, error = null)
        }
    }

    private inline fun runOnMainThread(crossinline block: () -> Unit) {
        if (NSThread.isMainThread) {
            block()
        } else {
            dispatch_async(dispatch_get_main_queue()) {
                block()
            }
        }
    }
}
