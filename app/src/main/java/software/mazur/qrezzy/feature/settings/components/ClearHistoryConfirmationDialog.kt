package software.mazur.qrezzy.feature.settings.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import software.mazur.brutalkit.BrutalDeleteConfirmation
import software.mazur.qrezzy.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearHistoryConfirmationDialog(onConfirmClick: () -> Unit, onCancelClick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BrutalDeleteConfirmation(
            title = stringResource(R.string.clear_history_confirmation_title),
            subtitle = stringResource(R.string.clear_history_confirmation_subtitle),
            confirmLabel = stringResource(R.string.common_delete),
            cancelLabel = stringResource(R.string.common_cancel),
            illustration = painterResource(R.drawable.qrezzy_mascot_delete),
            onCancelClick = onCancelClick,
            onConfirmClick = onConfirmClick
        )
    }
}
