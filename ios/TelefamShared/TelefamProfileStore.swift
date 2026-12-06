import CryptoKit
import Foundation
import Security

private struct TelefamPendingProfilePayloadDto: Codable, Sendable {
    let displayName: String
    let username: String
    let bio: String
    let gender: String
    let countryIso: String?
    let backgroundMediaIds: [String]?
    let removeAvatar: Bool
}

private struct TelefamPendingMediaPayloadDto: Codable, Sendable {
    let mediaType: String
    let slotIndex: Int
    let localMediaKey: String
    let clientSha256: String
}

private struct TelefamPendingFollowPayloadDto: Codable, Sendable {
    let targetUserId: String
    let follow: Bool
}

private struct TelefamPendingNicknamePayloadDto: Codable, Sendable {
    let targetUserId: String
    let nickname: String
}

private struct TelefamPendingBlockPayloadDto: Codable, Sendable {
    let targetUserId: String
    let block: Bool
}

private struct TelefamPendingReportPayloadDto: Codable, Sendable {
    let targetUserId: String
    let reasonCode: String
    let details: String
}

private struct TelefamPendingTicketPayloadDto: Codable, Sendable {
    let localTicketId: String
    let category: String
    let subject: String
    let description: String
}

private enum TelefamPendingOpKind: String, Codable, Sendable {
    case uploadMedia = "UPLOAD_MEDIA"
    case updateProfile = "UPDATE_PROFILE"
    case followUser = "FOLLOW_USER"
    case setNickname = "SET_NICKNAME"
    case blockUser = "BLOCK_USER"
    case reportUser = "REPORT_USER"
    case updatePrivacy = "UPDATE_PRIVACY"
    case updateAppearance = "UPDATE_APPEARANCE"
    case updateNotifications = "UPDATE_NOTIFICATIONS"
    case updateContentPrefs = "UPDATE_CONTENT_PREFS"
    case agreePolicies = "AGREE_POLICIES"
    case submitTicket = "SUBMIT_TICKET"
}

private struct TelefamPendingOpRecord: Codable, Sendable {
    let opId: String
    let userId: String
    let kind: TelefamPendingOpKind
    let payloadData: Data
    let createdAtMs: Int64
    var attemptCount: Int
}

public protocol TelefamProfileStoreApi: Sendable {
    func loadCachedProfile(userId: String) async -> TelefamUserProfileDto?
    func seedInitialProfile(session: TelefamAuthSessionResponseDto) async -> TelefamUserProfileDto
    func updateProfileOfflineFirst(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?,
        backgroundMediaIds: [String]?,
        removeAvatar: Bool
    ) async -> TelefamUserProfileDto
    func stageMediaOfflineFirst(
        userId: String,
        mediaType: String,
        slotIndex: Int,
        processed: TelefamProcessedUploadImage
    ) async -> TelefamUserProfileDto
    func pullToRefreshProfile(userId: String) async -> Result<TelefamUserProfileDto, TelefamApiFailure>
    func syncPendingOperations() async -> Bool
    func loadDecryptedMediaData(mediaKey: String) async -> Data?
    func clearProfileCache(userId: String) async

    func loadCachedContacts(viewerUserId: String) async -> [TelefamContactSummaryDto]
    func fetchContactsDirectory(
        viewerUserId: String,
        tab: String,
        targetUserId: String?,
        query: String,
        cursor: String?,
        limit: Int
    ) async -> Result<TelefamContactsDirectoryResponseDto, TelefamApiFailure>
    func fetchUserProfile(
        viewerUserId: String,
        targetUserId: String
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure>
    func toggleFollowOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        follow: Bool
    ) async -> Result<TelefamFollowActionResponseDto, TelefamApiFailure>
    func setNicknameOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        nickname: String
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure>
    func setBlockOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        block: Bool
    ) async -> Result<TelefamBlockUserResponseDto, TelefamApiFailure>
    func submitReportOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        reasonCode: String,
        details: String
    ) async -> Result<TelefamReportUserResponseDto, TelefamApiFailure>

    func loadCachedSettings(userId: String) async -> TelefamCachedSettingsBundleDto
    func refreshSettings(userId: String) async -> TelefamCachedSettingsBundleDto
    func updatePrivacyOfflineFirst(userId: String, settings: TelefamPrivacySettingsDto) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure>
    func updateAppearanceOfflineFirst(userId: String, themeId: String, bubbleColorId: String) async -> TelefamAppearanceSettingsDto
    func updateNotificationsOfflineFirst(userId: String, settings: TelefamNotificationSettingsDto) async -> TelefamNotificationSettingsDto
    func updateContentPrefsOfflineFirst(userId: String, prefs: TelefamContentPreferencesDto) async -> TelefamContentPreferencesDto
    func agreePoliciesOfflineFirst(userId: String, tosVersion: String, privacyVersion: String, guidelinesVersion: String) async -> TelefamPolicyStatusDto
    func loadCachedProblemTickets(userId: String) async -> [TelefamProblemTicketDto]
    func submitProblemTicketOfflineFirst(userId: String, category: String, subject: String, description: String) async -> TelefamProblemTicketDto
    func refreshProblemTickets(userId: String) async -> [TelefamProblemTicketDto]
    func fetchBlockedUsersOfflineFirst(userId: String) async -> [TelefamContactSummaryDto]
}

public actor TelefamProfileStore: TelefamProfileStoreApi {
    private let keychainService = "com.telefam.tele.app.profile.key"
    private let keychainAccount = "telefam_profile_aes_master_v1"

    private let authApi: TelefamAuthApi
    private let sessionStorage: TelefamSessionStorage
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()
    private let baseDir: URL
    private let mediaDir: URL
    private var cachedMasterKey: SymmetricKey?
    private var isSyncing = false

    public init(
        authApi: TelefamAuthApi = TelefamEncryptedApiClient(),
        sessionStorage: TelefamSessionStorage = TelefamEncryptedSessionStore()
    ) {
        self.authApi = authApi
        self.sessionStorage = sessionStorage
        let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let root = appSupport.appendingPathComponent("TelefamEncryptedProfile", isDirectory: true)
        self.baseDir = root
        self.mediaDir = root.appendingPathComponent("Media", isDirectory: true)
        try? FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        try? FileManager.default.createDirectory(at: mediaDir, withIntermediateDirectories: true)
    }

    public func loadCachedProfile(userId: String) async -> TelefamUserProfileDto? {
        guard let key = sanitizeFileKey(userId) else { return nil }
        let fileUrl = baseDir.appendingPathComponent("profile_\(key).enc")
        guard let data = readDecryptedFile(at: fileUrl) else { return nil }
        return try? decoder.decode(TelefamUserProfileDto.self, from: data)
    }

    public func seedInitialProfile(session: TelefamAuthSessionResponseDto) async -> TelefamUserProfileDto {
        let existing = await loadCachedProfile(userId: session.userId)
        let baseProfile = session.profile ?? TelefamUserProfileDto(
            userId: session.userId,
            displayName: "Telefam User",
            username: "tele" + String(session.userId.prefix(4)).lowercased(),
            countryIso: nil,
            verifiedPhoneCountryIso: nil,
            phoneVerified: session.authMethod == "PHONE_OTP",
            countryTrustLevel: session.authMethod == "PHONE_OTP" ? "VERIFIED_PHONE" : "UNVERIFIED"
        )
        var enriched = baseProfile
        if !enriched.phoneVerified && (enriched.countryIso ?? "").isEmpty {
            enriched.countryIso = TelefamCountryDetector.detect().iso2
            enriched.countryTrustLevel = "UNVERIFIED"
        }

        let pending = loadPendingOps().filter { $0.userId == session.userId }
        if let existing, !pending.isEmpty || existing.profileVersion > enriched.profileVersion {
            await sessionStorage.updateSavedAccountProfile(userId: session.userId, profile: existing)
            return existing
        }
        saveEncryptedProfile(enriched)
        await sessionStorage.updateSavedAccountProfile(userId: session.userId, profile: enriched)
        return enriched
    }

    public func updateProfileOfflineFirst(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?,
        backgroundMediaIds: [String]?,
        removeAvatar: Bool = false
    ) async -> TelefamUserProfileDto {
        let cleanName = TelefamClientProfileSanitizer.sanitizeDisplayName(displayName)
        let cleanUsername = TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
        let cleanBio = TelefamClientProfileSanitizer.sanitizeBio(bio)
        let cleanGender = TelefamGenderOption.fromWire(gender).rawValue
        let cleanCountry = TelefamClientProfileSanitizer.sanitizeCountryIso(countryIso)

        var current = await loadCachedProfile(userId: userId) ?? TelefamUserProfileDto(
            userId: userId,
            displayName: cleanName,
            username: cleanUsername.isEmpty ? "telefam" : cleanUsername
        )

        let nextCountry = cleanCountry ?? current.countryIso
        let nextTrust = (current.phoneVerified && nextCountry == current.verifiedPhoneCountryIso)
            ? "VERIFIED_PHONE"
            : "UNVERIFIED"
        let nextBackgrounds = backgroundMediaIds.map { Array($0.prefix(5)) } ?? current.backgroundMediaIds
        for removed in current.backgroundMediaIds where !nextBackgrounds.contains(removed) {
            deleteMediaFile(removed)
        }
        if removeAvatar, let av = current.avatarMediaId {
            deleteMediaFile(av)
            current.avatarMediaId = nil
        }

        current.displayName = cleanName
        current.username = cleanUsername.isEmpty ? current.username : cleanUsername
        current.bio = cleanBio
        current.gender = cleanGender
        current.countryIso = nextCountry
        current.countryTrustLevel = nextTrust
        current.backgroundMediaIds = nextBackgrounds
        current.updatedAtEpochMs = Int64(Date().timeIntervalSince1970 * 1000)

        saveEncryptedProfile(current)

        let opPayload = TelefamPendingProfilePayloadDto(
            displayName: current.displayName,
            username: current.username,
            bio: current.bio,
            gender: current.gender,
            countryIso: current.countryIso,
            backgroundMediaIds: backgroundMediaIds.map { Array($0.prefix(5)) },
            removeAvatar: removeAvatar
        )
        if let payloadData = try? encoder.encode(opPayload) {
            appendPendingOp(
                TelefamPendingOpRecord(
                    opId: "prof_\(UUID().uuidString)",
                    userId: userId,
                    kind: .updateProfile,
                    payloadData: payloadData,
                    createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                    attemptCount: 0
                )
            )
        }

        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        let finalProfile = await loadCachedProfile(userId: userId) ?? current
        await sessionStorage.updateSavedAccountProfile(userId: userId, profile: finalProfile)
        return finalProfile
    }

    public func stageMediaOfflineFirst(
        userId: String,
        mediaType: String,
        slotIndex: Int,
        processed: TelefamProcessedUploadImage
    ) async -> TelefamUserProfileDto {
        let cleanType = mediaType.uppercased() == "AVATAR" ? "AVATAR" : "BACKGROUND"
        let cleanSlot = cleanType == "AVATAR" ? 0 : min(max(slotIndex, 0), 4)
        let prefix = cleanType == "AVATAR" ? "av" : "bg"
        let randomHex = UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(16).lowercased()
        let localKey = "local_\(prefix)_\(randomHex)"

        writeEncryptedMedia(key: localKey, bytes: processed.jpegBytes)

        var current = await loadCachedProfile(userId: userId) ?? TelefamUserProfileDto(
            userId: userId,
            displayName: "Telefam User",
            username: "tele" + String(userId.prefix(4)).lowercased()
        )

        if cleanType == "AVATAR" {
            if let old = current.avatarMediaId, old.hasPrefix("local_") {
                deleteMediaFile(old)
            }
            current.avatarMediaId = localKey
        } else {
            var bgs = current.backgroundMediaIds
            if cleanSlot < bgs.count {
                if bgs[cleanSlot].hasPrefix("local_") { deleteMediaFile(bgs[cleanSlot]) }
                bgs[cleanSlot] = localKey
            } else if bgs.count < 5 {
                bgs.append(localKey)
            } else {
                if bgs[4].hasPrefix("local_") { deleteMediaFile(bgs[4]) }
                bgs[4] = localKey
            }
            current.backgroundMediaIds = Array(bgs.prefix(5))
        }
        current.updatedAtEpochMs = Int64(Date().timeIntervalSince1970 * 1000)
        saveEncryptedProfile(current)

        let mediaOp = TelefamPendingMediaPayloadDto(
            mediaType: cleanType,
            slotIndex: cleanSlot,
            localMediaKey: localKey,
            clientSha256: processed.sha256Hex
        )
        if let payloadData = try? encoder.encode(mediaOp) {
            appendPendingOp(
                TelefamPendingOpRecord(
                    opId: "media_\(UUID().uuidString)",
                    userId: userId,
                    kind: .uploadMedia,
                    payloadData: payloadData,
                    createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                    attemptCount: 0
                )
            )
        }

        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        let finalProfile = await loadCachedProfile(userId: userId) ?? current
        await sessionStorage.updateSavedAccountProfile(userId: userId, profile: finalProfile)
        return finalProfile
    }

    public func pullToRefreshProfile(userId: String) async -> Result<TelefamUserProfileDto, TelefamApiFailure> {
        if !TelefamNetworkMonitor.shared.isConnected {
            return .failure(.noInternet(message: TelefamErrorMapper.noInternetMessage))
        }
        _ = await syncPendingOperations()
        guard let initialSession = await ensureValidAccessToken() else {
            return .failure(.unauthorized(message: TelefamErrorMapper.genericErrorMessage))
        }
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let (activeSession, result) = await withAuthRetry(initialSession: initialSession) { sess in
            await authApi.fetchProfile(sessionToken: sess.sessionToken, deviceFpHash: fpHash)
        }
        if case .success(let remote) = result {
            let pending = loadPendingOps().filter { $0.userId == userId }
            if pending.isEmpty {
                saveEncryptedProfile(remote)
                await sessionStorage.updateSavedAccountProfile(userId: userId, profile: remote)
                await prefetchRemoteMediaIfMissing(sessionToken: activeSession.sessionToken, fpHash: fpHash, profile: remote)
            }
        }
        return result
    }

    public func syncPendingOperations() async -> Bool {
        guard !isSyncing else { return true }
        isSyncing = true
        defer { isSyncing = false }

        var ops = loadPendingOps()
        guard !ops.isEmpty else { return true }
        guard TelefamNetworkMonitor.shared.isConnected else { return false }
        guard var activeSession = await ensureValidAccessToken() else { return false }

        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        var localToServerMap: [String: String] = [:]
        var allSucceeded = true

        for idx in ops.indices {
            var op = ops[idx]
            if op.userId != activeSession.userId { continue }

            switch op.kind {
            case .uploadMedia:
                guard let mediaOp = try? decoder.decode(TelefamPendingMediaPayloadDto.self, from: op.payloadData),
                      let bytes = readEncryptedMedia(key: mediaOp.localMediaKey) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.uploadSanitizedMedia(
                        TelefamUploadMediaRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            mediaType: mediaOp.mediaType,
                            slotIndex: mediaOp.slotIndex,
                            fileExtension: "jpg",
                            rawBytesB64: bytes.base64EncodedString(),
                            clientSha256: mediaOp.clientSha256
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let uploaded):
                    let serverId = uploaded.mediaId
                    localToServerMap[mediaOp.localMediaKey] = serverId
                    if let mapData = serverId.data(using: .utf8) {
                        writeEncryptedMedia(key: "idmap_\(mediaOp.localMediaKey)", bytes: mapData)
                    }
                    renameMediaKey(from: mediaOp.localMediaKey, to: serverId)
                    removePendingOp(opId: op.opId)
                    saveEncryptedProfile(uploaded.profile)
                    await sessionStorage.updateSavedAccountProfile(userId: activeSession.userId, profile: uploaded.profile)

                case .failure(let err):
                    if case .unauthorized = err { return false }
                    allSucceeded = false
                }

            case .updateProfile:
                guard let profOp = try? decoder.decode(TelefamPendingProfilePayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let mappedBgs: [String]? = profOp.backgroundMediaIds?.compactMap { id in
                    if let direct = localToServerMap[id] { return direct }
                    if id.hasPrefix("local_"),
                       let data = readEncryptedMedia(key: "idmap_\(id)"),
                       let resolved = String(data: data, encoding: .utf8),
                       !resolved.hasPrefix("local_") {
                        return resolved
                    }
                    return id.hasPrefix("local_") ? nil : id
                }

                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updateProfile(
                        TelefamUpdateProfileRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            displayName: profOp.displayName,
                            username: profOp.username,
                            bio: profOp.bio,
                            gender: profOp.gender,
                            countryIso: profOp.countryIso,
                            backgroundMediaIds: mappedBgs,
                            removeAvatar: profOp.removeAvatar
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let updated):
                    removePendingOp(opId: op.opId)
                    saveEncryptedProfile(updated)
                    await sessionStorage.updateSavedAccountProfile(userId: activeSession.userId, profile: updated)

                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 8 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .followUser:
                guard let payload = try? decoder.decode(TelefamPendingFollowPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.mutateFollow(
                        TelefamFollowActionRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            targetUserId: payload.targetUserId,
                            follow: payload.follow
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let resp):
                    removePendingOp(opId: op.opId)
                    upsertCachedContact(viewerUserId: activeSession.userId, contact: resp.targetProfile)
                    saveEncryptedProfile(resp.ownerProfile)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 6 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .setNickname:
                guard let payload = try? decoder.decode(TelefamPendingNicknamePayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.setContactNickname(
                        TelefamSetNicknameRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            targetUserId: payload.targetUserId,
                            nickname: payload.nickname
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let updated):
                    removePendingOp(opId: op.opId)
                    upsertCachedContact(viewerUserId: activeSession.userId, contact: updated)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 6 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .blockUser:
                guard let payload = try? decoder.decode(TelefamPendingBlockPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.setUserBlockState(
                        TelefamBlockUserRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            targetUserId: payload.targetUserId,
                            block: payload.block
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let resp):
                    removePendingOp(opId: op.opId)
                    if payload.block {
                        removeCachedContact(viewerUserId: activeSession.userId, targetUserId: payload.targetUserId)
                    } else {
                        upsertCachedContact(viewerUserId: activeSession.userId, contact: resp.targetProfile)
                    }
                    saveEncryptedProfile(resp.ownerProfile)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 6 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .reportUser:
                guard let payload = try? decoder.decode(TelefamPendingReportPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.submitUserReport(
                        TelefamReportUserRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            targetUserId: payload.targetUserId,
                            reasonCode: payload.reasonCode,
                            details: payload.details
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success:
                    removePendingOp(opId: op.opId)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 6 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .updatePrivacy:
                guard let priv = try? decoder.decode(TelefamPrivacySettingsDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let sanitized = TelefamClientProfileSanitizer.sanitizePrivacySettings(priv)
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updatePrivacySettings(
                        TelefamUpdatePrivacyRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            whoCanScreenshot: sanitized.whoCanScreenshot,
                            onlineIndicators: sanitized.onlineIndicators,
                            typingIndicators: sanitized.typingIndicators,
                            readReceipt: sanitized.readReceipt,
                            forwardMessage: sanitized.forwardMessage,
                            copyMessage: sanitized.copyMessage,
                            saveMedia: sanitized.saveMedia,
                            messageRequest: sanitized.messageRequest,
                            allowCalls: sanitized.allowCalls,
                            privateAccount: sanitized.privateAccount,
                            activityStatus: sanitized.activityStatus,
                            whoCanSeeVideos: sanitized.whoCanSeeVideos,
                            whoCanSeeLikes: sanitized.whoCanSeeLikes,
                            whoCanComment: sanitized.whoCanComment,
                            whoCanSeeFollowing: sanitized.whoCanSeeFollowing,
                            whoCanMention: sanitized.whoCanMention
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var bundle = readCachedSettingsBundle(userId: activeSession.userId)
                    bundle.privacy = TelefamClientProfileSanitizer.sanitizePrivacySettings(remote)
                    saveCachedSettingsBundle(userId: activeSession.userId, bundle: bundle)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else if case .serverCode(let code, _) = err, code == "PHONE_VERIFICATION_REQUIRED" {
                        removePendingOp(opId: op.opId)
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 8 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .updateAppearance:
                guard let app = try? decoder.decode(TelefamAppearanceSettingsDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let cleanTheme = TelefamClientProfileSanitizer.sanitizeThemeId(app.themeId)
                let cleanBubble = TelefamClientProfileSanitizer.sanitizeBubbleColorId(app.bubbleColorId)
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updateAppearanceSettings(
                        TelefamUpdateAppearanceRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            themeId: cleanTheme,
                            bubbleColorId: cleanBubble
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var bundle = readCachedSettingsBundle(userId: activeSession.userId)
                    bundle.appearance = remote
                    saveCachedSettingsBundle(userId: activeSession.userId, bundle: bundle)
                case .failure(let err):
                    if case .unauthorized = err {
                        return false
                    } else if case .noInternet = err {
                        return false
                    } else {
                        op.attemptCount += 1
                        if op.attemptCount >= 8 {
                            removePendingOp(opId: op.opId)
                        } else {
                            ops[idx] = op
                            savePendingOps(ops.filter { existing in
                                loadPendingOps().contains(where: { $0.opId == existing.opId })
                            })
                            allSucceeded = false
                        }
                    }
                }

            case .updateNotifications:
                guard let notif = try? decoder.decode(TelefamNotificationSettingsDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updateNotificationSettings(
                        TelefamUpdateNotificationsRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            pushEnabled: notif.pushEnabled,
                            messagePreviews: notif.messagePreviews,
                            emailEnabled: notif.emailEnabled,
                            smsEnabled: notif.smsEnabled,
                            activityAlerts: notif.activityAlerts,
                            soundEnabled: notif.soundEnabled
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var bundle = readCachedSettingsBundle(userId: activeSession.userId)
                    bundle.notifications = remote
                    saveCachedSettingsBundle(userId: activeSession.userId, bundle: bundle)
                case .failure(let err):
                    if case .unauthorized = err { return false }
                    if case .noInternet = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 8 { removePendingOp(opId: op.opId) } else { allSucceeded = false }
                }

            case .updateContentPrefs:
                guard let prefs = try? decoder.decode(TelefamContentPreferencesDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let cleanLang = TelefamClientProfileSanitizer.sanitizePreferredLanguage(prefs.preferredLanguage)
                let cleanQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(prefs.videoQuality)
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.updateContentPreferences(
                        TelefamUpdateContentPrefsRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            suggestedContent: prefs.suggestedContent,
                            preferredLanguage: cleanLang,
                            videoQuality: cleanQuality,
                            autoplayMedia: prefs.autoplayMedia,
                            dataSaver: prefs.dataSaver
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var bundle = readCachedSettingsBundle(userId: activeSession.userId)
                    bundle.contentPreferences = remote
                    saveCachedSettingsBundle(userId: activeSession.userId, bundle: bundle)
                case .failure(let err):
                    if case .unauthorized = err { return false }
                    if case .noInternet = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 8 { removePendingOp(opId: op.opId) } else { allSucceeded = false }
                }

            case .agreePolicies:
                guard let reqDto = try? decoder.decode(TelefamPolicyStatusDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.agreePolicies(
                        TelefamAgreePoliciesRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            tosVersion: reqDto.tosVersion,
                            privacyVersion: reqDto.privacyVersion,
                            guidelinesVersion: reqDto.guidelinesVersion
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var bundle = readCachedSettingsBundle(userId: activeSession.userId)
                    bundle.policyStatus = remote
                    saveCachedSettingsBundle(userId: activeSession.userId, bundle: bundle)
                case .failure(let err):
                    if case .unauthorized = err { return false }
                    if case .noInternet = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 8 { removePendingOp(opId: op.opId) } else { allSucceeded = false }
                }

            case .submitTicket:
                guard let payload = try? decoder.decode(TelefamPendingTicketPayloadDto.self, from: op.payloadData) else {
                    removePendingOp(opId: op.opId)
                    continue
                }
                let (nextSess, res) = await withAuthRetry(initialSession: activeSession) { sess in
                    await authApi.submitProblemTicket(
                        TelefamSubmitProblemTicketRequestDto(
                            sessionToken: sess.sessionToken,
                            deviceFingerprintHash: fpHash,
                            category: payload.category,
                            subject: payload.subject,
                            description: payload.description
                        )
                    )
                }
                activeSession = nextSess
                switch res {
                case .success(let remote):
                    removePendingOp(opId: op.opId)
                    var list = readCachedTickets(userId: activeSession.userId)
                        .filter { $0.ticketId != payload.localTicketId && $0.ticketId != remote.ticketId }
                    list.insert(remote, at: 0)
                    saveCachedTickets(userId: activeSession.userId, tickets: list)
                case .failure(let err):
                    if case .unauthorized = err { return false }
                    if case .noInternet = err { return false }
                    op.attemptCount += 1
                    if op.attemptCount >= 8 { removePendingOp(opId: op.opId) } else { allSucceeded = false }
                }
            }
        }
        return allSucceeded
    }

    public func loadDecryptedMediaData(mediaKey: String) async -> Data? {
        if let local = readEncryptedMedia(key: mediaKey) {
            return local
        }
        guard !mediaKey.hasPrefix("local_"),
              TelefamNetworkMonitor.shared.isConnected,
              let initialSession = await ensureValidAccessToken() else {
            return nil
        }
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
            await authApi.downloadSanitizedMedia(
                sessionToken: sess.sessionToken,
                deviceFpHash: fpHash,
                mediaId: mediaKey
            )
        }
        if case .success(let dl) = res,
           let decoded = Data(base64Encoded: dl.bytesB64) {
            writeEncryptedMedia(key: mediaKey, bytes: decoded)
            return decoded
        }
        return nil
    }

    public func clearProfileCache(userId: String) async {
        if let key = sanitizeFileKey(userId) {
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("profile_\(key).enc"))
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("contacts_\(key).enc"))
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("settings_\(key).enc"))
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("tickets_\(key).enc"))
        }
        let remaining = loadPendingOps().filter { $0.userId != userId }
        savePendingOps(remaining)

        // Retain media files referenced by any remaining saved account on device
        var referencedMediaKeys = Set<String>()
        if let baseFiles = try? FileManager.default.contentsOfDirectory(at: baseDir, includingPropertiesForKeys: nil) {
            for f in baseFiles {
                let name = f.lastPathComponent
                if name.hasPrefix("profile_"),
                   let data = readDecryptedFile(at: f),
                   let p = try? decoder.decode(TelefamUserProfileDto.self, from: data) {
                    if let av = p.avatarMediaId { referencedMediaKeys.insert(av) }
                    for bg in p.backgroundMediaIds { referencedMediaKeys.insert(bg) }
                } else if name.hasPrefix("contacts_"),
                          let data = readDecryptedFile(at: f),
                          let list = try? decoder.decode([TelefamContactSummaryDto].self, from: data) {
                    for c in list {
                        if let av = c.avatarMediaId { referencedMediaKeys.insert(av) }
                        for bg in c.backgroundMediaIds { referencedMediaKeys.insert(bg) }
                    }
                }
            }
        }
        if let files = try? FileManager.default.contentsOfDirectory(at: mediaDir, includingPropertiesForKeys: nil) {
            for f in files {
                let keyName = f.deletingPathExtension().lastPathComponent
                if !referencedMediaKeys.contains(keyName) {
                    try? FileManager.default.removeItem(at: f)
                }
            }
        }
    }

    // MARK: - Contacts & Social Graph (Offline-First)

    public func loadCachedContacts(viewerUserId: String) async -> [TelefamContactSummaryDto] {
        readCachedContacts(viewerUserId: viewerUserId)
    }

    public func fetchContactsDirectory(
        viewerUserId: String,
        tab: String,
        targetUserId: String?,
        query: String,
        cursor: String?,
        limit: Int
    ) async -> Result<TelefamContactsDirectoryResponseDto, TelefamApiFailure> {
        let cleanTab = tab.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.listContactsDirectory(
                    TelefamContactsDirectoryRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash,
                        tab: cleanTab,
                        targetUserId: targetUserId,
                        query: query,
                        cursor: cursor,
                        limit: limit
                    )
                )
            }
            if case .success(let resp) = res {
                if cursor == nil && targetUserId == nil && query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && cleanTab == "ALL" {
                    saveCachedContacts(viewerUserId: viewerUserId, contacts: resp.items)
                } else {
                    for item in resp.items {
                        upsertCachedContact(viewerUserId: viewerUserId, contact: item)
                    }
                }
                return .success(resp)
            }
            if case .failure(let err) = res, case .genericError = err {
                let offlineItems = filterOfflineContacts(viewerUserId: viewerUserId, tab: cleanTab, query: query)
                if !offlineItems.isEmpty {
                    return .success(TelefamContactsDirectoryResponseDto(
                        items: offlineItems,
                        nextCursor: nil,
                        hasMore: false,
                        totalCount: offlineItems.count
                    ))
                }
                return .failure(err)
            }
        }

        let offlineItems = filterOfflineContacts(viewerUserId: viewerUserId, tab: cleanTab, query: query)
        if !offlineItems.isEmpty || (targetUserId == nil && !readCachedContacts(viewerUserId: viewerUserId).isEmpty) {
            return .success(TelefamContactsDirectoryResponseDto(
                items: offlineItems,
                nextCursor: nil,
                hasMore: false,
                totalCount: offlineItems.count
            ))
        }
        return .failure(.noInternet(message: TelefamErrorMapper.noInternetMessage))
    }

    public func fetchUserProfile(
        viewerUserId: String,
        targetUserId: String
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure> {
        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.fetchContactProfile(
                    TelefamViewUserProfileRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash,
                        targetUserId: targetUserId
                    )
                )
            }
            if case .success(let summary) = res {
                upsertCachedContact(viewerUserId: viewerUserId, contact: summary)
                return .success(summary)
            }
            if let cached = readCachedContacts(viewerUserId: viewerUserId).first(where: { $0.userId == targetUserId }) {
                return .success(cached)
            }
            return res
        }
        if let cached = readCachedContacts(viewerUserId: viewerUserId).first(where: { $0.userId == targetUserId }) {
            return .success(cached)
        }
        return .failure(.noInternet(message: TelefamErrorMapper.noInternetMessage))
    }

    public func toggleFollowOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        follow: Bool
    ) async -> Result<TelefamFollowActionResponseDto, TelefamApiFailure> {
        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.mutateFollow(
                    TelefamFollowActionRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash,
                        targetUserId: targetUserId,
                        follow: follow
                    )
                )
            }
            switch res {
            case .success(let resp):
                upsertCachedContact(viewerUserId: viewerUserId, contact: resp.targetProfile)
                saveEncryptedProfile(resp.ownerProfile)
                return .success(resp)
            case .failure(let err):
                if case .noInternet = err {
                    break
                } else {
                    return .failure(err)
                }
            }
        }

        // Offline optimistic update + encrypted queue
        let existingTarget = readCachedContacts(viewerUserId: viewerUserId).first(where: { $0.userId == targetUserId })
            ?? TelefamContactSummaryDto(userId: targetUserId, displayName: "Telefam User", username: "telefam")
        let wasFollowing = existingTarget.relation.followingByViewer
        var updatedTarget = existingTarget
        updatedTarget.relation.followingByViewer = follow
        updatedTarget.relation.isFriends = follow && existingTarget.relation.followedByTarget
        if follow && !wasFollowing {
            updatedTarget.followersCount += 1
        } else if !follow && wasFollowing {
            updatedTarget.followersCount = max(0, updatedTarget.followersCount - 1)
        }
        upsertCachedContact(viewerUserId: viewerUserId, contact: updatedTarget)

        var owner = await loadCachedProfile(userId: viewerUserId)
            ?? TelefamUserProfileDto(userId: viewerUserId, displayName: "Telefam User", username: "telefam")
        let nextFollowing: Int
        if follow && !wasFollowing {
            nextFollowing = owner.followingCount + 1
        } else if !follow && wasFollowing {
            nextFollowing = max(0, owner.followingCount - 1)
        } else {
            nextFollowing = owner.followingCount
        }
        owner = TelefamUserProfileDto(
            userId: owner.userId,
            displayName: owner.displayName,
            username: owner.username,
            bio: owner.bio,
            gender: owner.gender,
            countryIso: owner.countryIso,
            verifiedPhoneCountryIso: owner.verifiedPhoneCountryIso,
            phoneVerified: owner.phoneVerified,
            countryTrustLevel: owner.countryTrustLevel,
            avatarMediaId: owner.avatarMediaId,
            backgroundMediaIds: owner.backgroundMediaIds,
            followersCount: owner.followersCount,
            followingCount: nextFollowing,
            subscribersCount: owner.subscribersCount,
            profileVersion: owner.profileVersion,
            updatedAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000)
        )
        saveEncryptedProfile(owner)

        if let data = try? encoder.encode(TelefamPendingFollowPayloadDto(targetUserId: targetUserId, follow: follow)) {
            appendPendingOp(TelefamPendingOpRecord(
                opId: "follow_\(targetUserId)",
                userId: viewerUserId,
                kind: .followUser,
                payloadData: data,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        return .success(TelefamFollowActionResponseDto(targetProfile: updatedTarget, ownerProfile: owner))
    }

    public func setNicknameOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        nickname: String
    ) async -> Result<TelefamContactSummaryDto, TelefamApiFailure> {
        let cleanNickname = TelefamClientProfileSanitizer.sanitizeNickname(nickname)
        if TelefamNetworkMonitor.shared.isConnected,
           let activeSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let req = TelefamSetNicknameRequestDto(
                sessionToken: activeSession.sessionToken,
                deviceFingerprintHash: fpHash,
                targetUserId: targetUserId,
                nickname: cleanNickname
            )
            let res = await authApi.setContactNickname(req)
            if case .success(let updated) = res {
                upsertCachedContact(viewerUserId: viewerUserId, contact: updated)
                return .success(updated)
            }
        }

        var updated = readCachedContacts(viewerUserId: viewerUserId).first(where: { $0.userId == targetUserId })
            ?? TelefamContactSummaryDto(userId: targetUserId, displayName: "Telefam User", username: "telefam")
        updated.relation.nickname = cleanNickname.isEmpty ? nil : cleanNickname
        upsertCachedContact(viewerUserId: viewerUserId, contact: updated)

        if let data = try? encoder.encode(TelefamPendingNicknamePayloadDto(targetUserId: targetUserId, nickname: cleanNickname)) {
            appendPendingOp(TelefamPendingOpRecord(
                opId: "nick_\(targetUserId)",
                userId: viewerUserId,
                kind: .setNickname,
                payloadData: data,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        return .success(updated)
    }

    public func setBlockOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        block: Bool
    ) async -> Result<TelefamBlockUserResponseDto, TelefamApiFailure> {
        if TelefamNetworkMonitor.shared.isConnected,
           let activeSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let req = TelefamBlockUserRequestDto(
                sessionToken: activeSession.sessionToken,
                deviceFingerprintHash: fpHash,
                targetUserId: targetUserId,
                block: block
            )
            let res = await authApi.setUserBlockState(req)
            if case .success(let resp) = res {
                if block {
                    removeCachedContact(viewerUserId: viewerUserId, targetUserId: targetUserId)
                } else {
                    upsertCachedContact(viewerUserId: viewerUserId, contact: resp.targetProfile)
                }
                saveEncryptedProfile(resp.ownerProfile)
                return .success(resp)
            }
        }

        var updatedTarget = readCachedContacts(viewerUserId: viewerUserId).first(where: { $0.userId == targetUserId })
            ?? TelefamContactSummaryDto(userId: targetUserId, displayName: "Telefam User", username: "telefam")
        updatedTarget.relation.isBlockedByViewer = block
        if block {
            updatedTarget.relation.followingByViewer = false
            updatedTarget.relation.isFriends = false
            removeCachedContact(viewerUserId: viewerUserId, targetUserId: targetUserId)
        } else {
            upsertCachedContact(viewerUserId: viewerUserId, contact: updatedTarget)
        }

        let owner = await loadCachedProfile(userId: viewerUserId)
            ?? TelefamUserProfileDto(userId: viewerUserId, displayName: "Telefam User", username: "telefam")
        if let data = try? encoder.encode(TelefamPendingBlockPayloadDto(targetUserId: targetUserId, block: block)) {
            appendPendingOp(TelefamPendingOpRecord(
                opId: "block_\(targetUserId)",
                userId: viewerUserId,
                kind: .blockUser,
                payloadData: data,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        return .success(TelefamBlockUserResponseDto(targetProfile: updatedTarget, ownerProfile: owner))
    }

    public func submitReportOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        reasonCode: String,
        details: String
    ) async -> Result<TelefamReportUserResponseDto, TelefamApiFailure> {
        let cleanReason = TelefamClientProfileSanitizer.sanitizeReportReason(reasonCode)
        let cleanDetails = TelefamClientProfileSanitizer.sanitizeReportDetails(details)
        if TelefamNetworkMonitor.shared.isConnected,
           let activeSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let req = TelefamReportUserRequestDto(
                sessionToken: activeSession.sessionToken,
                deviceFingerprintHash: fpHash,
                targetUserId: targetUserId,
                reasonCode: cleanReason,
                details: cleanDetails
            )
            let res = await authApi.submitUserReport(req)
            if case .success(let resp) = res {
                return .success(resp)
            }
        }

        if let data = try? encoder.encode(TelefamPendingReportPayloadDto(
            targetUserId: targetUserId,
            reasonCode: cleanReason,
            details: cleanDetails
        )) {
            appendPendingOp(TelefamPendingOpRecord(
                opId: "rep_\(UUID().uuidString)",
                userId: viewerUserId,
                kind: .reportUser,
                payloadData: data,
                createdAtMs: Int64(Date().timeIntervalSince1970 * 1000),
                attemptCount: 0
            ))
        }
        return .success(TelefamReportUserResponseDto(
            reportId: "local_rep_\(UUID().uuidString.prefix(8).lowercased())",
            status: "QUEUED_OFFLINE",
            submittedAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000)
        ))
    }

    private func filterOfflineContacts(viewerUserId: String, tab: String, query: String) -> [TelefamContactSummaryDto] {
        let all = readCachedContacts(viewerUserId: viewerUserId).filter { !$0.relation.isBlockedByViewer }
        let byTab: [TelefamContactSummaryDto]
        switch tab {
        case "SUGGESTIONS":
            byTab = all.filter { !$0.relation.followingByViewer }
        case "FOLLOWERS":
            byTab = all.filter { $0.relation.followedByTarget }
        case "FOLLOWING":
            byTab = all.filter { $0.relation.followingByViewer }
        default:
            byTab = all
        }
        return byTab.filter {
            TelefamClientProfileSanitizer.matchesContactQuery(
                displayName: $0.displayName,
                username: $0.username,
                nickname: $0.relation.nickname,
                countryIso: $0.countryIso,
                rawQuery: query
            )
        }
    }

    private func contactsFileUrl(viewerUserId: String) -> URL? {
        guard let key = sanitizeFileKey(viewerUserId) else { return nil }
        return baseDir.appendingPathComponent("contacts_\(key).enc")
    }

    private func readCachedContacts(viewerUserId: String) -> [TelefamContactSummaryDto] {
        guard let url = contactsFileUrl(viewerUserId: viewerUserId),
              let data = readDecryptedFile(at: url),
              let list = try? decoder.decode([TelefamContactSummaryDto].self, from: data) else {
            return []
        }
        return list
    }

    private func saveCachedContacts(viewerUserId: String, contacts: [TelefamContactSummaryDto]) {
        guard let url = contactsFileUrl(viewerUserId: viewerUserId),
              let data = try? encoder.encode(contacts) else { return }
        writeEncryptedFile(data, to: url)
    }

    private func upsertCachedContact(viewerUserId: String, contact: TelefamContactSummaryDto) {
        var list = readCachedContacts(viewerUserId: viewerUserId)
        if let idx = list.firstIndex(where: { $0.userId == contact.userId }) {
            list[idx] = contact
        } else {
            list.insert(contact, at: 0)
        }
        saveCachedContacts(viewerUserId: viewerUserId, contacts: list)
    }

    private func removeCachedContact(viewerUserId: String, targetUserId: String) {
        let list = readCachedContacts(viewerUserId: viewerUserId).filter { $0.userId != targetUserId }
        saveCachedContacts(viewerUserId: viewerUserId, contacts: list)
    }

    // MARK: - Privacy & Appearance Settings (Offline-First + Silent Background Sync)

    public func loadCachedSettings(userId: String) async -> TelefamCachedSettingsBundleDto {
        readCachedSettingsBundle(userId: userId)
    }

    public func refreshSettings(userId: String) async -> TelefamCachedSettingsBundleDto {
        var current = readCachedSettingsBundle(userId: userId)
        guard TelefamNetworkMonitor.shared.isConnected,
              let initialSession = await ensureValidAccessToken() else {
            return current
        }
        let pending = loadPendingOps().filter { $0.userId == userId }
        let hasPendingPrivacy = pending.contains { $0.kind == .updatePrivacy }
        let hasPendingAppearance = pending.contains { $0.kind == .updateAppearance }
        let hasPendingNotifications = pending.contains { $0.kind == .updateNotifications }
        let hasPendingContentPrefs = pending.contains { $0.kind == .updateContentPrefs }
        let hasPendingPolicies = pending.contains { $0.kind == .agreePolicies }
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        var activeSession = initialSession

        var changed = false
        if !hasPendingPrivacy {
            let (nextSess, privRes) = await withAuthRetry(initialSession: activeSession) { sess in
                await authApi.fetchPrivacySettings(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            activeSession = nextSess
            if case .success(let remotePriv) = privRes {
                current.privacy = TelefamClientProfileSanitizer.sanitizePrivacySettings(remotePriv)
                changed = true
            }
        }
        if !hasPendingAppearance {
            let (nextSess, appRes) = await withAuthRetry(initialSession: activeSession) { sess in
                await authApi.fetchAppearanceSettings(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            activeSession = nextSess
            if case .success(let remoteApp) = appRes {
                current.appearance = TelefamAppearanceSettingsDto(
                    themeId: TelefamClientProfileSanitizer.sanitizeThemeId(remoteApp.themeId),
                    bubbleColorId: TelefamClientProfileSanitizer.sanitizeBubbleColorId(remoteApp.bubbleColorId),
                    appearanceVersion: remoteApp.appearanceVersion,
                    updatedAtEpochMs: remoteApp.updatedAtEpochMs
                )
                changed = true
            }
        }
        if !hasPendingNotifications {
            let (nextSess, notifRes) = await withAuthRetry(initialSession: activeSession) { sess in
                await authApi.fetchNotificationSettings(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            activeSession = nextSess
            if case .success(let remoteNotif) = notifRes {
                current.notifications = remoteNotif
                changed = true
            }
        }
        if !hasPendingContentPrefs {
            let (nextSess, cprefRes) = await withAuthRetry(initialSession: activeSession) { sess in
                await authApi.fetchContentPreferences(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            activeSession = nextSess
            if case .success(let remoteCprefs) = cprefRes {
                current.contentPreferences = TelefamContentPreferencesDto(
                    suggestedContent: remoteCprefs.suggestedContent,
                    preferredLanguage: TelefamClientProfileSanitizer.sanitizePreferredLanguage(remoteCprefs.preferredLanguage),
                    videoQuality: TelefamClientProfileSanitizer.sanitizeVideoQuality(remoteCprefs.videoQuality),
                    autoplayMedia: remoteCprefs.autoplayMedia,
                    dataSaver: remoteCprefs.dataSaver,
                    prefsVersion: remoteCprefs.prefsVersion,
                    updatedAtEpochMs: remoteCprefs.updatedAtEpochMs
                )
                changed = true
            }
        }
        if !hasPendingPolicies {
            let (_, polRes) = await withAuthRetry(initialSession: activeSession) { sess in
                await authApi.fetchPolicyStatus(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            if case .success(let remotePol) = polRes {
                current.policyStatus = remotePol
                changed = true
            }
        }
        if changed {
            saveCachedSettingsBundle(userId: userId, bundle: current)
        }
        return current
    }

    public func updatePrivacyOfflineFirst(
        userId: String,
        settings: TelefamPrivacySettingsDto
    ) async -> Result<TelefamPrivacySettingsDto, TelefamApiFailure> {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var sanitized = TelefamClientProfileSanitizer.sanitizePrivacySettings(settings)
        sanitized.updatedAtEpochMs = nowMs

        var bundle = readCachedSettingsBundle(userId: userId)
        let previousPrivacy = bundle.privacy
        bundle.privacy = sanitized
        saveCachedSettingsBundle(userId: userId, bundle: bundle)

        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.updatePrivacySettings(
                    TelefamUpdatePrivacyRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash,
                        whoCanScreenshot: sanitized.whoCanScreenshot,
                        onlineIndicators: sanitized.onlineIndicators,
                        typingIndicators: sanitized.typingIndicators,
                        readReceipt: sanitized.readReceipt,
                        forwardMessage: sanitized.forwardMessage,
                        copyMessage: sanitized.copyMessage,
                        saveMedia: sanitized.saveMedia,
                        messageRequest: sanitized.messageRequest,
                        allowCalls: sanitized.allowCalls,
                        privateAccount: sanitized.privateAccount,
                        activityStatus: sanitized.activityStatus,
                        whoCanSeeVideos: sanitized.whoCanSeeVideos,
                        whoCanSeeLikes: sanitized.whoCanSeeLikes,
                        whoCanComment: sanitized.whoCanComment,
                        whoCanSeeFollowing: sanitized.whoCanSeeFollowing,
                        whoCanMention: sanitized.whoCanMention
                    )
                )
            }
            switch res {
            case .success(let remote):
                let cleanRemote = TelefamClientProfileSanitizer.sanitizePrivacySettings(remote)
                var freshBundle = readCachedSettingsBundle(userId: userId)
                freshBundle.privacy = cleanRemote
                saveCachedSettingsBundle(userId: userId, bundle: freshBundle)
                let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updatePrivacy) }
                savePendingOps(filtered)
                return .success(cleanRemote)

            case .failure(let err):
                if case .serverCode(let code, let msg) = err, code == "PHONE_VERIFICATION_REQUIRED" {
                    var reverted = readCachedSettingsBundle(userId: userId)
                    reverted.privacy = previousPrivacy
                    saveCachedSettingsBundle(userId: userId, bundle: reverted)
                    let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updatePrivacy) }
                    savePendingOps(filtered)
                    return .failure(.serverCode(code: code, message: msg))
                }
            }
        }

        if let data = try? encoder.encode(sanitized) {
            let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updatePrivacy) }
            savePendingOps(filtered)
            appendPendingOp(TelefamPendingOpRecord(
                opId: "privacy_\(userId)",
                userId: userId,
                kind: .updatePrivacy,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        return .success(readCachedSettingsBundle(userId: userId).privacy)
    }

    public func updateAppearanceOfflineFirst(
        userId: String,
        themeId: String,
        bubbleColorId: String
    ) async -> TelefamAppearanceSettingsDto {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let cleanTheme = TelefamClientProfileSanitizer.sanitizeThemeId(themeId)
        let cleanBubble = TelefamClientProfileSanitizer.sanitizeBubbleColorId(bubbleColorId)
        var bundle = readCachedSettingsBundle(userId: userId)
        let updated = TelefamAppearanceSettingsDto(
            themeId: cleanTheme,
            bubbleColorId: cleanBubble,
            appearanceVersion: bundle.appearance.appearanceVersion,
            updatedAtEpochMs: nowMs
        )
        bundle.appearance = updated
        saveCachedSettingsBundle(userId: userId, bundle: bundle)

        if let data = try? encoder.encode(updated) {
            let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updateAppearance) }
            savePendingOps(filtered)
            appendPendingOp(TelefamPendingOpRecord(
                opId: "appearance_\(userId)",
                userId: userId,
                kind: .updateAppearance,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }

        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        return readCachedSettingsBundle(userId: userId).appearance
    }

    public func updateNotificationsOfflineFirst(
        userId: String,
        settings: TelefamNotificationSettingsDto
    ) async -> TelefamNotificationSettingsDto {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var updated = settings
        updated.updatedAtEpochMs = nowMs
        var bundle = readCachedSettingsBundle(userId: userId)
        bundle.notifications = updated
        saveCachedSettingsBundle(userId: userId, bundle: bundle)

        if let data = try? encoder.encode(updated) {
            let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updateNotifications) }
            savePendingOps(filtered)
            appendPendingOp(TelefamPendingOpRecord(
                opId: "notifs_\(userId)",
                userId: userId,
                kind: .updateNotifications,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        return readCachedSettingsBundle(userId: userId).notifications
    }

    public func updateContentPrefsOfflineFirst(
        userId: String,
        prefs: TelefamContentPreferencesDto
    ) async -> TelefamContentPreferencesDto {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        var sanitized = prefs
        sanitized.preferredLanguage = TelefamClientProfileSanitizer.sanitizePreferredLanguage(prefs.preferredLanguage)
        sanitized.videoQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(prefs.videoQuality)
        sanitized.updatedAtEpochMs = nowMs

        var bundle = readCachedSettingsBundle(userId: userId)
        bundle.contentPreferences = sanitized
        saveCachedSettingsBundle(userId: userId, bundle: bundle)

        if let data = try? encoder.encode(sanitized) {
            let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .updateContentPrefs) }
            savePendingOps(filtered)
            appendPendingOp(TelefamPendingOpRecord(
                opId: "cprefs_\(userId)",
                userId: userId,
                kind: .updateContentPrefs,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        return readCachedSettingsBundle(userId: userId).contentPreferences
    }

    public func agreePoliciesOfflineFirst(
        userId: String,
        tosVersion: String,
        privacyVersion: String,
        guidelinesVersion: String
    ) async -> TelefamPolicyStatusDto {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let optimistic = TelefamPolicyStatusDto(
            tosVersion: tosVersion,
            privacyVersion: privacyVersion,
            guidelinesVersion: guidelinesVersion,
            agreed: true,
            agreedAtEpochMs: nowMs
        )
        var bundle = readCachedSettingsBundle(userId: userId)
        bundle.policyStatus = optimistic
        saveCachedSettingsBundle(userId: userId, bundle: bundle)

        if let data = try? encoder.encode(optimistic) {
            let filtered = loadPendingOps().filter { !($0.userId == userId && $0.kind == .agreePolicies) }
            savePendingOps(filtered)
            appendPendingOp(TelefamPendingOpRecord(
                opId: "policy_\(userId)",
                userId: userId,
                kind: .agreePolicies,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        if TelefamNetworkMonitor.shared.isConnected {
            _ = await syncPendingOperations()
        }
        return readCachedSettingsBundle(userId: userId).policyStatus
    }

    public func loadCachedProblemTickets(userId: String) async -> [TelefamProblemTicketDto] {
        readCachedTickets(userId: userId)
    }

    public func submitProblemTicketOfflineFirst(
        userId: String,
        category: String,
        subject: String,
        description: String
    ) async -> TelefamProblemTicketDto {
        let cleanCat = TelefamClientProfileSanitizer.sanitizeTicketCategory(category)
        let cleanSub = TelefamClientProfileSanitizer.sanitizeTicketSubject(subject)
        let cleanDesc = TelefamClientProfileSanitizer.sanitizeTicketDescription(description)
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)

        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.submitProblemTicket(
                    TelefamSubmitProblemTicketRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash,
                        category: cleanCat,
                        subject: cleanSub,
                        description: cleanDesc
                    )
                )
            }
            if case .success(let remote) = res {
                var list = readCachedTickets(userId: userId).filter { $0.ticketId != remote.ticketId }
                list.insert(remote, at: 0)
                saveCachedTickets(userId: userId, tickets: list)
                return remote
            }
        }

        let localId = "local_tkt_\(UUID().uuidString.prefix(12).lowercased())"
        let localTicket = TelefamProblemTicketDto(
            ticketId: localId,
            category: cleanCat,
            subject: cleanSub,
            description: cleanDesc,
            status: "PENDING_SYNC",
            createdAtEpochMs: nowMs,
            updatedAtEpochMs: nowMs
        )
        var list = readCachedTickets(userId: userId)
        list.insert(localTicket, at: 0)
        saveCachedTickets(userId: userId, tickets: list)

        if let data = try? encoder.encode(TelefamPendingTicketPayloadDto(
            localTicketId: localId,
            category: cleanCat,
            subject: cleanSub,
            description: cleanDesc
        )) {
            appendPendingOp(TelefamPendingOpRecord(
                opId: "tkt_\(localId)",
                userId: userId,
                kind: .submitTicket,
                payloadData: data,
                createdAtMs: nowMs,
                attemptCount: 0
            ))
        }
        return localTicket
    }

    public func refreshProblemTickets(userId: String) async -> [TelefamProblemTicketDto] {
        _ = await syncPendingOperations()
        guard TelefamNetworkMonitor.shared.isConnected,
              let initialSession = await ensureValidAccessToken() else {
            return readCachedTickets(userId: userId)
        }
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
            await authApi.listProblemTickets(
                TelefamGetSettingsRequestDto(
                    sessionToken: sess.sessionToken,
                    deviceFingerprintHash: fpHash
                )
            )
        }
        if case .success(let resp) = res {
            let pendingLocal = readCachedTickets(userId: userId).filter { $0.status == "PENDING_SYNC" }
            let remoteIds = Set(resp.items.map(\.ticketId))
            let combined = (pendingLocal.filter { !remoteIds.contains($0.ticketId) } + resp.items)
                .sorted { $0.createdAtEpochMs > $1.createdAtEpochMs }
            saveCachedTickets(userId: userId, tickets: combined)
            return combined
        }
        return readCachedTickets(userId: userId)
    }

    public func fetchBlockedUsersOfflineFirst(userId: String) async -> [TelefamContactSummaryDto] {
        if TelefamNetworkMonitor.shared.isConnected,
           let initialSession = await ensureValidAccessToken() {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let (_, res) = await withAuthRetry(initialSession: initialSession) { sess in
                await authApi.listBlockedUsers(
                    TelefamGetSettingsRequestDto(
                        sessionToken: sess.sessionToken,
                        deviceFingerprintHash: fpHash
                    )
                )
            }
            if case .success(let resp) = res {
                return resp.items
            }
        }
        return readCachedContacts(viewerUserId: userId).filter { $0.relation.isBlockedByViewer }
    }

    private func ticketsFileUrl(userId: String) -> URL? {
        guard let key = sanitizeFileKey(userId) else { return nil }
        return baseDir.appendingPathComponent("tickets_\(key).enc")
    }

    private func readCachedTickets(userId: String) -> [TelefamProblemTicketDto] {
        guard let url = ticketsFileUrl(userId: userId),
              let data = readDecryptedFile(at: url),
              let list = try? decoder.decode([TelefamProblemTicketDto].self, from: data) else {
            return []
        }
        return list.sorted { $0.createdAtEpochMs > $1.createdAtEpochMs }
    }

    private func saveCachedTickets(userId: String, tickets: [TelefamProblemTicketDto]) {
        guard let url = ticketsFileUrl(userId: userId),
              let data = try? encoder.encode(tickets) else { return }
        writeEncryptedFile(data, to: url)
    }

    private func settingsFileUrl(userId: String) -> URL? {
        guard let key = sanitizeFileKey(userId) else { return nil }
        return baseDir.appendingPathComponent("settings_\(key).enc")
    }

    private func readCachedSettingsBundle(userId: String) -> TelefamCachedSettingsBundleDto {
        guard let url = settingsFileUrl(userId: userId),
              let data = readDecryptedFile(at: url),
              let bundle = try? decoder.decode(TelefamCachedSettingsBundleDto.self, from: data) else {
            return TelefamCachedSettingsBundleDto()
        }
        return TelefamCachedSettingsBundleDto(
            privacy: TelefamClientProfileSanitizer.sanitizePrivacySettings(bundle.privacy),
            appearance: TelefamAppearanceSettingsDto(
                themeId: TelefamClientProfileSanitizer.sanitizeThemeId(bundle.appearance.themeId),
                bubbleColorId: TelefamClientProfileSanitizer.sanitizeBubbleColorId(bundle.appearance.bubbleColorId),
                appearanceVersion: bundle.appearance.appearanceVersion,
                updatedAtEpochMs: bundle.appearance.updatedAtEpochMs
            ),
            notifications: bundle.notifications,
            contentPreferences: TelefamContentPreferencesDto(
                suggestedContent: bundle.contentPreferences.suggestedContent,
                preferredLanguage: TelefamClientProfileSanitizer.sanitizePreferredLanguage(bundle.contentPreferences.preferredLanguage),
                videoQuality: TelefamClientProfileSanitizer.sanitizeVideoQuality(bundle.contentPreferences.videoQuality),
                autoplayMedia: bundle.contentPreferences.autoplayMedia,
                dataSaver: bundle.contentPreferences.dataSaver,
                prefsVersion: bundle.contentPreferences.prefsVersion,
                updatedAtEpochMs: bundle.contentPreferences.updatedAtEpochMs
            ),
            policyStatus: bundle.policyStatus
        )
    }

    private func saveCachedSettingsBundle(userId: String, bundle: TelefamCachedSettingsBundleDto) {
        guard let url = settingsFileUrl(userId: userId),
              let data = try? encoder.encode(bundle) else { return }
        writeEncryptedFile(data, to: url)
    }

    private func prefetchRemoteMediaIfMissing(sessionToken: String, fpHash: String, profile: TelefamUserProfileDto) async {
        var ids = profile.backgroundMediaIds
        if let av = profile.avatarMediaId { ids.insert(av, at: 0) }
        for id in Set(ids) where !id.hasPrefix("local_") {
            let fileUrl = mediaDir.appendingPathComponent("\(id).enc")
            guard !FileManager.default.fileExists(atPath: fileUrl.path) else { continue }
            let res = await authApi.downloadSanitizedMedia(sessionToken: sessionToken, deviceFpHash: fpHash, mediaId: id)
            if case .success(let dl) = res,
               let decoded = Data(base64Encoded: dl.bytesB64) {
                writeEncryptedMedia(key: id, bytes: decoded)
            }
        }
    }

    private func withAuthRetry<T>(
        initialSession: TelefamAuthSessionResponseDto,
        execute: (TelefamAuthSessionResponseDto) async -> Result<T, TelefamApiFailure>
    ) async -> (session: TelefamAuthSessionResponseDto, result: Result<T, TelefamApiFailure>) {
        let first = await execute(initialSession)
        if case .failure(.unauthorized) = first,
           let refreshed = await forceRefreshSession(failedAccessToken: initialSession.sessionToken) {
            let second = await execute(refreshed)
            return (refreshed, second)
        }
        return (initialSession, first)
    }

    private func ensureValidAccessToken() async -> TelefamAuthSessionResponseDto? {
        let outcome = await TelefamSessionRefreshCoordinator.shared.ensureValidAccessToken(
            sessionStorage: sessionStorage,
            authApi: authApi
        )
        if case .valid(let active) = outcome {
            return active
        }
        return nil
    }

    private func forceRefreshSession(failedAccessToken: String? = nil) async -> TelefamAuthSessionResponseDto? {
        let outcome = await TelefamSessionRefreshCoordinator.shared.forceRefreshSession(
            sessionStorage: sessionStorage,
            authApi: authApi,
            failedAccessToken: failedAccessToken
        )
        if case .valid(let active) = outcome {
            return active
        }
        return nil
    }

    // MARK: - Encrypted Storage Helpers (Keychain AES-256-GCM + .completeFileProtection)

    private func getOrCreateMasterKey() -> SymmetricKey {
        if let cachedMasterKey { return cachedMasterKey }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        if SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
           let raw = item as? Data,
           raw.count == 32 {
            let key = SymmetricKey(data: raw)
            cachedMasterKey = key
            return key
        }
        let fresh = SymmetricKey(size: .bits256)
        let raw = fresh.withUnsafeBytes { Data($0) }
        var addQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecValueData as String: raw,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        let status = SecItemAdd(addQuery as CFDictionary, nil)
        if status == errSecDuplicateItem {
            _ = SecItemDelete(addQuery as CFDictionary)
            addQuery[kSecValueData as String] = raw
            _ = SecItemAdd(addQuery as CFDictionary, nil)
        }
        cachedMasterKey = fresh
        return fresh
    }

    private func writeEncryptedFile(_ data: Data, to url: URL) {
        let key = getOrCreateMasterKey()
        guard let sealed = try? AES.GCM.seal(data, using: key),
              let combined = sealed.combined else { return }
        try? combined.write(to: url, options: [.atomic, .completeFileProtection])
    }

    private func readDecryptedFile(at url: URL) -> Data? {
        guard let combined = try? Data(contentsOf: url),
              let box = try? AES.GCM.SealedBox(combined: combined) else {
            return nil
        }
        let key = getOrCreateMasterKey()
        return try? AES.GCM.open(box, using: key)
    }

    private func saveEncryptedProfile(_ profile: TelefamUserProfileDto) {
        guard let key = sanitizeFileKey(profile.userId),
              let data = try? encoder.encode(profile) else { return }
        let fileUrl = baseDir.appendingPathComponent("profile_\(key).enc")
        writeEncryptedFile(data, to: fileUrl)
    }

    private func pendingOpsFileUrl() -> URL {
        baseDir.appendingPathComponent("pending_ops.enc")
    }

    private func loadPendingOps() -> [TelefamPendingOpRecord] {
        guard let data = readDecryptedFile(at: pendingOpsFileUrl()),
              let ops = try? decoder.decode([TelefamPendingOpRecord].self, from: data) else {
            return []
        }
        return ops
    }

    private func savePendingOps(_ ops: [TelefamPendingOpRecord]) {
        guard let data = try? encoder.encode(ops) else { return }
        writeEncryptedFile(data, to: pendingOpsFileUrl())
    }

    private func appendPendingOp(_ op: TelefamPendingOpRecord) {
        var ops = loadPendingOps()
        ops.append(op)
        savePendingOps(ops)
    }

    private func removePendingOp(opId: String) {
        let filtered = loadPendingOps().filter { $0.opId != opId }
        savePendingOps(filtered)
    }

    private func writeEncryptedMedia(key: String, bytes: Data) {
        guard let safe = sanitizeFileKey(key) else { return }
        writeEncryptedFile(bytes, to: mediaDir.appendingPathComponent("\(safe).enc"))
    }

    private func readEncryptedMedia(key: String) -> Data? {
        guard let safe = sanitizeFileKey(key) else { return nil }
        return readDecryptedFile(at: mediaDir.appendingPathComponent("\(safe).enc"))
    }

    private func renameMediaKey(from oldKey: String, to newKey: String) {
        guard let safeOld = sanitizeFileKey(oldKey),
              let safeNew = sanitizeFileKey(newKey) else { return }
        let src = mediaDir.appendingPathComponent("\(safeOld).enc")
        let dst = mediaDir.appendingPathComponent("\(safeNew).enc")
        if FileManager.default.fileExists(atPath: src.path) {
            try? FileManager.default.removeItem(at: dst)
            try? FileManager.default.moveItem(at: src, to: dst)
        }
    }

    private func deleteMediaFile(_ key: String) {
        guard let safe = sanitizeFileKey(key) else { return }
        try? FileManager.default.removeItem(at: mediaDir.appendingPathComponent("\(safe).enc"))
    }

    private func sanitizeFileKey(_ raw: String) -> String? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 3, trimmed.count <= 96,
              trimmed.range(of: "^[a-zA-Z0-9._-]+$", options: .regularExpression) != nil else {
            return nil
        }
        return trimmed
    }
}
