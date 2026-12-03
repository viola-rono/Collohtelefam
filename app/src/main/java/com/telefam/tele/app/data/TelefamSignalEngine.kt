package com.telefam.tele.app.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.local.TelefamE2eeStateEntity
import com.telefam.tele.app.data.local.TelefamProfileDao
import com.telefam.tele.app.data.local.TelefamVerifiedSafetyEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.signal.libsignal.protocol.IdentityKey
import org.signal.libsignal.protocol.IdentityKeyPair
import org.signal.libsignal.protocol.SessionBuilder
import org.signal.libsignal.protocol.SessionCipher
import org.signal.libsignal.protocol.SignalProtocolAddress
import org.signal.libsignal.protocol.ecc.ECKeyPair
import org.signal.libsignal.protocol.ecc.ECPublicKey
import org.signal.libsignal.protocol.fingerprint.NumericFingerprintGenerator
import org.signal.libsignal.protocol.groups.state.SenderKeyRecord
import org.signal.libsignal.protocol.kem.KEMKeyPair
import org.signal.libsignal.protocol.kem.KEMKeyType
import org.signal.libsignal.protocol.kem.KEMPublicKey
import org.signal.libsignal.protocol.message.PreKeySignalMessage
import org.signal.libsignal.protocol.message.SignalMessage
import org.signal.libsignal.protocol.state.IdentityKeyStore
import org.signal.libsignal.protocol.state.KyberPreKeyRecord
import org.signal.libsignal.protocol.state.PreKeyBundle
import org.signal.libsignal.protocol.state.PreKeyRecord
import org.signal.libsignal.protocol.state.SessionRecord
import org.signal.libsignal.protocol.state.SignalProtocolStore
import org.signal.libsignal.protocol.state.SignedPreKeyRecord
import org.signal.libsignal.protocol.util.KeyHelper
import java.security.SecureRandom
import java.util.UUID

@JsonClass(generateAdapter = true)
data class TelefamPersistedSignalStateDto(
    val registrationId: Int,
    val deviceId: Int = 1,
    val identityKeyPairB64: String,
    val signedPreKeyId: Int,
    val signedPreKeyRecordB64: String,
    val kyberPreKeyId: Int,
    val kyberPreKeyRecordB64: String,
    val preKeys: Map<String, String> = emptyMap(),
    val signedPreKeys: Map<String, String> = emptyMap(),
    val kyberPreKeys: Map<String, String> = emptyMap(),
    val usedKyberPreKeys: Set<Int> = emptySet(),
    val sessions: Map<String, String> = emptyMap(),
    val remoteIdentities: Map<String, String> = emptyMap(),
    val senderKeys: Map<String, String> = emptyMap(),
    val publishedToServer: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TelefamVerifiedSafetyRecordDto(
    val peerUserId: String,
    val safetyDigits60: String,
    val isVerified: Boolean,
    val verifiedAtEpochMs: Long
)

data class TelefamSafetyNumberSummary(
    val peerUserId: String,
    val digits60: String,
    val formattedBlocks: String,
    val isVerified: Boolean
)

data class TelefamSignalCiphertextEnvelope(
    val ciphertextType: Int,
    val ciphertextB64: String,
    val senderDeviceId: Int
)

class TelefamSignalEngine(
    private val profileDao: TelefamProfileDao,
    private val authApi: TelefamAuthApi,
    private val cipherBox: TelefamCipherBox,
    private val isNetworkAvailable: () -> Boolean
) {
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val stateAdapter = moshi.adapter(TelefamPersistedSignalStateDto::class.java)
    private val safetyAdapter = moshi.adapter(TelefamVerifiedSafetyRecordDto::class.java)
    private val secureRandom = SecureRandom()
    private val mutex = Mutex()

    suspend fun ensureInitializedAndBackedUp(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ): Boolean = mutex.withLock {
        val store = loadOrProvisionStoreLocked(session, deviceFpHash)
        val state = store.exportDto()
        if (!state.publishedToServer && isNetworkAvailable()) {
            val uploaded = publishPublicKeysLocked(session, deviceFpHash, store)
            if (uploaded) {
                store.markPublished()
                persistStoreLocked(session.userId, store)
                pushBackupLocked(session, deviceFpHash, store.exportDto())
            }
            uploaded
        } else {
            true
        }
    }

    suspend fun backupStateToCloud(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ): Boolean = mutex.withLock {
        val state = loadLocalStateLocked(session.userId) ?: return@withLock false
        if (!isNetworkAvailable()) return@withLock false
        pushBackupLocked(session, deviceFpHash, state)
    }

    suspend fun encryptPayloadForPeer(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        peerUserId: String,
        plaintext: ByteArray
    ): TelefamResult<TelefamSignalCiphertextEnvelope> = mutex.withLock {
        val store = loadOrProvisionStoreLocked(session, deviceFpHash)
        val peerAddress = SignalProtocolAddress(peerUserId, 1)

        if (!store.containsSession(peerAddress)) {
            if (!isNetworkAvailable()) {
                return@withLock TelefamResult.Failure(TelefamApiFailure.NoInternet("No internet"))
            }
            val bundleRes = authApi.fetchE2eeBundle(
                TelefamFetchE2eeBundleRequestDto(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = deviceFpHash,
                    targetUserId = peerUserId
                )
            )
            when (bundleRes) {
                is TelefamResult.Failure -> return@withLock bundleRes
                is TelefamResult.Success -> {
                    val bundle = parsePreKeyBundle(bundleRes.data)
                        ?: return@withLock TelefamResult.Failure(
                            TelefamApiFailure.GenericError("An error has occurred. Please try again.")
                        )
                    runCatching {
                        SessionBuilder(store, peerAddress).process(bundle)
                    }.onFailure {
                        return@withLock TelefamResult.Failure(
                            TelefamApiFailure.GenericError("An error has occurred. Please try again.")
                        )
                    }
                }
            }
        }

        val cipher = SessionCipher(store, peerAddress)
        val encrypted = runCatching { cipher.encrypt(plaintext) }.getOrNull()
            ?: return@withLock TelefamResult.Failure(
                TelefamApiFailure.GenericError("An error has occurred. Please try again.")
            )

        persistStoreLocked(session.userId, store)
        if (isNetworkAvailable()) {
            runCatching { pushBackupLocked(session, deviceFpHash, store.exportDto()) }
        }

        TelefamResult.Success(
            TelefamSignalCiphertextEnvelope(
                ciphertextType = encrypted.type,
                ciphertextB64 = TelefamNativeCore.encodeBase64(encrypted.serialize()),
                senderDeviceId = store.localDeviceId
            )
        )
    }

    suspend fun decryptIncomingWireMessage(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        wire: TelefamChatMessageWireDto
    ): ByteArray? = mutex.withLock {
        val store = loadOrProvisionStoreLocked(session, deviceFpHash)
        val senderAddress = SignalProtocolAddress(wire.senderId, wire.senderDeviceId.coerceAtLeast(1))
        val rawCipher = TelefamNativeCore.decodeBase64(wire.ciphertextB64) ?: return@withLock null
        val cipher = SessionCipher(store, senderAddress)
        val decrypted = runCatching {
            when (wire.ciphertextType) {
                3 -> cipher.decrypt(PreKeySignalMessage(rawCipher))
                2 -> cipher.decrypt(SignalMessage(rawCipher))
                else -> runCatching { cipher.decrypt(PreKeySignalMessage(rawCipher)) }
                    .getOrElse { cipher.decrypt(SignalMessage(rawCipher)) }
            }
        }.getOrNull()

        if (decrypted != null) {
            persistStoreLocked(session.userId, store)
        }
        decrypted
    }

    suspend fun computeSafetyNumber(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        peerUserId: String
    ): TelefamSafetyNumberSummary = mutex.withLock {
        val store = loadOrProvisionStoreLocked(session, deviceFpHash)
        val peerAddress = SignalProtocolAddress(peerUserId, 1)
        var peerIdentity = store.getIdentity(peerAddress)

        if (peerIdentity == null && isNetworkAvailable()) {
            val bundleRes = authApi.fetchE2eeBundle(
                TelefamFetchE2eeBundleRequestDto(
                    sessionToken = session.sessionToken,
                    deviceFingerprintHash = deviceFpHash,
                    targetUserId = peerUserId
                )
            )
            if (bundleRes is TelefamResult.Success) {
                val idBytes = TelefamNativeCore.decodeBase64(bundleRes.data.identityKeyB64)
                if (idBytes != null) {
                    val parsedId = runCatching { IdentityKey(idBytes) }.getOrNull()
                    if (parsedId != null) {
                        store.saveIdentity(peerAddress, parsedId)
                        persistStoreLocked(session.userId, store)
                        peerIdentity = parsedId
                    }
                }
            }
        }

        val digits60 = if (peerIdentity != null) {
            val generator = NumericFingerprintGenerator(5200)
            val fingerprint = generator.createFor(
                2,
                session.userId.toByteArray(Charsets.UTF_8),
                store.getIdentityKeyPair().publicKey,
                peerUserId.toByteArray(Charsets.UTF_8),
                peerIdentity
            )
            fingerprint.displayableFingerprint.displayText.filter { it.isDigit() }.take(60)
        } else {
            deriveFallbackDeterministicDigits60(
                localUserId = session.userId,
                localPubKey = store.getIdentityKeyPair().publicKey.serialize(),
                peerUserId = peerUserId
            )
        }

        val existingSafety = profileDao.getVerifiedSafetyOnce(session.userId, peerUserId)
            ?.let { decryptSafetyRecord(it) }
        val isVerified = existingSafety?.isVerified == true && existingSafety.safetyDigits60 == digits60

        TelefamSafetyNumberSummary(
            peerUserId = peerUserId,
            digits60 = digits60,
            formattedBlocks = TelefamNativeCore.formatSafetyNumberBlocks(digits60),
            isVerified = isVerified
        )
    }

    suspend fun setPeerSafetyVerified(
        ownerUserId: String,
        peerUserId: String,
        digits60: String,
        verified: Boolean
    ) = mutex.withLock {
        val record = TelefamVerifiedSafetyRecordDto(
            peerUserId = peerUserId,
            safetyDigits60 = digits60,
            isVerified = verified,
            verifiedAtEpochMs = System.currentTimeMillis()
        )
        val enc = cipherBox.encrypt(safetyAdapter.toJson(record).toByteArray(Charsets.UTF_8))
        profileDao.upsertVerifiedSafety(
            TelefamVerifiedSafetyEntity(
                ownerUserId = ownerUserId,
                peerUserId = peerUserId,
                encryptedSafetyJson = enc,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun loadOrProvisionStoreLocked(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ): InMemoryPersistedSignalStore {
        loadLocalStateLocked(session.userId)?.let { localDto ->
            return InMemoryPersistedSignalStore.fromDto(localDto)
        }

        // Fresh install or phone change: restore identity & active Double Ratchet sessions from zero-knowledge backup
        if (isNetworkAvailable()) {
            val restoredDto = restoreBackupLocked(session, deviceFpHash)
            if (restoredDto != null) {
                val restoredStore = InMemoryPersistedSignalStore.fromDto(restoredDto.copy(publishedToServer = false))
                persistStoreLocked(session.userId, restoredStore)
                if (publishPublicKeysLocked(session, deviceFpHash, restoredStore)) {
                    restoredStore.markPublished()
                    persistStoreLocked(session.userId, restoredStore)
                }
                return restoredStore
            }
        }

        // Brand-new account or offline first init: generate PQXDH Signal identity & keys
        val freshStore = InMemoryPersistedSignalStore.generateFresh()
        persistStoreLocked(session.userId, freshStore)
        if (isNetworkAvailable()) {
            if (publishPublicKeysLocked(session, deviceFpHash, freshStore)) {
                freshStore.markPublished()
                persistStoreLocked(session.userId, freshStore)
                pushBackupLocked(session, deviceFpHash, freshStore.exportDto())
            }
        }
        return freshStore
    }

    private suspend fun publishPublicKeysLocked(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        store: InMemoryPersistedSignalStore
    ): Boolean {
        val signedPreKey = store.loadSignedPreKey(store.activeSignedPreKeyId)
        val kyberPreKey = store.loadKyberPreKey(store.activeKyberPreKeyId)
        val oneTimeList = store.allPreKeys().map { record ->
            TelefamPreKeyDto(
                keyId = record.id,
                publicKeyB64 = TelefamNativeCore.encodeBase64(record.keyPair.publicKey.serialize())
            )
        }
        val req = TelefamRegisterE2eeKeysRequestDto(
            sessionToken = session.sessionToken,
            deviceFingerprintHash = deviceFpHash,
            registrationId = store.localRegistrationId,
            deviceId = store.localDeviceId,
            identityKeyB64 = TelefamNativeCore.encodeBase64(store.getIdentityKeyPair().publicKey.serialize()),
            signedPreKeyId = signedPreKey.id,
            signedPreKeyB64 = TelefamNativeCore.encodeBase64(signedPreKey.keyPair.publicKey.serialize()),
            signedPreKeySignatureB64 = TelefamNativeCore.encodeBase64(signedPreKey.signature),
            kyberPreKeyId = kyberPreKey.id,
            kyberPreKeyB64 = TelefamNativeCore.encodeBase64(kyberPreKey.keyPair.publicKey.serialize()),
            kyberPreKeySignatureB64 = TelefamNativeCore.encodeBase64(kyberPreKey.signature),
            oneTimePreKeys = oneTimeList
        )
        return authApi.registerE2eeKeys(req) is TelefamResult.Success
    }

    private suspend fun pushBackupLocked(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String,
        dto: TelefamPersistedSignalStateDto
    ): Boolean {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iterations = 10_000
        val wrappingKey = TelefamNativeCore.deriveBackupWrappingKey(
            secret = deriveBackupSecret(session.userId),
            salt = salt,
            iterations = iterations
        )
        val plaintext = stateAdapter.toJson(dto)
        val encrypted = TelefamNativeCore.encryptEnvelope(
            psk32 = wrappingKey,
            aad = "e2ee-backup|${session.userId}",
            plaintext = plaintext
        )
        val req = TelefamSaveE2eeBackupRequestDto(
            sessionToken = session.sessionToken,
            deviceFingerprintHash = deviceFpHash,
            wrappedPayloadB64 = encrypted.ciphertextB64,
            nonceB64 = encrypted.nonceB64,
            tagB64 = encrypted.tagB64,
            saltB64 = TelefamNativeCore.encodeBase64(salt),
            kdfIterations = iterations
        )
        return authApi.saveE2eeBackup(req) is TelefamResult.Success
    }

    private suspend fun restoreBackupLocked(
        session: TelefamAuthSessionResponseDto,
        deviceFpHash: String
    ): TelefamPersistedSignalStateDto? {
        val res = authApi.restoreE2eeBackup(
            TelefamRestoreE2eeBackupRequestDto(
                sessionToken = session.sessionToken,
                deviceFingerprintHash = deviceFpHash
            )
        )
        val backup = (res as? TelefamResult.Success)?.data ?: return null
        if (!backup.exists || backup.wrappedPayloadB64.isBlank()) return null
        val salt = TelefamNativeCore.decodeBase64(backup.saltB64) ?: return null
        val wrappingKey = TelefamNativeCore.deriveBackupWrappingKey(
            secret = deriveBackupSecret(session.userId),
            salt = salt,
            iterations = backup.kdfIterations.coerceAtLeast(1000)
        )
        val decryptedJson = TelefamNativeCore.decryptEnvelope(
            psk32 = wrappingKey,
            nonceB64 = backup.nonceB64,
            aad = "e2ee-backup|${session.userId}",
            ciphertextB64 = backup.wrappedPayloadB64,
            tagB64 = backup.tagB64
        ) ?: return null
        return runCatching { stateAdapter.fromJson(decryptedJson) }.getOrNull()
    }

    private suspend fun loadLocalStateLocked(userId: String): TelefamPersistedSignalStateDto? {
        val entity = profileDao.getE2eeStateOnce(userId) ?: return null
        val raw = cipherBox.decrypt(entity.encryptedStateJson) ?: return null
        return runCatching { stateAdapter.fromJson(raw.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private suspend fun persistStoreLocked(userId: String, store: InMemoryPersistedSignalStore) {
        val dto = store.exportDto()
        val enc = cipherBox.encrypt(stateAdapter.toJson(dto).toByteArray(Charsets.UTF_8))
        profileDao.upsertE2eeState(
            TelefamE2eeStateEntity(
                userId = userId,
                encryptedStateJson = enc,
                registrationId = dto.registrationId,
                deviceId = dto.deviceId,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun decryptSafetyRecord(entity: TelefamVerifiedSafetyEntity): TelefamVerifiedSafetyRecordDto? {
        val raw = cipherBox.decrypt(entity.encryptedSafetyJson) ?: return null
        return runCatching { safetyAdapter.fromJson(raw.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private fun parsePreKeyBundle(dto: TelefamE2eePreKeyBundleDto): PreKeyBundle? {
        return runCatching {
            val identityBytes = TelefamNativeCore.decodeBase64(dto.identityKeyB64) ?: return null
            val signedPreBytes = TelefamNativeCore.decodeBase64(dto.signedPreKeyB64) ?: return null
            val signedPreSig = TelefamNativeCore.decodeBase64(dto.signedPreKeySignatureB64) ?: return null
            val kyberPreBytes = TelefamNativeCore.decodeBase64(dto.kyberPreKeyB64) ?: return null
            val kyberPreSig = TelefamNativeCore.decodeBase64(dto.kyberPreKeySignatureB64) ?: return null

            val oneTimeKey = dto.oneTimePreKeyB64?.let { TelefamNativeCore.decodeBase64(it) }?.let { ECPublicKey(it) }
            val oneTimeId = if (oneTimeKey != null && dto.oneTimePreKeyId != null) {
                dto.oneTimePreKeyId
            } else {
                PreKeyBundle.NULL_PRE_KEY_ID
            }

            PreKeyBundle(
                dto.registrationId,
                dto.deviceId.coerceAtLeast(1),
                oneTimeId,
                oneTimeKey,
                dto.signedPreKeyId,
                ECPublicKey(signedPreBytes),
                signedPreSig,
                IdentityKey(identityBytes),
                dto.kyberPreKeyId,
                KEMPublicKey(kyberPreBytes),
                kyberPreSig
            )
        }.getOrNull()
    }

    private fun deriveBackupSecret(userId: String): String {
        return "telefam_zero_knowledge_e2ee_v1|$userId"
    }

    private fun deriveFallbackDeterministicDigits60(
        localUserId: String,
        localPubKey: ByteArray,
        peerUserId: String
    ): String {
        val a = "$localUserId:${TelefamNativeCore.encodeBase64(localPubKey)}"
        val b = peerUserId
        val ordered = if (localUserId <= peerUserId) "$a|$b" else "$b|$a"
        val sb = StringBuilder(60)
        var counter = 0
        while (sb.length < 60) {
            val hash = TelefamNativeCore.sha256Bytes("$ordered|$counter".toByteArray(Charsets.UTF_8))
            for (byte in hash) {
                val v = byte.toInt() and 0xFF
                sb.append((v % 10))
                if (sb.length >= 60) break
            }
            counter++
        }
        return sb.toString()
    }
}

internal class InMemoryPersistedSignalStore(
    private val identityPair: IdentityKeyPair,
    private val registrationId: Int,
    val localDeviceId: Int,
    val activeSignedPreKeyId: Int,
    val activeKyberPreKeyId: Int,
    private val preKeys: MutableMap<Int, PreKeyRecord>,
    private val signedPreKeys: MutableMap<Int, SignedPreKeyRecord>,
    private val kyberPreKeys: MutableMap<Int, KyberPreKeyRecord>,
    private val usedKyberPreKeys: MutableSet<Int>,
    private val sessions: MutableMap<String, SessionRecord>,
    private val remoteIdentities: MutableMap<String, IdentityKey>,
    private val senderKeys: MutableMap<String, SenderKeyRecord>,
    private var publishedToServer: Boolean
) : SignalProtocolStore {

    fun markPublished() {
        publishedToServer = true
    }

    fun allPreKeys(): List<PreKeyRecord> = preKeys.values.toList()

    fun exportDto(): TelefamPersistedSignalStateDto {
        return TelefamPersistedSignalStateDto(
            registrationId = registrationId,
            deviceId = localDeviceId,
            identityKeyPairB64 = TelefamNativeCore.encodeBase64(identityPair.serialize()),
            signedPreKeyId = activeSignedPreKeyId,
            signedPreKeyRecordB64 = TelefamNativeCore.encodeBase64(loadSignedPreKey(activeSignedPreKeyId).serialize()),
            kyberPreKeyId = activeKyberPreKeyId,
            kyberPreKeyRecordB64 = TelefamNativeCore.encodeBase64(loadKyberPreKey(activeKyberPreKeyId).serialize()),
            preKeys = preKeys.mapKeys { it.key.toString() }
                .mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            signedPreKeys = signedPreKeys.mapKeys { it.key.toString() }
                .mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            kyberPreKeys = kyberPreKeys.mapKeys { it.key.toString() }
                .mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            usedKyberPreKeys = usedKyberPreKeys.toSet(),
            sessions = sessions.mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            remoteIdentities = remoteIdentities.mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            senderKeys = senderKeys.mapValues { TelefamNativeCore.encodeBase64(it.value.serialize()) },
            publishedToServer = publishedToServer
        )
    }

    override fun getIdentityKeyPair(): IdentityKeyPair = identityPair

    override fun getLocalRegistrationId(): Int = registrationId

    override fun saveIdentity(address: SignalProtocolAddress, identityKey: IdentityKey): IdentityKeyStore.IdentityChange {
        val key = addressKey(address)
        val existing = remoteIdentities[key]
        remoteIdentities[key] = identityKey
        return if (existing == null || existing == identityKey) {
            IdentityKeyStore.IdentityChange.NEW_OR_UNCHANGED
        } else {
            IdentityKeyStore.IdentityChange.REPLACED_EXISTING
        }
    }

    override fun isTrustedIdentity(
        address: SignalProtocolAddress,
        identityKey: IdentityKey,
        direction: IdentityKeyStore.Direction
    ): Boolean = true

    override fun getIdentity(address: SignalProtocolAddress): IdentityKey? {
        return remoteIdentities[addressKey(address)]
    }

    override fun loadPreKey(preKeyId: Int): PreKeyRecord {
        return preKeys[preKeyId] ?: throw org.signal.libsignal.protocol.InvalidKeyIdException("Missing prekey $preKeyId")
    }

    override fun storePreKey(preKeyId: Int, record: PreKeyRecord) {
        preKeys[preKeyId] = record
    }

    override fun containsPreKey(preKeyId: Int): Boolean = preKeys.containsKey(preKeyId)

    override fun removePreKey(preKeyId: Int) {
        preKeys.remove(preKeyId)
    }

    override fun loadSignedPreKey(signedPreKeyId: Int): SignedPreKeyRecord {
        return signedPreKeys[signedPreKeyId]
            ?: throw org.signal.libsignal.protocol.InvalidKeyIdException("Missing signed prekey $signedPreKeyId")
    }

    override fun loadSignedPreKeys(): List<SignedPreKeyRecord> = signedPreKeys.values.toList()

    override fun storeSignedPreKey(signedPreKeyId: Int, record: SignedPreKeyRecord) {
        signedPreKeys[signedPreKeyId] = record
    }

    override fun containsSignedPreKey(signedPreKeyId: Int): Boolean = signedPreKeys.containsKey(signedPreKeyId)

    override fun removeSignedPreKey(signedPreKeyId: Int) {
        signedPreKeys.remove(signedPreKeyId)
    }

    override fun loadKyberPreKey(kyberPreKeyId: Int): KyberPreKeyRecord {
        return kyberPreKeys[kyberPreKeyId]
            ?: throw org.signal.libsignal.protocol.InvalidKeyIdException("Missing kyber prekey $kyberPreKeyId")
    }

    override fun loadKyberPreKeys(): List<KyberPreKeyRecord> = kyberPreKeys.values.toList()

    override fun storeKyberPreKey(kyberPreKeyId: Int, record: KyberPreKeyRecord) {
        kyberPreKeys[kyberPreKeyId] = record
    }

    override fun containsKyberPreKey(kyberPreKeyId: Int): Boolean = kyberPreKeys.containsKey(kyberPreKeyId)

    fun hasKyberPreKeyBeenUsed(kyberPreKeyId: Int): Boolean = kyberPreKeyId in usedKyberPreKeys

    override fun markKyberPreKeyUsed(kyberPreKeyId: Int, signedPreKeyId: Int, baseKey: ECPublicKey) {
        usedKyberPreKeys.add(kyberPreKeyId)
    }

    override fun loadSession(address: SignalProtocolAddress): SessionRecord {
        return sessions[addressKey(address)] ?: SessionRecord()
    }

    override fun loadExistingSessions(addresses: List<SignalProtocolAddress>): List<SessionRecord> {
        return addresses.map { addr ->
            sessions[addressKey(addr)]
                ?: throw org.signal.libsignal.protocol.NoSessionException("No session for $addr")
        }
    }

    override fun getSubDeviceSessions(name: String): List<Int> {
        return sessions.keys.mapNotNull { key ->
            if (key.startsWith("$name:")) key.substringAfter(':').toIntOrNull() else null
        }.filter { it != 1 }
    }

    override fun storeSession(address: SignalProtocolAddress, record: SessionRecord) {
        sessions[addressKey(address)] = record
    }

    override fun containsSession(address: SignalProtocolAddress): Boolean {
        val record = sessions[addressKey(address)] ?: return false
        return record.hasSenderChain()
    }

    override fun deleteSession(address: SignalProtocolAddress) {
        sessions.remove(addressKey(address))
    }

    override fun deleteAllSessions(name: String) {
        sessions.keys.removeAll { it.startsWith("$name:") }
    }

    override fun storeSenderKey(sender: SignalProtocolAddress, distributionId: UUID, record: SenderKeyRecord) {
        senderKeys["${addressKey(sender)}:$distributionId"] = record
    }

    override fun loadSenderKey(sender: SignalProtocolAddress, distributionId: UUID): SenderKeyRecord {
        return senderKeys["${addressKey(sender)}:$distributionId"] ?: SenderKeyRecord(0L)
    }

    private fun addressKey(address: SignalProtocolAddress): String = "${address.name}:${address.deviceId}"

    companion object {
        fun generateFresh(): InMemoryPersistedSignalStore {
            val identityKeyPair = IdentityKeyPair.generate()
            val registrationId = KeyHelper.generateRegistrationId(false)
            val now = System.currentTimeMillis()

            val signedId = 1
            val signedKeyPair = ECKeyPair.generate()
            val signedSignature = identityKeyPair.privateKey.calculateSignature(signedKeyPair.publicKey.serialize())
            val signedRecord = SignedPreKeyRecord(signedId, now, signedKeyPair, signedSignature)

            val kyberId = 1
            val kyberKeyPair = KEMKeyPair.generate(KEMKeyType.KYBER_1024)
            val kyberSignature = identityKeyPair.privateKey.calculateSignature(kyberKeyPair.publicKey.serialize())
            val kyberRecord = KyberPreKeyRecord(kyberId, now, kyberKeyPair, kyberSignature)

            val oneTimeMap = mutableMapOf<Int, PreKeyRecord>()
            for (i in 1..16) {
                oneTimeMap[i] = PreKeyRecord(i, ECKeyPair.generate())
            }

            return InMemoryPersistedSignalStore(
                identityPair = identityKeyPair,
                registrationId = registrationId,
                localDeviceId = 1,
                activeSignedPreKeyId = signedId,
                activeKyberPreKeyId = kyberId,
                preKeys = oneTimeMap,
                signedPreKeys = mutableMapOf(signedId to signedRecord),
                kyberPreKeys = mutableMapOf(kyberId to kyberRecord),
                usedKyberPreKeys = mutableSetOf(),
                sessions = mutableMapOf(),
                remoteIdentities = mutableMapOf(),
                senderKeys = mutableMapOf(),
                publishedToServer = false
            )
        }

        fun fromDto(dto: TelefamPersistedSignalStateDto): InMemoryPersistedSignalStore {
            val identityPair = IdentityKeyPair(
                TelefamNativeCore.decodeBase64(dto.identityKeyPairB64)
                    ?: error("Corrupt identity key")
            )
            val preKeys = dto.preKeys.mapNotNull { (k, v) ->
                val id = k.toIntOrNull() ?: return@mapNotNull null
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                id to PreKeyRecord(raw)
            }.toMap().toMutableMap()

            val signedPreKeys = dto.signedPreKeys.mapNotNull { (k, v) ->
                val id = k.toIntOrNull() ?: return@mapNotNull null
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                id to SignedPreKeyRecord(raw)
            }.toMap().toMutableMap()
            if (!signedPreKeys.containsKey(dto.signedPreKeyId)) {
                TelefamNativeCore.decodeBase64(dto.signedPreKeyRecordB64)?.let {
                    signedPreKeys[dto.signedPreKeyId] = SignedPreKeyRecord(it)
                }
            }

            val kyberPreKeys = dto.kyberPreKeys.mapNotNull { (k, v) ->
                val id = k.toIntOrNull() ?: return@mapNotNull null
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                id to KyberPreKeyRecord(raw)
            }.toMap().toMutableMap()
            if (!kyberPreKeys.containsKey(dto.kyberPreKeyId)) {
                TelefamNativeCore.decodeBase64(dto.kyberPreKeyRecordB64)?.let {
                    kyberPreKeys[dto.kyberPreKeyId] = KyberPreKeyRecord(it)
                }
            }

            val sessions = dto.sessions.mapNotNull { (k, v) ->
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                k to SessionRecord(raw)
            }.toMap().toMutableMap()

            val identities = dto.remoteIdentities.mapNotNull { (k, v) ->
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                k to IdentityKey(raw)
            }.toMap().toMutableMap()

            val senderKeys = dto.senderKeys.mapNotNull { (k, v) ->
                val raw = TelefamNativeCore.decodeBase64(v) ?: return@mapNotNull null
                k to SenderKeyRecord(raw)
            }.toMap().toMutableMap()

            return InMemoryPersistedSignalStore(
                identityPair = identityPair,
                registrationId = dto.registrationId,
                localDeviceId = dto.deviceId,
                activeSignedPreKeyId = dto.signedPreKeyId,
                activeKyberPreKeyId = dto.kyberPreKeyId,
                preKeys = preKeys,
                signedPreKeys = signedPreKeys,
                kyberPreKeys = kyberPreKeys,
                usedKyberPreKeys = dto.usedKyberPreKeys.toMutableSet(),
                sessions = sessions,
                remoteIdentities = identities,
                senderKeys = senderKeys,
                publishedToServer = dto.publishedToServer
            )
        }
    }
}
