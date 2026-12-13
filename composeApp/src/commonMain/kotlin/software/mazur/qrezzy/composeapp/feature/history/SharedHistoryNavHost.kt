package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase

@Composable
fun SharedHistoryNavHost(
    observeQrItemsUseCase: ObserveQrItemsUseCase,
    getQrByIdUseCase: GetQrByIdUseCase,
    modifier: Modifier = Modifier,
    initialDebugHistoryId: Long? = null,
    reselectTick: Int = 0
) {
    val navController = rememberNavController()
    var historyRetryAttempt by remember { mutableIntStateOf(0) }
    val historyListStateFlow = remember(observeQrItemsUseCase, historyRetryAttempt) {
        observeSharedHistoryListState(observeQrItemsUseCase)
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

    NavHost(
        navController = navController,
        startDestination = SharedHistoryRoute.List.route,
        modifier = modifier
    ) {
        composable(SharedHistoryRoute.List.route) {
            val uiState by historyListStateFlow.collectAsState(initial = SharedHistoryListUiState.Loading)
            SharedHistoryListScreen(
                uiState = uiState,
                onHistoryItemClick = { historyId ->
                    navController.navigate(SharedHistoryRoute.Details.createRoute(historyId)) {
                        launchSingleTop = true
                    }
                },
                onRetryClick = { historyRetryAttempt++ }
            )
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
            var detailsRetryAttempt by remember(historyId) { mutableIntStateOf(0) }
            val detailsState by produceState<SharedHistoryDetailsUiState>(
                initialValue = SharedHistoryDetailsUiState.Loading,
                key1 = historyId,
                key2 = getQrByIdUseCase,
                key3 = detailsRetryAttempt
            ) {
                value = SharedHistoryDetailsUiState.Loading
                value = loadSharedHistoryDetailsState(historyId = historyId, getQrByIdUseCase = getQrByIdUseCase)
            }
            SharedHistoryDetailsScreen(
                uiState = detailsState,
                onBackClick = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    }
                },
                onRetryClick = { detailsRetryAttempt++ }
            )
        }
    }
}
