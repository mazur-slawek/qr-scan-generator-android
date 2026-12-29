package software.mazur.qrezzy.composeapp.components.qr

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import software.mazur.qrezzy.composeapp.platform.QrRenderLayoutCalculator
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle

class QrStyleContrastAndLayoutTest {
    @Test
    fun `should reject yellow on cream and accept high-contrast pairs`() {
        assertFalse(QrStyleContrast.hasSufficientContrast(qrColor = 0xFFFFEB3B, backgroundColor = 0xFFFFFDE7))
        assertTrue(QrStyleContrast.contrastRatio(qrColor = 0xFFFFEB3B, backgroundColor = 0xFFFFFDE7) < QrStyleContrast.MIN_CONTRAST_RATIO)

        // Inverted polarity (white modules on black background) is also rejected for standard scanners.
        assertFalse(QrStyleContrast.hasSufficientContrast(qrColor = 0xFFFFFFFF, backgroundColor = 0xFF000000))

        assertTrue(QrStyleContrast.hasSufficientContrast(qrColor = 0xFF000000, backgroundColor = 0xFFFFFFFF))
        assertTrue(QrStyleContrast.hasSufficientContrast(qrColor = 0xFF1A237E, backgroundColor = 0xFFFFF8E1))
    }

    @Test
    fun `should compute whole-pixel geometry with 4-module quiet zone and fallback dense stylized patterns`() {
        // Dense Version 28 matrix (129x129) at 512 px -> 129 + 8 = 137 modules -> 3 px/module.
        val dense512 = QrRenderLayoutCalculator.calculate(
            matrixWidth = 129,
            matrixHeight = 129,
            requestedSizePx = 512,
            requestedPatternStyle = QrPatternStyle.DOTS
        )
        assertEquals(512, dense512.outputSizePx)
        assertEquals(3, dense512.moduleSizePx)
        assertTrue(dense512.originX >= QrRenderLayoutCalculator.QUIET_ZONE_MODULES * dense512.moduleSizePx)
        assertTrue(dense512.originY >= QrRenderLayoutCalculator.QUIET_ZONE_MODULES * dense512.moduleSizePx)
        assertEquals(QrPatternStyle.SQUARE, dense512.effectivePatternStyle)
        assertTrue(dense512.usedSquarePatternFallback)

        // Same dense matrix at 1024 px -> 7 px/module -> preserves DOTS pattern.
        val dense1024 = QrRenderLayoutCalculator.calculate(
            matrixWidth = 129,
            matrixHeight = 129,
            requestedSizePx = 1024,
            requestedPatternStyle = QrPatternStyle.DOTS
        )
        assertEquals(1024, dense1024.outputSizePx)
        assertEquals(7, dense1024.moduleSizePx)
        assertEquals(QrPatternStyle.DOTS, dense1024.effectivePatternStyle)
        assertFalse(dense1024.usedSquarePatternFallback)

        // Normal Version 4 matrix (33x33) at 512 px -> 12 px/module -> preserves ROUNDED pattern.
        val normal512 = QrRenderLayoutCalculator.calculate(
            matrixWidth = 33,
            matrixHeight = 33,
            requestedSizePx = 512,
            requestedPatternStyle = QrPatternStyle.ROUNDED
        )
        assertEquals(512, normal512.outputSizePx)
        assertEquals(12, normal512.moduleSizePx)
        assertEquals(QrPatternStyle.ROUNDED, normal512.effectivePatternStyle)
        assertFalse(normal512.usedSquarePatternFallback)
    }
}
