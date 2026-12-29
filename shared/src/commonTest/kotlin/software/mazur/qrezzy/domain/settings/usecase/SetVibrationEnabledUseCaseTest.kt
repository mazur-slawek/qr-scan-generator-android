package software.mazur.qrezzy.domain.settings.usecase

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.test.FakeAppSettingsRepository

class SetVibrationEnabledUseCaseTest {
    @Test
    fun `should update vibration enabled setting`() = runTest {
        val repository = FakeAppSettingsRepository()
        val useCase = SetVibrationEnabledUseCase(repository)
        useCase(true)
        assertTrue(repository.observeSettings().first().vibrationEnabled)
    }
}
