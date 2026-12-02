import Foundation

public struct TelefamPersistedCooldown: Sendable {
    public let phoneE164: String
    public let sendAttemptCount: Int
    public let cooldownUntilEpochMs: Int64
    public let currentTierSeconds: Int64
}

public actor TelefamCooldownStore {
    private let defaults: UserDefaults
    private let phoneKey = "telefam_cooldown_phone"
    private let countKey = "telefam_cooldown_send_count"
    private let untilKey = "telefam_cooldown_until_ms"
    private let tierKey = "telefam_cooldown_tier_sec"
    private let windowResetKey = "telefam_cooldown_window_reset_ms"

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    public func load(phoneE164: String) -> TelefamPersistedCooldown? {
        guard let storedPhone = defaults.string(forKey: phoneKey),
              storedPhone == phoneE164 else {
            return nil
        }
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let resetAt = Int64(defaults.object(forKey: windowResetKey) as? Int64 ?? 0)
        if nowMs > resetAt {
            return nil
        }
        let count = defaults.integer(forKey: countKey)
        let untilMs = Int64(defaults.object(forKey: untilKey) as? Int64 ?? 0)
        let tierSec = Int64(defaults.object(forKey: tierKey) as? Int64 ?? 60)
        return TelefamPersistedCooldown(
            phoneE164: storedPhone,
            sendAttemptCount: count,
            cooldownUntilEpochMs: untilMs,
            currentTierSeconds: tierSec
        )
    }

    public func save(
        phoneE164: String,
        sendAttemptCount: Int,
        cooldownUntilEpochMs: Int64,
        currentTierSeconds: Int64
    ) {
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let resetWindowMs = max(nowMs + 24 * 60 * 60 * 1000, cooldownUntilEpochMs + 3_600_000)
        defaults.set(phoneE164, forKey: phoneKey)
        defaults.set(sendAttemptCount, forKey: countKey)
        defaults.set(cooldownUntilEpochMs, forKey: untilKey)
        defaults.set(currentTierSeconds, forKey: tierKey)
        defaults.set(resetWindowMs, forKey: windowResetKey)
    }

    public func clear() {
        defaults.removeObject(forKey: phoneKey)
        defaults.removeObject(forKey: countKey)
        defaults.removeObject(forKey: untilKey)
        defaults.removeObject(forKey: tierKey)
        defaults.removeObject(forKey: windowResetKey)
    }
}
