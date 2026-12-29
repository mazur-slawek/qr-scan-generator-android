package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import software.mazur.brutalkit.BrutalSpacing

@Composable
fun SharedHistoryListSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.background
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        maxLines = SharedHistoryListSectionHeaderDefaults.MAX_LINES,
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(
                top = SharedHistoryListSectionHeaderDefaults.topPadding,
                start = SharedHistoryListSectionHeaderDefaults.startPadding,
                bottom = SharedHistoryListSectionHeaderDefaults.bottomPadding
            )
    )
}

private object SharedHistoryListSectionHeaderDefaults {
    val topPadding = BrutalSpacing.Space10
    val startPadding = BrutalSpacing.Space4
    val bottomPadding = 7.dp
    const val MAX_LINES = 1
}
