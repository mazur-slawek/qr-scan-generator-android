package software.mazur.qrezzy.di

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import software.mazur.qrezzy.QrezzyApplication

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
        assertNotNull(appGraph.setIntroShownUseCase)
        assertNotNull(appGraph.setOnboardingCompletedUseCase)
        assertNotNull(appGraph.setAppLanguageUseCase)
        assertNotNull(appGraph.setAppThemeUseCase)
        assertNotNull(appGraph.setAutoSaveScansUseCase)
        assertNotNull(appGraph.setVibrationEnabledUseCase)
        assertNotNull(appGraph.setHistoryLimitUseCase)
        assertNotNull(appGraph.canSaveQrUseCase)
        assertNotNull(appGraph.getHistoryLimitStatusUseCase)
        assertNotNull(appGraph.getHistorySummaryUseCase)
        assertNotNull(appGraph.clearHistoryUseCase)
        assertNotNull(appGraph.createGeneratedQrUseCase)
        assertNotNull(appGraph.createScannedQrUseCase)
        assertNotNull(appGraph.saveQrUseCase)
        assertNotNull(appGraph.observeQrItemsUseCase)
        assertNotNull(appGraph.getQrByIdUseCase)
        assertNotNull(appGraph.deleteQrItemsUseCase)
        assertNotNull(appGraph.toggleQrFavoriteUseCase)
        assertNotNull(appGraph.updateQrStyleUseCase)
        assertNotNull(appGraph.qrBitmapGenerator)
        assertNotNull(appGraph.qrImageDecoder)
        assertNotNull(appGraph.qrSharingService)
        assertNotNull(appGraph.localeManager)
        assertNotNull(appGraph.vibrationService)
        assertNotNull(appGraph.metroViewModelFactory)
    }
}
