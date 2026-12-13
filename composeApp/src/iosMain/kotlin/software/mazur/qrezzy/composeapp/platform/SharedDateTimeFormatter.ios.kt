package software.mazur.qrezzy.composeapp.platform

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone

private const val MILLIS_PER_SECOND = 1_000.0

actual fun formatHistorySectionDate(epochMillis: Long): String = formatEpochMillis(epochMillis = epochMillis, pattern = "dd.MM.yyyy")

actual fun formatHistoryItemTime(epochMillis: Long): String = formatEpochMillis(epochMillis = epochMillis, pattern = "HH:mm")

actual fun formatHistoryDetailsDateTime(epochMillis: Long): String =
    formatEpochMillis(epochMillis = epochMillis, pattern = "dd.MM.yyyy • HH:mm")

actual fun formatHistorySummaryDateTime(epochMillis: Long): String =
    formatEpochMillis(epochMillis = epochMillis, pattern = "dd.MM.yyyy HH:mm")

private fun formatEpochMillis(epochMillis: Long, pattern: String): String {
    val formatter = NSDateFormatter().apply {
        dateFormat = pattern
        locale = NSLocale(localeIdentifier = "en_US_POSIX")
        timeZone = NSTimeZone.localTimeZone
    }
    val date = NSDate.dateWithTimeIntervalSince1970(epochMillis / MILLIS_PER_SECOND)
    return formatter.stringFromDate(date)
}
