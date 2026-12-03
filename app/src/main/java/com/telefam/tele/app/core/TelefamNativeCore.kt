package com.telefam.tele.app.core

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class TelefamNativeEnvelopeParts(
    val nonceB64: String,
    val ciphertextB64: String,
    val tagB64: String
)

object TelefamNativeCore {
    private val nativeLoaded: Boolean = try {
        System.loadLibrary("telefam_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    private val secureRandom = SecureRandom()

    private external fun nativeNormalizeE164(dialCode: String, nationalNumber: String): String
    private external fun nativeComputeDeviceFingerprint(canonicalSignals: String, appSalt: String): String
    private external fun nativeCooldownSecondsForAttempt(attemptCount: Int): Long
    private external fun nativeEncryptEnvelope(
        pskBytes: ByteArray,
        nonceBytes: ByteArray,
        aad: String,
        plaintext: String
    ): String

    private external fun nativeDecryptEnvelope(
        pskBytes: ByteArray,
        nonceB64: String,
        aad: String,
        ciphertextB64: String,
        tagB64: String
    ): String?

    private external fun nativeDeriveBackupWrappingKey(
        secret: String,
        saltBytes: ByteArray,
        iterations: Int
    ): ByteArray

    private external fun nativeFormatSafetyNumberBlocks(digits60: String): String

    private external fun nativeComputeStickerCacheDigest(stickerId: String, mediaUrl: String): String

    fun normalizeE164(dialCode: String, nationalNumber: String): String {
        if (nativeLoaded) {
            return nativeNormalizeE164(dialCode, nationalNumber)
        }
        val dialDigits = dialCode.filter { it.isDigit() }
        val natDigits = nationalNumber.filter { it.isDigit() }.trimStart('0')
        if (dialDigits.isEmpty() || natDigits.isEmpty()) return ""
        return "+$dialDigits$natDigits"
    }

    fun computeDeviceFingerprint(canonicalSignals: String, appSalt: String): String {
        if (nativeLoaded) {
            return nativeComputeDeviceFingerprint(canonicalSignals, appSalt)
        }
        val mac = hmacSha256(appSalt.toByteArray(Charsets.UTF_8), canonicalSignals.toByteArray(Charsets.UTF_8))
        return mac.joinToString("") { "%02x".format(it) }
    }

    fun cooldownSecondsForAttempt(sendAttemptCount: Int): Long {
        if (nativeLoaded) {
            return nativeCooldownSecondsForAttempt(sendAttemptCount)
        }
        return when {
            sendAttemptCount <= 1 -> 60L
            sendAttemptCount == 2 -> 60L
            sendAttemptCount == 3 -> 120L
            sendAttemptCount == 4 -> 3600L
            else -> 86400L
        }
    }

    fun encryptEnvelope(psk32: ByteArray, aad: String, plaintext: String): TelefamNativeEnvelopeParts {
        val nonce = ByteArray(12).also { secureRandom.nextBytes(it) }
        if (nativeLoaded) {
            val packed = nativeEncryptEnvelope(psk32, nonce, aad, plaintext)
            val parts = packed.split('|', limit = 3)
            if (parts.size == 3) {
                return TelefamNativeEnvelopeParts(parts[0], parts[1], parts[2])
            }
        }
        val encKey = hkdfSha256(psk32, nonce, "telefam-enc-v1")
        val macKey = hkdfSha256(psk32, nonce, "telefam-mac-v1")
        val ct = chacha20Xor(encKey, nonce, plaintext.toByteArray(Charsets.UTF_8))
        val macInput = buildMacInput(aad, nonce, ct)
        val tag = hmacSha256(macKey, macInput)
        return TelefamNativeEnvelopeParts(
            nonceB64 = encodeBase64(nonce),
            ciphertextB64 = encodeBase64(ct),
            tagB64 = encodeBase64(tag)
        )
    }

    fun decryptEnvelope(
        psk32: ByteArray,
        nonceB64: String,
        aad: String,
        ciphertextB64: String,
        tagB64: String
    ): String? {
        if (nativeLoaded) {
            return nativeDecryptEnvelope(psk32, nonceB64, aad, ciphertextB64, tagB64)
        }
        val nonce = decodeBase64(nonceB64) ?: return null
        val ct = decodeBase64(ciphertextB64) ?: return null
        val tag = decodeBase64(tagB64) ?: return null
        if (nonce.size != 12) return null

        val encKey = hkdfSha256(psk32, nonce, "telefam-enc-v1")
        val macKey = hkdfSha256(psk32, nonce, "telefam-mac-v1")
        val expectedTag = hmacSha256(macKey, buildMacInput(aad, nonce, ct))
        if (!MessageDigest.isEqual(expectedTag, tag)) return null

        val pt = chacha20Xor(encKey, nonce, ct)
        return String(pt, Charsets.UTF_8)
    }

    fun deriveBackupWrappingKey(secret: String, salt: ByteArray, iterations: Int = 10000): ByteArray {
        val safeIters = maxOf(1000, iterations)
        if (nativeLoaded) {
            return nativeDeriveBackupWrappingKey(secret, salt, safeIters)
        }
        val keyBytes = secret.toByteArray(Charsets.UTF_8)
        val blockInput = salt + byteArrayOf(0x00, 0x00, 0x00, 0x01)
        var u = hmacSha256(keyBytes, blockInput)
        val result = u.copyOf()
        for (i in 1 until safeIters) {
            u = hmacSha256(keyBytes, u)
            for (b in 0 until 32) {
                result[b] = (result[b].toInt() xor u[b].toInt()).toByte()
            }
        }
        return result
    }

    fun formatSafetyNumberBlocks(digits60: String): String {
        if (nativeLoaded) {
            return nativeFormatSafetyNumberBlocks(digits60)
        }
        val clean = digits60.filter { it.isDigit() }
        if (clean.isEmpty()) return ""
        val sb = StringBuilder(clean.length + 12)
        clean.forEachIndexed { i, ch ->
            if (i > 0 && i % 5 == 0) {
                sb.append(if ((i / 5) % 4 == 0) '\n' else ' ')
            }
            sb.append(ch)
        }
        return sb.toString()
    }

    fun computeStickerCacheDigest(stickerId: String, mediaUrl: String): String {
        if (nativeLoaded) {
            return nativeComputeStickerCacheDigest(stickerId, mediaUrl)
        }
        val bytes = "$stickerId|$mediaUrl".toByteArray(Charsets.UTF_8)
        return sha256Bytes(bytes).joinToString("") { "%02x".format(it) }
    }

    fun sha256Bytes(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        require(clean.length % 2 == 0) { "Invalid hex" }
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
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

    internal fun encodeBase64(input: ByteArray): String {
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xff
            val b1 = if (i + 1 < input.size) input[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < input.size) input[i + 2].toInt() and 0xff else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(table[(triple ushr 18) and 0x3f])
            sb.append(table[(triple ushr 12) and 0x3f])
            sb.append(if (i + 1 < input.size) table[(triple ushr 6) and 0x3f] else '=')
            sb.append(if (i + 2 < input.size) table[triple and 0x3f] else '=')
            i += 3
        }
        return sb.toString()
    }

    internal fun decodeBase64(input: String): ByteArray? {
        val clean = input.trim()
        if (clean.length % 4 != 0) return null
        fun decodeChar(c: Char): Int = when (c) {
            in 'A'..'Z' -> c - 'A'
            in 'a'..'z' -> c - 'a' + 26
            in '0'..'9' -> c - '0' + 52
            '+' -> 62
            '/' -> 63
            '=' -> -2
            else -> -1
        }
        val out = ArrayList<Byte>((clean.length / 4) * 3)
        var i = 0
        while (i < clean.length) {
            val v0 = decodeChar(clean[i])
            val v1 = decodeChar(clean[i + 1])
            val v2 = decodeChar(clean[i + 2])
            val v3 = decodeChar(clean[i + 3])
            if (v0 < 0 || v1 < 0 || v2 == -1 || v3 == -1) return null
            val triple = (v0 shl 18) or (v1 shl 12) or ((if (v2 >= 0) v2 else 0) shl 6) or (if (v3 >= 0) v3 else 0)
            out.add(((triple ushr 16) and 0xff).toByte())
            if (v2 >= 0) out.add(((triple ushr 8) and 0xff).toByte())
            if (v3 >= 0) out.add((triple and 0xff).toByte())
            i += 4
        }
        return out.toByteArray()
    }
}
