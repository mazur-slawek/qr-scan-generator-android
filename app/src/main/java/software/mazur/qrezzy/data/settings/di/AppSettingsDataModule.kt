package software.mazur.qrezzy.data.settings.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import software.mazur.qrezzy.data.database.dao.AppSettingsDao
import software.mazur.qrezzy.data.settings.repository.AppSettingsRepositoryImpl
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

@Module
@InstallIn(SingletonComponent::class)
object AppSettingsDataModule {
    @Provides
    @Singleton
    fun provideAppSettingsRepository(dao: AppSettingsDao): AppSettingsRepository = AppSettingsRepositoryImpl(dao)
}
