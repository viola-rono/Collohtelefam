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
    val profile: TelefamUserProfileResponse? = null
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
    val allowCalls: String
)

@Serializable
data class TelefamUpdateAppearancePayload(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val themeId: String,
    val bubbleColorId: String
)

@Serializable
data class TelefamSanitizedErrorResponse(
    val code: String,
    val message: String,
    val cooldownRemainingSeconds: Long? = null,
    val nextCooldownSeconds: Long? = null,
    val sendAttemptCount: Int? = null
)
