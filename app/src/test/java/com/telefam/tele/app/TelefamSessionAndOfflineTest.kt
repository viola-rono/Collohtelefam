package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamCipherBox
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamThemeMode
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    @Test
    fun `single flight session refresh coordinator serializes concurrent callers and caches new tokens`() = runTest {
        val store = FakeEncryptedSessionStorage(JvmAesGcmCipherBox())
        var now = 1_700_000_000_000L
        store.saveSession(
            TelefamAuthSessionResponseDto(
                userId = "user-99",
                sessionToken = "tok-old",
                refreshToken = "ref-old",
                authMethod = "GOOGLE",
                displayIdentifier = "user@telefam.app",
                expiresAtEpochMs = now + 30_000L, // inside 120s proactive refresh window
                refreshExpiresAtEpochMs = now + 90L * 24 * 60 * 60 * 1000L
            )
        )
        var refreshCalls = 0
        val fakeApi = object : com.telefam.tele.app.data.TelefamAuthApi {
            override suspend fun refreshSession(refreshToken: String, deviceFpHash: String): com.telefam.tele.app.data.TelefamResult<TelefamAuthSessionResponseDto> {
                refreshCalls += 1
                kotlinx.coroutines.delay(25L)
                return com.telefam.tele.app.data.TelefamResult.Success(
                    TelefamAuthSessionResponseDto(
                        userId = "user-99",
                        sessionToken = "tok-new-$refreshCalls",
                        refreshToken = "ref-new-$refreshCalls",
                        authMethod = "GOOGLE",
                        displayIdentifier = "user@telefam.app",
                        expiresAtEpochMs = now + 3_600_000L,
                        refreshExpiresAtEpochMs = now + 90L * 24 * 60 * 60 * 1000L
                    )
                )
            }
            override suspend fun sendOtp(phoneE164: String, countryIso: String, deviceFpHash: String) = throw NotImplementedError()
            override suspend fun verifyOtp(challengeId: String, phoneE164: String, otpCode: String, deviceFpHash: String) = throw NotImplementedError()
            override suspend fun authenticateWithGoogle(idToken: String, deviceFpHash: String) = throw NotImplementedError()
            override suspend fun logout(sessionToken: String, deviceFpHash: String, refreshToken: String?) = com.telefam.tele.app.data.TelefamResult.Success(Unit)
            override suspend fun fetchProfile(sessionToken: String, deviceFpHash: String) = throw NotImplementedError()
            override suspend fun updateProfile(request: com.telefam.tele.app.data.TelefamUpdateProfileRequestDto) = throw NotImplementedError()
            override suspend fun uploadSanitizedMedia(request: com.telefam.tele.app.data.TelefamUploadMediaRequestDto) = throw NotImplementedError()
            override suspend fun downloadSanitizedMedia(sessionToken: String, deviceFpHash: String, mediaId: String) = throw NotImplementedError()
            override suspend fun listContactsDirectory(request: com.telefam.tele.app.data.TelefamContactsDirectoryRequestDto) = throw NotImplementedError()
            override suspend fun fetchContactProfile(request: com.telefam.tele.app.data.TelefamViewUserProfileRequestDto) = throw NotImplementedError()
            override suspend fun mutateFollow(request: com.telefam.tele.app.data.TelefamFollowActionRequestDto) = throw NotImplementedError()
            override suspend fun setContactNickname(request: com.telefam.tele.app.data.TelefamSetNicknameRequestDto) = throw NotImplementedError()
            override suspend fun setUserBlockState(request: com.telefam.tele.app.data.TelefamBlockUserRequestDto) = throw NotImplementedError()
            override suspend fun submitUserReport(request: com.telefam.tele.app.data.TelefamReportUserRequestDto) = throw NotImplementedError()
            override suspend fun fetchPrivacySettings(request: com.telefam.tele.app.data.TelefamGetSettingsRequestDto) = throw NotImplementedError()
            override suspend fun updatePrivacySettings(request: com.telefam.tele.app.data.TelefamUpdatePrivacyRequestDto) = throw NotImplementedError()
            override suspend fun fetchAppearanceSettings(request: com.telefam.tele.app.data.TelefamGetSettingsRequestDto) = throw NotImplementedError()
            override suspend fun updateAppearanceSettings(request: com.telefam.tele.app.data.TelefamUpdateAppearanceRequestDto) = throw NotImplementedError()
            override suspend fun registerE2eeKeys(request: com.telefam.tele.app.data.TelefamRegisterE2eeKeysRequestDto) = throw NotImplementedError()
            override suspend fun fetchE2eeBundle(request: com.telefam.tele.app.data.TelefamFetchE2eeBundleRequestDto) = throw NotImplementedError()
            override suspend fun saveE2eeBackup(request: com.telefam.tele.app.data.TelefamSaveE2eeBackupRequestDto) = throw NotImplementedError()
            override suspend fun restoreE2eeBackup(request: com.telefam.tele.app.data.TelefamRestoreE2eeBackupRequestDto) = throw NotImplementedError()
            override suspend fun listConversations(request: com.telefam.tele.app.data.TelefamListConversationsRequestDto) = throw NotImplementedError()
            override suspend fun listMessages(request: com.telefam.tele.app.data.TelefamListMessagesRequestDto) = throw NotImplementedError()
            override suspend fun sendChatMessage(request: com.telefam.tele.app.data.TelefamSendChatMessageRequestDto) = throw NotImplementedError()
            override suspend fun markChatReceipt(request: com.telefam.tele.app.data.TelefamChatReceiptRequestDto) = throw NotImplementedError()
            override suspend fun updateChatPreferences(request: com.telefam.tele.app.data.TelefamUpdateChatPrefsRequestDto) = throw NotImplementedError()
            override suspend fun listChatMediaHistory(request: com.telefam.tele.app.data.TelefamChatMediaHistoryRequestDto) = throw NotImplementedError()
            override suspend fun queryStickerCatalog(request: com.telefam.tele.app.data.TelefamStickerCatalogRequestDto) = throw NotImplementedError()
        }

        val results = coroutineScope {
            val scope = this
            (1..3).map {
                scope.async {
                    com.telefam.tele.app.data.TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                        sessionStorage = store,
                        authApi = fakeApi,
                        deviceFpHashProvider = { "fp-1" },
                        clockMs = { now }
                    )
                }
            }.awaitAll()
        }
        assertEquals(1, refreshCalls)
        results.forEach { outcome ->
            val valid = outcome as com.telefam.tele.app.data.TelefamSessionRefreshOutcome.Valid
            assertEquals("tok-new-1", valid.session.sessionToken)
        }

        // Calling forceRefreshSession with the stale access token short-circuits without hitting the server again
        val forced = com.telefam.tele.app.data.TelefamSessionRefreshCoordinator.forceRefreshSession(
            sessionStorage = store,
            authApi = fakeApi,
            failedAccessToken = "tok-old",
            deviceFpHashProvider = { "fp-1" },
            clockMs = { now }
        )
        assertEquals(1, refreshCalls)
        assertEquals("tok-new-1", (forced as com.telefam.tele.app.data.TelefamSessionRefreshOutcome.Valid).session.sessionToken)
    }
}
