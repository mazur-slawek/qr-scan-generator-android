package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_list_footer
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_footer_subtitle
import software.mazur.qrezzy.composeapp.resources.history_footer_title

@Composable
fun SharedHistoryListFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SharedHistoryListFooterDefaults.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(BrutalResources.drawable.qrezzy_mascot_list_footer),
            contentDescription = null,
            modifier = Modifier.height(SharedHistoryListFooterDefaults.imageHeight),
            contentScale = ContentScale.FillHeight
        )
        Spacer(modifier = Modifier.height(SharedHistoryListFooterDefaults.imageTitleSpacing))
        Text(
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            text = stringResource(QrezzyRes.string.history_footer_title)
        )
        Spacer(modifier = Modifier.height(SharedHistoryListFooterDefaults.titleSubtitleSpacing))
        Text(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            text = stringResource(QrezzyRes.string.history_footer_subtitle)
        )
    }
}

private object SharedHistoryListFooterDefaults {
    val imageHeight = 140.dp
    val horizontalPadding = BrutalSpacing.Space32
    val imageTitleSpacing = BrutalSpacing.Space16
    val titleSubtitleSpacing = BrutalSpacing.Space4
}
