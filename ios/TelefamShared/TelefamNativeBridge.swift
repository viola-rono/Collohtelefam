import Foundation
import Security
import TelefamCoreCpp

public struct TelefamNativeEnvelopeParts: Sendable {
    public let nonceB64: String
    public let ciphertextB64: String
    public let tagB64: String
}

public enum TelefamNativeBridge {

    public static func normalizeE164(dialCode: String, nationalNumber: String) -> String {
        guard let cStr = dialCode.withCString({ dialPtr in
            nationalNumber.withCString { natPtr in
                telefam_normalize_e164(dialPtr, natPtr)
            }
        }) else {
            return ""
        }
        defer { telefam_free_string(cStr) }
        return String(cString: cStr)
    }

    public static func computeDeviceFingerprint(canonicalSignals: String, appSalt: String) -> String {
        guard let cStr = canonicalSignals.withCString({ sigPtr in
            appSalt.withCString { saltPtr in
                telefam_compute_device_fingerprint(sigPtr, saltPtr)
            }
        }) else {
            return ""
        }
        defer { telefam_free_string(cStr) }
        return String(cString: cStr)
    }

    public static func cooldownSecondsForAttempt(_ sendAttemptCount: Int32) -> Int64 {
        telefam_cooldown_seconds_for_attempt(sendAttemptCount)
    }

    public static func encryptEnvelope(
        psk32: Data,
        aad: String,
        plaintext: String
    ) -> TelefamNativeEnvelopeParts? {
        var nonceBytes = [UInt8](repeating: 0, count: 12)
        let status = SecRandomCopyBytes(kSecRandomDefault, nonceBytes.count, &nonceBytes)
        guard status == errSecSuccess else { return nil }

        let env = psk32.withUnsafeBytes { pskRaw in
            nonceBytes.withUnsafeBufferPointer { nonceBuf in
                aad.withCString { aadPtr in
                    plaintext.withCString { ptPtr in
                        telefam_encrypt_envelope(
                            pskRaw.bindMemory(to: UInt8.self).baseAddress,
                            psk32.count,
                            nonceBuf.baseAddress,
                            nonceBytes.count,
                            aadPtr,
                            ptPtr
                        )
                    }
                }
            }
        }
        defer { telefam_free_envelope(env) }

        guard let noncePtr = env.nonce_b64,
              let ctPtr = env.ciphertext_b64,
              let tagPtr = env.tag_b64 else {
            return nil
        }
        return TelefamNativeEnvelopeParts(
            nonceB64: String(cString: noncePtr),
            ciphertextB64: String(cString: ctPtr),
            tagB64: String(cString: tagPtr)
        )
    }

    public static func decryptEnvelope(
        psk32: Data,
        nonceB64: String,
        aad: String,
        ciphertextB64: String,
        tagB64: String
    ) -> String? {
        let cStr = psk32.withUnsafeBytes { pskRaw in
            nonceB64.withCString { noncePtr in
                aad.withCString { aadPtr in
                    ciphertextB64.withCString { ctPtr in
                        tagB64.withCString { tagPtr in
                            telefam_decrypt_envelope(
                                pskRaw.bindMemory(to: UInt8.self).baseAddress,
                                psk32.count,
                                noncePtr,
                                aadPtr,
                                ctPtr,
                                tagPtr
                            )
                        }
                    }
                }
            }
        }
        guard let ptr = cStr else { return nil }
        defer { telefam_free_string(ptr) }
        return String(cString: ptr)
    }

    public static func hexToData(_ hex: String) -> Data? {
        let clean = hex.trimmingCharacters(in: .whitespacesAndNewlines)
        guard clean.count % 2 == 0, !clean.isEmpty else { return nil }
        var data = Data(capacity: clean.count / 2)
        var idx = clean.startIndex
        while idx < clean.endIndex {
            let nextIdx = clean.index(idx, offsetBy: 2)
            guard let byte = UInt8(clean[idx..<nextIdx], radix: 16) else { return nil }
            data.append(byte)
            idx = nextIdx
        }
        return data
    }

    public static func deriveBackupWrappingKey(secret: String, salt: Data, iterations: UInt32 = 10000) -> Data {
        var outKey = [UInt8](repeating: 0, count: 32)
        _ = secret.withCString { secretPtr in
            salt.withUnsafeBytes { saltRaw in
                telefam_derive_backup_wrapping_key(
                    secretPtr,
                    saltRaw.bindMemory(to: UInt8.self).baseAddress,
                    salt.count,
                    iterations,
                    &outKey
                )
            }
        }
        return Data(outKey)
    }

    public static func formatSafetyNumberBlocks(_ digits60: String) -> String {
        guard let cStr = digits60.withCString({ ptr in
            telefam_format_safety_number_blocks(ptr)
        }) else {
            return ""
        }
        defer { telefam_free_string(cStr) }
        return String(cString: cStr)
    }

    public static func computeStickerCacheDigest(stickerId: String, mediaUrl: String) -> String {
        guard let cStr = stickerId.withCString({ idPtr in
            mediaUrl.withCString { urlPtr in
                telefam_compute_sticker_cache_digest(idPtr, urlPtr)
            }
        }) else {
            return ""
        }
        defer { telefam_free_string(cStr) }
        return String(cString: cStr)
    }
}
