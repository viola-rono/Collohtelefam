package com.telefam.tele.app.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TelefamEncryptedEnvelopeDto(
    val keyId: String,
    val nonceB64: String,
    val ciphertextB64: String,
    val tagB64: String,
    val timestampMs: Long,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamSendOtpRequestDto(
    val phoneE164: String,
    val countryIso: String,
    val deviceFingerprintHash: String,
    val appVersion: String = "1.0"
)

@JsonClass(generateAdapter = true)
data class TelefamSendOtpResponseDto(
    val challengeId: String,
    val maskedPhone: String,
    val sendAttemptCount: Int,
    val cooldownSeconds: Long,
    val nextCooldownSeconds: Long,
    val cooldownUntilEpochMs: Long,
    val expiresAtEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class TelefamVerifyOtpRequestDto(
    val challengeId: String,
    val phoneE164: String,
    val otpCode: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamGoogleAuthRequestDto(
    val idToken: String,
    val deviceFingerprintHash: String,
    val appVersion: String = "1.0"
)

@JsonClass(generateAdapter = true)
data class TelefamUserProfileDto(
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

@JsonClass(generateAdapter = true)
data class TelefamAuthSessionResponseDto(
    val userId: String,
    val sessionToken: String,
    val refreshToken: String = "",
    val authMethod: String,
    val displayIdentifier: String,
    val expiresAtEpochMs: Long,
    val refreshExpiresAtEpochMs: Long = 0L,
    val profile: TelefamUserProfileDto? = null,
    val recoveredFromDeletion: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TelefamSavedAccountSummaryDto(
    val userId: String,
    val displayName: String,
    val username: String,
    val displayIdentifier: String,
    val authMethod: String,
    val avatarMediaId: String? = null,
    val lastActiveEpochMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TelefamMultiAccountVaultDto(
    val activeUserId: String? = null,
    val sessionsByUserId: Map<String, TelefamAuthSessionResponseDto> = emptyMap(),
    val lastActiveByUserId: Map<String, Long> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class TelefamRefreshTokenRequestDto(
    val refreshToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamLogoutRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val refreshToken: String? = null
)

@JsonClass(generateAdapter = true)
data class TelefamGetProfileRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamUpdateProfileRequestDto(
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

@JsonClass(generateAdapter = true)
data class TelefamUploadMediaRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val mediaType: String,
    val slotIndex: Int = 0,
    val fileExtension: String,
    val rawBytesB64: String,
    val clientSha256: String = ""
)

@JsonClass(generateAdapter = true)
data class TelefamMediaUploadResponseDto(
    val mediaId: String,
    val mediaType: String,
    val slotIndex: Int,
    val sha256Fingerprint: String,
    val byteSize: Int,
    val width: Int,
    val height: Int,
    val profile: TelefamUserProfileDto
)

@JsonClass(generateAdapter = true)
data class TelefamDownloadMediaRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val mediaId: String
)

@JsonClass(generateAdapter = true)
data class TelefamDownloadMediaResponseDto(
    val mediaId: String,
    val mimeType: String,
    val sha256Fingerprint: String,
    val bytesB64: String
)

@JsonClass(generateAdapter = true)
data class TelefamContactRelationDto(
    val followingByViewer: Boolean = false,
    val followedByTarget: Boolean = false,
    val isFriends: Boolean = false,
    val isBlockedByViewer: Boolean = false,
    val subscribedByViewer: Boolean = false,
    val nickname: String? = null
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamContactsDirectoryRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val tab: String = "ALL",
    val targetUserId: String? = null,
    val query: String = "",
    val cursor: String? = null,
    val limit: Int = 20
)

@JsonClass(generateAdapter = true)
data class TelefamContactsDirectoryResponseDto(
    val items: List<TelefamContactSummaryDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val totalCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class TelefamViewUserProfileRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class TelefamFollowActionRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val follow: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamFollowActionResponseDto(
    val targetProfile: TelefamContactSummaryDto,
    val ownerProfile: TelefamUserProfileDto
)

@JsonClass(generateAdapter = true)
data class TelefamSetNicknameRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val nickname: String
)

@JsonClass(generateAdapter = true)
data class TelefamBlockUserRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val block: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamBlockUserResponseDto(
    val targetProfile: TelefamContactSummaryDto,
    val ownerProfile: TelefamUserProfileDto
)

@JsonClass(generateAdapter = true)
data class TelefamReportUserRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String,
    val reasonCode: String,
    val details: String = ""
)

@JsonClass(generateAdapter = true)
data class TelefamReportUserResponseDto(
    val reportId: String,
    val status: String,
    val submittedAtEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class TelefamServerErrorDto(
    val code: String = "GENERIC_ERROR",
    val message: String = "",
    val cooldownRemainingSeconds: Long? = null,
    val nextCooldownSeconds: Long? = null,
    val sendAttemptCount: Int? = null
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamAppearanceSettingsDto(
    val themeId: String = "classic_crimson",
    val bubbleColorId: String = "crimson_classic",
    val appearanceVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TelefamGetSettingsRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamUpdatePrivacyRequestDto(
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

@JsonClass(generateAdapter = true)
data class TelefamUpdateAppearanceRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val themeId: String,
    val bubbleColorId: String
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamUpdateNotificationsRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val pushEnabled: Boolean,
    val messagePreviews: Boolean,
    val emailEnabled: Boolean,
    val smsEnabled: Boolean,
    val activityAlerts: Boolean,
    val soundEnabled: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamContentPreferencesDto(
    val suggestedContent: Boolean = true,
    val preferredLanguage: String = "en",
    val videoQuality: String = "AUTO",
    val autoplayMedia: Boolean = true,
    val dataSaver: Boolean = false,
    val prefsVersion: Long = 1L,
    val updatedAtEpochMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TelefamUpdateContentPrefsRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val suggestedContent: Boolean,
    val preferredLanguage: String,
    val videoQuality: String,
    val autoplayMedia: Boolean,
    val dataSaver: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPolicyStatusDto(
    val tosVersion: String = "2026.1",
    val privacyVersion: String = "2026.1",
    val guidelinesVersion: String = "2026.1",
    val agreed: Boolean = false,
    val agreedAtEpochMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class TelefamAgreePoliciesRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val tosVersion: String = "2026.1",
    val privacyVersion: String = "2026.1",
    val guidelinesVersion: String = "2026.1"
)

@JsonClass(generateAdapter = true)
data class TelefamBlockedUsersResponseDto(
    val items: List<TelefamContactSummaryDto> = emptyList(),
    val totalCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class TelefamProblemTicketDto(
    val ticketId: String,
    val category: String,
    val subject: String,
    val description: String,
    val status: String = "OPEN",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class TelefamSubmitProblemTicketRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val category: String,
    val subject: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class TelefamListProblemTicketsResponseDto(
    val items: List<TelefamProblemTicketDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TelefamPhoneVerifySendRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val phoneE164: String,
    val countryIso: String
)

@JsonClass(generateAdapter = true)
data class TelefamPhoneVerifyConfirmRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val challengeId: String,
    val phoneE164: String,
    val otpCode: String
)

@JsonClass(generateAdapter = true)
data class TelefamAccountDataExportDto(
    val exportedAtEpochMs: Long,
    val authMethod: String,
    val displayIdentifier: String,
    val profile: TelefamUserProfileDto,
    val privacy: TelefamPrivacySettingsDto,
    val notifications: TelefamNotificationSettingsDto,
    val contentPreferences: TelefamContentPreferencesDto,
    val appearance: TelefamAppearanceSettingsDto,
    val policyStatus: TelefamPolicyStatusDto,
    val blockedUsersCount: Int,
    val conversationsCount: Int,
    val tickets: List<TelefamProblemTicketDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TelefamDeleteOtpSendRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamDeleteAccountConfirmRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val verificationMethod: String,
    val googleIdToken: String? = null,
    val appleIdentityToken: String? = null,
    val challengeId: String? = null,
    val otpCode: String? = null
)

@JsonClass(generateAdapter = true)
data class TelefamDeleteAccountResponseDto(
    val status: String,
    val scheduledPurgeAtEpochMs: Long,
    val recoveryWindowDays: Int = 30
)

@JsonClass(generateAdapter = true)
data class TelefamCachedSettingsBundleDto(
    val privacy: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto(),
    val appearance: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto(),
    val notifications: TelefamNotificationSettingsDto = TelefamNotificationSettingsDto(),
    val contentPreferences: TelefamContentPreferencesDto = TelefamContentPreferencesDto(),
    val policyStatus: TelefamPolicyStatusDto = TelefamPolicyStatusDto()
)

@JsonClass(generateAdapter = true)
data class TelefamPreKeyDto(
    val keyId: Int,
    val publicKeyB64: String
)

@JsonClass(generateAdapter = true)
data class TelefamRegisterE2eeKeysRequestDto(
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

@JsonClass(generateAdapter = true)
data class TelefamRegisterE2eeKeysResponseDto(
    val registered: Boolean,
    val remainingPreKeys: Int,
    val updatedAtEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class TelefamFetchE2eeBundleRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val targetUserId: String
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamSaveE2eeBackupRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val wrappedPayloadB64: String,
    val nonceB64: String,
    val tagB64: String,
    val saltB64: String,
    val kdfIterations: Int = 10000
)

@JsonClass(generateAdapter = true)
data class TelefamRestoreE2eeBackupRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamListConversationsRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val cursor: String? = null,
    val limit: Int = 40
)

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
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

@JsonClass(generateAdapter = true)
data class TelefamListConversationsResponseDto(
    val items: List<TelefamConversationSummaryDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TelefamListMessagesRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val afterEpochMs: Long = 0L,
    val limit: Int = 60
)

@JsonClass(generateAdapter = true)
data class TelefamListMessagesResponseDto(
    val conversationId: String,
    val peerProfile: TelefamContactSummaryDto,
    val peerOnline: Boolean = false,
    val peerLastSeenEpochMs: Long? = null,
    val mutedUntilEpochMs: Long = 0L,
    val disappearingTtlSeconds: Long = 0L,
    val messages: List<TelefamChatMessageWireDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TelefamSendChatMessageRequestDto(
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

@JsonClass(generateAdapter = true)
data class TelefamChatReceiptRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val messageIds: List<String>,
    val receiptType: String = "READ"
)

@JsonClass(generateAdapter = true)
data class TelefamChatReceiptResponseDto(
    val updatedCount: Int,
    val receiptType: String,
    val timestampEpochMs: Long
)

@JsonClass(generateAdapter = true)
data class TelefamUpdateChatPrefsRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val muteDurationSeconds: Long? = null,
    val disappearingTtlSeconds: Long? = null
)

@JsonClass(generateAdapter = true)
data class TelefamChatPrefsResponseDto(
    val conversationId: String,
    val mutedUntilEpochMs: Long,
    val disappearingTtlSeconds: Long
)

@JsonClass(generateAdapter = true)
data class TelefamChatMediaHistoryRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val peerUserId: String,
    val filterKind: String = "ALL"
)

@JsonClass(generateAdapter = true)
data class TelefamChatMediaHistoryResponseDto(
    val conversationId: String,
    val messages: List<TelefamChatMessageWireDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TelefamStickerCatalogRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val category: String = "STICKER",
    val query: String = "",
    val cursor: String? = null,
    val limit: Int = 24
)

@JsonClass(generateAdapter = true)
data class TelefamStickerItemDto(
    val stickerId: String,
    val category: String,
    val title: String,
    val mood: String = "",
    val emoji: String = "",
    val mediaUrl: String,
    val previewUrl: String = "",
    val animated: Boolean = true,
    val transparentBg: Boolean = true,
    val width: Int = 512,
    val height: Int = 512,
    val packName: String = "Open Mood Atlas",
    val cacheDigest: String = ""
)

@JsonClass(generateAdapter = true)
data class TelefamStickerCatalogResponseDto(
    val items: List<TelefamStickerItemDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val totalCount: Int = 0,
    val sourceUrl: String = "https://open-mood-sticker-atlas.lovable.app"
)

@JsonClass(generateAdapter = true)
data class TelefamWsAuthHelloDto(
    val type: String = "AUTH",
    val sessionToken: String,
    val deviceFingerprintHash: String
)

@JsonClass(generateAdapter = true)
data class TelefamWsClientActionDto(
    val type: String,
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

@JsonClass(generateAdapter = true)
data class TelefamWsServerEventDto(
    val eventType: String,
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

enum class TelefamChatDeliveryState {
    PENDING,
    SENT,
    DELIVERED,
    READ,
    FAILED
}

@JsonClass(generateAdapter = true)
data class TelefamDecryptedChatPayloadDto(
    val text: String = "",
    val contentKind: String = "TEXT",
    val stickerId: String? = null,
    val stickerUrl: String? = null,
    val stickerTitle: String? = null,
    val stickerEmoji: String? = null,
    val linkUrl: String? = null,
    val docName: String? = null,
    val replyToMessageId: String? = null,
    val replyPreviewText: String? = null,
    val replySenderName: String? = null
)

@JsonClass(generateAdapter = true)
data class TelefamChatMessageItem(
    val messageId: String,
    val conversationId: String,
    val senderId: String,
    val recipientId: String,
    val isOutgoing: Boolean,
    val text: String,
    val contentKind: String = "TEXT",
    val stickerId: String? = null,
    val stickerUrl: String? = null,
    val stickerTitle: String? = null,
    val stickerEmoji: String? = null,
    val linkUrl: String? = null,
    val docName: String? = null,
    val replyToMessageId: String? = null,
    val replyPreviewText: String? = null,
    val replySenderName: String? = null,
    val deliveryState: String = TelefamChatDeliveryState.PENDING.name,
    val disappearingTtlSeconds: Long = 0L,
    val expiresAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = 0L,
    val deliveredAtEpochMs: Long? = null,
    val readAtEpochMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class TelefamConversationUiItem(
    val conversationId: String,
    val peerProfile: TelefamContactSummaryDto,
    val peerOnline: Boolean = false,
    val peerLastSeenEpochMs: Long? = null,
    val unreadCount: Int = 0,
    val mutedUntilEpochMs: Long = 0L,
    val disappearingTtlSeconds: Long = 0L,
    val lastMessagePreview: String = "",
    val lastMessageContentKind: String = "TEXT",
    val lastMessageSenderId: String? = null,
    val lastMessageDeliveryState: String = TelefamChatDeliveryState.SENT.name,
    val lastMessageTimestampMs: Long = 0L,
    val peerJoinedNotice: Boolean = false,
    val updatedAtEpochMs: Long = 0L
)
