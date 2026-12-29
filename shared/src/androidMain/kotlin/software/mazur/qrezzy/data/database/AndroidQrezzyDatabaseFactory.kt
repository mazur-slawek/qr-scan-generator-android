package software.mazur.qrezzy.data.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun createQrezzyDatabaseBuilder(
    context: Context,
    databaseName: String = QrezzyDatabase.DATABASE_NAME
): RoomDatabase.Builder<QrezzyDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(databaseName)
    return Room.databaseBuilder<QrezzyDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}
