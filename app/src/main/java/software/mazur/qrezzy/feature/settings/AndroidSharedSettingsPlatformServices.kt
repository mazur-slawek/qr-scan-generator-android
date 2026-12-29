package software.mazur.qrezzy.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import software.mazur.qrezzy.BuildConfig
import software.mazur.qrezzy.composeapp.feature.settings.SharedSettingsDependencies
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedSettingsPlatformServices
import software.mazur.qrezzy.core.common.vibration.VibrationService
import software.mazur.qrezzy.core.localization.QrezzyLocaleManager
import software.mazur.qrezzy.di.AndroidAppGraph
import software.mazur.qrezzy.domain.settings.model.AppLanguage

fun createAndroidSharedSettingsDependencies(appGraph: AndroidAppGraph, context: Context): SharedSettingsDependencies {
    val appContext = context.applicationContext
    return SharedSettingsDependencies(
        observeAppSettingsUseCase = appGraph.observeAppSettingsUseCase,
        setAppLanguageUseCase = appGraph.setAppLanguageUseCase,
        setAppThemeUseCase = appGraph.setAppThemeUseCase,
        setAutoSaveScansUseCase = appGraph.setAutoSaveScansUseCase,
        setVibrationEnabledUseCase = appGraph.setVibrationEnabledUseCase,
        setHistoryLimitUseCase = appGraph.setHistoryLimitUseCase,
        getHistoryLimitStatusUseCase = appGraph.getHistoryLimitStatusUseCase,
        getHistorySummaryUseCase = appGraph.getHistorySummaryUseCase,
        clearHistoryUseCase = appGraph.clearHistoryUseCase,
        platformServices = AndroidSharedSettingsPlatformServices(
            context = appContext,
            localeManager = appGraph.localeManager,
            vibrationService = appGraph.vibrationService
        ),
        feedbackNotifier = object : SharedFeedbackNotifier {
            override fun showMessage(message: String) {
                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
            }
        },
        errorReporter = object : SharedErrorReporter {
            override fun log(message: String) = appGraph.crashReporter.log(message)

            override fun recordException(throwable: Throwable) = appGraph.crashReporter.recordException(throwable)
        }
    )
}

class AndroidSharedSettingsPlatformServices(
    private val context: Context,
    private val localeManager: QrezzyLocaleManager,
    private val vibrationService: VibrationService
) : SharedSettingsPlatformServices {
    override val appVersionName: String = BuildConfig.VERSION_NAME

    override fun applyLanguage(language: AppLanguage) {
        localeManager.applyLanguage(language)
    }

    override fun vibrateShort() {
        vibrationService.vibrateShort()
    }

    override fun openAppSettings(): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess

    override fun openExternalUrl(url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess

    override fun sendEmail(address: String, subject: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:$address".toUri()
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess

    override fun shareText(text: String, chooserTitle: String): Boolean = runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.isSuccess

    override fun openStoreRating(): Boolean {
        val packageName = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(marketIntent) }.isSuccess) {
            return true
        }
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=$packageName".toUri()
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(browserIntent) }.isSuccess
    }
}
