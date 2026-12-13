package software.mazur.qrezzy.data.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import software.mazur.qrezzy.data.qr.repository.QrRepositoryImpl
import software.mazur.qrezzy.data.settings.repository.AppSettingsRepositoryImpl
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

@RunWith(AndroidJUnit4::class)
class QrezzyDatabaseAndroidUpgradeTest {
    @Test
    fun shouldPreserveHistoryAndSettingsWhenReopeningLegacyAndroidV4DatabaseInRoomKmp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        deleteExistingDatabase(context)

        try {
            seedLegacyAndroidV4Database(context)

            val database = buildQrezzyDatabase(createQrezzyDatabaseBuilder(context, TEST_DATABASE_NAME))
            try {
                val qrRepository = QrRepositoryImpl(database.qrDao())
                val settingsRepository = AppSettingsRepositoryImpl(database.appSettingsDao())

                val items = qrRepository.observeAll().first()
                assertEquals(1, items.size)
                assertEquals(7L, items.first().id)
                assertEquals("https://qrezzy.app", items.first().content)
                assertTrue(items.first().isFavorite)
                assertEquals(QrPatternStyle.DOTS, items.first().style.patternStyle)
                assertEquals(QrErrorCorrection.HIGH, items.first().style.errorCorrection)

                assertEquals(
                    AppSettings(
                        onboardingCompleted = true,
                        introShown = true,
                        language = AppLanguage.POLISH,
                        theme = AppTheme.DARK,
                        autoSaveScans = true,
                        vibrationEnabled = false,
                        historyLimit = HistoryLimit.ITEMS_500
                    ),
                    settingsRepository.observeSettings().first()
                )

                val savedId = qrRepository.save(
                    Qr(
                        type = QrType.TEXT,
                        source = QrSource.GENERATED,
                        content = "Added after KMP upgrade",
                        createdAt = 1700000010000L
                    )
                )
                settingsRepository.setTheme(AppTheme.LIGHT)

                assertEquals(2, qrRepository.getCount())
                assertEquals("Added after KMP upgrade", qrRepository.getById(savedId)?.content)
                assertEquals(AppTheme.LIGHT, settingsRepository.observeSettings().first().theme)
            } finally {
                database.close()
            }
        } finally {
            deleteExistingDatabase(context)
        }
    }

    @Test
    fun shouldKeepIntroUnshownWhenMigratingV4DatabaseWithoutCompletedOnboarding() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        deleteExistingDatabase(context)

        try {
            seedLegacyAndroidV4Database(context = context, onboardingCompleted = false)

            val database = buildQrezzyDatabase(createQrezzyDatabaseBuilder(context, TEST_DATABASE_NAME))
            try {
                val settingsRepository = AppSettingsRepositoryImpl(database.appSettingsDao())
                val settings = settingsRepository.observeSettings().first()
                assertFalse(settings.onboardingCompleted)
                assertFalse(settings.introShown)

                settingsRepository.setIntroShown(true)

                val updated = settingsRepository.observeSettings().first()
                assertTrue(updated.introShown)
                assertFalse(updated.onboardingCompleted)
            } finally {
                database.close()
            }
        } finally {
            deleteExistingDatabase(context)
        }
    }

    @Test
    fun shouldMigrateLegacyAndroidV1DatabaseThroughV5InRoomKmp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        deleteExistingDatabase(context)

        try {
            seedLegacyAndroidDatabase(context = context, version = 1) { db ->
                db.execSQL(
                    """CREATE TABLE qr (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        source TEXT NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """INSERT INTO qr (id, source, type, content, createdAt)
                        VALUES (1, 'SCANNED', 'URL', 'https://qrezzy.app', 1700000000000)
                    """.trimIndent()
                )
            }

            val database = buildQrezzyDatabase(createQrezzyDatabaseBuilder(context, TEST_DATABASE_NAME))
            try {
                val items = QrRepositoryImpl(database.qrDao()).observeAll().first()
                assertEquals(1, items.size)
                assertEquals("https://qrezzy.app", items.first().content)
                assertEquals(AppSettings(), AppSettingsRepositoryImpl(database.appSettingsDao()).observeSettings().first())
            } finally {
                database.close()
            }
        } finally {
            deleteExistingDatabase(context)
        }
    }

    private fun seedLegacyAndroidV4Database(context: Context, onboardingCompleted: Boolean = true) {
        seedLegacyAndroidDatabase(context = context, version = 4) { db ->
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS `qr` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `source` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `content` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `isFavorite` INTEGER NOT NULL,
                    `qrColor` INTEGER NOT NULL,
                    `backgroundColor` INTEGER NOT NULL,
                    `patternStyle` TEXT NOT NULL,
                    `errorCorrection` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS `app_settings` (
                    `id` INTEGER NOT NULL,
                    `onboardingCompleted` INTEGER NOT NULL,
                    `language` TEXT NOT NULL,
                    `theme` TEXT NOT NULL,
                    `autoSaveScans` INTEGER NOT NULL,
                    `vibrationEnabled` INTEGER NOT NULL,
                    `historyLimit` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            db.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '224ec4c7ad8b8efba4ea961c13e0db70')"
            )
            db.execSQL(
                """INSERT INTO qr (
                    id, source, type, content, createdAt, isFavorite,
                    qrColor, backgroundColor, patternStyle, errorCorrection
                ) VALUES (
                    7, 'SCANNED', 'URL', 'https://qrezzy.app', 1700000007000, 1,
                    4279308561, 4294967295, 'DOTS', 'HIGH'
                )
                """.trimIndent()
            )
            val onboardingValue = if (onboardingCompleted) 1 else 0
            db.execSQL(
                """INSERT INTO app_settings (
                    id, onboardingCompleted, language, theme,
                    autoSaveScans, vibrationEnabled, historyLimit
                ) VALUES (1, $onboardingValue, 'POLISH', 'DARK', 1, 0, 'ITEMS_500')
                """.trimIndent()
            )
        }
    }

    private fun seedLegacyAndroidDatabase(context: Context, version: Int, onCreateSql: (SupportSQLiteDatabase) -> Unit) {
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(TEST_DATABASE_NAME)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        onCreateSql(db)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }
            )
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        helper.setWriteAheadLoggingEnabled(true)
        helper.writableDatabase.close()
        helper.close()
    }

    private fun deleteExistingDatabase(context: Context) {
        context.deleteDatabase(TEST_DATABASE_NAME)
    }

    private companion object {
        const val TEST_DATABASE_NAME = "qrezzy_upgrade_test.db"
    }
}
