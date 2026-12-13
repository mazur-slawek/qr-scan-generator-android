package software.mazur.qrezzy.composeapp.components.qr

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import software.mazur.brutalkit.BrutalAccents
import software.mazur.qrezzy.composeapp.components.SharedAccountCircle
import software.mazur.qrezzy.composeapp.components.SharedAlternateEmail
import software.mazur.qrezzy.composeapp.components.SharedInsertLink
import software.mazur.qrezzy.composeapp.components.SharedLocationOn
import software.mazur.qrezzy.composeapp.components.SharedSmartphone
import software.mazur.qrezzy.composeapp.components.SharedSms
import software.mazur.qrezzy.composeapp.components.SharedTextsms
import software.mazur.qrezzy.composeapp.components.SharedWifi
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qr_type_contact
import software.mazur.qrezzy.composeapp.resources.qr_type_email
import software.mazur.qrezzy.composeapp.resources.qr_type_geo_location
import software.mazur.qrezzy.composeapp.resources.qr_type_phone
import software.mazur.qrezzy.composeapp.resources.qr_type_sms
import software.mazur.qrezzy.composeapp.resources.qr_type_text
import software.mazur.qrezzy.composeapp.resources.qr_type_url
import software.mazur.qrezzy.composeapp.resources.qr_type_wifi
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrType

@Immutable
data class SharedQrTypeUi(val labelRes: StringResource, val icon: ImageVector, val containerColor: Color, val contentColor: Color)

val QrType.sharedUi: SharedQrTypeUi
    get() = when (this) {
        QrType.TEXT -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_text,
            icon = SharedTextsms,
            containerColor = BrutalAccents.Default.yellowDark,
            contentColor = BrutalAccents.Default.yellow
        )

        QrType.URL -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_url,
            icon = SharedInsertLink,
            containerColor = BrutalAccents.Default.mintDark,
            contentColor = BrutalAccents.Default.mint
        )

        QrType.WIFI -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_wifi,
            icon = SharedWifi,
            containerColor = BrutalAccents.Default.purpleDark,
            contentColor = BrutalAccents.Default.purple
        )

        QrType.CONTACT -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_contact,
            icon = SharedAccountCircle,
            containerColor = BrutalAccents.Default.yellowDark,
            contentColor = BrutalAccents.Default.yellow
        )

        QrType.EMAIL -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_email,
            icon = SharedAlternateEmail,
            containerColor = BrutalAccents.Default.pinkDark,
            contentColor = BrutalAccents.Default.pink
        )

        QrType.PHONE -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_phone,
            icon = SharedSmartphone,
            containerColor = BrutalAccents.Default.purpleDark,
            contentColor = BrutalAccents.Default.purple
        )

        QrType.SMS -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_sms,
            icon = SharedSms,
            containerColor = BrutalAccents.Default.pinkDark,
            contentColor = BrutalAccents.Default.pink
        )

        QrType.GEO_LOCATION -> SharedQrTypeUi(
            labelRes = QrezzyRes.string.qr_type_geo_location,
            icon = SharedLocationOn,
            containerColor = BrutalAccents.Default.mintDark,
            contentColor = BrutalAccents.Default.mint
        )
    }

val Qr.readableLabel: String
    get() = when (type) {
        QrType.TEXT -> content.toReadableTextLabel()
        QrType.URL -> content.toReadableUrlLabel()
        QrType.WIFI -> content.toReadableWifiLabel()
        QrType.CONTACT -> content.toReadableContactLabel()
        QrType.EMAIL -> content.toReadableEmailLabel()
        QrType.PHONE -> content.toReadablePhoneLabel()
        QrType.SMS -> content.toReadableSmsLabel()
        QrType.GEO_LOCATION -> content.toReadableGeoLocationLabel()
    }

internal fun String.removePrefixIgnoreCase(prefix: String): String =
    if (startsWith(prefix, ignoreCase = true)) drop(prefix.length) else this

private fun String.toReadableTextLabel(): String = trim().ifBlank { SharedQrTypeUiDefaults.TEXT_FALLBACK_LABEL }

private fun String.toReadableUrlLabel(): String = trim()
    .removePrefix("https://")
    .removePrefix("http://")
    .substringBefore("/")
    .ifBlank { SharedQrTypeUiDefaults.URL_FALLBACK_LABEL }

private fun String.toReadableWifiLabel(): String = substringAfter("S:", "")
    .substringBefore(";")
    .trim()
    .ifBlank { SharedQrTypeUiDefaults.WIFI_FALLBACK_LABEL }

private fun String.toReadableContactLabel(): String = lineSequence()
    .firstOrNull { line -> line.startsWith("FN:", ignoreCase = true) }
    ?.substringAfter("FN:")
    ?.trim()
    ?.takeIf { value -> value.isNotBlank() }
    ?: SharedQrTypeUiDefaults.CONTACT_FALLBACK_LABEL

private fun String.toReadableEmailLabel(): String {
    if (startsWith("mailto:", ignoreCase = true)) {
        return removePrefix("mailto:")
            .substringBefore("?")
            .trim()
            .ifBlank { SharedQrTypeUiDefaults.EMAIL_FALLBACK_LABEL }
    }

    return substringAfter("TO:", "")
        .substringBefore(";")
        .trim()
        .ifBlank { SharedQrTypeUiDefaults.EMAIL_FALLBACK_LABEL }
}

private fun String.toReadablePhoneLabel(): String = removePrefix("tel:")
    .trim()
    .ifBlank { SharedQrTypeUiDefaults.PHONE_FALLBACK_LABEL }

private fun String.toReadableSmsLabel(): String {
    val normalizedContent = trim()
    if (normalizedContent.startsWith("SMSTO:", ignoreCase = true)) {
        val payload = normalizedContent.removePrefixIgnoreCase("SMSTO:")
        return payload.substringBefore(":").trim().ifBlank { this }
    }
    val payload = normalizedContent.removePrefixIgnoreCase("sms:")
    return payload.substringBefore("?").trim().ifBlank { this }
}

private fun String.toReadableGeoLocationLabel(): String {
    val payload = trim()
        .removePrefixIgnoreCase("geo:")
        .substringBefore("?")
    val latitude = payload.substringBefore(",", "").trim()
    val longitude = payload.substringAfter(",", "").trim()
    return if (latitude.isNotBlank() && longitude.isNotBlank()) "$latitude, $longitude" else this
}

private object SharedQrTypeUiDefaults {
    const val TEXT_FALLBACK_LABEL = "Text QR"
    const val URL_FALLBACK_LABEL = "Website"
    const val WIFI_FALLBACK_LABEL = "Wi-Fi Network"
    const val CONTACT_FALLBACK_LABEL = "Contact"
    const val EMAIL_FALLBACK_LABEL = "Email"
    const val PHONE_FALLBACK_LABEL = "Phone"
}
