package software.mazur.qrezzy.composeapp.platform

import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextAddEllipseInRect
import platform.CoreGraphics.CGContextAddPath
import platform.CoreGraphics.CGContextFillPath
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextSetShouldAntialias
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGPathCreateWithRoundedRect
import platform.CoreGraphics.CGPathRelease
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.memcpy
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@OptIn(ExperimentalForeignApi::class)
class IosSharedQrRenderer : SharedQrRenderer {
    override suspend fun render(content: String, style: QrStyle, sizePx: Int): SharedQrRenderedImage? =
        (renderResult(content = content, style = style, sizePx = sizePx) as? SharedQrRenderResult.Success)?.image

    override suspend fun renderResult(content: String, style: QrStyle, sizePx: Int): SharedQrRenderResult =
        withContext(Dispatchers.Default) {
            val trimmed = content.trim()
            if (trimmed.isBlank()) return@withContext SharedQrRenderResult.Blank

            try {
                val matrix = IosQrMatrixEncoder.encode(content = trimmed, errorCorrection = style.errorCorrection)
                    ?: return@withContext SharedQrRenderResult.CannotEncode
                val uiImage = drawStyledQrImage(matrix = matrix, sizePx = sizePx, style = style)
                    ?: return@withContext SharedQrRenderResult.Failed(IllegalStateException("Failed to draw QR image"))
                val pngData = UIImagePNGRepresentation(uiImage)
                    ?: return@withContext SharedQrRenderResult.Failed(IllegalStateException("Failed to encode QR PNG"))
                val pngBytes = pngData.toByteArray()
                if (pngBytes.isEmpty()) {
                    return@withContext SharedQrRenderResult.Failed(IllegalStateException("Encoded QR PNG is empty"))
                }

                SharedQrRenderResult.Success(
                    SharedQrRenderedImage(
                        imageBitmap = Image.makeFromEncoded(pngBytes).toComposeImageBitmap(),
                        platformPayload = IosQrPayload(uiImage = uiImage, pngData = pngData)
                    )
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                SharedQrRenderResult.Failed(error)
            }
        }

    private fun drawStyledQrImage(matrix: QrBitMatrix, sizePx: Int, style: QrStyle): UIImage? {
        val colorSpace = CGColorSpaceCreateDeviceRGB() ?: return null
        val bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value
        val context = CGBitmapContextCreate(
            data = null,
            width = sizePx.toULong(),
            height = sizePx.toULong(),
            bitsPerComponent = BITS_PER_COMPONENT.toULong(),
            bytesPerRow = (sizePx * BYTES_PER_PIXEL).toULong(),
            space = colorSpace,
            bitmapInfo = bitmapInfo
        )
        CGColorSpaceRelease(colorSpace)
        context ?: return null

        try {
            context.setArgbFillColor(style.backgroundColor)
            CGContextFillRect(context, CGRectMake(0.0, 0.0, sizePx.toDouble(), sizePx.toDouble()))
            context.drawAllModules(matrix = matrix, sizePx = sizePx, style = style)

            val cgImage = CGBitmapContextCreateImage(context) ?: return null
            return try {
                UIImage.imageWithCGImage(cgImage)
            } finally {
                CGImageRelease(cgImage)
            }
        } finally {
            CGContextRelease(context)
        }
    }

    private fun CGContextRef.drawAllModules(matrix: QrBitMatrix, sizePx: Int, style: QrStyle) {
        setArgbFillColor(style.qrColor)
        CGContextSetShouldAntialias(this, style.patternStyle != QrPatternStyle.SQUARE)

        val qrSizeWithMargin = maxOf(matrix.width, matrix.height) + DEFAULT_MARGIN * 2
        val moduleSize = sizePx.toDouble() / qrSizeWithMargin.toDouble()
        val qrPixelSize = matrix.width * moduleSize
        val startX = (sizePx.toDouble() - qrPixelSize) / 2.0
        val startY = (sizePx.toDouble() - qrPixelSize) / 2.0

        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (!matrix.isDark(x = x, y = y)) continue
                val left = startX + x * moduleSize
                val bottom = sizePx.toDouble() - (startY + (y + 1) * moduleSize)
                val effectiveStyle = if (isFinderPatternModule(x = x, y = y, width = matrix.width, height = matrix.height)) {
                    QrPatternStyle.SQUARE
                } else {
                    style.patternStyle
                }
                drawQrModule(left = left, bottom = bottom, size = moduleSize, patternStyle = effectiveStyle)
            }
        }
    }

    private fun isFinderPatternModule(x: Int, y: Int, width: Int, height: Int): Boolean {
        val inTopLeft = x < FINDER_PATTERN_SIZE && y < FINDER_PATTERN_SIZE
        val inTopRight = x >= width - FINDER_PATTERN_SIZE && y < FINDER_PATTERN_SIZE
        val inBottomLeft = x < FINDER_PATTERN_SIZE && y >= height - FINDER_PATTERN_SIZE
        return inTopLeft || inTopRight || inBottomLeft
    }

    private fun CGContextRef.setArgbFillColor(argb: Long) {
        val alpha = ((argb ushr ALPHA_SHIFT) and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE
        val red = ((argb ushr RED_SHIFT) and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE
        val green = ((argb ushr GREEN_SHIFT) and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE
        val blue = (argb and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE
        CGContextSetRGBFillColor(this, red, green, blue, alpha)
    }

    private fun CGContextRef.drawQrModule(left: Double, bottom: Double, size: Double, patternStyle: QrPatternStyle) {
        when (patternStyle) {
            QrPatternStyle.SQUARE -> {
                val x0 = floor(left)
                val y0 = floor(bottom)
                val x1 = ceil(left + size)
                val y1 = ceil(bottom + size)
                CGContextFillRect(this, CGRectMake(x0, y0, x1 - x0, y1 - y0))
            }

            QrPatternStyle.DOTS -> {
                val diameter = size * DOT_DIAMETER_FACTOR
                val offset = (size - diameter) / 2.0
                CGContextAddEllipseInRect(this, CGRectMake(left + offset, bottom + offset, diameter, diameter))
                CGContextFillPath(this)
            }

            QrPatternStyle.ROUNDED -> {
                val inset = size * ROUNDED_INSET_FACTOR
                val radius = size * ROUNDED_RADIUS_FACTOR
                val rect = CGRectMake(left + inset, bottom + inset, size - inset * 2.0, size - inset * 2.0)
                val path = CGPathCreateWithRoundedRect(rect, radius, radius, null) ?: return
                try {
                    CGContextAddPath(this, path)
                    CGContextFillPath(this)
                } finally {
                    CGPathRelease(path)
                }
            }
        }
    }

    private fun NSData.toByteArray(): ByteArray {
        val size = length.toInt()
        if (size <= 0) return ByteArray(0)
        val result = ByteArray(size)
        result.usePinned { pinned ->
            memcpy(pinned.addressOf(0), bytes, length)
        }
        return result
    }

    private companion object {
        const val DEFAULT_MARGIN = 4
        const val FINDER_PATTERN_SIZE = 7
        const val BITS_PER_COMPONENT = 8
        const val BYTES_PER_PIXEL = 4
        const val BYTE_MASK = 0xFF
        const val ALPHA_SHIFT = 24
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
        const val MAX_CHANNEL_VALUE = 255.0
        const val DOT_DIAMETER_FACTOR = 0.76
        const val ROUNDED_INSET_FACTOR = 0.08
        const val ROUNDED_RADIUS_FACTOR = 0.35
    }
}

internal class IosQrPayload(val uiImage: UIImage, val pngData: NSData)
