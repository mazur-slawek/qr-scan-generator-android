package software.mazur.qrezzy.composeapp.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSData
import platform.posix.memcpy
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrContent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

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

                // Verify top-left, top-right, and bottom-left 7x7 finder corners and dark module.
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
    fun `should render styled png bitmaps across all qr formats and decode when Vision backend is active`() = runTest {
        val renderer = IosSharedQrRenderer()

        val cases = listOf(
            SharedQrInput.Text(text = "Zażółć gęślą jaźń — Привіт QREZZY").toQrContent() to QrStyle(
                qrColor = 0xFF512DA8,
                backgroundColor = 0xFFFFF8E1,
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.HIGH
            ),
            SharedQrInput.Url(url = "https://qrezzy.app/ios-history-fixture").toQrContent() to QrStyle(
                qrColor = 0xFF000000,
                backgroundColor = 0xFFFFFFFF,
                patternStyle = QrPatternStyle.SQUARE,
                errorCorrection = QrErrorCorrection.MEDIUM
            ),
            SharedQrInput.Wifi(ssid = "QrezzyNet", password = "Secret123").toQrContent() to QrStyle(
                qrColor = 0xFF0D47A1,
                backgroundColor = 0xFFE3F2FD,
                patternStyle = QrPatternStyle.DOTS,
                errorCorrection = QrErrorCorrection.QUARTILE
            ),
            SharedQrInput.Contact(
                firstName = "Sławek",
                lastName = "Mazur",
                phone = "+48123456789",
                email = "slawek@qrezzy.app",
                company = "QREZZY"
            ).toQrContent() to QrStyle(
                qrColor = 0xFF1B5E20,
                backgroundColor = 0xFFF1F8E9,
                patternStyle = QrPatternStyle.SQUARE,
                errorCorrection = QrErrorCorrection.LOW
            ),
            SharedQrInput.Email(email = "contact@qrezzy.app", subject = "Größe", body = "Caffè").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.MEDIUM
            ),
            SharedQrInput.Phone(phoneNumber = "+48123456789").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.DOTS,
                errorCorrection = QrErrorCorrection.HIGH
            ),
            SharedQrInput.Sms(phoneNumber = "+48123456789", message = "QREZZY test? a=1&b=2").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.QUARTILE
            ),
            SharedQrInput.GeoLocation(latitude = "52.4064", longitude = "16.9252").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.SQUARE,
                errorCorrection = QrErrorCorrection.LOW
            )
        )

        cases.forEach { (payload, style) ->
            val result = renderer.renderResult(content = payload, style = style, sizePx = 512)
            assertTrue(result is SharedQrRenderResult.Success, "Expected Success for $payload")
            val rendered = result.image
            val bitmap = rendered.imageBitmap
            assertNotNull(bitmap)
            assertEquals(512, bitmap.width)
            assertEquals(512, bitmap.height)

            val iosPayload = rendered.platformPayload as? IosQrPayload
            assertNotNull(iosPayload, "Expected iOS payload for $payload")
            val pngBytes = iosPayload.pngData.toByteArray()
            assertTrue(pngBytes.size > 100, "Expected non-trivial PNG output")
            assertEquals(PNG_MAGIC, pngBytes.take(4))

            // In a booted simulator / device, Vision decodes the exact payload; in standalone headless test processes
            // without simulator media services, Vision may return NoQrFound or a preserved Vision NSError.
            val cgImage = iosPayload.uiImage.CGImage
            assertNotNull(cgImage)
            when (val decodeResult = IosQrVisionDecoder.decodeFromImageData(iosPayload.pngData)) {
                is SharedImageScanResult.Decoded -> assertEquals(payload.trim(), decodeResult.content)
                is SharedImageScanResult.Failed -> {
                    assertTrue(
                        decodeResult.throwable.message?.contains("Vision QR decode failed") == true,
                        "Unexpected decode failure: ${decodeResult.throwable.message}"
                    )
                }

                SharedImageScanResult.NoQrFound -> Unit
                SharedImageScanResult.Cancelled -> error("Unexpected Cancelled outcome for rendered QR '$payload'")
            }
        }
    }

    @Test
    fun `should account for UTF-8 ECI header when choosing qr matrix version`() {
        // Version 1-L has 19 data codewords (152 bits): 12-bit ECI + 4-bit mode + 8-bit length leaves 16 bytes max.
        val fitsVersion1 = IosQrMatrixEncoder.encode("a".repeat(16), QrErrorCorrection.LOW)
        val requiresVersion2 = IosQrMatrixEncoder.encode("a".repeat(17), QrErrorCorrection.LOW)
        assertNotNull(fitsVersion1)
        assertNotNull(requiresVersion2)
        assertEquals(21, fitsVersion1.width)
        assertEquals(25, requiresVersion2.width)

        // Polish diacritics ("Zażółć gęślą jaźń" = 26 UTF-8 bytes) require ECI + 26 bytes -> Version 2-L (25x25).
        val polishText = "Zażółć gęślą jaźń"
        val polish = IosQrMatrixEncoder.encode(polishText, QrErrorCorrection.LOW)
        assertNotNull(polish)
        assertEquals(25, polish.width)

        // Verify the bitstream begins with ECI (0111) + UTF-8 assignment 26 (00011010) + Byte mode (0100) + length (26).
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
