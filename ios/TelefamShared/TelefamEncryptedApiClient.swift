import Foundation

public struct TelefamEncryptedEnvelopeDto: Codable, Sendable {
    public let keyId: String
    public let nonceB64: String
    public let ciphertextB64: String
    public let tagB64: String
    public let timestampMs: Int64
    public let deviceFingerprintHash: String
}

public struct TelefamSendOtpRequestDto: Codable, Sendable {
    public let phoneE164: String
    public let countryIso: String
    public let deviceFingerprintHash: String
    public let appVersion: String
}

public struct TelefamSendOtpResponseDto: Codable, Sendable {
    public let challengeId: String
    public let maskedPhone: String
    public let sendAttemptCount: Int
    public let cooldownSeconds: Int64
    public let nextCooldownSeconds: Int64
    public let cooldownUntilEpochMs: Int64
    public let expiresAtEpochMs: Int64
}

public struct TelefamVerifyOtpRequestDto: Codable, Sendable {
    public let challengeId: String
    public let phoneE164: String
    public let otpCode: String
    public let deviceFingerprintHash: String
}

public struct TelefamAppleAuthRequestDto: Codable, Sendable {
    public let identityToken: String
    public let deviceFingerprintHash: String
    public let appVersion: String
}

public struct TelefamUserProfileDto: Codable, Sendable, Equatable {
    public let userId: String
    public var displayName: String
    public var username: String
    public var bio: String
    public var gender: String
    public var countryIso: String?
    public let verifiedPhoneCountryIso: String?
    public let phoneVerified: Bool
    public var countryTrustLevel: String
    public var avatarMediaId: String?
    public var backgroundMediaIds: [String]
    public let followersCount: Int
    public let followingCount: Int
    public let subscribersCount: Int
    public let profileVersion: Int64
    public var updatedAtEpochMs: Int64

    public init(
        userId: String,
        displayName: String,
        username: String,
        bio: String = "",
        gender: String = "UNSPECIFIED",
        countryIso: String? = nullStringNil(),
        verifiedPhoneCountryIso: String? = nil,
        phoneVerified: Bool = false,
        countryTrustLevel: String = "UNVERIFIED",
        avatarMediaId: String? = nil,
        backgroundMediaIds: [String] = [],
        followersCount: Int = 0,
        followingCount: Int = 0,
        subscribersCount: Int = 0,
        profileVersion: Int64 = 1,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.userId = userId
        self.displayName = displayName
        self.username = username
        self.bio = bio
        self.gender = gender
        self.countryIso = countryIso
        self.verifiedPhoneCountryIso = verifiedPhoneCountryIso
        self.phoneVerified = phoneVerified
        self.countryTrustLevel = countryTrustLevel
        self.avatarMediaId = avatarMediaId
        self.backgroundMediaIds = backgroundMediaIds
        self.followersCount = followersCount
        self.followingCount = followingCount
        self.subscribersCount = subscribersCount
        self.profileVersion = profileVersion
        self.updatedAtEpochMs = updatedAtEpochMs
    }

    private static func nullStringNil() -> String? { nil }
}

public struct TelefamAuthSessionResponseDto: Codable, Sendable {
    public let userId: String
    public let sessionToken: String
    public let refreshToken: String
    public let authMethod: String
    public let displayIdentifier: String
    public let expiresAtEpochMs: Int64
    public let refreshExpiresAtEpochMs: Int64
    public let profile: TelefamUserProfileDto?
    public let recoveredFromDeletion: Bool

    public init(
        userId: String,
        sessionToken: String,
        refreshToken: String = "",
        authMethod: String,
        displayIdentifier: String,
        expiresAtEpochMs: Int64,
        refreshExpiresAtEpochMs: Int64 = 0,
        profile: TelefamUserProfileDto? = nil,
        recoveredFromDeletion: Bool = false
    ) {
        self.userId = userId
        self.sessionToken = sessionToken
        self.refreshToken = refreshToken
        self.authMethod = authMethod
        self.displayIdentifier = displayIdentifier
        self.expiresAtEpochMs = expiresAtEpochMs
        self.refreshExpiresAtEpochMs = refreshExpiresAtEpochMs
        self.profile = profile
        self.recoveredFromDeletion = recoveredFromDeletion
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        userId = try c.decode(String.self, forKey: .userId)
        sessionToken = try c.decode(String.self, forKey: .sessionToken)
        refreshToken = try c.decodeIfPresent(String.self, forKey: .refreshToken) ?? ""
        authMethod = try c.decode(String.self, forKey: .authMethod)
        displayIdentifier = try c.decode(String.self, forKey: .displayIdentifier)
        expiresAtEpochMs = try c.decode(Int64.self, forKey: .expiresAtEpochMs)
        refreshExpiresAtEpochMs = try c.decodeIfPresent(Int64.self, forKey: .refreshExpiresAtEpochMs) ?? 0
        profile = try c.decodeIfPresent(TelefamUserProfileDto.self, forKey: .profile)
        recoveredFromDeletion = try c.decodeIfPresent(Bool.self, forKey: .recoveredFromDeletion) ?? false
    }
}

public struct TelefamSavedAccountSummaryDto: Codable, Sendable, Equatable, Identifiable {
    public let userId: String
    public var displayName: String
    public var username: String
    public let displayIdentifier: String
    public let authMethod: String
    public var avatarMediaId: String?
    public var lastActiveEpochMs: Int64

    public var id: String { userId }

    public init(
        userId: String,
        displayName: String,
        username: String,
        displayIdentifier: String,
        authMethod: String,
        avatarMediaId: String? = nil,
        lastActiveEpochMs: Int64 = 0
    ) {
        self.userId = userId
        self.displayName = displayName
        self.username = username
        self.displayIdentifier = displayIdentifier
        self.authMethod = authMethod
        self.avatarMediaId = avatarMediaId
        self.lastActiveEpochMs = lastActiveEpochMs
    }
}

public struct TelefamMultiAccountVaultDto: Codable, Sendable {
    public var activeUserId: String?
    public var sessionsByUserId: [String: TelefamAuthSessionResponseDto]
    public var lastActiveByUserId: [String: Int64]

    public init(
        activeUserId: String? = nil,
        sessionsByUserId: [String: TelefamAuthSessionResponseDto] = [:],
        lastActiveByUserId: [String: Int64] = [:]
    ) {
        self.activeUserId = activeUserId
        self.sessionsByUserId = sessionsByUserId
        self.lastActiveByUserId = lastActiveByUserId
    }
}

public struct TelefamRefreshTokenRequestDto: Codable, Sendable {
    public let refreshToken: String
    public let deviceFingerprintHash: String
}

public struct TelefamLogoutRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let refreshToken: String?
}

public struct TelefamGetProfileRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
}

public struct TelefamUpdateProfileRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let displayName: String
    public let username: String
    public let bio: String
    public let gender: String
    public let countryIso: String?
    public let backgroundMediaIds: [String]?
    public let removeAvatar: Bool
}

public struct TelefamUploadMediaRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let mediaType: String
    public let slotIndex: Int
    public let fileExtension: String
    public let rawBytesB64: String
    public let clientSha256: String
}

public struct TelefamMediaUploadResponseDto: Codable, Sendable {
    public let mediaId: String
    public let mediaType: String
    public let slotIndex: Int
    public let sha256Fingerprint: String
    public let byteSize: Int
    public let width: Int
    public let height: Int
    public let profile: TelefamUserProfileDto
}

public struct TelefamDownloadMediaRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let mediaId: String
}

public struct TelefamDownloadMediaResponseDto: Codable, Sendable {
    public let mediaId: String
    public let mimeType: String
    public let sha256Fingerprint: String
    public let bytesB64: String
}

public struct TelefamContactRelationDto: Codable, Sendable, Equatable {
    public var followingByViewer: Bool
    public var followedByTarget: Bool
    public var isFriends: Bool
    public var isBlockedByViewer: Bool
    public var subscribedByViewer: Bool
    public var nickname: String?

    public init(
        followingByViewer: Bool = false,
        followedByTarget: Bool = false,
        isFriends: Bool = false,
        isBlockedByViewer: Bool = false,
        subscribedByViewer: Bool = false,
        nickname: String? = nil
    ) {
        self.followingByViewer = followingByViewer
        self.followedByTarget = followedByTarget
        self.isFriends = isFriends
        self.isBlockedByViewer = isBlockedByViewer
        self.subscribedByViewer = subscribedByViewer
        self.nickname = nickname
    }
}

public struct TelefamContactSummaryDto: Codable, Sendable, Equatable, Identifiable {
    public let userId: String
    public var displayName: String
    public var username: String
    public var bio: String
    public var countryIso: String?
    public var avatarMediaId: String?
    public var backgroundMediaIds: [String]
    public var followersCount: Int
    public var followingCount: Int
    public var subscribersCount: Int
    public var relation: TelefamContactRelationDto
    public var profileLink: String
    public var updatedAtEpochMs: Int64

    public var id: String { userId }

    public init(
        userId: String,
        displayName: String,
        username: String,
        bio: String = "",
        countryIso: String? = nil,
        avatarMediaId: String? = nil,
        backgroundMediaIds: [String] = [],
        followersCount: Int = 0,
        followingCount: Int = 0,
        subscribersCount: Int = 0,
        relation: TelefamContactRelationDto = TelefamContactRelationDto(),
        profileLink: String = "",
        updatedAtEpochMs: Int64 = 0
    ) {
        self.userId = userId
        self.displayName = displayName
        self.username = username
        self.bio = bio
        self.countryIso = countryIso
        self.avatarMediaId = avatarMediaId
        self.backgroundMediaIds = backgroundMediaIds
        self.followersCount = followersCount
        self.followingCount = followingCount
        self.subscribersCount = subscribersCount
        self.relation = relation
        self.profileLink = profileLink
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public struct TelefamContactsDirectoryRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let tab: String
    public let targetUserId: String?
    public let query: String
    public let cursor: String?
    public let limit: Int

    public init(
        sessionToken: String,
        deviceFingerprintHash: String,
        tab: String = "ALL",
        targetUserId: String? = nil,
        query: String = "",
        cursor: String? = nil,
        limit: Int = 20
    ) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.tab = tab
        self.targetUserId = targetUserId
        self.query = query
        self.cursor = cursor
        self.limit = limit
    }
}

public struct TelefamContactsDirectoryResponseDto: Codable, Sendable {
    public let items: [TelefamContactSummaryDto]
    public let nextCursor: String?
    public let hasMore: Bool
    public let totalCount: Int
}

public struct TelefamViewUserProfileRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String
}

public struct TelefamFollowActionRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String
    public let follow: Bool
}

public struct TelefamFollowActionResponseDto: Codable, Sendable {
    public let targetProfile: TelefamContactSummaryDto
    public let ownerProfile: TelefamUserProfileDto
}

public struct TelefamSetNicknameRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String
    public let nickname: String
}

public struct TelefamBlockUserRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String
    public let block: Bool
}

public struct TelefamBlockUserResponseDto: Codable, Sendable {
    public let targetProfile: TelefamContactSummaryDto
    public let ownerProfile: TelefamUserProfileDto
}

public struct TelefamReportUserRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String
    public let reasonCode: String
    public let details: String
}

public struct TelefamReportUserResponseDto: Codable, Sendable {
    public let reportId: String
    public let status: String
    public let submittedAtEpochMs: Int64
}

public struct TelefamServerErrorDto: Codable, Sendable {
    public let code: String
    public let message: String
    public let cooldownRemainingSeconds: Int64?
    public let nextCooldownSeconds: Int64?
    public let sendAttemptCount: Int?
}

public struct TelefamPrivacySettingsDto: Codable, Sendable, Equatable {
    public var whoCanScreenshot: String
    public var onlineIndicators: String
    public var typingIndicators: String
    public var readReceipt: Bool
    public var forwardMessage: String
    public var copyMessage: String
    public var saveMedia: String
    public var messageRequest: Bool
    public var allowCalls: String
    public var privateAccount: Bool
    public var activityStatus: Bool
    public var whoCanSeeVideos: String
    public var whoCanSeeLikes: String
    public var whoCanComment: String
    public var whoCanSeeFollowing: String
    public var whoCanMention: String
    public var settingsVersion: Int64
    public var updatedAtEpochMs: Int64

    public init(
        whoCanScreenshot: String = "ANYONE",
        onlineIndicators: String = "ANYONE",
        typingIndicators: String = "ANYONE",
        readReceipt: Bool = true,
        forwardMessage: String = "ANYONE",
        copyMessage: String = "ANYONE",
        saveMedia: String = "ANYONE",
        messageRequest: Bool = true,
        allowCalls: String = "ANYONE",
        privateAccount: Bool = false,
        activityStatus: Bool = true,
        whoCanSeeVideos: String = "ANYONE",
        whoCanSeeLikes: String = "ANYONE",
        whoCanComment: String = "ANYONE",
        whoCanSeeFollowing: String = "ANYONE",
        whoCanMention: String = "ANYONE",
        settingsVersion: Int64 = 1,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.whoCanScreenshot = whoCanScreenshot
        self.onlineIndicators = onlineIndicators
        self.typingIndicators = typingIndicators
        self.readReceipt = readReceipt
        self.forwardMessage = forwardMessage
        self.copyMessage = copyMessage
        self.saveMedia = saveMedia
        self.messageRequest = messageRequest
        self.allowCalls = allowCalls
        self.privateAccount = privateAccount
        self.activityStatus = activityStatus
        self.whoCanSeeVideos = whoCanSeeVideos
        self.whoCanSeeLikes = whoCanSeeLikes
        self.whoCanComment = whoCanComment
        self.whoCanSeeFollowing = whoCanSeeFollowing
        self.whoCanMention = whoCanMention
        self.settingsVersion = settingsVersion
        self.updatedAtEpochMs = updatedAtEpochMs
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        whoCanScreenshot = try c.decodeIfPresent(String.self, forKey: .whoCanScreenshot) ?? "ANYONE"
        onlineIndicators = try c.decodeIfPresent(String.self, forKey: .onlineIndicators) ?? "ANYONE"
        typingIndicators = try c.decodeIfPresent(String.self, forKey: .typingIndicators) ?? "ANYONE"
        readReceipt = try c.decodeIfPresent(Bool.self, forKey: .readReceipt) ?? true
        forwardMessage = try c.decodeIfPresent(String.self, forKey: .forwardMessage) ?? "ANYONE"
        copyMessage = try c.decodeIfPresent(String.self, forKey: .copyMessage) ?? "ANYONE"
        saveMedia = try c.decodeIfPresent(String.self, forKey: .saveMedia) ?? "ANYONE"
        messageRequest = try c.decodeIfPresent(Bool.self, forKey: .messageRequest) ?? true
        allowCalls = try c.decodeIfPresent(String.self, forKey: .allowCalls) ?? "ANYONE"
        privateAccount = try c.decodeIfPresent(Bool.self, forKey: .privateAccount) ?? false
        activityStatus = try c.decodeIfPresent(Bool.self, forKey: .activityStatus) ?? true
        whoCanSeeVideos = try c.decodeIfPresent(String.self, forKey: .whoCanSeeVideos) ?? "ANYONE"
        whoCanSeeLikes = try c.decodeIfPresent(String.self, forKey: .whoCanSeeLikes) ?? "ANYONE"
        whoCanComment = try c.decodeIfPresent(String.self, forKey: .whoCanComment) ?? "ANYONE"
        whoCanSeeFollowing = try c.decodeIfPresent(String.self, forKey: .whoCanSeeFollowing) ?? "ANYONE"
        whoCanMention = try c.decodeIfPresent(String.self, forKey: .whoCanMention) ?? "ANYONE"
        settingsVersion = try c.decodeIfPresent(Int64.self, forKey: .settingsVersion) ?? 1
        updatedAtEpochMs = try c.decodeIfPresent(Int64.self, forKey: .updatedAtEpochMs) ?? 0
    }
}

public struct TelefamAppearanceSettingsDto: Codable, Sendable, Equatable {
    public var themeId: String
    public var bubbleColorId: String
    public var appearanceVersion: Int64
    public var updatedAtEpochMs: Int64

    public init(
        themeId: String = "classic_crimson",
        bubbleColorId: String = "crimson_classic",
        appearanceVersion: Int64 = 1,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.themeId = themeId
        self.bubbleColorId = bubbleColorId
        self.appearanceVersion = appearanceVersion
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public struct TelefamNotificationSettingsDto: Codable, Sendable, Equatable {
    public var pushEnabled: Bool
    public var messagePreviews: Bool
    public var emailEnabled: Bool
    public var smsEnabled: Bool
    public var activityAlerts: Bool
    public var soundEnabled: Bool
    public var settingsVersion: Int64
    public var updatedAtEpochMs: Int64

    public init(
        pushEnabled: Bool = true,
        messagePreviews: Bool = true,
        emailEnabled: Bool = false,
        smsEnabled: Bool = false,
        activityAlerts: Bool = true,
        soundEnabled: Bool = true,
        settingsVersion: Int64 = 1,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.pushEnabled = pushEnabled
        self.messagePreviews = messagePreviews
        self.emailEnabled = emailEnabled
        self.smsEnabled = smsEnabled
        self.activityAlerts = activityAlerts
        self.soundEnabled = soundEnabled
        self.settingsVersion = settingsVersion
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public struct TelefamUpdateNotificationsRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let pushEnabled: Bool
    public let messagePreviews: Bool
    public let emailEnabled: Bool
    public let smsEnabled: Bool
    public let activityAlerts: Bool
    public let soundEnabled: Bool
}

public struct TelefamContentPreferencesDto: Codable, Sendable, Equatable {
    public var suggestedContent: Bool
    public var preferredLanguage: String
    public var videoQuality: String
    public var autoplayMedia: Bool
    public var dataSaver: Bool
    public var prefsVersion: Int64
    public var updatedAtEpochMs: Int64

    public init(
        suggestedContent: Bool = true,
        preferredLanguage: String = "en",
        videoQuality: String = "AUTO",
        autoplayMedia: Bool = true,
        dataSaver: Bool = false,
        prefsVersion: Int64 = 1,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.suggestedContent = suggestedContent
        self.preferredLanguage = preferredLanguage
        self.videoQuality = videoQuality
        self.autoplayMedia = autoplayMedia
        self.dataSaver = dataSaver
        self.prefsVersion = prefsVersion
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public struct TelefamUpdateContentPrefsRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let suggestedContent: Bool
    public let preferredLanguage: String
    public let videoQuality: String
    public let autoplayMedia: Bool
    public let dataSaver: Bool
}

public struct TelefamPolicyStatusDto: Codable, Sendable, Equatable {
    public var tosVersion: String
    public var privacyVersion: String
    public var guidelinesVersion: String
    public var agreed: Bool
    public var agreedAtEpochMs: Int64?

    public init(
        tosVersion: String = "2026.1",
        privacyVersion: String = "2026.1",
        guidelinesVersion: String = "2026.1",
        agreed: Bool = false,
        agreedAtEpochMs: Int64? = nil
    ) {
        self.tosVersion = tosVersion
        self.privacyVersion = privacyVersion
        self.guidelinesVersion = guidelinesVersion
        self.agreed = agreed
        self.agreedAtEpochMs = agreedAtEpochMs
    }
}

public struct TelefamAgreePoliciesRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let tosVersion: String
    public let privacyVersion: String
    public let guidelinesVersion: String
}

public struct TelefamBlockedUsersResponseDto: Codable, Sendable {
    public let items: [TelefamContactSummaryDto]
    public let totalCount: Int
}

public struct TelefamProblemTicketDto: Codable, Sendable, Equatable, Identifiable {
    public let ticketId: String
    public let category: String
    public let subject: String
    public let description: String
    public let status: String
    public let createdAtEpochMs: Int64
    public let updatedAtEpochMs: Int64

    public var id: String { ticketId }

    public init(
        ticketId: String,
        category: String,
        subject: String,
        description: String,
        status: String = "OPEN",
        createdAtEpochMs: Int64,
        updatedAtEpochMs: Int64
    ) {
        self.ticketId = ticketId
        self.category = category
        self.subject = subject
        self.description = description
        self.status = status
        self.createdAtEpochMs = createdAtEpochMs
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public struct TelefamSubmitProblemTicketRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let category: String
    public let subject: String
    public let description: String
}

public struct TelefamListProblemTicketsResponseDto: Codable, Sendable {
    public let items: [TelefamProblemTicketDto]
}

public struct TelefamPhoneVerifySendRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let phoneE164: String
    public let countryIso: String
}

public struct TelefamPhoneVerifyConfirmRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let challengeId: String
    public let phoneE164: String
    public let otpCode: String
}

public struct TelefamAccountDataExportDto: Codable, Sendable {
    public let exportedAtEpochMs: Int64
    public let authMethod: String
    public let displayIdentifier: String
    public let profile: TelefamUserProfileDto
    public let privacy: TelefamPrivacySettingsDto
    public let notifications: TelefamNotificationSettingsDto
    public let contentPreferences: TelefamContentPreferencesDto
    public let appearance: TelefamAppearanceSettingsDto
    public let policyStatus: TelefamPolicyStatusDto
    public let blockedUsersCount: Int
    public let conversationsCount: Int
    public let tickets: [TelefamProblemTicketDto]
}

public struct TelefamDeleteOtpSendRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
}

public struct TelefamDeleteAccountConfirmRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let verificationMethod: String
    public let googleIdToken: String?
    public let appleIdentityToken: String?
    public let challengeId: String?
    public let otpCode: String?

    public init(
        sessionToken: String,
        deviceFingerprintHash: String,
        verificationMethod: String,
        googleIdToken: String? = nil,
        appleIdentityToken: String? = nil,
        challengeId: String? = nil,
        otpCode: String? = nil
    ) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.verificationMethod = verificationMethod
        self.googleIdToken = googleIdToken
        self.appleIdentityToken = appleIdentityToken
        self.challengeId = challengeId
        self.otpCode = otpCode
    }
}

public struct TelefamDeleteAccountResponseDto: Codable, Sendable {
    public let status: String
    public let scheduledPurgeAtEpochMs: Int64
    public let recoveryWindowDays: Int
}

public struct TelefamCachedSettingsBundleDto: Codable, Sendable, Equatable {
    public var privacy: TelefamPrivacySettingsDto
    public var appearance: TelefamAppearanceSettingsDto
    public var notifications: TelefamNotificationSettingsDto
    public var contentPreferences: TelefamContentPreferencesDto
    public var policyStatus: TelefamPolicyStatusDto

    public init(
        privacy: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto(),
        appearance: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto(),
        notifications: TelefamNotificationSettingsDto = TelefamNotificationSettingsDto(),
        contentPreferences: TelefamContentPreferencesDto = TelefamContentPreferencesDto(),
        policyStatus: TelefamPolicyStatusDto = TelefamPolicyStatusDto()
    ) {
        self.privacy = privacy
        self.appearance = appearance
        self.notifications = notifications
        self.contentPreferences = contentPreferences
        self.policyStatus = policyStatus
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        privacy = try c.decodeIfPresent(TelefamPrivacySettingsDto.self, forKey: .privacy) ?? TelefamPrivacySettingsDto()
        appearance = try c.decodeIfPresent(TelefamAppearanceSettingsDto.self, forKey: .appearance) ?? TelefamAppearanceSettingsDto()
        notifications = try c.decodeIfPresent(TelefamNotificationSettingsDto.self, forKey: .notifications) ?? TelefamNotificationSettingsDto()
        contentPreferences = try c.decodeIfPresent(TelefamContentPreferencesDto.self, forKey: .contentPreferences) ?? TelefamContentPreferencesDto()
        policyStatus = try c.decodeIfPresent(TelefamPolicyStatusDto.self, forKey: .policyStatus) ?? TelefamPolicyStatusDto()
    }
}

public struct TelefamGetSettingsRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
}

public struct TelefamUpdatePrivacyRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let whoCanScreenshot: String
    public let onlineIndicators: String
    public let typingIndicators: String
    public let readReceipt: Bool
    public let forwardMessage: String
    public let copyMessage: String
    public let saveMedia: String
    public let messageRequest: Bool
    public let allowCalls: String
    public let privateAccount: Bool
    public let activityStatus: Bool
    public let whoCanSeeVideos: String
    public let whoCanSeeLikes: String
    public let whoCanComment: String
    public let whoCanSeeFollowing: String
    public let whoCanMention: String

    public init(
        sessionToken: String,
        deviceFingerprintHash: String,
        whoCanScreenshot: String,
        onlineIndicators: String,
        typingIndicators: String,
        readReceipt: Bool,
        forwardMessage: String,
        copyMessage: String,
        saveMedia: String,
        messageRequest: Bool,
        allowCalls: String,
        privateAccount: Bool = false,
        activityStatus: Bool = true,
        whoCanSeeVideos: String = "ANYONE",
        whoCanSeeLikes: String = "ANYONE",
        whoCanComment: String = "ANYONE",
        whoCanSeeFollowing: String = "ANYONE",
        whoCanMention: String = "ANYONE"
    ) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.whoCanScreenshot = whoCanScreenshot
        self.onlineIndicators = onlineIndicators
        self.typingIndicators = typingIndicators
        self.readReceipt = readReceipt
        self.forwardMessage = forwardMessage
        self.copyMessage = copyMessage
        self.saveMedia = saveMedia
        self.messageRequest = messageRequest
        self.allowCalls = allowCalls
        self.privateAccount = privateAccount
        self.activityStatus = activityStatus
        self.whoCanSeeVideos = whoCanSeeVideos
        self.whoCanSeeLikes = whoCanSeeLikes
        self.whoCanComment = whoCanComment
        self.whoCanSeeFollowing = whoCanSeeFollowing
        self.whoCanMention = whoCanMention
    }
}

public struct TelefamUpdateAppearanceRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let themeId: String
    public let bubbleColorId: String
}

public struct TelefamPreKeyDto: Codable, Sendable, Equatable {
    public let keyId: Int
    public let publicKeyB64: String

    public init(keyId: Int, publicKeyB64: String) {
        self.keyId = keyId
        self.publicKeyB64 = publicKeyB64
    }
}

public struct TelefamRegisterE2eeKeysRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let registrationId: Int
    public let deviceId: Int
    public let identityKeyB64: String
    public let signedPreKeyId: Int
    public let signedPreKeyB64: String
    public let signedPreKeySignatureB64: String
    public let kyberPreKeyId: Int
    public let kyberPreKeyB64: String
    public let kyberPreKeySignatureB64: String
    public let oneTimePreKeys: [TelefamPreKeyDto]

    public init(
        sessionToken: String,
        deviceFingerprintHash: String,
        registrationId: Int,
        deviceId: Int = 1,
        identityKeyB64: String,
        signedPreKeyId: Int,
        signedPreKeyB64: String,
        signedPreKeySignatureB64: String,
        kyberPreKeyId: Int = 1,
        kyberPreKeyB64: String = "",
        kyberPreKeySignatureB64: String = "",
        oneTimePreKeys: [TelefamPreKeyDto] = []
    ) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.registrationId = registrationId
        self.deviceId = deviceId
        self.identityKeyB64 = identityKeyB64
        self.signedPreKeyId = signedPreKeyId
        self.signedPreKeyB64 = signedPreKeyB64
        self.signedPreKeySignatureB64 = signedPreKeySignatureB64
        self.kyberPreKeyId = kyberPreKeyId
        self.kyberPreKeyB64 = kyberPreKeyB64
        self.kyberPreKeySignatureB64 = kyberPreKeySignatureB64
        self.oneTimePreKeys = oneTimePreKeys
    }
}

public struct TelefamRegisterE2eeKeysResponseDto: Codable, Sendable {
    public let registered: Bool
    public let remainingPreKeys: Int
    public let updatedAtEpochMs: Int64
}

public struct TelefamFetchE2eeBundleRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let targetUserId: String

    public init(sessionToken: String, deviceFingerprintHash: String, targetUserId: String) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.targetUserId = targetUserId
    }
}

public struct TelefamE2eePreKeyBundleDto: Codable, Sendable {
    public let userId: String
    public let registrationId: Int
    public let deviceId: Int
    public let identityKeyB64: String
    public let signedPreKeyId: Int
    public let signedPreKeyB64: String
    public let signedPreKeySignatureB64: String
    public let kyberPreKeyId: Int?
    public let kyberPreKeyB64: String?
    public let kyberPreKeySignatureB64: String?
    public let oneTimePreKeyId: Int?
    public let oneTimePreKeyB64: String?
}

public struct TelefamSaveE2eeBackupRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let wrappedPayloadB64: String
    public let nonceB64: String
    public let tagB64: String
    public let saltB64: String
    public let kdfIterations: Int
}

public struct TelefamRestoreE2eeBackupRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
}

public struct TelefamE2eeBackupDto: Codable, Sendable {
    public let exists: Bool
    public let wrappedPayloadB64: String
    public let nonceB64: String
    public let tagB64: String
    public let saltB64: String
    public let kdfIterations: Int
    public let keyVersion: Int64
    public let updatedAtEpochMs: Int64
}

public struct TelefamListConversationsRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let cursor: String?
    public let limit: Int

    public init(sessionToken: String, deviceFingerprintHash: String, cursor: String? = nil, limit: Int = 40) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.cursor = cursor
        self.limit = limit
    }
}

public struct TelefamChatMessageWireDto: Codable, Sendable, Equatable {
    public let messageId: String
    public let conversationId: String
    public let senderId: String
    public let recipientId: String
    public let ciphertextType: Int
    public let ciphertextB64: String
    public let senderDeviceId: Int
    public let replyToMessageId: String?
    public let contentKind: String
    public let disappearingTtlSeconds: Int64
    public let expiresAtEpochMs: Int64?
    public let deliveredAtEpochMs: Int64?
    public let readAtEpochMs: Int64?
    public let createdAtEpochMs: Int64
}

public struct TelefamConversationSummaryDto: Codable, Sendable, Equatable {
    public let conversationId: String
    public let peerProfile: TelefamContactSummaryDto
    public let peerOnline: Bool
    public let peerLastSeenEpochMs: Int64?
    public let unreadCount: Int
    public let mutedUntilEpochMs: Int64
    public let disappearingTtlSeconds: Int64
    public let lastMessage: TelefamChatMessageWireDto?
    public let peerJoinedNotice: Bool
    public let updatedAtEpochMs: Int64
}

public struct TelefamListConversationsResponseDto: Codable, Sendable {
    public let items: [TelefamConversationSummaryDto]
    public let nextCursor: String?
    public let hasMore: Bool
}

public struct TelefamListMessagesRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let peerUserId: String
    public let afterEpochMs: Int64
    public let limit: Int

    public init(
        sessionToken: String,
        deviceFingerprintHash: String,
        peerUserId: String,
        afterEpochMs: Int64 = 0,
        limit: Int = 60
    ) {
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
        self.peerUserId = peerUserId
        self.afterEpochMs = afterEpochMs
        self.limit = limit
    }
}

public struct TelefamListMessagesResponseDto: Codable, Sendable {
    public let conversationId: String
    public let peerProfile: TelefamContactSummaryDto
    public let peerOnline: Bool
    public let peerLastSeenEpochMs: Int64?
    public let mutedUntilEpochMs: Int64
    public let disappearingTtlSeconds: Int64
    public let messages: [TelefamChatMessageWireDto]
}

public struct TelefamSendChatMessageRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let clientMessageId: String
    public let recipientUserId: String
    public let ciphertextType: Int
    public let ciphertextB64: String
    public let senderDeviceId: Int
    public let replyToMessageId: String?
    public let contentKind: String
}

public struct TelefamChatReceiptRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let peerUserId: String
    public let messageIds: [String]
    public let receiptType: String
}

public struct TelefamChatReceiptResponseDto: Codable, Sendable {
    public let updatedCount: Int
    public let receiptType: String
    public let timestampEpochMs: Int64
}

public struct TelefamUpdateChatPrefsRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let peerUserId: String
    public let muteDurationSeconds: Int64?
    public let disappearingTtlSeconds: Int64?
}

public struct TelefamChatPrefsResponseDto: Codable, Sendable {
    public let conversationId: String
    public let mutedUntilEpochMs: Int64
    public let disappearingTtlSeconds: Int64
}

public struct TelefamChatMediaHistoryRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let peerUserId: String
    public let filterKind: String
}

public struct TelefamChatMediaHistoryResponseDto: Codable, Sendable {
    public let conversationId: String
    public let messages: [TelefamChatMessageWireDto]
}

public struct TelefamStickerCatalogRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let category: String
    public let query: String
    public let cursor: String?
    public let limit: Int
}

public struct TelefamStickerItemDto: Codable, Sendable, Equatable, Identifiable {
    public let stickerId: String
    public let category: String
    public let title: String
    public let mood: String
    public let emoji: String
    public let mediaUrl: String
    public let previewUrl: String
    public let animated: Bool
    public let transparentBg: Bool
    public let width: Int
    public let height: Int
    public let packName: String
    public let cacheDigest: String

    public var id: String { stickerId }

    public init(
        stickerId: String,
        category: String,
        title: String,
        mood: String = "",
        emoji: String = "",
        mediaUrl: String,
        previewUrl: String = "",
        animated: Bool = true,
        transparentBg: Bool = true,
        width: Int = 512,
        height: Int = 512,
        packName: String = "Open Mood Atlas",
        cacheDigest: String = ""
    ) {
        self.stickerId = stickerId
        self.category = category
        self.title = title
        self.mood = mood
        self.emoji = emoji
        self.mediaUrl = mediaUrl
        self.previewUrl = previewUrl
        self.animated = animated
        self.transparentBg = transparentBg
        self.width = width
        self.height = height
        self.packName = packName
        self.cacheDigest = cacheDigest
    }
}

public struct TelefamStickerCatalogResponseDto: Codable, Sendable {
    public let items: [TelefamStickerItemDto]
    public let nextCursor: String?
    public let hasMore: Bool
    public let totalCount: Int
    public let sourceUrl: String
}

public struct TelefamWsAuthHelloDto: Codable, Sendable {
    public let type: String
    public let sessionToken: String
    public let deviceFingerprintHash: String

    public init(type: String = "AUTH", sessionToken: String, deviceFingerprintHash: String) {
        self.type = type
        self.sessionToken = sessionToken
        self.deviceFingerprintHash = deviceFingerprintHash
    }
}

public struct TelefamWsClientActionDto: Codable, Sendable {
    public let type: String
    public let peerUserId: String?
    public let isTyping: Bool?
    public let clientMessageId: String?
    public let ciphertextType: Int?
    public let ciphertextB64: String?
    public let replyToMessageId: String?
    public let contentKind: String?
    public let messageIds: [String]?
    public let receiptType: String?

    public init(
        type: String,
        peerUserId: String? = nil,
        isTyping: Bool? = nil,
        clientMessageId: String? = nil,
        ciphertextType: Int? = nil,
        ciphertextB64: String? = nil,
        replyToMessageId: String? = nil,
        contentKind: String? = nil,
        messageIds: [String]? = nil,
        receiptType: String? = nil
    ) {
        self.type = type
        self.peerUserId = peerUserId
        self.isTyping = isTyping
        self.clientMessageId = clientMessageId
        self.ciphertextType = ciphertextType
        self.ciphertextB64 = ciphertextB64
        self.replyToMessageId = replyToMessageId
        self.contentKind = contentKind
        self.messageIds = messageIds
        self.receiptType = receiptType
    }
}

public struct TelefamWsServerEventDto: Codable, Sendable {
    public let eventType: String
    public let conversationId: String?
    public let senderId: String?
    public let isTyping: Bool?
    public let isOnline: Bool?
    public let lastSeenEpochMs: Int64?
    public let receiptType: String?
    public let messageIds: [String]?
    public let timestampEpochMs: Int64?
    public let message: TelefamChatMessageWireDto?
}

public enum TelefamChatDeliveryState: String, Codable, Sendable {
    case pending = "PENDING"
    case sent = "SENT"
    case delivered = "DELIVERED"
    case read = "READ"
    case failed = "FAILED"
}

public struct TelefamDecryptedChatPayloadDto: Codable, Sendable, Equatable {
    public let text: String
    public let contentKind: String
    public let stickerId: String?
    public let stickerUrl: String?
    public let stickerTitle: String?
    public let stickerEmoji: String?
    public let linkUrl: String?
    public let docName: String?
    public let replyToMessageId: String?
    public let replyPreviewText: String?
    public let replySenderName: String?

    public init(
        text: String = "",
        contentKind: String = "TEXT",
        stickerId: String? = nil,
        stickerUrl: String? = nil,
        stickerTitle: String? = nil,
        stickerEmoji: String? = nil,
        linkUrl: String? = nil,
        docName: String? = nil,
        replyToMessageId: String? = nil,
        replyPreviewText: String? = nil,
        replySenderName: String? = nil
    ) {
        self.text = text
        self.contentKind = contentKind
        self.stickerId = stickerId
        self.stickerUrl = stickerUrl
        self.stickerTitle = stickerTitle
        self.stickerEmoji = stickerEmoji
        self.linkUrl = linkUrl
        self.docName = docName
        self.replyToMessageId = replyToMessageId
        self.replyPreviewText = replyPreviewText
        self.replySenderName = replySenderName
    }
}

public struct TelefamChatMessageItem: Codable, Sendable, Equatable, Identifiable {
    public let messageId: String
    public var conversationId: String
    public let senderId: String
    public let recipientId: String
    public let isOutgoing: Bool
    public let text: String
    public let contentKind: String
    public let stickerId: String?
    public let stickerUrl: String?
    public let stickerTitle: String?
    public let stickerEmoji: String?
    public let linkUrl: String?
    public let docName: String?
    public let replyToMessageId: String?
    public let replyPreviewText: String?
    public let replySenderName: String?
    public var deliveryState: String
    public var disappearingTtlSeconds: Int64
    public var expiresAtEpochMs: Int64?
    public let createdAtEpochMs: Int64
    public var deliveredAtEpochMs: Int64?
    public var readAtEpochMs: Int64?

    public var id: String { messageId }

    public init(
        messageId: String,
        conversationId: String,
        senderId: String,
        recipientId: String,
        isOutgoing: Bool,
        text: String,
        contentKind: String = "TEXT",
        stickerId: String? = nil,
        stickerUrl: String? = nil,
        stickerTitle: String? = nil,
        stickerEmoji: String? = nil,
        linkUrl: String? = nil,
        docName: String? = nil,
        replyToMessageId: String? = nil,
        replyPreviewText: String? = nil,
        replySenderName: String? = nil,
        deliveryState: String = TelefamChatDeliveryState.pending.rawValue,
        disappearingTtlSeconds: Int64 = 0,
        expiresAtEpochMs: Int64? = nil,
        createdAtEpochMs: Int64 = 0,
        deliveredAtEpochMs: Int64? = nil,
        readAtEpochMs: Int64? = nil
    ) {
        self.messageId = messageId
        self.conversationId = conversationId
        self.senderId = senderId
        self.recipientId = recipientId
        self.isOutgoing = isOutgoing
        self.text = text
        self.contentKind = contentKind
        self.stickerId = stickerId
        self.stickerUrl = stickerUrl
        self.stickerTitle = stickerTitle
        self.stickerEmoji = stickerEmoji
        self.linkUrl = linkUrl
        self.docName = docName
        self.replyToMessageId = replyToMessageId
        self.replyPreviewText = replyPreviewText
        self.replySenderName = replySenderName
        self.deliveryState = deliveryState
        self.disappearingTtlSeconds = disappearingTtlSeconds
        self.expiresAtEpochMs = expiresAtEpochMs
        self.createdAtEpochMs = createdAtEpochMs
        self.deliveredAtEpochMs = deliveredAtEpochMs
        self.readAtEpochMs = readAtEpochMs
    }
}

public struct TelefamConversationUiItem: Codable, Sendable, Equatable, Identifiable {
    public var conversationId: String
    public var peerProfile: TelefamContactSummaryDto
    public var peerOnline: Bool
    public var peerLastSeenEpochMs: Int64?
    public var unreadCount: Int
    public var mutedUntilEpochMs: Int64
    public var disappearingTtlSeconds: Int64
    public var lastMessagePreview: String
    public var lastMessageContentKind: String
    public var lastMessageSenderId: String?
    public var lastMessageDeliveryState: String
    public var lastMessageTimestampMs: Int64
    public var peerJoinedNotice: Bool
    public var updatedAtEpochMs: Int64

    public var id: String { peerProfile.userId }

    public init(
        conversationId: String,
        peerProfile: TelefamContactSummaryDto,
        peerOnline: Bool = false,
        peerLastSeenEpochMs: Int64? = nil,
        unreadCount: Int = 0,
        mutedUntilEpochMs: Int64 = 0,
        disappearingTtlSeconds: Int64 = 0,
        lastMessagePreview: String = "",
        lastMessageContentKind: String = "TEXT",
        lastMessageSenderId: String? = nil,
        lastMessageDeliveryState: String = TelefamChatDeliveryState.sent.rawValue,
        lastMessageTimestampMs: Int64 = 0,
        peerJoinedNotice: Bool = false,
        updatedAtEpochMs: Int64 = 0
    ) {
        self.conversationId = conversationId
        self.peerProfile = peerProfile
        self.peerOnline = peerOnline
        self.peerLastSeenEpochMs = peerLastSeenEpochMs
        self.unreadCount = unreadCount
        self.mutedUntilEpochMs = mutedUntilEpochMs
        self.disappearingTtlSeconds = disappearingTtlSeconds
        self.lastMessagePreview = lastMessagePreview
        self.lastMessageContentKind = lastMessageContentKind
        self.lastMessageSenderId = lastMessageSenderId
        self.lastMessageDeliveryState = lastMessageDeliveryState
        self.lastMessageTimestampMs = lastMessageTimestampMs
        self.peerJoinedNotice = peerJoinedNotice
        self.updatedAtEpochMs = updatedAtEpochMs
    }
}

public protocol TelefamAuthApi: Sendable {
    func sendOtp(phoneE164: String, countryIso: String, deviceFpHash: String) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure>
    func verifyOtp(challengeId: String, phoneE164: String, otpCode: String, deviceFpHash: String) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure>
    func authenticateWithApple(identityToken: String, deviceFpHash: String) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure>
    func refreshSession(refreshToken: String, deviceFpHash: String) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure>
    func logout(sessionToken: String, deviceFpHash: String, refreshToken: String?) async
    func fetchProfile(sessionToken: String, deviceFpHash: String) async -> Result<TelefamUserProfileDto, TelefamApiFailure>
    func updateProfile(_ request: TelefamUpdateProfileRequestDto) async -> Result<TelefamUserProfileDto, TelefamApiFailure>
    func uploadSanitizedMedia(_ request: TelefamUploadMediaRequestDto) async -> Result<TelefamMediaUploadResponseDto, TelefamApiFailure>
    func downloadSanitizedMedia(sessionToken: String, deviceFpHash: String, mediaId: String) async -> Result<TelefamDownloadMediaResponseDto, TelefamApiFailure>
    func listContactsDirectory(_ request: TelefamContactsDirectoryRequestDto) async -> Result<TelefamContactsDirectoryResponseDto, TelefamApiFailure>
    func fetchContactProfile(_ request: TelefamViewUserProfileRequestDto) async -> Result<TelefamContactSummaryDto, TelefamApiFailure>
    func mutateFollow(_ request: TelefamFollowActionRequestDto) async -> Result<TelefamFollowActionResponseDto, TelefamApiFailure>
    func setContactNickname(_ request: TelefamSetNicknameRequestDto) async -> Result<TelefamContactSummaryDto, TelefamApiFailure>
    func setUserBlockState(_ request: TelefamBlockUserRequestDto) async -> Result<TelefamBlockUserResponseDto, TelefamApiFailure>
    func submitUserReport(_ request: TelefamReportUserRequestDto) async -> Result<TelefamReportUserResponseDto, TelefamApiFailure>
    func fetchPrivacySettings(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure>
    func updatePrivacySettings(_ request: TelefamUpdatePrivacyRequestDto) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure>
    func fetchAppearanceSettings(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamAppearanceSettingsDto, TelefamApiFailure>
    func updateAppearanceSettings(_ request: TelefamUpdateAppearanceRequestDto) async -> Result<TelefamAppearanceSettingsDto, TelefamApiFailure>
    func fetchNotificationSettings(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamNotificationSettingsDto, TelefamApiFailure>
    func updateNotificationSettings(_ request: TelefamUpdateNotificationsRequestDto) async -> Result<TelefamNotificationSettingsDto, TelefamApiFailure>
    func fetchContentPreferences(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamContentPreferencesDto, TelefamApiFailure>
    func updateContentPreferences(_ request: TelefamUpdateContentPrefsRequestDto) async -> Result<TelefamContentPreferencesDto, TelefamApiFailure>
    func fetchPolicyStatus(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamPolicyStatusDto, TelefamApiFailure>
    func agreePolicies(_ request: TelefamAgreePoliciesRequestDto) async -> Result<TelefamPolicyStatusDto, TelefamApiFailure>
    func listBlockedUsers(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamBlockedUsersResponseDto, TelefamApiFailure>
    func submitProblemTicket(_ request: TelefamSubmitProblemTicketRequestDto) async -> Result<TelefamProblemTicketDto, TelefamApiFailure>
    func listProblemTickets(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamListProblemTicketsResponseDto, TelefamApiFailure>
    func sendPhoneVerifyOtp(_ request: TelefamPhoneVerifySendRequestDto) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure>
    func confirmPhoneVerifyOtp(_ request: TelefamPhoneVerifyConfirmRequestDto) async -> Result<TelefamUserProfileDto, TelefamApiFailure>
    func exportAccountData(_ request: TelefamGetSettingsRequestDto) async -> Result<TelefamAccountDataExportDto, TelefamApiFailure>
    func sendDeleteAccountOtp(_ request: TelefamDeleteOtpSendRequestDto) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure>
    func confirmDeleteAccount(_ request: TelefamDeleteAccountConfirmRequestDto) async -> Result<TelefamDeleteAccountResponseDto, TelefamApiFailure>
    func registerE2eeKeys(_ request: TelefamRegisterE2eeKeysRequestDto) async -> Result<TelefamRegisterE2eeKeysResponseDto, TelefamApiFailure>
    func fetchE2eeBundle(_ request: TelefamFetchE2eeBundleRequestDto) async -> Result<TelefamE2eePreKeyBundleDto, TelefamApiFailure>
    func saveE2eeBackup(_ request: TelefamSaveE2eeBackupRequestDto) async -> Result<TelefamE2eeBackupDto, TelefamApiFailure>
    func restoreE2eeBackup(_ request: TelefamRestoreE2eeBackupRequestDto) async -> Result<TelefamE2eeBackupDto, TelefamApiFailure>
    func listConversations(_ request: TelefamListConversationsRequestDto) async -> Result<TelefamListConversationsResponseDto, TelefamApiFailure>
    func listMessages(_ request: TelefamListMessagesRequestDto) async -> Result<TelefamListMessagesResponseDto, TelefamApiFailure>
    func sendChatMessage(_ request: TelefamSendChatMessageRequestDto) async -> Result<TelefamChatMessageWireDto, TelefamApiFailure>
    func sendChatReceipt(_ request: TelefamChatReceiptRequestDto) async -> Result<TelefamChatReceiptResponseDto, TelefamApiFailure>
    func updateChatPreferences(_ request: TelefamUpdateChatPrefsRequestDto) async -> Result<TelefamChatPrefsResponseDto, TelefamApiFailure>
    func listChatMediaHistory(_ request: TelefamChatMediaHistoryRequestDto) async -> Result<TelefamChatMediaHistoryResponseDto, TelefamApiFailure>
    func queryStickerCatalog(_ request: TelefamStickerCatalogRequestDto) async -> Result<TelefamStickerCatalogResponseDto, TelefamApiFailure>
    func downloadAssetBytes(urlString: String) async -> Data?
    func buildWebSocketUrl() -> URL?
}

public final class TelefamEncryptedApiClient: TelefamAuthApi {
    private let session: URLSession
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    public init() {
        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 15
        config.timeoutIntervalForResource = 20
        self.session = URLSession(configuration: config)
    }

    private func configuredBaseUrl() -> String {
        let raw = (Bundle.main.object(forInfoDictionaryKey: "TELEFAM_API_BASE_URL") as? String ?? "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        if raw.isEmpty || raw.hasPrefix("YOUR_") || raw.hasPrefix("$(") {
            return ""
        }
        return raw.hasSuffix("/") ? String(raw.dropLast()) : raw
    }

    private func configuredPsk() -> Data? {
        let raw = (Bundle.main.object(forInfoDictionaryKey: "TELEFAM_TRANSPORT_PSK_HEX") as? String ?? "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard raw.count == 64 else { return nil }
        return TelefamNativeBridge.hexToData(raw)
    }

    public func buildWebSocketUrl() -> URL? {
        let baseUrl = configuredBaseUrl()
        guard !baseUrl.isEmpty else { return nil }
        let wsBase: String
        if baseUrl.hasPrefix("https://") {
            wsBase = "wss://" + baseUrl.dropFirst("https://".count)
        } else if baseUrl.hasPrefix("http://") {
            wsBase = "ws://" + baseUrl.dropFirst("http://".count)
        } else {
            return nil
        }
        return URL(string: "\(wsBase)/ws/v1/chat")
    }

    public func downloadAssetBytes(urlString: String) async -> Data? {
        guard TelefamNetworkMonitor.shared.isConnected,
              let url = URL(string: urlString),
              let scheme = url.scheme?.lowercased(),
              scheme == "https" || scheme == "http" else {
            return nil
        }
        do {
            let (data, response) = try await session.data(from: url)
            guard let http = response as? HTTPURLResponse,
                  (200...299).contains(http.statusCode),
                  !data.isEmpty,
                  data.count <= 4 * 1024 * 1024 else {
                return nil
            }
            return data
        } catch {
            return nil
        }
    }

    public func sendOtp(
        phoneE164: String,
        countryIso: String,
        deviceFpHash: String
    ) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/auth/otp/send",
            payload: TelefamSendOtpRequestDto(
                phoneE164: phoneE164,
                countryIso: countryIso,
                deviceFingerprintHash: deviceFpHash,
                appVersion: "1.0"
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func verifyOtp(
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        deviceFpHash: String
    ) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/auth/otp/verify",
            payload: TelefamVerifyOtpRequestDto(
                challengeId: challengeId,
                phoneE164: phoneE164,
                otpCode: otpCode,
                deviceFingerprintHash: deviceFpHash
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func authenticateWithApple(
        identityToken: String,
        deviceFpHash: String
    ) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/auth/apple",
            payload: TelefamAppleAuthRequestDto(
                identityToken: identityToken,
                deviceFingerprintHash: deviceFpHash,
                appVersion: "1.0"
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func refreshSession(
        refreshToken: String,
        deviceFpHash: String
    ) async -> Result<TelefamAuthSessionResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/auth/token/refresh",
            payload: TelefamRefreshTokenRequestDto(
                refreshToken: refreshToken,
                deviceFingerprintHash: deviceFpHash
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func fetchProfile(
        sessionToken: String,
        deviceFpHash: String
    ) async -> Result<TelefamUserProfileDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/profile/me",
            payload: TelefamGetProfileRequestDto(
                sessionToken: sessionToken,
                deviceFingerprintHash: deviceFpHash
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func updateProfile(
        _ request: TelefamUpdateProfileRequestDto
    ) async -> Result<TelefamUserProfileDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/profile/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func uploadSanitizedMedia(
        _ request: TelefamUploadMediaRequestDto
    ) async -> Result<TelefamMediaUploadResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/profile/media/upload",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func downloadSanitizedMedia(
        sessionToken: String,
        deviceFpHash: String,
        mediaId: String
    ) async -> Result<TelefamDownloadMediaResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/profile/media/download",
            payload: TelefamDownloadMediaRequestDto(
                sessionToken: sessionToken,
                deviceFingerprintHash: deviceFpHash,
                mediaId: mediaId
            ),
            deviceFpHash: deviceFpHash
        )
    }

    public func listContactsDirectory(
        _ request: TelefamContactsDirectoryRequestDto
    ) async -> Result<TelefamContactsDirectoryResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/list",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchContactProfile(
        _ request: TelefamViewUserProfileRequestDto
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/profile",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func mutateFollow(
        _ request: TelefamFollowActionRequestDto
    ) async -> Result<TelefamFollowActionResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/follow",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func setContactNickname(
        _ request: TelefamSetNicknameRequestDto
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/nickname",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func setUserBlockState(
        _ request: TelefamBlockUserRequestDto
    ) async -> Result<TelefamBlockUserResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/block",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func submitUserReport(
        _ request: TelefamReportUserRequestDto
    ) async -> Result<TelefamReportUserResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/report",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchPrivacySettings(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/privacy/get",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func updatePrivacySettings(
        _ request: TelefamUpdatePrivacyRequestDto
    ) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/privacy/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchAppearanceSettings(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamAppearanceSettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/appearance/get",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func updateAppearanceSettings(
        _ request: TelefamUpdateAppearanceRequestDto
    ) async -> Result<TelefamAppearanceSettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/appearance/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchNotificationSettings(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamNotificationSettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/notifications/get",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func updateNotificationSettings(
        _ request: TelefamUpdateNotificationsRequestDto
    ) async -> Result<TelefamNotificationSettingsDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/notifications/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchContentPreferences(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamContentPreferencesDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/content/get",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func updateContentPreferences(
        _ request: TelefamUpdateContentPrefsRequestDto
    ) async -> Result<TelefamContentPreferencesDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/content/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchPolicyStatus(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamPolicyStatusDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/policies/get",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func agreePolicies(
        _ request: TelefamAgreePoliciesRequestDto
    ) async -> Result<TelefamPolicyStatusDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/settings/policies/agree",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func listBlockedUsers(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamBlockedUsersResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/contacts/blocked/list",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func submitProblemTicket(
        _ request: TelefamSubmitProblemTicketRequestDto
    ) async -> Result<TelefamProblemTicketDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/tickets/submit",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func listProblemTickets(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamListProblemTicketsResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/tickets/list",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func sendPhoneVerifyOtp(
        _ request: TelefamPhoneVerifySendRequestDto
    ) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/account/phone/verify/send",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func confirmPhoneVerifyOtp(
        _ request: TelefamPhoneVerifyConfirmRequestDto
    ) async -> Result<TelefamUserProfileDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/account/phone/verify/confirm",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func exportAccountData(
        _ request: TelefamGetSettingsRequestDto
    ) async -> Result<TelefamAccountDataExportDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/account/data/export",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func sendDeleteAccountOtp(
        _ request: TelefamDeleteOtpSendRequestDto
    ) async -> Result<TelefamSendOtpResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/account/delete/otp/send",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func confirmDeleteAccount(
        _ request: TelefamDeleteAccountConfirmRequestDto
    ) async -> Result<TelefamDeleteAccountResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/account/delete/confirm",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func registerE2eeKeys(
        _ request: TelefamRegisterE2eeKeysRequestDto
    ) async -> Result<TelefamRegisterE2eeKeysResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/e2ee/keys/register",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func fetchE2eeBundle(
        _ request: TelefamFetchE2eeBundleRequestDto
    ) async -> Result<TelefamE2eePreKeyBundleDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/e2ee/keys/bundle",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func saveE2eeBackup(
        _ request: TelefamSaveE2eeBackupRequestDto
    ) async -> Result<TelefamE2eeBackupDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/e2ee/backup/save",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func restoreE2eeBackup(
        _ request: TelefamRestoreE2eeBackupRequestDto
    ) async -> Result<TelefamE2eeBackupDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/e2ee/backup/restore",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func listConversations(
        _ request: TelefamListConversationsRequestDto
    ) async -> Result<TelefamListConversationsResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/conversations/list",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func listMessages(
        _ request: TelefamListMessagesRequestDto
    ) async -> Result<TelefamListMessagesResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/messages/list",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func sendChatMessage(
        _ request: TelefamSendChatMessageRequestDto
    ) async -> Result<TelefamChatMessageWireDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/messages/send",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func sendChatReceipt(
        _ request: TelefamChatReceiptRequestDto
    ) async -> Result<TelefamChatReceiptResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/messages/receipt",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func updateChatPreferences(
        _ request: TelefamUpdateChatPrefsRequestDto
    ) async -> Result<TelefamChatPrefsResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/preferences/update",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func listChatMediaHistory(
        _ request: TelefamChatMediaHistoryRequestDto
    ) async -> Result<TelefamChatMediaHistoryResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/chat/history/media",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func queryStickerCatalog(
        _ request: TelefamStickerCatalogRequestDto
    ) async -> Result<TelefamStickerCatalogResponseDto, TelefamApiFailure> {
        await executeEncryptedPost(
            route: "/api/v1/stickers/catalog",
            payload: request,
            deviceFpHash: request.deviceFingerprintHash
        )
    }

    public func logout(sessionToken: String, deviceFpHash: String, refreshToken: String? = nil) async {
        let baseUrl = configuredBaseUrl()
        guard !baseUrl.isEmpty, let psk = configuredPsk(),
              let url = URL(string: "\(baseUrl)/api/v1/auth/session/logout") else {
            return
        }
        let route = "/api/v1/auth/session/logout"
        let timestampMs = Int64(Date().timeIntervalSince1970 * 1000)
        guard let payloadData = try? encoder.encode(
                  TelefamLogoutRequestDto(
                      sessionToken: sessionToken,
                      deviceFingerprintHash: deviceFpHash,
                      refreshToken: refreshToken
                  )
              ),
              let payloadString = String(data: payloadData, encoding: .utf8),
              let encrypted = TelefamNativeBridge.encryptEnvelope(
                  psk32: psk,
                  aad: "\(route)|\(timestampMs)|\(deviceFpHash)",
                  plaintext: payloadString
              ) else {
            return
        }
        let env = TelefamEncryptedEnvelopeDto(
            keyId: "v1",
            nonceB64: encrypted.nonceB64,
            ciphertextB64: encrypted.ciphertextB64,
            tagB64: encrypted.tagB64,
            timestampMs: timestampMs,
            deviceFingerprintHash: deviceFpHash
        )
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = try? encoder.encode(env)
        _ = try? await session.data(for: req)
    }

    private func executeEncryptedPost<Req: Encodable, Resp: Decodable>(
        route: String,
        payload: Req,
        deviceFpHash: String
    ) async -> Result<Resp, TelefamApiFailure> {
        if !TelefamNetworkMonitor.shared.isConnected {
            return .failure(.noInternet(message: TelefamErrorMapper.noInternetMessage))
        }
        let baseUrl = configuredBaseUrl()
        guard !baseUrl.isEmpty,
              let psk = configuredPsk(),
              let url = URL(string: "\(baseUrl)\(route)") else {
            return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
        }

        do {
            let timestampMs = Int64(Date().timeIntervalSince1970 * 1000)
            let payloadData = try encoder.encode(payload)
            guard let payloadStr = String(data: payloadData, encoding: .utf8),
                  let parts = TelefamNativeBridge.encryptEnvelope(
                      psk32: psk,
                      aad: "\(route)|\(timestampMs)|\(deviceFpHash)",
                      plaintext: payloadStr
                  ) else {
                return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
            }

            let env = TelefamEncryptedEnvelopeDto(
                keyId: "v1",
                nonceB64: parts.nonceB64,
                ciphertextB64: parts.ciphertextB64,
                tagB64: parts.tagB64,
                timestampMs: timestampMs,
                deviceFingerprintHash: deviceFpHash
            )

            var request = URLRequest(url: url)
            request.httpMethod = "POST"
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.setValue(deviceFpHash, forHTTPHeaderField: "X-Telefam-Device-Fingerprint")
            request.httpBody = try encoder.encode(env)

            let (data, response) = try await session.data(for: request)
            guard let http = response as? HTTPURLResponse else {
                return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
            }
            if !(200...299).contains(http.statusCode) {
                if let errDto = try? decoder.decode(TelefamServerErrorDto.self, from: data) {
                    if errDto.code == "COOLDOWN_ACTIVE",
                       let rem = errDto.cooldownRemainingSeconds {
                        return .failure(.cooldownActive(
                            remainingSeconds: rem,
                            nextCooldownSeconds: errDto.nextCooldownSeconds ?? 60,
                            attemptCount: errDto.sendAttemptCount ?? 1,
                            message: TelefamErrorMapper.genericErrorMessage
                        ))
                    }
                    if errDto.code == "PHONE_VERIFICATION_REQUIRED" ||
                        errDto.code == "OWNERSHIP_VERIFICATION_FAILED" ||
                        errDto.code == "ACCOUNT_PURGED" {
                        let cleanMsg = errDto.message.trimmingCharacters(in: .whitespacesAndNewlines)
                        return .failure(.serverCode(
                            code: errDto.code,
                            message: cleanMsg.isEmpty ? TelefamErrorMapper.genericErrorMessage : cleanMsg
                        ))
                    }
                }
                if http.statusCode == 401 {
                    return .failure(.unauthorized(message: TelefamErrorMapper.genericErrorMessage))
                }
                return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
            }

            let respEnv = try decoder.decode(TelefamEncryptedEnvelopeDto.self, from: data)
            guard let decrypted = TelefamNativeBridge.decryptEnvelope(
                psk32: psk,
                nonceB64: respEnv.nonceB64,
                aad: "\(route)|response|\(deviceFpHash)",
                ciphertextB64: respEnv.ciphertextB64,
                tagB64: respEnv.tagB64
            ), let decryptedData = decrypted.data(using: .utf8) else {
                return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
            }
            let parsed = try decoder.decode(Resp.self, from: decryptedData)
            return .success(parsed)
        } catch {
            return .failure(TelefamErrorMapper.sanitize(error))
        }
    }
}
