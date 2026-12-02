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
