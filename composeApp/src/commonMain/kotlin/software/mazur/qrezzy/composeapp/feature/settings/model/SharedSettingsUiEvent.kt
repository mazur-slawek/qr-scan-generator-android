package software.mazur.qrezzy.composeapp.feature.settings.model

sealed interface SharedSettingsUiEvent {
    data object AutoSaveEnabled : SharedSettingsUiEvent

    data object AutoSaveDisabled : SharedSettingsUiEvent

    data object VibrationEnabled : SharedSettingsUiEvent

    data object VibrationDisabled : SharedSettingsUiEvent

    data object HistoryLimitChanged : SharedSettingsUiEvent

    data object HistoryCleared : SharedSettingsUiEvent

    data object ClearHistoryFailed : SharedSettingsUiEvent

    data object OpenAppSettingsUnavailable : SharedSettingsUiEvent

    data object EmailUnavailable : SharedSettingsUiEvent

    data object StoreRatingUnavailable : SharedSettingsUiEvent

    data object ExternalLinkUnavailable : SharedSettingsUiEvent
}
