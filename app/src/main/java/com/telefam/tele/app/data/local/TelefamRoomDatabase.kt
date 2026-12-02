package com.telefam.tele.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TelefamProfileEntity::class,
        TelefamPendingSyncEntity::class,
        TelefamCachedContactEntity::class,
        TelefamUserSettingsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TelefamRoomDatabase : RoomDatabase() {
    abstract fun profileDao(): TelefamProfileDao

    companion object {
        @Volatile
        private var instance: TelefamRoomDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_cached_contacts` (
                        `viewerUserId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `encryptedContactJson` TEXT NOT NULL,
                        `displayOrder` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`viewerUserId`, `userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_cached_settings` (
                        `userId` TEXT NOT NULL,
                        `encryptedSettingsJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TelefamRoomDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TelefamRoomDatabase::class.java,
                    "telefam_encrypted_profile.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
