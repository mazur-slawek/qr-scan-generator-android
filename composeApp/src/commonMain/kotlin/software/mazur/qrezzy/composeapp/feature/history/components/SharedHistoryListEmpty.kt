package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_list_empty
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryEmptyAction
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_empty_subtitle
import software.mazur.qrezzy.composeapp.resources.history_empty_title
import software.mazur.qrezzy.composeapp.resources.navigation_title_generate
import software.mazur.qrezzy.composeapp.resources.navigation_title_scan

@Composable
fun SharedHistoryListEmpty(selectedTab: SharedHistoryTab, onEmptyActionClick: ((SharedHistoryEmptyAction) -> Unit)?) {
    val emptyAction = selectedTab.toEmptyAction()

    Column(
        modifier = Modifier.padding(horizontal = SharedHistoryListEmptyDefaults.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(BrutalResources.drawable.qrezzy_mascot_list_empty),
            contentDescription = null,
            modifier = Modifier.height(SharedHistoryListEmptyDefaults.imageHeight),
            contentScale = ContentScale.FillHeight
        )

        Spacer(modifier = Modifier.height(SharedHistoryListEmptyDefaults.imageTitleSpacing))

        Text(
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            text = stringResource(QrezzyRes.string.history_empty_title)
        )

        Spacer(modifier = Modifier.height(SharedHistoryListEmptyDefaults.titleSubtitleSpacing))

        Text(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            text = stringResource(QrezzyRes.string.history_empty_subtitle)
        )

        if (onEmptyActionClick != null) {
            Spacer(modifier = Modifier.height(SharedHistoryListEmptyDefaults.buttonPadding))
            BrutalButton(
                onClick = { onEmptyActionClick(emptyAction) },
                text = stringResource(emptyAction.toButtonTextRes()),
                elevation = 0.dp
            )
        }
    }
}

private fun SharedHistoryTab.toEmptyAction(): SharedHistoryEmptyAction = when (this) {
    SharedHistoryTab.GENERATED -> SharedHistoryEmptyAction.Generate
    SharedHistoryTab.ALL, SharedHistoryTab.SCANNED -> SharedHistoryEmptyAction.Scan
}

private fun SharedHistoryEmptyAction.toButtonTextRes(): StringResource = when (this) {
    SharedHistoryEmptyAction.Scan -> QrezzyRes.string.navigation_title_scan
    SharedHistoryEmptyAction.Generate -> QrezzyRes.string.navigation_title_generate
}

private object SharedHistoryListEmptyDefaults {
    val imageHeight = 170.dp
    val horizontalPadding = BrutalSpacing.Space32
    val imageTitleSpacing = BrutalSpacing.Space16
    val titleSubtitleSpacing = BrutalSpacing.Space4
    val buttonPadding = BrutalSpacing.Space16
}
