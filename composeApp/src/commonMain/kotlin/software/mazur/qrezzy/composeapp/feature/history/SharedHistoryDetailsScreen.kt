@file:Suppress("LongParameterList", "TooManyFunctions")

package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.brutalkit.resources.ic_edit
import software.mazur.qrezzy.composeapp.components.SharedOverlayTopBarContainer
import software.mazur.qrezzy.composeapp.components.qr.SharedCustomizeQrDialog
import software.mazur.qrezzy.composeapp.components.qr.SharedQrInfo
import software.mazur.qrezzy.composeapp.components.qr.SharedQrPreview
import software.mazur.qrezzy.composeapp.feature.history.components.SharedDeleteQrConfirmationDialog
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryDetailsUiState
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_add_favorite
import software.mazur.qrezzy.composeapp.resources.accessibility_back
import software.mazur.qrezzy.composeapp.resources.accessibility_loading_qr_details
import software.mazur.qrezzy.composeapp.resources.accessibility_remove_favorite
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.customize_qr_dense_pattern_fallback_notice
import software.mazur.qrezzy.composeapp.resources.customize_qr_title
import software.mazur.qrezzy.composeapp.resources.history_details_back_to_history
import software.mazur.qrezzy.composeapp.resources.history_details_delete
import software.mazur.qrezzy.composeapp.resources.history_details_download
import software.mazur.qrezzy.composeapp.resources.history_details_error_description
import software.mazur.qrezzy.composeapp.resources.history_details_error_title
import software.mazur.qrezzy.composeapp.resources.history_details_not_found_description
import software.mazur.qrezzy.composeapp.resources.history_details_not_found_title
import software.mazur.qrezzy.composeapp.resources.history_details_share
import software.mazur.qrezzy.composeapp.resources.history_details_subtitle
import software.mazur.qrezzy.composeapp.resources.history_details_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_favorite_off
import software.mazur.qrezzy.composeapp.resources.qrezzy_favorite_on
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle

@Composable
fun SharedHistoryDetailsScreen(
    uiState: SharedHistoryDetailsUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onCustomizeQrClick: () -> Unit,
    onDismissCustomizeQrDialog: () -> Unit,
    onQrColorSelected: (Long) -> Unit,
    onBackgroundColorSelected: (Long) -> Unit,
    onPatternStyleSelected: (QrPatternStyle) -> Unit,
    onErrorCorrectionSelected: (QrErrorCorrection) -> Unit,
    onResetQrStyleClick: () -> Unit,
    onSaveQrStyleClick: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteConfirmationDismiss: () -> Unit,
    onDeleteConfirmationConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isDeleteConfirmationVisible) {
        SharedDeleteQrConfirmationDialog(
            onCancelClick = onDeleteConfirmationDismiss,
            onConfirmClick = onDeleteConfirmationConfirm
        )
    }

    if (uiState.qrStyleEditor.isDialogVisible) {
        SharedCustomizeQrDialog(
            imageBitmap = uiState.editPreviewImage?.imageBitmap,
            style = uiState.qrStyleEditor.draftStyle,
            isEditMode = true,
            onQrColorSelected = onQrColorSelected,
            onBackgroundColorSelected = onBackgroundColorSelected,
            onPatternStyleSelected = onPatternStyleSelected,
            onErrorCorrectionSelected = onErrorCorrectionSelected,
            onCancelClick = onDismissCustomizeQrDialog,
            onResetClick = onResetQrStyleClick,
            onApplyClick = onSaveQrStyleClick,
            isApplyEnabled = uiState.qrStyleEditor.canApply,
            showDensePatternFallbackNotice = uiState.editPreviewImage?.usedSquarePatternFallback == true
        )
    }

    SharedOverlayTopBarContainer(
        horizontalPadding = SharedHistoryDetailsScreenDefaults.screenHorizontalPadding,
        modifier = modifier,
        topBar = {
            SharedHistoryDetailsTopBar(
                qr = uiState.qr,
                onBackClick = onBackClick,
                onFavoriteClick = onFavoriteClick,
                onCustomizeQrClick = onCustomizeQrClick
            )
        }
    ) { topContentPadding ->
        when {
            uiState.isLoading -> SharedHistoryDetailsLoadingState()
            uiState.isMissing -> SharedHistoryDetailsMissingState(onBackClick = onBackClick)
            uiState.hasReadError -> SharedHistoryDetailsErrorState(
                onRetryClick = onRetryClick,
                onBackClick = onBackClick
            )
            uiState.qr != null -> SharedHistoryDetailsContent(
                uiState = uiState,
                qr = uiState.qr,
                topContentPadding = topContentPadding,
                onShareClick = onShareClick,
                onDownloadClick = onDownloadClick,
                onDeleteClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun SharedHistoryDetailsTopBar(qr: Qr?, onBackClick: () -> Unit, onFavoriteClick: () -> Unit, onCustomizeQrClick: () -> Unit) {
    BrutalTopBar(
        title = stringResource(QrezzyRes.string.history_details_title),
        subtitle = stringResource(QrezzyRes.string.history_details_subtitle),
        titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles),
        navigation = {
            SharedTopBarButton(
                onClick = onBackClick,
                iconPainter = painterResource(BrutalResources.drawable.ic_back),
                label = stringResource(QrezzyRes.string.accessibility_back),
                iconTint = MaterialTheme.colorScheme.onSurface
            )
        }
    ) {
        if (qr != null) {
            val isFavorite = qr.isFavorite
            SharedTopBarButton(
                label = stringResource(
                    if (isFavorite) QrezzyRes.string.accessibility_remove_favorite else QrezzyRes.string.accessibility_add_favorite
                ),
                iconPainter = painterResource(
                    if (isFavorite) QrezzyRes.drawable.qrezzy_favorite_on else QrezzyRes.drawable.qrezzy_favorite_off
                ),
                iconTint = if (isFavorite) Color.Unspecified else BrutalTheme.accents.yellowDark,
                onClick = onFavoriteClick
            )
            Spacer(modifier = Modifier.width(BrutalSpacing.Space10))
            SharedTopBarButton(
                label = stringResource(QrezzyRes.string.customize_qr_title),
                iconPainter = painterResource(BrutalResources.drawable.ic_edit),
                onClick = onCustomizeQrClick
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
private fun SharedHistoryDetailsMissingState(onBackClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column {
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
}

@Composable
private fun SharedHistoryDetailsErrorState(onRetryClick: () -> Unit, onBackClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column {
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
                elevation = 0.dp
            )
        }
    }
}

@Composable
private fun SharedHistoryDetailsContent(
    uiState: SharedHistoryDetailsUiState,
    qr: Qr,
    topContentPadding: Dp,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomOverlayPadding)
    ) {
        item(key = "qr_preview") {
            SharedQrPreview(imageBitmap = uiState.qrImage?.imageBitmap)
            if (uiState.qrImage?.usedSquarePatternFallback == true) {
                Text(
                    text = stringResource(QrezzyRes.string.customize_qr_dense_pattern_fallback_notice),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = SharedHistoryDetailsScreenDefaults.noticeTopPadding)
                )
            }
        }
        item(key = "qr_info") {
            SharedQrInfo(qr = qr)
        }
        item(key = "qr_actions") {
            SharedHistoryDetailsActions(
                onShareClick = onShareClick,
                onDownloadClick = onDownloadClick,
                onDeleteClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun SharedHistoryDetailsActions(onShareClick: () -> Unit, onDownloadClick: () -> Unit, onDeleteClick: () -> Unit) {
    Column {
        Spacer(modifier = Modifier.height(SharedHistoryDetailsScreenDefaults.buttonSpacing * 2))
        BrutalButton(
            elevation = 0.dp,
            onClick = onShareClick,
            text = stringResource(QrezzyRes.string.history_details_share)
        )
        Spacer(modifier = Modifier.height(SharedHistoryDetailsScreenDefaults.buttonSpacing))
        BrutalButton(
            elevation = 0.dp,
            onClick = onDownloadClick,
            text = stringResource(QrezzyRes.string.history_details_download)
        )
        Spacer(modifier = Modifier.height(SharedHistoryDetailsScreenDefaults.buttonSpacing * 2))
        BrutalButton(
            elevation = 0.dp,
            containerColor = BrutalTheme.accents.pink,
            depthColor = BrutalTheme.accents.yellowDark,
            onClick = onDeleteClick,
            text = stringResource(QrezzyRes.string.history_details_delete)
        )
        Spacer(modifier = Modifier.height(SharedHistoryDetailsScreenDefaults.buttonSpacing * 2))
    }
}

private object SharedHistoryDetailsScreenDefaults {
    val screenHorizontalPadding = BrutalSpacing.Space16
    val buttonSpacing = BrutalSpacing.Space8
    val noticeTopPadding = BrutalSpacing.Space8
}
