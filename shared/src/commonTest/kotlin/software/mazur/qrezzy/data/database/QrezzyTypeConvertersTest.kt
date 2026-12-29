package software.mazur.qrezzy.data.database

import kotlin.test.Test
import kotlin.test.assertEquals
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

class QrezzyTypeConvertersTest {
    private val converters = QrezzyTypeConverters()

    @Test
    fun `should round-trip all persisted enum converters`() {
        QrSource.entries.forEach { value ->
            assertEquals(value, converters.toQrSource(converters.fromQrSource(value)))
        }
        QrType.entries.forEach { value ->
            assertEquals(value, converters.toQrType(converters.fromQrType(value)))
        }
        QrPatternStyle.entries.forEach { value ->
            assertEquals(value, converters.toQrPatternStyle(converters.fromQrPatternStyle(value)))
        }
        QrErrorCorrection.entries.forEach { value ->
            assertEquals(value, converters.toQrErrorCorrection(converters.fromQrErrorCorrection(value)))
        }
        AppLanguage.entries.forEach { value ->
            assertEquals(value, converters.toAppLanguage(converters.fromAppLanguage(value)))
        }
        AppTheme.entries.forEach { value ->
            assertEquals(value, converters.toAppTheme(converters.fromAppTheme(value)))
        }
        HistoryLimit.entries.forEach { value ->
            assertEquals(value, converters.toHistoryLimit(converters.fromHistoryLimit(value)))
        }
    }

    @Test
    fun `should fallback legacy SYSTEM language and unknown theme safely`() {
        assertEquals(AppLanguage.ENGLISH, converters.toAppLanguage("SYSTEM"))
        assertEquals(AppLanguage.ENGLISH, converters.toAppLanguage("UNKNOWN"))
        assertEquals(AppTheme.SYSTEM, converters.toAppTheme("UNKNOWN"))
    }
}
