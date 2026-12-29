package software.mazur.qrezzy.composeapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import platform.UIKit.UIImageRenderingMode

@Composable
internal fun rememberIosTabBarIcon(imageVector: ImageVector): UIImage? {
    val vectorPainter = rememberVectorPainter(imageVector)
    return remember(imageVector) {
        renderPainterToTemplateUiImage(
            painter = vectorPainter,
            pointSize = TAB_ICON_POINT_SIZE,
            scale = TAB_ICON_SCALE
        )
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun renderPainterToTemplateUiImage(
    painter: Painter,
    pointSize: Int = TAB_ICON_POINT_SIZE,
    scale: Double = TAB_ICON_SCALE
): UIImage? = renderPainterToUiImage(
    painter = painter,
    tint = Color.Black,
    renderingMode = UIImageRenderingMode.UIImageRenderingModeAlwaysTemplate,
    pointSize = pointSize,
    scale = scale
)

@OptIn(ExperimentalForeignApi::class)
internal fun renderPainterToOriginalUiImage(
    painter: Painter,
    tint: Color? = null,
    pointSize: Int = TAB_ICON_POINT_SIZE,
    scale: Double = TAB_ICON_SCALE
): UIImage? = renderPainterToUiImage(
    painter = painter,
    tint = tint?.takeIf { it != Color.Unspecified },
    renderingMode = UIImageRenderingMode.UIImageRenderingModeAlwaysOriginal,
    pointSize = pointSize,
    scale = scale
)

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun renderPainterToUiImage(
    painter: Painter,
    tint: Color?,
    renderingMode: UIImageRenderingMode,
    pointSize: Int,
    scale: Double
): UIImage? {
    val pixelSize = (pointSize * scale).toInt()
    val imageBitmap = ImageBitmap(width = pixelSize, height = pixelSize)
    val canvas = Canvas(imageBitmap)
    val drawScope = CanvasDrawScope()
    val drawSize = Size(pixelSize.toFloat(), pixelSize.toFloat())

    drawScope.draw(
        density = Density(density = scale.toFloat()),
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = drawSize
    ) {
        with(painter) {
            draw(
                size = drawSize,
                colorFilter = tint?.let(ColorFilter::tint)
            )
        }
    }

    val pngBytes = Image.makeFromBitmap(imageBitmap.asSkiaBitmap())
        .encodeToData(EncodedImageFormat.PNG)
        ?.bytes
        ?: return null

    val data = pngBytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = pngBytes.size.toULong())
    }
    return UIImage.imageWithData(data = data, scale = scale)
        ?.imageWithRenderingMode(renderingMode)
}

private const val TAB_ICON_POINT_SIZE = 24
private const val TAB_ICON_SCALE = 3.0
