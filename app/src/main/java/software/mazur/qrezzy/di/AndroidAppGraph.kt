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
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.buildQrezzyDatabase
import software.mazur.qrezzy.data.database.createQrezzyDatabaseBuilder
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase

@DependencyGraph(AppScope::class)
interface AndroidAppGraph : ViewModelGraph {
    val crashReporter: CrashReporter
    val initializeAppSettingsUseCase: InitializeAppSettingsUseCase
    val observeAppSettingsUseCase: ObserveAppSettingsUseCase
    val setOnboardingCompletedUseCase: SetOnboardingCompletedUseCase
    val qrSharingService: QrSharingService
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
