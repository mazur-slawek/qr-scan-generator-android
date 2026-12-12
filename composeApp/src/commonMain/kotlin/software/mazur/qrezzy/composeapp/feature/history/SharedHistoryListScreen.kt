package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.qrezzy.composeapp.feature.history.mapper.toLabelRes
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_loading_history
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.history_empty_subtitle
import software.mazur.qrezzy.composeapp.resources.history_empty_title
import software.mazur.qrezzy.composeapp.resources.history_error_description
import software.mazur.qrezzy.composeapp.resources.history_error_title
import software.mazur.qrezzy.composeapp.resources.navigation_subtitle_history
import software.mazur.qrezzy.composeapp.resources.navigation_title_history
import software.mazur.qrezzy.domain.qr.model.Qr

@Composable
fun SharedHistoryListScreen(
    uiState: SharedHistoryListUiState,
    onHistoryItemClick: (Long) -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = BrutalSpacing.Space16)
    ) {
        BrutalTopBar(
            title = stringResource(QrezzyRes.string.navigation_title_history),
            subtitle = stringResource(QrezzyRes.string.navigation_subtitle_history)
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        when (uiState) {
            SharedHistoryListUiState.Loading -> SharedHistoryLoadingState()
            SharedHistoryListUiState.Empty -> SharedHistoryEmptyState()
            SharedHistoryListUiState.Error -> SharedHistoryErrorState(onRetryClick = onRetryClick)
            is SharedHistoryListUiState.Content -> SharedHistoryItemsList(
                items = uiState.items,
                onHistoryItemClick = onHistoryItemClick
            )
        }
    }
}

@Composable
private fun SharedHistoryLoadingState() {
    val loadingDescription = stringResource(QrezzyRes.string.accessibility_loading_history)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = loadingDescription }
        )
    }
}

@Composable
private fun SharedHistoryEmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        BrutalNotice(
            title = stringResource(QrezzyRes.string.history_empty_title),
            description = stringResource(QrezzyRes.string.history_empty_subtitle)
        )
    }
}

@Composable
private fun SharedHistoryErrorState(onRetryClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column {
            BrutalNotice(
                title = stringResource(QrezzyRes.string.history_error_title),
                description = stringResource(QrezzyRes.string.history_error_description)
            )
            Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
            BrutalButton(
                text = stringResource(QrezzyRes.string.common_retry),
                onClick = onRetryClick,
                elevation = 0.dp
            )
        }
    }
}

@Composable
private fun SharedHistoryItemsList(items: List<Qr>, onHistoryItemClick: (Long) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(BrutalSpacing.Space10),
        contentPadding = PaddingValues(bottom = BrutalSpacing.Space16)
    ) {
        itemsIndexed(
            items = items,
            key = { _, qr -> qr.id }
        ) { _, qr ->
            BrutalListSection {
                BrutalListItem(
                    title = qr.content,
                    subtitle = stringResource(qr.type.toLabelRes()),
                    value = stringResource(qr.source.toLabelRes()),
                    onClick = { onHistoryItemClick(qr.id) },
                    showDivider = false
                )
            }
        }
    }
}
