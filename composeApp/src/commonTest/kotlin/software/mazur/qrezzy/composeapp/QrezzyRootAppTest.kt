package software.mazur.qrezzy.composeapp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.test.FakeAppSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class QrezzyRootAppTest {
    @Test
    fun `should recover from initial settings read failure without emitting fallback values`() = runTest {
        var attempts = 0
        val repository = object : FakeAppSettingsRepository(
            AppSettings(theme = AppTheme.DARK, language = AppLanguage.POLISH)
        ) {
            override fun observeSettings(): Flow<AppSettings> {
                attempts++
                return if (attempts == 1) {
                    flow { error("Temporary DB read failure") }
                } else {
                    super.observeSettings()
                }
            }
        }
        val errorReporter = RecordingErrorReporter()
        val observed = mutableListOf<AppSettings>()

        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeRecoverableAppSettings(
                observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
                errorReporter = errorReporter,
                initialRetryDelayMillis = 1_000L
            ).collect { observed += it }
        }

        // Initial failure is recorded and emits no fallback settings (preventing fallback English from reaching applyLanguage).
        runCurrent()
        assertEquals(1, errorReporter.exceptions.size)
        assertTrue(observed.isEmpty())

        // After retry delay, subscription recovers and emits real persisted settings.
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(listOf(AppSettings(theme = AppTheme.DARK, language = AppLanguage.POLISH)), observed)

        // Subsequent theme and language updates continue flowing through the recovered subscription.
        repository.setTheme(AppTheme.SYSTEM)
        repository.setLanguage(AppLanguage.GERMAN)
        runCurrent()
        assertEquals(AppTheme.SYSTEM, observed.last().theme)
        assertEquals(AppLanguage.GERMAN, observed.last().language)

        job.cancel()
    }

    @Test
    fun `should preserve last settings across mid-stream failure and resume observing updates`() = runTest {
        var attempts = 0
        val initial = AppSettings(theme = AppTheme.DARK, language = AppLanguage.POLISH)
        val repository = object : FakeAppSettingsRepository(initial) {
            override fun observeSettings(): Flow<AppSettings> {
                attempts++
                return if (attempts == 1) {
                    flow {
                        emit(initial)
                        error("Transient mid-stream read failure")
                    }
                } else {
                    super.observeSettings()
                }
            }
        }
        val errorReporter = RecordingErrorReporter()
        val observed = mutableListOf<AppSettings>()

        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeRecoverableAppSettings(
                observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
                errorReporter = errorReporter,
                initialRetryDelayMillis = 1_000L
            ).collect { observed += it }
        }

        // After mid-stream failure, last successfully read settings stay intact with no fallback emission.
        runCurrent()
        assertEquals(1, errorReporter.exceptions.size)
        assertEquals(listOf(initial), observed)

        // Subscription recovers and observes real updates.
        advanceTimeBy(1_000L)
        runCurrent()
        repository.setTheme(AppTheme.LIGHT)
        repository.setLanguage(AppLanguage.ITALIAN)
        runCurrent()
        assertEquals(AppTheme.LIGHT, observed.last().theme)
        assertEquals(AppLanguage.ITALIAN, observed.last().language)

        job.cancel()
    }

    @Test
    fun `should preserve coroutine cancellation without recording error`() = runTest {
        val repository = object : FakeAppSettingsRepository() {
            override fun observeSettings(): Flow<AppSettings> = flow {
                throw CancellationException("Cancelled subscription")
            }
        }
        val errorReporter = RecordingErrorReporter()
        val observed = mutableListOf<AppSettings>()

        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            observeRecoverableAppSettings(
                observeAppSettingsUseCase = ObserveAppSettingsUseCase(repository),
                errorReporter = errorReporter,
                initialRetryDelayMillis = 1_000L
            ).collect { observed += it }
        }

        runCurrent()
        assertTrue(job.isCancelled)
        assertTrue(observed.isEmpty())
        assertTrue(errorReporter.exceptions.isEmpty())
    }

    private class RecordingErrorReporter : SharedErrorReporter {
        val exceptions = mutableListOf<Throwable>()

        override fun log(message: String) = Unit

        override fun recordException(throwable: Throwable) {
            exceptions += throwable
        }
    }
}
