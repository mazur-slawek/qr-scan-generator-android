package software.mazur.qrezzy.data.qr.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import software.mazur.qrezzy.data.database.dao.QrDao
import software.mazur.qrezzy.data.qr.repository.QrRepositoryImpl
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Module
@InstallIn(SingletonComponent::class)
object QrDataModule {
    @Provides
    @Singleton
    fun provideQrRepository(qrDao: QrDao): QrRepository = QrRepositoryImpl(qrDao)
}
