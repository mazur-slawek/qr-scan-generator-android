package software.mazur.qrezzy.composeapp.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.popoverPresentationController
import software.mazur.qrezzy.domain.settings.mapper.toLanguageTag
import software.mazur.qrezzy.domain.settings.model.AppLanguage

@OptIn(ExperimentalForeignApi::class)
class IosSharedSettingsPlatformServices : SharedSettingsPlatformServices {
    override val appVersionName: String
        get() = (NSBundle.mainBundle.objectForInfoDictionaryKey(VERSION_KEY) as? String)
            ?.takeIf { it.isNotBlank() }
            ?: FALLBACK_VERSION_NAME

    override fun applyLanguage(language: AppLanguage) {
        val defaults = NSUserDefaults.standardUserDefaults
        defaults.setObject(
            listOf(language.toLanguageTag()),
            forKey = APPLE_LANGUAGES_KEY
        )
        defaults.synchronize()
    }

    override fun vibrateShort() {
        IosHaptics.vibrateSuccess()
    }

    override fun openAppSettings(): Boolean {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return false
        return openUrl(url)
    }

    override fun openExternalUrl(url: String): Boolean {
        val parsed = NSURL.URLWithString(url) ?: return false
        return openUrl(parsed)
    }

    override fun sendEmail(address: String, subject: String): Boolean {
        val components = NSURLComponents().apply {
            scheme = MAILTO_SCHEME
            path = address
            queryItems = listOf(NSURLQueryItem(name = SUBJECT_QUERY_KEY, value = subject))
        }
        val url = components.URL ?: return false
        return openUrl(url)
    }

    override fun shareText(text: String, chooserTitle: String): Boolean {
        val presenter = findTopIosViewController() ?: return false
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        controller.popoverPresentationController?.let { popover ->
            popover.sourceView = presenter.view
            popover.sourceRect = CGRectMake(0.0, 0.0, 1.0, 1.0)
        }
        presenter.presentViewController(controller, animated = true, completion = null)
        return true
    }

    override fun openStoreRating(): Boolean = false

    private fun openUrl(url: NSURL): Boolean {
        val application = UIApplication.sharedApplication
        if (!application.canOpenURL(url)) return false
        application.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        return true
    }

    private companion object {
        const val VERSION_KEY = "CFBundleShortVersionString"
        const val FALLBACK_VERSION_NAME = "2.0.1"
        const val APPLE_LANGUAGES_KEY = "AppleLanguages"
        const val MAILTO_SCHEME = "mailto"
        const val SUBJECT_QUERY_KEY = "subject"
    }
}
