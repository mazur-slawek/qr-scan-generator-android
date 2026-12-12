package software.mazur.qrezzy.data.database

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

fun createQrezzyDatabaseBuilder(databaseDirectoryPath: String = defaultIosDatabaseDirectoryPath()): RoomDatabase.Builder<QrezzyDatabase> {
    val dbFilePath = "${databaseDirectoryPath.trimEnd('/')}/${QrezzyDatabase.DATABASE_NAME}"
    return Room.databaseBuilder<QrezzyDatabase>(name = dbFilePath)
}

@OptIn(ExperimentalForeignApi::class)
internal fun defaultIosDatabaseDirectoryPath(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    return requireNotNull(documentDirectory?.path)
}
