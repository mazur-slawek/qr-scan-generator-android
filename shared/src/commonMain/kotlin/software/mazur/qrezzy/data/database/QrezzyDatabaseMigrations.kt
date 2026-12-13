package software.mazur.qrezzy.data.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import software.mazur.qrezzy.domain.qr.model.style.QrStyleDefaults

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("""ALTER TABLE qr ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0 """.trimIndent())
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """ALTER TABLE qr ADD COLUMN qrColor INTEGER NOT NULL DEFAULT ${QrStyleDefaults.QR_COLOR}""".trimIndent()
        )
        connection.execSQL(
            """ALTER TABLE qr ADD COLUMN backgroundColor INTEGER NOT NULL DEFAULT ${QrStyleDefaults.BACKGROUND_COLOR}""".trimIndent()
        )
        connection.execSQL(
            """ALTER TABLE qr ADD COLUMN patternStyle TEXT NOT NULL DEFAULT 'SQUARE'""".trimIndent()
        )
        connection.execSQL(
            """ALTER TABLE qr ADD COLUMN errorCorrection TEXT NOT NULL DEFAULT 'MEDIUM'""".trimIndent()
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """CREATE TABLE IF NOT EXISTS app_settings (
            id INTEGER NOT NULL PRIMARY KEY,
            onboardingCompleted INTEGER NOT NULL DEFAULT 0,
            language TEXT NOT NULL DEFAULT 'ENGLISH',
            theme TEXT NOT NULL DEFAULT 'SYSTEM',
            autoSaveScans INTEGER NOT NULL DEFAULT 0,
            vibrationEnabled INTEGER NOT NULL DEFAULT 1,
            historyLimit TEXT NOT NULL DEFAULT 'ITEMS_200')
            """.trimIndent()
        )
        connection.execSQL(
            """INSERT OR IGNORE INTO app_settings (
            id, onboardingCompleted, language, theme, autoSaveScans, vibrationEnabled, historyLimit) VALUES (
            1, 0, 'ENGLISH', 'SYSTEM', 0, 1, 'ITEMS_200')
            """.trimIndent()
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """ALTER TABLE app_settings ADD COLUMN introShown INTEGER NOT NULL DEFAULT 0""".trimIndent()
        )
        connection.execSQL(
            """UPDATE app_settings SET introShown = 1 WHERE onboardingCompleted = 1""".trimIndent()
        )
    }
}
