import Combine
import Foundation

public enum TelefamAuthStep: Sendable, Equatable {
    case phoneEntry
    case otpEntry
    case authenticated
}

public enum TelefamHomeTab: String, Sendable, Equatable, CaseIterable {
    case chats
    case contacts
    case post
    case feeds
    case profile
}

public enum TelefamContactsTab: String, Sendable, Equatable, CaseIterable {
    case all = "ALL"
    case suggestions = "SUGGESTIONS"
    case followers = "FOLLOWERS"
    case following = "FOLLOWING"
}

public enum TelefamConnectionsListType: String, Sendable, Equatable, Identifiable {
    case followers = "FOLLOWERS"
    case following = "FOLLOWING"
    case subscribers = "SUBSCRIBERS"

    public var id: String { rawValue }
}

public enum TelefamHomeOverlay: String, Sendable, Equatable {
    case none
    case privacySettings
    case themesAndBubbles
    case individualChat
    case chatMediaHistory
    case chatVerifyEncryption
    case settingsHome
    case settingsAddAccount
    case settingsDeleteAccount
    case settingsAccountPrivacy
    case settingsInteractionPrivacy
    case settingsShareProfile
    case settingsNotifications
    case settingsContentPrefs
    case settingsBlockedAccounts
    case settingsReportProblem
    case settingsSafetyCenter
    case settingsHelpSupport
    case settingsTermsPolicies
    case settingsAbout
}

@MainActor
public final class TelefamAuthViewModel: ObservableObject {
    @Published public var isInitializing: Bool = true
    @Published public var step: TelefamAuthStep = .phoneEntry
    @Published public var themeMode: TelefamThemeMode = .system
    @Published public var activeHomeTab: TelefamHomeTab = .chats
    @Published public var selectedCountry: TelefamCountry
    @Published public var suggestedCountry: TelefamCountry?
    @Published public var phoneInput: String = ""
    @Published public var formattedDisplayPhone: String = ""
    @Published public var activePhoneE164: String = ""
    @Published public var otpCode: String = ""
    @Published public var challengeId: String = ""
    @Published public var sendAttemptCount: Int = 0
    @Published public var cooldownRemainingSeconds: Int64 = 0
    @Published public var currentTierSeconds: Int64 = 60
    @Published public var isLoading: Bool = false
    @Published public var errorMessage: String?
    @Published public var session: TelefamAuthSessionResponseDto?

    @Published public var profile: TelefamUserProfileDto?
    @Published public var isProfileRefreshing: Bool = false
    @Published public var isProfileSaving: Bool = false
    @Published public var profileMessage: String?
    @Published public var avatarData: Data?
    @Published public var backgroundDataByKey: [String: Data] = [:]

    @Published public var contactsTab: TelefamContactsTab = .all
    @Published public var contactsSearchQuery: String = ""
    @Published public var contactsItems: [TelefamContactSummaryDto] = []
    @Published public var isContactsInitialLoading: Bool = false
    @Published public var isContactsRefreshing: Bool = false
    @Published public var isContactsLoadingMore: Bool = false
    @Published public var hasMoreContacts: Bool = false
    @Published public var contactsNextCursor: String? = nil

    @Published public var selectedUserProfile: TelefamContactSummaryDto? = nil
    @Published public var isUserProfileRefreshing: Bool = false
    @Published public var connectionsSheetType: TelefamConnectionsListType? = nil
    @Published public var connectionsTargetUserId: String? = nil
    @Published public var connectionsItems: [TelefamContactSummaryDto] = []
    @Published public var isConnectionsLoading: Bool = false
    @Published public var isConnectionsLoadingMore: Bool = false
    @Published public var hasMoreConnections: Bool = false
    @Published public var connectionsNextCursor: String? = nil
    @Published public var contactMediaDataById: [String: Data] = [:]

    @Published public var activeHomeOverlay: TelefamHomeOverlay = .none
    @Published public var privacySettings: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto()
    @Published public var appearanceSettings: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto()
    @Published public var notificationSettings: TelefamNotificationSettingsDto = TelefamNotificationSettingsDto()
    @Published public var contentPreferences: TelefamContentPreferencesDto = TelefamContentPreferencesDto()
    @Published public var policyStatus: TelefamPolicyStatusDto = TelefamPolicyStatusDto()
    @Published public var settingsSearchQuery: String = ""

    @Published public var blockedUsers: [TelefamContactSummaryDto] = []
    @Published public var isBlockedUsersLoading: Bool = false
    @Published public var problemTickets: [TelefamProblemTicketDto] = []
    @Published public var isSubmittingTicket: Bool = false
    @Published public var latestSubmittedTicket: TelefamProblemTicketDto? = nil

    @Published public var savedAccounts: [TelefamSavedAccountSummaryDto] = []
    @Published public var isAddingAccountFlow: Bool = false
    @Published public var showAddAccountLogoutPreview: Bool = false
    @Published public var switchAccountPreviewTarget: TelefamSavedAccountSummaryDto? = nil

    @Published public var pendingPrivacyAfterPhoneVerify: TelefamPrivacySettingsDto? = nil
    @Published public var showPhoneVerificationGate: Bool = false
    @Published public var phoneVerifyChallengeId: String = ""
    @Published public var phoneVerifyMaskedPhone: String = ""
    @Published public var isPhoneVerifyLoading: Bool = false
    @Published public var phoneVerifyError: String? = nil

    @Published public var isExportingData: Bool = false
    @Published public var accountDataExport: TelefamAccountDataExportDto? = nil
    @Published public var deleteOtpChallengeId: String = ""
    @Published public var deleteOtpMaskedPhone: String = ""
    @Published public var isDeleteAccountLoading: Bool = false
    @Published public var deleteAccountError: String? = nil

    @Published public var conversations: [TelefamConversationUiItem] = []
    @Published public var activeChatPeer: TelefamContactSummaryDto? = nil
    @Published public var activeChatMessages: [TelefamChatMessageItem] = []
    @Published public var activeChatMediaHistory: [TelefamChatMessageItem] = []
    @Published public var isPeerTyping: Bool = false
    @Published public var wsConnectionState: TelefamWsConnectionState = .disconnected
    @Published public var activeSafetyNumber: TelefamSafetyNumberSummary? = nil

    @Published public var stickerCategory: String = "STICKER"
    @Published public var stickerSearchQuery: String = ""
    @Published public var stickerItems: [TelefamStickerItemDto] = []
    @Published public var stickerCachedBytesById: [String: Data] = [:]
    @Published public var isStickersLoading: Bool = false
    @Published public var isStickersLoadingMore: Bool = false
    @Published public var hasMoreStickers: Bool = false

    private let authApi: TelefamAuthApi
    private let cooldownStore: TelefamCooldownStore
    private let sessionStorage: TelefamSessionStorage
    private let profileStore: TelefamProfileStoreApi
    private let appleCoordinator: TelefamAppleSignInCoordinator
    private let cryptoEngine: TelefamCryptoChatEngine
    private let chatStore: TelefamChatStore
    private let stickerStore: TelefamStickerStore
    private let wsClient: TelefamWebSocketClient

    private var stickerNextCursor: String? = nil
    private var tickerTask: Task<Void, Never>?
    private var contactsSearchTask: Task<Void, Never>?
    private var contactsLoadTask: Task<Void, Never>?
    private var stickerSearchTask: Task<Void, Never>?
    private var sessionRefreshLoopTask: Task<Void, Never>?
    private var peerTypingClearTask: Task<Void, Never>?
    private var networkObserverId: UUID?
    private var sessionObserverId: UUID?

    public init(
        authApi: TelefamAuthApi = TelefamEncryptedApiClient(),
        cooldownStore: TelefamCooldownStore = TelefamCooldownStore(),
        sessionStorage: TelefamSessionStorage = TelefamEncryptedSessionStore(),
        profileStore: TelefamProfileStoreApi? = nil,
        appleCoordinator: TelefamAppleSignInCoordinator = TelefamAppleSignInCoordinator(),
        cryptoEngine: TelefamCryptoChatEngine? = nil,
        chatStore: TelefamChatStore? = nil,
        stickerStore: TelefamStickerStore? = nil,
        wsClient: TelefamWebSocketClient? = nil
    ) {
        let detected = TelefamCountryDetector.detect()
        self.selectedCountry = detected
        self.suggestedCountry = detected
        self.authApi = authApi
        self.cooldownStore = cooldownStore
        self.sessionStorage = sessionStorage
        self.profileStore = profileStore ?? TelefamProfileStore(authApi: authApi, sessionStorage: sessionStorage)
        self.appleCoordinator = appleCoordinator
        let resolvedCrypto = cryptoEngine ?? TelefamCryptoChatEngine(authApi: authApi)
        self.cryptoEngine = resolvedCrypto
        self.chatStore = chatStore ?? TelefamChatStore(
            authApi: authApi,
            sessionStorage: sessionStorage,
            cryptoEngine: resolvedCrypto
        )
        self.stickerStore = stickerStore ?? TelefamStickerStore(authApi: authApi)
        self.wsClient = wsClient ?? TelefamWebSocketClient(authApi: authApi)

        self.networkObserverId = TelefamNetworkMonitor.shared.addObserver { [weak self] connected in
            guard connected else { return }
            Task { @MainActor [weak self] in
                self?.syncPendingOnResume()
            }
        }

        Task { [weak self] in
            guard let self else { return }
            let obsId = await TelefamSessionRefreshCoordinator.shared.addSessionUpdateObserver { [weak self] rotated in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    self.session = rotated
                    let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
                    await self.wsClient.updateCredentials(
                        sessionToken: rotated.sessionToken,
                        deviceFpHash: fpHash
                    )
                }
            }
            self.sessionObserverId = obsId

            await self.wsClient.setHandlers(
                onStateChange: { [weak self] state in
                    Task { @MainActor [weak self] in
                        self?.wsConnectionState = state
                    }
                },
                onEvent: { [weak self] event in
                    Task { @MainActor [weak self] in
                        await self?.handleIncomingWebSocketEvent(event)
                    }
                }
            )
        }

        restoreEncryptedSessionOnLaunch()
    }

    deinit {
        if let id = networkObserverId {
            TelefamNetworkMonitor.shared.removeObserver(id)
        }
        if let id = sessionObserverId {
            Task {
                await TelefamSessionRefreshCoordinator.shared.removeSessionUpdateObserver(id)
            }
        }
        tickerTask?.cancel()
        contactsSearchTask?.cancel()
        contactsLoadTask?.cancel()
        stickerSearchTask?.cancel()
        sessionRefreshLoopTask?.cancel()
        peerTypingClearTask?.cancel()
    }

    private func restoreEncryptedSessionOnLaunch() {
        Task {
            let savedTheme = await sessionStorage.loadThemeMode()
            let accounts = await sessionStorage.loadSavedAccounts()
            savedAccounts = accounts
            let cached = await sessionStorage.loadSession()
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)

            themeMode = savedTheme
            await prefetchContactMediaIds(accounts.compactMap(\.avatarMediaId))
            if let cached,
               cached.refreshExpiresAtEpochMs == 0 || nowMs < cached.refreshExpiresAtEpochMs {
                session = cached
                let seeded = await profileStore.seedInitialProfile(session: cached)
                profile = seeded
                let cachedBundle = await profileStore.loadCachedSettings(userId: cached.userId)
                privacySettings = cachedBundle.privacy
                appearanceSettings = cachedBundle.appearance
                notificationSettings = cachedBundle.notifications
                contentPreferences = cachedBundle.contentPreferences
                policyStatus = cachedBundle.policyStatus
                problemTickets = await profileStore.loadCachedProblemTickets(userId: cached.userId)
                let cachedConvs = await chatStore.loadCachedConversations(ownerUserId: cached.userId)
                conversations = cachedConvs
                step = .authenticated
                isInitializing = false
                startPeriodicSessionRefreshLoop()
                await resolveProfileMedia(seeded)
                await prefetchContactMediaIds(cachedConvs.compactMap(\.peerProfile.avatarMediaId))

                var activeSession = cached
                if !cached.refreshToken.isEmpty && nowMs + 120_000 >= cached.expiresAtEpochMs {
                    if let refreshed = await refreshSessionSilently(cached) {
                        activeSession = refreshed
                    } else if step != .authenticated {
                        return
                    }
                }

                _ = await profileStore.syncPendingOperations()
                if let synced = await profileStore.loadCachedProfile(userId: activeSession.userId) {
                    profile = synced
                    await resolveProfileMedia(synced)
                }
                let refreshedBundle = await profileStore.refreshSettings(userId: activeSession.userId)
                privacySettings = refreshedBundle.privacy
                appearanceSettings = refreshedBundle.appearance
                notificationSettings = refreshedBundle.notifications
                contentPreferences = refreshedBundle.contentPreferences
                policyStatus = refreshedBundle.policyStatus
                savedAccounts = await sessionStorage.loadSavedAccounts()

                await bootstrapChatAndRealtime(session: activeSession)
            } else {
                if cached != nil {
                    await sessionStorage.clearSession()
                    savedAccounts = await sessionStorage.loadSavedAccounts()
                }
                isInitializing = false
            }
        }
    }

    public func refreshSessionIfNeeded() {
        guard let currentSession = session, !currentSession.refreshToken.isEmpty else { return }
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        guard nowMs + 120_000 >= currentSession.expiresAtEpochMs else { return }
        Task {
            _ = await refreshSessionSilently(currentSession)
        }
    }

    private func startPeriodicSessionRefreshLoop() {
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 240_000_000_000)
                if Task.isCancelled { break }
                guard let self, self.step == .authenticated, let curr = self.session else { continue }
                _ = await self.refreshSessionSilently(curr)
            }
        }
    }

    public func syncPendingOnResume() {
        guard let currentSession = session else { return }
        let userId = currentSession.userId
        Task {
            let outcome = await TelefamSessionRefreshCoordinator.shared.ensureValidAccessToken(
                sessionStorage: sessionStorage,
                authApi: authApi
            )
            var activeSession = currentSession
            switch outcome {
            case .valid(let latest):
                session = latest
                activeSession = latest
            case .unauthorized:
                await handleUnauthorizedSessionExpiration(userId: userId)
                return
            case .transientFailure:
                break
            }

            _ = await profileStore.syncPendingOperations()
            let refreshedBundle = await profileStore.refreshSettings(userId: userId)
            privacySettings = refreshedBundle.privacy
            appearanceSettings = refreshedBundle.appearance
            notificationSettings = refreshedBundle.notifications
            contentPreferences = refreshedBundle.contentPreferences
            policyStatus = refreshedBundle.policyStatus
            savedAccounts = await sessionStorage.loadSavedAccounts()
            if let updated = await profileStore.loadCachedProfile(userId: userId) {
                profile = updated
                await resolveProfileMedia(updated)
            } else {
                _ = await profileStore.pullToRefreshProfile(userId: userId)
            }
            if activeHomeTab == .contacts {
                await loadContactsDirectoryAsync(reset: true, isPullToRefresh: false)
            }
            if let targetId = selectedUserProfile?.userId,
               case .success(let fresh) = await profileStore.fetchUserProfile(viewerUserId: userId, targetUserId: targetId) {
                applyUpdatedContact(fresh)
                let ids = ([fresh.avatarMediaId].compactMap { $0 }) + fresh.backgroundMediaIds
                await prefetchContactMediaIds(ids)
            }

            _ = await chatStore.syncPendingChatOps()
            let refreshedConvs = await chatStore.refreshConversations(ownerUserId: userId)
            conversations = refreshedConvs
            await prefetchContactMediaIds(refreshedConvs.compactMap(\.peerProfile.avatarMediaId))

            if let peer = activeChatPeer {
                let msgs = await chatStore.refreshConversationMessages(
                    ownerUserId: userId,
                    peerProfile: peer,
                    readReceiptEnabled: privacySettings.readReceipt
                )
                if activeChatPeer?.userId == peer.userId {
                    activeChatMessages = msgs
                }
            }

            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            await wsClient.connect(sessionToken: activeSession.sessionToken, deviceFpHash: fpHash)
        }
    }

    public func openHomeOverlay(_ overlay: TelefamHomeOverlay) {
        activeHomeOverlay = overlay
        guard let userId = session?.userId else { return }
        Task {
            let bundle = await profileStore.refreshSettings(userId: userId)
            privacySettings = bundle.privacy
            appearanceSettings = bundle.appearance
            notificationSettings = bundle.notifications
            contentPreferences = bundle.contentPreferences
            policyStatus = bundle.policyStatus

            switch overlay {
            case .settingsAddAccount:
                let accounts = await sessionStorage.loadSavedAccounts()
                savedAccounts = accounts
                await prefetchContactMediaIds(accounts.compactMap(\.avatarMediaId))
            case .settingsBlockedAccounts:
                await refreshBlockedUsersAsync()
            case .settingsReportProblem:
                problemTickets = await profileStore.loadCachedProblemTickets(userId: userId)
                problemTickets = await profileStore.refreshProblemTickets(userId: userId)
            case .settingsDeleteAccount:
                accountDataExport = nil
                deleteOtpChallengeId = ""
                deleteOtpMaskedPhone = ""
                deleteAccountError = nil
            default:
                break
            }
        }
    }

    public func closeHomeOverlay() {
        switch activeHomeOverlay {
        case .settingsAddAccount,
             .settingsDeleteAccount,
             .settingsAccountPrivacy,
             .settingsInteractionPrivacy,
             .settingsShareProfile,
             .settingsNotifications,
             .settingsContentPrefs,
             .settingsBlockedAccounts,
             .settingsReportProblem,
             .settingsSafetyCenter,
             .settingsHelpSupport,
             .settingsTermsPolicies,
             .settingsAbout:
            activeHomeOverlay = .settingsHome
        case .settingsHome:
            settingsSearchQuery = ""
            activeHomeOverlay = .none
        default:
            activeHomeOverlay = .none
        }
    }

    public func updatePrivacySettings(_ next: TelefamPrivacySettingsDto) {
        guard let userId = session?.userId else { return }
        let previous = privacySettings
        let sanitized = TelefamClientProfileSanitizer.sanitizePrivacySettings(next)

        let newlyUsesContacts = (sanitized.whoCanScreenshot == "CONTACTS" && previous.whoCanScreenshot != "CONTACTS")
            || (sanitized.onlineIndicators == "CONTACTS" && previous.onlineIndicators != "CONTACTS")
            || (sanitized.typingIndicators == "CONTACTS" && previous.typingIndicators != "CONTACTS")
            || (sanitized.forwardMessage == "CONTACTS" && previous.forwardMessage != "CONTACTS")
            || (sanitized.copyMessage == "CONTACTS" && previous.copyMessage != "CONTACTS")
            || (sanitized.saveMedia == "CONTACTS" && previous.saveMedia != "CONTACTS")
            || (sanitized.allowCalls == "CONTACTS" && previous.allowCalls != "CONTACTS")
            || (sanitized.whoCanSeeVideos == "CONTACTS" && previous.whoCanSeeVideos != "CONTACTS")
            || (sanitized.whoCanSeeLikes == "CONTACTS" && previous.whoCanSeeLikes != "CONTACTS")
            || (sanitized.whoCanComment == "CONTACTS" && previous.whoCanComment != "CONTACTS")
            || (sanitized.whoCanSeeFollowing == "CONTACTS" && previous.whoCanSeeFollowing != "CONTACTS")
            || (sanitized.whoCanMention == "CONTACTS" && previous.whoCanMention != "CONTACTS")

        if newlyUsesContacts && profile?.phoneVerified != true {
            pendingPrivacyAfterPhoneVerify = sanitized
            phoneVerifyChallengeId = ""
            phoneVerifyMaskedPhone = ""
            phoneVerifyError = nil
            showPhoneVerificationGate = true
            return
        }

        privacySettings = sanitized
        Task {
            let res = await profileStore.updatePrivacyOfflineFirst(userId: userId, settings: sanitized)
            switch res {
            case .success(let persisted):
                privacySettings = persisted
            case .failure(let err):
                privacySettings = previous
                if case .serverCode(let code, _) = err, code == "PHONE_VERIFICATION_REQUIRED" {
                    pendingPrivacyAfterPhoneVerify = sanitized
                    phoneVerifyChallengeId = ""
                    phoneVerifyMaskedPhone = ""
                    phoneVerifyError = nil
                    showPhoneVerificationGate = true
                } else {
                    profileMessage = err.userMessage
                }
            }
        }
    }

    public func updateNotificationSettings(_ next: TelefamNotificationSettingsDto) {
        guard let userId = session?.userId else { return }
        notificationSettings = next
        Task {
            let persisted = await profileStore.updateNotificationsOfflineFirst(userId: userId, settings: next)
            notificationSettings = persisted
        }
    }

    public func updateContentPreferences(_ next: TelefamContentPreferencesDto) {
        guard let userId = session?.userId else { return }
        var sanitized = next
        sanitized.preferredLanguage = TelefamClientProfileSanitizer.sanitizePreferredLanguage(next.preferredLanguage)
        sanitized.videoQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(next.videoQuality)
        contentPreferences = sanitized
        Task {
            let persisted = await profileStore.updateContentPrefsOfflineFirst(userId: userId, prefs: sanitized)
            contentPreferences = persisted
        }
    }

    public func agreePolicies(tosVersion: String, privacyVersion: String, guidelinesVersion: String) {
        guard let userId = session?.userId else { return }
        Task {
            let updated = await profileStore.agreePoliciesOfflineFirst(
                userId: userId,
                tosVersion: tosVersion,
                privacyVersion: privacyVersion,
                guidelinesVersion: guidelinesVersion
            )
            policyStatus = updated
        }
    }

    public func refreshBlockedUsers() {
        Task {
            await refreshBlockedUsersAsync()
        }
    }

    private func refreshBlockedUsersAsync() async {
        guard let userId = session?.userId else { return }
        isBlockedUsersLoading = true
        let items = await profileStore.fetchBlockedUsersOfflineFirst(userId: userId)
        blockedUsers = items
        isBlockedUsersLoading = false
        await prefetchContactMediaIds(items.compactMap(\.avatarMediaId))
    }

    public func submitProblemTicket(category: String, subject: String, description: String) {
        guard let userId = session?.userId else { return }
        let cleanSubject = TelefamClientProfileSanitizer.sanitizeTicketSubject(subject)
        let cleanDescription = TelefamClientProfileSanitizer.sanitizeTicketDescription(description)
        guard cleanSubject.count >= 3 && cleanDescription.count >= 5 else { return }

        Task {
            isSubmittingTicket = true
            let created = await profileStore.submitProblemTicketOfflineFirst(
                userId: userId,
                category: category,
                subject: cleanSubject,
                description: cleanDescription
            )
            latestSubmittedTicket = created
            problemTickets = [created] + problemTickets.filter { $0.ticketId != created.ticketId }
            isSubmittingTicket = false
        }
    }

    public func dismissLatestTicketBanner() {
        latestSubmittedTicket = nil
    }

    public func sendPhoneVerifyOtp(rawDigits: String, country: TelefamCountry) {
        guard let current = session else { return }
        let normalized = TelefamNativeBridge.normalizeE164(dialCode: country.dialCode, nationalNumber: rawDigits)
        guard Self.isValidE164(normalized) else {
            phoneVerifyError = TelefamErrorMapper.invalidPhoneMessage
            return
        }
        Task {
            isPhoneVerifyLoading = true
            phoneVerifyError = nil
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.sendPhoneVerifyOtp(
                TelefamPhoneVerifySendRequestDto(
                    sessionToken: current.sessionToken,
                    deviceFingerprintHash: fpHash,
                    phoneE164: normalized,
                    countryIso: country.iso2
                )
            )
            isPhoneVerifyLoading = false
            switch res {
            case .success(let resp):
                phoneVerifyChallengeId = resp.challengeId
                phoneVerifyMaskedPhone = normalized
                phoneVerifyError = nil
            case .failure(let err):
                phoneVerifyError = err.userMessage
            }
        }
    }

    public func confirmPhoneVerifyOtp(code: String) {
        guard let current = session else { return }
        let cleanOtp = String(code.filter(\.isNumber).prefix(6))
        guard cleanOtp.count == 6, !phoneVerifyChallengeId.isEmpty else {
            phoneVerifyError = TelefamErrorMapper.invalidOtpMessage
            return
        }
        Task {
            isPhoneVerifyLoading = true
            phoneVerifyError = nil
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.confirmPhoneVerifyOtp(
                TelefamPhoneVerifyConfirmRequestDto(
                    sessionToken: current.sessionToken,
                    deviceFingerprintHash: fpHash,
                    challengeId: phoneVerifyChallengeId,
                    phoneE164: phoneVerifyMaskedPhone,
                    otpCode: cleanOtp
                )
            )
            isPhoneVerifyLoading = false
            switch res {
            case .success(let updatedProfile):
                profile = updatedProfile
                await sessionStorage.updateSavedAccountProfile(userId: current.userId, profile: updatedProfile)
                savedAccounts = await sessionStorage.loadSavedAccounts()
                let pending = pendingPrivacyAfterPhoneVerify
                dismissPhoneVerifyGate()
                profileMessage = TelefamL10n.string("telefam_phone_verify_success")
                if let pending {
                    updatePrivacySettings(pending)
                }
            case .failure(let err):
                phoneVerifyError = err.userMessage
            }
        }
    }

    public func dismissPhoneVerifyGate() {
        showPhoneVerificationGate = false
        pendingPrivacyAfterPhoneVerify = nil
        phoneVerifyChallengeId = ""
        phoneVerifyMaskedPhone = ""
        phoneVerifyError = nil
        isPhoneVerifyLoading = false
    }

    // MARK: - Multi-Account Management

    public func requestAddAnotherAccount() {
        showAddAccountLogoutPreview = true
    }

    public func dismissAddAccountLogoutPreview() {
        showAddAccountLogoutPreview = false
    }

    public func confirmAddAnotherAccount() {
        showAddAccountLogoutPreview = false
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = nil
        peerTypingClearTask?.cancel()
        peerTypingClearTask = nil
        stickerSearchTask?.cancel()
        stickerSearchTask = nil
        Task {
            await wsClient.disconnect()
            await sessionStorage.beginAddAccountFlow()
            savedAccounts = await sessionStorage.loadSavedAccounts()
            resetRuntimeUiForAccountTransition(clearSavedNotice: true)
            isAddingAccountFlow = true
            step = .phoneEntry
        }
    }

    public func cancelAddAccountFlow() {
        Task {
            let accounts = await sessionStorage.loadSavedAccounts()
            savedAccounts = accounts
            if let first = accounts.first,
               let targetSession = await sessionStorage.switchActiveAccount(userId: first.userId) {
                isAddingAccountFlow = false
                await activateSwitchedAccountSession(targetSession)
            } else {
                isAddingAccountFlow = false
            }
        }
    }

    public func requestSwitchAccount(_ target: TelefamSavedAccountSummaryDto) {
        if target.userId == session?.userId { return }
        switchAccountPreviewTarget = target
    }

    public func dismissSwitchAccountPreview() {
        switchAccountPreviewTarget = nil
    }

    public func confirmSwitchAccount() {
        guard let target = switchAccountPreviewTarget else { return }
        switchAccountPreviewTarget = nil
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = nil
        peerTypingClearTask?.cancel()
        peerTypingClearTask = nil
        stickerSearchTask?.cancel()
        stickerSearchTask = nil
        Task {
            await wsClient.disconnect()
            guard let targetSession = await sessionStorage.switchActiveAccount(userId: target.userId) else {
                return
            }
            savedAccounts = await sessionStorage.loadSavedAccounts()
            resetRuntimeUiForAccountTransition(clearSavedNotice: true)
            await activateSwitchedAccountSession(targetSession)
            profileMessage = String(format: TelefamL10n.string("telefam_account_switched_notice"), target.displayName)
        }
    }

    public func removeSavedAccount(userId: String) {
        let wasActive = (userId == session?.userId)
        Task {
            let nextActive = await sessionStorage.removeSavedAccount(userId: userId)
            await profileStore.clearProfileCache(userId: userId)
            await chatStore.clearChatCache(ownerUserId: userId)
            savedAccounts = await sessionStorage.loadSavedAccounts()
            if wasActive {
                sessionRefreshLoopTask?.cancel()
                sessionRefreshLoopTask = nil
                await wsClient.disconnect()
                resetRuntimeUiForAccountTransition(clearSavedNotice: true)
                if let nextActive {
                    await activateSwitchedAccountSession(nextActive)
                } else {
                    isAddingAccountFlow = false
                    step = .phoneEntry
                }
            }
        }
    }

    private func activateSwitchedAccountSession(_ nextSession: TelefamAuthSessionResponseDto) async {
        isAddingAccountFlow = false
        session = nextSession
        let seeded = await profileStore.seedInitialProfile(session: nextSession)
        profile = seeded
        let bundle = await profileStore.loadCachedSettings(userId: nextSession.userId)
        privacySettings = bundle.privacy
        appearanceSettings = bundle.appearance
        notificationSettings = bundle.notifications
        contentPreferences = bundle.contentPreferences
        policyStatus = bundle.policyStatus
        problemTickets = await profileStore.loadCachedProblemTickets(userId: nextSession.userId)
        let convs = await chatStore.loadCachedConversations(ownerUserId: nextSession.userId)
        conversations = convs
        activeHomeTab = .chats
        activeHomeOverlay = .none
        step = .authenticated
        isLoading = false
        errorMessage = nil
        await resolveProfileMedia(seeded)
        await prefetchContactMediaIds(convs.compactMap(\.peerProfile.avatarMediaId))
        let refreshed = await profileStore.refreshSettings(userId: nextSession.userId)
        privacySettings = refreshed.privacy
        appearanceSettings = refreshed.appearance
        notificationSettings = refreshed.notifications
        contentPreferences = refreshed.contentPreferences
        policyStatus = refreshed.policyStatus
        savedAccounts = await sessionStorage.loadSavedAccounts()
        startPeriodicSessionRefreshLoop()
        await bootstrapChatAndRealtime(session: nextSession)
    }

    private func resetRuntimeUiForAccountTransition(clearSavedNotice: Bool) {
        let detected = TelefamCountryDetector.detect()
        activeHomeTab = .chats
        selectedCountry = detected
        suggestedCountry = detected
        phoneInput = ""
        formattedDisplayPhone = ""
        activePhoneE164 = ""
        otpCode = ""
        challengeId = ""
        sendAttemptCount = 0
        cooldownRemainingSeconds = 0
        currentTierSeconds = 60
        isLoading = false
        errorMessage = nil
        session = nil
        profile = nil
        avatarData = nil
        backgroundDataByKey = [:]
        if clearSavedNotice { profileMessage = nil }
        contactsTab = .all
        contactsSearchQuery = ""
        contactsItems = []
        isContactsInitialLoading = false
        isContactsRefreshing = false
        isContactsLoadingMore = false
        hasMoreContacts = false
        contactsNextCursor = nil
        selectedUserProfile = nil
        isUserProfileRefreshing = false
        connectionsSheetType = nil
        connectionsTargetUserId = nil
        connectionsItems = []
        contactMediaDataById = [:]
        activeHomeOverlay = .none
        privacySettings = TelefamPrivacySettingsDto()
        appearanceSettings = TelefamAppearanceSettingsDto()
        notificationSettings = TelefamNotificationSettingsDto()
        contentPreferences = TelefamContentPreferencesDto()
        policyStatus = TelefamPolicyStatusDto()
        settingsSearchQuery = ""
        blockedUsers = []
        isBlockedUsersLoading = false
        problemTickets = []
        isSubmittingTicket = false
        latestSubmittedTicket = nil
        accountDataExport = nil
        deleteOtpChallengeId = ""
        deleteOtpMaskedPhone = ""
        isDeleteAccountLoading = false
        deleteAccountError = nil
        conversations = []
        activeChatPeer = nil
        activeChatMessages = []
        activeChatMediaHistory = []
        isPeerTyping = false
        wsConnectionState = .disconnected
        activeSafetyNumber = nil
    }

    // MARK: - Data Export & Account Deletion

    public func exportAccountData() {
        guard let current = session else { return }
        Task {
            isExportingData = true
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.exportAccountData(
                TelefamGetSettingsRequestDto(
                    sessionToken: current.sessionToken,
                    deviceFingerprintHash: fpHash
                )
            )
            isExportingData = false
            switch res {
            case .success(let exportDto):
                accountDataExport = exportDto
            case .failure:
                if let fallbackProfile = profile {
                    accountDataExport = TelefamAccountDataExportDto(
                        exportedAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000),
                        authMethod: current.authMethod,
                        displayIdentifier: current.displayIdentifier,
                        profile: fallbackProfile,
                        privacy: privacySettings,
                        notifications: notificationSettings,
                        contentPreferences: contentPreferences,
                        appearance: appearanceSettings,
                        policyStatus: policyStatus,
                        blockedUsersCount: blockedUsers.count,
                        conversationsCount: conversations.count,
                        tickets: problemTickets
                    )
                }
            }
        }
    }

    public func sendDeleteAccountOtp() {
        guard let current = session else { return }
        Task {
            isDeleteAccountLoading = true
            deleteAccountError = nil
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.sendDeleteAccountOtp(
                TelefamDeleteOtpSendRequestDto(
                    sessionToken: current.sessionToken,
                    deviceFingerprintHash: fpHash
                )
            )
            isDeleteAccountLoading = false
            switch res {
            case .success(let resp):
                deleteOtpChallengeId = resp.challengeId
                deleteOtpMaskedPhone = current.displayIdentifier
            case .failure(let err):
                deleteAccountError = err.userMessage
            }
        }
    }

    public func confirmDeleteAccountWithOtp(_ otpCode: String) {
        guard let current = session else { return }
        let cleanOtp = String(otpCode.filter(\.isNumber).prefix(6))
        guard cleanOtp.count == 6, !deleteOtpChallengeId.isEmpty else {
            deleteAccountError = TelefamErrorMapper.invalidOtpMessage
            return
        }
        Task {
            isDeleteAccountLoading = true
            deleteAccountError = nil
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.confirmDeleteAccount(
                TelefamDeleteAccountConfirmRequestDto(
                    sessionToken: current.sessionToken,
                    deviceFingerprintHash: fpHash,
                    verificationMethod: "PHONE_OTP",
                    googleIdToken: nil,
                    appleIdentityToken: nil,
                    challengeId: deleteOtpChallengeId,
                    otpCode: cleanOtp
                )
            )
            isDeleteAccountLoading = false
            switch res {
            case .success:
                await finalizePostDeletionLogout(deletedUserId: current.userId)
            case .failure(let err):
                deleteAccountError = err.userMessage
            }
        }
    }

    public func confirmDeleteAccountWithApple() {
        guard let current = session else { return }
        Task {
            isDeleteAccountLoading = true
            deleteAccountError = nil
            let credResult = await appleCoordinator.requestIdentityToken()
            switch credResult {
            case .success(let identityToken):
                let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
                let res = await authApi.confirmDeleteAccount(
                    TelefamDeleteAccountConfirmRequestDto(
                        sessionToken: current.sessionToken,
                        deviceFingerprintHash: fpHash,
                        verificationMethod: "APPLE",
                        googleIdToken: nil,
                        appleIdentityToken: identityToken,
                        challengeId: nil,
                        otpCode: nil
                    )
                )
                isDeleteAccountLoading = false
                switch res {
                case .success:
                    await finalizePostDeletionLogout(deletedUserId: current.userId)
                case .failure(let err):
                    deleteAccountError = err.userMessage
                }

            case .cancelled:
                isDeleteAccountLoading = false

            case .unavailableOrFailed:
                isDeleteAccountLoading = false
                deleteAccountError = TelefamErrorMapper.genericErrorMessage
            }
        }
    }

    private func finalizePostDeletionLogout(deletedUserId: String) async {
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = nil
        await wsClient.disconnect()
        await profileStore.clearProfileCache(userId: deletedUserId)
        await chatStore.clearChatCache(ownerUserId: deletedUserId)
        let nextActive = await sessionStorage.removeSavedAccount(userId: deletedUserId)
        savedAccounts = await sessionStorage.loadSavedAccounts()
        resetRuntimeUiForAccountTransition(clearSavedNotice: true)
        if let nextActive {
            await activateSwitchedAccountSession(nextActive)
            profileMessage = TelefamL10n.string("telefam_account_deletion_scheduled_notice")
        } else {
            isAddingAccountFlow = false
            step = .phoneEntry
            profileMessage = TelefamL10n.string("telefam_account_deletion_scheduled_notice")
        }
    }

    public func selectWallpaperTheme(_ themeId: String) {
        guard let userId = session?.userId else { return }
        let cleanTheme = TelefamClientProfileSanitizer.sanitizeThemeId(themeId)
        let currentBubble = appearanceSettings.bubbleColorId
        appearanceSettings.themeId = cleanTheme
        Task {
            let persisted = await profileStore.updateAppearanceOfflineFirst(
                userId: userId,
                themeId: cleanTheme,
                bubbleColorId: currentBubble
            )
            appearanceSettings = persisted
        }
    }

    public func selectBubbleColor(_ bubbleColorId: String) {
        guard let userId = session?.userId else { return }
        let cleanBubble = TelefamClientProfileSanitizer.sanitizeBubbleColorId(bubbleColorId)
        let currentTheme = appearanceSettings.themeId
        appearanceSettings.bubbleColorId = cleanBubble
        Task {
            let persisted = await profileStore.updateAppearanceOfflineFirst(
                userId: userId,
                themeId: currentTheme,
                bubbleColorId: cleanBubble
            )
            appearanceSettings = persisted
        }
    }

    public func pullToRefreshProfile() async {
        guard let userId = session?.userId, !isProfileRefreshing else { return }
        isProfileRefreshing = true
        profileMessage = nil
        let result = await profileStore.pullToRefreshProfile(userId: userId)
        switch result {
        case .success(let remote):
            profile = remote
            await resolveProfileMedia(remote)
            isProfileRefreshing = false

        case .failure(let err):
            isProfileRefreshing = false
            if case .noInternet = err {
                profileMessage = TelefamErrorMapper.noInternetMessage
            } else {
                profileMessage = TelefamErrorMapper.genericErrorMessage
            }
        }
    }

    public func clearProfileMessage() {
        profileMessage = nil
    }

    public func saveProfileEdits(
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?
    ) {
        guard let userId = session?.userId else { return }
        let cleanUsername = TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
        guard TelefamClientProfileSanitizer.isValidUsername(cleanUsername) else {
            profileMessage = TelefamErrorMapper.invalidUsernameMessage
            return
        }

        Task {
            isProfileSaving = true
            profileMessage = nil
            let updated = await profileStore.updateProfileOfflineFirst(
                userId: userId,
                displayName: displayName,
                username: cleanUsername,
                bio: bio,
                gender: gender,
                countryIso: countryIso,
                backgroundMediaIds: nil,
                removeAvatar: false
            )
            profile = updated
            await resolveProfileMedia(updated)
            isProfileSaving = false
        }
    }

    public func stageCroppedAvatar(_ processed: TelefamProcessedUploadImage) {
        guard let userId = session?.userId else { return }
        avatarData = processed.jpegBytes
        Task {
            isProfileSaving = true
            profileMessage = nil
            let updated = await profileStore.stageMediaOfflineFirst(
                userId: userId,
                mediaType: "AVATAR",
                slotIndex: 0,
                processed: processed
            )
            profile = updated
            await resolveProfileMedia(updated)
            isProfileSaving = false
        }
    }

    public func stageCroppedBackground(slotIndex: Int, processed: TelefamProcessedUploadImage) {
        guard let userId = session?.userId else { return }
        Task {
            isProfileSaving = true
            profileMessage = nil
            let updated = await profileStore.stageMediaOfflineFirst(
                userId: userId,
                mediaType: "BACKGROUND",
                slotIndex: slotIndex,
                processed: processed
            )
            profile = updated
            await resolveProfileMedia(updated)
            isProfileSaving = false
        }
    }

    public func removeBackgroundAt(_ index: Int) {
        guard let userId = session?.userId, var current = profile else { return }
        guard index >= 0 && index < current.backgroundMediaIds.count else { return }
        var nextIds = current.backgroundMediaIds
        nextIds.remove(at: index)
        Task {
            isProfileSaving = true
            let updated = await profileStore.updateProfileOfflineFirst(
                userId: userId,
                displayName: current.displayName,
                username: current.username,
                bio: current.bio,
                gender: current.gender,
                countryIso: current.countryIso,
                backgroundMediaIds: nextIds,
                removeAvatar: false
            )
            profile = updated
            await resolveProfileMedia(updated)
            isProfileSaving = false
        }
    }

    private func resolveProfileMedia(_ prof: TelefamUserProfileDto) async {
        if let avId = prof.avatarMediaId {
            if let data = await profileStore.loadDecryptedMediaData(mediaKey: avId) {
                if profile?.avatarMediaId == avId {
                    avatarData = data
                }
            }
        } else {
            avatarData = nil
        }

        var nextMap = backgroundDataByKey.filter { prof.backgroundMediaIds.contains($0.key) }
        for bgId in prof.backgroundMediaIds where nextMap[bgId] == nil {
            if let data = await profileStore.loadDecryptedMediaData(mediaKey: bgId) {
                nextMap[bgId] = data
            }
        }
        backgroundDataByKey = nextMap
    }

    @discardableResult
    private func refreshSessionSilently(_ currentSession: TelefamAuthSessionResponseDto) async -> TelefamAuthSessionResponseDto? {
        guard !currentSession.refreshToken.isEmpty else { return nil }
        let outcome = await TelefamSessionRefreshCoordinator.shared.ensureValidAccessToken(
            sessionStorage: sessionStorage,
            authApi: authApi
        )
        switch outcome {
        case .valid(let rotated):
            session = rotated
            return rotated
        case .unauthorized:
            await handleUnauthorizedSessionExpiration(userId: currentSession.userId)
            return nil
        case .transientFailure:
            return nil
        }
    }

    private func handleUnauthorizedSessionExpiration(userId: String) async {
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = nil
        await wsClient.disconnect()
        await profileStore.clearProfileCache(userId: userId)
        await chatStore.clearChatCache(ownerUserId: userId)
        await stickerStore.clearStickerCache()
        await sessionStorage.clearSession()
        session = nil
        profile = nil
        avatarData = nil
        backgroundDataByKey = [:]
        conversations = []
        activeChatPeer = nil
        activeChatMessages = []
        activeChatMediaHistory = []
        isPeerTyping = false
        activeSafetyNumber = nil
        activeHomeOverlay = .none
        step = .phoneEntry
        activeHomeTab = .chats
    }

    private func bootstrapChatAndRealtime(session activeSession: TelefamAuthSessionResponseDto) async {
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        _ = await cryptoEngine.ensureInitializedAndBackedUp(session: activeSession, deviceFpHash: fpHash)
        await stickerStore.prefetchDefaultStickersSilently(session: activeSession, deviceFpHash: fpHash)
        await hydrateStickerItemsFromCache(stickerItems)
        _ = await chatStore.syncPendingChatOps()
        let refreshedConvs = await chatStore.refreshConversations(ownerUserId: activeSession.userId)
        conversations = refreshedConvs
        await prefetchContactMediaIds(refreshedConvs.compactMap(\.peerProfile.avatarMediaId))
        await wsClient.connect(sessionToken: activeSession.sessionToken, deviceFpHash: fpHash)
    }

    private func handleIncomingWebSocketEvent(_ event: TelefamWsServerEventDto) async {
        guard let ownerId = session?.userId else { return }
        let eventType = event.eventType.uppercased()
        if eventType == "TYPING" {
            if let senderId = event.senderId, senderId == activeChatPeer?.userId {
                let typingNow = event.isTyping == true
                isPeerTyping = typingNow
                peerTypingClearTask?.cancel()
                if typingNow {
                    peerTypingClearTask = Task { [weak self] in
                        try? await Task.sleep(nanoseconds: 5_000_000_000)
                        if !Task.isCancelled {
                            self?.isPeerTyping = false
                        }
                    }
                }
            }
            return
        }

        let activePeerId = activeChatPeer?.userId
        if let affectedPeer = await chatStore.handleIncomingWebSocketEvent(
            ownerUserId: ownerId,
            event: event,
            activeChatPeerId: activePeerId,
            readReceiptEnabled: privacySettings.readReceipt
        ) {
            let updatedConvs = await chatStore.loadCachedConversations(ownerUserId: ownerId)
            conversations = updatedConvs
            await prefetchContactMediaIds(updatedConvs.compactMap(\.peerProfile.avatarMediaId))

            if activeChatPeer?.userId == affectedPeer {
                isPeerTyping = false
                activeChatMessages = await chatStore.loadCachedMessages(ownerUserId: ownerId, peerUserId: affectedPeer)
            }
        }
    }

    // MARK: - Individual Chat, Stickers & E2EE

    public func openChatWithUser(_ contact: TelefamContactSummaryDto) {
        guard let ownerId = session?.userId else { return }
        selectedUserProfile = nil
        connectionsSheetType = nil
        activeChatPeer = contact
        isPeerTyping = false
        activeSafetyNumber = nil
        activeHomeTab = .chats
        activeHomeOverlay = .individualChat

        Task {
            if let avId = contact.avatarMediaId {
                await prefetchContactMediaIds([avId])
            }
            let cached = await chatStore.loadCachedMessages(ownerUserId: ownerId, peerUserId: contact.userId)
            if activeChatPeer?.userId == contact.userId {
                activeChatMessages = cached
            }
            await hydrateMessageStickers(cached)
            if stickerItems.isEmpty {
                await loadStickersPage(reset: true)
            }

            let refreshed = await chatStore.refreshConversationMessages(
                ownerUserId: ownerId,
                peerProfile: contact,
                readReceiptEnabled: privacySettings.readReceipt
            )
            if activeChatPeer?.userId == contact.userId {
                activeChatMessages = refreshed
            }
            await hydrateMessageStickers(refreshed)
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)

            let unreadIncomingIds = refreshed.filter { !$0.isOutgoing && $0.readAtEpochMs == nil }.map(\.messageId)
            if !unreadIncomingIds.isEmpty && privacySettings.readReceipt {
                await wsClient.sendReceipt(peerUserId: contact.userId, messageIds: unreadIncomingIds, receiptType: "READ")
            }
        }
    }

    public func openPeerProfileFromChat() {
        guard let peer = activeChatPeer else { return }
        activeHomeOverlay = .none
        openUserProfile(peer)
    }

    public func closeIndividualChat() {
        if let peerId = activeChatPeer?.userId {
            Task {
                await wsClient.sendTyping(peerUserId: peerId, isTyping: false)
            }
        }
        peerTypingClearTask?.cancel()
        isPeerTyping = false
        activeChatPeer = nil
        activeChatMessages = []
        activeChatMediaHistory = []
        activeSafetyNumber = nil
        activeHomeOverlay = .none
    }

    public func sendChatText(_ rawText: String, replyTo: TelefamChatMessageItem? = nil) {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        let clean = TelefamClientProfileSanitizer.sanitizeChatMessageText(rawText)
        guard !clean.isEmpty else { return }

        let replySender: String? = replyTo.map { target in
            target.senderId == ownerId
                ? (profile?.displayName ?? "You")
                : (peer.relation.nickname?.isEmpty == false ? (peer.relation.nickname ?? peer.displayName) : peer.displayName)
        }
        let replyPreview: String? = replyTo.map { target in
            target.text.isEmpty ? (target.stickerTitle ?? target.contentKind) : target.text
        }

        let payload = TelefamDecryptedChatPayloadDto(
            text: clean,
            contentKind: "TEXT",
            replyToMessageId: replyTo?.messageId,
            replyPreviewText: replyPreview,
            replySenderName: replySender
        )

        Task {
            _ = await chatStore.sendMessageOfflineFirst(
                ownerUserId: ownerId,
                peerProfile: peer,
                payload: payload
            )
            await wsClient.sendTyping(peerUserId: peer.userId, isTyping: false)
            if activeChatPeer?.userId == peer.userId {
                activeChatMessages = await chatStore.loadCachedMessages(ownerUserId: ownerId, peerUserId: peer.userId)
            }
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)
        }
    }

    public func sendChatSticker(_ sticker: TelefamStickerItemDto, replyTo: TelefamChatMessageItem? = nil) {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        let replySender: String? = replyTo.map { target in
            target.senderId == ownerId
                ? (profile?.displayName ?? "You")
                : (peer.relation.nickname?.isEmpty == false ? (peer.relation.nickname ?? peer.displayName) : peer.displayName)
        }
        let replyPreview: String? = replyTo.map { target in
            target.text.isEmpty ? (target.stickerTitle ?? target.contentKind) : target.text
        }
        let contentKind = ["STICKER", "GIF", "CLIP", "EMOJI"].contains(sticker.category.uppercased())
            ? sticker.category.uppercased()
            : "STICKER"

        let payload = TelefamDecryptedChatPayloadDto(
            text: sticker.title.isEmpty ? sticker.emoji : sticker.title,
            contentKind: contentKind,
            stickerId: sticker.stickerId,
            stickerUrl: sticker.mediaUrl,
            stickerTitle: sticker.title,
            stickerEmoji: sticker.emoji,
            replyToMessageId: replyTo?.messageId,
            replyPreviewText: replyPreview,
            replySenderName: replySender
        )

        Task {
            _ = await chatStore.sendMessageOfflineFirst(
                ownerUserId: ownerId,
                peerProfile: peer,
                payload: payload
            )
            if activeChatPeer?.userId == peer.userId {
                activeChatMessages = await chatStore.loadCachedMessages(ownerUserId: ownerId, peerUserId: peer.userId)
            }
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)
        }
    }

    public func sendGreetingSticker() {
        let greeting = stickerItems.first(where: { $0.stickerId == "stk_fox_wave" })
            ?? TelefamStickerStore.fallbackBuiltinStickers().first(where: { $0.stickerId == "stk_fox_wave" })
            ?? TelefamStickerItemDto(
                stickerId: "stk_fox_wave",
                category: "STICKER",
                title: "Hello Wave",
                mood: "happy",
                emoji: "🦊",
                mediaUrl: "https://open-mood-sticker-atlas.lovable.app/assets/stickers/fox_wave.webp"
            )
        sendChatSticker(greeting, replyTo: nil)
    }

    public func retryChatMessage(_ messageId: String) {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        Task {
            await chatStore.retryFailedMessage(
                ownerUserId: ownerId,
                peerProfile: peer,
                messageId: messageId
            )
            if activeChatPeer?.userId == peer.userId {
                activeChatMessages = await chatStore.loadCachedMessages(ownerUserId: ownerId, peerUserId: peer.userId)
            }
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)
        }
    }

    public func onChatTypingChange(_ isTyping: Bool) {
        guard let peerId = activeChatPeer?.userId else { return }
        guard privacySettings.typingIndicators != "NOBODY" else { return }
        Task {
            await wsClient.sendTyping(peerUserId: peerId, isTyping: isTyping)
        }
    }

    public func openChatMediaHistory() {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        activeHomeOverlay = .chatMediaHistory
        Task {
            activeChatMediaHistory = await chatStore.listMediaLinksDocsLocal(
                ownerUserId: ownerId,
                peerUserId: peer.userId
            )
        }
    }

    public func updateChatMuteDuration(_ durationSeconds: Int64) {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        Task {
            await chatStore.updateChatPreferencesOfflineFirst(
                ownerUserId: ownerId,
                peerProfile: peer,
                muteDurationSeconds: durationSeconds,
                disappearingTtlSeconds: nil
            )
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)
        }
    }

    public func updateChatDisappearingTtl(_ ttlSeconds: Int64) {
        guard let ownerId = session?.userId, let peer = activeChatPeer else { return }
        Task {
            await chatStore.updateChatPreferencesOfflineFirst(
                ownerUserId: ownerId,
                peerProfile: peer,
                muteDurationSeconds: nil,
                disappearingTtlSeconds: ttlSeconds
            )
            conversations = await chatStore.loadCachedConversations(ownerUserId: ownerId)
        }
    }

    public func openVerifyE2ee() {
        guard let activeSession = session, let peer = activeChatPeer else { return }
        activeHomeOverlay = .chatVerifyEncryption
        Task {
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let summary = await cryptoEngine.computeSafetyNumber(
                session: activeSession,
                deviceFpHash: fpHash,
                peerUserId: peer.userId
            )
            if activeChatPeer?.userId == peer.userId {
                activeSafetyNumber = summary
            }
        }
    }

    public func togglePeerSafetyVerified() {
        guard let ownerId = session?.userId,
              let peer = activeChatPeer,
              let current = activeSafetyNumber else { return }
        let nextVerified = !current.isVerified
        Task {
            await cryptoEngine.setPeerSafetyVerified(
                ownerUserId: ownerId,
                peerUserId: peer.userId,
                digits60: current.digits60,
                verified: nextVerified
            )
            activeSafetyNumber = TelefamSafetyNumberSummary(
                peerUserId: current.peerUserId,
                digits60: current.digits60,
                formattedBlocks: current.formattedBlocks,
                isVerified: nextVerified
            )
        }
    }

    public func selectStickerCategory(_ category: String) {
        let normalized = category.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        if stickerCategory == normalized && !stickerItems.isEmpty { return }
        stickerCategory = normalized
        stickerItems = []
        stickerNextCursor = nil
        hasMoreStickers = false
        Task {
            await loadStickersPage(reset: true)
        }
    }

    public func updateStickerSearchQuery(_ query: String) {
        stickerSearchQuery = query
        stickerSearchTask?.cancel()
        stickerSearchTask = Task {
            try? await Task.sleep(nanoseconds: 250_000_000)
            guard !Task.isCancelled else { return }
            await loadStickersPage(reset: true)
        }
    }

    public func loadMoreStickers() {
        guard !isStickersLoading && !isStickersLoadingMore && hasMoreStickers else { return }
        Task {
            await loadStickersPage(reset: false)
        }
    }

    private func loadStickersPage(reset: Bool) async {
        let category = stickerCategory
        let query = stickerSearchQuery
        let cursor = reset ? nil : stickerNextCursor
        isStickersLoading = reset
        isStickersLoadingMore = !reset

        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let resp = await stickerStore.loadCatalogPage(
            session: session,
            deviceFpHash: fpHash,
            category: category,
            query: query,
            cursor: cursor,
            limit: 24
        )
        let merged: [TelefamStickerItemDto]
        if reset {
            merged = resp.items
        } else {
            var seen = Set(stickerItems.map(\.stickerId))
            var combined = stickerItems
            for item in resp.items where !seen.contains(item.stickerId) {
                seen.insert(item.stickerId)
                combined.append(item)
            }
            merged = combined
        }
        stickerItems = merged
        stickerNextCursor = resp.nextCursor
        hasMoreStickers = resp.hasMore
        isStickersLoading = false
        isStickersLoadingMore = false

        await hydrateStickerItemsFromCache(resp.items)
        for item in merged.prefix(12) {
            requestStickerPreviewBytes(item)
        }
    }

    public func requestStickerPreviewBytes(_ sticker: TelefamStickerItemDto) {
        if stickerCachedBytesById[sticker.stickerId] != nil { return }
        Task {
            if let data = await stickerStore.loadOrFetchStickerBytes(item: sticker) {
                stickerCachedBytesById[sticker.stickerId] = data
            }
        }
    }

    private func hydrateStickerItemsFromCache(_ items: [TelefamStickerItemDto]) async {
        for item in items where stickerCachedBytesById[item.stickerId] == nil {
            if let data = await stickerStore.loadCachedBytesIfPresent(stickerId: item.stickerId, mediaUrl: item.mediaUrl) {
                stickerCachedBytesById[item.stickerId] = data
            }
        }
    }

    private func hydrateMessageStickers(_ msgs: [TelefamChatMessageItem]) async {
        for msg in msgs {
            guard let sid = msg.stickerId,
                  let url = msg.stickerUrl,
                  !sid.isEmpty,
                  !url.isEmpty,
                  stickerCachedBytesById[sid] == nil else {
                continue
            }
            let item = TelefamStickerItemDto(
                stickerId: sid,
                category: msg.contentKind,
                title: msg.stickerTitle ?? "",
                mood: "",
                emoji: msg.stickerEmoji ?? "",
                mediaUrl: url
            )
            if let data = await stickerStore.loadOrFetchStickerBytes(item: item) {
                stickerCachedBytesById[sid] = data
            }
        }
    }

    public func toggleThemeMode(currentlyDark: Bool) {
        let next: TelefamThemeMode = currentlyDark ? .light : .dark
        themeMode = next
        Task {
            await sessionStorage.saveThemeMode(next)
        }
    }

    public func selectHomeTab(_ tab: TelefamHomeTab) {
        activeHomeTab = tab
        if tab == .contacts && contactsItems.isEmpty {
            loadContactsDirectory(reset: true, isPullToRefresh: false)
        }
    }

    public func selectContactsTab(_ tab: TelefamContactsTab) {
        if contactsTab == tab && !contactsItems.isEmpty { return }
        contactsTab = tab
        contactsItems = []
        contactsNextCursor = nil
        hasMoreContacts = false
        loadContactsDirectory(reset: true, isPullToRefresh: false)
    }

    public func updateContactsSearchQuery(_ query: String) {
        contactsSearchQuery = query
        contactsSearchTask?.cancel()
        contactsSearchTask = Task {
            try? await Task.sleep(nanoseconds: 280_000_000)
            guard !Task.isCancelled else { return }
            loadContactsDirectory(reset: true, isPullToRefresh: false)
        }
    }

    public func refreshContacts() async {
        await loadContactsDirectoryAsync(reset: true, isPullToRefresh: true)
    }

    public func loadMoreContacts() {
        guard !isContactsInitialLoading && !isContactsLoadingMore && hasMoreContacts else { return }
        loadContactsDirectory(reset: false, isPullToRefresh: false)
    }

    private func loadContactsDirectory(reset: Bool = true, isPullToRefresh: Bool) {
        contactsLoadTask?.cancel()
        contactsLoadTask = Task {
            await loadContactsDirectoryAsync(reset: reset, isPullToRefresh: isPullToRefresh)
        }
    }

    private func loadContactsDirectoryAsync(reset: Bool, isPullToRefresh: Bool) async {
        guard let viewerId = session?.userId else { return }
        let tab = contactsTab
        let query = contactsSearchQuery
        let cursor = reset ? nil : contactsNextCursor

        isContactsInitialLoading = reset && !isPullToRefresh && contactsItems.isEmpty
        isContactsRefreshing = isPullToRefresh
        isContactsLoadingMore = !reset

        if isPullToRefresh {
            _ = await profileStore.syncPendingOperations()
        }

        let res = await profileStore.fetchContactsDirectory(
            viewerUserId: viewerId,
            tab: tab.rawValue,
            targetUserId: nil,
            query: query,
            cursor: cursor,
            limit: 20
        )
        switch res {
        case .success(let resp):
            let merged: [TelefamContactSummaryDto]
            if reset {
                merged = resp.items
            } else {
                var seen = Set(contactsItems.map(\.userId))
                var combined = contactsItems
                for item in resp.items where !seen.contains(item.userId) {
                    seen.insert(item.userId)
                    combined.append(item)
                }
                merged = combined
            }
            contactsItems = merged
            contactsNextCursor = resp.nextCursor
            hasMoreContacts = resp.hasMore
            isContactsInitialLoading = false
            isContactsRefreshing = false
            isContactsLoadingMore = false
            await prefetchContactMediaIds(merged.compactMap(\.avatarMediaId))

        case .failure(let err):
            isContactsInitialLoading = false
            isContactsRefreshing = false
            isContactsLoadingMore = false
            if isPullToRefresh {
                if case .noInternet = err {
                    profileMessage = TelefamErrorMapper.noInternetMessage
                } else {
                    profileMessage = TelefamErrorMapper.genericErrorMessage
                }
            }
        }
    }

    public func openUserProfile(_ contact: TelefamContactSummaryDto) {
        guard let viewerId = session?.userId else { return }
        selectedUserProfile = contact
        connectionsSheetType = nil
        isUserProfileRefreshing = false
        Task {
            let ids = ([contact.avatarMediaId].compactMap { $0 }) + contact.backgroundMediaIds
            await prefetchContactMediaIds(ids)
            if case .success(let fresh) = await profileStore.fetchUserProfile(viewerUserId: viewerId, targetUserId: contact.userId) {
                applyUpdatedContact(fresh)
                let freshIds = ([fresh.avatarMediaId].compactMap { $0 }) + fresh.backgroundMediaIds
                await prefetchContactMediaIds(freshIds)
            }
        }
    }

    public func closeUserProfile() {
        selectedUserProfile = nil
        connectionsSheetType = nil
        connectionsItems = []
    }

    public func refreshSelectedUserProfile() async {
        guard let viewerId = session?.userId, let targetId = selectedUserProfile?.userId else { return }
        isUserProfileRefreshing = true
        _ = await profileStore.syncPendingOperations()
        let res = await profileStore.fetchUserProfile(viewerUserId: viewerId, targetUserId: targetId)
        switch res {
        case .success(let fresh):
            applyUpdatedContact(fresh)
            let ids = ([fresh.avatarMediaId].compactMap { $0 }) + fresh.backgroundMediaIds
            await prefetchContactMediaIds(ids)
            isUserProfileRefreshing = false
        case .failure(let err):
            isUserProfileRefreshing = false
            if case .noInternet = err {
                profileMessage = TelefamErrorMapper.noInternetMessage
            } else {
                profileMessage = TelefamErrorMapper.genericErrorMessage
            }
        }
    }

    public func toggleFollowUser(targetUserId: String, follow: Bool) {
        guard let viewerId = session?.userId else { return }
        Task {
            let res = await profileStore.toggleFollowOfflineFirst(
                viewerUserId: viewerId,
                targetUserId: targetUserId,
                follow: follow
            )
            switch res {
            case .success(let resp):
                applyUpdatedContact(resp.targetProfile)
                profile = resp.ownerProfile
            case .failure(let err):
                if case .noInternet = err {
                    profileMessage = TelefamErrorMapper.noInternetMessage
                } else {
                    profileMessage = TelefamErrorMapper.genericErrorMessage
                }
            }
        }
    }

    public func openConnectionsSheet(targetUserId: String, type: TelefamConnectionsListType) {
        connectionsSheetType = type
        connectionsTargetUserId = targetUserId
        connectionsItems = []
        connectionsNextCursor = nil
        hasMoreConnections = false
        isConnectionsLoading = true
        loadConnectionsPage(reset: true)
    }

    public func dismissConnectionsSheet() {
        connectionsSheetType = nil
        connectionsItems = []
        connectionsNextCursor = nil
        hasMoreConnections = false
    }

    public func loadMoreConnections() {
        guard !isConnectionsLoading && !isConnectionsLoadingMore && hasMoreConnections else { return }
        loadConnectionsPage(reset: false)
    }

    private func loadConnectionsPage(reset: Bool) {
        guard let viewerId = session?.userId,
              let type = connectionsSheetType,
              let targetId = connectionsTargetUserId else { return }
        let cursor = reset ? nil : connectionsNextCursor
        Task {
            isConnectionsLoading = reset
            isConnectionsLoadingMore = !reset
            let res = await profileStore.fetchContactsDirectory(
                viewerUserId: viewerId,
                tab: type.rawValue,
                targetUserId: targetId,
                query: "",
                cursor: cursor,
                limit: 20
            )
            switch res {
            case .success(let resp):
                let merged: [TelefamContactSummaryDto]
                if reset {
                    merged = resp.items
                } else {
                    var seen = Set(connectionsItems.map(\.userId))
                    var combined = connectionsItems
                    for item in resp.items where !seen.contains(item.userId) {
                        seen.insert(item.userId)
                        combined.append(item)
                    }
                    merged = combined
                }
                connectionsItems = merged
                connectionsNextCursor = resp.nextCursor
                hasMoreConnections = resp.hasMore
                isConnectionsLoading = false
                isConnectionsLoadingMore = false
                await prefetchContactMediaIds(merged.compactMap(\.avatarMediaId))
            case .failure:
                isConnectionsLoading = false
                isConnectionsLoadingMore = false
            }
        }
    }

    public func setContactNickname(targetUserId: String, rawNickname: String) {
        guard let viewerId = session?.userId else { return }
        let clean = TelefamClientProfileSanitizer.sanitizeNickname(rawNickname)
        Task {
            _ = await profileStore.setNicknameOfflineFirst(
                viewerUserId: viewerId,
                targetUserId: targetUserId,
                nickname: clean
            )
            let patch: (TelefamContactSummaryDto) -> TelefamContactSummaryDto = { item in
                guard item.userId == targetUserId else { return item }
                var copy = item
                copy.relation.nickname = clean.isEmpty ? nil : clean
                return copy
            }
            contactsItems = contactsItems.map(patch)
            connectionsItems = connectionsItems.map(patch)
            if let current = selectedUserProfile {
                selectedUserProfile = patch(current)
            }
        }
    }

    public func blockUser(targetUserId: String, block: Bool) {
        guard let viewerId = session?.userId else { return }
        Task {
            let res = await profileStore.setBlockOfflineFirst(
                viewerUserId: viewerId,
                targetUserId: targetUserId,
                block: block
            )
            if case .success(let resp) = res {
                if block {
                    contactsItems.removeAll { $0.userId == resp.targetProfile.userId }
                    connectionsItems.removeAll { $0.userId == resp.targetProfile.userId }
                    if !blockedUsers.contains(where: { $0.userId == resp.targetProfile.userId }) {
                        blockedUsers.insert(resp.targetProfile, at: 0)
                    }
                    if selectedUserProfile?.userId == resp.targetProfile.userId {
                        selectedUserProfile = nil
                    }
                    if activeChatPeer?.userId == resp.targetProfile.userId {
                        activeChatPeer = resp.targetProfile
                    }
                } else {
                    blockedUsers.removeAll { $0.userId == resp.targetProfile.userId }
                    applyUpdatedContact(resp.targetProfile)
                }
                profile = resp.ownerProfile
            }
        }
    }

    public func submitUserReport(targetUserId: String, reasonCode: String, details: String) {
        guard let viewerId = session?.userId else { return }
        Task {
            _ = await profileStore.submitReportOfflineFirst(
                viewerUserId: viewerId,
                targetUserId: targetUserId,
                reasonCode: reasonCode,
                details: details
            )
        }
    }

    private func applyUpdatedContact(_ updated: TelefamContactSummaryDto) {
        contactsItems = contactsItems.map { $0.userId == updated.userId ? updated : $0 }
        connectionsItems = connectionsItems.map { $0.userId == updated.userId ? updated : $0 }
        if selectedUserProfile?.userId == updated.userId {
            selectedUserProfile = updated
        }
        if activeChatPeer?.userId == updated.userId {
            activeChatPeer = updated
        }
    }

    private func prefetchContactMediaIds(_ mediaIds: [String]) async {
        let distinct = Array(Set(mediaIds)).filter { !$0.isEmpty && contactMediaDataById[$0] == nil }
        guard !distinct.isEmpty else { return }
        var downloaded: [String: Data] = [:]
        for id in distinct {
            if let data = await profileStore.loadDecryptedMediaData(mediaKey: id) {
                downloaded[id] = data
            }
        }
        if !downloaded.isEmpty {
            for (k, v) in downloaded {
                contactMediaDataById[k] = v
            }
        }
    }

    public func selectCountry(_ country: TelefamCountry) {
        selectedCountry = country
        errorMessage = nil
    }

    public func updatePhoneInput(_ raw: String) {
        let digitsOnly = String(raw.filter(\.isNumber).prefix(15))
        phoneInput = digitsOnly
        errorMessage = nil
    }

    public func updateOtpCode(_ raw: String) {
        let digitsOnly = String(raw.filter(\.isNumber).prefix(6))
        otpCode = digitsOnly
        errorMessage = nil
    }

    public func returnToPhoneEntry() {
        tickerTask?.cancel()
        step = .phoneEntry
        otpCode = ""
        errorMessage = nil
        isLoading = false
    }

    public func sendOtp() {
        let normalized = TelefamNativeBridge.normalizeE164(
            dialCode: selectedCountry.dialCode,
            nationalNumber: phoneInput
        )
        guard Self.isValidE164(normalized) else {
            errorMessage = TelefamErrorMapper.invalidPhoneMessage
            return
        }
        let displayPhone = Self.formatPhoneForDisplay(
            dialCode: selectedCountry.dialCode,
            nationalInput: phoneInput
        )
        Task {
            await requestOtpInternal(
                phoneE164: normalized,
                countryIso: selectedCountry.iso2,
                displayPhone: displayPhone,
                isResend: false
            )
        }
    }

    public func resendOtp() {
        guard cooldownRemainingSeconds <= 0, !isLoading, !activePhoneE164.isEmpty else {
            return
        }
        Task {
            await requestOtpInternal(
                phoneE164: activePhoneE164,
                countryIso: selectedCountry.iso2,
                displayPhone: formattedDisplayPhone,
                isResend: true
            )
        }
    }

    private func requestOtpInternal(
        phoneE164: String,
        countryIso: String,
        displayPhone: String,
        isResend: Bool
    ) async {
        if let persisted = await cooldownStore.load(phoneE164: phoneE164) {
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
            if nowMs < persisted.cooldownUntilEpochMs, isResend {
                let remaining = ((persisted.cooldownUntilEpochMs - nowMs) + 999) / 1000
                startCooldownTicker(
                    initialSeconds: remaining,
                    tierSeconds: persisted.currentTierSeconds,
                    attemptCount: persisted.sendAttemptCount
                )
                return
            }
        }

        isLoading = true
        errorMessage = nil
        let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
        let result = await authApi.sendOtp(
            phoneE164: phoneE164,
            countryIso: countryIso,
            deviceFpHash: fpHash
        )

        switch result {
        case .success(let data):
            let cooldownSec = max(
                TelefamNativeBridge.cooldownSecondsForAttempt(Int32(data.sendAttemptCount)),
                data.cooldownSeconds
            )
            await cooldownStore.save(
                phoneE164: phoneE164,
                sendAttemptCount: data.sendAttemptCount,
                cooldownUntilEpochMs: data.cooldownUntilEpochMs,
                currentTierSeconds: cooldownSec
            )
            step = .otpEntry
            activePhoneE164 = phoneE164
            formattedDisplayPhone = displayPhone
            challengeId = data.challengeId
            otpCode = ""
            isLoading = false
            errorMessage = nil
            startCooldownTicker(
                initialSeconds: cooldownSec,
                tierSeconds: cooldownSec,
                attemptCount: data.sendAttemptCount
            )

        case .failure(let err):
            switch err {
            case .cooldownActive(let remainingSeconds, _, let attemptCount, _):
                let tierSec = TelefamNativeBridge.cooldownSecondsForAttempt(Int32(attemptCount))
                let untilMs = Int64(Date().timeIntervalSince1970 * 1000) + (remainingSeconds * 1000)
                await cooldownStore.save(
                    phoneE164: phoneE164,
                    sendAttemptCount: attemptCount,
                    cooldownUntilEpochMs: untilMs,
                    currentTierSeconds: tierSec
                )
                step = .otpEntry
                activePhoneE164 = phoneE164
                formattedDisplayPhone = displayPhone
                isLoading = false
                errorMessage = nil
                startCooldownTicker(
                    initialSeconds: remainingSeconds,
                    tierSeconds: tierSec,
                    attemptCount: attemptCount
                )

            case .noInternet:
                isLoading = false
                errorMessage = TelefamErrorMapper.noInternetMessage

            case .unauthorized, .genericError, .serverCode:
                isLoading = false
                errorMessage = TelefamErrorMapper.genericErrorMessage
            }
        }
    }

    public func verifyOtp() {
        guard otpCode.count == 6, otpCode.allSatisfy(\.isNumber) else {
            errorMessage = TelefamErrorMapper.invalidOtpMessage
            return
        }

        Task {
            isLoading = true
            errorMessage = nil
            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let result = await authApi.verifyOtp(
                challengeId: challengeId,
                phoneE164: activePhoneE164,
                otpCode: otpCode,
                deviceFpHash: fpHash
            )

            switch result {
            case .success(let authSession):
                tickerTask?.cancel()
                await cooldownStore.clear()
                await sessionStorage.saveSession(authSession)
                let seeded = await profileStore.seedInitialProfile(session: authSession)
                let bundle = await profileStore.loadCachedSettings(userId: authSession.userId)
                isAddingAccountFlow = false
                savedAccounts = await sessionStorage.loadSavedAccounts()
                session = authSession
                profile = seeded
                privacySettings = bundle.privacy
                appearanceSettings = bundle.appearance
                notificationSettings = bundle.notifications
                contentPreferences = bundle.contentPreferences
                policyStatus = bundle.policyStatus
                problemTickets = await profileStore.loadCachedProblemTickets(userId: authSession.userId)
                activeHomeTab = .chats
                activeHomeOverlay = .none
                step = .authenticated
                isLoading = false
                errorMessage = nil
                if authSession.recoveredFromDeletion {
                    profileMessage = TelefamL10n.string("telefam_account_recovered_notice")
                }
                await resolveProfileMedia(seeded)
                let syncedBundle = await profileStore.refreshSettings(userId: authSession.userId)
                privacySettings = syncedBundle.privacy
                appearanceSettings = syncedBundle.appearance
                notificationSettings = syncedBundle.notifications
                contentPreferences = syncedBundle.contentPreferences
                policyStatus = syncedBundle.policyStatus
                savedAccounts = await sessionStorage.loadSavedAccounts()
                startPeriodicSessionRefreshLoop()
                await bootstrapChatAndRealtime(session: authSession)

            case .failure(let err):
                isLoading = false
                errorMessage = err.userMessage
            }
        }
    }

    public func continueWithApple() {
        Task {
            if !TelefamNetworkMonitor.shared.isConnected {
                errorMessage = TelefamErrorMapper.noInternetMessage
                return
            }
            isLoading = true
            errorMessage = nil

            let credResult = await appleCoordinator.requestIdentityToken()
            switch credResult {
            case .success(let identityToken):
                let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
                let apiRes = await authApi.authenticateWithApple(
                    identityToken: identityToken,
                    deviceFpHash: fpHash
                )
                switch apiRes {
                case .success(let authSession):
                    tickerTask?.cancel()
                    await sessionStorage.saveSession(authSession)
                    let seeded = await profileStore.seedInitialProfile(session: authSession)
                    let bundle = await profileStore.loadCachedSettings(userId: authSession.userId)
                    isAddingAccountFlow = false
                    savedAccounts = await sessionStorage.loadSavedAccounts()
                    session = authSession
                    profile = seeded
                    privacySettings = bundle.privacy
                    appearanceSettings = bundle.appearance
                    notificationSettings = bundle.notifications
                    contentPreferences = bundle.contentPreferences
                    policyStatus = bundle.policyStatus
                    problemTickets = await profileStore.loadCachedProblemTickets(userId: authSession.userId)
                    activeHomeTab = .chats
                    activeHomeOverlay = .none
                    step = .authenticated
                    isLoading = false
                    errorMessage = nil
                    if authSession.recoveredFromDeletion {
                        profileMessage = TelefamL10n.string("telefam_account_recovered_notice")
                    }
                    await resolveProfileMedia(seeded)
                    let syncedBundle = await profileStore.refreshSettings(userId: authSession.userId)
                    privacySettings = syncedBundle.privacy
                    appearanceSettings = syncedBundle.appearance
                    notificationSettings = syncedBundle.notifications
                    contentPreferences = syncedBundle.contentPreferences
                    policyStatus = syncedBundle.policyStatus
                    savedAccounts = await sessionStorage.loadSavedAccounts()
                    startPeriodicSessionRefreshLoop()
                    await bootstrapChatAndRealtime(session: authSession)

                case .failure(let err):
                    isLoading = false
                    errorMessage = err.userMessage
                }

            case .cancelled:
                isLoading = false

            case .unavailableOrFailed:
                isLoading = false
                errorMessage = TelefamErrorMapper.genericErrorMessage
            }
        }
    }

    public func signOut() {
        let current = session
        sessionRefreshLoopTask?.cancel()
        sessionRefreshLoopTask = nil
        peerTypingClearTask?.cancel()
        peerTypingClearTask = nil
        stickerSearchTask?.cancel()
        stickerSearchTask = nil
        Task {
            await wsClient.disconnect()
            if let current {
                await profileStore.clearProfileCache(userId: current.userId)
                await chatStore.clearChatCache(ownerUserId: current.userId)
            }
            await stickerStore.clearStickerCache()
            if let current, !current.sessionToken.isEmpty {
                let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
                await authApi.logout(
                    sessionToken: current.sessionToken,
                    deviceFpHash: fpHash,
                    refreshToken: current.refreshToken.isEmpty ? nil : current.refreshToken
                )
            }
            await sessionStorage.clearSession()
            let remainingAccounts = await sessionStorage.loadSavedAccounts()
            savedAccounts = remainingAccounts
            tickerTask?.cancel()
            resetRuntimeUiForAccountTransition(clearSavedNotice: true)
            stickerItems = []
            stickerCachedBytesById = [:]
            stickerSearchQuery = ""
            stickerCategory = "STICKER"
            hasMoreStickers = false
            stickerNextCursor = nil
            if let nextActive = await sessionStorage.loadSession() {
                await activateSwitchedAccountSession(nextActive)
            } else {
                isAddingAccountFlow = false
                step = .phoneEntry
            }
        }
    }

    private func startCooldownTicker(
        initialSeconds: Int64,
        tierSeconds: Int64,
        attemptCount: Int
    ) {
        tickerTask?.cancel()
        cooldownRemainingSeconds = max(0, initialSeconds)
        currentTierSeconds = tierSeconds
        sendAttemptCount = attemptCount

        guard initialSeconds > 0 else { return }
        tickerTask = Task { [weak self] in
            var remaining = initialSeconds
            while remaining > 0, !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 1_000_000_000)
                if Task.isCancelled { break }
                remaining -= 1
                self?.cooldownRemainingSeconds = remaining
            }
        }
    }

    public static func formatDuration(_ seconds: Int64) -> String {
        let safe = max(0, seconds)
        let hours = safe / 3600
        let minutes = (safe % 3600) / 60
        let secs = safe % 60
        if hours > 0 {
            return String(format: "%02d:%02d:%02d", hours, minutes, secs)
        }
        return String(format: "%02d:%02d", minutes, secs)
    }

    private static func formatPhoneForDisplay(dialCode: String, nationalInput: String) -> String {
        var clean = String(nationalInput.filter(\.isNumber))
        while clean.hasPrefix("0") {
            clean.removeFirst()
        }
        if clean.count >= 6 {
            let splitIndex = clean.index(clean.startIndex, offsetBy: 3)
            return "\(dialCode) \(clean[..<splitIndex]) \(clean[splitIndex...])"
        }
        return "\(dialCode) \(clean)"
    }

    private static func isValidE164(_ value: String) -> Bool {
        value.range(of: "^\\+[1-9]\\d{6,14}$", options: .regularExpression) != nil
    }
}
