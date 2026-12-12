package software.mazur.qrezzy.data.database.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.buildQrezzyDatabase
import software.mazur.qrezzy.data.database.createQrezzyDatabaseBuilder
import software.mazur.qrezzy.data.database.dao.AppSettingsDao
import software.mazur.qrezzy.data.database.dao.QrDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideQrezzyDatabase(@ApplicationContext context: Context): QrezzyDatabase =
        buildQrezzyDatabase(createQrezzyDatabaseBuilder(context))

    @Provides
    fun provideQrDao(database: QrezzyDatabase): QrDao = database.qrDao()

    @Provides
    fun provideAppSettingsDao(database: QrezzyDatabase): AppSettingsDao = database.appSettingsDao()
}
