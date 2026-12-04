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
    func loadThemeMode() async -> TelefamThemeMode
    func saveThemeMode(_ mode: TelefamThemeMode) async
}

public actor TelefamEncryptedSessionStore: TelefamSessionStorage {
    private let keychainService = "com.telefam.tele.app.session"
    private let keychainAccount = "telefam_encrypted_session_v1"
    private let themeDefaultsKey = "telefam_theme_mode"
    private let defaults: UserDefaults
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    public func loadSession() async -> TelefamAuthSessionResponseDto? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        guard status == errSecSuccess, let data = item as? Data else {
            return nil
        }
        return try? decoder.decode(TelefamAuthSessionResponseDto.self, from: data)
    }

    public func saveSession(_ session: TelefamAuthSessionResponseDto) async {
        guard let data = try? encoder.encode(session) else { return }

        let searchQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount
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

    public func clearSession() async {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount
        ]
        SecItemDelete(query as CFDictionary)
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
