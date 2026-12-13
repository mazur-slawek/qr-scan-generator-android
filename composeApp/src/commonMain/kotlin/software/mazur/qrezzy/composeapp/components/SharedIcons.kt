package software.mazur.qrezzy.composeapp.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Matches Material Icons.AutoMirrored.Rounded.KeyboardArrowRight without pulling material-icons-extended into iOS.
@Suppress("MagicNumber")
internal val SharedKeyboardArrowRight: ImageVector = ImageVector.Builder(
    name = "SharedKeyboardArrowRight",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = true
).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(9.29f, 15.88f)
        lineTo(13.17f, 12.0f)
        lineTo(9.29f, 8.12f)
        curveTo(8.9f, 7.73f, 8.9f, 7.1f, 9.29f, 6.71f)
        curveTo(9.68f, 6.32f, 10.31f, 6.32f, 10.7f, 6.71f)
        lineTo(15.29f, 11.3f)
        curveTo(15.68f, 11.69f, 15.68f, 12.32f, 15.29f, 12.71f)
        lineTo(10.7f, 17.3f)
        curveTo(10.31f, 17.69f, 9.68f, 17.69f, 9.29f, 17.3f)
        curveTo(8.91f, 16.91f, 8.9f, 16.27f, 9.29f, 15.88f)
        close()
    }
}.build()
