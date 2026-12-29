package software.mazur.qrezzy.data.settings.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import software.mazur.qrezzy.data.settings.local.AppSettingsEntity
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

class AppSettingsMapperTest {
    @Test
    fun `should map app settings entity to domain`() {
        val entity = AppSettingsEntity(
            id = 1,
            onboardingCompleted = true,
            introShown = true,
            language = AppLanguage.UKRAINIAN,
            theme = AppTheme.DARK,
            autoSaveScans = true,
            vibrationEnabled = false,
            historyLimit = HistoryLimit.ITEMS_50
        )
        val result = entity.toDomain()
        assertEquals(
            AppSettings(
                onboardingCompleted = true,
                introShown = true,
                language = AppLanguage.UKRAINIAN,
                theme = AppTheme.DARK,
                autoSaveScans = true,
                vibrationEnabled = false,
                historyLimit = HistoryLimit.ITEMS_50
            ),
            result
        )
    }
}
