package software.mazur.qrezzy.composeapp.feature.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_max_items
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_limit_reached_description
import software.mazur.qrezzy.composeapp.resources.history_limit_reached_title

@Composable
fun SharedHistoryLimitPopup(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = HistoryLimitPopupDefaults.Border.width,
                color = BrutalTheme.accents.yellowDark.copy(alpha = HistoryLimitPopupDefaults.Border.ALPHA),
                shape = ShapeDefaults.Medium
            )
            .background(
                color = BrutalTheme.accents.yellow.copy(alpha = HistoryLimitPopupDefaults.BACKGROUND_ALPHA),
                shape = ShapeDefaults.Medium
            )
            .padding(HistoryLimitPopupDefaults.contentPadding),
        horizontalArrangement = Arrangement.spacedBy(HistoryLimitPopupDefaults.contentSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(QrezzyRes.string.history_limit_reached_title),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(HistoryLimitPopupDefaults.textSpacing))
            Text(
                text = stringResource(QrezzyRes.string.history_limit_reached_description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                overflow = TextOverflow.Ellipsis,
                maxLines = 3
            )
        }
        Image(
            painter = painterResource(BrutalResources.drawable.qrezzy_mascot_max_items),
            modifier = Modifier.height(HistoryLimitPopupDefaults.imageHeight),
            contentDescription = null
        )
    }
}

private object HistoryLimitPopupDefaults {
    object Border {
        val width = 0.5.dp
        const val ALPHA = 0.5f
    }

    const val BACKGROUND_ALPHA = 0.5f
    val imageHeight = 90.dp
    val contentPadding = BrutalSpacing.Space16
    val contentSpacing = BrutalSpacing.Space16
    val textSpacing = BrutalSpacing.Space6
}
