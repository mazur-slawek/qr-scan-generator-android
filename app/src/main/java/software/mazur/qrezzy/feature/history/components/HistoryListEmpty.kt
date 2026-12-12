package software.mazur.qrezzy.feature.history.components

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.R
import software.mazur.qrezzy.feature.history.model.HistoryTab

enum class HistoryEmptyAction {
    Scan,
    Generate
}

@Composable
fun HistoryListEmpty(selectedTab: HistoryTab, onEmptyActionClick: (HistoryEmptyAction) -> Unit) {
    val emptyAction = selectedTab.toEmptyAction()
    val buttonTextResId = emptyAction.toButtonTextResId()

    Column(
        modifier = Modifier.padding(horizontal = HistoryListEmptyDefaults.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.qrezzy_mascot_list_empty),
            contentDescription = null,
            modifier = Modifier.height(HistoryListEmptyDefaults.imageHeight),
            contentScale = ContentScale.FillHeight
        )

        Spacer(modifier = Modifier.height(HistoryListEmptyDefaults.imageTitleSpacing))

        Text(
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            text = stringResource(R.string.history_empty_title)
        )

        Spacer(modifier = Modifier.height(HistoryListEmptyDefaults.titleSubtitleSpacing))

        Text(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            text = stringResource(R.string.history_empty_subtitle)
        )

        Spacer(modifier = Modifier.height(HistoryListEmptyDefaults.buttonPadding))

        BrutalButton(
            onClick = { onEmptyActionClick(emptyAction) },
            text = stringResource(buttonTextResId),
            elevation = 0.dp
        )
    }
}

private fun HistoryTab.toEmptyAction(): HistoryEmptyAction = when (this) {
    HistoryTab.GENERATED -> HistoryEmptyAction.Generate
    HistoryTab.ALL, HistoryTab.SCANNED -> HistoryEmptyAction.Scan
}

private fun HistoryEmptyAction.toButtonTextResId(): Int = when (this) {
    HistoryEmptyAction.Scan -> R.string.navigation_title_scan
    HistoryEmptyAction.Generate -> R.string.navigation_title_generate
}

private object HistoryListEmptyDefaults {
    val imageHeight = 170.dp
    val horizontalPadding = BrutalSpacing.Space32
    val imageTitleSpacing = BrutalSpacing.Space16
    val titleSubtitleSpacing = BrutalSpacing.Space4
    val buttonPadding = BrutalSpacing.Space16
}
