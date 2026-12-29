package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalDeleteConfirmation
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_delete
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.common_cancel
import software.mazur.qrezzy.composeapp.resources.common_delete
import software.mazur.qrezzy.composeapp.resources.delete_confirmation_dialog_subtitle
import software.mazur.qrezzy.composeapp.resources.delete_confirmation_dialog_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedDeleteQrConfirmationDialog(
    onCancelClick: () -> Unit,
    onConfirmClick: () -> Unit,
    count: Int = SharedDeleteQrConfirmationDialogDefaults.DEFAULT_COUNT
) {
    val title = pluralStringResource(
        resource = QrezzyRes.plurals.delete_confirmation_dialog_title,
        quantity = count,
        count
    )
    val subtitle = pluralStringResource(
        resource = QrezzyRes.plurals.delete_confirmation_dialog_subtitle,
        quantity = count,
        count
    )

    BasicAlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BrutalDeleteConfirmation(
            title = title,
            subtitle = subtitle,
            confirmLabel = stringResource(QrezzyRes.string.common_delete),
            cancelLabel = stringResource(QrezzyRes.string.common_cancel),
            illustration = painterResource(BrutalResources.drawable.qrezzy_mascot_delete),
            onCancelClick = onCancelClick,
            onConfirmClick = onConfirmClick
        )
    }
}

private object SharedDeleteQrConfirmationDialogDefaults {
    const val DEFAULT_COUNT = 1
}
