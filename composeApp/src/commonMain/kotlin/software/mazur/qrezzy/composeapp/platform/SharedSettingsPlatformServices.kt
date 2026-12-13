package software.mazur.qrezzy.composeapp.platform

import software.mazur.qrezzy.domain.settings.model.AppLanguage

interface SharedSettingsPlatformServices {
    val appVersionName: String

    fun applyLanguage(language: AppLanguage)

    fun vibrateShort()

    fun openAppSettings(): Boolean

    fun openExternalUrl(url: String): Boolean

    fun sendEmail(address: String, subject: String): Boolean

    fun shareText(text: String, chooserTitle: String): Boolean

    fun openStoreRating(): Boolean
}
