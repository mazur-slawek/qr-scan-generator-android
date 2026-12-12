package software.mazur.qrezzy.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPink
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPinkDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPurpleDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyYellowDark
import software.mazur.qrezzy.feature.settings.components.ClearHistoryConfirmationDialog
import software.mazur.qrezzy.feature.settings.model.SettingsUiState

@Composable
fun ClearAllHistoryScreen(
    settingsUiState: SettingsUiState,
    itemsCount: Int,
    latestCreatedAt: Long?,
    onBackClick: () -> Unit,
    onClearAllHistoryClick: () -> Unit,
    onClearHistoryConfirmed: () -> Unit,
    onClearHistoryDialogDismissed: () -> Unit
) {
    if (settingsUiState.showClearHistoryDialog) {
        ClearHistoryConfirmationDialog(
            onConfirmClick = onClearHistoryConfirmed,
            onCancelClick = onClearHistoryDialogDismissed
        )
    }
    Column(modifier = Modifier.padding(horizontal = ClearAllHistoryScreenDefaults.contentPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.clear_history_screen_title),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles),
            navigation = {
                BrutalTopBarButton(
                    onClick = onBackClick,
                    iconPainter = brutalPainterResource(BrutalResources.drawable.ic_back),
                    label = stringResource(R.string.accessibility_back),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
        )
        QrezzyAnimatedStars(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            starsCount = ClearAllHistoryScreenDefaults.STARS_COUNT
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(ClearAllHistoryScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_clear_all_history),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = ClearAllHistoryScreenDefaults.imageTopPadding)
                            .height(ClearAllHistoryScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.clear_history_screen_subtitle)) {
                        Column {
                            BrutalListItem(
                                iconPainter = brutalPainterResource(BrutalResources.drawable.ic_delete),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.clear_history_current_items_title),
                                value = itemsCount.toString(),
                                iconBackgroundColor = QrezzyPinkDark
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_calendar),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.clear_history_latest_item_title),
                                value = latestCreatedAt.toDisplayDate(),
                                iconBackgroundColor = QrezzyPurpleDark,
                                showDivider = false
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(ClearAllHistoryScreenDefaults.itemSpacing)) }
            }
        }
        BrutalButton(
            text = stringResource(R.string.clear_history_button),
            onClick = onClearAllHistoryClick,
            enabled = itemsCount > 0,
            elevation = 0.dp,
            containerColor = QrezzyPink,
            depthColor = QrezzyYellowDark
        )
        Spacer(modifier = Modifier.height(ClearAllHistoryScreenDefaults.contentPadding))
    }
}

private fun Long?.toDisplayDate(): String {
    if (this == null) return "—"
    val formatter = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
    return formatter.format(java.util.Date(this))
}

private object ClearAllHistoryScreenDefaults {
    const val STARS_COUNT = 150
    val contentPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
