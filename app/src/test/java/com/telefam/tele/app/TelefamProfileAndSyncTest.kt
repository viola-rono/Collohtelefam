package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamApiFailure
import com.telefam.tele.app.data.TelefamAuthApi
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamBlockUserRequestDto
import com.telefam.tele.app.data.TelefamBlockUserResponseDto
import com.telefam.tele.app.data.TelefamCipherBox
import com.telefam.tele.app.data.TelefamClientProfileSanitizer
import com.telefam.tele.app.data.TelefamContactRelationDto
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContactsDirectoryRequestDto
import com.telefam.tele.app.data.TelefamContactsDirectoryResponseDto
import com.telefam.tele.app.data.TelefamDownloadMediaResponseDto
import com.telefam.tele.app.data.TelefamFollowActionRequestDto
import com.telefam.tele.app.data.TelefamFollowActionResponseDto
import com.telefam.tele.app.data.TelefamGetSettingsRequestDto
import com.telefam.tele.app.data.TelefamMediaUploadResponseDto
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamProcessedUploadImage
import com.telefam.tele.app.data.TelefamProfileRepository
import com.telefam.tele.app.data.TelefamReportUserRequestDto
import com.telefam.tele.app.data.TelefamReportUserResponseDto
import com.telefam.tele.app.data.TelefamResult
import com.telefam.tele.app.data.TelefamSendOtpResponseDto
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamSetNicknameRequestDto
import com.telefam.tele.app.data.TelefamThemeMode
import com.telefam.tele.app.data.TelefamThemesCatalog
import com.telefam.tele.app.data.TelefamUpdateAppearanceRequestDto
import com.telefam.tele.app.data.TelefamUpdatePrivacyRequestDto
import com.telefam.tele.app.data.TelefamUpdateProfileRequestDto
import com.telefam.tele.app.data.TelefamUploadMediaRequestDto
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.data.TelefamViewUserProfileRequestDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryRequestDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryResponseDto
import com.telefam.tele.app.data.TelefamChatMessageWireDto
import com.telefam.tele.app.data.TelefamChatPrefsResponseDto
import com.telefam.tele.app.data.TelefamChatReceiptRequestDto
import com.telefam.tele.app.data.TelefamChatReceiptResponseDto
import com.telefam.tele.app.data.TelefamE2eeBackupDto
import com.telefam.tele.app.data.TelefamE2eePreKeyBundleDto
import com.telefam.tele.app.data.TelefamFetchE2eeBundleRequestDto
import com.telefam.tele.app.data.TelefamListConversationsRequestDto
import com.telefam.tele.app.data.TelefamListConversationsResponseDto
import com.telefam.tele.app.data.TelefamListMessagesRequestDto
import com.telefam.tele.app.data.TelefamListMessagesResponseDto
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysRequestDto
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysResponseDto
import com.telefam.tele.app.data.TelefamRestoreE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamSaveE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamSendChatMessageRequestDto
import com.telefam.tele.app.data.TelefamStickerCatalogRequestDto
import com.telefam.tele.app.data.TelefamStickerCatalogResponseDto
import com.telefam.tele.app.data.TelefamUpdateChatPrefsRequestDto
import com.telefam.tele.app.data.local.TelefamCachedContactEntity
import com.telefam.tele.app.data.local.TelefamCachedStickerEntity
import com.telefam.tele.app.data.local.TelefamChatConversationEntity
import com.telefam.tele.app.data.local.TelefamChatMessageEntity
import com.telefam.tele.app.data.local.TelefamE2eeStateEntity
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TelefamProfileAndSyncTest {

    private lateinit var tempMediaDir: File
    private lateinit var cipherBox: JvmAesGcmCipherBox

    private class JvmAesGcmCipherBox : TelefamCipherBox {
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

    private class InMemoryProfileDao : TelefamProfileDao {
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

        override fun observeProfile(userId: String): Flow<TelefamProfileEntity?> =
            profiles.map { it[userId] }

        override suspend fun getProfileOnce(userId: String): TelefamProfileEntity? =
            profiles.value[userId]

        override suspend fun upsertProfile(entity: TelefamProfileEntity) {
            profiles.value = profiles.value + (entity.userId to entity)
        }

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

        override suspend fun deleteProfile(userId: String) {
            profiles.value = profiles.value - userId
        }

        override suspend fun deletePendingOpsForUser(userId: String) {
            pendingOps.value = pendingOps.value.filterValues { it.userId != userId }
        }

        override fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamCachedContactEntity>> =
            contacts.map { map ->
                map.values.filter { it.viewerUserId == viewerUserId }
                    .sortedWith(compareBy<TelefamCachedContactEntity> { it.displayOrder }.thenByDescending { it.updatedAtMs })
            }

        override suspend fun getCachedContactsOnce(viewerUserId: String): List<TelefamCachedContactEntity> =
            contacts.value.values.filter { it.viewerUserId == viewerUserId }
                .sortedWith(compareBy<TelefamCachedContactEntity> { it.displayOrder }.thenByDescending { it.updatedAtMs })

        override suspend fun getCachedContact(viewerUserId: String, targetUserId: String): TelefamCachedContactEntity? =
            contacts.value[viewerUserId to targetUserId]

        override suspend fun upsertCachedContacts(entities: List<TelefamCachedContactEntity>) {
            val mutable = contacts.value.toMutableMap()
            for (entity in entities) {
                mutable[entity.viewerUserId to entity.userId] = entity
            }
            contacts.value = mutable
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

        override fun observeSettings(userId: String): Flow<TelefamUserSettingsEntity?> =
            settings.map { it[userId] }

        override suspend fun getSettingsOnce(userId: String): TelefamUserSettingsEntity? =
            settings.value[userId]

        override suspend fun upsertSettings(entity: TelefamUserSettingsEntity) {
            settings.value = settings.value + (entity.userId to entity)
        }

        override suspend fun deleteSettings(userId: String) {
            settings.value = settings.value - userId
        }

        override suspend fun getE2eeStateOnce(userId: String): TelefamE2eeStateEntity? =
            e2eeStates.value[userId]

        override suspend fun upsertE2eeState(entity: TelefamE2eeStateEntity) {
            e2eeStates.value = e2eeStates.value + (entity.userId to entity)
        }

        override suspend fun deleteE2eeState(userId: String) {
            e2eeStates.value = e2eeStates.value - userId
        }

        override fun observeConversations(ownerUserId: String): Flow<List<TelefamChatConversationEntity>> =
            conversations.map { map ->
                map.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.updatedAtMs }
            }

        override suspend fun getConversationOnce(
            ownerUserId: String,
            conversationId: String
        ): TelefamChatConversationEntity? = conversations.value[ownerUserId to conversationId]

        override suspend fun getConversationByPeerOnce(
            ownerUserId: String,
            peerUserId: String
        ): TelefamChatConversationEntity? = conversations.value.values
            .filter { it.ownerUserId == ownerUserId && it.peerUserId == peerUserId }
            .maxByOrNull { it.updatedAtMs }

        override suspend fun upsertConversation(entity: TelefamChatConversationEntity) {
            conversations.value = conversations.value + ((entity.ownerUserId to entity.conversationId) to entity)
        }

        override suspend fun upsertConversations(entities: List<TelefamChatConversationEntity>) {
            val mutable = conversations.value.toMutableMap()
            for (entity in entities) {
                mutable[entity.ownerUserId to entity.conversationId] = entity
            }
            conversations.value = mutable
        }

        override suspend fun deleteConversationsForUser(ownerUserId: String) {
            conversations.value = conversations.value.filterKeys { it.first != ownerUserId }
        }

        override fun observeMessagesForConversation(
            ownerUserId: String,
            conversationId: String,
            nowMs: Long
        ): Flow<List<TelefamChatMessageEntity>> = messages.map { map ->
            map.values.filter {
                it.ownerUserId == ownerUserId &&
                    it.conversationId == conversationId &&
                    (it.expiresAtMs == null || it.expiresAtMs!! > nowMs)
            }.sortedBy { it.createdAtMs }
        }

        override fun observeMessagesForPeer(
            ownerUserId: String,
            peerUserId: String,
            nowMs: Long
        ): Flow<List<TelefamChatMessageEntity>> = messages.map { map ->
            map.values.filter {
                it.ownerUserId == ownerUserId &&
                    it.peerUserId == peerUserId &&
                    (it.expiresAtMs == null || it.expiresAtMs!! > nowMs)
            }.sortedBy { it.createdAtMs }
        }

        override suspend fun getMessagesForConversationOnce(
            ownerUserId: String,
            conversationId: String
        ): List<TelefamChatMessageEntity> = messages.value.values.filter {
            it.ownerUserId == ownerUserId && it.conversationId == conversationId
        }.sortedBy { it.createdAtMs }

        override suspend fun getMessagesForPeerOnce(
            ownerUserId: String,
            peerUserId: String
        ): List<TelefamChatMessageEntity> = messages.value.values.filter {
            it.ownerUserId == ownerUserId && it.peerUserId == peerUserId
        }.sortedBy { it.createdAtMs }

        override suspend fun getMessageOnce(
            ownerUserId: String,
            messageId: String
        ): TelefamChatMessageEntity? = messages.value[ownerUserId to messageId]

        override suspend fun upsertMessage(entity: TelefamChatMessageEntity) {
            messages.value = messages.value + ((entity.ownerUserId to entity.messageId) to entity)
        }

        override suspend fun upsertMessages(entities: List<TelefamChatMessageEntity>) {
            val mutable = messages.value.toMutableMap()
            for (entity in entities) {
                mutable[entity.ownerUserId to entity.messageId] = entity
            }
            messages.value = mutable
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
            stickers.value.values.filter { category.isBlank() || it.category == category }
                .sortedBy { it.sortOrder }

        override suspend fun upsertStickers(entities: List<TelefamCachedStickerEntity>) {
            val mutable = stickers.value.toMutableMap()
            for (entity in entities) {
                mutable[entity.stickerId] = entity
            }
            stickers.value = mutable
        }

        override suspend fun getVerifiedSafetyOnce(
            ownerUserId: String,
            peerUserId: String
        ): TelefamVerifiedSafetyEntity? = verifiedSafety.value[ownerUserId to peerUserId]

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

    private class FakeSessionStorage(
        initialSession: TelefamAuthSessionResponseDto
    ) : TelefamSessionStorage {
        var session: TelefamAuthSessionResponseDto? = initialSession
        var theme: TelefamThemeMode = TelefamThemeMode.SYSTEM

        override suspend fun loadSession(): TelefamAuthSessionResponseDto? = session
        override suspend fun saveSession(session: TelefamAuthSessionResponseDto) {
            this.session = session
        }
        override suspend fun clearSession() {
            this.session = null
        }
        override suspend fun loadThemeMode(): TelefamThemeMode = theme
        override suspend fun saveThemeMode(mode: TelefamThemeMode) {
            this.theme = mode
        }
    }

    private class FakeProfileApi : TelefamAuthApi {
        val uploadedRequests = mutableListOf<TelefamUploadMediaRequestDto>()
        val updatedRequests = mutableListOf<TelefamUpdateProfileRequestDto>()
        var serverProfile = TelefamUserProfileDto(
            userId = "user-profile-1",
            displayName = "Telefam User",
            username = "tele2448",
            phoneVerified = true,
            verifiedPhoneCountryIso = "KE",
            countryIso = "KE",
            countryTrustLevel = "VERIFIED_PHONE",
            backgroundMediaIds = listOf("bg_existing_1")
        )

        override suspend fun sendOtp(
            phoneE164: String,
            countryIso: String,
            deviceFpHash: String
        ): TelefamResult<TelefamSendOtpResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))

        override suspend fun verifyOtp(
            challengeId: String,
            phoneE164: String,
            otpCode: String,
            deviceFpHash: String
        ): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))

        override suspend fun authenticateWithGoogle(
            idToken: String,
            deviceFpHash: String
        ): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))

        override suspend fun refreshSession(
            refreshToken: String,
            deviceFpHash: String
        ): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))

        override suspend fun logout(
            sessionToken: String,
            deviceFpHash: String,
            refreshToken: String?
        ): TelefamResult<Unit> = TelefamResult.Success(Unit)

        override suspend fun fetchProfile(
            sessionToken: String,
            deviceFpHash: String
        ): TelefamResult<TelefamUserProfileDto> = TelefamResult.Success(serverProfile)

        override suspend fun updateProfile(
            request: TelefamUpdateProfileRequestDto
        ): TelefamResult<TelefamUserProfileDto> {
            updatedRequests.add(request)
            serverProfile = serverProfile.copy(
                displayName = request.displayName,
                username = request.username,
                bio = request.bio,
                gender = request.gender,
                countryIso = request.countryIso ?: serverProfile.countryIso,
                backgroundMediaIds = request.backgroundMediaIds ?: serverProfile.backgroundMediaIds,
                profileVersion = serverProfile.profileVersion + 1
            )
            return TelefamResult.Success(serverProfile)
        }

        override suspend fun uploadSanitizedMedia(
            request: TelefamUploadMediaRequestDto
        ): TelefamResult<TelefamMediaUploadResponseDto> {
            uploadedRequests.add(request)
            val newId = "srv_${request.mediaType.lowercase()}_${uploadedRequests.size}"
            serverProfile = if (request.mediaType == "AVATAR") {
                serverProfile.copy(
                    avatarMediaId = newId,
                    profileVersion = serverProfile.profileVersion + 1
                )
            } else {
                val bgs = serverProfile.backgroundMediaIds.toMutableList()
                if (request.slotIndex < bgs.size) bgs[request.slotIndex] = newId else bgs.add(newId)
                serverProfile.copy(
                    backgroundMediaIds = bgs.take(5),
                    profileVersion = serverProfile.profileVersion + 1
                )
            }
            return TelefamResult.Success(
                TelefamMediaUploadResponseDto(
                    mediaId = newId,
                    mediaType = request.mediaType,
                    slotIndex = request.slotIndex,
                    sha256Fingerprint = "deadbeef",
                    byteSize = 128,
                    width = 720,
                    height = 720,
                    profile = serverProfile
                )
            )
        }

        val followRequests = mutableListOf<TelefamFollowActionRequestDto>()
        val nicknameRequests = mutableListOf<TelefamSetNicknameRequestDto>()
        val blockRequests = mutableListOf<TelefamBlockUserRequestDto>()
        val reportRequests = mutableListOf<TelefamReportUserRequestDto>()
        var failFollowWithRateLimit = false
        var remoteContacts = mutableListOf(
            TelefamContactSummaryDto(
                userId = "contact-2",
                displayName = "Amina Wanjiku",
                username = "amina_ke",
                bio = "Nairobi photographer",
                countryIso = "KE",
                avatarMediaId = "srv_av_amina",
                backgroundMediaIds = listOf("srv_bg_amina_1", "srv_bg_amina_2"),
                followersCount = 12,
                followingCount = 4,
                subscribersCount = 3,
                relation = TelefamContactRelationDto(
                    followingByViewer = false,
                    followedByTarget = true,
                    isFriends = false
                ),
                profileLink = "https://telefam.app/@amina_ke",
                updatedAtEpochMs = 1_700_000_000_000L
            )
        )

        override suspend fun downloadSanitizedMedia(
            sessionToken: String,
            deviceFpHash: String,
            mediaId: String
        ): TelefamResult<TelefamDownloadMediaResponseDto> =
            TelefamResult.Success(
                TelefamDownloadMediaResponseDto(
                    mediaId = mediaId,
                    mimeType = "image/jpeg",
                    sha256Fingerprint = "deadbeef",
                    bytesB64 = TelefamNativeCore.encodeBase64(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02))
                )
            )

        override suspend fun listContactsDirectory(
            request: TelefamContactsDirectoryRequestDto
        ): TelefamResult<TelefamContactsDirectoryResponseDto> {
            val filtered = remoteContacts.filter {
                !it.relation.isBlockedByViewer &&
                    TelefamClientProfileSanitizer.matchesContactQuery(it, request.query)
            }
            return TelefamResult.Success(
                TelefamContactsDirectoryResponseDto(
                    items = filtered,
                    nextCursor = null,
                    hasMore = false,
                    totalCount = filtered.size
                )
            )
        }

        override suspend fun fetchContactProfile(
            request: TelefamViewUserProfileRequestDto
        ): TelefamResult<TelefamContactSummaryDto> {
            val found = remoteContacts.firstOrNull { it.userId == request.targetUserId }
                ?: return TelefamResult.Failure(TelefamApiFailure.GenericError("Generic error"))
            return TelefamResult.Success(found)
        }

        override suspend fun mutateFollow(
            request: TelefamFollowActionRequestDto
        ): TelefamResult<TelefamFollowActionResponseDto> {
            if (failFollowWithRateLimit) {
                return TelefamResult.Failure(TelefamApiFailure.GenericError("An error has occurred. Please try again."))
            }
            followRequests.add(request)
            val idx = remoteContacts.indexOfFirst { it.userId == request.targetUserId }
            val current = if (idx >= 0) remoteContacts[idx] else TelefamContactSummaryDto(
                userId = request.targetUserId,
                displayName = "Telefam User",
                username = "teleuser"
            )
            val wasFollowing = current.relation.followingByViewer
            val nextFollowers = when {
                request.follow && !wasFollowing -> current.followersCount + 1
                !request.follow && wasFollowing -> (current.followersCount - 1).coerceAtLeast(0)
                else -> current.followersCount
            }
            val updatedTarget = current.copy(
                followersCount = nextFollowers,
                relation = current.relation.copy(
                    followingByViewer = request.follow,
                    isFriends = request.follow && current.relation.followedByTarget
                )
            )
            if (idx >= 0) remoteContacts[idx] = updatedTarget
            val nextOwnerFollowing = when {
                request.follow && !wasFollowing -> serverProfile.followingCount + 1
                !request.follow && wasFollowing -> (serverProfile.followingCount - 1).coerceAtLeast(0)
                else -> serverProfile.followingCount
            }
            serverProfile = serverProfile.copy(followingCount = nextOwnerFollowing)
            return TelefamResult.Success(
                TelefamFollowActionResponseDto(
                    targetProfile = updatedTarget,
                    ownerProfile = serverProfile
                )
            )
        }

        override suspend fun setContactNickname(
            request: TelefamSetNicknameRequestDto
        ): TelefamResult<TelefamContactSummaryDto> {
            nicknameRequests.add(request)
            val idx = remoteContacts.indexOfFirst { it.userId == request.targetUserId }
            val current = if (idx >= 0) remoteContacts[idx] else TelefamContactSummaryDto(
                userId = request.targetUserId,
                displayName = "Telefam User",
                username = "teleuser"
            )
            val clean = TelefamClientProfileSanitizer.sanitizeNickname(request.nickname)
            val updated = current.copy(relation = current.relation.copy(nickname = clean.takeIf { it.isNotBlank() }))
            if (idx >= 0) remoteContacts[idx] = updated
            return TelefamResult.Success(updated)
        }

        override suspend fun setUserBlockState(
            request: TelefamBlockUserRequestDto
        ): TelefamResult<TelefamBlockUserResponseDto> {
            blockRequests.add(request)
            val idx = remoteContacts.indexOfFirst { it.userId == request.targetUserId }
            val current = if (idx >= 0) remoteContacts[idx] else TelefamContactSummaryDto(
                userId = request.targetUserId,
                displayName = "Telefam User",
                username = "teleuser"
            )
            val updated = current.copy(
                relation = current.relation.copy(
                    isBlockedByViewer = request.block,
                    followingByViewer = if (request.block) false else current.relation.followingByViewer,
                    isFriends = if (request.block) false else current.relation.isFriends
                )
            )
            if (idx >= 0) remoteContacts[idx] = updated
            return TelefamResult.Success(
                TelefamBlockUserResponseDto(
                    targetProfile = updated,
                    ownerProfile = serverProfile
                )
            )
        }

        override suspend fun submitUserReport(
            request: TelefamReportUserRequestDto
        ): TelefamResult<TelefamReportUserResponseDto> {
            reportRequests.add(request)
            return TelefamResult.Success(
                TelefamReportUserResponseDto(
                    reportId = "rep_${reportRequests.size}",
                    status = "SUBMITTED",
                    submittedAtEpochMs = System.currentTimeMillis()
                )
            )
        }

        val privacyUpdateRequests = mutableListOf<TelefamUpdatePrivacyRequestDto>()
        val appearanceUpdateRequests = mutableListOf<TelefamUpdateAppearanceRequestDto>()
        var serverPrivacy = TelefamPrivacySettingsDto()
        var serverAppearance = TelefamAppearanceSettingsDto()

        override suspend fun fetchPrivacySettings(
            request: TelefamGetSettingsRequestDto
        ): TelefamResult<TelefamPrivacySettingsDto> = TelefamResult.Success(serverPrivacy)

        override suspend fun updatePrivacySettings(
            request: TelefamUpdatePrivacyRequestDto
        ): TelefamResult<TelefamPrivacySettingsDto> {
            privacyUpdateRequests.add(request)
            serverPrivacy = TelefamClientProfileSanitizer.sanitizePrivacySettings(
                TelefamPrivacySettingsDto(
                    whoCanScreenshot = request.whoCanScreenshot,
                    onlineIndicators = request.onlineIndicators,
                    typingIndicators = request.typingIndicators,
                    readReceipt = request.readReceipt,
                    forwardMessage = request.forwardMessage,
                    copyMessage = request.copyMessage,
                    saveMedia = request.saveMedia,
                    messageRequest = request.messageRequest,
                    allowCalls = request.allowCalls,
                    settingsVersion = serverPrivacy.settingsVersion + 1,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
            return TelefamResult.Success(serverPrivacy)
        }

        override suspend fun fetchAppearanceSettings(
            request: TelefamGetSettingsRequestDto
        ): TelefamResult<TelefamAppearanceSettingsDto> = TelefamResult.Success(serverAppearance)

        override suspend fun updateAppearanceSettings(
            request: TelefamUpdateAppearanceRequestDto
        ): TelefamResult<TelefamAppearanceSettingsDto> {
            appearanceUpdateRequests.add(request)
            serverAppearance = TelefamAppearanceSettingsDto(
                themeId = TelefamClientProfileSanitizer.sanitizeThemeId(request.themeId),
                bubbleColorId = TelefamClientProfileSanitizer.sanitizeBubbleColorId(request.bubbleColorId),
                appearanceVersion = serverAppearance.appearanceVersion + 1,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            return TelefamResult.Success(serverAppearance)
        }

        override suspend fun registerE2eeKeys(
            request: TelefamRegisterE2eeKeysRequestDto
        ): TelefamResult<TelefamRegisterE2eeKeysResponseDto> = TelefamResult.Success(
            TelefamRegisterE2eeKeysResponseDto(
                registered = true,
                remainingPreKeys = request.oneTimePreKeys.size,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )

        override suspend fun fetchE2eeBundle(
            request: TelefamFetchE2eeBundleRequestDto
        ): TelefamResult<TelefamE2eePreKeyBundleDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))

        override suspend fun saveE2eeBackup(
            request: TelefamSaveE2eeBackupRequestDto
        ): TelefamResult<TelefamE2eeBackupDto> = TelefamResult.Success(
            TelefamE2eeBackupDto(
                exists = true,
                wrappedPayloadB64 = request.wrappedPayloadB64,
                nonceB64 = request.nonceB64,
                tagB64 = request.tagB64,
                saltB64 = request.saltB64,
                kdfIterations = request.kdfIterations
            )
        )

        override suspend fun restoreE2eeBackup(
            request: TelefamRestoreE2eeBackupRequestDto
        ): TelefamResult<TelefamE2eeBackupDto> = TelefamResult.Success(TelefamE2eeBackupDto(exists = false))

        override suspend fun listConversations(
            request: TelefamListConversationsRequestDto
        ): TelefamResult<TelefamListConversationsResponseDto> = TelefamResult.Success(
            TelefamListConversationsResponseDto()
        )

        override suspend fun listMessages(
            request: TelefamListMessagesRequestDto
        ): TelefamResult<TelefamListMessagesResponseDto> = TelefamResult.Success(
            TelefamListMessagesResponseDto(
                conversationId = "conv_stub",
                peerProfile = TelefamContactSummaryDto(
                    userId = request.peerUserId,
                    displayName = "Telefam User",
                    username = "teleuser"
                )
            )
        )

        override suspend fun sendChatMessage(
            request: TelefamSendChatMessageRequestDto
        ): TelefamResult<TelefamChatMessageWireDto> = TelefamResult.Success(
            TelefamChatMessageWireDto(
                messageId = request.clientMessageId,
                conversationId = "conv_stub",
                senderId = serverProfile.userId,
                recipientId = request.recipientUserId,
                ciphertextType = request.ciphertextType,
                ciphertextB64 = request.ciphertextB64,
                senderDeviceId = request.senderDeviceId,
                replyToMessageId = request.replyToMessageId,
                contentKind = request.contentKind,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )

        override suspend fun markChatReceipt(
            request: TelefamChatReceiptRequestDto
        ): TelefamResult<TelefamChatReceiptResponseDto> = TelefamResult.Success(
            TelefamChatReceiptResponseDto(
                updatedCount = request.messageIds.size,
                receiptType = request.receiptType,
                timestampEpochMs = System.currentTimeMillis()
            )
        )

        override suspend fun updateChatPreferences(
            request: TelefamUpdateChatPrefsRequestDto
        ): TelefamResult<TelefamChatPrefsResponseDto> = TelefamResult.Success(
            TelefamChatPrefsResponseDto(
                conversationId = "conv_stub",
                mutedUntilEpochMs = 0L,
                disappearingTtlSeconds = request.disappearingTtlSeconds ?: 0L
            )
        )

        override suspend fun listChatMediaHistory(
            request: TelefamChatMediaHistoryRequestDto
        ): TelefamResult<TelefamChatMediaHistoryResponseDto> = TelefamResult.Success(
            TelefamChatMediaHistoryResponseDto(conversationId = "conv_stub")
        )

        override suspend fun queryStickerCatalog(
            request: TelefamStickerCatalogRequestDto
        ): TelefamResult<TelefamStickerCatalogResponseDto> = TelefamResult.Success(
            TelefamStickerCatalogResponseDto()
        )
    }

    @Before
    fun setUp() {
        tempMediaDir = Files.createTempDirectory("telefam_media_test_").toFile()
        cipherBox = JvmAesGcmCipherBox()
    }

    @After
    fun tearDown() {
        tempMediaDir.deleteRecursively()
    }

    @Test
    fun `client profile sanitizer strips markup control chars and enforces username rules while keeping emojis`() {
        val dirtyName = "<script>alert(1)</script> Collins \u202E 🚀\n"
        val cleanName = TelefamClientProfileSanitizer.sanitizeDisplayName(dirtyName)
        assertFalse(cleanName.contains("<script>"))
        assertFalse(cleanName.contains("\u202E"))
        assertTrue(cleanName.contains("Collins"))
        assertTrue(cleanName.contains("🚀"))

        val dirtyHandle = "  @Tele_User!99  "
        assertEquals("tele_user99", TelefamClientProfileSanitizer.sanitizeUsernameDraft(dirtyHandle))
        assertTrue(TelefamClientProfileSanitizer.isValidUsername("tele_user99"))
        assertFalse(TelefamClientProfileSanitizer.isValidUsername("ab"))

        val dirtyBio = "<b>Dev</b>\u0007\n\n\n\nBuilder 🌍"
        val cleanBio = TelefamClientProfileSanitizer.sanitizeBio(dirtyBio)
        assertFalse(cleanBio.contains("<b>"))
        assertTrue(cleanBio.contains("Dev"))
        assertTrue(cleanBio.contains("Builder 🌍"))

        assertEquals("KE", TelefamClientProfileSanitizer.sanitizeCountryIso(" ke "))
        assertNull(TelefamClientProfileSanitizer.sanitizeCountryIso("KENYA"))
    }

    @Test
    fun `offline profile edits and media encrypt at rest and sync automatically when online returns`() = runTest {
        var online = false
        val dao = InMemoryProfileDao()
        val mediaCache = TelefamEncryptedMediaCache(tempMediaDir, cipherBox)
        val fakeApi = FakeProfileApi()

        val now = System.currentTimeMillis()
        val session = TelefamAuthSessionResponseDto(
            userId = "user-profile-1",
            sessionToken = "tok-access-1",
            refreshToken = "tok-refresh-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 678",
            expiresAtEpochMs = now + 900_000L,
            refreshExpiresAtEpochMs = now + 86_400_000L,
            profile = fakeApi.serverProfile
        )
        val sessionStore = FakeSessionStorage(session)
        var backgroundSyncScheduled = 0

        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = sessionStore,
            authApi = fakeApi,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_hash_0123456789" },
            isNetworkAvailable = { online },
            detectedCountryIsoProvider = { "KE" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "Generic error" },
            scheduleBackgroundSync = { backgroundSyncScheduled++ }
        )

        repo.seedInitialProfile(session)

        // Verify stored Room row encrypts sensitive fields at rest
        val rawRow = dao.getProfileOnce("user-profile-1")
        assertNotNull(rawRow)
        assertFalse(rawRow!!.encryptedProfileJson.contains("tele2448"))
        assertFalse(rawRow.encryptedProfileJson.contains("Telefam User"))

        // Edit profile offline: untouched backgrounds remain preserved, text changes apply immediately
        repo.updateProfileOfflineFirst(
            userId = "user-profile-1",
            displayName = "Collins Rono ✨",
            username = "@collins_dev",
            bio = "Building Telefam 🚀",
            gender = "MALE",
            countryIso = "KE",
            backgroundMediaIds = null,
            removeAvatar = false
        )

        // Stage cropped avatar while still offline
        val sampleJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x11, 0x22)
        repo.stageMediaOfflineFirst(
            userId = "user-profile-1",
            mediaType = "AVATAR",
            slotIndex = 0,
            processed = TelefamProcessedUploadImage(
                jpegBytes = sampleJpeg,
                sha256Hex = "abc123",
                width = 720,
                height = 720
            )
        )

        val offlineState = repo.observeProfile("user-profile-1").first()
        assertEquals(2, offlineState.pendingSyncCount)
        assertEquals("Collins Rono ✨", offlineState.profile?.displayName)
        assertEquals("collins_dev", offlineState.profile?.username)
        assertTrue(offlineState.profile?.avatarMediaId?.startsWith("local_av_") == true)
        assertEquals(listOf("bg_existing_1"), offlineState.profile?.backgroundMediaIds)
        assertTrue(backgroundSyncScheduled >= 2)
        assertEquals(0, fakeApi.updatedRequests.size)
        assertEquals(0, fakeApi.uploadedRequests.size)

        // Simulate connectivity returning later via background WorkManager / app resume
        online = true
        val synced = repo.syncPendingOperations()
        assertTrue(synced)

        val afterSync = repo.observeProfile("user-profile-1").first()
        assertEquals(0, afterSync.pendingSyncCount)
        assertEquals(1, fakeApi.updatedRequests.size)
        assertNull(fakeApi.updatedRequests.first().backgroundMediaIds)
        assertEquals(1, fakeApi.uploadedRequests.size)
        assertEquals("srv_avatar_1", afterSync.profile?.avatarMediaId)
        assertEquals(listOf("bg_existing_1"), afterSync.profile?.backgroundMediaIds)

        // Cached media promoted to server key and remains decryptable offline
        online = false
        val cachedBytes = repo.loadDecryptedMediaBytes("srv_avatar_1")
        assertNotNull(cachedBytes)
        assertTrue(cachedBytes!!.contentEquals(sampleJpeg))
    }

    @Test
    fun `google unverified account autofills country as untrusted unless phone is verified`() = runTest {
        val dao = InMemoryProfileDao()
        val mediaCache = TelefamEncryptedMediaCache(tempMediaDir, cipherBox)
        val fakeApi = FakeProfileApi()
        val session = TelefamAuthSessionResponseDto(
            userId = "google-user-1",
            sessionToken = "tok-g",
            refreshToken = "ref-g",
            authMethod = "GOOGLE",
            displayIdentifier = "user@telefam.dev",
            expiresAtEpochMs = System.currentTimeMillis() + 600_000L,
            refreshExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            profile = TelefamUserProfileDto(
                userId = "google-user-1",
                displayName = "Telefam User",
                username = "telegoog",
                phoneVerified = false,
                countryIso = null,
                countryTrustLevel = "UNVERIFIED"
            )
        )
        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = FakeSessionStorage(session),
            authApi = fakeApi,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_hash" },
            isNetworkAvailable = { false },
            detectedCountryIsoProvider = { "JP" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "Error" },
            scheduleBackgroundSync = {}
        )

        repo.seedInitialProfile(session)
        val cached = repo.observeProfile("google-user-1").first().profile
        assertNotNull(cached)
        assertEquals("JP", cached!!.countryIso)
        assertEquals("UNVERIFIED", cached.countryTrustLevel)
        assertFalse(cached.phoneVerified)
    }

    @Test
    fun `contacts search matches name username nickname and country name or iso`() {
        val sample = TelefamContactSummaryDto(
            userId = "contact-2",
            displayName = "Amina Wanjiku",
            username = "amina_ke",
            countryIso = "KE",
            relation = TelefamContactRelationDto(nickname = "Nairobi Buddy")
        )
        assertTrue(TelefamClientProfileSanitizer.matchesContactQuery(sample, "kenya"))
        assertTrue(TelefamClientProfileSanitizer.matchesContactQuery(sample, "nairobi"))
        assertTrue(TelefamClientProfileSanitizer.matchesContactQuery(sample, "@amina_ke"))
        assertFalse(TelefamClientProfileSanitizer.matchesContactQuery(sample, "japan"))
        assertEquals("SPAM_BOT", TelefamClientProfileSanitizer.sanitizeReportReason("spam"))
        assertEquals("SCAM_FRAUD", TelefamClientProfileSanitizer.sanitizeReportReason("scam"))
        assertEquals("Clean Buddy", TelefamClientProfileSanitizer.sanitizeNickname("<b>Clean Buddy</b>\u202E"))
    }

    @Test
    fun `offline follow back becomes friends immediately and syncs with nickname block and report when online`() = runTest {
        var online = true
        val dao = InMemoryProfileDao()
        val mediaCache = TelefamEncryptedMediaCache(tempMediaDir, cipherBox)
        val fakeApi = FakeProfileApi()
        val session = TelefamAuthSessionResponseDto(
            userId = "user-profile-1",
            sessionToken = "tok-access-1",
            refreshToken = "tok-refresh-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 678",
            expiresAtEpochMs = System.currentTimeMillis() + 900_000L,
            refreshExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            profile = fakeApi.serverProfile
        )
        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = FakeSessionStorage(session),
            authApi = fakeApi,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_hash_0123456789" },
            isNetworkAvailable = { online },
            detectedCountryIsoProvider = { "KE" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "An error has occurred. Please try again." },
            scheduleBackgroundSync = {}
        )
        repo.seedInitialProfile(session)

        // Hydrate contacts directory while online so Room cache has encrypted entries
        val dirRes = repo.fetchContactsDirectory(
            viewerUserId = "user-profile-1",
            tab = "ALL",
            targetUserId = null,
            query = "",
            cursor = null,
            limit = 20
        )
        assertTrue(dirRes is TelefamResult.Success<*>)
        val cachedBefore = repo.observeCachedContacts("user-profile-1").first()
        assertEquals(1, cachedBefore.size)
        val rawContactRow = dao.getCachedContact("user-profile-1", "contact-2")
        assertNotNull(rawContactRow)
        assertFalse(rawContactRow!!.encryptedContactJson.contains("amina_ke"))

        // Go offline -> follow back -> friends immediately, queued for background sync
        online = false
        val followRes = repo.toggleFollowOfflineFirst("user-profile-1", "contact-2", follow = true)
        assertTrue(followRes is TelefamResult.Success<*>)
        val followData = (followRes as TelefamResult.Success<TelefamFollowActionResponseDto>).data
        assertTrue(followData.targetProfile.relation.followingByViewer)
        assertTrue(followData.targetProfile.relation.isFriends)
        assertEquals(13, followData.targetProfile.followersCount)
        assertEquals(1, followData.ownerProfile.followingCount)

        // Queue nickname and report offline as well
        repo.setNicknameOfflineFirst("user-profile-1", "contact-2", "Best Friend 🌟")
        val updatedNickContact = repo.observeCachedContacts("user-profile-1").first().first { it.userId == "contact-2" }
        assertEquals("Best Friend 🌟", updatedNickContact.relation.nickname)

        val reportRes = repo.submitReportOfflineFirst("user-profile-1", "contact-2", "spam", "<script>bot</script> promo")
        assertTrue(reportRes is TelefamResult.Success<*>)
        assertEquals(3, dao.getPendingOps("user-profile-1").size)
        assertEquals(0, fakeApi.followRequests.size)

        // Network returns -> sync drains follow, nickname, and report
        online = true
        assertTrue(repo.syncPendingOperations())
        assertEquals(0, dao.getPendingOps("user-profile-1").size)
        assertEquals(1, fakeApi.followRequests.size)
        assertEquals(1, fakeApi.nicknameRequests.size)
        assertEquals(1, fakeApi.reportRequests.size)
        assertEquals("SPAM_BOT", fakeApi.reportRequests.first().reasonCode)
        assertFalse(fakeApi.reportRequests.first().details.contains("<script>"))
    }

    @Test
    fun `online rate limit error returns sanitized generic message without noisy wording`() = runTest {
        val dao = InMemoryProfileDao()
        val mediaCache = TelefamEncryptedMediaCache(tempMediaDir, cipherBox)
        val fakeApi = FakeProfileApi().apply { failFollowWithRateLimit = true }
        val session = TelefamAuthSessionResponseDto(
            userId = "user-profile-1",
            sessionToken = "tok-access-1",
            refreshToken = "tok-refresh-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 678",
            expiresAtEpochMs = System.currentTimeMillis() + 900_000L,
            refreshExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            profile = fakeApi.serverProfile
        )
        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = FakeSessionStorage(session),
            authApi = fakeApi,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_hash" },
            isNetworkAvailable = { true },
            detectedCountryIsoProvider = { "KE" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "An error has occurred. Please try again." },
            scheduleBackgroundSync = {}
        )
        repo.seedInitialProfile(session)

        val res = repo.toggleFollowOfflineFirst("user-profile-1", "contact-2", follow = true)
        assertTrue(res is TelefamResult.Failure)
        val msg = (res as TelefamResult.Failure).error.userMessage
        assertEquals("An error has occurred. Please try again.", msg)
    }

    @Test
    fun `offline privacy and appearance settings encrypt at rest and silently sync when online`() = runTest {
        var online = false
        val dao = InMemoryProfileDao()
        val mediaCache = TelefamEncryptedMediaCache(tempMediaDir, cipherBox)
        val fakeApi = FakeProfileApi()
        val session = TelefamAuthSessionResponseDto(
            userId = "user-profile-1",
            sessionToken = "tok-access-1",
            refreshToken = "tok-refresh-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 678",
            expiresAtEpochMs = System.currentTimeMillis() + 900_000L,
            refreshExpiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            profile = fakeApi.serverProfile
        )
        var syncScheduled = 0
        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = FakeSessionStorage(session),
            authApi = fakeApi,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_hash_0123456789" },
            isNetworkAvailable = { online },
            detectedCountryIsoProvider = { "KE" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "An error has occurred. Please try again." },
            scheduleBackgroundSync = { syncScheduled++ }
        )
        repo.seedInitialProfile(session)

        // Update privacy and appearance (theme + decorated bubble) while offline
        repo.updatePrivacyOfflineFirst(
            userId = "user-profile-1",
            settings = TelefamPrivacySettingsDto(
                whoCanScreenshot = "INVALID_VALUE",
                onlineIndicators = "NOBODY",
                typingIndicators = "nobody",
                readReceipt = false,
                forwardMessage = "NOBODY",
                copyMessage = "ANYONE",
                saveMedia = "NOBODY",
                messageRequest = false,
                allowCalls = "NOBODY"
            )
        )
        repo.updateAppearanceOfflineFirst(
            userId = "user-profile-1",
            themeId = "land_dolomite_peaks",
            bubbleColorId = "aurora_teal"
        )

        val rawSettingsRow = dao.getSettingsOnce("user-profile-1")
        assertNotNull(rawSettingsRow)
        assertFalse(rawSettingsRow!!.encryptedSettingsJson.contains("land_dolomite_peaks"))
        assertFalse(rawSettingsRow.encryptedSettingsJson.contains("aurora_teal"))
        assertFalse(rawSettingsRow.encryptedSettingsJson.contains("NOBODY"))

        val offlineBundle = repo.observeSettingsBundle("user-profile-1").first()
        assertEquals("ANYONE", offlineBundle.privacy.whoCanScreenshot)
        assertEquals("NOBODY", offlineBundle.privacy.onlineIndicators)
        assertEquals("NOBODY", offlineBundle.privacy.typingIndicators)
        assertFalse(offlineBundle.privacy.readReceipt)
        assertFalse(offlineBundle.privacy.messageRequest)
        assertEquals("land_dolomite_peaks", offlineBundle.appearance.themeId)
        assertEquals("aurora_teal", offlineBundle.appearance.bubbleColorId)
        assertEquals(2, dao.getPendingOps("user-profile-1").size)
        assertTrue(syncScheduled >= 2)
        assertEquals(0, fakeApi.privacyUpdateRequests.size)
        assertEquals(0, fakeApi.appearanceUpdateRequests.size)

        // Validate catalog has 10 distinct decorated bubble colors and allowlist rejects forged IDs
        assertEquals(10, TelefamThemesCatalog.bubbles.size)
        assertEquals(10, TelefamThemesCatalog.bubbles.map { it.decoration }.distinct().size)
        assertEquals("classic_crimson", TelefamClientProfileSanitizer.sanitizeThemeId("<script>evil</script>"))
        assertEquals("crimson_classic", TelefamClientProfileSanitizer.sanitizeBubbleColorId("forged_bubble"))

        // Connectivity returns -> silent background sync pushes settings to server
        online = true
        assertTrue(repo.syncPendingOperations())
        assertEquals(0, dao.getPendingOps("user-profile-1").size)
        assertEquals(1, fakeApi.privacyUpdateRequests.size)
        assertEquals(1, fakeApi.appearanceUpdateRequests.size)
        assertEquals("land_dolomite_peaks", fakeApi.serverAppearance.themeId)
        assertEquals("aurora_teal", fakeApi.serverAppearance.bubbleColorId)
        assertEquals("NOBODY", fakeApi.serverPrivacy.allowCalls)
    }
}
