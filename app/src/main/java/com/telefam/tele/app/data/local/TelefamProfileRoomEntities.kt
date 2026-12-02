package com.telefam.tele.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "telefam_cached_profiles")
data class TelefamProfileEntity(
    @PrimaryKey val userId: String,
    val encryptedProfileJson: String,
    val syncStatus: String,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_pending_sync_ops")
data class TelefamPendingSyncEntity(
    @PrimaryKey val opId: String,
    val userId: String,
    val opType: String,
    val encryptedPayloadJson: String,
    val createdAtMs: Long,
    val attemptCount: Int = 0
)

@Entity(tableName = "telefam_cached_contacts", primaryKeys = ["viewerUserId", "userId"])
data class TelefamCachedContactEntity(
    val viewerUserId: String,
    val userId: String,
    val encryptedContactJson: String,
    val displayOrder: Int,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_cached_settings")
data class TelefamUserSettingsEntity(
    @PrimaryKey val userId: String,
    val encryptedSettingsJson: String,
    val updatedAtMs: Long
)
