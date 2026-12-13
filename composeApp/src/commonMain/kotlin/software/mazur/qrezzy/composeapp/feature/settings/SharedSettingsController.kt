@file:Suppress("LongParameterList", "TooManyFunctions")

package software.mazur.qrezzy.composeapp.feature.settings

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.feature.settings.model.SharedSettingsUiEvent
import software.mazur.qrezzy.composeapp.feature.settings.model.SharedSettingsUiState
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedSettingsPlatformServices
import software.mazur.qrezzy.domain.qr.model.HistorySummary
import software.mazur.qrezzy.domain.qr.usecase.ClearHistoryUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetHistorySummaryUseCase
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppLanguageUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppThemeUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAutoSaveScansUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetHistoryLimitUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetVibrationEnabledUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SharedSettingsController(
    private val observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    private val setAppLanguageUseCase: SetAppLanguageUseCase,
    private val setAppThemeUseCase: SetAppThemeUseCase,
    private val setAutoSaveScansUseCase: SetAutoSaveScansUseCase,
    private val setVibrationEnabledUseCase: SetVibrationEnabledUseCase,
    private val setHistoryLimitUseCase: SetHistoryLimitUseCase,
    private val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase,
    private val getHistorySummaryUseCase: GetHistorySummaryUseCase,
    private val clearHistoryUseCase: ClearHistoryUseCase,
    private val platformServices: SharedSettingsPlatformServices,
    private val scope: CoroutineScope,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    private val historySummary = MutableStateFlow(HistorySummary(itemsCount = 0, latestCreatedAt = null))
    private val showClearHistoryDialog = MutableStateFlow(false)
    private val showHistoryLimitReachedPopup = MutableStateFlow(false)
    private val retryTrigger = MutableStateFlow(0)

    private val _events = MutableSharedFlow<SharedSettingsUiEvent>()
    val events: SharedFlow<SharedSettingsUiEvent> = _events.asSharedFlow()

    private val observedSettingsFlow: Flow<ObservedSettingsState> = retryTrigger.flatMapLatest {
        observeAppSettingsUseCase()
            .map<AppSettings, ObservedSettingsState> { settings -> ObservedSettingsState.Loaded(settings) }
            .onStart { emit(ObservedSettingsState.Loading) }
            .catch { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
                emit(ObservedSettingsState.Error)
            }
    }

    val uiState: StateFlow<SharedSettingsUiState> = combine(
        observedSettingsFlow,
        historySummary,
        showClearHistoryDialog,
        showHistoryLimitReachedPopup
    ) { observed, summary, showClearDialog, showLimitReachedPopup ->
        when (observed) {
            ObservedSettingsState.Loading -> SharedSettingsUiState(isLoading = true, hasReadError = false)
            ObservedSettingsState.Error -> SharedSettingsUiState(isLoading = false, hasReadError = true)
            is ObservedSettingsState.Loaded -> SharedSettingsUiState(
                isLoading = false,
                hasReadError = false,
                theme = observed.settings.theme,
                language = observed.settings.language,
                historyLimit = observed.settings.historyLimit,
                autoSaveScans = observed.settings.autoSaveScans,
                vibrationEnabled = observed.settings.vibrationEnabled,
                historyItemsCount = summary.itemsCount,
                latestHistoryItemCreatedAt = summary.latestCreatedAt,
                showClearHistoryDialog = showClearDialog,
                showHistoryLimitReachedPopup = showLimitReachedPopup
            )
        }
    }.stateIn(
        scope = scope,
        initialValue = SharedSettingsUiState(isLoading = true),
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS)
    )

    fun onRetryLoad() {
        retryTrigger.update { it + 1 }
    }

    fun onLanguageSelected(language: AppLanguage) {
        launchSafely {
            setAppLanguageUseCase(language)
            platformServices.applyLanguage(language)
        }
    }

    fun onThemeSelected(theme: AppTheme) {
        launchSafely {
            setAppThemeUseCase(theme)
        }
    }

    fun onAutoSaveScansChanged(value: Boolean) {
        launchSafely {
            setAutoSaveScansUseCase(value)
            _events.emit(
                if (value) SharedSettingsUiEvent.AutoSaveEnabled else SharedSettingsUiEvent.AutoSaveDisabled
            )
        }
    }

    fun onVibrationEnabledChanged(value: Boolean) {
        launchSafely {
            setVibrationEnabledUseCase(value)
            if (value) {
                platformServices.vibrateShort()
            }
            _events.emit(
                if (value) SharedSettingsUiEvent.VibrationEnabled else SharedSettingsUiEvent.VibrationDisabled
            )
        }
    }

    fun onHistoryLimitSelected(limit: HistoryLimit) {
        errorReporter.log("Settings: history limit selected")
        launchSafely {
            setHistoryLimitUseCase(limit)
            loadHistorySummary()
            loadHistoryLimitState()

            if (showHistoryLimitReachedPopup.value) {
                errorReporter.log("Settings: selected history limit already reached")
            }
            _events.emit(SharedSettingsUiEvent.HistoryLimitChanged)
        }
    }

    fun refreshHistoryLimitState() {
        launchSafely {
            loadHistoryLimitState()
        }
    }

    fun refreshHistorySummary() {
        launchSafely {
            loadHistorySummary()
        }
    }

    fun onClearHistoryClick() {
        errorReporter.log("Settings: clear history dialog opened")
        showClearHistoryDialog.value = true
    }

    fun onClearHistoryDialogDismissed() {
        showClearHistoryDialog.value = false
    }

    @Suppress("TooGenericExceptionCaught")
    fun onClearHistoryConfirmed() {
        errorReporter.log("Settings: clear history confirmed")
        scope.launch {
            try {
                clearHistoryUseCase()
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.log("Settings: clear history failed")
                errorReporter.recordException(error)
                showClearHistoryDialog.value = false
                _events.emit(SharedSettingsUiEvent.ClearHistoryFailed)
                return@launch
            }

            errorReporter.log("Settings: history cleared successfully")
            showClearHistoryDialog.value = false
            historySummary.value = HistorySummary(itemsCount = 0, latestCreatedAt = null)
            showHistoryLimitReachedPopup.value = false
            runSafely { loadHistorySummary() }
            runSafely { loadHistoryLimitState() }
            _events.emit(SharedSettingsUiEvent.HistoryCleared)
        }
    }

    fun onOpenAppSettingsClick() {
        if (!platformServices.openAppSettings()) {
            scope.launch { _events.emit(SharedSettingsUiEvent.OpenAppSettingsUnavailable) }
        }
    }

    fun onOpenExternalUrlClick(url: String) {
        if (!platformServices.openExternalUrl(url)) {
            scope.launch { _events.emit(SharedSettingsUiEvent.ExternalLinkUnavailable) }
        }
    }

    fun onSendEmailClick(address: String, subject: String) {
        if (!platformServices.sendEmail(address = address, subject = subject)) {
            scope.launch { _events.emit(SharedSettingsUiEvent.EmailUnavailable) }
        }
    }

    fun onShareAppClick(text: String, chooserTitle: String) {
        platformServices.shareText(text = text, chooserTitle = chooserTitle)
    }

    fun onOpenStoreRatingClick() {
        if (!platformServices.openStoreRating()) {
            scope.launch { _events.emit(SharedSettingsUiEvent.StoreRatingUnavailable) }
        }
    }

    private suspend fun loadHistoryLimitState() {
        val status = getHistoryLimitStatusUseCase()
        showHistoryLimitReachedPopup.value = status.isLimitReached
    }

    private suspend fun loadHistorySummary() {
        historySummary.value = getHistorySummaryUseCase()
    }

    private fun launchSafely(block: suspend () -> Unit) {
        scope.launch {
            runSafely(block)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun runSafely(block: suspend () -> Unit) {
        try {
            block()
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
        }
    }

    private sealed interface ObservedSettingsState {
        data object Loading : ObservedSettingsState

        data object Error : ObservedSettingsState

        data class Loaded(val settings: AppSettings) : ObservedSettingsState
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
