package software.mazur.qrezzy.composeapp.platform

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val sectionDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val itemTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val detailsDateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy • HH:mm")

actual fun formatHistorySectionDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(sectionDateFormatter)

actual fun formatHistoryItemTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(itemTimeFormatter)

actual fun formatHistoryDetailsDateTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(detailsDateTimeFormatter)
