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
    val profile: TelefamUserProfileDto? = null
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
    val allowCalls: String
)

@JsonClass(generateAdapter = true)
data class TelefamUpdateAppearanceRequestDto(
    val sessionToken: String,
    val deviceFingerprintHash: String,
    val themeId: String,
    val bubbleColorId: String
)

@JsonClass(generateAdapter = true)
data class TelefamCachedSettingsBundleDto(
    val privacy: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto(),
    val appearance: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto()
)
