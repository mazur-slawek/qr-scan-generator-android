package software.mazur.qrezzy.composeapp.feature.generator.mapper

import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedWifiEncryption
import software.mazur.qrezzy.domain.qr.model.QrType

fun SharedQrInput.toQrType(): QrType = when (this) {
    is SharedQrInput.Text -> QrType.TEXT
    is SharedQrInput.Url -> QrType.URL
    is SharedQrInput.Wifi -> QrType.WIFI
    is SharedQrInput.Contact -> QrType.CONTACT
    is SharedQrInput.Email -> QrType.EMAIL
    is SharedQrInput.Phone -> QrType.PHONE
    is SharedQrInput.Sms -> QrType.SMS
    is SharedQrInput.GeoLocation -> QrType.GEO_LOCATION
}

fun SharedQrInput.toQrContent(): String = when (this) {
    is SharedQrInput.Text -> text.trim()
    is SharedQrInput.Url -> url.trim()
    is SharedQrInput.Phone -> toQrContent()
    is SharedQrInput.Email -> toQrContent()
    is SharedQrInput.Wifi -> toQrContent()
    is SharedQrInput.Contact -> toQrContent()
    is SharedQrInput.Sms -> toQrContent()
    is SharedQrInput.GeoLocation -> toQrContent()
}

private fun SharedQrInput.Phone.toQrContent(): String {
    val phone = phoneNumber.trim()
    if (phone.isBlank()) return ""
    return "tel:$phone"
}

private fun SharedQrInput.Email.toQrContent(): String {
    val email = email.trim()
    if (email.isBlank()) return ""

    return buildString {
        append("MATMSG:")
        append("TO:$email;")
        append("SUB:${subject.trim().escapeMatMsg()};")
        append("BODY:${body.trim().escapeMatMsg()};;")
    }
}

private fun SharedQrInput.Wifi.toQrContent(): String {
    val networkName = ssid.trim()
    val networkPassword = password.trim()
    if (networkName.isBlank()) return ""

    return buildString {
        append("WIFI:")
        append("T:${encryption.toQrValue()};")
        append("S:${networkName.escapeWifi()};")
        if (encryption != SharedWifiEncryption.NONE) {
            append("P:${networkPassword.escapeWifi()};")
        }
        append("H:$hidden;;")
    }
}

private fun SharedWifiEncryption.toQrValue(): String = when (this) {
    SharedWifiEncryption.WPA -> "WPA"
    SharedWifiEncryption.WEP -> "WEP"
    SharedWifiEncryption.NONE -> "nopass"
}

private fun SharedQrInput.Contact.toQrContent(): String {
    val contactFirstName = firstName.trim()
    val contactLastName = lastName.trim()
    val contactPhone = phone.trim()
    val contactEmail = email.trim()
    val contactCompany = company.trim()
    val hasAnyContactValue = listOf(
        contactFirstName,
        contactLastName,
        contactPhone,
        contactEmail,
        contactCompany
    ).any { value -> value.isNotBlank() }

    if (!hasAnyContactValue) return ""
    val fullName = "$contactFirstName $contactLastName".trim()

    return buildString {
        appendLine("BEGIN:VCARD")
        appendLine("VERSION:3.0")
        appendLine("N:${contactLastName.escapeVCard()};${contactFirstName.escapeVCard()}")
        appendLine("FN:${fullName.escapeVCard()}")
        if (contactPhone.isNotBlank()) appendLine("TEL:${contactPhone.escapeVCard()}")
        if (contactEmail.isNotBlank()) appendLine("EMAIL:${contactEmail.escapeVCard()}")
        if (contactCompany.isNotBlank()) appendLine("ORG:${contactCompany.escapeVCard()}")
        appendLine("END:VCARD")
    }
}

private fun SharedQrInput.GeoLocation.toQrContent(): String {
    val lat = latitude.trim()
    val lng = longitude.trim()

    if (lat.isBlank() || lng.isBlank()) return ""
    return "geo:$lat,$lng"
}

private fun SharedQrInput.Sms.toQrContent(): String {
    val phone = phoneNumber.trim()
    val text = message.trim()

    if (phone.isBlank()) return ""
    return if (text.isBlank()) {
        "sms:$phone"
    } else {
        "sms:$phone?body=${text.encodeFormUrl()}"
    }
}

private fun String.escapeWifi(): String = buildString(length) {
    this@escapeWifi.forEach { char ->
        when (char) {
            '\\', ';', ',', ':', '"' -> {
                append('\\')
                append(char)
            }

            else -> append(char)
        }
    }
}

private fun String.escapeMatMsg(): String = buildString(length) {
    this@escapeMatMsg.forEach { char ->
        when (char) {
            '\\', ';', ':' -> {
                append('\\')
                append(char)
            }

            else -> append(char)
        }
    }
}

private fun String.escapeVCard(): String = this
    .replace("\\", "\\\\")
    .replace("\n", "\\n")
    .replace(";", "\\;")
    .replace(",", "\\,")

/** Matches `java.net.URLEncoder.encode(value, "UTF-8")` across platforms. */
private fun String.encodeFormUrl(): String {
    val bytes = encodeToByteArray()
    return buildString(bytes.size) {
        for (rawByte in bytes) {
            val value = rawByte.toInt() and BYTE_MASK
            val char = value.toChar()
            when {
                char in 'a'..'z' ||
                    char in 'A'..'Z' ||
                    char in '0'..'9' ||
                    char == '-' ||
                    char == '_' ||
                    char == '.' ||
                    char == '*' -> append(char)

                char == ' ' -> append('+')

                else -> {
                    append('%')
                    append(HEX_DIGITS[value ushr HIGH_NIBBLE_SHIFT])
                    append(HEX_DIGITS[value and LOW_NIBBLE_MASK])
                }
            }
        }
    }
}

private const val BYTE_MASK = 0xFF
private const val HIGH_NIBBLE_SHIFT = 4
private const val LOW_NIBBLE_MASK = 0x0F
private const val HEX_DIGITS = "0123456789ABCDEF"
