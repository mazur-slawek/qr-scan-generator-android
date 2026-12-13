package software.mazur.qrezzy.data.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import software.mazur.qrezzy.data.qr.repository.QrRepositoryImpl
import software.mazur.qrezzy.data.settings.repository.AppSettingsRepositoryImpl
import software.mazur.qrezzy.domain.qr.model.Qr
import software.mazur.qrezzy.domain.qr.model.QrSource
import software.mazur.qrezzy.domain.qr.model.QrType
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle
import software.mazur.qrezzy.domain.settings.model.AppLanguage
import software.mazur.qrezzy.domain.settings.model.AppSettings
import software.mazur.qrezzy.domain.settings.model.AppTheme
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

@OptIn(ExperimentalForeignApi::class)
class IosQrezzyDatabaseUpgradeTest {
    @Test
    fun `should migrate v1 sqlite database to Room KMP v5 preserving history and default settings`() = runTest {
        val dbPath = newTempDbPath()
        try {
            BundledSQLiteDriver().open(dbPath).use { connection ->
                connection.execSQL("PRAGMA user_version = 1")
                connection.execSQL(
                    """CREATE TABLE qr (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        source TEXT NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """INSERT INTO qr (id, source, type, content, createdAt)
                        VALUES (1, 'SCANNED', 'URL', 'https://qrezzy.app', 1700000000000)
                    """.trimIndent()
                )
            }

            val database = buildQrezzyDatabase(Room.databaseBuilder<QrezzyDatabase>(name = dbPath))
            try {
                val qrRepository = QrRepositoryImpl(database.qrDao())
                val settingsRepository = AppSettingsRepositoryImpl(database.appSettingsDao())

                val items = qrRepository.observeAll().first()
                assertEquals(1, items.size)
                assertEquals("https://qrezzy.app", items.first().content)
                assertEquals(QrStyle(), items.first().style)
                assertEquals(AppSettings(), settingsRepository.observeSettings().first())
            } finally {
                database.close()
            }
        } finally {
            deleteDbFiles(dbPath)
        }
    }

    @Test
    fun `should migrate v2 and v3 sqlite databases to Room KMP v5 preserving favorites and custom styles`() = runTest {
        val dbPathV2 = newTempDbPath()
        val dbPathV3 = newTempDbPath()
        try {
            BundledSQLiteDriver().open(dbPathV2).use { connection ->
                connection.execSQL("PRAGMA user_version = 2")
                connection.execSQL(
                    """CREATE TABLE qr (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        source TEXT NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """INSERT INTO qr (id, source, type, content, createdAt, isFavorite)
                        VALUES (10, 'GENERATED', 'TEXT', 'Favorite v2', 1700000002000, 1)
                    """.trimIndent()
                )
            }

            BundledSQLiteDriver().open(dbPathV3).use { connection ->
                connection.execSQL("PRAGMA user_version = 3")
                connection.execSQL(
                    """CREATE TABLE qr (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        source TEXT NOT NULL,
                        type TEXT NOT NULL,
                        content TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        isFavorite INTEGER NOT NULL,
                        qrColor INTEGER NOT NULL,
                        backgroundColor INTEGER NOT NULL,
                        patternStyle TEXT NOT NULL,
                        errorCorrection TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """INSERT INTO qr (
                        id, source, type, content, createdAt, isFavorite,
                        qrColor, backgroundColor, patternStyle, errorCorrection
                    ) VALUES (
                        11, 'SCANNED', 'EMAIL', 'mailto:hi@qrezzy.app', 1700000003000, 1,
                        4279308561, 4294967295, 'DOTS', 'HIGH'
                    )
                    """.trimIndent()
                )
            }

            val databaseV2 = buildQrezzyDatabase(Room.databaseBuilder<QrezzyDatabase>(name = dbPathV2))
            try {
                val items = QrRepositoryImpl(databaseV2.qrDao()).observeAll().first()
                assertEquals(1, items.size)
                assertTrue(items.first().isFavorite)
                assertEquals(QrStyle(), items.first().style)
                assertEquals(AppSettings(), AppSettingsRepositoryImpl(databaseV2.appSettingsDao()).observeSettings().first())
            } finally {
                databaseV2.close()
            }

            val databaseV3 = buildQrezzyDatabase(Room.databaseBuilder<QrezzyDatabase>(name = dbPathV3))
            try {
                val items = QrRepositoryImpl(databaseV3.qrDao()).observeAll().first()
                assertEquals(1, items.size)
                assertEquals(QrPatternStyle.DOTS, items.first().style.patternStyle)
                assertEquals(QrErrorCorrection.HIGH, items.first().style.errorCorrection)
                assertEquals(AppSettings(), AppSettingsRepositoryImpl(databaseV3.appSettingsDao()).observeSettings().first())
            } finally {
                databaseV3.close()
            }
        } finally {
            deleteDbFiles(dbPathV2)
            deleteDbFiles(dbPathV3)
        }
    }

    @Test
    fun `should migrate v4 WAL database to v5 preserving data marking returning user intro shown and persisting writes`() = runTest {
        val dbPath = newTempDbPath()
        try {
            BundledSQLiteDriver().open(dbPath).use { connection ->
                connection.execSQL("PRAGMA journal_mode = WAL")
                connection.execSQL("PRAGMA user_version = 4")
                connection.execSQL(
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
                connection.execSQL(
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
                connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                connection.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '224ec4c7ad8b8efba4ea961c13e0db70')"
                )
                connection.execSQL(
                    """INSERT INTO qr (
                        id, source, type, content, createdAt, isFavorite,
                        qrColor, backgroundColor, patternStyle, errorCorrection
                    ) VALUES (
                        5, 'GENERATED', 'WIFI', 'WIFI:T:WPA;S:QREZZY;P:pass;;', 1700000005000, 1,
                        4279308561, 4294967295, 'ROUNDED', 'HIGH'
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    """INSERT INTO app_settings (
                        id, onboardingCompleted, language, theme,
                        autoSaveScans, vibrationEnabled, historyLimit
                    ) VALUES (1, 1, 'SYSTEM', 'DARK', 1, 0, 'ITEMS_500')
                    """.trimIndent()
                )
            }

            val database = buildQrezzyDatabase(Room.databaseBuilder<QrezzyDatabase>(name = dbPath))
            try {
                val qrRepository = QrRepositoryImpl(database.qrDao())
                val settingsRepository = AppSettingsRepositoryImpl(database.appSettingsDao())

                val existingItems = qrRepository.observeAll().first()
                assertEquals(1, existingItems.size)
                assertEquals(5L, existingItems.first().id)
                assertTrue(existingItems.first().isFavorite)
                assertEquals(QrPatternStyle.ROUNDED, existingItems.first().style.patternStyle)
                assertEquals(QrErrorCorrection.HIGH, existingItems.first().style.errorCorrection)

                val existingSettings = settingsRepository.observeSettings().first()
                assertEquals(
                    AppSettings(
                        onboardingCompleted = true,
                        introShown = true,
                        language = AppLanguage.ENGLISH,
                        theme = AppTheme.DARK,
                        autoSaveScans = true,
                        vibrationEnabled = false,
                        historyLimit = HistoryLimit.ITEMS_500
                    ),
                    existingSettings
                )

                val insertedId = qrRepository.save(
                    Qr(
                        type = QrType.TEXT,
                        source = QrSource.GENERATED,
                        content = "Persisted after upgrade",
                        createdAt = 1700000009000L
                    )
                )
                settingsRepository.setLanguage(AppLanguage.POLISH)

                assertEquals(2, qrRepository.getCount())
                assertEquals("Persisted after upgrade", qrRepository.getById(insertedId)?.content)
                assertEquals(AppLanguage.POLISH, settingsRepository.observeSettings().first().language)
            } finally {
                database.close()
            }
        } finally {
            deleteDbFiles(dbPath)
        }
    }

    @Test
    fun `should migrate v4 database without completed onboarding keeping intro unshown until persisted`() = runTest {
        val dbPath = newTempDbPath()
        try {
            BundledSQLiteDriver().open(dbPath).use { connection ->
                connection.execSQL("PRAGMA user_version = 4")
                connection.execSQL(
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
                connection.execSQL(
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
                connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
                connection.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '224ec4c7ad8b8efba4ea961c13e0db70')"
                )
                connection.execSQL(
                    """INSERT INTO app_settings (
                        id, onboardingCompleted, language, theme,
                        autoSaveScans, vibrationEnabled, historyLimit
                    ) VALUES (1, 0, 'ENGLISH', 'SYSTEM', 0, 1, 'ITEMS_200')
                    """.trimIndent()
                )
            }

            val database = buildQrezzyDatabase(Room.databaseBuilder<QrezzyDatabase>(name = dbPath))
            try {
                val settingsRepository = AppSettingsRepositoryImpl(database.appSettingsDao())
                val migrated = settingsRepository.observeSettings().first()
                assertFalse(migrated.onboardingCompleted)
                assertFalse(migrated.introShown)

                settingsRepository.setIntroShown(true)

                val updated = settingsRepository.observeSettings().first()
                assertTrue(updated.introShown)
                assertFalse(updated.onboardingCompleted)
            } finally {
                database.close()
            }
        } finally {
            deleteDbFiles(dbPath)
        }
    }

    private fun newTempDbPath(): String = "${NSTemporaryDirectory()}qrezzy_test_${NSUUID().UUIDString}.db"

    private fun deleteDbFiles(dbPath: String) {
        val fileManager = NSFileManager.defaultManager
        listOf(dbPath, "$dbPath-wal", "$dbPath-shm").forEach { path ->
            if (fileManager.fileExistsAtPath(path)) {
                fileManager.removeItemAtPath(path, null)
            }
        }
    }
}
