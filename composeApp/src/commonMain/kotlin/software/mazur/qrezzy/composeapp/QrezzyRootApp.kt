package software.mazur.qrezzy.composeapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import software.mazur.brutalkit.BrutalTheme
import software.mazur.qrezzy.composeapp.navigation.SharedRootNavHost
import software.mazur.qrezzy.composeapp.platform.NoOpSharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

@Suppress("TooGenericExceptionCaught", "LongParameterList")
@Composable
fun QrezzyRootApp(
    initializeAppSettingsUseCase: InitializeAppSettingsUseCase,
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    setIntroShownUseCase: SetIntroShownUseCase,
    setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase,
    homeContent: @Composable (isDarkTheme: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onThemeChanged: ((AppTheme, Boolean) -> Unit)? = null,
    onLanguageChanged: ((AppLanguage) -> Unit)? = null,
    errorReporter: SharedErrorReporter = NoOpSharedErrorReporter
) {
    LaunchedEffect(initializeAppSettingsUseCase) {
        try {
            initializeAppSettingsUseCase()
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (_: Throwable) {
            // Startup initialization errors are surfaced with a retry path when routing from Splash.
        }
    }

    val appSettingsFlow = remember(observeAppSettingsUseCase, errorReporter) {
        observeRecoverableAppSettings(
            observeAppSettingsUseCase = observeAppSettingsUseCase,
            errorReporter = errorReporter
        )
    }
    val loadedSettings by appSettingsFlow.collectAsState(initial = null)
    val appSettings = loadedSettings ?: AppSettings()
    val isDarkTheme = when (appSettings.theme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(appSettings.theme, isDarkTheme, onThemeChanged) {
        onThemeChanged?.invoke(appSettings.theme, isDarkTheme)
    }

    LaunchedEffect(loadedSettings?.language, onLanguageChanged) {
        loadedSettings?.language?.let { language ->
            onLanguageChanged?.invoke(language)
        }
    }

    BrutalTheme(darkTheme = isDarkTheme) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            SharedRootNavHost(
                initializeAppSettingsUseCase = initializeAppSettingsUseCase,
                observeAppSettingsUseCase = observeAppSettingsUseCase,
                setIntroShownUseCase = setIntroShownUseCase,
                setOnboardingCompletedUseCase = setOnboardingCompletedUseCase,
                isDarkTheme = isDarkTheme,
                homeContent = { homeContent(isDarkTheme) },
                modifier = Modifier.fillMaxSize(),
                errorReporter = errorReporter
            )
        }
    }
}

@Suppress("TooGenericExceptionCaught")
internal fun observeRecoverableAppSettings(
    observeAppSettingsUseCase: ObserveAppSettingsUseCase,
    errorReporter: SharedErrorReporter = NoOpSharedErrorReporter,
    initialRetryDelayMillis: Long = SETTINGS_INITIAL_RETRY_DELAY_MILLIS,
    maxRetryDelayMillis: Long = SETTINGS_MAX_RETRY_DELAY_MILLIS
): Flow<AppSettings> = flow {
    var retryDelayMillis = initialRetryDelayMillis
    while (true) {
        try {
            observeAppSettingsUseCase().collect { settings ->
                retryDelayMillis = initialRetryDelayMillis
                emit(settings)
            }
            break
        } catch (cancellationException: CancellationException) {
            throw cancellationException
        } catch (error: Throwable) {
            errorReporter.recordException(error)
            if (retryDelayMillis > 0L) {
                delay(retryDelayMillis)
                retryDelayMillis = (retryDelayMillis * 2).coerceAtMost(maxRetryDelayMillis)
            }
        }
    }
}

private const val SETTINGS_INITIAL_RETRY_DELAY_MILLIS = 1_000L
private const val SETTINGS_MAX_RETRY_DELAY_MILLIS = 5_000L
