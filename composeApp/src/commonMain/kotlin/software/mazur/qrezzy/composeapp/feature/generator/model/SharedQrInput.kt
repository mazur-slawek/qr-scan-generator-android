package software.mazur.qrezzy.composeapp.feature.generator.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface SharedQrInput {
    data class Text(val text: String = "") : SharedQrInput

    data class Url(val url: String = "") : SharedQrInput

    data class Wifi(
        val ssid: String = "",
        val password: String = "",
        val encryption: SharedWifiEncryption = SharedWifiEncryption.WPA,
        val hidden: Boolean = false
    ) : SharedQrInput

    data class Contact(
        val firstName: String = "",
        val lastName: String = "",
        val phone: String = "",
        val email: String = "",
        val company: String = ""
    ) : SharedQrInput

    data class Email(val email: String = "", val subject: String = "", val body: String = "") : SharedQrInput

    data class Phone(val phoneNumber: String = "") : SharedQrInput

    data class Sms(val phoneNumber: String = "", val message: String = "") : SharedQrInput

    data class GeoLocation(val latitude: String = "", val longitude: String = "") : SharedQrInput
}

enum class SharedWifiEncryption {
    WPA,
    WEP,
    NONE
}

fun SharedQrInput.isSameTypeAs(other: SharedQrInput): Boolean = this::class == other::class
