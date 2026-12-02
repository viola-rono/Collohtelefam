import Foundation
#if os(iOS)
import CoreTelephony
#endif

public enum TelefamCountrySignalSource: Hashable, Sendable {
    case carrierNetwork
    case hardwareMcc
    case timezone
    case deviceLocale
}

public enum TelefamCountryDetector {

    public static func detect() -> TelefamCountry {
        var candidates: [(String, TelefamCountrySignalSource)] = []

        #if os(iOS)
        let networkInfo = CTTelephonyNetworkInfo()
        if let providers = networkInfo.serviceSubscriberCellularProviders {
            for (_, carrier) in providers {
                if let iso = carrier.isoCountryCode {
                    addIfValid(iso, .carrierNetwork, &candidates)
                }
                if let mccStr = carrier.mobileCountryCode,
                   let mcc = Int(mccStr),
                   let mccIso = mccToIso2[mcc] {
                    addIfValid(mccIso, .hardwareMcc, &candidates)
                }
            }
        }
        #endif

        if let tzIso = ianaTimezoneToIso[TimeZone.current.identifier] {
            addIfValid(tzIso, .timezone, &candidates)
        }

        if let regionCode = Locale.current.region?.identifier {
            addIfValid(regionCode, .deviceLocale, &candidates)
        }
        for preferred in Locale.preferredLanguages {
            let loc = Locale(identifier: preferred)
            if let region = loc.region?.identifier {
                addIfValid(region, .deviceLocale, &candidates)
            }
        }

        return selectBestCandidate(candidates)
    }

    private static func selectBestCandidate(
        _ candidates: [(String, TelefamCountrySignalSource)]
    ) -> TelefamCountry {
        guard !candidates.isEmpty else {
            return TelefamCountries.findByIso(Locale.current.region?.identifier)
                ?? TelefamCountries.all[0]
        }

        func weight(_ src: TelefamCountrySignalSource) -> Int {
            switch src {
            case .carrierNetwork: return 50
            case .hardwareMcc: return 40
            case .timezone: return 30
            case .deviceLocale: return 20
            }
        }

        let grouped = Dictionary(grouping: candidates, by: { $0.0 })
        let winnerIso = grouped.max { lhs, rhs in
            let lScore = Set(lhs.value.map(\.1)).reduce(0) { $0 + weight($1) }
            let rScore = Set(rhs.value.map(\.1)).reduce(0) { $0 + weight($1) }
            return lScore < rScore
        }?.key

        return TelefamCountries.findByIso(winnerIso) ?? TelefamCountries.all[0]
    }

    private static func addIfValid(
        _ iso: String?,
        _ source: TelefamCountrySignalSource,
        _ out: inout [(String, TelefamCountrySignalSource)]
    ) {
        guard let clean = iso?.trimmingCharacters(in: .whitespacesAndNewlines).uppercased(),
              clean.count == 2,
              TelefamCountries.findByIso(clean) != nil else {
            return
        }
        out.append((clean, source))
    }

    private static let mccToIso2: [Int: String] = [
        202: "GR", 204: "NL", 206: "BE", 208: "FR", 214: "ES", 216: "HU", 218: "BA", 219: "HR",
        220: "RS", 222: "IT", 226: "RO", 228: "CH", 230: "CZ", 231: "SK", 232: "AT", 234: "GB",
        235: "GB", 238: "DK", 240: "SE", 242: "NO", 244: "FI", 246: "LT", 247: "LV", 248: "EE",
        250: "RU", 255: "UA", 260: "PL", 262: "DE", 268: "PT", 270: "LU", 272: "IE", 274: "IS",
        286: "TR", 302: "CA", 310: "US", 311: "US", 312: "US", 313: "US", 316: "US", 334: "MX",
        404: "IN", 405: "IN", 406: "IN", 410: "PK", 413: "LK", 420: "SA", 424: "AE", 425: "IL",
        427: "QA", 440: "JP", 441: "JP", 450: "KR", 452: "VN", 454: "HK", 460: "CN", 466: "TW",
        470: "BD", 502: "MY", 505: "AU", 510: "ID", 515: "PH", 520: "TH", 525: "SG", 530: "NZ",
        602: "EG", 603: "DZ", 604: "MA", 605: "TN", 620: "GH", 621: "NG", 635: "RW", 636: "ET",
        639: "KE", 640: "TZ", 641: "UG", 645: "ZM", 648: "ZW", 655: "ZA", 722: "AR", 724: "BR",
        730: "CL", 732: "CO", 716: "PE"
    ]

    private static let ianaTimezoneToIso: [String: String] = [
        "Africa/Nairobi": "KE", "Africa/Kampala": "UG", "Africa/Dar_es_Salaam": "TZ",
        "Africa/Kigali": "RW", "Africa/Lagos": "NG", "Africa/Johannesburg": "ZA",
        "Africa/Cairo": "EG", "Africa/Accra": "GH", "Africa/Addis_Ababa": "ET",
        "Africa/Casablanca": "MA", "Africa/Algiers": "DZ", "Africa/Tunis": "TN",
        "America/New_York": "US", "America/Chicago": "US", "America/Denver": "US",
        "America/Los_Angeles": "US", "America/Phoenix": "US", "America/Anchorage": "US",
        "Pacific/Honolulu": "US", "America/Toronto": "CA", "America/Vancouver": "CA",
        "America/Mexico_City": "MX", "America/Sao_Paulo": "BR", "America/Argentina/Buenos_Aires": "AR",
        "America/Bogota": "CO", "America/Lima": "PE", "America/Santiago": "CL",
        "Europe/London": "GB", "Europe/Dublin": "IE", "Europe/Paris": "FR",
        "Europe/Berlin": "DE", "Europe/Madrid": "ES", "Europe/Rome": "IT",
        "Europe/Amsterdam": "NL", "Europe/Brussels": "BE", "Europe/Zurich": "CH",
        "Europe/Stockholm": "SE", "Europe/Oslo": "NO", "Europe/Copenhagen": "DK",
        "Europe/Helsinki": "FI", "Europe/Warsaw": "PL", "Europe/Athens": "GR",
        "Europe/Istanbul": "TR", "Europe/Kyiv": "UA", "Europe/Moscow": "RU",
        "Asia/Dubai": "AE", "Asia/Riyadh": "SA", "Asia/Jerusalem": "IL",
        "Asia/Karachi": "PK", "Asia/Kolkata": "IN", "Asia/Calcutta": "IN",
        "Asia/Dhaka": "BD", "Asia/Bangkok": "TH", "Asia/Singapore": "SG",
        "Asia/Kuala_Lumpur": "MY", "Asia/Jakarta": "ID", "Asia/Manila": "PH",
        "Asia/Shanghai": "CN", "Asia/Hong_Kong": "HK", "Asia/Taipei": "TW",
        "Asia/Seoul": "KR", "Asia/Tokyo": "JP", "Australia/Sydney": "AU",
        "Australia/Melbourne": "AU", "Pacific/Auckland": "NZ"
    ]
}
