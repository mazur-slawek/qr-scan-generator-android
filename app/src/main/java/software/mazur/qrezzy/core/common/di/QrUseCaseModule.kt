package software.mazur.qrezzy.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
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

@Module
@InstallIn(SingletonComponent::class)
object QrUseCaseModule {
    @Provides
    fun provideClearHistoryUseCase(repository: QrRepository): ClearHistoryUseCase = ClearHistoryUseCase(repository)

    @Provides
    fun provideCreateGeneratedQrUseCase(timeProvider: TimeProvider): CreateGeneratedQrUseCase = CreateGeneratedQrUseCase(timeProvider)

    @Provides
    fun provideCreateScannedQrUseCase(timeProvider: TimeProvider): CreateScannedQrUseCase = CreateScannedQrUseCase(timeProvider)

    @Provides
    fun provideDeleteQrItemsUseCase(repository: QrRepository): DeleteQrItemsUseCase = DeleteQrItemsUseCase(repository)

    @Provides
    fun provideGetHistorySummaryUseCase(repository: QrRepository): GetHistorySummaryUseCase = GetHistorySummaryUseCase(repository)

    @Provides
    fun provideGetQrByIdUseCase(repository: QrRepository): GetQrByIdUseCase = GetQrByIdUseCase(repository)

    @Provides
    fun provideObserveQrItemsUseCase(repository: QrRepository): ObserveQrItemsUseCase = ObserveQrItemsUseCase(repository)

    @Provides
    fun provideSaveQrUseCase(repository: QrRepository): SaveQrUseCase = SaveQrUseCase(repository)

    @Provides
    fun provideToggleQrFavoriteUseCase(repository: QrRepository): ToggleQrFavoriteUseCase = ToggleQrFavoriteUseCase(repository)

    @Provides
    fun provideUpdateQrStyleUseCase(repository: QrRepository): UpdateQrStyleUseCase = UpdateQrStyleUseCase(repository)
}
