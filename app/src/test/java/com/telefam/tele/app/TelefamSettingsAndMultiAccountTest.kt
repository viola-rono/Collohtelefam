package com.telefam.tele.app

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamAccountDataExportDto
import com.telefam.tele.app.data.TelefamAgreePoliciesRequestDto
import com.telefam.tele.app.data.TelefamApiFailure
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamAuthApi
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamBlockUserRequestDto
import com.telefam.tele.app.data.TelefamBlockUserResponseDto
import com.telefam.tele.app.data.TelefamBlockedUsersResponseDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryRequestDto
import com.telefam.tele.app.data.TelefamChatMediaHistoryResponseDto
import com.telefam.tele.app.data.TelefamChatMessageWireDto
import com.telefam.tele.app.data.TelefamChatPrefsResponseDto
import com.telefam.tele.app.data.TelefamChatReceiptRequestDto
import com.telefam.tele.app.data.TelefamChatReceiptResponseDto
import com.telefam.tele.app.data.TelefamCipherBox
import com.telefam.tele.app.data.TelefamClientProfileSanitizer
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContactsDirectoryRequestDto
import com.telefam.tele.app.data.TelefamContactsDirectoryResponseDto
import com.telefam.tele.app.data.TelefamContentPreferencesDto
import com.telefam.tele.app.data.TelefamDeleteAccountConfirmRequestDto
import com.telefam.tele.app.data.TelefamDeleteAccountResponseDto
import com.telefam.tele.app.data.TelefamDeleteOtpSendRequestDto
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
import com.telefam.tele.app.data.TelefamListProblemTicketsResponseDto
import com.telefam.tele.app.data.TelefamMediaUploadResponseDto
import com.telefam.tele.app.data.TelefamMultiAccountVaultDto
import com.telefam.tele.app.data.TelefamNotificationSettingsDto
import com.telefam.tele.app.data.TelefamPhoneVerifyConfirmRequestDto
import com.telefam.tele.app.data.TelefamPhoneVerifySendRequestDto
import com.telefam.tele.app.data.TelefamPolicyStatusDto
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamProblemTicketDto
import com.telefam.tele.app.data.TelefamProfileRepository
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysRequestDto
import com.telefam.tele.app.data.TelefamRegisterE2eeKeysResponseDto
import com.telefam.tele.app.data.TelefamReportUserRequestDto
import com.telefam.tele.app.data.TelefamReportUserResponseDto
import com.telefam.tele.app.data.TelefamRestoreE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamResult
import com.telefam.tele.app.data.TelefamSaveE2eeBackupRequestDto
import com.telefam.tele.app.data.TelefamSavedAccountSummaryDto
import com.telefam.tele.app.data.TelefamSendChatMessageRequestDto
import com.telefam.tele.app.data.TelefamSendOtpResponseDto
import com.telefam.tele.app.data.TelefamSessionRefreshCoordinator
import com.telefam.tele.app.data.TelefamSessionRefreshOutcome
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamSetNicknameRequestDto
import com.telefam.tele.app.data.TelefamStickerCatalogRequestDto
import com.telefam.tele.app.data.TelefamStickerCatalogResponseDto
import com.telefam.tele.app.data.TelefamSubmitProblemTicketRequestDto
import com.telefam.tele.app.data.TelefamThemeMode
import com.telefam.tele.app.data.TelefamUpdateAppearanceRequestDto
import com.telefam.tele.app.data.TelefamUpdateChatPrefsRequestDto
import com.telefam.tele.app.data.TelefamUpdateContentPrefsRequestDto
import com.telefam.tele.app.data.TelefamUpdateNotificationsRequestDto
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
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
import com.telefam.tele.app.data.local.TelefamPendingSyncEntity
import com.telefam.tele.app.data.local.TelefamProblemTicketEntity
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

class TelefamSettingsAndMultiAccountTest {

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

    private class InMemorySettingsDao : TelefamProfileDao {
        private val profiles = MutableStateFlow<Map<String, TelefamProfileEntity>>(emptyMap())
        private val pendingOps = MutableStateFlow<Map<String, TelefamPendingSyncEntity>>(emptyMap())
        private val contacts = MutableStateFlow<Map<Pair<String, String>, TelefamCachedContactEntity>>(emptyMap())
        private val settings = MutableStateFlow<Map<String, TelefamUserSettingsEntity>>(emptyMap())
        private val e2eeStates = MutableStateFlow<Map<String, TelefamE2eeStateEntity>>(emptyMap())
        private val conversations = MutableStateFlow<Map<Pair<String, String>, TelefamChatConversationEntity>>(emptyMap())
        private val messages = MutableStateFlow<Map<Pair<String, String>, TelefamChatMessageEntity>>(emptyMap())
        private val stickers = MutableStateFlow<Map<String, TelefamCachedStickerEntity>>(emptyMap())
        private val verifiedSafety = MutableStateFlow<Map<Pair<String, String>, TelefamVerifiedSafetyEntity>>(emptyMap())
        private val tickets = MutableStateFlow<Map<Pair<String, String>, TelefamProblemTicketEntity>>(emptyMap())

        override fun observeProfile(userId: String): Flow<TelefamProfileEntity?> = profiles.map { it[userId] }
        override suspend fun getProfileOnce(userId: String): TelefamProfileEntity? = profiles.value[userId]
        override suspend fun upsertProfile(entity: TelefamProfileEntity) { profiles.value = profiles.value + (entity.userId to entity) }
        override suspend fun getPendingOps(userId: String): List<TelefamPendingSyncEntity> =
            pendingOps.value.values.filter { it.userId == userId }.sortedBy { it.createdAtMs }
        override suspend fun getAllPendingOps(): List<TelefamPendingSyncEntity> =
            pendingOps.value.values.sortedBy { it.createdAtMs }
        override fun observePendingCount(userId: String): Flow<Int> =
            pendingOps.map { map -> map.values.count { it.userId == userId } }
        override suspend fun upsertPendingOp(op: TelefamPendingSyncEntity) { pendingOps.value = pendingOps.value + (op.opId to op) }
        override suspend fun deletePendingOp(opId: String) { pendingOps.value = pendingOps.value - opId }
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
        override suspend fun upsertSettings(entity: TelefamUserSettingsEntity) { settings.value = settings.value + (entity.userId to entity) }
        override suspend fun deleteSettings(userId: String) { settings.value = settings.value - userId }
        override suspend fun getE2eeStateOnce(userId: String): TelefamE2eeStateEntity? = e2eeStates.value[userId]
        override suspend fun upsertE2eeState(entity: TelefamE2eeStateEntity) { e2eeStates.value = e2eeStates.value + (entity.userId to entity) }
        override suspend fun deleteE2eeState(userId: String) { e2eeStates.value = e2eeStates.value - userId }
        override fun observeConversations(ownerUserId: String): Flow<List<TelefamChatConversationEntity>> =
            conversations.map { m -> m.values.filter { it.ownerUserId == ownerUserId } }
        override suspend fun getConversationOnce(ownerUserId: String, conversationId: String) = conversations.value[ownerUserId to conversationId]
        override suspend fun getConversationByPeerOnce(ownerUserId: String, peerUserId: String) = null
        override suspend fun upsertConversation(entity: TelefamChatConversationEntity) {}
        override suspend fun upsertConversations(entities: List<TelefamChatConversationEntity>) {}
        override suspend fun deleteConversationsForUser(ownerUserId: String) {
            conversations.value = conversations.value.filterKeys { it.first != ownerUserId }
        }
        override fun observeMessagesForConversation(ownerUserId: String, conversationId: String, nowMs: Long): Flow<List<TelefamChatMessageEntity>> =
            messages.map { emptyList() }
        override fun observeMessagesForPeer(ownerUserId: String, peerUserId: String, nowMs: Long): Flow<List<TelefamChatMessageEntity>> =
            messages.map { emptyList() }
        override suspend fun getMessagesForConversationOnce(ownerUserId: String, conversationId: String) = emptyList<TelefamChatMessageEntity>()
        override suspend fun getMessagesForPeerOnce(ownerUserId: String, peerUserId: String) = emptyList<TelefamChatMessageEntity>()
        override suspend fun getMessageOnce(ownerUserId: String, messageId: String) = null
        override suspend fun upsertMessage(entity: TelefamChatMessageEntity) {}
        override suspend fun upsertMessages(entities: List<TelefamChatMessageEntity>) {}
        override suspend fun deleteMessage(ownerUserId: String, messageId: String) {}
        override suspend fun deleteExpiredMessages(nowMs: Long) {}
        override suspend fun deleteMessagesForUser(ownerUserId: String) {
            messages.value = messages.value.filterKeys { it.first != ownerUserId }
        }
        override suspend fun getStickersOnce(category: String) = emptyList<TelefamCachedStickerEntity>()
        override suspend fun upsertStickers(entities: List<TelefamCachedStickerEntity>) {}
        override suspend fun getVerifiedSafetyOnce(ownerUserId: String, peerUserId: String) = verifiedSafety.value[ownerUserId to peerUserId]
        override suspend fun upsertVerifiedSafety(entity: TelefamVerifiedSafetyEntity) {}
        override suspend fun deleteVerifiedSafetyForUser(ownerUserId: String) {
            verifiedSafety.value = verifiedSafety.value.filterKeys { it.first != ownerUserId }
        }
        override fun observeTickets(ownerUserId: String): Flow<List<TelefamProblemTicketEntity>> =
            tickets.map { m -> m.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.createdAtMs } }
        override suspend fun getTicketsOnce(ownerUserId: String): List<TelefamProblemTicketEntity> =
            tickets.value.values.filter { it.ownerUserId == ownerUserId }.sortedByDescending { it.createdAtMs }
        override suspend fun upsertTicket(entity: TelefamProblemTicketEntity) {
            tickets.value = tickets.value + ((entity.ownerUserId to entity.ticketId) to entity)
        }
        override suspend fun upsertTickets(entities: List<TelefamProblemTicketEntity>) {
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

    private class FakeSettingsAuthApi : TelefamAuthApi {
        var phoneVerifiedOnServer = false
        var notifications = TelefamNotificationSettingsDto()
        var contentPrefs = TelefamContentPreferencesDto()
        var policyStatus = TelefamPolicyStatusDto()
        var privacy = TelefamPrivacySettingsDto()
        val submittedTickets = mutableListOf<TelefamProblemTicketDto>()
        val blockedList = mutableListOf<TelefamContactSummaryDto>()

        override suspend fun fetchNotificationSettings(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(notifications)

        override suspend fun updateNotificationSettings(request: TelefamUpdateNotificationsRequestDto): TelefamResult<TelefamNotificationSettingsDto> {
            notifications = TelefamNotificationSettingsDto(
                pushEnabled = request.pushEnabled,
                messagePreviews = request.messagePreviews,
                emailEnabled = request.emailEnabled,
                smsEnabled = request.smsEnabled,
                activityAlerts = request.activityAlerts,
                soundEnabled = request.soundEnabled,
                settingsVersion = notifications.settingsVersion + 1L,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            return TelefamResult.Success(notifications)
        }

        override suspend fun fetchContentPreferences(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(contentPrefs)

        override suspend fun updateContentPreferences(request: TelefamUpdateContentPrefsRequestDto): TelefamResult<TelefamContentPreferencesDto> {
            contentPrefs = TelefamContentPreferencesDto(
                suggestedContent = request.suggestedContent,
                preferredLanguage = TelefamClientProfileSanitizer.sanitizePreferredLanguage(request.preferredLanguage),
                videoQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(request.videoQuality),
                autoplayMedia = request.autoplayMedia,
                dataSaver = request.dataSaver,
                prefsVersion = contentPrefs.prefsVersion + 1L,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            return TelefamResult.Success(contentPrefs)
        }

        override suspend fun fetchPolicyStatus(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(policyStatus)

        override suspend fun agreePolicies(request: TelefamAgreePoliciesRequestDto): TelefamResult<TelefamPolicyStatusDto> {
            policyStatus = TelefamPolicyStatusDto(
                tosVersion = request.tosVersion,
                privacyVersion = request.privacyVersion,
                guidelinesVersion = request.guidelinesVersion,
                agreed = true,
                agreedAtEpochMs = System.currentTimeMillis()
            )
            return TelefamResult.Success(policyStatus)
        }

        override suspend fun submitProblemTicket(request: TelefamSubmitProblemTicketRequestDto): TelefamResult<TelefamProblemTicketDto> {
            val now = System.currentTimeMillis()
            val dto = TelefamProblemTicketDto(
                ticketId = "srv_tkt_${submittedTickets.size + 1}",
                category = request.category,
                subject = request.subject,
                description = request.description,
                status = "OPEN",
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            submittedTickets.add(dto)
            return TelefamResult.Success(dto)
        }

        override suspend fun listProblemTickets(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(TelefamListProblemTicketsResponseDto(items = submittedTickets.toList()))

        override suspend fun listBlockedUsers(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(TelefamBlockedUsersResponseDto(items = blockedList.toList(), totalCount = blockedList.size))

        override suspend fun exportAccountData(request: TelefamGetSettingsRequestDto) =
            TelefamResult.Success(
                TelefamAccountDataExportDto(
                    exportedAtEpochMs = System.currentTimeMillis(),
                    authMethod = "PHONE_OTP",
                    displayIdentifier = "+254 **** 001",
                    profile = TelefamUserProfileDto("user-alpha", "Alpha User", "alpha_user"),
                    privacy = privacy,
                    notifications = notifications,
                    contentPreferences = contentPrefs,
                    appearance = TelefamAppearanceSettingsDto(),
                    policyStatus = policyStatus,
                    blockedUsersCount = blockedList.size,
                    conversationsCount = 1,
                    tickets = submittedTickets.toList()
                )
            )

        override suspend fun updatePrivacySettings(request: TelefamUpdatePrivacyRequestDto): TelefamResult<TelefamPrivacySettingsDto> {
            val usesContacts = listOf(
                request.whoCanScreenshot, request.onlineIndicators, request.typingIndicators,
                request.forwardMessage, request.copyMessage, request.saveMedia, request.allowCalls,
                request.whoCanSeeVideos, request.whoCanSeeLikes, request.whoCanComment,
                request.whoCanSeeFollowing, request.whoCanMention
            ).any { it == "CONTACTS" }
            if (usesContacts && !phoneVerifiedOnServer) {
                return TelefamResult.Failure(
                    TelefamApiFailure.ServerCode("PHONE_VERIFICATION_REQUIRED", "Verify phone")
                )
            }
            privacy = TelefamPrivacySettingsDto(
                whoCanScreenshot = request.whoCanScreenshot,
                onlineIndicators = request.onlineIndicators,
                typingIndicators = request.typingIndicators,
                readReceipt = request.readReceipt,
                forwardMessage = request.forwardMessage,
                copyMessage = request.copyMessage,
                saveMedia = request.saveMedia,
                messageRequest = request.messageRequest,
                allowCalls = request.allowCalls,
                privateAccount = request.privateAccount,
                activityStatus = request.activityStatus,
                whoCanSeeVideos = request.whoCanSeeVideos,
                whoCanSeeLikes = request.whoCanSeeLikes,
                whoCanComment = request.whoCanComment,
                whoCanSeeFollowing = request.whoCanSeeFollowing,
                whoCanMention = request.whoCanMention,
                settingsVersion = privacy.settingsVersion + 1L,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            return TelefamResult.Success(privacy)
        }

        override suspend fun sendOtp(phoneE164: String, countryIso: String, deviceFpHash: String): TelefamResult<TelefamSendOtpResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun verifyOtp(challengeId: String, phoneE164: String, otpCode: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun authenticateWithGoogle(idToken: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun refreshSession(refreshToken: String, deviceFpHash: String): TelefamResult<TelefamAuthSessionResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun logout(sessionToken: String, deviceFpHash: String, refreshToken: String?) = TelefamResult.Success(Unit)
        override suspend fun fetchProfile(sessionToken: String, deviceFpHash: String) =
            TelefamResult.Success(TelefamUserProfileDto("user-alpha", "Alpha User", "alpha_user", phoneVerified = phoneVerifiedOnServer))
        override suspend fun updateProfile(request: TelefamUpdateProfileRequestDto): TelefamResult<TelefamUserProfileDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun uploadSanitizedMedia(request: TelefamUploadMediaRequestDto): TelefamResult<TelefamMediaUploadResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun downloadSanitizedMedia(sessionToken: String, deviceFpHash: String, mediaId: String): TelefamResult<TelefamDownloadMediaResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun listContactsDirectory(request: TelefamContactsDirectoryRequestDto) = TelefamResult.Success(TelefamContactsDirectoryResponseDto())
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
        override suspend fun fetchPrivacySettings(request: TelefamGetSettingsRequestDto) = TelefamResult.Success(privacy)
        override suspend fun fetchAppearanceSettings(request: TelefamGetSettingsRequestDto) = TelefamResult.Success(TelefamAppearanceSettingsDto())
        override suspend fun updateAppearanceSettings(request: TelefamUpdateAppearanceRequestDto) = TelefamResult.Success(TelefamAppearanceSettingsDto())
        override suspend fun registerE2eeKeys(request: TelefamRegisterE2eeKeysRequestDto): TelefamResult<TelefamRegisterE2eeKeysResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun fetchE2eeBundle(request: TelefamFetchE2eeBundleRequestDto): TelefamResult<TelefamE2eePreKeyBundleDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun saveE2eeBackup(request: TelefamSaveE2eeBackupRequestDto): TelefamResult<TelefamE2eeBackupDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun restoreE2eeBackup(request: TelefamRestoreE2eeBackupRequestDto): TelefamResult<TelefamE2eeBackupDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun listConversations(request: TelefamListConversationsRequestDto) = TelefamResult.Success(TelefamListConversationsResponseDto())
        override suspend fun listMessages(request: TelefamListMessagesRequestDto): TelefamResult<TelefamListMessagesResponseDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun sendChatMessage(request: TelefamSendChatMessageRequestDto): TelefamResult<TelefamChatMessageWireDto> =
            TelefamResult.Failure(TelefamApiFailure.GenericError("unused"))
        override suspend fun markChatReceipt(request: TelefamChatReceiptRequestDto) =
            TelefamResult.Success(TelefamChatReceiptResponseDto(0, "READ", 0L))
        override suspend fun updateChatPreferences(request: TelefamUpdateChatPrefsRequestDto) =
            TelefamResult.Success(TelefamChatPrefsResponseDto("c1", 0L, 0L))
        override suspend fun listChatMediaHistory(request: TelefamChatMediaHistoryRequestDto) =
            TelefamResult.Success(TelefamChatMediaHistoryResponseDto("c1"))
        override suspend fun queryStickerCatalog(request: TelefamStickerCatalogRequestDto) =
            TelefamResult.Success(TelefamStickerCatalogResponseDto())
    }

    private lateinit var tempDir: File

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("telefam_settings_test_").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    private fun makeSession(userId: String, name: String, username: String, phoneVerified: Boolean = true): TelefamAuthSessionResponseDto {
        val now = System.currentTimeMillis()
        return TelefamAuthSessionResponseDto(
            userId = userId,
            sessionToken = "tok_$userId",
            refreshToken = "ref_$userId",
            authMethod = if (phoneVerified) "PHONE_OTP" else "GOOGLE",
            displayIdentifier = if (phoneVerified) "+254 **** 001" else "$username@telefam.app",
            expiresAtEpochMs = now + 900_000L,
            refreshExpiresAtEpochMs = now + 86_400_000L,
            profile = TelefamUserProfileDto(
                userId = userId,
                displayName = name,
                username = username,
                phoneVerified = phoneVerified
            )
        )
    }

    @Test
    fun `sanitizes content prefs, privacy audiences, and problem tickets stripping HTML and bidi`() {
        assertEquals("HIGH", TelefamClientProfileSanitizer.sanitizeVideoQuality(" high "))
        assertEquals("AUTO", TelefamClientProfileSanitizer.sanitizeVideoQuality("4K"))
        assertEquals("sw", TelefamClientProfileSanitizer.sanitizePreferredLanguage("SW"))
        assertEquals("en", TelefamClientProfileSanitizer.sanitizePreferredLanguage("xx"))
        assertEquals("PRIVACY", TelefamClientProfileSanitizer.sanitizeTicketCategory("privacy"))
        assertEquals("OTHER", TelefamClientProfileSanitizer.sanitizeTicketCategory("unknown"))

        val dirtySubject = "<b>Crash</b>\u202E on\nsettings"
        assertEquals("Crash onsettings", TelefamClientProfileSanitizer.sanitizeTicketSubject(dirtySubject))

        val dirtyDesc = "<script>alert(1)</script>Push alerts\u2066 delayed\n\n\n\nin group chats"
        assertEquals("alert(1)Push alerts delayed\n\nin group chats", TelefamClientProfileSanitizer.sanitizeTicketDescription(dirtyDesc))

        val sanitizedPriv = TelefamClientProfileSanitizer.sanitizePrivacySettings(
            TelefamPrivacySettingsDto(
                whoCanSeeVideos = "contacts",
                whoCanComment = "FRIENDS_INVALID",
                whoCanMention = "NOBODY"
            )
        )
        assertEquals("CONTACTS", sanitizedPriv.whoCanSeeVideos)
        assertEquals("ANYONE", sanitizedPriv.whoCanComment)
        assertEquals("NOBODY", sanitizedPriv.whoCanMention)
    }

    @Test
    fun `encrypted multi-account vault serializes switches cleanly and isolates saved accounts`() {
        val cipher = JvmAesGcmCipherBox()
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(TelefamMultiAccountVaultDto::class.java)

        val alpha = makeSession("u-alpha", "Alpha", "alpha_one", phoneVerified = true)
        val beta = makeSession("u-beta", "Beta", "beta_two", phoneVerified = false)

        val initialVault = TelefamMultiAccountVaultDto(
            activeUserId = beta.userId,
            sessionsByUserId = mapOf(alpha.userId to alpha, beta.userId to beta),
            lastActiveByUserId = mapOf(alpha.userId to 1_000L, beta.userId to 2_000L)
        )
        val encryptedBlob = cipher.encrypt(adapter.toJson(initialVault).toByteArray(Charsets.UTF_8))
        assertFalse(encryptedBlob.contains("tok_u-alpha"))
        assertFalse(encryptedBlob.contains("tok_u-beta"))

        val restored = adapter.fromJson(cipher.decrypt(encryptedBlob)!!.toString(Charsets.UTF_8))!!
        assertEquals("u-beta", restored.activeUserId)
        assertEquals(2, restored.sessionsByUserId.size)
        assertEquals("tok_u-alpha", restored.sessionsByUserId["u-alpha"]?.sessionToken)

        // Switching to Alpha updates activeUserId without leaking Beta's session
        val switched = restored.copy(activeUserId = "u-alpha")
        assertEquals("u-alpha", switched.activeUserId)
        assertEquals("alpha_one", switched.sessionsByUserId[switched.activeUserId]?.profile?.username)
    }

    @Test
    fun `offline settings notifications content policies tickets queue encrypted and sync on reconnect with strict user isolation`() = runTest {
        var online = false
        val dao = InMemorySettingsDao()
        val cipherBox = JvmAesGcmCipherBox()
        val api = FakeSettingsAuthApi()
        val mediaCache = TelefamEncryptedMediaCache(File(tempDir, "media"), cipherBox)
        val sessionAlpha = makeSession("user-alpha", "Alpha", "alpha_user")
        val sessionBeta = makeSession("user-beta", "Beta", "beta_user")
        val sessionStorage = object : TelefamSessionStorage {
            private val map = mutableMapOf("user-alpha" to sessionAlpha, "user-beta" to sessionBeta)
            private var activeId: String? = "user-alpha"
            private var theme = TelefamThemeMode.SYSTEM
            override suspend fun loadSession() = activeId?.let { map[it] }
            override suspend fun saveSession(session: TelefamAuthSessionResponseDto) {
                map[session.userId] = session
                activeId = session.userId
            }
            override suspend fun clearSession() { activeId = null }
            override suspend fun loadThemeMode() = theme
            override suspend fun saveThemeMode(mode: TelefamThemeMode) { theme = mode }
            override suspend fun loadSavedAccounts(): List<TelefamSavedAccountSummaryDto> = emptyList()
            override suspend fun switchActiveAccount(userId: String): TelefamAuthSessionResponseDto? {
                activeId = userId
                return map[userId]
            }
        }
        val repo = TelefamProfileRepository(
            profileDao = dao,
            mediaCache = mediaCache,
            sessionStorage = sessionStorage,
            authApi = api,
            cipherBox = cipherBox,
            deviceFingerprintProvider = { "fp_settings_1" },
            isNetworkAvailable = { online },
            detectedCountryIsoProvider = { "KE" },
            noInternetMessageProvider = { "No internet" },
            genericErrorMessageProvider = { "Generic error" },
            scheduleBackgroundSync = {}
        )

        repo.seedInitialProfile(sessionAlpha)
        repo.seedInitialProfile(sessionBeta)

        // Mutate Alpha settings and ticket offline
        repo.updateNotificationsOfflineFirst(
            "user-alpha",
            TelefamNotificationSettingsDto(pushEnabled = false, emailEnabled = true, soundEnabled = false)
        )
        repo.updateContentPreferencesOfflineFirst(
            "user-alpha",
            TelefamContentPreferencesDto(suggestedContent = false, preferredLanguage = "sw", videoQuality = "HIGH")
        )
        repo.agreePoliciesOfflineFirst("user-alpha", "2026.2", "2026.2", "2026.2")
        val localTicket = repo.submitProblemTicketOfflineFirst(
            userId = "user-alpha",
            category = "BUG",
            subject = "Offline secret subject",
            description = "Confidential ticket description"
        )
        assertNotNull(localTicket)
        assertTrue(localTicket!!.ticketId.startsWith("tkt_local_"))

        // Verify local DAO stores encrypted blobs, not plaintext
        val rawSettingsRow = dao.getSettingsOnce("user-alpha")!!
        assertFalse(rawSettingsRow.encryptedSettingsJson.contains("HIGH"))
        val rawTickets = dao.getTicketsOnce("user-alpha")
        assertEquals(1, rawTickets.size)
        assertFalse(rawTickets.first().encryptedTicketJson.contains("Offline secret subject"))

        // Verify Beta does NOT see Alpha's tickets or settings
        assertTrue(repo.observeProblemTickets("user-beta").first().isEmpty())
        assertFalse(repo.observeSettingsBundle("user-beta").first().notifications.emailEnabled)

        // Online sync replaces local ticket ID with server ticket ID and syncs settings
        online = true
        assertTrue(repo.syncPendingOperations())
        assertTrue(api.notifications.emailEnabled)
        assertEquals("HIGH", api.contentPrefs.videoQuality)
        assertEquals("sw", api.contentPrefs.preferredLanguage)
        assertTrue(api.policyStatus.agreed)
        assertEquals(1, api.submittedTickets.size)

        val alphaTickets = repo.observeProblemTickets("user-alpha").first()
        assertEquals(1, alphaTickets.size)
        assertEquals("srv_tkt_1", alphaTickets.first().ticketId)
        assertEquals("OPEN", alphaTickets.first().status)

        // Export account data works cleanly when online
        val exportRes = repo.exportAccountData("user-alpha")
        assertTrue(exportRes is TelefamResult.Success)
        assertEquals("user-alpha", (exportRes as TelefamResult.Success).data.profile.userId)

        // Unverified CONTACTS privacy update removes conflicting pending op and refreshes settings
        repo.updatePrivacyOfflineFirst(
            "user-alpha",
            TelefamPrivacySettingsDto(whoCanComment = "CONTACTS")
        )
        // Because phoneVerifiedOnServer is false, backend rejects with PHONE_VERIFICATION_REQUIRED
        // and repo drops the rejected pending op so it doesn't loop forever.
        assertEquals(0, dao.getPendingOps("user-alpha").size)

        // Clearing Alpha's cache leaves Beta untouched
        repo.clearProfileCache("user-alpha")
        assertTrue(repo.observeProblemTickets("user-alpha").first().isEmpty())
        assertNotNull(dao.getProfileOnce("user-beta"))

        // Verify session refresh coordinator works for valid session
        val refreshOutcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
            sessionStorage = sessionStorage,
            authApi = api,
            deviceFpHashProvider = { "fp_settings_1" }
        )
        assertTrue(refreshOutcome is TelefamSessionRefreshOutcome.Valid)
    }
}
