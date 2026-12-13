package software.mazur.qrezzy.core.qr.renderer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.io.ByteArrayOutputStream
import java.util.EnumMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import software.mazur.qrezzy.composeapp.components.qr.QrStyleContrast
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrContent
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@RunWith(AndroidJUnit4::class)
class QrBitmapGeneratorDecodeTest {
    private val generator = QrBitmapGenerator()

    @Test
    fun shouldGenerateAndDecodeAllSupportedQrFormatsStylesAndNonAsciiPayloads() {
        val cases = listOf(
            SharedQrInput.Text(text = "Zażółć gęślą jaźń — Привіт QREZZY").toQrContent() to QrStyle(
                qrColor = 0xFF1A237E,
                backgroundColor = 0xFFFFF8E1,
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.HIGH
            ),
            SharedQrInput.Url(url = "https://qrezzy.app/generator?lang=pl&ok=1").toQrContent() to QrStyle(
                qrColor = 0xFF000000,
                backgroundColor = 0xFFFFFFFF,
                patternStyle = QrPatternStyle.SQUARE,
                errorCorrection = QrErrorCorrection.MEDIUM
            ),
            SharedQrInput.Wifi(ssid = "Qrezzy;WiFi", password = "Pass:123\\4").toQrContent() to QrStyle(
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
            SharedQrInput.Email(
                email = "contact@qrezzy.app",
                subject = "Größe Übung",
                body = "Caffè è più buono"
            ).toQrContent() to QrStyle(
                qrColor = 0xFF4A148C,
                backgroundColor = 0xFFF3E5F5,
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.MEDIUM
            ),
            SharedQrInput.Phone(phoneNumber = "+48123456789").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.DOTS,
                errorCorrection = QrErrorCorrection.HIGH
            ),
            SharedQrInput.Sms(phoneNumber = "+48123456789", message = "Zażółć test? a=1&b=2").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.ROUNDED,
                errorCorrection = QrErrorCorrection.QUARTILE
            ),
            SharedQrInput.GeoLocation(latitude = "52.4064", longitude = "16.9252").toQrContent() to QrStyle(
                patternStyle = QrPatternStyle.SQUARE,
                errorCorrection = QrErrorCorrection.LOW
            )
        )

        cases.forEach { (payload, style) ->
            val result = generator.generate(content = payload, size = 512, style = style)
            assertTrue("Expected Success for payload=$payload style=$style", result is QrGenerationResult.Success)
            val bitmap = (result as QrGenerationResult.Success).bitmap

            // Verify PNG persistence round-trip produces a readable QR image.
            val pngBytes = ByteArrayOutputStream().use { out ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
                out.toByteArray()
            }
            val reloaded = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)
            val decoded = runCatching { decodeQrBitmap(reloaded) }.getOrElse { error ->
                throw AssertionError("Failed to decode QR for payload=$payload style=$style", error)
            }
            assertEquals("Decoded payload mismatch for style=$style", payload.trim(), decoded)
        }
    }

    @Test
    fun shouldGenerateAndDecodeDenseUrlAt512And1024And1536WithGeometryAndStylizedRule() {
        val denseUrl = "https://example.com/" + "a".repeat(1100)
        val cases = listOf(
            Triple(512, QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM), false),
            Triple(1024, QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM), false),
            Triple(1536, QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.MEDIUM), false),
            Triple(512, QrStyle(patternStyle = QrPatternStyle.DOTS, errorCorrection = QrErrorCorrection.MEDIUM), true),
            Triple(512, QrStyle(patternStyle = QrPatternStyle.ROUNDED, errorCorrection = QrErrorCorrection.MEDIUM), true),
            Triple(1024, QrStyle(patternStyle = QrPatternStyle.DOTS, errorCorrection = QrErrorCorrection.MEDIUM), false),
            Triple(1024, QrStyle(patternStyle = QrPatternStyle.ROUNDED, errorCorrection = QrErrorCorrection.MEDIUM), false),
            Triple(512, QrStyle(patternStyle = QrPatternStyle.SQUARE, errorCorrection = QrErrorCorrection.HIGH), false)
        )

        cases.forEach { (sizePx, style, expectedFallback) ->
            val result = generator.generate(content = denseUrl, size = sizePx, style = style)
            assertTrue("Expected Success for size=$sizePx style=$style", result is QrGenerationResult.Success)
            val success = result as QrGenerationResult.Success
            assertEquals(
                "Unexpected square fallback flag for size=$sizePx style=$style",
                expectedFallback,
                success.usedSquarePatternFallback
            )
            assertEquals(sizePx, success.bitmap.width)
            assertEquals(sizePx, success.bitmap.height)

            val pngBytes = ByteArrayOutputStream().use { out ->
                assertTrue(success.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
                out.toByteArray()
            }
            val reloaded = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size)
            val decoded = runCatching { decodeQrBitmap(reloaded) }.getOrElse { error ->
                throw AssertionError("Failed to decode dense QR for size=$sizePx style=$style", error)
            }
            assertEquals("Dense QR payload mismatch for size=$sizePx style=$style", denseUrl, decoded)
        }
    }

    @Test
    fun shouldEnforceContrastRuleAndDecodePassingColorPair() {
        assertFalse(QrStyleContrast.hasSufficientContrast(qrColor = 0xFFFFEB3B, backgroundColor = 0xFFFFFDE7))
        assertTrue(QrStyleContrast.hasSufficientContrast(qrColor = 0xFF1A237E, backgroundColor = 0xFFFFF8E1))

        val payload = "https://qrezzy.app"
        val passingStyle = QrStyle(qrColor = 0xFF1A237E, backgroundColor = 0xFFFFF8E1)
        val result = generator.generate(content = payload, size = 512, style = passingStyle)
        assertTrue(result is QrGenerationResult.Success)
        val decoded = decodeQrBitmap((result as QrGenerationResult.Success).bitmap)
        assertEquals(payload, decoded)
    }

    @Test
    fun shouldReturnCannotEncodeWhenPayloadExceedsHighErrorCorrectionCapacity() {
        val oversized = "https://example.com/" + "a".repeat(1500)
        val result = generator.generate(
            content = oversized,
            style = QrStyle(errorCorrection = QrErrorCorrection.HIGH)
        )
        assertEquals(QrGenerationResult.CannotEncode, result)
    }

    private fun decodeQrBitmap(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
            put(DecodeHintType.CHARACTER_SET, "UTF-8")
            put(DecodeHintType.TRY_HARDER, true)
        }
        return QRCodeReader().decode(binaryBitmap, hints).text
    }
}
