package software.mazur.qrezzy.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraph
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import software.mazur.qrezzy.data.database.QrezzyDatabase
import software.mazur.qrezzy.data.database.buildQrezzyDatabase
import software.mazur.qrezzy.data.database.createQrezzyDatabaseBuilder
import software.mazur.qrezzy.domain.common.TimeProvider
import software.mazur.qrezzy.domain.qr.repository.QrRepository
import software.mazur.qrezzy.domain.settings.repository.AppSettingsRepository

@DependencyGraph(AppScope::class)
interface IosAppGraph {
    val qrRepository: QrRepository
    val appSettingsRepository: AppSettingsRepository

    @Provides
    @SingleIn(AppScope::class)
    fun provideQrezzyDatabase(): QrezzyDatabase = buildQrezzyDatabase(createQrezzyDatabaseBuilder())

    @Provides
    @SingleIn(AppScope::class)
    fun provideTimeProvider(): TimeProvider = object : TimeProvider {
        override fun nowMillis(): Long = (NSDate().timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000.0
    }
}

fun createIosAppGraph(): IosAppGraph = createGraph<IosAppGraph>()
