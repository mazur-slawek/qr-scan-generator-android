package software.mazur.qrezzy

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.core.designsystem.theme.QREZZYTheme
import software.mazur.qrezzy.core.designsystem.theme.resolveIsDarkTheme
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.navigation.QrezzyNavHost

class MainActivity : AppCompatActivity() {
    private fun setupSystemBars() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
    }

    @Suppress("TooGenericExceptionCaught")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupSystemBars()

        val appGraph = (application as QrezzyApplication).appGraph
        val initializeAppSettingsUseCase = appGraph.initializeAppSettingsUseCase
        val observeAppSettingsUseCase = appGraph.observeAppSettingsUseCase
        val setIntroShownUseCase = appGraph.setIntroShownUseCase
        val setOnboardingCompletedUseCase = appGraph.setOnboardingCompletedUseCase
        val startupErrorReporter = object : SharedErrorReporter {
            override fun log(message: String) = appGraph.crashReporter.log(message)

            override fun recordException(throwable: Throwable) = appGraph.crashReporter.recordException(throwable)
        }

        lifecycleScope.launch {
            try {
                initializeAppSettingsUseCase()
            } catch (cancellationException: CancellationException) {
                throw cancellationException
            } catch (_: Throwable) {
                // Startup initialization errors are surfaced with a retry path on Splash.
            }
        }

        setContent {
            val appSettingsFlow = remember(observeAppSettingsUseCase) {
                observeAppSettingsUseCase().catch { emit(AppSettings()) }
            }
            val appSettings by appSettingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())
            val isDarkTheme = resolveIsDarkTheme(appSettings.theme)
            CompositionLocalProvider(LocalMetroViewModelFactory provides appGraph.metroViewModelFactory) {
                QREZZYTheme(isDarkTheme = isDarkTheme) {
                    QrezzyNavHost(
                        initializeAppSettingsUseCase = initializeAppSettingsUseCase,
                        observeAppSettingsUseCase = observeAppSettingsUseCase,
                        setIntroShownUseCase = setIntroShownUseCase,
                        setOnboardingCompletedUseCase = setOnboardingCompletedUseCase,
                        isDarkTheme = isDarkTheme,
                        errorReporter = startupErrorReporter
                    )
                }
            }
        }
    }
}
