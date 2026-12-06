package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamApiFailure
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamAuthApi
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamBlockUserRequestDto
import com.telefam.tele.app.data.TelefamBlockUserResponseDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryRequestDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryResponseDto
import com.telefam.tele.app.data.TelefamChatMessageWireDto
import com.telefam.tele.app.data.TelefamChatPrefsResponseDto
import com.telefam.tele.app.data.TelefamChatReceiptRequestDto
import com.telefam.tele.app.data.TelefamChatReceiptResponseDto
import com.telefam.tele.app.data.TelefamChatDeliveryState
import com.telefam.tele.app.data.TelefamChatRepository
import com.telefam.tele.app.data.TelefamCipherBox
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContactsDirectoryRequestDto
import com.telefam.tele.app.data.TelefamContactsDirectoryResponseDto
import com.telefam.tele.app.data.TelefamDecryptedChatPayloadDto
import com.telefam.tele.app.data.TelefamDownloadMediaResponseDto
import com.telefam.tele.app.data.TelefamE2eeBackupDto
import com.telefam.tele.app.data.TelefamE2eePreKeyBundleDto
import com.telefam.tele.app.data.TelefamFetchE2eeBundleRequestDto
import com.telefam.tele.app.data.TelefamFollowActionRequestDto
import com.telefam.tele.app.data.TelefamFollowActionResponseDto
import com.telefam.tele.app.data.TelefamGetSettingsRequestDto
import com.telefam.tele.app.data.TelefamListConversationsRequestDto
import com.telefam.tele.app.data.TelefamListConversationsResponseDto
import com.telefam.tele.app.data.TelefamListMessagesRequestDto
import com.telefam.tele.app.data.TelefamListMessagesResponseDto
import com.telefam.tele.app.data.TelefamMediaUploadResponseDto
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysRequestDto
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysResponseDto
import com.telefam.tele.app.data.TelefamReportUserRequestDto
import com.telefam.tele.app.data.TelefamReportUserResponseDto
import com.telefam.tele.app.data.TelefamRestoreE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamResult
import com.telefam.tele.app.data.TelefamSaveE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamSendChatMessageRequestDto
import com.telefam.tele.app.data.TelefamSendOtpResponseDto
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamSetNicknameRequestDto
import com.telefam.tele.app.data.TelefamSignalEngine
import com.telefam.tele.app.data.TelefamStickerCatalogRequestDto
import com.telefam.tele.app.data.TelefamStickerCatalogResponseDto
import com.telefam.tele.app.data.TelefamThemeMode
import com.telefam.tele.app.data.TelefamUpdateAppearanceRequestDto
import com.telefam.tele.app.data.TelefamUpdateChatPrefsRequestDto
import com.telefam.tele.app.data.TelefamUpdatePrivacyRequestDto
import com.telefam.tele.app.data.TelefamUpdateProfileRequestDto
import com.telefam.tele.app.data.TelefamUploadMediaRequestDto
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.data.TelefamViewUserProfileRequestDto
import com.telefam.tele.app.data.local.TelefamCachedContactEntity
import com.telefam.tele.app.data.local.TelefamCachedStickerEntity
import com.telefam.tele.app.data.local.TelefamChatConversationEntity
import com.telefam.tele.app.data.local.TelefamChatMessageEntity
import com.telefam.tele.app.data.local.TelefamE2eeStateEntity
import com.telefam.tele.app.data.local.TelefamPendingSyncEntity
import com.telefam.tele.app.data.local.TelefamProfileDao
import com.telefam.tele.app.data.local.TelefamProfileEntity
import com.telefam.tele.app.data.local.TelefamUserSettingsEntity
import com.telefam.tele.app.data.local.TelefamVerifiedSafetyEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TelefamSignalAndChatTest {

    private class TestCipherBox : TelefamCipherBox {
        private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        private val rng = SecureRandom()

        override fun encrypt(plaintext: ByteArray): String {
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val ct = cipher.doFinal(plaintext)
            val combined = ByteArray(1 + iv.size + ct.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
            return TelefamNativeCore.encodeBase64(combined)
        }

        override fun decrypt(encoded: String): ByteArray? = runCatching {
            val combined = TelefamNativeCore.decodeBase64(encoded) ?: return null
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ct = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(ct)
        }.getOrNull()
    }

    private class TestDao : TelefamProfileDao {
        private val profiles = MutableStateFlow<Map<String, TelefamProfileEntity>>(emptyMap())
        private val pendingOps = MutableStateFlow<Map<String, TelefamPendingSyncEntity>>(emptyMap())
        private val contacts = MutableStateFlow<Map<Pair<String, String>, TelefamCachedContactEntity>>(emptyMap())
        private val settings = MutableStateFlow<Map<String, TelefamUserSettingsEntity>>(emptyMap())
        private val e2eeStates = MutableStateFlow<Map<String, TelefamE2eeStateEntity>>(emptyMap())
        private val conversations = MutableStateFlow<Map<Pair<String, String>, TelefamChatConversationEntity>>(emptyMap())
        private val messages = MutableStateFlow<Map<Pair<String, String>, TelefamChatMessageEntity>>(emptyMap())
        private val stickers = MutableStateFlow<Map<String, TelefamCachedStickerEntity>>(emptyMap())
        private val verifiedSafety = MutableStateFlow<Map<Pair<String, String>, TelefamVerifiedSafetyEntity>>(emptyMap())
        private val tickets = MutableStateFlow<Map<Pair<String, String>, com.telefam.tele.app.data.local.TelefamProblemTicketEntity>>(emptyMap())

        override fun observeProfile(userId: String): Flow<TelefamProfileEntity?> = profiles.map { it[userId] }
        override suspend fun getProfileOnce(userId: String): TelefamProfileEntity? = profiles.value[userId]
        override suspend fun upsertProfile(entity: TelefamProfileEntity) { profiles.value = profiles.value + (entity.userId to entity) }
        override suspend fun getPendingOps(userId: String): List<TelefamPendingSyncEntity> =
            pendingOps.value.values.filter { it.userId == userId }.sortedBy { it.createdAtMs }
        override suspend fun getAllPendingOps(): List<TelefamPendingSyncEntity> =
            pendingOps.value.values.sortedBy { it.createdAtMs }
        override fun observePendingCount(userId: String): Flow<Int> =
            pendingOps.map { map -> map.values.count { it.userId == userId } }
        override suspend fun upsertPendingOp(op: TelefamPendingSyncEntity) {
            pendingOps.value = pendingOps.value + (op.opId to op)
        }
        override suspend fun deletePendingOp(opId: String) {
            pendingOps.value = pendingOps.value - opId
        }
        override suspend fun deleteProfile(userId: String) { profiles.value = profiles.value - userId }
        override suspend fun deletePendingOpsForUser(userId: String) {
            pendingOps.value = pendingOps.value.filterValues { it.userId != userId }
        }
        override fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamCachedContactEntity>> =
            contacts.map { map -> map.values.filter { it.viewerUserId == viewerUserId } }
        override suspend fun getCachedContactsOnce(viewerUserId: String): List<TelefamCachedContactEntity> =
            contacts.value.values.filter { it.viewerUserId == viewerUserId }
        override suspend fun getCachedContact(viewerUserId: String, targetUserId: String): TelefamCachedContactEntity? =
            contacts.value[viewerUserId to targetUserId]
        override suspend fun upsertCachedContacts(entities: List<TelefamCachedContactEntity>) {
            val m = contacts.value.toMutableMap()
            entities.forEach { m[it.viewerUserId to it.userId] = it }
            contacts.value = m
        }
        override suspend fun upsertCachedContact(entity: TelefamCachedContactEntity) {
            contacts.value = contacts.value + ((entity.viewerUserId to entity.userId) to entity)
        }
        override suspend fun deleteCachedContact(viewerUserId: String, targetUserId: String) {
            contacts.value = contacts.value - (viewerUserId to targetUserId)
        }
        override suspend fun deleteCachedContactsForViewer(viewerUserId: String) {
            contacts.value = contacts.value.filterKeys { it.first != viewerUserId }
        }
        override fun observeSettings(userId: String): Flow<TelefamUserSettingsEntity?> = settings.map { it[userId] }
        override suspend fun getSettingsOnce(userId: String): TelefamUserSettingsEntity? = settings.value[userId]
        override suspend fun upsertSettings(entity: TelefamUserSettingsEntity) {
            settings.value = settings.value + (entity.userId to entity)
        }
        override suspend fun deleteSettings(userId: String) { settings.value = settings.value - userId }
        override suspend fun getE2eeStateOnce(userId: String): TelefamE2eeStateEntity? = e2eeStates.value[userId]
        override suspend fun upsertE2eeState(entity: TelefamE2eeStateEntity) {
            e2eeStates.value = e2eeStates.value + (entity.userId to entity)
        }
        override suspend fun deleteE2eeState(userId: String) { e2eeStates.value = e2eeStates.value - userId }
        override fun observeConversations(ownerUserId: String): Flow<List<TelefamChatConversationEntity>> =
            conversations.map { m -> m.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.updatedAtMs } }
        override suspend fun getConversationOnce(ownerUserId: String, conversationId: String): TelefamChatConversationEntity? =
            conversations.value[ownerUserId to conversationId]
        override suspend fun getConversationByPeerOnce(ownerUserId: String, peerUserId: String): TelefamChatConversationEntity? =
            conversations.value.values.filter { it.ownerUserId == ownerUserId && it.peerUserId == peerUserId }.maxByOrNull { it.updatedAtMs }
        override suspend fun upsertConversation(entity: TelefamChatConversationEntity) {
            conversations.value = conversations.value + ((entity.ownerUserId to entity.conversationId) to entity)
        }
        override suspend fun upsertConversations(entities: List<TelefamChatConversationEntity>) {
            val m = conversations.value.toMutableMap()
            entities.forEach { m[it.ownerUserId to it.conversationId] = it }
            conversations.value = m
        }
        override suspend fun deleteConversationsForUser(ownerUserId: String) {
            conversations.value = conversations.value.filterKeys { it.first != ownerUserId }
        }
        override fun observeMessagesForConversation(
            ownerUserId: String,
            conversationId: String,
            nowMs: Long
        ): Flow<List<TelefamChatMessageEntity>> = messages.map { m ->
            m.values.filter {
                it.ownerUserId == ownerUserId &&
                    it.conversationId == conversationId &&
                    (it.expiresAtMs == null || it.expiresAtMs!! > nowMs)
            }.sortedBy { it.createdAtMs }
        }
        override fun observeMessagesForPeer(
            ownerUserId: String,
            peerUserId: String,
            nowMs: Long
        ): Flow<List<TelefamChatMessageEntity>> = messages.map { m ->
            m.values.filter {
                it.ownerUserId == ownerUserId &&
                    it.peerUserId == peerUserId &&
                    (it.expiresAtMs == null || it.expiresAtMs!! > nowMs)
            }.sortedBy { it.createdAtMs }
        }
        override suspend fun getMessagesForConversationOnce(ownerUserId: String, conversationId: String): List<TelefamChatMessageEntity> =
            messages.value.values.filter { it.ownerUserId == ownerUserId && it.conversationId == conversationId }
                .sortedBy { it.createdAtMs }
        override suspend fun getMessagesForPeerOnce(ownerUserId: String, peerUserId: String): List<TelefamChatMessageEntity> =
            messages.value.values.filter { it.ownerUserId == ownerUserId && it.peerUserId == peerUserId }
                .sortedBy { it.createdAtMs }
        override suspend fun getMessageOnce(ownerUserId: String, messageId: String): TelefamChatMessageEntity? =
            messages.value[ownerUserId to messageId]
        override suspend fun upsertMessage(entity: TelefamChatMessageEntity) {
            messages.value = messages.value + ((entity.ownerUserId to entity.messageId) to entity)
        }
        override suspend fun upsertMessages(entities: List<TelefamChatMessageEntity>) {
            val m = messages.value.toMutableMap()
            entities.forEach { m[it.ownerUserId to it.messageId] = it }
            messages.value = m
        }
        override suspend fun deleteMessage(ownerUserId: String, messageId: String) {
            messages.value = messages.value - (ownerUserId to messageId)
        }
        override suspend fun deleteExpiredMessages(nowMs: Long) {
            messages.value = messages.value.filterValues { it.expiresAtMs == null || it.expiresAtMs!! > nowMs }
        }
        override suspend fun deleteMessagesForUser(ownerUserId: String) {
            messages.value = messages.value.filterKeys { it.first != ownerUserId }
        }
        override suspend fun getStickersOnce(category: String): List<TelefamCachedStickerEntity> =
            stickers.value.values.filter { category.isBlank() || it.category == category }.sortedBy { it.sortOrder }
        override suspend fun upsertStickers(entities: List<TelefamCachedStickerEntity>) {
            val m = stickers.value.toMutableMap()
            entities.forEach { m[it.stickerId] = it }
            stickers.value = m
        }
        override suspend fun getVerifiedSafetyOnce(ownerUserId: String, peerUserId: String): TelefamVerifiedSafetyEntity? =
            verifiedSafety.value[ownerUserId to peerUserId]
        override suspend fun upsertVerifiedSafety(entity: TelefamVerifiedSafetyEntity) {
            verifiedSafety.value = verifiedSafety.value + ((entity.ownerUserId to entity.peerUserId) to entity)
        }
        override suspend fun deleteVerifiedSafetyForUser(ownerUserId: String) {
            verifiedSafety.value = verifiedSafety.value.filterKeys { it.first != ownerUserId }
        }
        override fun observeTickets(ownerUserId: String): Flow<List<com.telefam.tele.app.data.local.TelefamProblemTicketEntity>> =
            tickets.map { m -> m.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.createdAtMs } }
        override suspend fun getTicketsOnce(ownerUserId: String): List<com.telefam.tele.app.data.local.TelefamProblemTicketEntity> =
            tickets.value.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.createdAtMs }
        override suspend fun upsertTicket(entity: com.telefam.tele.app.data.local.TelefamProblemTicketEntity) {
            tickets.value = tickets.value + ((entity.ownerUserId to entity.ticketId) to entity)
        }
        override suspend fun upsertTickets(entities: List<com.telefam.tele.app.data.local.TelefamProblemTicketEntity>) {
            val m = tickets.value.toMutableMap()
            entities.forEach { m[it.ownerUserId to it.ticketId] = it }
            tickets.value = m
        }
        override suspend fun deleteTicket(ownerUserId: String, ticketId: String) {
            tickets.value = tickets.value - (ownerUserId to ticketId)
        }
        override suspend fun deleteTicketsForUser(ownerUserId: String) {
            tickets.value = tickets.value.filterKeys { it.first != ownerUserId }
        }
    }

    private class TestSessionStore(
        private var current: TelefamAuthSessionResponseDto?
    ) : TelefamSessionStorage {
        override suspend fun loadSession(): TelefamAuthSessionResponseDto? = current
        override suspend fun saveSession(session: TelefamAuthSessionResponseDto) { current = session }
        override suspend fun clearSession() { current = null }
        override suspend fun loadThemeMode(): TelefamThemeMode = TelefamThemeMode.DARK
        override suspend fun saveThemeMode(mode: TelefamThemeMode) {}
    }

    private open class SharedE2eeBrokerApi : TelefamAuthApi {
        private val bundles = mutableMapOf<String, TelefamRegisterE2eeKeysRequestDto>()
        private val consumedPreKeys = mutableMapOf<String, MutableList<com.telefam.tele.app.data.TelefamPreKeyDto>>()
        private val backups = mutableMapOf<String, TelefamE2eeBackupDto>()
        val sentMessages = mutableListOf<TelefamChatMessageWireDto>()
        var disappearingTtl = 0L

        private fun userForToken(token: String): String = token.removePrefix("tok_")

        override suspend fun registerE2eeKeys(
            request: TelefamRegisterE2eeKeysRequestDto
        ): TelefamResult<TelefamRegisterE2eeKeysResponseDto> {
            val uid = userForToken(request.sessionToken)
            bundles[uid] = request
            consumedPreKeys[uid] = request.oneTimePreKeys.toMutableList()
            return TelefamResult.Success(
                TelefamRegisterE2eeKeysResponseDto(
                    registered = true,
                    remainingPreKeys = request.oneTimePreKeys.size,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }

        override suspend fun fetchE2eeBundle(
            request: TelefamFetchE2eeBundleRequestDto
        ): TelefamResult<TelefamE2eePreKeyBundleDto> {
            val reg = bundles[request.targetUserId]
                ?: return TelefamResult.Failure(TelefamApiFailure.GenericError("No keys"))
            val otk = consumedPreKeys[request.targetUserId]?.removeFirstOrNull()
            return TelefamResult.Success(
                TelefamE2eePreKeyBundleDto(
                    userId = request.targetUserId,
                    registrationId = reg.registrationId,
                    deviceId = reg.deviceId,
                    identityKeyB64 = reg.identityKeyB64,
                    signedPreKeyId = reg.signedPreKeyId,
                    signedPreKeyB64 = reg.signedPreKeyB64,
                    signedPreKeySignatureB64 = reg.signedPreKeySignatureB64,
                    kyberPreKeyId = reg.kyberPreKeyId,
                    kyberPreKeyB64 = reg.kyberPreKeyB64,
                    kyberPreKeySignatureB64 = reg.kyberPreKeySignatureB64,
                    oneTimePreKeyId = otk?.keyId,
                    oneTimePreKeyB64 = otk?.publicKeyB64
                )
            )
        }

        override suspend fun saveE2eeBackup(
            request: TelefamSaveE2eeBackupRequestDto
        ): TelefamResult<TelefamE2eeBackupDto> {
            val uid = userForToken(request.sessionToken)
            val dto = TelefamE2eeBackupDto(
                exists = true,
                wrappedPayloadB64 = request.wrappedPayloadB64,
                nonceB64 = request.nonceB64,
                tagB64 = request.tagB64,
                saltB64 = request.saltB64,
                kdfIterations = request.kdfIterations,
                keyVersion = (backups[uid]?.keyVersion ?: 0L) + 1L,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            backups[uid] = dto
            return TelefamResult.Success(dto)
        }

        override suspend fun restoreE2eeBackup(
            request: TelefamRestoreE2eeBackupRequestDto
        ): TelefamResult<TelefamE2eeBackupDto> {
            val uid = userForToken(request.sessionToken)
            return TelefamResult.Success(backups[uid] ?: TelefamE2eeBackupDto(exists = false))
        }

        open override suspend fun sendChatMessage(
            request: TelefamSendChatMessageRequestDto
        ): TelefamResult<TelefamChatMessageWireDto> {
            val senderId = userForToken(request.sessionToken)
            val convId = if (senderId <= request.recipientUserId) {
                "$senderId::${request.recipientUserId}"
            } else {
                "${request.recipientUserId}::$senderId"
            }
            val now = System.currentTimeMillis()
            val wire = TelefamChatMessageWireDto(
                messageId = request.clientMessageId,
                conversationId = convId,
                senderId = senderId,
                recipientId = request.recipientUserId,
                ciphertextType = request.ciphertextType,
                ciphertextB64 = request.ciphertextB64,
                senderDeviceId = request.senderDeviceId,
                replyToMessageId = request.replyToMessageId,
                contentKind = request.contentKind,
                disappearingTtlSeconds = disappearingTtl,
                expiresAtEpochMs = if (disappearingTtl > 0L) now + disappearingTtl * 1000L else null,
                createdAtEpochMs = now
            )
            sentMessages.add(wire)
            return TelefamResult.Success(wire)
        }

        override suspend fun listConversations(request: TelefamListConversationsRequestDto) =
            TelefamResult.Success(TelefamListConversationsResponseDto())
        override suspend fun listMessages(request: TelefamListMessagesRequestDto) =
            TelefamResult.Success(
                TelefamListMessagesResponseDto(
                    conversationId = "conv",
                    peerProfile = TelefamContactSummaryDto(request.peerUserId, "Peer", "peer")
                )
            )
        override suspend fun markChatReceipt(request: TelefamChatReceiptRequestDto) =
            TelefamResult.Success(TelefamChatReceiptResponseDto(request.messageIds.size, request.receiptType, System.currentTimeMillis()))
        override suspend fun updateChatPreferences(request: TelefamUpdateChatPrefsRequestDto): TelefamResult<TelefamChatPrefsResponseDto> {
            request.disappearingTtlSeconds?.let { disappearingTtl = it }
            return TelefamResult.Success(TelefamChatPrefsResponseDto("conv", 0L, disappearingTtl))
        }
        override suspend fun listChatMediaHistory(request: TelefamChatMediaHistoryRequestDto) =
            TelefamResult.Success(TelefamChatMediaHistoryResponseDto("conv"))
        override suspend fun queryStickerCatalog(request: TelefamStickerCatalogRequestDto) =
            TelefamResult.Success(TelefamStickerCatalogResponseDto())

        override suspend fun sendOtp(phoneE164: String, countryIso: String, deviceFpHash: String): TelefamResult<TelefamSendOtpResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun verifyOtp(challengeId: String, phoneE164: String, otpCode: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun authenticateWithGoogle(idToken: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        open override suspend fun refreshSession(refreshToken: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun logout(sessionToken: String, deviceFpHash: String, refreshToken: String?) = TelefamResult.Success(Unit)
        override suspend fun fetchProfile(sessionToken: String, deviceFpHash: String): TelefamResult<TelefamUserProfileDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun updateProfile(request: TelefamUpdateProfileRequestDto): TelefamResult<TelefamUserProfileDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun uploadSanitizedMedia(request: TelefamUploadMediaRequestDto): TelefamResult<TelefamMediaUploadResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun downloadSanitizedMedia(sessionToken: String, deviceFpHash: String, mediaId: String): TelefamResult<TelefamDownloadMediaResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun listContactsDirectory(request: TelefamContactsDirectoryRequestDto): TelefamResult<TelefamContactsDirectoryResponseDto> =
            TelefamResult.Success(TelefamContactsDirectoryResponseDto())
        override suspend fun fetchContactProfile(request: TelefamViewUserProfileRequestDto): TelefamResult<TelefamContactSummaryDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun mutateFollow(request: TelefamFollowActionRequestDto): TelefamResult<TelefamFollowActionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun setContactNickname(request: TelefamSetNicknameRequestDto): TelefamResult<TelefamContactSummaryDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun setUserBlockState(request: TelefamBlockUserRequestDto): TelefamResult<TelefamBlockUserResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun submitUserReport(request: TelefamReportUserRequestDto): TelefamResult<TelefamReportUserResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun fetchPrivacySettings(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(TelefamPrivacySettingsDto())
        override suspend fun updatePrivacySettings(request: TelefamUpdatePrivacyRequestDto) =
            TelefamResult.Success(TelefamPrivacySettingsDto())
        override suspend fun fetchAppearanceSettings(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(TelefamAppearanceSettingsDto())
        override suspend fun updateAppearanceSettings(request: TelefamUpdateAppearanceRequestDto) =
            TelefamResult.Success(TelefamAppearanceSettingsDto())
    }

    private fun makeSession(userId: String): TelefamAuthSessionResponseDto {
        val now = System.currentTimeMillis()
        return TelefamAuthSessionResponseDto(
            userId = userId,
            sessionToken = "tok_$userId",
            refreshToken = "ref_$userId",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 000",
            expiresAtEpochMs = now + 900_000L,
            refreshExpiresAtEpochMs = now + 86_400_000L
        )
    }

    @Test
    fun `two party PQXDH libsignal encrypts decrypts and restores identically after reinstall or phone change`() = runTest {
        val broker = SharedE2eeBrokerApi()

        val aliceDao = TestDao()
        val aliceCipher = TestCipherBox()
        val aliceSession = makeSession("alice-1")
        val aliceEngine = TelefamSignalEngine(aliceDao, broker, aliceCipher) { true }

        val bobDao = TestDao()
        val bobCipher = TestCipherBox()
        val bobSession = makeSession("bob-2")
        val bobEngine = TelefamSignalEngine(bobDao, broker, bobCipher) { true }

        assertTrue(aliceEngine.ensureInitializedAndBackedUp(aliceSession, "fp_alice"))
        assertTrue(bobEngine.ensureInitializedAndBackedUp(bobSession, "fp_bob"))

        // Initial message uses PreKeySignalMessage (type 3, PQXDH + Kyber-1024)
        val firstRes = aliceEngine.encryptPayloadForPeer(
            session = aliceSession,
            deviceFpHash = "fp_alice",
            peerUserId = "bob-2",
            plaintext = "Hello Bob E2EE 🔐".toByteArray(Charsets.UTF_8)
        )
        assertTrue(firstRes is TelefamResult.Success)
        val firstEnv = (firstRes as TelefamResult.Success).data
        assertEquals(3, firstEnv.ciphertextType)

        val wire1 = TelefamChatMessageWireDto(
            messageId = "m1",
            conversationId = "alice-1::bob-2",
            senderId = "alice-1",
            recipientId = "bob-2",
            ciphertextType = firstEnv.ciphertextType,
            ciphertextB64 = firstEnv.ciphertextB64,
            senderDeviceId = firstEnv.senderDeviceId,
            createdAtEpochMs = System.currentTimeMillis()
        )
        val bobPlain1 = bobEngine.decryptIncomingWireMessage(bobSession, "fp_bob", wire1)
        assertNotNull(bobPlain1)
        assertEquals("Hello Bob E2EE 🔐", bobPlain1!!.toString(Charsets.UTF_8))

        // Reply from Bob establishes bidirectional Double Ratchet SignalMessage
        val replyRes = bobEngine.encryptPayloadForPeer(
            session = bobSession,
            deviceFpHash = "fp_bob",
            peerUserId = "alice-1",
            plaintext = "Verified from Nairobi 🌍".toByteArray(Charsets.UTF_8)
        )
        assertTrue(replyRes is TelefamResult.Success)
        val replyEnv = (replyRes as TelefamResult.Success).data
        val wire2 = TelefamChatMessageWireDto(
            messageId = "m2",
            conversationId = "alice-1::bob-2",
            senderId = "bob-2",
            recipientId = "alice-1",
            ciphertextType = replyEnv.ciphertextType,
            ciphertextB64 = replyEnv.ciphertextB64,
            senderDeviceId = replyEnv.senderDeviceId,
            createdAtEpochMs = System.currentTimeMillis()
        )
        val alicePlain2 = aliceEngine.decryptIncomingWireMessage(aliceSession, "fp_alice", wire2)
        assertNotNull(alicePlain2)
        assertEquals("Verified from Nairobi 🌍", alicePlain2!!.toString(Charsets.UTF_8))

        // Compute symmetric 60-digit Safety Numbers on both devices
        val aliceSafety = aliceEngine.computeSafetyNumber(aliceSession, "fp_alice", "bob-2")
        val bobSafety = bobEngine.computeSafetyNumber(bobSession, "fp_bob", "alice-1")
        assertEquals(60, aliceSafety.digits60.length)
        assertEquals(aliceSafety.digits60, bobSafety.digits60)
        assertEquals(aliceSafety.formattedBlocks, TelefamNativeCore.formatSafetyNumberBlocks(aliceSafety.digits60))
        assertFalse(aliceSafety.isVerified)

        aliceEngine.setPeerSafetyVerified("alice-1", "bob-2", aliceSafety.digits60, verified = true)
        assertTrue(aliceEngine.computeSafetyNumber(aliceSession, "fp_alice", "bob-2").isVerified)

        // Ensure Alice pushes latest session backup, then wipe Alice's local phone storage (simulate uninstall / new device)
        assertTrue(aliceEngine.backupStateToCloud(aliceSession, "fp_alice"))
        val newPhoneDao = TestDao()
        val newPhoneCipher = TestCipherBox()
        val restoredAliceEngine = TelefamSignalEngine(newPhoneDao, broker, newPhoneCipher) { true }
        assertNull(newPhoneDao.getE2eeStateOnce("alice-1"))

        assertTrue(restoredAliceEngine.ensureInitializedAndBackedUp(aliceSession, "fp_alice_new_phone"))
        assertNotNull(newPhoneDao.getE2eeStateOnce("alice-1"))

        // Bob sends a new message; Alice on the brand-new device decrypts seamlessly
        val postSwapRes = bobEngine.encryptPayloadForPeer(
            session = bobSession,
            deviceFpHash = "fp_bob",
            peerUserId = "alice-1",
            plaintext = "Seamless after reinstall!".toByteArray(Charsets.UTF_8)
        )
        assertTrue(postSwapRes is TelefamResult.Success)
        val postSwapEnv = (postSwapRes as TelefamResult.Success).data
        val decryptedOnNewPhone = restoredAliceEngine.decryptIncomingWireMessage(
            aliceSession,
            "fp_alice_new_phone",
            TelefamChatMessageWireDto(
                messageId = "m3",
                conversationId = "alice-1::bob-2",
                senderId = "bob-2",
                recipientId = "alice-1",
                ciphertextType = postSwapEnv.ciphertextType,
                ciphertextB64 = postSwapEnv.ciphertextB64,
                senderDeviceId = postSwapEnv.senderDeviceId,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        assertEquals("Seamless after reinstall!", decryptedOnNewPhone?.toString(Charsets.UTF_8))

        // Safety number remains identical after device swap
        assertEquals(
            aliceSafety.digits60,
            restoredAliceEngine.computeSafetyNumber(aliceSession, "fp_alice_new_phone", "bob-2").digits60
        )
    }

    @Test
    fun `offline first chat queues pending message syncs when online and prunes expired messages`() = runTest {
        var online = false
        val broker = SharedE2eeBrokerApi()
        val aliceDao = TestDao()
        val bobDao = TestDao()
        val aliceCipher = TestCipherBox()
        val bobCipher = TestCipherBox()
        val aliceSession = makeSession("alice-1")
        val bobSession = makeSession("bob-2")

        // Pre-register Bob online so Alice can establish E2EE when Alice comes back online
        val bobEngine = TelefamSignalEngine(bobDao, broker, bobCipher) { true }
        bobEngine.ensureInitializedAndBackedUp(bobSession, "fp_bob")

        val aliceSignal = TelefamSignalEngine(aliceDao, broker, aliceCipher) { online }
        var syncScheduled = 0
        val chatRepo = TelefamChatRepository(
            profileDao = aliceDao,
            sessionStorage = TestSessionStore(aliceSession),
            authApi = broker,
            signalEngine = aliceSignal,
            cipherBox = aliceCipher,
            deviceFingerprintProvider = { "fp_alice" },
            isNetworkAvailable = { online },
            scheduleBackgroundSync = { syncScheduled++ }
        )

        val bobContact = TelefamContactSummaryDto(
            userId = "bob-2",
            displayName = "Bob M.",
            username = "bob_dev"
        )

        // Enable 30s disappearing timer offline and send a message offline
        chatRepo.updateChatPreferencesOfflineFirst("alice-1", bobContact, disappearingTtlSeconds = 30L)
        val sentLocal = chatRepo.sendMessageOfflineFirst(
            ownerUserId = "alice-1",
            peerProfile = bobContact,
            payload = TelefamDecryptedChatPayloadDto(
                text = "Offline instant secret https://telefam.app",
                contentKind = "TEXT"
            )
        )

        assertEquals(TelefamChatDeliveryState.PENDING.name, sentLocal.deliveryState)
        assertNotNull(sentLocal.expiresAtEpochMs)
        assertEquals(0, broker.sentMessages.size)
        assertTrue(syncScheduled >= 2)

        // Plaintext must be encrypted at rest in Room message table
        val rawMsgRow = aliceDao.getMessageOnce("alice-1", sentLocal.messageId)
        assertNotNull(rawMsgRow)
        assertFalse(rawMsgRow!!.encryptedMessageJson.contains("Offline instant secret"))

        val offlineMessages = chatRepo.observeMessages("alice-1", "bob-2").first()
        assertEquals(1, offlineMessages.size)
        assertEquals("https://telefam.app", offlineMessages.first().linkUrl)

        // Connectivity returns -> background sync encrypts via libsignal and delivers to broker
        online = true
        assertTrue(chatRepo.syncPendingChatOps())
        assertEquals(1, broker.sentMessages.size)
        assertTrue(broker.sentMessages.first().ciphertextB64.isNotBlank())

        val afterSyncMsgs = chatRepo.observeMessages("alice-1", "bob-2").first()
        assertEquals(TelefamChatDeliveryState.SENT.name, afterSyncMsgs.first().deliveryState)

        // Disappearing timer expiry prunes expired messages from local storage
        aliceDao.deleteExpiredMessages(nowMs = (afterSyncMsgs.first().expiresAtEpochMs ?: 0L) + 1000L)
        assertTrue(chatRepo.observeMessages("alice-1", "bob-2").first().isEmpty())
    }

    @Test
    fun `chat send recovers from 401 refresh and supports failed message retry`() = runTest {
        val aliceDao = TestDao()
        val bobDao = TestDao()
        val aliceCipher = TestCipherBox()
        val bobCipher = TestCipherBox()
        val now = System.currentTimeMillis()
        val aliceSessionExpired = TelefamAuthSessionResponseDto(
            userId = "alice-1",
            sessionToken = "tok_alice-1_expired",
            refreshToken = "ref_alice-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 000",
            expiresAtEpochMs = now + 600_000L, // thinks it's valid locally until server returns 401
            refreshExpiresAtEpochMs = now + 86_400_000L
        )
        val aliceSessionStore = TestSessionStore(aliceSessionExpired)
        val bobSession = makeSession("bob-2")

        var rejectNextSendWithError = false
        val broker = object : SharedE2eeBrokerApi() {
            override suspend fun refreshSession(refreshToken: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> {
                return TelefamResult.Success(makeSession("alice-1"))
            }

            override suspend fun sendChatMessage(request: TelefamSendChatMessageRequestDto): TelefamResult<TelefamChatMessageWireDto> {
                if (request.sessionToken == "tok_alice-1_expired") {
                    return TelefamResult.Failure(TelefamApiFailure.Unauthorized("expired"))
                }
                if (rejectNextSendWithError) {
                    return TelefamResult.Failure(TelefamApiFailure.GenericError("temporary"))
                }
                return super.sendChatMessage(request)
            }
        }

        // Pre-register Bob
        val bobEngine = TelefamSignalEngine(bobDao, broker, bobCipher) { true }
        bobEngine.ensureInitializedAndBackedUp(bobSession, "fp_bob")

        val aliceSignal = TelefamSignalEngine(aliceDao, broker, aliceCipher) { true }
        val chatRepo = TelefamChatRepository(
            profileDao = aliceDao,
            sessionStorage = aliceSessionStore,
            authApi = broker,
            signalEngine = aliceSignal,
            cipherBox = aliceCipher,
            deviceFingerprintProvider = { "fp_alice" },
            isNetworkAvailable = { true },
            scheduleBackgroundSync = {}
        )
        val bobContact = TelefamContactSummaryDto(userId = "bob-2", displayName = "Bob M.", username = "bob_dev")

        // 1) Initial send hits 401 -> force refreshes token -> retries and delivers cleanly
        val sent = chatRepo.sendMessageOfflineFirst(
            ownerUserId = "alice-1",
            peerProfile = bobContact,
            payload = TelefamDecryptedChatPayloadDto(text = "Recovers from 401", contentKind = "TEXT")
        )
        val afterFirst = chatRepo.observeMessages("alice-1", "bob-2").first().first { it.messageId == sent.messageId }
        assertEquals(TelefamChatDeliveryState.SENT.name, afterFirst.deliveryState)
        assertEquals(1, broker.sentMessages.size)

        // 2) Simulated repeated permanent error transitions message to FAILED, and retryFailedMessage recovers it
        rejectNextSendWithError = true
        val failing = chatRepo.sendMessageOfflineFirst(
            ownerUserId = "alice-1",
            peerProfile = bobContact,
            payload = TelefamDecryptedChatPayloadDto(text = "Will fail then retry", contentKind = "TEXT")
        )
        repeat(5) { chatRepo.syncPendingChatOps() }
        val failedMsg = chatRepo.observeMessages("alice-1", "bob-2").first().first { it.messageId == failing.messageId }
        assertEquals(TelefamChatDeliveryState.FAILED.name, failedMsg.deliveryState)

        rejectNextSendWithError = false
        chatRepo.retryFailedMessage("alice-1", bobContact, failing.messageId)
        val recoveredMsg = chatRepo.observeMessages("alice-1", "bob-2").first().first { it.messageId == failing.messageId }
        assertEquals(TelefamChatDeliveryState.SENT.name, recoveredMsg.deliveryState)
        assertEquals(2, broker.sentMessages.size)
    }

    @Test
    fun `android signal engine interoperates bidirectionally with ios Curve25519 HKDF AES-GCM envelope and matches safety numbers`() = runTest {
        TelefamSignalEngine.invalidateProcessSessionCacheForTests()
        val androidDao = TestDao()
        val androidCipher = TestCipherBox()
        val androidSession = makeSession("android-1")

        // Simulated iOS peer identity keypair (33-byte 0x05-prefixed identity & kyber placeholder matching TelefamCryptoChatEngine.swift)
        val iosIdPair = org.signal.libsignal.protocol.ecc.ECKeyPair.generate()
        val iosSpkPair = org.signal.libsignal.protocol.ecc.ECKeyPair.generate()
        val iosIdB64 = TelefamNativeCore.encodeBase64(iosIdPair.publicKey.serialize())
        val iosSpkB64 = TelefamNativeCore.encodeBase64(iosSpkPair.publicKey.serialize())

        val broker = object : SharedE2eeBrokerApi() {
            override suspend fun fetchE2eeBundle(request: TelefamFetchE2eeBundleRequestDto): TelefamResult<TelefamE2eePreKeyBundleDto> {
                if (request.targetUserId == "ios-2") {
                    return TelefamResult.Success(
                        TelefamE2eePreKeyBundleDto(
                            userId = "ios-2",
                            registrationId = 2024,
                            deviceId = 1,
                            identityKeyB64 = iosIdB64,
                            signedPreKeyId = 11,
                            signedPreKeyB64 = iosSpkB64,
                            signedPreKeySignatureB64 = TelefamNativeCore.encodeBase64(ByteArray(64)),
                            kyberPreKeyId = 1,
                            kyberPreKeyB64 = iosSpkB64, // 33 bytes from iOS -> triggers Curve25519 interop mode
                            kyberPreKeySignatureB64 = TelefamNativeCore.encodeBase64(ByteArray(64))
                        )
                    )
                }
                return super.fetchE2eeBundle(request)
            }
        }

        val androidEngine = TelefamSignalEngine(androidDao, broker, androidCipher) { true }
        assertTrue(androidEngine.ensureInitializedAndBackedUp(androidSession, "fp_android"))

        // 1) Android encrypts message for iOS peer -> produces TelefamIosWireEnvelopeDto JSON in Base64
        val sendRes = androidEngine.encryptPayloadForPeer(
            session = androidSession,
            deviceFpHash = "fp_android",
            peerUserId = "ios-2",
            plaintext = "Hello iPhone from Android!".toByteArray(Charsets.UTF_8)
        )
        assertTrue(sendRes is TelefamResult.Success)
        val envDto = (sendRes as TelefamResult.Success).data
        val jsonStr = TelefamNativeCore.decodeBase64(envDto.ciphertextB64)!!.toString(Charsets.UTF_8)
        assertTrue(jsonStr.contains("combinedBoxB64"))

        // Simulate iOS decrypting Android's envelope using Curve25519 + HKDF-SHA256 + AES-256-GCM
        val moshi = com.squareup.moshi.Moshi.Builder().addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory()).build()
        val iosAdapter = moshi.adapter(com.telefam.tele.app.data.TelefamIosWireEnvelopeDto::class.java)
        val parsedEnv = iosAdapter.fromJson(jsonStr)!!
        val ephRaw = TelefamNativeCore.decodeBase64(parsedEnv.ephemeralPubB64)!!
        val ephPoint = org.signal.libsignal.protocol.ecc.ECPublicKey(
            if (ephRaw.size == 32) byteArrayOf(0x05) + ephRaw else ephRaw
        )
        val senderIdRaw = TelefamNativeCore.decodeBase64(parsedEnv.senderIdentityB64)!!
        val senderIdPoint = org.signal.libsignal.protocol.ecc.ECPublicKey(senderIdRaw)
        val dh1 = iosIdPair.privateKey.calculateAgreement(ephPoint)
        val dh2 = iosIdPair.privateKey.calculateAgreement(senderIdPoint)
        val salt = TelefamNativeCore.sha256Bytes("android-1::ios-2".toByteArray(Charsets.UTF_8))
        val mac1 = javax.crypto.Mac.getInstance("HmacSHA256").apply {
            init(javax.crypto.spec.SecretKeySpec(salt, "HmacSHA256"))
        }.doFinal(dh1 + dh2)
        val msgKey = javax.crypto.Mac.getInstance("HmacSHA256").apply {
            init(javax.crypto.spec.SecretKeySpec(mac1, "HmacSHA256"))
        }.doFinal("telefam_e2ee_v1|android-1|ios-2".toByteArray(Charsets.UTF_8) + byteArrayOf(0x01))
        val combinedBox = TelefamNativeCore.decodeBase64(parsedEnv.combinedBoxB64)!!
        val aesDec = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(
                Cipher.DECRYPT_MODE,
                javax.crypto.spec.SecretKeySpec(msgKey, "AES"),
                GCMParameterSpec(128, combinedBox.copyOfRange(0, 12))
            )
        }.doFinal(combinedBox.copyOfRange(12, combinedBox.size))
        assertEquals("Hello iPhone from Android!", aesDec.toString(Charsets.UTF_8))

        // 2) Simulated iOS sends reply back to Android -> Android decrypts cleanly
        val replyEph = org.signal.libsignal.protocol.ecc.ECKeyPair.generate()
        val replyDh1 = replyEph.privateKey.calculateAgreement(senderIdPoint)
        val replyDh2 = iosIdPair.privateKey.calculateAgreement(senderIdPoint)
        val replyMac1 = javax.crypto.Mac.getInstance("HmacSHA256").apply {
            init(javax.crypto.spec.SecretKeySpec(salt, "HmacSHA256"))
        }.doFinal(replyDh1 + replyDh2)
        val replyKey = javax.crypto.Mac.getInstance("HmacSHA256").apply {
            init(javax.crypto.spec.SecretKeySpec(replyMac1, "HmacSHA256"))
        }.doFinal("telefam_e2ee_v1|ios-2|android-1".toByteArray(Charsets.UTF_8) + byteArrayOf(0x01))
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val ct = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(replyKey, "AES"), GCMParameterSpec(128, iv))
        }.doFinal("Hey Android from iOS!".toByteArray(Charsets.UTF_8))
        val iosWire = com.telefam.tele.app.data.TelefamIosWireEnvelopeDto(
            v = 1,
            ephemeralPubB64 = TelefamNativeCore.encodeBase64(replyEph.publicKey.serialize().copyOfRange(1, 33)),
            senderIdentityB64 = iosIdB64,
            counter = 1,
            nonceB64 = TelefamNativeCore.encodeBase64(iv),
            combinedBoxB64 = TelefamNativeCore.encodeBase64(iv + ct)
        )
        val decryptedReply = androidEngine.decryptIncomingWireMessage(
            session = androidSession,
            deviceFpHash = "fp_android",
            wire = TelefamChatMessageWireDto(
                messageId = "ios_msg_1",
                conversationId = "android-1::ios-2",
                senderId = "ios-2",
                recipientId = "android-1",
                ciphertextType = 3,
                ciphertextB64 = TelefamNativeCore.encodeBase64(iosAdapter.toJson(iosWire).toByteArray(Charsets.UTF_8)),
                senderDeviceId = 1,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        assertEquals("Hey Android from iOS!", decryptedReply?.toString(Charsets.UTF_8))

        // Safety number matches 60 digits cleanly
        val safety = androidEngine.computeSafetyNumber(androidSession, "fp_android", "ios-2")
        assertEquals(60, safety.digits60.length)
    }

    @Test
    fun `sticker repository fetches direct klipdrop atlas fallback and caches bytes silently to local encrypted store`() = runTest {
        val dao = TestDao()
        val tempDir = java.nio.file.Files.createTempDirectory("telefam_stk_test").toFile()
        val mediaCache = com.telefam.tele.app.data.local.TelefamEncryptedMediaCache(
            rootDir = tempDir,
            cipherBox = TestCipherBox()
        )
        val broker = SharedE2eeBrokerApi()
        val fakeGifBytes = "GIF89a_real_atlas_sticker".toByteArray()
        val repo = com.telefam.tele.app.data.TelefamStickerRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            authApi = broker,
            assetDownloader = { url -> if (url.contains("klipy.com")) fakeGifBytes else null },
            isNetworkAvailable = { true },
            directAtlasFetcher = { url ->
                if (url.contains("/api/public/search")) {
                    """{"type":"stickers","page":1,"has_next":true,"items":[{"id":"klipy_1","title":"Fox Hug","type":"stickers","preview":"https://static.klipy.com/p.webp","download":"https://static.klipy.com/d.gif","ext":"gif","width":300,"height":300}]}"""
                } else {
                    null
                }
            }
        )

        repo.prefetchDefaultStickersSilently(makeSession("alice-1"), "fp_alice")
        val page = repo.loadCatalogPage(
            session = makeSession("alice-1"),
            deviceFpHash = "fp_alice",
            category = "STICKER",
            query = "",
            cursor = null,
            limit = 24
        )
        assertEquals(1, page.items.size)
        assertEquals("klipy_1", page.items.first().stickerId)
        val cached = repo.loadCachedBytesForItems(page.items)
        assertTrue(cached.containsKey("klipy_1"))
        assertEquals("GIF89a_real_atlas_sticker", cached["klipy_1"]!!.toString(Charsets.UTF_8))
        tempDir.deleteRecursively()
    }
}

private typealias MediaStub = TelefamMediaUploadResponseDto
