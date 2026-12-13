package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter

@Composable
expect fun SharedTopBarButton(
    onClick: () -> Unit,
    iconPainter: Painter,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconTint: Color? = null
)
