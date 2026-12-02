package com.telefam.tele.backend

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

class TelefamBackendSecurityEngine(
    private val transportPsk: ByteArray,
    private val otpHmacKey: ByteArray,
    private val fieldEncryptionKey: ByteArray,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val secureRandom = SecureRandom()
    private val seenNonces = ConcurrentHashMap<String, Long>()

    companion object {
        const val REPLAY_WINDOW_MS = 120_000L

        fun fromEnv(): TelefamBackendSecurityEngine {
            val rng = SecureRandom()
            val pskHex = System.getenv("TELEFAM_TRANSPORT_PSK_HEX").orEmpty()
            val psk = if (pskHex.length == 64) hexToBytes(pskHex) else ByteArray(32).also { rng.nextBytes(it) }
            val otpKeyHex = System.getenv("TELEFAM_OTP_HMAC_KEY_HEX").orEmpty()
            val otpKey = if (otpKeyHex.length >= 64) hexToBytes(otpKeyHex) else ByteArray(32).also { rng.nextBytes(it) }
            val fieldKeyHex = System.getenv("TELEFAM_FIELD_KEY_HEX").orEmpty()
            val fieldKey = if (fieldKeyHex.length >= 64) hexToBytes(fieldKeyHex) else ByteArray(32).also { rng.nextBytes(it) }
            return TelefamBackendSecurityEngine(psk, otpKey, fieldKey)
        }

        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun sha256Bytes(input: ByteArray): ByteArray =
            MessageDigest.getInstance("SHA-256").digest(input)

        fun hexToBytes(hex: String): ByteArray {
            val clean = hex.trim()
            require(clean.length % 2 == 0) { "Invalid hex length" }
            return ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }
    }

    fun generateOtpCode(): String {
        val code = secureRandom.nextInt(1_000_000)
        return "%06d".format(code)
    }

    fun generateToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hashOtp(challengeId: String, phoneHash: String, otpCode: String): String {
        val payload = "$challengeId:$phoneHash:$otpCode".toByteArray(Charsets.UTF_8)
        return hmacSha256(otpHmacKey, payload).joinToString("") { "%02x".format(it) }
    }

    fun verifyOtpConstantTime(expectedHex: String, challengeId: String, phoneHash: String, candidateOtp: String): Boolean {
        val actualHex = hashOtp(challengeId, phoneHash, candidateOtp)
        return MessageDigest.isEqual(
            expectedHex.toByteArray(Charsets.UTF_8),
            actualHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun encryptSensitiveField(plaintext: String): String {
        val nonce = ByteArray(12).also { secureRandom.nextBytes(it) }
        val env = encryptWithKey(fieldEncryptionKey, nonce, "telefam-field", plaintext)
        return "${env.nonceB64}:${env.ciphertextB64}:${env.tagB64}"
    }

    fun decryptSensitiveField(encoded: String): String? {
        val parts = encoded.split(':', limit = 3)
        if (parts.size != 3) return null
        val nonce = runCatching { Base64.getDecoder().decode(parts[0]) }.getOrNull() ?: return null
        val ct = runCatching { Base64.getDecoder().decode(parts[1]) }.getOrNull() ?: return null
        val tag = runCatching { Base64.getDecoder().decode(parts[2]) }.getOrNull() ?: return null
        if (nonce.size != 12) return null

        val encKey = hkdfSha256(fieldEncryptionKey, nonce, "telefam-enc-v1")
        val macKey = hkdfSha256(fieldEncryptionKey, nonce, "telefam-mac-v1")
        val expectedTag = hmacSha256(macKey, buildMacInput("telefam-field", nonce, ct))
        if (!MessageDigest.isEqual(expectedTag, tag)) return null
        return String(chacha20Xor(encKey, nonce, ct), Charsets.UTF_8)
    }

    fun encryptEnvelope(aad: String, plaintext: String): TelefamEncryptedEnvelope {
        val nonce = ByteArray(12).also { secureRandom.nextBytes(it) }
        return encryptWithKey(transportPsk, nonce, aad, plaintext)
    }

    fun decryptEnvelope(
        envelope: TelefamEncryptedEnvelope,
        route: String,
        nowMs: Long = clockMs()
    ): String? {
        if (abs(nowMs - envelope.timestampMs) > REPLAY_WINDOW_MS) {
            return null
        }
        cleanupOldNonces(nowMs)
        val replayKey = "${envelope.nonceB64}:${envelope.timestampMs}"
        if (seenNonces.putIfAbsent(replayKey, nowMs) != null) {
            return null
        }

        val aad = "$route|${envelope.timestampMs}|${envelope.deviceFingerprintHash}"
        val nonce = runCatching { Base64.getDecoder().decode(envelope.nonceB64) }.getOrNull() ?: return null
        val ct = runCatching { Base64.getDecoder().decode(envelope.ciphertextB64) }.getOrNull() ?: return null
        val tag = runCatching { Base64.getDecoder().decode(envelope.tagB64) }.getOrNull() ?: return null
        if (nonce.size != 12) return null

        val encKey = hkdfSha256(transportPsk, nonce, "telefam-enc-v1")
        val macKey = hkdfSha256(transportPsk, nonce, "telefam-mac-v1")

        val macInput = buildMacInput(aad, nonce, ct)
        val expectedTag = hmacSha256(macKey, macInput)
        if (!MessageDigest.isEqual(expectedTag, tag)) {
            return null
        }

        val plaintextBytes = chacha20Xor(encKey, nonce, ct)
        return String(plaintextBytes, Charsets.UTF_8)
    }

    private fun cleanupOldNonces(nowMs: Long) {
        if (seenNonces.size > 10_000) {
            seenNonces.entries.removeIf { (_, ts) -> nowMs - ts > REPLAY_WINDOW_MS }
        }
    }

    private fun encryptWithKey(
        psk: ByteArray,
        nonce: ByteArray,
        aad: String,
        plaintext: String
    ): TelefamEncryptedEnvelope {
        val encKey = hkdfSha256(psk, nonce, "telefam-enc-v1")
        val macKey = hkdfSha256(psk, nonce, "telefam-mac-v1")
        val ptBytes = plaintext.toByteArray(Charsets.UTF_8)
        val ct = chacha20Xor(encKey, nonce, ptBytes)
        val macInput = buildMacInput(aad, nonce, ct)
        val tag = hmacSha256(macKey, macInput)
        val nowMs = System.currentTimeMillis()
        return TelefamEncryptedEnvelope(
            keyId = "v1",
            nonceB64 = Base64.getEncoder().encodeToString(nonce),
            ciphertextB64 = Base64.getEncoder().encodeToString(ct),
            tagB64 = Base64.getEncoder().encodeToString(tag),
            timestampMs = nowMs,
            deviceFingerprintHash = ""
        )
    }

    private fun buildMacInput(aad: String, nonce: ByteArray, ct: ByteArray): ByteArray {
        val aadBytes = aad.toByteArray(Charsets.UTF_8)
        return ByteArray(aadBytes.size + 1 + nonce.size + ct.size).apply {
            System.arraycopy(aadBytes, 0, this, 0, aadBytes.size)
            this[aadBytes.size] = 0x1f
            System.arraycopy(nonce, 0, this, aadBytes.size + 1, nonce.size)
            System.arraycopy(ct, 0, this, aadBytes.size + 1 + nonce.size, ct.size)
        }
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: String): ByteArray {
        val actualSalt = if (salt.isEmpty()) ByteArray(32) else salt
        val prk = hmacSha256(actualSalt, ikm)
        val infoBytes = info.toByteArray(Charsets.UTF_8) + byteArrayOf(0x01)
        return hmacSha256(prk, infoBytes)
    }

    private fun chacha20Xor(key: ByteArray, nonce: ByteArray, input: ByteArray): ByteArray {
        val output = ByteArray(input.size)
        var counter = 1
        var offset = 0
        while (offset < input.size) {
            val block = chacha20Block(key, counter++, nonce)
            val chunk = minOf(64, input.size - offset)
            for (i in 0 until chunk) {
                output[offset + i] = (input[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            offset += chunk
        }
        return output
    }

    private fun chacha20Block(key: ByteArray, counter: Int, nonce: ByteArray): ByteArray {
        val keyBuf = ByteBuffer.wrap(key).order(ByteOrder.LITTLE_ENDIAN)
        val nonceBuf = ByteBuffer.wrap(nonce).order(ByteOrder.LITTLE_ENDIAN)
        val state = IntArray(16)
        state[0] = 0x61707865
        state[1] = 0x3320646e
        state[2] = 0x79622d32
        state[3] = 0x6b206574
        for (i in 0 until 8) state[4 + i] = keyBuf.getInt(i * 4)
        state[12] = counter
        state[13] = nonceBuf.getInt(0)
        state[14] = nonceBuf.getInt(4)
        state[15] = nonceBuf.getInt(8)

        val w = state.copyOf()
        repeat(10) {
            qr(w, 0, 4, 8, 12); qr(w, 1, 5, 9, 13); qr(w, 2, 6, 10, 14); qr(w, 3, 7, 11, 15)
            qr(w, 0, 5, 10, 15); qr(w, 1, 6, 11, 12); qr(w, 2, 7, 8, 13); qr(w, 3, 4, 9, 14)
        }
        val out = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until 16) out.putInt(w[i] + state[i])
        return out.array()
    }

    private fun qr(w: IntArray, a: Int, b: Int, c: Int, d: Int) {
        w[a] += w[b]; w[d] = Integer.rotateLeft(w[d] xor w[a], 16)
        w[c] += w[d]; w[b] = Integer.rotateLeft(w[b] xor w[c], 12)
        w[a] += w[b]; w[d] = Integer.rotateLeft(w[d] xor w[a], 8)
        w[c] += w[d]; w[b] = Integer.rotateLeft(w[b] xor w[c], 7)
    }
}
