package software.mazur.qrezzy.composeapp.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import software.mazur.brutalkit.BrutalSpacing

@Composable
internal fun SharedFeedbackSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { snackbarData ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = SharedFeedbackSnackbarDefaults.outerHorizontalPadding,
                    vertical = SharedFeedbackSnackbarDefaults.outerVerticalPadding
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.widthIn(max = SharedFeedbackSnackbarDefaults.maxWidth),
                shape = SharedFeedbackSnackbarDefaults.shape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(
                    width = SharedFeedbackSnackbarDefaults.borderWidth,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ),
                shadowElevation = SharedFeedbackSnackbarDefaults.shadowElevation
            ) {
                Text(
                    text = snackbarData.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(
                        horizontal = SharedFeedbackSnackbarDefaults.contentHorizontalPadding,
                        vertical = SharedFeedbackSnackbarDefaults.contentVerticalPadding
                    )
                )
            }
        }
    }
}

private object SharedFeedbackSnackbarDefaults {
    val outerHorizontalPadding = BrutalSpacing.Space20
    val outerVerticalPadding = BrutalSpacing.Space12
    val contentHorizontalPadding = BrutalSpacing.Space20
    val contentVerticalPadding = BrutalSpacing.Space12
    val maxWidth = 360.dp
    val borderWidth = 1.dp
    val shadowElevation = 8.dp
    val shape = RoundedCornerShape(24.dp)
}
