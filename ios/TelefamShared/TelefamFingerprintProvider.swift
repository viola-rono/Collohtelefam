import Foundation
import Security
#if os(iOS)
import UIKit
#elseif os(watchOS)
import WatchKit
#endif

public enum TelefamFingerprintProvider {
    private static let keychainService = "com.telefam.tele.app.security"
    private static let keychainAccount = "telefam_install_salt"

    public static func deviceFingerprintHash() -> String {
        let salt = getOrCreateInstallSalt()
        let model: String
        let systemVersion: String
        #if os(iOS)
        model = UIDevice.current.model
        systemVersion = UIDevice.current.systemVersion
        #elseif os(watchOS)
        model = WKInterfaceDevice.current().model
        systemVersion = WKInterfaceDevice.current().systemVersion
        #else
        model = "Apple"
        systemVersion = ProcessInfo.processInfo.operatingSystemVersionString
        #endif

        let signals = [
            "platform=Apple",
            "model=\(model)",
            "os=\(systemVersion)",
            "cpus=\(ProcessInfo.processInfo.processorCount)",
            "locale=\(Locale.current.identifier)",
            "bundle=\(Bundle.main.bundleIdentifier ?? "com.telefam.tele.app")"
        ].joined(separator: "|")

        return TelefamNativeBridge.computeDeviceFingerprint(
            canonicalSignals: signals,
            appSalt: salt
        )
    }

    private static func getOrCreateInstallSalt() -> String {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]

        var item: CFTypeRef?
        if SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
           let data = item as? Data,
           let existing = String(data: data, encoding: .utf8),
           !existing.isEmpty {
            return existing
        }

        let generated = UUID().uuidString
        if let data = generated.data(using: .utf8) {
            let addQuery: [String: Any] = [
                kSecClass as String: kSecClassGenericPassword,
                kSecAttrService as String: keychainService,
                kSecAttrAccount as String: keychainAccount,
                kSecValueData as String: data,
                kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            ]
            SecItemAdd(addQuery as CFDictionary, nil)
        }
        return generated
    }
}
