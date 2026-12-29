package software.mazur.qrezzy.data.database.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.dao.AppSettingsDao
import software.mazur.qrezzy.data.database.dao.QrDao

@BindingContainer
@ContributesTo(AppScope::class)
object SharedDatabaseProviders {
    @Provides
    fun provideQrDao(database: QrezzyDatabase): QrDao = database.qrDao()

    @Provides
    fun provideAppSettingsDao(database: QrezzyDatabase): AppSettingsDao = database.appSettingsDao()
}
