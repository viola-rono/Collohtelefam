import Foundation
import Network

public enum TelefamApiFailure: Error, Sendable {
    case noInternet(message: String)
    case cooldownActive(remainingSeconds: Int64, nextCooldownSeconds: Int64, attemptCount: Int, message: String)
    case unauthorized(message: String)
    case serverCode(code: String, message: String)
    case genericError(message: String)

    public var userMessage: String {
        switch self {
        case .noInternet(let msg),
             .cooldownActive(_, _, _, let msg),
             .unauthorized(let msg),
             .serverCode(_, let msg),
             .genericError(let msg):
            return msg
        }
    }
}

public final class TelefamNetworkMonitor: @unchecked Sendable {
    public static let shared = TelefamNetworkMonitor()

    private let monitor = NWPathMonitor()
    private let queue = DispatchQueue(label: "com.telefam.tele.app.network.monitor")
    private let lock = NSLock()
    private var currentSatisfied = true
    private var observers: [UUID: @Sendable (Bool) -> Void] = [:]

    private init() {
        monitor.pathUpdateHandler = { [weak self] path in
            guard let self else { return }
            let satisfied = (path.status == .satisfied)
            self.lock.lock()
            let changed = self.currentSatisfied != satisfied
            self.currentSatisfied = satisfied
            let callbacks = changed ? Array(self.observers.values) : []
            self.lock.unlock()
            if changed {
                for cb in callbacks {
                    cb(satisfied)
                }
            }
        }
        monitor.start(queue: queue)
    }

    public var isConnected: Bool {
        lock.lock()
        defer { lock.unlock() }
        return currentSatisfied
    }

    @discardableResult
    public func addObserver(_ callback: @escaping @Sendable (Bool) -> Void) -> UUID {
        let id = UUID()
        lock.lock()
        observers[id] = callback
        lock.unlock()
        return id
    }

    public func removeObserver(_ id: UUID) {
        lock.lock()
        observers.removeValue(forKey: id)
        lock.unlock()
    }
}

public enum TelefamL10n {
    public static func string(_ key: String) -> String {
        let mainVal = Bundle.main.localizedString(forKey: key, value: "__MISSING__", table: nil)
        if mainVal != "__MISSING__" && mainVal != key {
            return mainVal
        }
        #if SWIFT_PACKAGE
        let pkgVal = Bundle.module.localizedString(forKey: key, value: "__MISSING__", table: nil)
        if pkgVal != "__MISSING__" && pkgVal != key {
            return pkgVal
        }
        #endif
        return NSLocalizedString(key, comment: "")
    }
}

public enum TelefamErrorMapper {
    public static var noInternetMessage: String {
        TelefamL10n.string("telefam_error_no_internet")
    }

    public static var genericErrorMessage: String {
        TelefamL10n.string("telefam_error_generic")
    }

    public static var invalidPhoneMessage: String {
        TelefamL10n.string("telefam_error_invalid_phone")
    }

    public static var invalidOtpMessage: String {
        TelefamL10n.string("telefam_error_invalid_otp")
    }

    public static var invalidUsernameMessage: String {
        TelefamL10n.string("telefam_error_invalid_username")
    }

    public static func sanitize(_ error: Error) -> TelefamApiFailure {
        if !TelefamNetworkMonitor.shared.isConnected {
            return .noInternet(message: noInternetMessage)
        }
        if let urlError = error as? URLError {
            switch urlError.code {
            case .notConnectedToInternet, .networkConnectionLost, .dataNotAllowed:
                return .noInternet(message: noInternetMessage)
            default:
                return .genericError(message: genericErrorMessage)
            }
        }
        return .genericError(message: genericErrorMessage)
    }
}
