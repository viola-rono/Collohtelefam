package com.telefam.tele.backend

import kotlinx.serialization.Serializable

@Serializable
data class TelefamEncryptedEnvelope(
    val keyId: String,
    val nonceB64: String,
    val ciphertextB64: String,
    val tagB64: String,
    val timestampMs: Long,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamSendOtpPayload(
    val phoneE164: String,
    val countryIso: String,
    val deviceFingerprintHash: String,
    val appVersion: String = "1.0"
)

@Serializable
data class TelefamSendOtpResponse(
    val challengeId: String,
    val maskedPhone: String,
    val sendAttemptCount: Int,
    val cooldownSeconds: Long,
    val nextCooldownSeconds: Long,
    val cooldownUntilEpochMs: Long,
    val expiresAtEpochMs: Long
)

@Serializable
data class TelefamVerifyOtpPayload(
    val challengeId: String,
    val phoneE164: String,
    val otpCode: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamGoogleAuthPayload(
    val idToken: String,
    val deviceFingerprintHash: String,
    val appVersion: String = "1.0"
)

@Serializable
data class TelefamAppleAuthPayload(
    val identityToken: String,
    val deviceFingerprintHash: String,
    val appVersion: String = "1.0"
)

@Serializable
data class TelefamUserProfileResponse(
    val userId: String,
    val displayName: String,
    val username: String,
    val bio: String = "",
    val gender: String = "UNSPECIFIED",
    val countryIso: String? = null,
    val verifiedPhoneCountryIso: String? = null,
    val phoneVerified: Boolean = false,
    val countryTrustLevel: String = "UNVERIFIED",
    val avatarMediaId: String? = null,
    val backgroundMediaIds: List<String> = emptyList(),
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val subscribersCount: Int = 0,
    val profileVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamAuthSessionResponse(
    val userId: String,
    val sessionToken: String,
    val refreshToken: String,
    val authMethod: String,
    val displayIdentifier: String,
    val expiresAtEpochMs: Long,
    val refreshExpiresAtEpochMs: Long,
    val profile: TelefamUserProfileResponse? = null,
    val recoveredFromDeletion: Boolean = false
)

@Serializable
data class TelefamRefreshTokenPayload(
    val refreshToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamLogoutPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val refreshToken: String? = null
)

@Serializable
data class TelefamGetProfilePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamUpdateProfilePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val displayName: String,
    val username: String,
    val bio: String = "",
    val gender: String = "UNSPECIFIED",
    val countryIso: String? = null,
    val backgroundMediaIds: List<String>? = null,
    val removeAvatar: Boolean = false
)

@Serializable
data class TelefamUploadMediaPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val mediaType: String,
    val slotIndex: Int = 0,
    val fileExtension: String,
    val rawBytesB64: String,
    val clientSha256: String = ""
)

@Serializable
data class TelefamMediaUploadResponse(
    val mediaId: String,
    val mediaType: String,
    val slotIndex: Int,
    val sha256Fingerprint: String,
    val byteSize: Int,
    val width: Int,
    val height: Int,
    val profile: TelefamUserProfileResponse
)

@Serializable
data class TelefamDownloadMediaPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val mediaId: String
)

@Serializable
data class TelefamDownloadMediaResponse(
    val mediaId: String,
    val mimeType: String,
    val sha256Fingerprint: String,
    val bytesB64: String
)

@Serializable
data class TelefamContactRelationDto(
    val followingByViewer: Boolean = false,
    val followedByTarget: Boolean = false,
    val isFriends: Boolean = false,
    val isBlockedByViewer: Boolean = false,
    val subscribedByViewer: Boolean = false,
    val nickname: String? = null
)

@Serializable
data class TelefamContactSummaryDto(
    val userId: String,
    val displayName: String,
    val username: String,
    val bio: String = "",
    val countryIso: String? = null,
    val avatarMediaId: String? = null,
    val backgroundMediaIds: List<String> = emptyList(),
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val subscribersCount: Int = 0,
    val relation: TelefamContactRelationDto = TelefamContactRelationDto(),
    val profileLink: String = "",
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamContactsDirectoryPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val tab: String = "ALL",
    val targetUserId: String? = null,
    val query: String = "",
    val cursor: String? = null,
    val limit: Int = 20
)

@Serializable
data class TelefamContactsDirectoryResponse(
    val items: List<TelefamContactSummaryDto>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val totalCount: Int = 0
)

@Serializable
data class TelefamViewUserProfilePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String
)

@Serializable
data class TelefamFollowActionPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val follow: Boolean
)

@Serializable
data class TelefamFollowActionResponse(
    val targetProfile: TelefamContactSummaryDto,
    val ownerProfile: TelefamUserProfileResponse
)

@Serializable
data class TelefamSetNicknamePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val nickname: String
)

@Serializable
data class TelefamBlockUserPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val block: Boolean
)

@Serializable
data class TelefamBlockUserResponse(
    val targetProfile: TelefamContactSummaryDto,
    val ownerProfile: TelefamUserProfileResponse
)

@Serializable
data class TelefamReportUserPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val reasonCode: String,
    val details: String = ""
)

@Serializable
data class TelefamReportUserResponse(
    val reportId: String,
    val status: String,
    val submittedAtEpochMs: Long
)

@Serializable
data class TelefamPrivacySettingsDto(
    val whoCanScreenshot: String = "ANYONE",
    val onlineIndicators: String = "ANYONE",
    val typingIndicators: String = "ANYONE",
    val readReceipt: Boolean = true,
    val forwardMessage: String = "ANYONE",
    val copyMessage: String = "ANYONE",
    val saveMedia: String = "ANYONE",
    val messageRequest: Boolean = true,
    val allowCalls: String = "ANYONE",
    val privateAccount: Boolean = false,
    val activityStatus: Boolean = true,
    val whoCanSeeVideos: String = "ANYONE",
    val whoCanSeeLikes: String = "ANYONE",
    val whoCanComment: String = "ANYONE",
    val whoCanSeeFollowing: String = "ANYONE",
    val whoCanMention: String = "ANYONE",
    val settingsVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamAppearanceSettingsDto(
    val themeId: String = "classic_crimson",
    val bubbleColorId: String = "crimson_classic",
    val appearanceVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamGetSettingsPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamUpdatePrivacyPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val whoCanScreenshot: String,
    val onlineIndicators: String,
    val typingIndicators: String,
    val readReceipt: Boolean,
    val forwardMessage: String,
    val copyMessage: String,
    val saveMedia: String,
    val messageRequest: Boolean,
    val allowCalls: String,
    val privateAccount: Boolean = false,
    val activityStatus: Boolean = true,
    val whoCanSeeVideos: String = "ANYONE",
    val whoCanSeeLikes: String = "ANYONE",
    val whoCanComment: String = "ANYONE",
    val whoCanSeeFollowing: String = "ANYONE",
    val whoCanMention: String = "ANYONE"
)

@Serializable
data class TelefamUpdateAppearancePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val themeId: String,
    val bubbleColorId: String
)

@Serializable
data class TelefamNotificationSettingsDto(
    val pushEnabled: Boolean = true,
    val messagePreviews: Boolean = true,
    val emailEnabled: Boolean = false,
    val smsEnabled: Boolean = false,
    val activityAlerts: Boolean = true,
    val soundEnabled: Boolean = true,
    val settingsVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamUpdateNotificationsPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val pushEnabled: Boolean,
    val messagePreviews: Boolean,
    val emailEnabled: Boolean,
    val smsEnabled: Boolean,
    val activityAlerts: Boolean,
    val soundEnabled: Boolean
)

@Serializable
data class TelefamContentPreferencesDto(
    val suggestedContent: Boolean = true,
    val preferredLanguage: String = "en",
    val videoQuality: String = "AUTO",
    val autoplayMedia: Boolean = true,
    val dataSaver: Boolean = false,
    val prefsVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamUpdateContentPrefsPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val suggestedContent: Boolean,
    val preferredLanguage: String,
    val videoQuality: String,
    val autoplayMedia: Boolean,
    val dataSaver: Boolean
)

@Serializable
data class TelefamPolicyStatusDto(
    val tosVersion: String = "2026.1",
    val privacyVersion: String = "2026.1",
    val guidelinesVersion: String = "2026.1",
    val agreed: Boolean = false,
    val agreedAtEpochMs: Long? = null
)

@Serializable
data class TelefamAgreePoliciesPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val tosVersion: String = "2026.1",
    val privacyVersion: String = "2026.1",
    val guidelinesVersion: String = "2026.1"
)

@Serializable
data class TelefamBlockedUsersResponse(
    val items: List<TelefamContactSummaryDto> = emptyList(),
    val totalCount: Int = 0
)

@Serializable
data class TelefamProblemTicketDto(
    val ticketId: String,
    val category: String,
    val subject: String,
    val description: String,
    val status: String = "OPEN",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class TelefamSubmitProblemTicketPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val category: String,
    val subject: String,
    val description: String
)

@Serializable
data class TelefamListProblemTicketsResponse(
    val items: List<TelefamProblemTicketDto> = emptyList()
)

@Serializable
data class TelefamPhoneVerifySendPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val phoneE164: String,
    val countryIso: String
)

@Serializable
data class TelefamPhoneVerifyConfirmPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val challengeId: String,
    val phoneE164: String,
    val otpCode: String
)

@Serializable
data class TelefamAccountDataExportDto(
    val exportedAtEpochMs: Long,
    val authMethod: String,
    val displayIdentifier: String,
    val profile: TelefamUserProfileResponse,
    val privacy: TelefamPrivacySettingsDto,
    val notifications: TelefamNotificationSettingsDto,
    val contentPreferences: TelefamContentPreferencesDto,
    val appearance: TelefamAppearanceSettingsDto,
    val policyStatus: TelefamPolicyStatusDto,
    val blockedUsersCount: Int,
    val conversationsCount: Int,
    val tickets: List<TelefamProblemTicketDto> = emptyList()
)

@Serializable
data class TelefamDeleteOtpSendPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamDeleteAccountConfirmPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val verificationMethod: String,
    val googleIdToken: String? = null,
    val appleIdentityToken: String? = null,
    val challengeId: String? = null,
    val otpCode: String? = null
)

@Serializable
data class TelefamDeleteAccountResponse(
    val status: String,
    val scheduledPurgeAtEpochMs: Long,
    val recoveryWindowDays: Int = 30
)

@Serializable
data class TelefamSanitizedErrorResponse(
    val code: String,
    val message: String,
    val cooldownRemainingSeconds: Long? = null,
    val nextCooldownSeconds: Long? = null,
    val sendAttemptCount: Int? = null
)

// ==================== E2EE (libsignal) & Chat DTOs ====================

@Serializable
data class TelefamPreKeyDto(
    val keyId: Int,
    val publicKeyB64: String
)

@Serializable
data class TelefamRegisterE2eeKeysPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val registrationId: Int,
    val deviceId: Int = 1,
    val identityKeyB64: String,
    val signedPreKeyId: Int,
    val signedPreKeyB64: String,
    val signedPreKeySignatureB64: String,
    val kyberPreKeyId: Int = 1,
    val kyberPreKeyB64: String = "",
    val kyberPreKeySignatureB64: String = "",
    val oneTimePreKeys: List<TelefamPreKeyDto> = emptyList()
)

@Serializable
data class TelefamRegisterE2eeKeysResponse(
    val registered: Boolean,
    val remainingPreKeys: Int,
    val updatedAtEpochMs: Long
)

@Serializable
data class TelefamFetchE2eeBundlePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String
)

@Serializable
data class TelefamE2eePreKeyBundleDto(
    val userId: String,
    val registrationId: Int,
    val deviceId: Int,
    val identityKeyB64: String,
    val signedPreKeyId: Int,
    val signedPreKeyB64: String,
    val signedPreKeySignatureB64: String,
    val kyberPreKeyId: Int = 0,
    val kyberPreKeyB64: String = "",
    val kyberPreKeySignatureB64: String = "",
    val oneTimePreKeyId: Int? = null,
    val oneTimePreKeyB64: String? = null
)

@Serializable
data class TelefamSaveE2eeBackupPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val wrappedPayloadB64: String,
    val nonceB64: String,
    val tagB64: String,
    val saltB64: String,
    val kdfIterations: Int = 10000
)

@Serializable
data class TelefamRestoreE2eeBackupPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamE2eeBackupDto(
    val exists: Boolean = false,
    val wrappedPayloadB64: String = "",
    val nonceB64: String = "",
    val tagB64: String = "",
    val saltB64: String = "",
    val kdfIterations: Int = 10000,
    val keyVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamListConversationsPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val cursor: String? = null,
    val limit: Int = 40
)

@Serializable
data class TelefamChatMessageWireDto(
    val messageId: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val ciphertextType: Int = 3,
    val ciphertextB64: String,
    val senderDeviceId: Int = 1,
    val replyToMessageId: String? = null,
    val contentKind: String = "TEXT",
    val disappearingTtlSeconds: Long = 0L,
    val expiresAtEpochMs: Long? = null,
    val deliveredAtEpochMs: Long? = null,
    val readAtEpochMs: Long? = null,
    val createdAtEpochMs: Long
)

@Serializable
data class TelefamConversationSummaryDto(
    val conversationId: String,
    val peerProfile: TelefamContactSummaryDto,
    val peerOnline: Boolean = false,
    val peerLastSeenEpochMs: Long? = null,
    val unreadCount: Int = 0,
    val mutedUntilEpochMs: Long = 0L,
    val disappearingTtlSeconds: Long = 0L,
    val lastMessage: TelefamChatMessageWireDto? = null,
    val peerJoinedNotice: Boolean = false,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class TelefamListConversationsResponse(
    val items: List<TelefamConversationSummaryDto>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class TelefamListMessagesPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val afterEpochMs: Long = 0L,
    val limit: Int = 60
)

@Serializable
data class TelefamListMessagesResponse(
    val conversationId: String,
    val peerProfile: TelefamContactSummaryDto,
    val peerOnline: Boolean = false,
    val peerLastSeenEpochMs: Long? = null,
    val mutedUntilEpochMs: Long = 0L,
    val disappearingTtlSeconds: Long = 0L,
    val messages: List<TelefamChatMessageWireDto>
)

@Serializable
data class TelefamSendChatMessagePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val clientMessageId: String,
    val recipientUserId: String,
    val ciphertextType: Int = 3,
    val ciphertextB64: String,
    val senderDeviceId: Int = 1,
    val replyToMessageId: String? = null,
    val contentKind: String = "TEXT"
)

@Serializable
data class TelefamChatReceiptPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val messageIds: List<String>,
    val receiptType: String = "READ"
)

@Serializable
data class TelefamChatReceiptResponse(
    val updatedCount: Int,
    val receiptType: String,
    val timestampEpochMs: Long
)

@Serializable
data class TelefamUpdateChatPrefsPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val muteDurationSeconds: Long? = null,
    val disappearingTtlSeconds: Long? = null
)

@Serializable
data class TelefamChatPrefsResponse(
    val conversationId: String,
    val mutedUntilEpochMs: Long,
    val disappearingTtlSeconds: Long
)

@Serializable
data class TelefamChatMediaHistoryPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val filterKind: String = "ALL"
)

@Serializable
data class TelefamChatMediaHistoryResponse(
    val conversationId: String,
    val messages: List<TelefamChatMessageWireDto>
)

@Serializable
data class TelefamStickerCatalogPayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val category: String = "STICKER",
    val query: String = "",
    val cursor: String? = null,
    val limit: Int = 24
)

@Serializable
data class TelefamStickerItemDto(
    val stickerId: String,
    val category: String,
    val title: String,
    val mood: String,
    val emoji: String,
    val mediaUrl: String,
    val previewUrl: String,
    val animated: Boolean = true,
    val transparentBg: Boolean = true,
    val width: Int = 512,
    val height: Int = 512,
    val packName: String = "Open Mood Atlas",
    val cacheDigest: String = ""
)

@Serializable
data class TelefamStickerCatalogResponse(
    val items: List<TelefamStickerItemDto>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val totalCount: Int = 0,
    val sourceUrl: String = "https://open-mood-sticker-atlas.lovable.app"
)

@Serializable
data class TelefamWsAuthHello(
    val type: String = "AUTH",
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@Serializable
data class TelefamWsClientAction(
    val type: String, // TYPING | PING | SEND_MESSAGE | RECEIPT
    val peerUserId: String? = null,
    val isTyping: Boolean? = null,
    val clientMessageId: String? = null,
    val ciphertextType: Int? = null,
    val ciphertextB64: String? = null,
    val replyToMessageId: String? = null,
    val contentKind: String? = null,
    val messageIds: List<String>? = null,
    val receiptType: String? = null
)

@Serializable
data class TelefamWsServerEvent(
    val eventType: String, // AUTH_OK | MESSAGE | RECEIPT | TYPING | PRESENCE | ERROR
    val conversationId: String? = null,
    val senderId: String? = null,
    val isTyping: Boolean? = null,
    val isOnline: Boolean? = null,
    val lastSeenEpochMs: Long? = null,
    val receiptType: String? = null,
    val messageIds: List<String> = emptyList(),
    val timestampEpochMs: Long = 0L,
    val message: TelefamChatMessageWireDto? = null
)

