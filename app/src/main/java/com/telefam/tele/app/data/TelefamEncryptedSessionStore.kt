package com.telefam.tele.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamNativeCore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.telefamSecureSessionDataStore by preferencesDataStore(name = "telefam_secure_session_store")

enum class TelefamThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

interface TelefamCipherBox {
    fun encrypt(plaintext: ByteArray): String
    fun decrypt(encoded: String): ByteArray?
}

class TelefamAndroidKeystoreCipherBox(
    private val keyAlias: String = "telefam_session_master_key_v1"
) : TelefamCipherBox {

    override fun encrypt(plaintext: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        return TelefamNativeCore.encodeBase64(combined)
    }

    override fun decrypt(encoded: String): ByteArray? {
        return runCatching {
            val combined = TelefamNativeCore.decodeBase64(encoded) ?: return null
            if (combined.size < 14) return null
            val ivLen = combined[0].toInt() and 0xFF
            if (ivLen != 12 || combined.size <= 1 + ivLen + 16) return null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            cipher.doFinal(ciphertext)
        }.getOrNull()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

interface TelefamSessionStorage {
    suspend fun loadSession(): TelefamAuthSessionResponseDto?
    suspend fun saveSession(session: TelefamAuthSessionResponseDto)
    suspend fun clearSession()
    suspend fun loadThemeMode(): TelefamThemeMode
    suspend fun saveThemeMode(mode: TelefamThemeMode)
}

class TelefamEncryptedSessionStore(
    private val context: Context,
    private val cipherBox: TelefamCipherBox = TelefamAndroidKeystoreCipherBox()
) : TelefamSessionStorage {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val sessionAdapter = moshi.adapter(TelefamAuthSessionResponseDto::class.java)
    private val sessionBlobKey = stringPreferencesKey("telefam_encrypted_session_blob")
    private val themeModeKey = stringPreferencesKey("telefam_theme_mode")

    override suspend fun loadSession(): TelefamAuthSessionResponseDto? {
        val prefs = runCatching { context.telefamSecureSessionDataStore.data.first() }.getOrNull()
            ?: return null
        val encryptedBlob = prefs[sessionBlobKey] ?: return null
        val decryptedBytes = cipherBox.decrypt(encryptedBlob) ?: return null
        val json = decryptedBytes.toString(Charsets.UTF_8)
        return runCatching { sessionAdapter.fromJson(json) }.getOrNull()
    }

    override suspend fun saveSession(session: TelefamAuthSessionResponseDto) {
        val jsonBytes = sessionAdapter.toJson(session).toByteArray(Charsets.UTF_8)
        val encryptedBlob = cipherBox.encrypt(jsonBytes)
        context.telefamSecureSessionDataStore.edit { prefs ->
            prefs[sessionBlobKey] = encryptedBlob
        }
    }

    override suspend fun clearSession() {
        context.telefamSecureSessionDataStore.edit { prefs ->
            prefs.remove(sessionBlobKey)
        }
    }

    override suspend fun loadThemeMode(): TelefamThemeMode {
        val prefs = runCatching { context.telefamSecureSessionDataStore.data.first() }.getOrNull()
            ?: return TelefamThemeMode.SYSTEM
        val raw = prefs[themeModeKey] ?: return TelefamThemeMode.SYSTEM
        return runCatching { TelefamThemeMode.valueOf(raw) }.getOrDefault(TelefamThemeMode.SYSTEM)
    }

    override suspend fun saveThemeMode(mode: TelefamThemeMode) {
        context.telefamSecureSessionDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }
}

sealed class TelefamSessionRefreshOutcome {
    data class Valid(val session: TelefamAuthSessionResponseDto) : TelefamSessionRefreshOutcome()
    data object Unauthorized : TelefamSessionRefreshOutcome()
    data object TransientFailure : TelefamSessionRefreshOutcome()
}

/**
 * Serializes refresh-token rotation across ViewModel, ProfileRepository, ChatRepository,
 * and WorkManager in the same process so concurrent callers never reuse a rotated refresh token.
 */
object TelefamSessionRefreshCoordinator {
    private val userMutexes = ConcurrentHashMap<String, Mutex>()
    private val _sessionUpdates = MutableSharedFlow<TelefamAuthSessionResponseDto>(extraBufferCapacity = 16)
    val sessionUpdates: SharedFlow<TelefamAuthSessionResponseDto> = _sessionUpdates.asSharedFlow()

    private fun mutexFor(userId: String): Mutex = userMutexes.computeIfAbsent(userId) { Mutex() }

    suspend fun ensureValidAccessToken(
        sessionStorage: TelefamSessionStorage,
        authApi: TelefamAuthApi,
        deviceFpHashProvider: suspend () -> String,
        clockMs: () -> Long = { System.currentTimeMillis() }
    ): TelefamSessionRefreshOutcome {
        val initial = sessionStorage.loadSession() ?: return TelefamSessionRefreshOutcome.Unauthorized
        val now = clockMs()
        if (initial.refreshToken.isBlank()) {
            return if (initial.expiresAtEpochMs > now) {
                TelefamSessionRefreshOutcome.Valid(initial)
            } else {
                TelefamSessionRefreshOutcome.Unauthorized
            }
        }
        if (now + 120_000L < initial.expiresAtEpochMs) {
            return TelefamSessionRefreshOutcome.Valid(initial)
        }
        return mutexFor(initial.userId).withLock {
            val latest = sessionStorage.loadSession() ?: return@withLock TelefamSessionRefreshOutcome.Unauthorized
            val lockNow = clockMs()
            if (lockNow + 120_000L < latest.expiresAtEpochMs || latest.refreshToken.isBlank()) {
                return@withLock TelefamSessionRefreshOutcome.Valid(latest)
            }
            val fpHash = deviceFpHashProvider()
            when (val res = authApi.refreshSession(latest.refreshToken, fpHash)) {
                is TelefamResult.Success -> {
                    sessionStorage.saveSession(res.data)
                    _sessionUpdates.tryEmit(res.data)
                    TelefamSessionRefreshOutcome.Valid(res.data)
                }
                is TelefamResult.Failure -> {
                    if (res.error is TelefamApiFailure.Unauthorized) {
                        TelefamSessionRefreshOutcome.Unauthorized
                    } else {
                        TelefamSessionRefreshOutcome.TransientFailure
                    }
                }
            }
        }
    }

    suspend fun forceRefreshSession(
        sessionStorage: TelefamSessionStorage,
        authApi: TelefamAuthApi,
        failedAccessToken: String?,
        deviceFpHashProvider: suspend () -> String,
        clockMs: () -> Long = { System.currentTimeMillis() }
    ): TelefamSessionRefreshOutcome {
        val initial = sessionStorage.loadSession() ?: return TelefamSessionRefreshOutcome.Unauthorized
        return mutexFor(initial.userId).withLock {
            val latest = sessionStorage.loadSession() ?: return@withLock TelefamSessionRefreshOutcome.Unauthorized
            val now = clockMs()
            // Another coroutine in this process already rotated the token since caller used failedAccessToken
            if (!failedAccessToken.isNullOrBlank() &&
                latest.sessionToken != failedAccessToken &&
                now + 30_000L < latest.expiresAtEpochMs
            ) {
                return@withLock TelefamSessionRefreshOutcome.Valid(latest)
            }
            if (latest.refreshToken.isBlank()) {
                return@withLock TelefamSessionRefreshOutcome.TransientFailure
            }
            val fpHash = deviceFpHashProvider()
            when (val res = authApi.refreshSession(latest.refreshToken, fpHash)) {
                is TelefamResult.Success -> {
                    sessionStorage.saveSession(res.data)
                    _sessionUpdates.tryEmit(res.data)
                    TelefamSessionRefreshOutcome.Valid(res.data)
                }
                is TelefamResult.Failure -> {
                    if (res.error is TelefamApiFailure.Unauthorized) {
                        TelefamSessionRefreshOutcome.Unauthorized
                    } else {
                        TelefamSessionRefreshOutcome.TransientFailure
                    }
                }
            }
        }
    }
}
