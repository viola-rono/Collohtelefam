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
        TelefamUserSettingsEntity::class,
        TelefamE2eeStateEntity::class,
        TelefamChatConversationEntity::class,
        TelefamChatMessageEntity::class,
        TelefamCachedStickerEntity::class,
        TelefamVerifiedSafetyEntity::class,
        TelefamProblemTicketEntity::class
    ],
    version = 5,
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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_e2ee_state` (
                        `userId` TEXT NOT NULL,
                        `encryptedStateJson` TEXT NOT NULL,
                        `registrationId` INTEGER NOT NULL,
                        `deviceId` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_chat_conversations` (
                        `ownerUserId` TEXT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `peerUserId` TEXT NOT NULL,
                        `encryptedSummaryJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerUserId`, `conversationId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_chat_messages` (
                        `ownerUserId` TEXT NOT NULL,
                        `messageId` TEXT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `peerUserId` TEXT NOT NULL,
                        `encryptedMessageJson` TEXT NOT NULL,
                        `contentKind` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `expiresAtMs` INTEGER,
                        PRIMARY KEY(`ownerUserId`, `messageId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_cached_stickers` (
                        `stickerId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `mood` TEXT NOT NULL,
                        `emoji` TEXT NOT NULL,
                        `mediaUrl` TEXT NOT NULL,
                        `previewUrl` TEXT NOT NULL,
                        `cacheKey` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`stickerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_verified_safety` (
                        `ownerUserId` TEXT NOT NULL,
                        `peerUserId` TEXT NOT NULL,
                        `encryptedSafetyJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerUserId`, `peerUserId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `telefam_problem_tickets` (
                        `ownerUserId` TEXT NOT NULL,
                        `ticketId` TEXT NOT NULL,
                        `encryptedTicketJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerUserId`, `ticketId`)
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
