package software.mazur.qrezzy.domain.settings.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import software.mazur.qrezzy.domain.settings.model.AppLanguage

class AppLanguageMapperTest {
    @Test
    fun `should map language tags to app language`() {
        assertEquals(AppLanguage.POLISH, "pl".toAppLanguage())
        assertEquals(AppLanguage.POLISH, "pl-PL".toAppLanguage())
        assertEquals(AppLanguage.GERMAN, "DE_de".toAppLanguage())
        assertEquals(AppLanguage.UKRAINIAN, " uk-UA ".toAppLanguage())
        assertEquals(AppLanguage.ITALIAN, "it-IT".toAppLanguage())
        assertEquals(AppLanguage.ENGLISH, "en-US".toAppLanguage())
        assertEquals(AppLanguage.ENGLISH, "fr-FR".toAppLanguage())
        assertEquals(AppLanguage.ENGLISH, "".toAppLanguage())
    }

    @Test
    fun `should map app language to language tag`() {
        assertEquals("en", AppLanguage.ENGLISH.toLanguageTag())
        assertEquals("pl", AppLanguage.POLISH.toLanguageTag())
        assertEquals("de", AppLanguage.GERMAN.toLanguageTag())
        assertEquals("uk", AppLanguage.UKRAINIAN.toLanguageTag())
        assertEquals("it", AppLanguage.ITALIAN.toLanguageTag())
    }
}
