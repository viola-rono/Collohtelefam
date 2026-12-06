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

@Entity(tableName = "telefam_e2ee_state")
data class TelefamE2eeStateEntity(
    @PrimaryKey val userId: String,
    val encryptedStateJson: String,
    val registrationId: Int,
    val deviceId: Int,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_chat_conversations", primaryKeys = ["ownerUserId", "conversationId"])
data class TelefamChatConversationEntity(
    val ownerUserId: String,
    val conversationId: String,
    val peerUserId: String,
    val encryptedSummaryJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_chat_messages", primaryKeys = ["ownerUserId", "messageId"])
data class TelefamChatMessageEntity(
    val ownerUserId: String,
    val messageId: String,
    val conversationId: String,
    val peerUserId: String,
    val encryptedMessageJson: String,
    val contentKind: String,
    val createdAtMs: Long,
    val expiresAtMs: Long? = null
)

@Entity(tableName = "telefam_cached_stickers")
data class TelefamCachedStickerEntity(
    @PrimaryKey val stickerId: String,
    val category: String,
    val title: String,
    val mood: String,
    val emoji: String,
    val mediaUrl: String,
    val previewUrl: String,
    val cacheKey: String,
    val sortOrder: Int,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_verified_safety", primaryKeys = ["ownerUserId", "peerUserId"])
data class TelefamVerifiedSafetyEntity(
    val ownerUserId: String,
    val peerUserId: String,
    val encryptedSafetyJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "telefam_problem_tickets", primaryKeys = ["ownerUserId", "ticketId"])
data class TelefamProblemTicketEntity(
    val ownerUserId: String,
    val ticketId: String,
    val encryptedTicketJson: String,
    val createdAtMs: Long
)
