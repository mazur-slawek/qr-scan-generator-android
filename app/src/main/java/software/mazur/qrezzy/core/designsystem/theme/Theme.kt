package software.mazur.qrezzy.core.designsystem.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import software.mazur.brutalkit.BrutalTheme

@Composable
fun QREZZYTheme(isDarkTheme: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDarkTheme
                isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    BrutalTheme(darkTheme = isDarkTheme, typography = Typography) {
        CompositionLocalProvider(LocalIsDarkTheme provides isDarkTheme) {
            content()
        }
    }
}
