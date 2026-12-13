@file:Suppress("LongParameterList")

package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import software.mazur.qrezzy.composeapp.components.SharedFeedbackSnackbarHost
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiEvent
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryEmptyAction
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiEvent
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalIosOverlayChromeVisible
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedQrActions
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_delete_error
import software.mazur.qrezzy.composeapp.resources.history_details_delete_error
import software.mazur.qrezzy.composeapp.resources.history_details_favorite_error
import software.mazur.qrezzy.composeapp.resources.history_details_qr_style_save_failed
import software.mazur.qrezzy.composeapp.resources.history_details_qr_style_saved
import software.mazur.qrezzy.composeapp.resources.history_details_save_error
import software.mazur.qrezzy.composeapp.resources.history_details_save_success
import software.mazur.qrezzy.composeapp.resources.history_details_share_error
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase
import software.mazur.qrezzy.domain.qr.usecase.UpdateQrStyleUseCase

data class SharedHistoryDependencies(
    val observeQrItemsUseCase: ObserveQrItemsUseCase,
    val getQrByIdUseCase: GetQrByIdUseCase,
    val deleteQrItemsUseCase: DeleteQrItemsUseCase,
    val toggleQrFavoriteUseCase: ToggleQrFavoriteUseCase,
    val updateQrStyleUseCase: UpdateQrStyleUseCase,
    val qrRenderer: SharedQrRenderer,
    val qrActions: SharedQrActions,
    val feedbackNotifier: SharedFeedbackNotifier? = null,
    val errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
)

@Composable
fun SharedHistoryNavHost(
    dependencies: SharedHistoryDependencies,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onEmptyActionClick: ((SharedHistoryEmptyAction) -> Unit)? = null,
    initialDebugHistoryId: Long? = null,
    reselectTick: Int = 0
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()

    val showFeedback: (String) -> Unit = remember(dependencies.feedbackNotifier, snackbarHostState, feedbackScope) {
        { message ->
            val notifier = dependencies.feedbackNotifier
            if (notifier != null) {
                notifier.showMessage(message)
            } else {
                feedbackScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    LaunchedEffect(reselectTick) {
        if (reselectTick > 0) {
            navController.popBackStack(route = SharedHistoryRoute.List.route, inclusive = false)
        }
    }

    if (initialDebugHistoryId != null) {
        LaunchedEffect(initialDebugHistoryId) {
            navController.navigate(SharedHistoryRoute.Details.createRoute(initialDebugHistoryId)) {
                launchSingleTop = true
            }
        }
    }

    val listScope = rememberCoroutineScope()
    val listController = remember(dependencies) {
        SharedHistoryListController(
            observeQrItemsUseCase = dependencies.observeQrItemsUseCase,
            deleteQrItemsUseCase = dependencies.deleteQrItemsUseCase,
            toggleQrFavoriteUseCase = dependencies.toggleQrFavoriteUseCase,
            scope = listScope,
            errorReporter = dependencies.errorReporter
        )
    }

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = SharedHistoryRoute.List.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(SharedHistoryRoute.List.route) {
                val uiState by listController.uiState.collectAsState()
                val deleteErrorMessage = stringResource(QrezzyRes.string.history_delete_error)
                val favoriteErrorMessage = stringResource(QrezzyRes.string.history_details_favorite_error)

                LaunchedEffect(listController) {
                    listController.events.collect { event ->
                        when (event) {
                            SharedHistoryListUiEvent.DeleteFailed -> showFeedback(deleteErrorMessage)
                            SharedHistoryListUiEvent.FavoriteUpdateFailed -> showFeedback(favoriteErrorMessage)
                        }
                    }
                }

                val isListChromeVisible = currentRoute == SharedHistoryRoute.List.route && !uiState.isDeleteConfirmationVisible
                CompositionLocalProvider(LocalIosOverlayChromeVisible provides isListChromeVisible) {
                    SharedHistoryListScreen(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onHistoryItemClick = { historyId ->
                            navController.navigate(SharedHistoryRoute.Details.createRoute(historyId)) {
                                launchSingleTop = true
                            }
                        },
                        onSearchQueryChange = listController::onSearchQueryChange,
                        onClearSearchQuery = listController::onClearSearchQuery,
                        onTabSelected = listController::onTabSelected,
                        onEnterDeleteMode = listController::onEnterDeleteMode,
                        onExitDeleteMode = listController::onExitDeleteMode,
                        onToggleItemSelection = listController::onHistoryItemToggleSelection,
                        onDeleteSelected = listController::onDeleteSelected,
                        onDeleteConfirmationDismiss = listController::onDeleteConfirmationDismiss,
                        onDeleteConfirmationConfirm = listController::onDeleteConfirmationConfirm,
                        onFavoriteClick = listController::onFavoriteClick,
                        onRetryClick = listController::onRetryLoad,
                        onEmptyActionClick = onEmptyActionClick
                    )
                }
            }

            composable(
                route = SharedHistoryRoute.Details.route,
                arguments = listOf(
                    navArgument(SharedHistoryRoute.Details.HISTORY_ID_ARG) { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val historyId = backStackEntry.arguments?.read {
                    getLongOrNull(SharedHistoryRoute.Details.HISTORY_ID_ARG)
                } ?: SharedHistoryRoute.Details.INVALID_HISTORY_ID
                SharedHistoryDetailsRouteContent(
                    historyId = historyId,
                    dependencies = dependencies,
                    isActiveDestination = currentRoute == SharedHistoryRoute.Details.route,
                    showFeedback = showFeedback,
                    onBack = {
                        if (navController.previousBackStackEntry != null) {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }

        SharedFeedbackSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = LocalHomeBottomBarOverlayPadding.current)
        )
    }
}

@Composable
private fun SharedHistoryDetailsRouteContent(
    historyId: Long,
    dependencies: SharedHistoryDependencies,
    isActiveDestination: Boolean,
    showFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val detailsScope = rememberCoroutineScope()
    val controller = remember(historyId, dependencies) {
        SharedHistoryDetailsController(
            historyId = historyId,
            getQrByIdUseCase = dependencies.getQrByIdUseCase,
            deleteQrItemsUseCase = dependencies.deleteQrItemsUseCase,
            toggleQrFavoriteUseCase = dependencies.toggleQrFavoriteUseCase,
            updateQrStyleUseCase = dependencies.updateQrStyleUseCase,
            qrRenderer = dependencies.qrRenderer,
            qrActions = dependencies.qrActions,
            scope = detailsScope,
            errorReporter = dependencies.errorReporter
        )
    }
    val uiState by controller.uiState.collectAsState()
    val saveSuccessMessage = stringResource(QrezzyRes.string.history_details_save_success)
    val saveErrorMessage = stringResource(QrezzyRes.string.history_details_save_error)
    val shareErrorMessage = stringResource(QrezzyRes.string.history_details_share_error)
    val qrStyleSavedMessage = stringResource(QrezzyRes.string.history_details_qr_style_saved)
    val qrStyleSaveFailedMessage = stringResource(QrezzyRes.string.history_details_qr_style_save_failed)
    val deleteErrorMessage = stringResource(QrezzyRes.string.history_details_delete_error)
    val favoriteErrorMessage = stringResource(QrezzyRes.string.history_details_favorite_error)

    LaunchedEffect(controller) {
        controller.load()
    }

    LaunchedEffect(controller) {
        controller.events.collect { event ->
            when (event) {
                SharedHistoryDetailsUiEvent.SaveSuccess -> showFeedback(saveSuccessMessage)
                SharedHistoryDetailsUiEvent.SaveError -> showFeedback(saveErrorMessage)
                SharedHistoryDetailsUiEvent.ShareError -> showFeedback(shareErrorMessage)
                SharedHistoryDetailsUiEvent.QrStyleSaved -> showFeedback(qrStyleSavedMessage)
                SharedHistoryDetailsUiEvent.QrStyleSaveFailed -> showFeedback(qrStyleSaveFailedMessage)
                SharedHistoryDetailsUiEvent.DeleteFailed -> showFeedback(deleteErrorMessage)
                SharedHistoryDetailsUiEvent.FavoriteUpdateFailed -> showFeedback(favoriteErrorMessage)
                SharedHistoryDetailsUiEvent.OnBack -> onBack()
            }
        }
    }

    val isDetailsChromeVisible = isActiveDestination &&
        !uiState.isDeleteConfirmationVisible &&
        !uiState.qrStyleEditor.isDialogVisible
    CompositionLocalProvider(LocalIosOverlayChromeVisible provides isDetailsChromeVisible) {
        SharedHistoryDetailsScreen(
            uiState = uiState,
            onBackClick = onBack,
            onRetryClick = controller::onRetryLoad,
            onFavoriteClick = controller::onFavoriteClick,
            onCustomizeQrClick = controller::onCustomizeQrClick,
            onDismissCustomizeQrDialog = controller::onDismissCustomizeQrDialog,
            onQrColorSelected = controller::onQrColorSelected,
            onBackgroundColorSelected = controller::onBackgroundColorSelected,
            onPatternStyleSelected = controller::onPatternStyleSelected,
            onErrorCorrectionSelected = controller::onErrorCorrectionSelected,
            onResetQrStyleClick = controller::onResetQrStyleClick,
            onSaveQrStyleClick = controller::onSaveQrStyleClick,
            onShareClick = controller::onShareQrCodeClick,
            onDownloadClick = controller::onDownloadQrCodeClick,
            onDeleteClick = controller::onDeleteQrCodeClick,
            onDeleteConfirmationDismiss = controller::onDeleteConfirmationDismiss,
            onDeleteConfirmationConfirm = controller::onDeleteConfirmationConfirm
        )
    }
}
