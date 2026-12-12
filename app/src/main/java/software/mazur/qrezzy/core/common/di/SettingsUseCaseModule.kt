package software.mazur.qrezzy.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import software.mazur.qrezzy.domain.qr.repository.QrRepository
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository
import software.mazur.qrezzy.domain.settings.usecase.CanSaveQrUseCase
import software.mazur.qrezzy.domain.settings.usecase.GetHistoryLimitStatusUseCase
import software.mazur.qrezzy.domain.settings.usecase.InitializeAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.ObserveAppSettingsUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppLanguageUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAppThemeUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetAutoSaveScansUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetHistoryLimitUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetOnboardingCompletedUseCase
import software.mazur.qrezzy.domain.settings.usecase.SetVibrationEnabledUseCase

@Module
@InstallIn(SingletonComponent::class)
object SettingsUseCaseModule {
    @Provides
    fun provideCanSaveQrUseCase(getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase): CanSaveQrUseCase =
        CanSaveQrUseCase(getHistoryLimitStatusUseCase)

    @Provides
    fun provideGetHistoryLimitStatusUseCase(
        qrRepository: QrRepository,
        observeAppSettingsUseCase: ObserveAppSettingsUseCase
    ): GetHistoryLimitStatusUseCase = GetHistoryLimitStatusUseCase(qrRepository, observeAppSettingsUseCase)

    @Provides
    fun provideInitializeAppSettingsUseCase(repository: AppSettingsRepository): InitializeAppSettingsUseCase =
        InitializeAppSettingsUseCase(repository)

    @Provides
    fun provideObserveAppSettingsUseCase(repository: AppSettingsRepository): ObserveAppSettingsUseCase =
        ObserveAppSettingsUseCase(repository)

    @Provides
    fun provideSetAppLanguageUseCase(repository: AppSettingsRepository): SetAppLanguageUseCase = SetAppLanguageUseCase(repository)

    @Provides
    fun provideSetAppThemeUseCase(repository: AppSettingsRepository): SetAppThemeUseCase = SetAppThemeUseCase(repository)

    @Provides
    fun provideSetAutoSaveScansUseCase(repository: AppSettingsRepository): SetAutoSaveScansUseCase = SetAutoSaveScansUseCase(repository)

    @Provides
    fun provideSetHistoryLimitUseCase(repository: AppSettingsRepository): SetHistoryLimitUseCase = SetHistoryLimitUseCase(repository)

    @Provides
    fun provideSetOnboardingCompletedUseCase(repository: AppSettingsRepository): SetOnboardingCompletedUseCase =
        SetOnboardingCompletedUseCase(repository)

    @Provides
    fun provideSetVibrationEnabledUseCase(repository: AppSettingsRepository): SetVibrationEnabledUseCase =
        SetVibrationEnabledUseCase(repository)
}
