@file:Suppress("TooManyFunctions")

package software.mazur.qrezzy.composeapp.components.qr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_privacy
import software.mazur.qrezzy.composeapp.components.SharedCopyAll
import software.mazur.qrezzy.composeapp.components.SharedMoreTime
import software.mazur.qrezzy.composeapp.components.SharedOpenInNew
import software.mazur.qrezzy.composeapp.platform.formatHistoryDetailsDateTime
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qr_details_copy_content
import software.mazur.qrezzy.composeapp.resources.qr_details_field_contact_company
import software.mazur.qrezzy.composeapp.resources.qr_details_field_contact_email
import software.mazur.qrezzy.composeapp.resources.qr_details_field_contact_name
import software.mazur.qrezzy.composeapp.resources.qr_details_field_contact_phone
import software.mazur.qrezzy.composeapp.resources.qr_details_field_contact_raw
import software.mazur.qrezzy.composeapp.resources.qr_details_field_email_address
import software.mazur.qrezzy.composeapp.resources.qr_details_field_email_message
import software.mazur.qrezzy.composeapp.resources.qr_details_field_email_subject
import software.mazur.qrezzy.composeapp.resources.qr_details_field_geo_latitude
import software.mazur.qrezzy.composeapp.resources.qr_details_field_geo_longitude
import software.mazur.qrezzy.composeapp.resources.qr_details_field_geo_raw
import software.mazur.qrezzy.composeapp.resources.qr_details_field_phone
import software.mazur.qrezzy.composeapp.resources.qr_details_field_sms_message
import software.mazur.qrezzy.composeapp.resources.qr_details_field_sms_phone
import software.mazur.qrezzy.composeapp.resources.qr_details_field_sms_raw
import software.mazur.qrezzy.composeapp.resources.qr_details_field_text
import software.mazur.qrezzy.composeapp.resources.qr_details_field_url
import software.mazur.qrezzy.composeapp.resources.qr_details_field_wifi_network_name
import software.mazur.qrezzy.composeapp.resources.qr_details_field_wifi_password
import software.mazur.qrezzy.composeapp.resources.qr_details_field_wifi_security
import software.mazur.qrezzy.composeapp.resources.qr_details_open_link
import software.mazur.qrezzy.composeapp.resources.qr_details_scanned
import software.mazur.qrezzy.composeapp.resources.qr_details_section_content
import software.mazur.qrezzy.composeapp.resources.qr_details_section_details
import software.mazur.qrezzy.composeapp.resources.qr_details_type
import software.mazur.qrezzy.composeapp.resources.qr_security_tip_description
import software.mazur.qrezzy.composeapp.resources.qr_security_tip_title
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrType

@Composable
fun SharedQrInfo(qr: Qr, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(SharedQrInfoDefaults.sectionSpacing))
        SharedQrInfoContent(qr = qr)
        Spacer(modifier = Modifier.height(SharedQrInfoDefaults.sectionSpacing))
        SharedQrInfoDetails(qr = qr)
        Spacer(modifier = Modifier.height(SharedQrInfoDefaults.sectionSpacing))
        BrutalNotice(
            illustration = painterResource(BrutalResources.drawable.qrezzy_mascot_privacy),
            title = stringResource(QrezzyRes.string.qr_security_tip_title),
            description = stringResource(QrezzyRes.string.qr_security_tip_description)
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun SharedQrInfoContent(qr: Qr, modifier: Modifier = Modifier) {
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val rows = remember(qr) { qr.toInfoRows() }

    BrutalListSection(title = stringResource(QrezzyRes.string.qr_details_section_details)) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = SharedQrInfoDefaults.Container.borderWidth,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = ShapeDefaults.Medium
                )
                .background(color = MaterialTheme.colorScheme.surface, shape = ShapeDefaults.Medium)
                .padding(SharedQrInfoDefaults.Container.padding)
        ) {
            rows.forEachIndexed { index, row ->
                SharedQrInfoRow(
                    row = row,
                    onCopyClick = { clipboardManager.setText(AnnotatedString(row.value)) },
                    onOpenLinkClick = { uriHandler.openUri(row.value.toBrowserUrl()) }
                )

                if (index != rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = SharedQrInfoDefaults.Divider.verticalPadding),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedQrInfoRow(row: SharedQrInfoRowModel, onCopyClick: () -> Unit, onOpenLinkClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(SharedQrInfoDefaults.Content.WEIGHT)) {
            Text(
                text = stringResource(row.labelRes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = row.value,
                maxLines = SharedQrInfoDefaults.Value.MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (row.isCopyEnabled) {
            Spacer(modifier = Modifier.width(SharedQrInfoDefaults.ActionButton.spacing))
            IconButton(
                onClick = onCopyClick,
                modifier = Modifier.size(SharedQrInfoDefaults.ActionButton.size)
            ) {
                Icon(
                    imageVector = SharedCopyAll,
                    contentDescription = stringResource(QrezzyRes.string.qr_details_copy_content),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(BrutalIconSize.Size24)
                )
            }
        }

        if (row.isOpenLinkEnabled) {
            Spacer(modifier = Modifier.width(SharedQrInfoDefaults.ActionButton.spacing))
            IconButton(
                onClick = onOpenLinkClick,
                modifier = Modifier.size(SharedQrInfoDefaults.ActionButton.size)
            ) {
                Icon(
                    imageVector = SharedOpenInNew,
                    contentDescription = stringResource(QrezzyRes.string.qr_details_open_link),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(BrutalIconSize.Size24)
                )
            }
        }
    }
}

@Composable
private fun SharedQrInfoDetails(qr: Qr, modifier: Modifier = Modifier) {
    val qrTypeUi = qr.type.sharedUi
    BrutalListSection(title = stringResource(QrezzyRes.string.qr_details_section_content)) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = SharedQrInfoDefaults.Container.borderWidth,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = ShapeDefaults.Medium
                )
                .background(color = MaterialTheme.colorScheme.surface, shape = ShapeDefaults.Medium)
                .padding(SharedQrInfoDefaults.Container.padding)
        ) {
            SharedQrInfoDetailsRow(
                icon = qrTypeUi.icon,
                iconBorderColor = qrTypeUi.containerColor,
                iconBackgroundColor = qrTypeUi.contentColor,
                label = stringResource(QrezzyRes.string.qr_details_type),
                value = stringResource(qrTypeUi.labelRes),
                contentDescription = stringResource(qrTypeUi.labelRes)
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = SharedQrInfoDefaults.Divider.verticalPadding),
                color = MaterialTheme.colorScheme.surfaceContainer
            )
            SharedQrInfoDetailsRow(
                icon = SharedMoreTime,
                iconBorderColor = BrutalTheme.accents.purpleDark,
                iconBackgroundColor = BrutalTheme.accents.purple,
                label = stringResource(QrezzyRes.string.qr_details_scanned),
                value = formatHistoryDetailsDateTime(qr.createdAt),
                contentDescription = null
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SharedQrInfoDetailsRow(
    icon: ImageVector,
    iconBorderColor: Color,
    iconBackgroundColor: Color,
    label: String,
    value: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier
                .border(
                    color = iconBorderColor,
                    shape = ShapeDefaults.Small,
                    width = SharedQrInfoDefaults.Icon.borderWidth
                )
                .background(color = iconBackgroundColor, shape = ShapeDefaults.Small)
                .padding(SharedQrInfoDefaults.Icon.padding)
                .size(BrutalIconSize.Size24)
        )
        Spacer(modifier = Modifier.width(SharedQrInfoDefaults.Container.padding))
        Column {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(SharedQrInfoDefaults.Text.spacing))
            Text(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = SharedQrInfoDefaults.Text.lineHeight
            )
        }
    }
}

private fun Qr.toInfoRows(): List<SharedQrInfoRowModel> = when (type) {
    QrType.TEXT -> listOf(SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_text, value = content))
    QrType.URL -> listOf(
        SharedQrInfoRowModel(
            labelRes = QrezzyRes.string.qr_details_field_url,
            value = content,
            isOpenLinkEnabled = true
        )
    )
    QrType.PHONE -> listOf(
        SharedQrInfoRowModel(
            labelRes = QrezzyRes.string.qr_details_field_phone,
            value = content.removePrefix("tel:")
        )
    )
    QrType.EMAIL -> parseEmailRows(content)
    QrType.WIFI -> parseWifiRows(content)
    QrType.CONTACT -> parseContactRows(content)
    QrType.SMS -> parseSmsRows(content)
    QrType.GEO_LOCATION -> parseGeoLocationRows(content)
}

private fun parseWifiRows(content: String): List<SharedQrInfoRowModel> {
    val values = content.toWifiValues()
    return listOf(
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_wifi_network_name, value = values["S"].orEmpty()),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_wifi_security, value = values["T"].orDash()),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_wifi_password, value = values["P"].orDash())
    )
}

private fun parseEmailRows(content: String): List<SharedQrInfoRowModel> {
    if (content.startsWith("mailto:", ignoreCase = true)) {
        return listOf(
            SharedQrInfoRowModel(
                labelRes = QrezzyRes.string.qr_details_field_email_address,
                value = content.removePrefixIgnoreCase("mailto:")
            )
        )
    }
    val email = content.extractBetween("TO:", ";")
    val subject = content.extractBetween("SUB:", ";")
    val body = content.extractBetween("BODY:", ";;")

    return listOfNotNull(
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_email_address, value = email).takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_email_subject, value = subject).takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_email_message, value = body).takeIfValueNotBlank()
    )
}

private fun parseContactRows(content: String): List<SharedQrInfoRowModel> {
    val lines = content.lines()
    return listOfNotNull(
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_contact_name, value = lines.findValue("FN:"))
            .takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_contact_phone, value = lines.findValue("TEL:"))
            .takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_contact_email, value = lines.findValue("EMAIL:"))
            .takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_contact_company, value = lines.findValue("ORG:"))
            .takeIfValueNotBlank()
    ).ifEmpty {
        listOf(SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_contact_raw, value = content))
    }
}

private fun parseSmsRows(content: String): List<SharedQrInfoRowModel> {
    val normalized = content.trim()
    val phone: String
    val message: String
    if (normalized.startsWith("SMSTO:", ignoreCase = true)) {
        val payload = normalized.removePrefixIgnoreCase("SMSTO:")
        phone = payload.substringBefore(":").trim()
        message = payload.substringAfter(":", "").trim()
    } else {
        val payload = normalized.removePrefixIgnoreCase("sms:")
        phone = payload.substringBefore("?").trim()
        message = payload.substringAfter("body=", "").substringBefore("&").trim()
    }
    return listOfNotNull(
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_sms_phone, value = phone).takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_sms_message, value = message).takeIfValueNotBlank()
    ).ifEmpty {
        listOf(SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_sms_raw, value = content))
    }
}

private fun parseGeoLocationRows(content: String): List<SharedQrInfoRowModel> {
    val payload = content.trim().removePrefixIgnoreCase("geo:").substringBefore("?")
    val latitude = payload.substringBefore(",", "").trim()
    val longitude = payload.substringAfter(",", "").trim()
    return listOfNotNull(
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_geo_latitude, value = latitude).takeIfValueNotBlank(),
        SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_geo_longitude, value = longitude).takeIfValueNotBlank()
    ).ifEmpty {
        listOf(SharedQrInfoRowModel(labelRes = QrezzyRes.string.qr_details_field_geo_raw, value = content))
    }
}

private fun String.toWifiValues(): Map<String, String> = removePrefix("WIFI:")
    .split(";")
    .mapNotNull { part ->
        val separatorIndex = part.indexOf(":")
        if (separatorIndex == -1) return@mapNotNull null
        part.take(separatorIndex) to part.drop(separatorIndex + 1)
    }
    .toMap()

private fun List<String>.findValue(prefix: String): String = firstOrNull { line -> line.startsWith(prefix, ignoreCase = true) }
    ?.substringAfter(prefix)
    ?.trim()
    .orEmpty()

private fun String.extractBetween(start: String, end: String): String = substringAfter(start, "")
    .substringBefore(end, "")
    .trim()

private fun String.toBrowserUrl(): String {
    val trimmed = trim()
    return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

private fun String?.orDash(): String = orEmpty().ifBlank { SharedQrInfoDefaults.EMPTY_VALUE }

private fun SharedQrInfoRowModel.takeIfValueNotBlank(): SharedQrInfoRowModel? = takeIf { row -> row.value.isNotBlank() }

private data class SharedQrInfoRowModel(
    val labelRes: StringResource,
    val value: String,
    val isCopyEnabled: Boolean = true,
    val isOpenLinkEnabled: Boolean = false
)

private object SharedQrInfoDefaults {
    const val EMPTY_VALUE = "-"
    val sectionSpacing = BrutalSpacing.Space16

    object Container {
        val borderWidth = 0.5.dp
        val padding = BrutalSpacing.Space12
    }

    object Divider {
        val verticalPadding = BrutalSpacing.Space8
    }

    object Content {
        const val WEIGHT = 1f
    }

    object ActionButton {
        val size = 30.dp
        val spacing = BrutalSpacing.Space8
    }

    object Value {
        const val MAX_LINES = 2
    }

    object Text {
        val spacing = 3.dp
        val lineHeight = 14.sp
    }

    object Icon {
        val borderWidth = 1.5.dp
        val padding = BrutalSpacing.Space12
    }
}
