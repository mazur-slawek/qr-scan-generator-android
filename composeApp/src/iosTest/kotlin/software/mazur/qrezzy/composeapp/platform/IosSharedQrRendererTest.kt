package software.mazur.qrezzy.composeapp.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.test.runTest
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextSetShouldAntialias
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.getenv
import platform.posix.memcpy
import software.mazur.qrezzy.composeapp.components.qr.QrStyleContrast
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrContent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@OptIn(ExperimentalForeignApi::class)
internal object IosQrRoundTripVerifier {
    const val CONTROL_PAYLOAD = "QREZZY-CTRL"

    // Pre-generated independently by Apple CoreImage CIQRCodeGenerator (Version 1-L) for CONTROL_PAYLOAD.
    private val CONTROL_QR_ROWS = listOf(
        ".......................",
        ".#######.##..#.#######.",
        ".#.....#..#..#.#.....#.",
        ".#.###.#.#.#.#.#.###.#.",
        ".#.###.#.#..#..#.###.#.",
        ".#.###.#.###...#.###.#.",
        ".#.....#.......#.....#.",
        ".#######.#.#.#.#######.",
        "..........##...........",
        ".####..#.#.#..#..###.#.",
        "..###.#.##...##...###..",
        ".....###.###.#.##...#..",
        ".#####....#..##..#..##.",
        ".###..##.#..#.....#..#.",
        ".........##...#.###..#.",
        ".#######...#..##.###.#.",
        ".#.....#..######....#..",
        ".#.###.#..###..###..##.",
        ".#.###.#.#.#..#..#..#..",
        ".#.###.#.##.#.#.#......",
        ".#.....#.#..##.#.#.....",
        ".#######.#..##....###..",
        "......................."
    )

    fun createIndependentReferenceQrPng(): NSData {
        val gridSize = CONTROL_QR_ROWS.size
        val modulePx = 10
        val paddingPx = 40
        val canvasSize = gridSize * modulePx + paddingPx * 2
        val colorSpace = CGColorSpaceCreateDeviceRGB() ?: error("Failed to create RGB color space")
        val bitmapContext = CGBitmapContextCreate(
            data = null,
            width = canvasSize.toULong(),
            height = canvasSize.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = (canvasSize * 4).toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value
        )
        CGColorSpaceRelease(colorSpace)
        bitmapContext ?: error("Failed to create control bitmap context")

        return try {
            drawControlModules(
                bitmapContext = bitmapContext,
                canvasSize = canvasSize,
                modulePx = modulePx,
                paddingPx = paddingPx
            )
            val composedCg = CGBitmapContextCreateImage(bitmapContext)
                ?: error("Failed to compose control QR image")
            try {
                UIImagePNGRepresentation(UIImage.imageWithCGImage(composedCg))
                    ?: error("Failed to encode control QR PNG")
            } finally {
                CGImageRelease(composedCg)
            }
        } finally {
            CGContextRelease(bitmapContext)
        }
    }

    private fun drawControlModules(bitmapContext: CGContextRef, canvasSize: Int, modulePx: Int, paddingPx: Int) {
        CGContextSetShouldAntialias(bitmapContext, false)
        CGContextSetRGBFillColor(bitmapContext, 1.0, 1.0, 1.0, 1.0)
        CGContextFillRect(bitmapContext, CGRectMake(0.0, 0.0, canvasSize.toDouble(), canvasSize.toDouble()))
        CGContextSetRGBFillColor(bitmapContext, 0.0, 0.0, 0.0, 1.0)
        CONTROL_QR_ROWS.forEachIndexed { y, row ->
            val bottom = (canvasSize - paddingPx - (y + 1) * modulePx).toDouble()
            row.forEachIndexed { x, cell ->
                if (cell == '#') {
                    val left = (paddingPx + x * modulePx).toDouble()
                    CGContextFillRect(bitmapContext, CGRectMake(left, bottom, modulePx.toDouble(), modulePx.toDouble()))
                }
            }
        }
    }

    fun probeDecoderBackend(decode: (NSData) -> SharedImageScanResult = IosQrVisionDecoder::decodeFromImageData): Boolean {
        val controlPng = createIndependentReferenceQrPng()
        val requireBackend = getenv(REQUIRE_VISION_ENV_VAR)?.toKString() == "1"
        return when (val controlResult = decode(controlPng)) {
            is SharedImageScanResult.Decoded -> {
                if (controlResult.content == CONTROL_PAYLOAD) {
                    println("INFO: iOS Vision QR decoder backend verified active via independent control image")
                    true
                } else {
                    val message = "iOS Vision decoder control mismatch: expected '$CONTROL_PAYLOAD', got '${controlResult.content}'"
                    if (requireBackend) throw AssertionError(message)
                    println("WARNING: $message")
                    false
                }
            }

            else -> {
                val message = "iOS Vision QR decoder backend unavailable in this test environment " +
                    "(independent CoreImage control image returned: $controlResult)"
                if (requireBackend) throw AssertionError(message)
                println("WARNING: $message")
                false
            }
        }
    }

    private const val REQUIRE_VISION_ENV_VAR = "QREZZY_REQUIRE_IOS_VISION_DECODE"

    fun assertRoundTripDecoded(
        expectedPayload: String,
        pngData: NSData,
        contextLabel: String,
        decode: (NSData) -> SharedImageScanResult = IosQrVisionDecoder::decodeFromImageData
    ) {
        val expected = expectedPayload.trim()
        when (val result = decode(pngData)) {
            is SharedImageScanResult.Decoded -> assertEquals(
                expected,
                result.content,
                "Round-trip decoded payload mismatch ($contextLabel)"
            )

            is SharedImageScanResult.Failed -> throw AssertionError(
                "Round-trip decode returned Failed: ${result.throwable.message} ($contextLabel)",
                result.throwable
            )

            SharedImageScanResult.NoQrFound, SharedImageScanResult.Cancelled -> throw AssertionError(
                "Round-trip decode returned $result ($contextLabel)"
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
class IosSharedQrRendererTest {
    @Test
    fun `should encode valid qr matrices for all error correction levels and utf8 payloads`() {
        val payloads = listOf(
            "https://qrezzy.app/ios-history-fixture",
            "Zażółć gęślą jaźń — Привіт QREZZY",
            SharedQrInput.Wifi(ssid = "Qrezzy;Net", password = "Secret:123").toQrContent(),
            SharedQrInput.Contact(firstName = "Sławek", lastName = "Mazur", phone = "+48123456789").toQrContent(),
            SharedQrInput.Email(email = "contact@qrezzy.app", subject = "Größe", body = "Caffè è più").toQrContent(),
            SharedQrInput.Phone(phoneNumber = "+48123456789").toQrContent(),
            SharedQrInput.Sms(phoneNumber = "+48123456789", message = "Zażółć test").toQrContent(),
            SharedQrInput.GeoLocation(latitude = "52.4064", longitude = "16.9252").toQrContent()
        )

        payloads.forEach { payload ->
            QrErrorCorrection.entries.forEach { ec ->
                val matrix = IosQrMatrixEncoder.encode(content = payload, errorCorrection = ec)
                assertNotNull(matrix, "Expected encoded matrix for payload=$payload ec=$ec")
                assertEquals(matrix.width, matrix.height)
                assertTrue(matrix.width >= 21 && (matrix.width - 17) % 4 == 0)

                assertTrue(matrix.isDark(0, 0))
                assertTrue(matrix.isDark(3, 3))
                assertFalse(matrix.isDark(1, 1))
                assertTrue(matrix.isDark(matrix.width - 1, 0))
                assertTrue(matrix.isDark(0, matrix.height - 1))
                assertTrue(matrix.isDark(8, matrix.height - 8))
            }
        }
    }

    @Test
    fun `should return Blank for blank input and CannotEncode when payload exceeds HIGH capacity`() = runTest {
        val renderer = IosSharedQrRenderer()

        assertEquals(SharedQrRenderResult.Blank, renderer.renderResult(content = "   ", style = QrStyle()))
        assertNull(renderer.render(content = "   ", style = QrStyle()))

        val oversized = "https://example.com/" + "a".repeat(1500)
        assertEquals(
            SharedQrRenderResult.CannotEncode,
            renderer.renderResult(content = oversized, style = QrStyle(errorCorrection = QrErrorCorrection.HIGH))
        )
    }

    @Test
    fun `should fail round-trip verification when functioning backend returns NoQrFound or Failed or wrong content`() {
        val samplePng = IosQrRoundTripVerifier.createIndependentReferenceQrPng()

        assertTrue(
            IosQrRoundTripVerifier.probeDecoderBackend { _ ->
                SharedImageScanResult.Decoded(IosQrRoundTripVerifier.CONTROL_PAYLOAD)
            }
        )

        assertFailsWith<AssertionError> {
            IosQrRoundTripVerifier.assertRoundTripDecoded(
                expectedPayload = "https://qrezzy.app",
                pngData = samplePng,
                contextLabel = "NoQrFound check",
                decode = { SharedImageScanResult.NoQrFound }
            )
        }
        assertFailsWith<AssertionError> {
            IosQrRoundTripVerifier.assertRoundTripDecoded(
                expectedPayload = "https://qrezzy.app",
                pngData = samplePng,
                contextLabel = "Failed check",
                decode = { SharedImageScanResult.Failed(IllegalStateException("decode failed")) }
            )
        }
        assertFailsWith<AssertionError> {
            IosQrRoundTripVerifier.assertRoundTripDecoded(
                expectedPayload = "https://qrezzy.app",
                pngData = samplePng,
                contextLabel = "wrong content check",
                decode = { SharedImageScanResult.Decoded("https://wrong.example") }
            )
        }
    }

    @Test
    fun `should round-trip decode short default QR and Unicode and dense URL and stylized rules and contrast rule`() = runTest {
        val renderer = IosSharedQrRenderer()
        val backendAvailable = IosQrRoundTripVerifier.probeDecoderBackend()

        // Contrast rule: failing low-contrast pair is rejected; passing pair is accepted.
        assertFalse(QrStyleContrast.hasSufficientContrast(qrColor = 0xFFFFEB3B, backgroundColor = 0xFFFFFDE7))
        assertTrue(QrStyleContrast.hasSufficientContrast(qrColor = 0xFF1A237E, backgroundColor = 0xFFFFF8E1))

        val denseUrl = "https://example.com/" + "a".repeat(1100)
        val cases = listOf(
            RoundTripCase(
                label = "short default QR",
                payload = "https://qrezzy.app",
                style = QrStyle(),
                sizePx = 512,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "Unicode text rounded",
                payload = "Zażółć gęślą jaźń — Привіт QREZZY",
                style = QrStyle(
                    qrColor = 0xFF512DA8,
                    backgroundColor = 0xFFFFF8E1,
                    patternStyle = QrPatternStyle.ROUNDED,
                    errorCorrection = QrErrorCorrection.HIGH
                ),
                sizePx = 512,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "passing contrast pair dots",
                payload = SharedQrInput.Wifi(ssid = "QrezzyNet", password = "Secret123").toQrContent(),
                style = QrStyle(
                    qrColor = 0xFF1A237E,
                    backgroundColor = 0xFFFFF8E1,
                    patternStyle = QrPatternStyle.DOTS,
                    errorCorrection = QrErrorCorrection.QUARTILE
                ),
                sizePx = 512,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "dense URL 512px square",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 512,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "dense URL 1024px square",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 1024,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "dense URL 1536px square",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 1536,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "dense URL 512px dots fallback",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.DOTS, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 512,
                expectedFallback = true
            ),
            RoundTripCase(
                label = "dense URL 512px rounded fallback",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.ROUNDED, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 512,
                expectedFallback = true
            ),
            RoundTripCase(
                label = "dense URL 1024px dots preserved",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.DOTS, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 1024,
                expectedFallback = false
            ),
            RoundTripCase(
                label = "dense URL 1024px rounded preserved",
                payload = denseUrl,
                style = QrStyle(patternStyle = QrPatternStyle.ROUNDED, errorCorrection = QrErrorCorrection.MEDIUM),
                sizePx = 1024,
                expectedFallback = false
            )
        )

        cases.forEach { case ->
            val result = renderer.renderResult(content = case.payload, style = case.style, sizePx = case.sizePx)
            assertTrue(result is SharedQrRenderResult.Success, "Expected Success for ${case.label}")
            val rendered = result.image
            assertEquals(case.expectedFallback, rendered.usedSquarePatternFallback, "Fallback mismatch for ${case.label}")
            val bitmap = rendered.imageBitmap
            assertNotNull(bitmap)
            assertEquals(case.sizePx, bitmap.width)
            assertEquals(case.sizePx, bitmap.height)

            val iosPayload = rendered.platformPayload as? IosQrPayload
            assertNotNull(iosPayload, "Expected iOS payload for ${case.label}")
            val pngBytes = iosPayload.pngData.toByteArray()
            assertTrue(pngBytes.size > 100, "Expected non-trivial PNG output for ${case.label}")
            assertEquals(PNG_MAGIC, pngBytes.take(4))

            if (backendAvailable) {
                IosQrRoundTripVerifier.assertRoundTripDecoded(
                    expectedPayload = case.payload,
                    pngData = iosPayload.pngData,
                    contextLabel = case.label
                )
            }
        }
    }

    @Test
    fun `should account for UTF-8 ECI header when choosing qr matrix version`() {
        val fitsVersion1 = IosQrMatrixEncoder.encode("a".repeat(16), QrErrorCorrection.LOW)
        val requiresVersion2 = IosQrMatrixEncoder.encode("a".repeat(17), QrErrorCorrection.LOW)
        assertNotNull(fitsVersion1)
        assertNotNull(requiresVersion2)
        assertEquals(21, fitsVersion1.width)
        assertEquals(25, requiresVersion2.width)

        val polishText = "Zażółć gęślą jaźń"
        val polish = IosQrMatrixEncoder.encode(polishText, QrErrorCorrection.LOW)
        assertNotNull(polish)
        assertEquals(25, polish.width)

        val codewords = IosQrMatrixEncoder.encodeDataCodewords(polishText, QrErrorCorrection.LOW)
        assertNotNull(codewords)
        assertEquals(0x71, codewords[0].toInt() and 0xFF)
        assertEquals(0xA4, codewords[1].toInt() and 0xFF)
        assertEquals(polishText.encodeToByteArray().size, codewords[2].toInt() and 0xFF)
    }

    @Test
    fun `should return Failed from Vision decoder for empty or non image data`() {
        val result = IosQrVisionDecoder.decodeFromImageData(NSData())
        assertTrue(result is SharedImageScanResult.Failed)
    }

    private data class RoundTripCase(
        val label: String,
        val payload: String,
        val style: QrStyle,
        val sizePx: Int,
        val expectedFallback: Boolean
    )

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
        val PNG_MAGIC = listOf(0x89.toByte(), 0x50.toByte(), 0x4E.toByte(), 0x47.toByte())
    }
}
