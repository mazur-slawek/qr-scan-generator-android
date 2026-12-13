package software.mazur.qrezzy.composeapp.components.qr

import kotlin.math.pow
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

object QrStyleContrast {
    const val MIN_CONTRAST_RATIO = 3.0

    private const val BYTE_MASK = 0xFF
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val MAX_CHANNEL_VALUE = 255.0
    private const val LINEAR_THRESHOLD = 0.04045
    private const val LINEAR_DIVISOR = 12.92
    private const val GAMMA_OFFSET = 0.055
    private const val GAMMA_DIVISOR = 1.055
    private const val GAMMA_EXPONENT = 2.4
    private const val RED_WEIGHT = 0.2126
    private const val GREEN_WEIGHT = 0.7152
    private const val BLUE_WEIGHT = 0.0722
    private const val LUMINANCE_OFFSET = 0.05

    fun relativeLuminance(argb: Long): Double {
        val red = linearize(((argb ushr RED_SHIFT) and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE)
        val green = linearize(((argb ushr GREEN_SHIFT) and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE)
        val blue = linearize((argb and BYTE_MASK.toLong()).toDouble() / MAX_CHANNEL_VALUE)
        return RED_WEIGHT * red + GREEN_WEIGHT * green + BLUE_WEIGHT * blue
    }

    fun contrastRatio(qrColor: Long, backgroundColor: Long): Double {
        val qrLum = relativeLuminance(qrColor)
        val bgLum = relativeLuminance(backgroundColor)
        val lighter = maxOf(qrLum, bgLum)
        val darker = minOf(qrLum, bgLum)
        return (lighter + LUMINANCE_OFFSET) / (darker + LUMINANCE_OFFSET)
    }

    fun hasSufficientContrast(qrColor: Long, backgroundColor: Long): Boolean {
        val qrLum = relativeLuminance(qrColor)
        val bgLum = relativeLuminance(backgroundColor)
        return qrLum < bgLum && contrastRatio(qrColor = qrColor, backgroundColor = backgroundColor) >= MIN_CONTRAST_RATIO
    }

    private fun linearize(channel: Double): Double = if (channel <= LINEAR_THRESHOLD) {
        channel / LINEAR_DIVISOR
    } else {
        ((channel + GAMMA_OFFSET) / GAMMA_DIVISOR).pow(GAMMA_EXPONENT)
    }
}

fun QrStyle.hasSufficientContrast(): Boolean = QrStyleContrast.hasSufficientContrast(qrColor = qrColor, backgroundColor = backgroundColor)
