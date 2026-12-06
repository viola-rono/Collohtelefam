import Foundation

public enum TelefamGenderOption: String, CaseIterable, Sendable, Identifiable {
    case unspecified = "UNSPECIFIED"
    case female = "FEMALE"
    case male = "MALE"
    case nonBinary = "NON_BINARY"
    case other = "OTHER"

    public var id: String { rawValue }

    public var localizationKey: String {
        switch self {
        case .unspecified: return "telefam_gender_unspecified"
        case .female: return "telefam_gender_female"
        case .male: return "telefam_gender_male"
        case .nonBinary: return "telefam_gender_non_binary"
        case .other: return "telefam_gender_other"
        }
    }

    public static func fromWire(_ raw: String?) -> TelefamGenderOption {
        guard let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased(),
              let match = TelefamGenderOption(rawValue: trimmed) else {
            return .unspecified
        }
        return match
    }
}

public enum TelefamClientProfileSanitizer {
    private static func isUnsafeControlOrBidi(_ scalar: UnicodeScalar) -> Bool {
        let v = scalar.value
        if v == 0x0000 || v == 0x007F { return true }
        if v < 0x0020 && v != 0x000A { return true }
        if (0x202A...0x202E).contains(v) || (0x2066...0x2069).contains(v) { return true }
        return false
    }

    private static func stripHtmlTags(_ raw: String) -> String {
        raw.replacingOccurrences(of: "<[^>]*>", with: "", options: .regularExpression)
    }

    public static func sanitizeDisplayName(_ raw: String) -> String {
        let stripped = stripHtmlTags(raw)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 60 { break }
            if scalar.value != 0x000A && scalar.value != 0x000D && !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        let collapsed = String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "[ \\t]{2,}", with: " ", options: .regularExpression)
        return collapsed.isEmpty ? "Telefam User" : collapsed
    }

    public static func sanitizeUsernameDraft(_ raw: String) -> String {
        var cleaned = raw.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if cleaned.hasPrefix("@") {
            cleaned.removeFirst()
        }
        let filtered = cleaned.unicodeScalars.filter { s in
            let v = s.value
            return (v >= 97 && v <= 122) || (v >= 48 && v <= 57) || v == 95
        }
        return String(String.UnicodeScalarView(filtered).prefix(20))
    }

    public static func isValidUsername(_ username: String) -> Bool {
        var candidate = username.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if candidate.hasPrefix("@") {
            candidate.removeFirst()
        }
        return candidate.range(of: "^[a-z0-9_]{3,20}$", options: .regularExpression) != nil
    }

    public static func sanitizeBio(_ raw: String) -> String {
        let normalizedNewlines = raw
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let stripped = stripHtmlTags(normalizedNewlines)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 160 { break }
            if !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "\\n{3,}", with: "\n\n", options: .regularExpression)
    }

    public static func sanitizeCountryIso(_ raw: String?) -> String? {
        guard let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased(),
              trimmed.count == 2,
              trimmed.unicodeScalars.allSatisfy({ $0.value >= 65 && $0.value <= 90 }) else {
            return nil
        }
        return trimmed
    }

    public static func sanitizeNickname(_ raw: String) -> String {
        let stripped = stripHtmlTags(raw)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 40 { break }
            if scalar.value != 0x000A && scalar.value != 0x000D && !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "[ \\t]{2,}", with: " ", options: .regularExpression)
    }

    public static func sanitizeReportReason(_ raw: String) -> String {
        let clean = raw.trimmingCharacters(in: .whitespacesAndNewlines).uppercased()
        switch clean {
        case "SPAM", "SPAM_BOT":
            return "SPAM_BOT"
        case "SCAM", "FRAUD", "SCAM_FRAUD":
            return "SCAM_FRAUD"
        case "HARASSMENT", "IMPERSONATION", "INAPPROPRIATE", "OTHER":
            return clean
        default:
            return "OTHER"
        }
    }

    public static func sanitizeReportDetails(_ raw: String) -> String {
        let normalizedNewlines = raw
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let stripped = stripHtmlTags(normalizedNewlines)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 400 { break }
            if !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "\\n{3,}", with: "\n\n", options: .regularExpression)
    }

    public static func matchesContactQuery(
        displayName: String,
        username: String,
        nickname: String?,
        countryIso: String?,
        rawQuery: String
    ) -> Bool {
        let q = rawQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if q.isEmpty { return true }
        let handleQuery = q.hasPrefix("@") ? String(q.dropFirst()) : q
        if displayName.lowercased().contains(q) { return true }
        if !handleQuery.isEmpty && username.lowercased().contains(handleQuery) { return true }
        if let nick = nickname, nick.lowercased().contains(q) { return true }
        if let iso = countryIso?.trimmingCharacters(in: .whitespacesAndNewlines), !iso.isEmpty {
            if iso.lowercased() == q { return true }
            if let countryName = TelefamCountries.findByIso(iso)?.name.lowercased(),
               countryName.contains(q) {
                return true
            }
        }
        return false
    }

    public static func sanitizePrivacyAudience(_ raw: String?) -> String {
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased() ?? "ANYONE"
        switch trimmed {
        case "NOBODY":
            return "NOBODY"
        case "CONTACTS":
            return "CONTACTS"
        default:
            return "ANYONE"
        }
    }

    public static func sanitizePrivacySettings(_ settings: TelefamPrivacySettingsDto) -> TelefamPrivacySettingsDto {
        TelefamPrivacySettingsDto(
            whoCanScreenshot: sanitizePrivacyAudience(settings.whoCanScreenshot),
            onlineIndicators: sanitizePrivacyAudience(settings.onlineIndicators),
            typingIndicators: sanitizePrivacyAudience(settings.typingIndicators),
            readReceipt: settings.readReceipt,
            forwardMessage: sanitizePrivacyAudience(settings.forwardMessage),
            copyMessage: sanitizePrivacyAudience(settings.copyMessage),
            saveMedia: sanitizePrivacyAudience(settings.saveMedia),
            messageRequest: settings.messageRequest,
            allowCalls: sanitizePrivacyAudience(settings.allowCalls),
            privateAccount: settings.privateAccount,
            activityStatus: settings.activityStatus,
            whoCanSeeVideos: sanitizePrivacyAudience(settings.whoCanSeeVideos),
            whoCanSeeLikes: sanitizePrivacyAudience(settings.whoCanSeeLikes),
            whoCanComment: sanitizePrivacyAudience(settings.whoCanComment),
            whoCanSeeFollowing: sanitizePrivacyAudience(settings.whoCanSeeFollowing),
            whoCanMention: sanitizePrivacyAudience(settings.whoCanMention),
            settingsVersion: settings.settingsVersion,
            updatedAtEpochMs: settings.updatedAtEpochMs
        )
    }

    public static func sanitizeVideoQuality(_ raw: String?) -> String {
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased() ?? "AUTO"
        switch trimmed {
        case "HIGH", "DATA_SAVER":
            return trimmed
        default:
            return "AUTO"
        }
    }

    public static func sanitizePreferredLanguage(_ raw: String?) -> String {
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() ?? "en"
        switch trimmed {
        case "en", "es", "fr", "de", "ar", "hi", "pt", "zh", "it":
            return trimmed
        default:
            return "en"
        }
    }

    public static func sanitizeTicketCategory(_ raw: String?) -> String {
        let trimmed = raw?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased() ?? "BUG"
        switch trimmed {
        case "BUG", "ACCOUNT", "PRIVACY", "ABUSE", "FEATURE", "OTHER":
            return trimmed
        default:
            return "OTHER"
        }
    }

    public static func sanitizeTicketSubject(_ raw: String) -> String {
        let stripped = stripHtmlTags(raw)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 120 { break }
            if scalar.value != 0x000A && scalar.value != 0x000D && !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "[ \\t]{2,}", with: " ", options: .regularExpression)
    }

    public static func sanitizeTicketDescription(_ raw: String) -> String {
        let normalizedNewlines = raw
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let stripped = stripHtmlTags(normalizedNewlines)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 1000 { break }
            if !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "\\n{4,}", with: "\n\n\n", options: .regularExpression)
    }

    public static func sanitizeThemeId(_ raw: String?) -> String {
        let candidate = raw?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() ?? "classic_crimson"
        return TelefamThemesCatalog.allowedThemeIds.contains(candidate) ? candidate : "classic_crimson"
    }

    public static func sanitizeBubbleColorId(_ raw: String?) -> String {
        let candidate = raw?.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() ?? "crimson_classic"
        return TelefamThemesCatalog.allowedBubbleColorIds.contains(candidate) ? candidate : "crimson_classic"
    }

    public static func sanitizeChatMessageText(_ raw: String) -> String {
        let normalizedNewlines = raw
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let stripped = stripHtmlTags(normalizedNewlines)
        var scalars = String.UnicodeScalarView()
        var count = 0
        for scalar in stripped.unicodeScalars {
            if count >= 2000 { break }
            if !isUnsafeControlOrBidi(scalar) {
                scalars.append(scalar)
                count += 1
            }
        }
        return String(scalars)
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "\\n{4,}", with: "\n\n\n", options: .regularExpression)
    }

    public static func sanitizeDisappearingTtl(_ rawSeconds: Int64) -> Int64 {
        let allowed: Set<Int64> = [0, 30, 86_400, 604_800, 2_592_000]
        return allowed.contains(rawSeconds) ? rawSeconds : 0
    }

    public static func extractFirstHttpUrl(_ raw: String) -> String? {
        guard let regex = try? NSRegularExpression(pattern: "https?://[^\\s<>\"']+", options: [.caseInsensitive]) else {
            return nil
        }
        let nsRange = NSRange(raw.startIndex..<raw.endIndex, in: raw)
        guard let match = regex.firstMatch(in: raw, options: [], range: nsRange),
              let range = Range(match.range, in: raw) else {
            return nil
        }
        return String(raw[range])
    }
}


