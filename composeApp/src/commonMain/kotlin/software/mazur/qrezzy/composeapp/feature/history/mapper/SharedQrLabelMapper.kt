package software.mazur.qrezzy.composeapp.feature.history.mapper

import org.jetbrains.compose.resources.StringResource
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_source_generated
import software.mazur.qrezzy.composeapp.resources.history_source_scanned
import software.mazur.qrezzy.composeapp.resources.qr_type_contact
import software.mazur.qrezzy.composeapp.resources.qr_type_email
import software.mazur.qrezzy.composeapp.resources.qr_type_geo_location
import software.mazur.qrezzy.composeapp.resources.qr_type_phone
import software.mazur.qrezzy.composeapp.resources.qr_type_sms
import software.mazur.qrezzy.composeapp.resources.qr_type_text
import software.mazur.qrezzy.composeapp.resources.qr_type_url
import software.mazur.qrezzy.composeapp.resources.qr_type_wifi
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType

fun QrType.toLabelRes(): StringResource = when (this) {
    QrType.TEXT -> QrezzyRes.string.qr_type_text
    QrType.URL -> QrezzyRes.string.qr_type_url
    QrType.WIFI -> QrezzyRes.string.qr_type_wifi
    QrType.CONTACT -> QrezzyRes.string.qr_type_contact
    QrType.EMAIL -> QrezzyRes.string.qr_type_email
    QrType.PHONE -> QrezzyRes.string.qr_type_phone
    QrType.SMS -> QrezzyRes.string.qr_type_sms
    QrType.GEO_LOCATION -> QrezzyRes.string.qr_type_geo_location
}

fun QrSource.toLabelRes(): StringResource = when (this) {
    QrSource.GENERATED -> QrezzyRes.string.history_source_generated
    QrSource.SCANNED -> QrezzyRes.string.history_source_scanned
}
