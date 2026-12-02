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

    public init(
        userId: String,
        sessionToken: String,
        refreshToken: String = "",
        authMethod: String,
        displayIdentifier: String,
        expiresAtEpochMs: Int64,
        refreshExpiresAtEpochMs: Int64 = 0,
        profile: TelefamUserProfileDto? = nil
    ) {
        self.userId = userId
        self.sessionToken = sessionToken
        self.refreshToken = refreshToken
        self.authMethod = authMethod
        self.displayIdentifier = displayIdentifier
        self.expiresAtEpochMs = expiresAtEpochMs
        self.refreshExpiresAtEpochMs = refreshExpiresAtEpochMs
        self.profile = profile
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
        self.settingsVersion = settingsVersion
        self.updatedAtEpochMs = updatedAtEpochMs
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

public struct TelefamCachedSettingsBundleDto: Codable, Sendable, Equatable {
    public var privacy: TelefamPrivacySettingsDto
    public var appearance: TelefamAppearanceSettingsDto

    public init(
        privacy: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto(),
        appearance: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto()
    ) {
        self.privacy = privacy
        self.appearance = appearance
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
}

public struct TelefamUpdateAppearanceRequestDto: Codable, Sendable {
    public let sessionToken: String
    public let deviceFingerprintHash: String
    public let themeId: String
    public let bubbleColorId: String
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
                if let errDto = try? decoder.decode(TelefamServerErrorDto.self, from: data),
                   errDto.code == "COOLDOWN_ACTIVE",
                   let rem = errDto.cooldownRemainingSeconds {
                    return .failure(.cooldownActive(
                        remainingSeconds: rem,
                        nextCooldownSeconds: errDto.nextCooldownSeconds ?? 60,
                        attemptCount: errDto.sendAttemptCount ?? 1,
                        message: TelefamErrorMapper.genericErrorMessage
                    ))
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
