package software.mazur.qrezzy.composeapp.feature.settings.components

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalDeleteConfirmation
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.clear_history_confirmation_subtitle
import software.mazur.qrezzy.composeapp.resources.clear_history_confirmation_title
import software.mazur.qrezzy.composeapp.resources.common_cancel
import software.mazur.qrezzy.composeapp.resources.common_delete
import software.mazur.qrezzy.composeapp.resources.qrezzy_mascot_delete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedClearHistoryConfirmationDialog(onConfirmClick: () -> Unit, onCancelClick: () -> Unit) {
    BasicAlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BrutalDeleteConfirmation(
            title = stringResource(QrezzyRes.string.clear_history_confirmation_title),
            subtitle = stringResource(QrezzyRes.string.clear_history_confirmation_subtitle),
            confirmLabel = stringResource(QrezzyRes.string.common_delete),
            cancelLabel = stringResource(QrezzyRes.string.common_cancel),
            illustration = painterResource(QrezzyRes.drawable.qrezzy_mascot_delete),
            onCancelClick = onCancelClick,
            onConfirmClick = onConfirmClick
        )
    }
}
