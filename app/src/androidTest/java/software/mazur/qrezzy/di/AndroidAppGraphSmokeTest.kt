package software.mazur.qrezzy.di

import androidx.lifecycle.viewmodel.CreationExtras
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import software.mazur.qrezzy.QrezzyApplication
import software.mazur.qrezzy.feature.generator.GeneratorViewModel
import software.mazur.qrezzy.feature.scanner.ScannerViewModel

@RunWith(AndroidJUnit4::class)
class AndroidAppGraphSmokeTest {
    @Test
    fun shouldResolveAppGraphAndInstantiateAllViewModels() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as QrezzyApplication
        val appGraph = application.appGraph

        assertNotNull(appGraph.crashReporter)
        assertNotNull(appGraph.initializeAppSettingsUseCase)
        assertNotNull(appGraph.observeAppSettingsUseCase)
        assertNotNull(appGraph.setOnboardingCompletedUseCase)
        assertNotNull(appGraph.setAppLanguageUseCase)
        assertNotNull(appGraph.setAppThemeUseCase)
        assertNotNull(appGraph.setAutoSaveScansUseCase)
        assertNotNull(appGraph.setVibrationEnabledUseCase)
        assertNotNull(appGraph.setHistoryLimitUseCase)
        assertNotNull(appGraph.getHistoryLimitStatusUseCase)
        assertNotNull(appGraph.getHistorySummaryUseCase)
        assertNotNull(appGraph.clearHistoryUseCase)
        assertNotNull(appGraph.observeQrItemsUseCase)
        assertNotNull(appGraph.getQrByIdUseCase)
        assertNotNull(appGraph.deleteQrItemsUseCase)
        assertNotNull(appGraph.toggleQrFavoriteUseCase)
        assertNotNull(appGraph.updateQrStyleUseCase)
        assertNotNull(appGraph.qrBitmapGenerator)
        assertNotNull(appGraph.qrSharingService)
        assertNotNull(appGraph.localeManager)
        assertNotNull(appGraph.vibrationService)

        val factory = appGraph.metroViewModelFactory
        instrumentation.runOnMainSync {
            assertNotNull(factory.create(ScannerViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(GeneratorViewModel::class, CreationExtras.Empty))
        }
    }
}
