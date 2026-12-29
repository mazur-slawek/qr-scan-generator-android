package software.mazur.qrezzy.composeapp.platform

import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle

data class QrRenderLayout(
    val outputSizePx: Int,
    val moduleSizePx: Int,
    val originX: Int,
    val originY: Int,
    val effectivePatternStyle: QrPatternStyle,
    val usedSquarePatternFallback: Boolean
)

object QrRenderLayoutCalculator {
    const val QUIET_ZONE_MODULES = 4
    const val MIN_ROUNDED_MODULE_SIZE_PX = 5
    const val MIN_DOTS_MODULE_SIZE_PX = 6

    fun calculate(matrixWidth: Int, matrixHeight: Int, requestedSizePx: Int, requestedPatternStyle: QrPatternStyle): QrRenderLayout {
        require(matrixWidth > 0 && matrixHeight > 0) { "QR matrix dimensions must be positive" }
        require(requestedSizePx > 0) { "Requested QR render size must be positive" }

        val qrModulesWithQuietZone = maxOf(matrixWidth, matrixHeight) + QUIET_ZONE_MODULES * 2
        val moduleSizePx = maxOf(1, requestedSizePx / qrModulesWithQuietZone)
        val outputSizePx = maxOf(requestedSizePx, qrModulesWithQuietZone * moduleSizePx)
        val originX = (outputSizePx - matrixWidth * moduleSizePx) / 2
        val originY = (outputSizePx - matrixHeight * moduleSizePx) / 2
        val effectivePatternStyle = resolvePatternStyle(
            requestedPatternStyle = requestedPatternStyle,
            moduleSizePx = moduleSizePx
        )

        return QrRenderLayout(
            outputSizePx = outputSizePx,
            moduleSizePx = moduleSizePx,
            originX = originX,
            originY = originY,
            effectivePatternStyle = effectivePatternStyle,
            usedSquarePatternFallback = effectivePatternStyle != requestedPatternStyle
        )
    }

    private fun resolvePatternStyle(requestedPatternStyle: QrPatternStyle, moduleSizePx: Int): QrPatternStyle =
        when (requestedPatternStyle) {
            QrPatternStyle.SQUARE -> QrPatternStyle.SQUARE
            QrPatternStyle.ROUNDED -> {
                if (moduleSizePx >= MIN_ROUNDED_MODULE_SIZE_PX) QrPatternStyle.ROUNDED else QrPatternStyle.SQUARE
            }

            QrPatternStyle.DOTS -> {
                if (moduleSizePx >= MIN_DOTS_MODULE_SIZE_PX) QrPatternStyle.DOTS else QrPatternStyle.SQUARE
            }
        }
}
