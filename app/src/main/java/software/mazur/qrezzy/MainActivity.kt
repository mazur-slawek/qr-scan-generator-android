package software.mazur.qrezzy

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.launch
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupSystemBars()

        val appGraph = (application as QrezzyApplication).appGraph
        val initializeAppSettingsUseCase = appGraph.initializeAppSettingsUseCase
        val observeAppSettingsUseCase = appGraph.observeAppSettingsUseCase

        lifecycleScope.launch {
            initializeAppSettingsUseCase()
        }

        setContent {
            val appSettings by observeAppSettingsUseCase().collectAsStateWithLifecycle(initialValue = AppSettings())
            val isDarkTheme = resolveIsDarkTheme(appSettings.theme)
            CompositionLocalProvider(LocalMetroViewModelFactory provides appGraph.metroViewModelFactory) {
                QREZZYTheme(isDarkTheme = isDarkTheme) {
                    QrezzyNavHost()
                }
            }
        }
    }
}
