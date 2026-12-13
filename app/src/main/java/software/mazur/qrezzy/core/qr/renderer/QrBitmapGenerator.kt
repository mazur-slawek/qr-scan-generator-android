package software.mazur.qrezzy.core.qr.renderer

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder
import dev.zacsweers.metro.Inject
import java.util.EnumMap
import kotlinx.coroutines.CancellationException
import software.mazur.qrezzy.composeapp.platform.QrRenderLayout
import software.mazur.qrezzy.composeapp.platform.QrRenderLayoutCalculator
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@Inject
class QrBitmapGenerator {
    fun generate(content: String, size: Int = DEFAULT_SIZE, style: QrStyle = QrStyle()): QrGenerationResult? {
        val trimmedContent = content.trim()
        if (trimmedContent.isBlank()) return null

        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.CHARACTER_SET, DEFAULT_CHARACTER_SET)
            }
            val qrCode = Encoder.encode(trimmedContent, style.errorCorrection.toZxingLevel(), hints)
            val layout = QrRenderLayoutCalculator.calculate(
                matrixWidth = qrCode.matrix.width,
                matrixHeight = qrCode.matrix.height,
                requestedSizePx = size,
                requestedPatternStyle = style.patternStyle
            )
            QrGenerationResult.Success(
                bitmap = drawQrCode(matrix = qrCode.matrix, layout = layout, style = style),
                usedSquarePatternFallback = layout.usedSquarePatternFallback
            )
        } catch (@Suppress("SwallowedException") exception: WriterException) {
            // Przyczyny WriterException nie da się niezawodnie rozróżnić bez parsowania message — oczekiwany wynik, nie błąd.
            QrGenerationResult.CannotEncode
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            QrGenerationResult.Failed(exception)
        }
    }

    @SuppressLint("UseKtx")
    private fun drawQrCode(matrix: ByteMatrix, layout: QrRenderLayout, style: QrStyle): Bitmap {
        val bitmap = Bitmap.createBitmap(layout.outputSizePx, layout.outputSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(style.backgroundColor.toAndroidColor())
        val squarePaint = Paint().apply {
            color = style.qrColor.toAndroidColor()
            this.style = Paint.Style.FILL
            isAntiAlias = false
        }
        val styledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.qrColor.toAndroidColor()
            this.style = Paint.Style.FILL
        }
        val matrixWidth = matrix.width
        val matrixHeight = matrix.height
        val moduleSize = layout.moduleSizePx.toFloat()

        for (x in 0 until matrixWidth) {
            val left = (layout.originX + x * layout.moduleSizePx).toFloat()
            for (y in 0 until matrixHeight) {
                if (matrix.get(x, y).toInt() != 1) continue
                val effectiveStyle = if (isFinderPatternModule(x = x, y = y, width = matrixWidth, height = matrixHeight)) {
                    QrPatternStyle.SQUARE
                } else {
                    layout.effectivePatternStyle
                }
                canvas.drawQrModule(
                    left = left,
                    top = (layout.originY + y * layout.moduleSizePx).toFloat(),
                    size = moduleSize,
                    patternStyle = effectiveStyle,
                    paint = if (effectiveStyle == QrPatternStyle.SQUARE) squarePaint else styledPaint
                )
            }
        }
        return bitmap
    }

    private fun isFinderPatternModule(x: Int, y: Int, width: Int, height: Int): Boolean {
        val inTopLeft = x < FINDER_PATTERN_SIZE && y < FINDER_PATTERN_SIZE
        val inTopRight = x >= width - FINDER_PATTERN_SIZE && y < FINDER_PATTERN_SIZE
        val inBottomLeft = x < FINDER_PATTERN_SIZE && y >= height - FINDER_PATTERN_SIZE
        return inTopLeft || inTopRight || inBottomLeft
    }

    private fun Canvas.drawQrModule(left: Float, top: Float, size: Float, patternStyle: QrPatternStyle, paint: Paint) {
        when (patternStyle) {
            QrPatternStyle.SQUARE -> {
                drawRect(left, top, left + size, top + size, paint)
            }

            QrPatternStyle.DOTS -> {
                drawCircle(left + size / 2f, top + size / 2f, size * DOT_RADIUS_FACTOR, paint)
            }

            QrPatternStyle.ROUNDED -> {
                val inset = size * ROUNDED_INSET_FACTOR
                val radius = size * ROUNDED_RADIUS_FACTOR

                drawRoundRect(
                    RectF(left + inset, top + inset, left + size - inset, top + size - inset),
                    radius,
                    radius,
                    paint
                )
            }
        }
    }

    private fun Long.toAndroidColor(): Int = toInt()

    private companion object {
        const val DEFAULT_SIZE = 512
        const val FINDER_PATTERN_SIZE = 7
        const val DEFAULT_CHARACTER_SET = "UTF-8"
        const val DOT_RADIUS_FACTOR = 0.38f
        const val ROUNDED_INSET_FACTOR = 0.08f
        const val ROUNDED_RADIUS_FACTOR = 0.35f
    }
}
