package com.telefam.tele.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TelefamProfileDao {
    @Query("SELECT * FROM telefam_cached_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<TelefamProfileEntity?>

    @Query("SELECT * FROM telefam_cached_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): TelefamProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: TelefamProfileEntity)

    @Query("SELECT * FROM telefam_pending_sync_ops WHERE userId = :userId ORDER BY createdAtMs ASC")
    suspend fun getPendingOps(userId: String): List<TelefamPendingSyncEntity>

    @Query("SELECT * FROM telefam_pending_sync_ops ORDER BY createdAtMs ASC")
    suspend fun getAllPendingOps(): List<TelefamPendingSyncEntity>

    @Query("SELECT COUNT(*) FROM telefam_pending_sync_ops WHERE userId = :userId")
    fun observePendingCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingOp(op: TelefamPendingSyncEntity)

    @Query("DELETE FROM telefam_pending_sync_ops WHERE opId = :opId")
    suspend fun deletePendingOp(opId: String)

    @Query("DELETE FROM telefam_cached_profiles WHERE userId = :userId")
    suspend fun deleteProfile(userId: String)

    @Query("DELETE FROM telefam_pending_sync_ops WHERE userId = :userId")
    suspend fun deletePendingOpsForUser(userId: String)

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId ORDER BY displayOrder ASC, updatedAtMs DESC")
    fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamCachedContactEntity>>

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId ORDER BY displayOrder ASC, updatedAtMs DESC")
    suspend fun getCachedContactsOnce(viewerUserId: String): List<TelefamCachedContactEntity>

    @Query("SELECT * FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId AND userId = :targetUserId LIMIT 1")
    suspend fun getCachedContact(viewerUserId: String, targetUserId: String): TelefamCachedContactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedContacts(entities: List<TelefamCachedContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedContact(entity: TelefamCachedContactEntity)

    @Query("DELETE FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId AND userId = :targetUserId")
    suspend fun deleteCachedContact(viewerUserId: String, targetUserId: String)

    @Query("DELETE FROM telefam_cached_contacts WHERE viewerUserId = :viewerUserId")
    suspend fun deleteCachedContactsForViewer(viewerUserId: String)

    @Query("SELECT * FROM telefam_cached_settings WHERE userId = :userId LIMIT 1")
    fun observeSettings(userId: String): Flow<TelefamUserSettingsEntity?>

    @Query("SELECT * FROM telefam_cached_settings WHERE userId = :userId LIMIT 1")
    suspend fun getSettingsOnce(userId: String): TelefamUserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: TelefamUserSettingsEntity)

    @Query("DELETE FROM telefam_cached_settings WHERE userId = :userId")
    suspend fun deleteSettings(userId: String)

    @Query("SELECT * FROM telefam_e2ee_state WHERE userId = :userId LIMIT 1")
    suspend fun getE2eeStateOnce(userId: String): TelefamE2eeStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertE2eeState(entity: TelefamE2eeStateEntity)

    @Query("DELETE FROM telefam_e2ee_state WHERE userId = :userId")
    suspend fun deleteE2eeState(userId: String)

    @Query("SELECT * FROM telefam_chat_conversations WHERE ownerUserId = :ownerUserId ORDER BY updatedAtMs DESC")
    fun observeConversations(ownerUserId: String): Flow<List<TelefamChatConversationEntity>>

    @Query("SELECT * FROM telefam_chat_conversations WHERE ownerUserId = :ownerUserId AND conversationId = :conversationId LIMIT 1")
    suspend fun getConversationOnce(ownerUserId: String, conversationId: String): TelefamChatConversationEntity?

    @Query("SELECT * FROM telefam_chat_conversations WHERE ownerUserId = :ownerUserId AND peerUserId = :peerUserId ORDER BY updatedAtMs DESC LIMIT 1")
    suspend fun getConversationByPeerOnce(ownerUserId: String, peerUserId: String): TelefamChatConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(entity: TelefamChatConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(entities: List<TelefamChatConversationEntity>)

    @Query("DELETE FROM telefam_chat_conversations WHERE ownerUserId = :ownerUserId")
    suspend fun deleteConversationsForUser(ownerUserId: String)

    @Query("SELECT * FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND conversationId = :conversationId AND (expiresAtMs IS NULL OR expiresAtMs > :nowMs) ORDER BY createdAtMs ASC")
    fun observeMessagesForConversation(
        ownerUserId: String,
        conversationId: String,
        nowMs: Long
    ): Flow<List<TelefamChatMessageEntity>>

    @Query("SELECT * FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND peerUserId = :peerUserId AND (expiresAtMs IS NULL OR expiresAtMs > :nowMs) ORDER BY createdAtMs ASC")
    fun observeMessagesForPeer(
        ownerUserId: String,
        peerUserId: String,
        nowMs: Long
    ): Flow<List<TelefamChatMessageEntity>>

    @Query("SELECT * FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND conversationId = :conversationId ORDER BY createdAtMs ASC")
    suspend fun getMessagesForConversationOnce(
        ownerUserId: String,
        conversationId: String
    ): List<TelefamChatMessageEntity>

    @Query("SELECT * FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND peerUserId = :peerUserId ORDER BY createdAtMs ASC")
    suspend fun getMessagesForPeerOnce(
        ownerUserId: String,
        peerUserId: String
    ): List<TelefamChatMessageEntity>

    @Query("SELECT * FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND messageId = :messageId LIMIT 1")
    suspend fun getMessageOnce(ownerUserId: String, messageId: String): TelefamChatMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(entity: TelefamChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(entities: List<TelefamChatMessageEntity>)

    @Query("DELETE FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId AND messageId = :messageId")
    suspend fun deleteMessage(ownerUserId: String, messageId: String)

    @Query("DELETE FROM telefam_chat_messages WHERE expiresAtMs IS NOT NULL AND expiresAtMs <= :nowMs")
    suspend fun deleteExpiredMessages(nowMs: Long)

    @Query("DELETE FROM telefam_chat_messages WHERE ownerUserId = :ownerUserId")
    suspend fun deleteMessagesForUser(ownerUserId: String)

    @Query("SELECT * FROM telefam_cached_stickers WHERE (:category = '' OR category = :category) ORDER BY sortOrder ASC")
    suspend fun getStickersOnce(category: String = ""): List<TelefamCachedStickerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStickers(entities: List<TelefamCachedStickerEntity>)

    @Query("SELECT * FROM telefam_verified_safety WHERE ownerUserId = :ownerUserId AND peerUserId = :peerUserId LIMIT 1")
    suspend fun getVerifiedSafetyOnce(ownerUserId: String, peerUserId: String): TelefamVerifiedSafetyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerifiedSafety(entity: TelefamVerifiedSafetyEntity)

    @Query("DELETE FROM telefam_verified_safety WHERE ownerUserId = :ownerUserId")
    suspend fun deleteVerifiedSafetyForUser(ownerUserId: String)

    @Query("SELECT * FROM telefam_problem_tickets WHERE ownerUserId = :ownerUserId ORDER BY createdAtMs DESC")
    fun observeTickets(ownerUserId: String): Flow<List<TelefamProblemTicketEntity>>

    @Query("SELECT * FROM telefam_problem_tickets WHERE ownerUserId = :ownerUserId ORDER BY createdAtMs DESC")
    suspend fun getTicketsOnce(ownerUserId: String): List<TelefamProblemTicketEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicket(entity: TelefamProblemTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTickets(entities: List<TelefamProblemTicketEntity>)

    @Query("DELETE FROM telefam_problem_tickets WHERE ownerUserId = :ownerUserId AND ticketId = :ticketId")
    suspend fun deleteTicket(ownerUserId: String, ticketId: String)

    @Query("DELETE FROM telefam_problem_tickets WHERE ownerUserId = :ownerUserId")
    suspend fun deleteTicketsForUser(ownerUserId: String)
}
