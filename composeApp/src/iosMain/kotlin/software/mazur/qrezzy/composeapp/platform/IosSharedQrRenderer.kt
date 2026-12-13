package software.mazur.qrezzy.composeapp.platform

import androidx.compose.ui.graphics.toComposeImageBitmap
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
                val layout = QrRenderLayoutCalculator.calculate(
                    matrixWidth = matrix.width,
                    matrixHeight = matrix.height,
                    requestedSizePx = sizePx,
                    requestedPatternStyle = style.patternStyle
                )
                val uiImage = drawStyledQrImage(matrix = matrix, layout = layout, style = style)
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
                        platformPayload = IosQrPayload(uiImage = uiImage, pngData = pngData),
                        usedSquarePatternFallback = layout.usedSquarePatternFallback
                    )
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                SharedQrRenderResult.Failed(error)
            }
        }

    private fun drawStyledQrImage(matrix: QrBitMatrix, layout: QrRenderLayout, style: QrStyle): UIImage? {
        val outputSizePx = layout.outputSizePx
        val colorSpace = CGColorSpaceCreateDeviceRGB() ?: return null
        val bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value
        val context = CGBitmapContextCreate(
            data = null,
            width = outputSizePx.toULong(),
            height = outputSizePx.toULong(),
            bitsPerComponent = BITS_PER_COMPONENT.toULong(),
            bytesPerRow = (outputSizePx * BYTES_PER_PIXEL).toULong(),
            space = colorSpace,
            bitmapInfo = bitmapInfo
        )
        CGColorSpaceRelease(colorSpace)
        context ?: return null

        try {
            context.setArgbFillColor(style.backgroundColor)
            CGContextFillRect(context, CGRectMake(0.0, 0.0, outputSizePx.toDouble(), outputSizePx.toDouble()))
            context.drawAllModules(matrix = matrix, layout = layout, style = style)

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

    private fun CGContextRef.drawAllModules(matrix: QrBitMatrix, layout: QrRenderLayout, style: QrStyle) {
        setArgbFillColor(style.qrColor)

        val moduleSize = layout.moduleSizePx.toDouble()
        for (y in 0 until matrix.height) {
            val bottom = (layout.outputSizePx - layout.originY - (y + 1) * layout.moduleSizePx).toDouble()
            for (x in 0 until matrix.width) {
                if (!matrix.isDark(x = x, y = y)) continue
                val left = (layout.originX + x * layout.moduleSizePx).toDouble()
                val effectiveStyle = if (isFinderPatternModule(x = x, y = y, width = matrix.width, height = matrix.height)) {
                    QrPatternStyle.SQUARE
                } else {
                    layout.effectivePatternStyle
                }
                CGContextSetShouldAntialias(this, effectiveStyle != QrPatternStyle.SQUARE)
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
                CGContextFillRect(this, CGRectMake(left, bottom, size, size))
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
