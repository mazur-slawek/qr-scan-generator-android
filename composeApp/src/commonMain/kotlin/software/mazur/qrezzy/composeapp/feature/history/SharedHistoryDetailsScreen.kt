package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.composeapp.feature.history.mapper.toLabelRes
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_back
import software.mazur.qrezzy.composeapp.resources.accessibility_loading_qr_details
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.history_details_back_to_history
import software.mazur.qrezzy.composeapp.resources.history_details_error_description
import software.mazur.qrezzy.composeapp.resources.history_details_error_title
import software.mazur.qrezzy.composeapp.resources.history_details_not_found_description
import software.mazur.qrezzy.composeapp.resources.history_details_not_found_title
import software.mazur.qrezzy.composeapp.resources.history_details_record_id
import software.mazur.qrezzy.composeapp.resources.history_details_subtitle
import software.mazur.qrezzy.composeapp.resources.history_details_title
import software.mazur.qrezzy.composeapp.resources.qr_details_section_content
import software.mazur.qrezzy.composeapp.resources.qr_details_section_details
import software.mazur.qrezzy.composeapp.resources.qr_details_source
import software.mazur.qrezzy.composeapp.resources.qr_details_type
import software.mazur.qrezzy.domain.qr.model.Qr

@Composable
fun SharedHistoryDetailsScreen(
    uiState: SharedHistoryDetailsUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = BrutalSpacing.Space16)
    ) {
        BrutalTopBar(
            title = stringResource(QrezzyRes.string.history_details_title),
            subtitle = stringResource(QrezzyRes.string.history_details_subtitle),
            navigation = {
                BrutalTopBarButton(
                    onClick = onBackClick,
                    iconPainter = painterResource(BrutalResources.drawable.ic_back),
                    label = stringResource(QrezzyRes.string.accessibility_back),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        when (uiState) {
            SharedHistoryDetailsUiState.Loading -> SharedHistoryDetailsLoadingState()
            is SharedHistoryDetailsUiState.Content -> SharedHistoryDetailsContent(qr = uiState.qr)
            is SharedHistoryDetailsUiState.NotFound -> SharedHistoryDetailsNotFoundState(onBackClick = onBackClick)
            is SharedHistoryDetailsUiState.Error -> SharedHistoryDetailsErrorState(
                onRetryClick = onRetryClick,
                onBackClick = onBackClick
            )
        }
    }
}

@Composable
private fun SharedHistoryDetailsLoadingState() {
    val loadingDescription = stringResource(QrezzyRes.string.accessibility_loading_qr_details)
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
private fun SharedHistoryDetailsContent(qr: Qr) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = BrutalSpacing.Space16)
    ) {
        item(key = DETAILS_METADATA_SECTION_KEY) {
            BrutalListSection(title = stringResource(QrezzyRes.string.qr_details_section_details)) {
                Column {
                    BrutalListItem(
                        title = stringResource(QrezzyRes.string.qr_details_type),
                        value = stringResource(qr.type.toLabelRes())
                    )
                    BrutalListItem(
                        title = stringResource(QrezzyRes.string.qr_details_source),
                        value = stringResource(qr.source.toLabelRes())
                    )
                    BrutalListItem(
                        title = stringResource(QrezzyRes.string.history_details_record_id),
                        value = "#${qr.id}",
                        showDivider = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        }

        item(key = DETAILS_CONTENT_SECTION_KEY) {
            BrutalListSection(title = stringResource(QrezzyRes.string.qr_details_section_content)) {
                SelectionContainer {
                    Text(
                        text = qr.content,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(BrutalSpacing.Space16)
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedHistoryDetailsNotFoundState(onBackClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        BrutalNotice(
            title = stringResource(QrezzyRes.string.history_details_not_found_title),
            description = stringResource(QrezzyRes.string.history_details_not_found_description)
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        BrutalButton(
            text = stringResource(QrezzyRes.string.history_details_back_to_history),
            onClick = onBackClick,
            elevation = 0.dp
        )
    }
}

@Composable
private fun SharedHistoryDetailsErrorState(onRetryClick: () -> Unit, onBackClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        BrutalNotice(
            title = stringResource(QrezzyRes.string.history_details_error_title),
            description = stringResource(QrezzyRes.string.history_details_error_description)
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        BrutalButton(
            text = stringResource(QrezzyRes.string.common_retry),
            onClick = onRetryClick,
            elevation = 0.dp
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space10))
        BrutalButton(
            text = stringResource(QrezzyRes.string.history_details_back_to_history),
            onClick = onBackClick,
            containerColor = MaterialTheme.colorScheme.surface,
            depthColor = BrutalTheme.accents.purple,
            elevation = 0.dp
        )
    }
}

private const val DETAILS_METADATA_SECTION_KEY = "shared_history_details_metadata"
private const val DETAILS_CONTENT_SECTION_KEY = "shared_history_details_content"
