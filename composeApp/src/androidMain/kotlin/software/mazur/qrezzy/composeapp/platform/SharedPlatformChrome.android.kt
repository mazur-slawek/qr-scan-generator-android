package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import software.mazur.brutalkit.BrutalTopBarButton

@Composable
actual fun SharedTopBarButton(
    onClick: () -> Unit,
    iconPainter: Painter,
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    iconTint: Color?
) {
    BrutalTopBarButton(
        onClick = onClick,
        iconPainter = iconPainter,
        label = label,
        modifier = modifier,
        enabled = enabled,
        iconTint = iconTint
    )
}
