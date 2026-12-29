package software.mazur.qrezzy.composeapp.platform

expect fun formatHistorySectionDate(epochMillis: Long): String

expect fun formatHistoryItemTime(epochMillis: Long): String

expect fun formatHistoryDetailsDateTime(epochMillis: Long): String

expect fun formatHistorySummaryDateTime(epochMillis: Long): String
