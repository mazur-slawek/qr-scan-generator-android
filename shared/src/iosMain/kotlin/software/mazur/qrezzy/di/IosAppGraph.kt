package software.mazur.qrezzy.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.buildQrezzyDatabase
import software.mazur.qrezzy.data.database.createQrezzyDatabaseBuilder
import software.mazur.qrezzy.data.database.defaultIosDatabaseDirectoryPath
import software.mazur.qrezzy.domain.common.TimeProvider
import software.mazur.qrezzy.domain.qr.repository.QrRepository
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
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository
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
interface IosAppGraph {
    val qrRepository: QrRepository
    val appSettingsRepository: AppSettingsRepository
    val database: QrezzyDatabase
    val observeQrItemsUseCase: ObserveQrItemsUseCase
    val getQrByIdUseCase: GetQrByIdUseCase
    val createGeneratedQrUseCase: CreateGeneratedQrUseCase
    val createScannedQrUseCase: CreateScannedQrUseCase
    val saveQrUseCase: SaveQrUseCase
    val deleteQrItemsUseCase: DeleteQrItemsUseCase
    val toggleQrFavoriteUseCase: ToggleQrFavoriteUseCase
    val updateQrStyleUseCase: UpdateQrStyleUseCase
    val getHistorySummaryUseCase: GetHistorySummaryUseCase
    val clearHistoryUseCase: ClearHistoryUseCase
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

    @Provides
    @SingleIn(AppScope::class)
    fun provideQrezzyDatabase(databaseDirectory: IosDatabaseDirectory): QrezzyDatabase =
        buildQrezzyDatabase(createQrezzyDatabaseBuilder(databaseDirectory.path))

    @Provides
    @SingleIn(AppScope::class)
    fun provideTimeProvider(): TimeProvider = object : TimeProvider {
        override fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()
    }

    @DependencyGraph.Factory
    interface Factory {
        fun create(@Provides databaseDirectory: IosDatabaseDirectory): IosAppGraph
    }
}

private const val MILLIS_PER_SECOND = 1_000.0

data class IosDatabaseDirectory(val path: String)

fun createIosAppGraph(): IosAppGraph = createIosAppGraph(defaultIosDatabaseDirectoryPath())

internal fun createIosAppGraph(databaseDirectoryPath: String): IosAppGraph =
    createGraphFactory<IosAppGraph.Factory>().create(IosDatabaseDirectory(databaseDirectoryPath))
