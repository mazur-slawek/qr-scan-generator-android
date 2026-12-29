package software.mazur.qrezzy.di

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import software.mazur.qrezzy.core.common.crash.CrashReporter
import software.mazur.qrezzy.core.common.sharing.QrSharingService
import software.mazur.qrezzy.core.common.vibration.VibrationService
import software.mazur.qrezzy.core.localization.QrezzyLocaleManager
import software.mazur.qrezzy.core.qr.decoder.QrImageDecoder
import software.mazur.qrezzy.core.qr.renderer.QrBitmapGenerator
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.buildQrezzyDatabase
import software.mazur.qrezzy.data.database.createQrezzyDatabaseBuilder
import software.mazur.qrezzy.domain.qr.usecase.ClearHistoryUseCase
import software.mazur.qrezzy.domain.qr.usecase.CreateGeneratedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.CreateScannedQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.DeleteQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetHistorySummaryUseCase
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase
import software.mazur.qrezzy.domain.qr.usecase.ToggleQrFavoriteUseCase
import software.mazur.qrezzy.domain.qr.usecase.UpdateQrStyleUseCase
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppLanguageUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppThemeUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAutoSaveScansUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetHistoryLimitUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetIntroShownUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetVibrationEnabledUseCase

@DependencyGraph(AppScope::class)
interface AndroidAppGraph : ViewModelGraph {
    val crashReporter: CrashReporter
    val initializeAppSettingsUseCase: InitializeAppSettingsUseCase
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase
    val setIntroShownUseCase: SetIntroShownUseCase
    val setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase
    val setAppLanguageUseCase: SetAppLanguageUseCase
    val setAppThemeUseCase: SetAppThemeUseCase
    val setAutoSaveScansUseCase: SetAutoSaveScansUseCase
    val setVibrationEnabledUseCase: SetVibrationEnabledUseCase
    val setHistoryLimitUseCase: SetHistoryLimitUseCase
    val canSaveQrUseCase: CanSaveQrUseCase
    val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase
    val getHistorySummaryUseCase: GetHistorySummaryUseCase
    val clearHistoryUseCase: ClearHistoryUseCase
    val createGeneratedQrUseCase: CreateGeneratedQrUseCase
    val createScannedQrUseCase: CreateScannedQrUseCase
    val saveQrUseCase: SaveQrUseCase
    val observeQrItemsUseCase: ObserveQrItemsUseCase
    val getQrByIdUseCase: GetQrByIdUseCase
    val deleteQrItemsUseCase: DeleteQrItemsUseCase
    val toggleQrFavoriteUseCase: ToggleQrFavoriteUseCase
    val updateQrStyleUseCase: UpdateQrStyleUseCase
    val qrBitmapGenerator: QrBitmapGenerator
    val qrImageDecoder: QrImageDecoder
    val qrSharingService: QrSharingService
    val localeManager: QrezzyLocaleManager
    val vibrationService: VibrationService
    override val metroViewModelFactory: MetroViewModelFactory

    @Provides
    @SingleIn(AppScope::class)
    fun provideQrezzyDatabase(applicationContext: Context): QrezzyDatabase =
        buildQrezzyDatabase(createQrezzyDatabaseBuilder(applicationContext))

    @DependencyGraph.Factory
    interface Factory {
        fun create(@Provides applicationContext: Context): AndroidAppGraph
    }
}
