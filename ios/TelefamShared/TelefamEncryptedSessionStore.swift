import Foundation
import Security

public enum TelefamThemeMode: String, Sendable {
    case system
    case light
    case dark
}

public protocol TelefamSessionStorage: Sendable {
    func loadSession() async -> TelefamAuthSessionResponseDto?
    func saveSession(_ session: TelefamAuthSessionResponseDto) async
    func clearSession() async
    func loadSavedAccounts() async -> [TelefamSavedAccountSummaryDto]
    func switchActiveAccount(userId: String) async -> TelefamAuthSessionResponseDto?
    func removeSavedAccount(userId: String) async -> TelefamAuthSessionResponseDto?
    func updateSavedAccountProfile(userId: String, profile: TelefamUserProfileDto) async
    func beginAddAccountFlow() async
    func getSavedSessionForUser(userId: String) async -> TelefamAuthSessionResponseDto?
    func loadThemeMode() async -> TelefamThemeMode
    func saveThemeMode(_ mode: TelefamThemeMode) async
}

public actor TelefamEncryptedSessionStore: TelefamSessionStorage {
    private let keychainService = "com.telefam.tele.app.session"
    private let legacyAccountKey = "telefam_encrypted_session_v1"
    private let vaultAccountKey = "telefam_multi_account_vault_v1"
    private let themeDefaultsKey = "telefam_theme_mode"
    private let defaults: UserDefaults
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    public func loadSession() async -> TelefamAuthSessionResponseDto? {
        let vault = readVault()
        guard let activeId = vault.activeUserId else {
            return nil
        }
        return vault.sessionsByUserId[activeId]
    }

    public func saveSession(_ session: TelefamAuthSessionResponseDto) async {
        var vault = readVault()
        let existing = vault.sessionsByUserId[session.userId]
        let mergedProfile = session.profile ?? existing?.profile
        let merged = TelefamAuthSessionResponseDto(
            userId: session.userId,
            sessionToken: session.sessionToken,
            refreshToken: session.refreshToken,
            authMethod: session.authMethod,
            displayIdentifier: session.displayIdentifier,
            expiresAtEpochMs: session.expiresAtEpochMs,
            refreshExpiresAtEpochMs: session.refreshExpiresAtEpochMs,
            profile: mergedProfile,
            recoveredFromDeletion: session.recoveredFromDeletion
        )
        vault.activeUserId = session.userId
        vault.sessionsByUserId[session.userId] = merged
        vault.lastActiveByUserId[session.userId] = Int64(Date().timeIntervalSince1970 * 1000)
        writeVault(vault)
    }

    public func clearSession() async {
        var vault = readVault()
        if let activeId = vault.activeUserId {
            vault.sessionsByUserId.removeValue(forKey: activeId)
            vault.lastActiveByUserId.removeValue(forKey: activeId)
            vault.activeUserId = vault.lastActiveByUserId
                .sorted { $0.value > $1.value }
                .first?.key
            if vault.sessionsByUserId.isEmpty {
                deleteVault()
            } else {
                writeVault(vault)
            }
        }
    }

    public func loadSavedAccounts() async -> [TelefamSavedAccountSummaryDto] {
        let vault = readVault()
        return vault.sessionsByUserId.values.map { sess in
            let prof = sess.profile
            let name = prof?.displayName.trimmingCharacters(in: .whitespacesAndNewlines)
            let handle = prof?.username.trimmingCharacters(in: .whitespacesAndNewlines)
            return TelefamSavedAccountSummaryDto(
                userId: sess.userId,
                displayName: (name?.isEmpty == false) ? (name ?? "Telefam User") : "Telefam User",
                username: (handle?.isEmpty == false) ? (handle ?? sess.displayIdentifier) : sess.displayIdentifier,
                displayIdentifier: sess.displayIdentifier,
                authMethod: sess.authMethod,
                avatarMediaId: prof?.avatarMediaId,
                lastActiveEpochMs: vault.lastActiveByUserId[sess.userId] ?? 0
            )
        }
        .sorted { lhs, rhs in
            if lhs.userId == vault.activeUserId { return true }
            if rhs.userId == vault.activeUserId { return false }
            return lhs.lastActiveEpochMs > rhs.lastActiveEpochMs
        }
    }

    public func switchActiveAccount(userId: String) async -> TelefamAuthSessionResponseDto? {
        var vault = readVault()
        guard let target = vault.sessionsByUserId[userId] else {
            return nil
        }
        vault.activeUserId = userId
        vault.lastActiveByUserId[userId] = Int64(Date().timeIntervalSince1970 * 1000)
        writeVault(vault)
        return target
    }

    public func removeSavedAccount(userId: String) async -> TelefamAuthSessionResponseDto? {
        var vault = readVault()
        vault.sessionsByUserId.removeValue(forKey: userId)
        vault.lastActiveByUserId.removeValue(forKey: userId)
        if vault.activeUserId == userId {
            vault.activeUserId = vault.lastActiveByUserId
                .sorted { $0.value > $1.value }
                .first?.key
        }
        if vault.sessionsByUserId.isEmpty {
            deleteVault()
            return nil
        }
        writeVault(vault)
        if let activeId = vault.activeUserId {
            return vault.sessionsByUserId[activeId]
        }
        return nil
    }

    public func updateSavedAccountProfile(userId: String, profile: TelefamUserProfileDto) async {
        var vault = readVault()
        guard let existing = vault.sessionsByUserId[userId] else { return }
        vault.sessionsByUserId[userId] = TelefamAuthSessionResponseDto(
            userId: existing.userId,
            sessionToken: existing.sessionToken,
            refreshToken: existing.refreshToken,
            authMethod: existing.authMethod,
            displayIdentifier: existing.displayIdentifier,
            expiresAtEpochMs: existing.expiresAtEpochMs,
            refreshExpiresAtEpochMs: existing.refreshExpiresAtEpochMs,
            profile: profile,
            recoveredFromDeletion: existing.recoveredFromDeletion
        )
        writeVault(vault)
    }

    public func beginAddAccountFlow() async {
        var vault = readVault()
        vault.activeUserId = nil
        writeVault(vault)
    }

    public func getSavedSessionForUser(userId: String) async -> TelefamAuthSessionResponseDto? {
        readVault().sessionsByUserId[userId]
    }

    public func loadThemeMode() async -> TelefamThemeMode {
        guard let raw = defaults.string(forKey: themeDefaultsKey),
              let parsed = TelefamThemeMode(rawValue: raw) else {
            return .system
        }
        return parsed
    }

    public func saveThemeMode(_ mode: TelefamThemeMode) async {
        defaults.set(mode.rawValue, forKey: themeDefaultsKey)
    }

    private func readVault() -> TelefamMultiAccountVaultDto {
        if let data = readKeychainData(account: vaultAccountKey),
           let vault = try? decoder.decode(TelefamMultiAccountVaultDto.self, from: data) {
            return vault
        }
        // Migrate legacy single-account session if present
        if let legacyData = readKeychainData(account: legacyAccountKey),
           let legacySession = try? decoder.decode(TelefamAuthSessionResponseDto.self, from: legacyData) {
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
            let migrated = TelefamMultiAccountVaultDto(
                activeUserId: legacySession.userId,
                sessionsByUserId: [legacySession.userId: legacySession],
                lastActiveByUserId: [legacySession.userId: nowMs]
            )
            writeVault(migrated)
            deleteKeychainItem(account: legacyAccountKey)
            return migrated
        }
        return TelefamMultiAccountVaultDto()
    }

    private func writeVault(_ vault: TelefamMultiAccountVaultDto) {
        guard let data = try? encoder.encode(vault) else { return }
        writeKeychainData(data, account: vaultAccountKey)
    }

    private func deleteVault() {
        deleteKeychainItem(account: vaultAccountKey)
        deleteKeychainItem(account: legacyAccountKey)
    }

    private func readKeychainData(account: String) -> Data? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: account,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        guard status == errSecSuccess, let data = item as? Data else {
            return nil
        }
        return data
    }

    private func writeKeychainData(_ data: Data, account: String) {
        let searchQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: account
        ]
        let attributes: [String: Any] = [
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        let updateStatus = SecItemUpdate(searchQuery as CFDictionary, attributes as CFDictionary)
        if updateStatus == errSecItemNotFound {
            var addQuery = searchQuery
            addQuery[kSecValueData as String] = data
            addQuery[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            SecItemAdd(addQuery as CFDictionary, nil)
        }
    }

    private func deleteKeychainItem(account: String) {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: account
        ]
        SecItemDelete(query as CFDictionary)
    }
}

public enum TelefamSessionRefreshOutcome: Sendable {
    case valid(TelefamAuthSessionResponseDto)
    case unauthorized
    case transientFailure
}

/// Serializes refresh-token rotation per user across ViewModel, ProfileStore, ChatStore,
/// and foreground resume so concurrent callers never reuse a rotated refresh token.
public actor TelefamSessionRefreshCoordinator {
    public static let shared = TelefamSessionRefreshCoordinator()

    private var inFlightTasks: [String: Task<TelefamSessionRefreshOutcome, Never>] = [:]
    private var observers: [UUID: @Sendable (TelefamAuthSessionResponseDto) -> Void] = [:]

    public init() {}

    public func addSessionUpdateObserver(_ observer: @escaping @Sendable (TelefamAuthSessionResponseDto) -> Void) -> UUID {
        let id = UUID()
        observers[id] = observer
        return id
    }

    public func removeSessionUpdateObserver(_ id: UUID) {
        observers.removeValue(forKey: id)
    }

    public func ensureValidAccessToken(
        sessionStorage: TelefamSessionStorage,
        authApi: TelefamAuthApi
    ) async -> TelefamSessionRefreshOutcome {
        guard let initial = await sessionStorage.loadSession() else {
            return .unauthorized
        }
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        if initial.refreshToken.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            return initial.expiresAtEpochMs > nowMs ? .valid(initial) : .unauthorized
        }
        if nowMs + 120_000 < initial.expiresAtEpochMs {
            return .valid(initial)
        }
        return await coalesceRefresh(
            userId: initial.userId,
            sessionStorage: sessionStorage,
            authApi: authApi,
            failedAccessToken: nil
        )
    }

    public func forceRefreshSession(
        sessionStorage: TelefamSessionStorage,
        authApi: TelefamAuthApi,
        failedAccessToken: String?
    ) async -> TelefamSessionRefreshOutcome {
        guard let initial = await sessionStorage.loadSession() else {
            return .unauthorized
        }
        return await coalesceRefresh(
            userId: initial.userId,
            sessionStorage: sessionStorage,
            authApi: authApi,
            failedAccessToken: failedAccessToken
        )
    }

    private func coalesceRefresh(
        userId: String,
        sessionStorage: TelefamSessionStorage,
        authApi: TelefamAuthApi,
        failedAccessToken: String?
    ) async -> TelefamSessionRefreshOutcome {
        if let existing = inFlightTasks[userId] {
            return await existing.value
        }

        let task = Task<TelefamSessionRefreshOutcome, Never> {
            guard let latest = await sessionStorage.loadSession() else {
                return .unauthorized
            }
            let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
            if let failedAccessToken, !failedAccessToken.isEmpty,
               latest.sessionToken != failedAccessToken,
               nowMs + 30_000 < latest.expiresAtEpochMs {
                return .valid(latest)
            }
            if failedAccessToken == nil && nowMs + 120_000 < latest.expiresAtEpochMs {
                return .valid(latest)
            }
            if latest.refreshToken.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                return failedAccessToken == nil ? .unauthorized : .transientFailure
            }

            let fpHash = TelefamFingerprintProvider.deviceFingerprintHash()
            let res = await authApi.refreshSession(refreshToken: latest.refreshToken, deviceFpHash: fpHash)
            switch res {
            case .success(let rotated):
                await sessionStorage.saveSession(rotated)
                return .valid(rotated)
            case .failure(let err):
                if case .unauthorized = err {
                    return .unauthorized
                }
                return .transientFailure
            }
        }

        inFlightTasks[userId] = task
        let outcome = await task.value
        inFlightTasks.removeValue(forKey: userId)
        if case .valid(let rotated) = outcome {
            let currentObservers = Array(observers.values)
            for cb in currentObservers {
                cb(rotated)
            }
        }
        return outcome
    }
}
