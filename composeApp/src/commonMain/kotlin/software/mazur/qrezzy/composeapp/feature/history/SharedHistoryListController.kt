package software.mazur.qrezzy.composeapp.feature.history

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
import software.mazur.qrezzy.composeapp.components.qr.readableLabel
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiEvent
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistorySectionUi
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.formatHistorySectionDate
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SharedHistoryListController(
    private val observeQrItemsUseCase: ObserveQrItemsUseCase,
    private val deleteQrItemsUseCase: DeleteQrItemsUseCase,
    private val toggleQrFavoriteUseCase: ToggleQrFavoriteUseCase,
    private val scope: CoroutineScope,
    private val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter,
    private val sectionDateFormatter: (Long) -> String = ::formatHistorySectionDate
) {
    private val selectedTab = MutableStateFlow(SharedHistoryTab.ALL)
    private val searchQuery = MutableStateFlow("")
    private val deleteModeState = MutableStateFlow(DeleteModeState())
    private val retryTrigger = MutableStateFlow(0)

    private val _events = MutableSharedFlow<SharedHistoryListUiEvent>()
    val events: SharedFlow<SharedHistoryListUiEvent> = _events.asSharedFlow()

    private val observedItemsFlow: Flow<ObservedHistoryState> = retryTrigger.flatMapLatest {
        observeQrItemsUseCase()
            .map<List<Qr>, ObservedHistoryState> { items -> ObservedHistoryState.Loaded(items) }
            .onStart { emit(ObservedHistoryState.Loading) }
            .catch { error ->
                if (error is CancellationException) throw error
                errorReporter.recordException(error)
                emit(ObservedHistoryState.Error)
            }
    }

    val uiState: StateFlow<SharedHistoryListUiState> = combine(
        observedItemsFlow,
        selectedTab,
        deleteModeState,
        searchQuery
    ) { observed, tab, deleteMode, query ->
        when (observed) {
            ObservedHistoryState.Loading -> SharedHistoryListUiState(
                selectedTab = tab,
                searchQuery = query,
                isInitialLoading = true,
                hasReadError = false
            )

            ObservedHistoryState.Error -> SharedHistoryListUiState(
                selectedTab = tab,
                searchQuery = query,
                isInitialLoading = false,
                hasReadError = true
            )

            is ObservedHistoryState.Loaded -> {
                val visibleItems = observed.items
                    .filterByTab(tab)
                    .filterBySearchQuery(query)
                val favoriteItems = visibleItems.filter { qr -> qr.isFavorite }
                val regularItems = visibleItems.filterNot { qr -> qr.isFavorite }
                val visibleIds = visibleItems.mapTo(mutableSetOf()) { it.id }

                SharedHistoryListUiState(
                    favoriteItems = favoriteItems,
                    sections = regularItems.toHistorySections(sectionDateFormatter),
                    selectedTab = tab,
                    searchQuery = query,
                    isInitialLoading = false,
                    hasReadError = false,
                    isDeleteModeEnabled = deleteMode.isEnabled,
                    selectedItemIds = deleteMode.selectedItemIds.intersect(visibleIds),
                    isDeleteConfirmationVisible = deleteMode.isDeleteConfirmationVisible
                )
            }
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SharedHistoryListUiState()
    )

    fun onRetryLoad() {
        retryTrigger.update { it + 1 }
    }

    fun onSearchQueryChange(query: String) {
        if (deleteModeState.value.isEnabled) return
        searchQuery.value = query
    }

    fun onClearSearchQuery() {
        searchQuery.value = ""
    }

    fun onTabSelected(tab: SharedHistoryTab) {
        if (deleteModeState.value.isEnabled) return
        selectedTab.value = tab
    }

    fun onEnterDeleteMode() {
        deleteModeState.value = DeleteModeState(
            isEnabled = true,
            selectedItemIds = emptySet(),
            isDeleteConfirmationVisible = false
        )
    }

    fun onExitDeleteMode() {
        deleteModeState.value = DeleteModeState()
    }

    fun onHistoryItemToggleSelection(itemId: Long) {
        if (!deleteModeState.value.isEnabled) return

        deleteModeState.update { current ->
            val updated = if (itemId in current.selectedItemIds) {
                current.selectedItemIds - itemId
            } else {
                current.selectedItemIds + itemId
            }
            current.copy(selectedItemIds = updated)
        }
    }

    fun onDeleteSelected() {
        if (deleteModeState.value.selectedItemIds.isEmpty()) return
        deleteModeState.update { state -> state.copy(isDeleteConfirmationVisible = true) }
    }

    fun onDeleteConfirmationDismiss() {
        deleteModeState.update { state -> state.copy(isDeleteConfirmationVisible = false) }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onDeleteConfirmationConfirm() {
        val selectedIds = deleteModeState.value.selectedItemIds
        if (selectedIds.isEmpty()) return

        scope.launch {
            try {
                deleteQrItemsUseCase(ids = selectedIds.toList())
                onExitDeleteMode()
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                deleteModeState.update { state -> state.copy(isDeleteConfirmationVisible = false) }
                _events.emit(SharedHistoryListUiEvent.DeleteFailed)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun onFavoriteClick(qr: Qr) {
        if (deleteModeState.value.isEnabled) return

        scope.launch {
            try {
                toggleQrFavoriteUseCase(id = qr.id, isFavorite = !qr.isFavorite)
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (error: Throwable) {
                errorReporter.recordException(error)
                _events.emit(SharedHistoryListUiEvent.FavoriteUpdateFailed)
            }
        }
    }

    private fun List<Qr>.filterByTab(tab: SharedHistoryTab): List<Qr> =
        tab.source?.let { source -> filter { item -> item.source == source } } ?: this

    private fun List<Qr>.filterBySearchQuery(query: String): List<Qr> {
        val normalized = query.trim()
        if (normalized.length < SEARCH_QUERY_MIN_LENGTH) return this

        return filter { qr ->
            qr.readableLabel.contains(normalized, ignoreCase = true) ||
                qr.content.contains(normalized, ignoreCase = true)
        }
    }

    private fun List<Qr>.toHistorySections(formatDate: (Long) -> String): List<SharedHistorySectionUi> =
        groupBy { item -> formatDate(item.createdAt) }.map { (date, items) ->
            SharedHistorySectionUi(date = date, items = items)
        }

    private sealed interface ObservedHistoryState {
        data object Loading : ObservedHistoryState

        data object Error : ObservedHistoryState

        data class Loaded(val items: List<Qr>) : ObservedHistoryState
    }

    private data class DeleteModeState(
        val isEnabled: Boolean = false,
        val selectedItemIds: Set<Long> = emptySet(),
        val isDeleteConfirmationVisible: Boolean = false
    )

    private companion object {
        const val SEARCH_QUERY_MIN_LENGTH = 2
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
