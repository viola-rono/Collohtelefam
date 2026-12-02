package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamCipherBox
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamThemeMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TelefamSessionAndOfflineTest {

    private class JvmAesGcmCipherBox : TelefamCipherBox {
        private val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        private val rng = SecureRandom()

        override fun encrypt(plaintext: ByteArray): String {
            val iv = ByteArray(12).also { rng.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val ct = cipher.doFinal(plaintext)
            val combined = ByteArray(1 + iv.size + ct.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(ct, 0, combined, 1 + iv.size, ct.size)
            return TelefamNativeCore.encodeBase64(combined)
        }

        override fun decrypt(encoded: String): ByteArray? = runCatching {
            val combined = TelefamNativeCore.decodeBase64(encoded) ?: return null
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ct = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(ct)
        }.getOrNull()
    }

    private class FakeEncryptedSessionStorage(
        private val cipherBox: TelefamCipherBox
    ) : TelefamSessionStorage {
        var encryptedBlob: String? = null
        var theme: TelefamThemeMode = TelefamThemeMode.SYSTEM

        override suspend fun loadSession(): TelefamAuthSessionResponseDto? {
            val blob = encryptedBlob ?: return null
            val bytes = cipherBox.decrypt(blob) ?: return null
            val parts = bytes.toString(Charsets.UTF_8).split("|")
            if (parts.size != 7) return null
            return TelefamAuthSessionResponseDto(
                userId = parts[0],
                sessionToken = parts[1],
                refreshToken = parts[2],
                authMethod = parts[3],
                displayIdentifier = parts[4],
                expiresAtEpochMs = parts[5].toLong(),
                refreshExpiresAtEpochMs = parts[6].toLong()
            )
        }

        override suspend fun saveSession(session: TelefamAuthSessionResponseDto) {
            val raw = listOf(
                session.userId,
                session.sessionToken,
                session.refreshToken,
                session.authMethod,
                session.displayIdentifier,
                session.expiresAtEpochMs.toString(),
                session.refreshExpiresAtEpochMs.toString()
            ).joinToString("|")
            encryptedBlob = cipherBox.encrypt(raw.toByteArray(Charsets.UTF_8))
        }

        override suspend fun clearSession() {
            encryptedBlob = null
        }

        override suspend fun loadThemeMode(): TelefamThemeMode = theme

        override suspend fun saveThemeMode(mode: TelefamThemeMode) {
            theme = mode
        }
    }

    @Test
    fun `encrypted session cache roundtrip protects tokens and survives offline launch`() = runTest {
        val cipher = JvmAesGcmCipherBox()
        val store = FakeEncryptedSessionStorage(cipher)
        val original = TelefamAuthSessionResponseDto(
            userId = "user-99",
            sessionToken = "access-secret-1",
            refreshToken = "refresh-secret-1",
            authMethod = "PHONE_OTP",
            displayIdentifier = "+254 **** 678",
            expiresAtEpochMs = 1_700_000_900_000L,
            refreshExpiresAtEpochMs = 1_702_592_000_000L
        )

        store.saveSession(original)
        val blob = store.encryptedBlob
        assertNotNull(blob)
        // Stored ciphertext must not expose plaintext tokens
        assertEquals(false, blob!!.contains("refresh-secret-1"))

        val loaded = store.loadSession()
        assertEquals(original, loaded)

        // Tampered ciphertext is rejected cleanly without crashing
        store.encryptedBlob = blob.dropLast(4) + "AAAA"
        assertNull(store.loadSession())
    }

    @Test
    fun `theme mode persists across light and dark switching`() = runTest {
        val store = FakeEncryptedSessionStorage(JvmAesGcmCipherBox())
        assertEquals(TelefamThemeMode.SYSTEM, store.loadThemeMode())
        store.saveThemeMode(TelefamThemeMode.DARK)
        assertEquals(TelefamThemeMode.DARK, store.loadThemeMode())
        store.saveThemeMode(TelefamThemeMode.LIGHT)
        assertEquals(TelefamThemeMode.LIGHT, store.loadThemeMode())
    }
}
