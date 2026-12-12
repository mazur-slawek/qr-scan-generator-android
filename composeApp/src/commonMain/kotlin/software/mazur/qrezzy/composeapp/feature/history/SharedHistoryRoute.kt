package software.mazur.qrezzy.composeapp.feature.history

sealed class SharedHistoryRoute(val route: String) {
    data object List : SharedHistoryRoute("history_list")

    data object Details : SharedHistoryRoute("history_details/{historyId}") {
        const val HISTORY_ID_ARG = "historyId"
        const val INVALID_HISTORY_ID = -1L

        fun createRoute(historyId: Long): String = "history_details/$historyId"
    }
}
