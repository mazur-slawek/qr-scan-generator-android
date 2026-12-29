package software.mazur.qrezzy.domain.settings.usecase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.test.FakeAppSettingsRepository

class InitializeAppSettingsUseCaseTest {
    @Test
    fun `should initialize settings with provided system language`() = runTest {
        val repository = FakeAppSettingsRepository(null)
        val useCase = InitializeAppSettingsUseCase(repository)

        useCase("uk")

        assertEquals(
            AppLanguage.UKRAINIAN,
            repository.observeSettings().first().language
        )
    }

    @Test
    fun `should initialize settings with regional language tag`() = runTest {
        val repository = FakeAppSettingsRepository(null)
        val useCase = InitializeAppSettingsUseCase(repository)

        useCase("pl-PL")

        assertEquals(
            AppLanguage.POLISH,
            repository.observeSettings().first().language
        )
    }
}
