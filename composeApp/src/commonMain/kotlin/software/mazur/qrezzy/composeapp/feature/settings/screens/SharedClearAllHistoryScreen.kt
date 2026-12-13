package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedClearHistoryConfirmationDialog
import software.mazur.qrezzy.composeapp.platform.formatHistorySummaryDateTime
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.clear_history_button
import software.mazur.qrezzy.composeapp.resources.clear_history_current_items_title
import software.mazur.qrezzy.composeapp.resources.clear_history_latest_item_title
import software.mazur.qrezzy.composeapp.resources.clear_history_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.clear_history_screen_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_calendar
import software.mazur.qrezzy.composeapp.resources.qrezzy_mascot_clear_all_history

@Composable
fun SharedClearAllHistoryScreen(
    itemsCount: Int,
    latestCreatedAt: Long?,
    showClearHistoryDialog: Boolean,
    onBackClick: () -> Unit,
    onClearAllHistoryClick: () -> Unit,
    onClearHistoryConfirmed: () -> Unit,
    onClearHistoryDialogDismissed: () -> Unit
) {
    if (showClearHistoryDialog) {
        SharedClearHistoryConfirmationDialog(
            onConfirmClick = onClearHistoryConfirmed,
            onCancelClick = onClearHistoryDialogDismissed
        )
    }

    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.clear_history_screen_title),
        mascot = QrezzyRes.drawable.qrezzy_mascot_clear_all_history,
        onBackClick = onBackClick,
        bottomContent = {
            BrutalButton(
                text = stringResource(QrezzyRes.string.clear_history_button),
                onClick = onClearAllHistoryClick,
                enabled = itemsCount > 0,
                elevation = 0.dp,
                containerColor = BrutalTheme.accents.pink,
                depthColor = BrutalTheme.accents.yellowDark
            )
            Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        }
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.clear_history_screen_subtitle)) {
                Column {
                    BrutalListItem(
                        iconPainter = painterResource(BrutalResources.drawable.ic_delete),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.clear_history_current_items_title),
                        value = itemsCount.toString(),
                        iconBackgroundColor = BrutalTheme.accents.pinkDark
                    )
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_calendar),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.clear_history_latest_item_title),
                        value = latestCreatedAt?.let(::formatHistorySummaryDateTime) ?: EMPTY_DATE_PLACEHOLDER,
                        iconBackgroundColor = BrutalTheme.accents.purpleDark,
                        showDivider = false
                    )
                }
            }
        }
    }
}

private const val EMPTY_DATE_PLACEHOLDER = "—"
