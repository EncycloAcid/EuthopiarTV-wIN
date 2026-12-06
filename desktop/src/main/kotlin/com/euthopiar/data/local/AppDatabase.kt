package com.euthopiar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import java.io.File

/**
 * Desktop build of the Room database. Same entities, DAOs, version and migrations as the
 * Android TV app; stored in the per-user app data directory through the bundled SQLite driver.
 */
@Database(
    entities = [WatchlistEntity::class, PlaybackHistoryEntity::class, TopTenEntity::class, DownloadAuthContextEntity::class],
    version = 8,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun topTenDao(): TopTenDao
    abstract fun downloadAuthContextDao(): DownloadAuthContextDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE playback_history ADD COLUMN isDirty INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE playback_history ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE playback_history ADD COLUMN clientUpdatedAtMs INTEGER NOT NULL DEFAULT 0")

                connection.execSQL("ALTER TABLE watchlist ADD COLUMN isDirty INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE watchlist ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE watchlist ADD COLUMN clientUpdatedAtMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: run {
                    val dbFile = File(context.getDatabasePath("euthopiar_database").absolutePath)
                    dbFile.parentFile?.mkdirs()
                    Room.databaseBuilder<AppDatabase>(name = dbFile.absolutePath)
                        .setDriver(BundledSQLiteDriver())
                        .setQueryCoroutineContext(Dispatchers.IO)
                        .addMigrations(MIGRATION_7_8)
                        .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4, 5, 6)
                        .fallbackToDestructiveMigration(true)
                        .build()
                }.also { instance = it }
            }
        }
    }
}
