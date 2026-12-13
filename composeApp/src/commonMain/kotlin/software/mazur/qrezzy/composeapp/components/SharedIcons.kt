@file:Suppress("MagicNumber", "LongMethod")

package software.mazur.qrezzy.composeapp.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Matches Material Rounded icons without pulling material-icons-extended into iOS static frameworks.
internal val SharedKeyboardArrowRight: ImageVector = buildMaterialIcon(
    name = "SharedKeyboardArrowRight",
    autoMirror = true
) {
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
}

internal val SharedQrCodeScanner: ImageVector = buildMaterialIcon(name = "SharedQrCodeScanner") {
    path(fill = SolidColor(Color.Black)) {
        addQrCodeScannerFinderPaths()
        addQrCodeScannerModulePaths()
        addQrCodeScannerCornerPaths()
    }
}

internal val SharedQrCode: ImageVector = buildMaterialIcon(name = "SharedQrCode") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(5.0f, 11.0f)
        horizontalLineToRelative(4.0f)
        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
        verticalLineTo(5.0f)
        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
        horizontalLineTo(5.0f)
        curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
        verticalLineToRelative(4.0f)
        curveTo(3.0f, 10.1f, 3.9f, 11.0f, 5.0f, 11.0f)
        close()
        moveTo(5.0f, 5.0f)
        horizontalLineToRelative(4.0f)
        verticalLineToRelative(4.0f)
        horizontalLineTo(5.0f)
        verticalLineTo(5.0f)
        close()
    }
    path(fill = SolidColor(Color.Black)) {
        moveTo(5.0f, 21.0f)
        horizontalLineToRelative(4.0f)
        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
        verticalLineToRelative(-4.0f)
        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
        horizontalLineTo(5.0f)
        curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
        verticalLineToRelative(4.0f)
        curveTo(3.0f, 20.1f, 3.9f, 21.0f, 5.0f, 21.0f)
        close()
        moveTo(5.0f, 15.0f)
        horizontalLineToRelative(4.0f)
        verticalLineToRelative(4.0f)
        horizontalLineTo(5.0f)
        verticalLineTo(15.0f)
        close()
    }
    path(fill = SolidColor(Color.Black)) {
        moveTo(13.0f, 5.0f)
        verticalLineToRelative(4.0f)
        curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
        horizontalLineToRelative(4.0f)
        curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
        verticalLineTo(5.0f)
        curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
        horizontalLineToRelative(-4.0f)
        curveTo(13.9f, 3.0f, 13.0f, 3.9f, 13.0f, 5.0f)
        close()
        moveTo(19.0f, 9.0f)
        horizontalLineToRelative(-4.0f)
        verticalLineTo(5.0f)
        horizontalLineToRelative(4.0f)
        verticalLineTo(9.0f)
        close()
    }
    addRoundedQrDot(left = 19.0f, top = 19.0f)
    addRoundedQrDot(left = 13.0f, top = 13.0f)
    addRoundedQrDot(left = 15.0f, top = 15.0f)
    addRoundedQrDot(left = 13.0f, top = 17.0f)
    addRoundedQrDot(left = 15.0f, top = 19.0f)
    addRoundedQrDot(left = 17.0f, top = 17.0f)
    addRoundedQrDot(left = 17.0f, top = 13.0f)
    addRoundedQrDot(left = 19.0f, top = 15.0f)
}

internal val SharedHistory: ImageVector = buildMaterialIcon(name = "SharedHistory") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(13.26f, 3.0f)
        curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
        lineTo(2.21f, 12.0f)
        curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
        lineToRelative(2.79f, 2.8f)
        curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0.0f)
        lineToRelative(2.79f, -2.8f)
        curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
        lineTo(6.0f, 12.0f)
        curveToRelative(0.0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
        curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
        curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
        curveToRelative(-1.61f, 0.0f, -3.1f, -0.55f, -4.28f, -1.48f)
        curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
        curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
        curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
        curveToRelative(5.05f, 0.0f, 9.14f, -4.17f, 9.0f, -9.26f)
        curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
        close()
        moveTo(12.75f, 8.0f)
        curveToRelative(-0.41f, 0.0f, -0.75f, 0.34f, -0.75f, 0.75f)
        verticalLineToRelative(3.68f)
        curveToRelative(0.0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
        lineToRelative(3.12f, 1.85f)
        curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
        curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
        lineToRelative(-2.88f, -1.71f)
        verticalLineToRelative(-3.4f)
        curveToRelative(0.0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
        close()
    }
}

internal val SharedSettings: ImageVector = buildMaterialIcon(name = "SharedSettings") {
    path(fill = SolidColor(Color.Black)) {
        moveTo(19.5f, 12.0f)
        curveToRelative(0.0f, -0.23f, -0.01f, -0.45f, -0.03f, -0.68f)
        lineToRelative(1.86f, -1.41f)
        curveToRelative(0.4f, -0.3f, 0.51f, -0.86f, 0.26f, -1.3f)
        lineToRelative(-1.87f, -3.23f)
        curveToRelative(-0.25f, -0.44f, -0.79f, -0.62f, -1.25f, -0.42f)
        lineToRelative(-2.15f, 0.91f)
        curveToRelative(-0.37f, -0.26f, -0.76f, -0.49f, -1.17f, -0.68f)
        lineToRelative(-0.29f, -2.31f)
        curveTo(14.8f, 2.38f, 14.37f, 2.0f, 13.87f, 2.0f)
        horizontalLineToRelative(-3.73f)
        curveTo(9.63f, 2.0f, 9.2f, 2.38f, 9.14f, 2.88f)
        lineTo(8.85f, 5.19f)
        curveToRelative(-0.41f, 0.19f, -0.8f, 0.42f, -1.17f, 0.68f)
        lineTo(5.53f, 4.96f)
        curveToRelative(-0.46f, -0.2f, -1.0f, -0.02f, -1.25f, 0.42f)
        lineTo(2.41f, 8.62f)
        curveToRelative(-0.25f, 0.44f, -0.14f, 0.99f, 0.26f, 1.3f)
        lineToRelative(1.86f, 1.41f)
        curveTo(4.51f, 11.55f, 4.5f, 11.77f, 4.5f, 12.0f)
        reflectiveCurveToRelative(0.01f, 0.45f, 0.03f, 0.68f)
        lineToRelative(-1.86f, 1.41f)
        curveToRelative(-0.4f, 0.3f, -0.51f, 0.86f, -0.26f, 1.3f)
        lineToRelative(1.87f, 3.23f)
        curveToRelative(0.25f, 0.44f, 0.79f, 0.62f, 1.25f, 0.42f)
        lineToRelative(2.15f, -0.91f)
        curveToRelative(0.37f, 0.26f, 0.76f, 0.49f, 1.17f, 0.68f)
        lineToRelative(0.29f, 2.31f)
        curveTo(9.2f, 21.62f, 9.63f, 22.0f, 10.13f, 22.0f)
        horizontalLineToRelative(3.73f)
        curveToRelative(0.5f, 0.0f, 0.93f, -0.38f, 0.99f, -0.88f)
        lineToRelative(0.29f, -2.31f)
        curveToRelative(0.41f, -0.19f, 0.8f, -0.42f, 1.17f, -0.68f)
        lineToRelative(2.15f, 0.91f)
        curveToRelative(0.46f, 0.2f, 1.0f, 0.02f, 1.25f, -0.42f)
        lineToRelative(1.87f, -3.23f)
        curveToRelative(0.25f, -0.44f, 0.14f, -0.99f, -0.26f, -1.3f)
        lineToRelative(-1.86f, -1.41f)
        curveTo(19.49f, 12.45f, 19.5f, 12.23f, 19.5f, 12.0f)
        close()
        moveTo(12.04f, 15.5f)
        curveToRelative(-1.93f, 0.0f, -3.5f, -1.57f, -3.5f, -3.5f)
        reflectiveCurveToRelative(1.57f, -3.5f, 3.5f, -3.5f)
        reflectiveCurveToRelative(3.5f, 1.57f, 3.5f, 3.5f)
        reflectiveCurveTo(13.97f, 15.5f, 12.04f, 15.5f)
        close()
    }
}

internal fun buildMaterialIcon(name: String, autoMirror: Boolean = false, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

private fun ImageVector.Builder.addRoundedQrDot(left: Float, top: Float) {
    path(fill = SolidColor(Color.Black)) {
        moveTo(left + 0.5f, top)
        horizontalLineToRelative(1.0f)
        curveToRelative(0.28f, 0.0f, 0.5f, 0.22f, 0.5f, 0.5f)
        verticalLineToRelative(1.0f)
        curveToRelative(0.0f, 0.28f, -0.22f, 0.5f, -0.5f, 0.5f)
        horizontalLineToRelative(-1.0f)
        curveToRelative(-0.28f, 0.0f, -0.5f, -0.22f, -0.5f, -0.5f)
        verticalLineToRelative(-1.0f)
        curveTo(left, top + 0.22f, left + 0.22f, top, left + 0.5f, top)
        close()
    }
}

private fun PathBuilder.addQrCodeScannerFinderPaths() {
    moveTo(9.5f, 6.5f)
    verticalLineToRelative(3.0f)
    horizontalLineToRelative(-3.0f)
    verticalLineToRelative(-3.0f)
    horizontalLineTo(9.5f)
    moveTo(11.0f, 5.0f)
    horizontalLineTo(5.0f)
    verticalLineToRelative(6.0f)
    horizontalLineToRelative(6.0f)
    verticalLineTo(5.0f)
    close()
    moveTo(9.5f, 14.5f)
    verticalLineToRelative(3.0f)
    horizontalLineToRelative(-3.0f)
    verticalLineToRelative(-3.0f)
    horizontalLineTo(9.5f)
    moveTo(11.0f, 13.0f)
    horizontalLineTo(5.0f)
    verticalLineToRelative(6.0f)
    horizontalLineToRelative(6.0f)
    verticalLineTo(13.0f)
    close()
    moveTo(17.5f, 6.5f)
    verticalLineToRelative(3.0f)
    horizontalLineToRelative(-3.0f)
    verticalLineToRelative(-3.0f)
    horizontalLineTo(17.5f)
    moveTo(19.0f, 5.0f)
    horizontalLineToRelative(-6.0f)
    verticalLineToRelative(6.0f)
    horizontalLineToRelative(6.0f)
    verticalLineTo(5.0f)
    close()
}

private fun PathBuilder.addQrCodeScannerModulePaths() {
    val modules = listOf(
        13.0f to 13.0f,
        14.5f to 14.5f,
        16.0f to 13.0f,
        13.0f to 16.0f,
        14.5f to 17.5f,
        16.0f to 16.0f,
        17.5f to 14.5f,
        17.5f to 17.5f
    )
    modules.forEach { (x, y) ->
        moveTo(x, y)
        horizontalLineToRelative(1.5f)
        verticalLineToRelative(1.5f)
        horizontalLineTo(x)
        verticalLineTo(y)
        close()
    }
}

private fun PathBuilder.addQrCodeScannerCornerPaths() {
    moveTo(21.0f, 7.0f)
    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
    verticalLineTo(4.0f)
    horizontalLineToRelative(-2.0f)
    curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
    horizontalLineToRelative(3.0f)
    curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
    verticalLineToRelative(3.0f)
    curveTo(22.0f, 6.55f, 21.55f, 7.0f, 21.0f, 7.0f)
    close()
    moveTo(22.0f, 21.0f)
    verticalLineToRelative(-3.0f)
    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
    verticalLineToRelative(2.0f)
    horizontalLineToRelative(-2.0f)
    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
    horizontalLineToRelative(3.0f)
    curveTo(21.55f, 22.0f, 22.0f, 21.55f, 22.0f, 21.0f)
    close()
    moveTo(3.0f, 22.0f)
    horizontalLineToRelative(3.0f)
    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
    horizontalLineTo(4.0f)
    verticalLineToRelative(-2.0f)
    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
    curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
    verticalLineToRelative(3.0f)
    curveTo(2.0f, 21.55f, 2.45f, 22.0f, 3.0f, 22.0f)
    close()
    moveTo(2.0f, 3.0f)
    verticalLineToRelative(3.0f)
    curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
    verticalLineTo(4.0f)
    horizontalLineToRelative(2.0f)
    curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
    curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
    horizontalLineTo(3.0f)
    curveTo(2.45f, 2.0f, 2.0f, 2.45f, 2.0f, 3.0f)
    close()
}
