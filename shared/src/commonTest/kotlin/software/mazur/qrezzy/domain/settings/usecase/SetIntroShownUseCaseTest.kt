package software.mazur.qrezzy.domain.settings.usecase

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.test.FakeAppSettingsRepository

class SetIntroShownUseCaseTest {
    @Test
    fun `should update intro shown setting without changing onboarding completion`() = runTest {
        val repository = FakeAppSettingsRepository()
        val useCase = SetIntroShownUseCase(repository)

        useCase(true)

        val settings = repository.observeSettings().first()
        assertTrue(settings.introShown)
        assertFalse(settings.onboardingCompleted)
    }
}
