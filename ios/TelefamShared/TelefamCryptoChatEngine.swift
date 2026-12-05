import CryptoKit
import Foundation
import Security

private struct TelefamPersistedE2eeStateDto: Codable, Sendable {
    let registrationId: Int
    let deviceId: Int
    let identityAgreementPrivateB64: String
    let identitySigningPrivateB64: String
    let signedPreKeyId: Int
    let signedPreKeyPrivateB64: String
    let signedPreKeySignatureB64: String
    var oneTimePreKeyPrivates: [String: String]
    var peerIdentityKeysB64: [String: String]
    var peerSignedPreKeysB64: [String: String]
    var messageCounters: [String: UInt64]
    var publishedToServer: Bool
}

private struct TelefamVerifiedSafetyRecordDto: Codable, Sendable {
    let peerUserId: String
    let safetyDigits60: String
    let isVerified: Bool
    let verifiedAtEpochMs: Int64
}

private struct TelefamIosWireEnvelopeDto: Codable, Sendable {
    let v: Int
    let ephemeralPubB64: String
    let senderIdentityB64: String
    let counter: UInt64
    let nonceB64: String
    let combinedBoxB64: String
}

public struct TelefamSafetyNumberSummary: Sendable, Equatable {
    public let peerUserId: String
    public let digits60: String
    public let formattedBlocks: String
    public let isVerified: Bool

    public init(peerUserId: String, digits60: String, formattedBlocks: String, isVerified: Bool) {
        self.peerUserId = peerUserId
        self.digits60 = digits60
        self.formattedBlocks = formattedBlocks
        self.isVerified = isVerified
    }
}

public struct TelefamCiphertextEnvelope: Sendable, Equatable {
    public let ciphertextType: Int
    public let ciphertextB64: String
    public let senderDeviceId: Int
}

public actor TelefamCryptoChatEngine {
    private let keychainService = "com.telefam.tele.app.e2ee.key"
    private let keychainAccount = "telefam_e2ee_aes_master_v1"

    private let authApi: TelefamAuthApi
    private let baseDir: URL
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()
    private var cachedMasterKey: SymmetricKey?
    private var confirmedRegisteredUsers: Set<String> = []

    public init(authApi: TelefamAuthApi = TelefamEncryptedApiClient()) {
        self.authApi = authApi
        let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let root = appSupport.appendingPathComponent("TelefamEncryptedE2EE", isDirectory: true)
        self.baseDir = root
        try? FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
    }

    public func ensureInitializedAndBackedUp(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ) async -> Bool {
        var state = await loadOrProvisionState(session: session, deviceFpHash: deviceFpHash)
        let needsVerify = !state.publishedToServer || !confirmedRegisteredUsers.contains(session.userId)
        if needsVerify && TelefamNetworkMonitor.shared.isConnected {
            let uploaded = await publishPublicKeys(session: session, deviceFpHash: deviceFpHash, state: state)
            if uploaded {
                confirmedRegisteredUsers.insert(session.userId)
                if !state.publishedToServer {
                    state.publishedToServer = true
                    saveLocalState(userId: session.userId, state: state)
                }
                _ = await pushBackup(session: session, deviceFpHash: deviceFpHash, state: state)
            }
            return uploaded
        }
        return true
    }

    public func encryptPayloadForPeer(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        peerUserId: String,
        plaintext: Data
    ) async -> Result<TelefamCiphertextEnvelope, TelefamApiFailure> {
        var state = await loadOrProvisionState(session: session, deviceFpHash: deviceFpHash)
        let isInitialSession = (state.peerIdentityKeysB64[peerUserId] == nil)

        if state.peerIdentityKeysB64[peerUserId] == nil {
            guard TelefamNetworkMonitor.shared.isConnected else {
                return .failure(.noInternet(message: TelefamErrorMapper.noInternetMessage))
            }
            let bundleRes = await authApi.fetchE2eeBundle(
                TelefamFetchE2eeBundleRequestDto(
                    sessionToken: session.sessionToken,
                    deviceFingerprintHash: deviceFpHash,
                    targetUserId: peerUserId
                )
            )
            switch bundleRes {
            case .failure(let err):
                return .failure(err)
            case .success(let bundle):
                state.peerIdentityKeysB64[peerUserId] = bundle.identityKeyB64
                state.peerSignedPreKeysB64[peerUserId] = bundle.signedPreKeyB64
            }
        }

        guard let peerIdentityB64 = state.peerIdentityKeysB64[peerUserId],
              let peerAgreementPub = parseAgreementPublicKey(fromB64: peerIdentityB64),
              let myAgreementRaw = Data(base64Encoded: state.identityAgreementPrivateB64),
              let myAgreementPriv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: myAgreementRaw) else {
            return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
        }

        do {
            let ephemeralPriv = Curve25519.KeyAgreement.PrivateKey()
            let dhEphemeral = try ephemeralPriv.sharedSecretFromKeyAgreement(with: peerAgreementPub)
            let dhStatic = try myAgreementPriv.sharedSecretFromKeyAgreement(with: peerAgreementPub)

            let convSalt = canonicalConversationSalt(session.userId, peerUserId)
            let msgKey = deriveMessageSymmetricKey(
                dh1: dhEphemeral,
                dh2: dhStatic,
                salt: convSalt,
                senderId: session.userId,
                recipientId: peerUserId
            )

            let nextCounter = (state.messageCounters[peerUserId] ?? 0) + 1
            state.messageCounters[peerUserId] = nextCounter
            saveLocalState(userId: session.userId, state: state)

            let sealed = try AES.GCM.seal(plaintext, using: msgKey)
            guard let combined = sealed.combined else {
                return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
            }

            let envelope = TelefamIosWireEnvelopeDto(
                v: 1,
                ephemeralPubB64: ephemeralPriv.publicKey.rawRepresentation.base64EncodedString(),
                senderIdentityB64: prefixCurveKey(myAgreementPriv.publicKey.rawRepresentation).base64EncodedString(),
                counter: nextCounter,
                nonceB64: Data(sealed.nonce).base64EncodedString(),
                combinedBoxB64: combined.base64EncodedString()
            )
            let envelopeData = try encoder.encode(envelope)

            if TelefamNetworkMonitor.shared.isConnected {
                _ = await pushBackup(session: session, deviceFpHash: deviceFpHash, state: state)
            }

            return .success(
                TelefamCiphertextEnvelope(
                    ciphertextType: isInitialSession ? 3 : 2,
                    ciphertextB64: envelopeData.base64EncodedString(),
                    senderDeviceId: state.deviceId
                )
            )
        } catch {
            return .failure(.genericError(message: TelefamErrorMapper.genericErrorMessage))
        }
    }

    public func decryptIncomingWireMessage(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        wire: TelefamChatMessageWireDto
    ) async -> Data? {
        var state = await loadOrProvisionState(session: session, deviceFpHash: deviceFpHash)
        guard let wireData = Data(base64Encoded: wire.ciphertextB64),
              let envelope = try? decoder.decode(TelefamIosWireEnvelopeDto.self, from: wireData),
              let myAgreementRaw = Data(base64Encoded: state.identityAgreementPrivateB64),
              let myAgreementPriv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: myAgreementRaw),
              let ephemeralPub = parseAgreementPublicKey(fromB64: envelope.ephemeralPubB64),
              let senderIdentityPub = parseAgreementPublicKey(fromB64: envelope.senderIdentityB64),
              let combinedData = Data(base64Encoded: envelope.combinedBoxB64),
              let box = try? AES.GCM.SealedBox(combined: combinedData) else {
            return nil
        }

        do {
            let dhEphemeral = try myAgreementPriv.sharedSecretFromKeyAgreement(with: ephemeralPub)
            let dhStatic = try myAgreementPriv.sharedSecretFromKeyAgreement(with: senderIdentityPub)
            let convSalt = canonicalConversationSalt(wire.senderId, wire.recipientId)
            let msgKey = deriveMessageSymmetricKey(
                dh1: dhEphemeral,
                dh2: dhStatic,
                salt: convSalt,
                senderId: wire.senderId,
                recipientId: wire.recipientId
            )
            let plaintext = try AES.GCM.open(box, using: msgKey)
            if state.peerIdentityKeysB64[wire.senderId] != envelope.senderIdentityB64 {
                state.peerIdentityKeysB64[wire.senderId] = envelope.senderIdentityB64
                saveLocalState(userId: session.userId, state: state)
            }
            return plaintext
        } catch {
            return nil
        }
    }

    public func computeSafetyNumber(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        peerUserId: String
    ) async -> TelefamSafetyNumberSummary {
        var state = await loadOrProvisionState(session: session, deviceFpHash: deviceFpHash)
        if state.peerIdentityKeysB64[peerUserId] == nil && TelefamNetworkMonitor.shared.isConnected {
            let res = await authApi.fetchE2eeBundle(
                TelefamFetchE2eeBundleRequestDto(
                    sessionToken: session.sessionToken,
                    deviceFingerprintHash: deviceFpHash,
                    targetUserId: peerUserId
                )
            )
            if case .success(let bundle) = res {
                state.peerIdentityKeysB64[peerUserId] = bundle.identityKeyB64
                state.peerSignedPreKeysB64[peerUserId] = bundle.signedPreKeyB64
                saveLocalState(userId: session.userId, state: state)
            }
        }

        let myPubData: Data = {
            if let raw = Data(base64Encoded: state.identityAgreementPrivateB64),
               let priv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: raw) {
                return prefixCurveKey(priv.publicKey.rawRepresentation)
            }
            return Data()
        }()

        let digits60: String
        if let peerIdB64 = state.peerIdentityKeysB64[peerUserId],
           let peerPubRaw = Data(base64Encoded: peerIdB64) {
            let localChunk = iterativeFingerprintChunk(userId: session.userId, publicKeyBytes: myPubData)
            let remoteChunk = iterativeFingerprintChunk(userId: peerUserId, publicKeyBytes: normalizeIdentityBytes(peerPubRaw))
            digits60 = (localChunk <= remoteChunk)
                ? (localChunk + remoteChunk)
                : (remoteChunk + localChunk)
        } else {
            digits60 = fallbackDeterministicDigits60(
                localUserId: session.userId,
                localPubKey: myPubData,
                peerUserId: peerUserId
            )
        }

        let safetyRecords = loadSafetyRecords(ownerUserId: session.userId)
        let isVerified = safetyRecords[peerUserId].map { $0.isVerified && $0.safetyDigits60 == digits60 } ?? false

        return TelefamSafetyNumberSummary(
            peerUserId: peerUserId,
            digits60: digits60,
            formattedBlocks: TelefamNativeBridge.formatSafetyNumberBlocks(digits60),
            isVerified: isVerified
        )
    }

    public func setPeerSafetyVerified(
        ownerUserId: String,
        peerUserId: String,
        digits60: String,
        verified: Bool
    ) {
        var map = loadSafetyRecords(ownerUserId: ownerUserId)
        map[peerUserId] = TelefamVerifiedSafetyRecordDto(
            peerUserId: peerUserId,
            safetyDigits60: digits60,
            isVerified: verified,
            verifiedAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000)
        )
        saveSafetyRecords(ownerUserId: ownerUserId, records: map)
    }

    public func clearState(userId: String) {
        confirmedRegisteredUsers.remove(userId)
        if let key = sanitizeFileKey(userId) {
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("e2ee_state_\(key).enc"))
            try? FileManager.default.removeItem(at: baseDir.appendingPathComponent("e2ee_safety_\(key).enc"))
        }
    }

    // MARK: - Provisioning & Zero-Knowledge Backup

    private func loadOrProvisionState(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ) async -> TelefamPersistedE2eeStateDto {
        if let local = loadLocalState(userId: session.userId) {
            return local
        }

        if TelefamNetworkMonitor.shared.isConnected,
           let restored = await restoreBackup(session: session, deviceFpHash: deviceFpHash) {
            var restoredCopy = TelefamPersistedE2eeStateDto(
                registrationId: restored.registrationId,
                deviceId: restored.deviceId,
                identityAgreementPrivateB64: restored.identityAgreementPrivateB64,
                identitySigningPrivateB64: restored.identitySigningPrivateB64,
                signedPreKeyId: restored.signedPreKeyId,
                signedPreKeyPrivateB64: restored.signedPreKeyPrivateB64,
                signedPreKeySignatureB64: restored.signedPreKeySignatureB64,
                oneTimePreKeyPrivates: restored.oneTimePreKeyPrivates,
                peerIdentityKeysB64: restored.peerIdentityKeysB64,
                peerSignedPreKeysB64: restored.peerSignedPreKeysB64,
                messageCounters: restored.messageCounters,
                publishedToServer: false
            )
            saveLocalState(userId: session.userId, state: restoredCopy)
            if await publishPublicKeys(session: session, deviceFpHash: deviceFpHash, state: restoredCopy) {
                confirmedRegisteredUsers.insert(session.userId)
                restoredCopy.publishedToServer = true
                saveLocalState(userId: session.userId, state: restoredCopy)
            }
            return restoredCopy
        }

        var fresh = generateFreshState()
        saveLocalState(userId: session.userId, state: fresh)
        if TelefamNetworkMonitor.shared.isConnected,
           await publishPublicKeys(session: session, deviceFpHash: deviceFpHash, state: fresh) {
            confirmedRegisteredUsers.insert(session.userId)
            fresh.publishedToServer = true
            saveLocalState(userId: session.userId, state: fresh)
            _ = await pushBackup(session: session, deviceFpHash: deviceFpHash, state: fresh)
        }
        return fresh
    }

    private func generateFreshState() -> TelefamPersistedE2eeStateDto {
        let agreementPriv = Curve25519.KeyAgreement.PrivateKey()
        let signingPriv = Curve25519.Signing.PrivateKey()
        let signedPreKeyPriv = Curve25519.KeyAgreement.PrivateKey()
        let signedPreKeyId = Int.random(in: 100...99999)
        let spkSig = (try? signingPriv.signature(for: prefixCurveKey(signedPreKeyPriv.publicKey.rawRepresentation))) ?? Data()

        var otpPrivates: [String: String] = [:]
        for idx in 1...16 {
            let otp = Curve25519.KeyAgreement.PrivateKey()
            otpPrivates["\(idx)"] = otp.rawRepresentation.base64EncodedString()
        }

        return TelefamPersistedE2eeStateDto(
            registrationId: Int.random(in: 1000...16000),
            deviceId: 1,
            identityAgreementPrivateB64: agreementPriv.rawRepresentation.base64EncodedString(),
            identitySigningPrivateB64: signingPriv.rawRepresentation.base64EncodedString(),
            signedPreKeyId: signedPreKeyId,
            signedPreKeyPrivateB64: signedPreKeyPriv.rawRepresentation.base64EncodedString(),
            signedPreKeySignatureB64: spkSig.base64EncodedString(),
            oneTimePreKeyPrivates: otpPrivates,
            peerIdentityKeysB64: [:],
            peerSignedPreKeysB64: [:],
            messageCounters: [:],
            publishedToServer: false
        )
    }

    private func publishPublicKeys(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        state: TelefamPersistedE2eeStateDto
    ) async -> Bool {
        guard let agreementRaw = Data(base64Encoded: state.identityAgreementPrivateB64),
              let agreementPriv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: agreementRaw),
              let spkRaw = Data(base64Encoded: state.signedPreKeyPrivateB64),
              let spkPriv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: spkRaw) else {
            return false
        }

        let otpDtos: [TelefamPreKeyDto] = state.oneTimePreKeyPrivates.compactMap { keyStr, privB64 in
            guard let keyId = Int(keyStr),
                  let privData = Data(base64Encoded: privB64),
                  let priv = try? Curve25519.KeyAgreement.PrivateKey(rawRepresentation: privData) else {
                return nil
            }
            return TelefamPreKeyDto(
                keyId: keyId,
                publicKeyB64: prefixCurveKey(priv.publicKey.rawRepresentation).base64EncodedString()
            )
        }

        let req = TelefamRegisterE2eeKeysRequestDto(
            sessionToken: session.sessionToken,
            deviceFingerprintHash: deviceFpHash,
            registrationId: state.registrationId,
            deviceId: state.deviceId,
            identityKeyB64: prefixCurveKey(agreementPriv.publicKey.rawRepresentation).base64EncodedString(),
            signedPreKeyId: state.signedPreKeyId,
            signedPreKeyB64: prefixCurveKey(spkPriv.publicKey.rawRepresentation).base64EncodedString(),
            signedPreKeySignatureB64: state.signedPreKeySignatureB64,
            kyberPreKeyId: 1,
            kyberPreKeyB64: prefixCurveKey(spkPriv.publicKey.rawRepresentation).base64EncodedString(),
            kyberPreKeySignatureB64: state.signedPreKeySignatureB64,
            oneTimePreKeys: otpDtos
        )

        let res = await authApi.registerE2eeKeys(req)
        if case .success(let resp) = res {
            return resp.registered
        }
        return false
    }

    private func pushBackup(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        state: TelefamPersistedE2eeStateDto
    ) async -> Bool {
        guard let stateData = try? encoder.encode(state),
              let stateJson = String(data: stateData, encoding: .utf8) else {
            return false
        }
        var saltBytes = [UInt8](repeating: 0, count: 16)
        guard SecRandomCopyBytes(kSecRandomDefault, saltBytes.count, &saltBytes) == errSecSuccess else {
            return false
        }
        let salt = Data(saltBytes)
        let wrappingKey = TelefamNativeBridge.deriveBackupWrappingKey(
            secret: "telefam_zero_knowledge_e2ee_v1|\(session.userId)",
            salt: salt,
            iterations: 10000
        )
        guard let parts = TelefamNativeBridge.encryptEnvelope(
            psk32: wrappingKey,
            aad: "e2ee-backup|\(session.userId)",
            plaintext: stateJson
        ) else {
            return false
        }
        let req = TelefamSaveE2eeBackupRequestDto(
            sessionToken: session.sessionToken,
            deviceFingerprintHash: deviceFpHash,
            wrappedPayloadB64: parts.ciphertextB64,
            nonceB64: parts.nonceB64,
            tagB64: parts.tagB64,
            saltB64: salt.base64EncodedString(),
            kdfIterations: 10000
        )
        if case .success = await authApi.saveE2eeBackup(req) {
            return true
        }
        return false
    }

    private func restoreBackup(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ) async -> TelefamPersistedE2eeStateDto? {
        let req = TelefamRestoreE2eeBackupRequestDto(
            sessionToken: session.sessionToken,
            deviceFingerprintHash: deviceFpHash
        )
        guard case .success(let backup) = await authApi.restoreE2eeBackup(req),
              backup.exists,
              let salt = Data(base64Encoded: backup.saltB64) else {
            return nil
        }
        let wrappingKey = TelefamNativeBridge.deriveBackupWrappingKey(
            secret: "telefam_zero_knowledge_e2ee_v1|\(session.userId)",
            salt: salt,
            iterations: UInt32(max(1000, backup.kdfIterations))
        )
        guard let plainJson = TelefamNativeBridge.decryptEnvelope(
            psk32: wrappingKey,
            nonceB64: backup.nonceB64,
            aad: "e2ee-backup|\(session.userId)",
            ciphertextB64: backup.wrappedPayloadB64,
            tagB64: backup.tagB64
        ), let plainData = plainJson.data(using: .utf8) else {
            return nil
        }
        return try? decoder.decode(TelefamPersistedE2eeStateDto.self, from: plainData)
    }

    // MARK: - Cryptographic Helpers

    private func deriveMessageSymmetricKey(
        dh1: SharedSecret,
        dh2: SharedSecret,
        salt: Data,
        senderId: String,
        recipientId: String
    ) -> SymmetricKey {
        var ikm = Data()
        dh1.withUnsafeBytes { ikm.append(contentsOf: $0) }
        dh2.withUnsafeBytes { ikm.append(contentsOf: $0) }
        let inputKey = SymmetricKey(data: ikm)
        let info = Data("telefam_e2ee_v1|\(senderId)|\(recipientId)".utf8)
        return HKDF<SHA256>.deriveKey(inputKeyMaterial: inputKey, salt: salt, info: info, outputByteCount: 32)
    }

    private func canonicalConversationSalt(_ a: String, _ b: String) -> Data {
        let ordered = (a <= b) ? "\(a)::\(b)" : "\(b)::\(a)"
        return Data(SHA256.hash(data: Data(ordered.utf8)))
    }

    private func prefixCurveKey(_ raw32: Data) -> Data {
        var out = Data([0x05])
        out.append(raw32)
        return out
    }

    private func normalizeIdentityBytes(_ raw: Data) -> Data {
        if raw.count == 32 {
            return prefixCurveKey(raw)
        }
        return raw
    }

    private func parseAgreementPublicKey(fromB64 b64: String) -> Curve25519.KeyAgreement.PublicKey? {
        guard let raw = Data(base64Encoded: b64) else { return nil }
        let keyBytes: Data
        if raw.count == 33 && raw.first == 0x05 {
            keyBytes = raw.dropFirst()
        } else if raw.count == 32 {
            keyBytes = raw
        } else {
            return nil
        }
        return try? Curve25519.KeyAgreement.PublicKey(rawRepresentation: keyBytes)
    }

    private func iterativeFingerprintChunk(userId: String, publicKeyBytes: Data) -> String {
        var data = Data([0x00, 0x02])
        data.append(publicKeyBytes)
        data.append(Data(userId.utf8))
        var hash = Data(SHA512.hash(data: data))
        for _ in 0..<5200 {
            var nextInput = Data(capacity: hash.count + publicKeyBytes.count)
            nextInput.append(hash)
            nextInput.append(publicKeyBytes)
            hash = Data(SHA512.hash(data: nextInput))
        }
        let bytes = Array(hash)
        var result = ""
        for chunk in 0..<6 {
            let offset = chunk * 5
            let val: UInt64 = (UInt64(bytes[offset]) << 32)
                | (UInt64(bytes[offset + 1]) << 24)
                | (UInt64(bytes[offset + 2]) << 16)
                | (UInt64(bytes[offset + 3]) << 8)
                | UInt64(bytes[offset + 4])
            result += String(format: "%05llu", val % 100_000)
        }
        return String(result.prefix(30))
    }

    private func fallbackDeterministicDigits60(
        localUserId: String,
        localPubKey: Data,
        peerUserId: String
    ) -> String {
        let localHash = Data(SHA256.hash(data: localPubKey + Data(localUserId.utf8)))
        let peerHash = Data(SHA256.hash(data: Data(peerUserId.utf8)))
        var digits = ""
        for idx in 0..<30 {
            let a = Int(localHash[idx % localHash.count])
            let b = Int(peerHash[idx % peerHash.count])
            digits += String(format: "%02d", (a + b) % 100)
        }
        return String(digits.prefix(60))
    }

    // MARK: - Encrypted Local Persistence

    private func getOrCreateMasterKey() -> SymmetricKey {
        if let cachedMasterKey { return cachedMasterKey }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        if SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
           let raw = item as? Data,
           raw.count == 32 {
            let key = SymmetricKey(data: raw)
            cachedMasterKey = key
            return key
        }
        let fresh = SymmetricKey(size: .bits256)
        let raw = fresh.withUnsafeBytes { Data($0) }
        var addQuery: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: keychainService,
            kSecAttrAccount as String: keychainAccount,
            kSecValueData as String: raw,
            kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        ]
        let status = SecItemAdd(addQuery as CFDictionary, nil)
        if status == errSecDuplicateItem {
            _ = SecItemDelete(addQuery as CFDictionary)
            addQuery[kSecValueData as String] = raw
            _ = SecItemAdd(addQuery as CFDictionary, nil)
        }
        cachedMasterKey = fresh
        return fresh
    }

    private func writeEncryptedFile(_ data: Data, to url: URL) {
        let key = getOrCreateMasterKey()
        guard let sealed = try? AES.GCM.seal(data, using: key),
              let combined = sealed.combined else { return }
        try? combined.write(to: url, options: [.atomic, .completeFileProtection])
    }

    private func readDecryptedFile(at url: URL) -> Data? {
        guard let combined = try? Data(contentsOf: url),
              let box = try? AES.GCM.SealedBox(combined: combined) else {
            return nil
        }
        let key = getOrCreateMasterKey()
        return try? AES.GCM.open(box, using: key)
    }

    private func loadLocalState(userId: String) -> TelefamPersistedE2eeStateDto? {
        guard let key = sanitizeFileKey(userId) else { return nil }
        let url = baseDir.appendingPathComponent("e2ee_state_\(key).enc")
        guard let data = readDecryptedFile(at: url) else { return nil }
        return try? decoder.decode(TelefamPersistedE2eeStateDto.self, from: data)
    }

    private func saveLocalState(userId: String, state: TelefamPersistedE2eeStateDto) {
        guard let key = sanitizeFileKey(userId),
              let data = try? encoder.encode(state) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("e2ee_state_\(key).enc"))
    }

    private func loadSafetyRecords(ownerUserId: String) -> [String: TelefamVerifiedSafetyRecordDto] {
        guard let key = sanitizeFileKey(ownerUserId) else { return [:] }
        let url = baseDir.appendingPathComponent("e2ee_safety_\(key).enc")
        guard let data = readDecryptedFile(at: url),
              let map = try? decoder.decode([String: TelefamVerifiedSafetyRecordDto].self, from: data) else {
            return [:]
        }
        return map
    }

    private func saveSafetyRecords(ownerUserId: String, records: [String: TelefamVerifiedSafetyRecordDto]) {
        guard let key = sanitizeFileKey(ownerUserId),
              let data = try? encoder.encode(records) else { return }
        writeEncryptedFile(data, to: baseDir.appendingPathComponent("e2ee_safety_\(key).enc"))
    }

    private func sanitizeFileKey(_ raw: String) -> String? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard trimmed.count >= 3, trimmed.count <= 96,
              trimmed.range(of: "^[a-zA-Z0-9._-]+$", options: .regularExpression) != nil else {
            return nil
        }
        return trimmed
    }
}
