package software.mazur.qrezzy.composeapp.feature.generator.model

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrType
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

data class SharedGeneratorDraft(
    val selectedQrType: QrType = QrType.TEXT,
    val qrInputs: List<SharedQrInput> = defaultGeneratorQrInputs(),
    val qrStyle: QrStyle = QrStyle()
) {
    fun serialize(): List<Any> {
        val text = qrInputs.filterIsInstance<SharedQrInput.Text>().firstOrNull() ?: SharedQrInput.Text()
        val url = qrInputs.filterIsInstance<SharedQrInput.Url>().firstOrNull() ?: SharedQrInput.Url()
        val wifi = qrInputs.filterIsInstance<SharedQrInput.Wifi>().firstOrNull() ?: SharedQrInput.Wifi()
        val contact = qrInputs.filterIsInstance<SharedQrInput.Contact>().firstOrNull() ?: SharedQrInput.Contact()
        val email = qrInputs.filterIsInstance<SharedQrInput.Email>().firstOrNull() ?: SharedQrInput.Email()
        val phone = qrInputs.filterIsInstance<SharedQrInput.Phone>().firstOrNull() ?: SharedQrInput.Phone()
        val sms = qrInputs.filterIsInstance<SharedQrInput.Sms>().firstOrNull() ?: SharedQrInput.Sms()
        val geo = qrInputs.filterIsInstance<SharedQrInput.GeoLocation>().firstOrNull() ?: SharedQrInput.GeoLocation()

        return listOf(
            selectedQrType.name,
            text.text,
            url.url,
            wifi.ssid,
            wifi.password,
            wifi.encryption.name,
            wifi.hidden,
            contact.firstName,
            contact.lastName,
            contact.phone,
            contact.email,
            contact.company,
            email.email,
            email.subject,
            email.body,
            phone.phoneNumber,
            sms.phoneNumber,
            sms.message,
            geo.latitude,
            geo.longitude,
            qrStyle.qrColor,
            qrStyle.backgroundColor,
            qrStyle.patternStyle.name,
            qrStyle.errorCorrection.name
        )
    }

    companion object {
        val Empty: SharedGeneratorDraft = SharedGeneratorDraft()

        fun deserialize(values: List<Any>): SharedGeneratorDraft {
            val cursor = values.iterator()
            val selectedQrType = cursor.nextEnum(QrType.entries, QrType.TEXT)
            val text = SharedQrInput.Text(text = cursor.nextString())
            val url = SharedQrInput.Url(url = cursor.nextString())
            val wifi = SharedQrInput.Wifi(
                ssid = cursor.nextString(),
                password = cursor.nextString(),
                encryption = cursor.nextEnum(SharedWifiEncryption.entries, SharedWifiEncryption.WPA),
                hidden = cursor.nextBoolean()
            )
            val contact = SharedQrInput.Contact(
                firstName = cursor.nextString(),
                lastName = cursor.nextString(),
                phone = cursor.nextString(),
                email = cursor.nextString(),
                company = cursor.nextString()
            )
            val email = SharedQrInput.Email(
                email = cursor.nextString(),
                subject = cursor.nextString(),
                body = cursor.nextString()
            )
            val phone = SharedQrInput.Phone(phoneNumber = cursor.nextString())
            val sms = SharedQrInput.Sms(
                phoneNumber = cursor.nextString(),
                message = cursor.nextString()
            )
            val geo = SharedQrInput.GeoLocation(
                latitude = cursor.nextString(),
                longitude = cursor.nextString()
            )
            val defaultStyle = QrStyle()
            val qrStyle = QrStyle(
                qrColor = cursor.nextLong(defaultStyle.qrColor),
                backgroundColor = cursor.nextLong(defaultStyle.backgroundColor),
                patternStyle = cursor.nextEnum(QrPatternStyle.entries, defaultStyle.patternStyle),
                errorCorrection = cursor.nextEnum(QrErrorCorrection.entries, defaultStyle.errorCorrection)
            )
            return SharedGeneratorDraft(
                selectedQrType = selectedQrType,
                qrInputs = listOf(text, url, wifi, contact, email, phone, sms, geo),
                qrStyle = qrStyle
            )
        }
    }
}

fun defaultGeneratorQrInputs(): List<SharedQrInput> = listOf(
    SharedQrInput.Text(),
    SharedQrInput.Url(),
    SharedQrInput.Wifi(),
    SharedQrInput.Contact(),
    SharedQrInput.Email(),
    SharedQrInput.Phone(),
    SharedQrInput.Sms(),
    SharedQrInput.GeoLocation()
)

fun SharedGeneratorUiState.toDraft(): SharedGeneratorDraft = SharedGeneratorDraft(
    selectedQrType = selectedQrInput.toQrType(),
    qrInputs = qrInputs,
    qrStyle = qrStyle
)

val SharedGeneratorDraftSaver: Saver<SharedGeneratorDraft, Any> = listSaver(
    save = { it.serialize() },
    restore = { SharedGeneratorDraft.deserialize(it) }
)

private fun Iterator<Any>.nextString(default: String = ""): String = if (hasNext()) next() as? String ?: default else default

private fun Iterator<Any>.nextBoolean(default: Boolean = false): Boolean = if (hasNext()) next() as? Boolean ?: default else default

private fun Iterator<Any>.nextLong(default: Long): Long = if (hasNext()) next() as? Long ?: default else default

private fun <T : Enum<T>> Iterator<Any>.nextEnum(entries: List<T>, default: T): T {
    val name = nextString(default.name)
    return entries.firstOrNull { it.name == name } ?: default
}
