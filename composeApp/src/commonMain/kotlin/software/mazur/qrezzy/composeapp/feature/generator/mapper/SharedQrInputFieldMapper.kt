package software.mazur.qrezzy.composeapp.feature.generator.mapper

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.StringResource
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInputField
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_contact_company
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_contact_email
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_contact_first_name
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_contact_last_name
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_contact_phone
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_email_address
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_email_body
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_email_subject
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_geo_latitude
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_geo_longitude
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_phone
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_sms_message
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_sms_phone
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_text
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_url
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_wifi_password
import software.mazur.qrezzy.composeapp.resources.qr_input_field_placeholder_wifi_ssid

val SharedQrInputField.placeholderRes: StringResource
    get() = when (this) {
        SharedQrInputField.Text -> QrezzyRes.string.qr_input_field_placeholder_text
        SharedQrInputField.Url -> QrezzyRes.string.qr_input_field_placeholder_url
        SharedQrInputField.Phone -> QrezzyRes.string.qr_input_field_placeholder_phone
        SharedQrInputField.EmailAddress -> QrezzyRes.string.qr_input_field_placeholder_email_address
        SharedQrInputField.EmailSubject -> QrezzyRes.string.qr_input_field_placeholder_email_subject
        SharedQrInputField.EmailBody -> QrezzyRes.string.qr_input_field_placeholder_email_body
        SharedQrInputField.WifiSsid -> QrezzyRes.string.qr_input_field_placeholder_wifi_ssid
        SharedQrInputField.WifiPassword -> QrezzyRes.string.qr_input_field_placeholder_wifi_password
        SharedQrInputField.ContactFirstName -> QrezzyRes.string.qr_input_field_placeholder_contact_first_name
        SharedQrInputField.ContactLastName -> QrezzyRes.string.qr_input_field_placeholder_contact_last_name
        SharedQrInputField.ContactPhone -> QrezzyRes.string.qr_input_field_placeholder_contact_phone
        SharedQrInputField.ContactEmail -> QrezzyRes.string.qr_input_field_placeholder_contact_email
        SharedQrInputField.ContactCompany -> QrezzyRes.string.qr_input_field_placeholder_contact_company
        SharedQrInputField.SmsPhone -> QrezzyRes.string.qr_input_field_placeholder_sms_phone
        SharedQrInputField.SmsMessage -> QrezzyRes.string.qr_input_field_placeholder_sms_message
        SharedQrInputField.GeoLatitude -> QrezzyRes.string.qr_input_field_placeholder_geo_latitude
        SharedQrInputField.GeoLongitude -> QrezzyRes.string.qr_input_field_placeholder_geo_longitude
    }

val SharedQrInputField.maxLength: Int
    get() = when (this) {
        SharedQrInputField.Text -> MAX_LENGTH_TEXT
        SharedQrInputField.Url -> MAX_LENGTH_URL
        SharedQrInputField.Phone -> MAX_LENGTH_PHONE
        SharedQrInputField.EmailAddress -> MAX_LENGTH_EMAIL
        SharedQrInputField.EmailSubject -> MAX_LENGTH_EMAIL_SUBJECT
        SharedQrInputField.EmailBody -> MAX_LENGTH_EMAIL_BODY
        SharedQrInputField.WifiSsid -> MAX_LENGTH_WIFI_SSID
        SharedQrInputField.WifiPassword -> MAX_LENGTH_WIFI_PASSWORD
        SharedQrInputField.ContactFirstName -> MAX_LENGTH_CONTACT_NAME
        SharedQrInputField.ContactLastName -> MAX_LENGTH_CONTACT_NAME
        SharedQrInputField.ContactPhone -> MAX_LENGTH_PHONE
        SharedQrInputField.ContactEmail -> MAX_LENGTH_EMAIL
        SharedQrInputField.ContactCompany -> MAX_LENGTH_CONTACT_COMPANY
        SharedQrInputField.SmsPhone -> MAX_LENGTH_PHONE
        SharedQrInputField.SmsMessage -> MAX_LENGTH_SMS_MESSAGE
        SharedQrInputField.GeoLatitude -> MAX_LENGTH_GEO_COORDINATE
        SharedQrInputField.GeoLongitude -> MAX_LENGTH_GEO_COORDINATE
    }

val SharedQrInputField.keyboardOptions: KeyboardOptions
    get() = when (this) {
        SharedQrInputField.Text,
        SharedQrInputField.EmailSubject,
        SharedQrInputField.EmailBody,
        SharedQrInputField.ContactFirstName,
        SharedQrInputField.ContactLastName,
        SharedQrInputField.ContactCompany,
        SharedQrInputField.WifiSsid -> KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = KeyboardType.Text
        )

        SharedQrInputField.Url -> KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            autoCorrectEnabled = false
        )

        SharedQrInputField.Phone,
        SharedQrInputField.ContactPhone -> KeyboardOptions(
            keyboardType = KeyboardType.Phone
        )

        SharedQrInputField.EmailAddress,
        SharedQrInputField.ContactEmail -> KeyboardOptions(
            keyboardType = KeyboardType.Email,
            autoCorrectEnabled = false
        )

        SharedQrInputField.WifiPassword -> KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false
        )

        SharedQrInputField.SmsPhone -> KeyboardOptions(keyboardType = KeyboardType.Phone)
        SharedQrInputField.SmsMessage -> KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = KeyboardType.Text
        )

        SharedQrInputField.GeoLatitude,
        SharedQrInputField.GeoLongitude -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
    }

val SharedQrInput.fields: Set<SharedQrInputField>
    get() = when (this) {
        is SharedQrInput.Text -> setOf(SharedQrInputField.Text)
        is SharedQrInput.Url -> setOf(SharedQrInputField.Url)
        is SharedQrInput.Phone -> setOf(SharedQrInputField.Phone)
        is SharedQrInput.Email -> setOf(
            SharedQrInputField.EmailAddress,
            SharedQrInputField.EmailSubject,
            SharedQrInputField.EmailBody
        )

        is SharedQrInput.Wifi -> setOf(SharedQrInputField.WifiSsid, SharedQrInputField.WifiPassword)
        is SharedQrInput.Contact -> setOf(
            SharedQrInputField.ContactFirstName,
            SharedQrInputField.ContactLastName,
            SharedQrInputField.ContactPhone,
            SharedQrInputField.ContactEmail,
            SharedQrInputField.ContactCompany
        )

        is SharedQrInput.Sms -> setOf(SharedQrInputField.SmsPhone, SharedQrInputField.SmsMessage)
        is SharedQrInput.GeoLocation -> setOf(SharedQrInputField.GeoLatitude, SharedQrInputField.GeoLongitude)
    }

private const val MAX_LENGTH_TEXT = 500
private const val MAX_LENGTH_URL = 2048
private const val MAX_LENGTH_PHONE = 20
private const val MAX_LENGTH_EMAIL = 254
private const val MAX_LENGTH_EMAIL_SUBJECT = 200
private const val MAX_LENGTH_EMAIL_BODY = 1000
private const val MAX_LENGTH_WIFI_SSID = 32
private const val MAX_LENGTH_WIFI_PASSWORD = 63
private const val MAX_LENGTH_CONTACT_NAME = 50
private const val MAX_LENGTH_CONTACT_COMPANY = 100
private const val MAX_LENGTH_SMS_MESSAGE = 500
private const val MAX_LENGTH_GEO_COORDINATE = 20
