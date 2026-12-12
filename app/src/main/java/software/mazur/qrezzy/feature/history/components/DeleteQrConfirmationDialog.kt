package software.mazur.qrezzy.feature.history.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import software.mazur.brutalkit.BrutalDeleteConfirmation
import software.mazur.qrezzy.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteQrConfirmationDialog(
    count: Int = DeleteQrConfirmationDialogDefaults.DEFAULT_COUNT,
    onCancelClick: () -> Unit,
    onConfirmClick: () -> Unit
) {
    val title = pluralStringResource(
        id = R.plurals.delete_confirmation_dialog_title,
        count = count,
        count
    )
    val subtitle = pluralStringResource(
        id = R.plurals.delete_confirmation_dialog_subtitle,
        count = count,
        count
    )

    AlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BrutalDeleteConfirmation(
            title = title,
            subtitle = subtitle,
            confirmLabel = stringResource(R.string.common_delete),
            cancelLabel = stringResource(R.string.common_cancel),
            illustration = painterResource(R.drawable.qrezzy_mascot_delete),
            onCancelClick = onCancelClick,
            onConfirmClick = onConfirmClick
        )
    }
}

private object DeleteQrConfirmationDialogDefaults {
    const val DEFAULT_COUNT = 1
}
