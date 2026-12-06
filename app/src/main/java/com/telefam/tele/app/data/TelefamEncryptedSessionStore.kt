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
    suspend fun loadSavedAccounts(): List<TelefamSavedAccountSummaryDto> = emptyList()
    suspend fun switchActiveAccount(userId: String): TelefamAuthSessionResponseDto? = null
    suspend fun removeSavedAccount(userId: String): TelefamAuthSessionResponseDto? = null
    suspend fun updateSavedAccountProfile(userId: String, profile: TelefamUserProfileDto) {}
    suspend fun beginAddAccountFlow() { clearSession() }
    suspend fun getSavedSessionForUser(userId: String): TelefamAuthSessionResponseDto? = null
}

class TelefamEncryptedSessionStore(
    private val context: Context,
    private val cipherBox: TelefamCipherBox = TelefamAndroidKeystoreCipherBox()
) : TelefamSessionStorage {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val sessionAdapter = moshi.adapter(TelefamAuthSessionResponseDto::class.java)
    private val vaultAdapter = moshi.adapter(TelefamMultiAccountVaultDto::class.java)
    private val sessionBlobKey = stringPreferencesKey("telefam_encrypted_session_blob")
    private val vaultBlobKey = stringPreferencesKey("telefam_encrypted_multi_account_vault_v2")
    private val themeModeKey = stringPreferencesKey("telefam_theme_mode")
    private val vaultMutex = Mutex()

    private suspend fun readVaultLocked(): TelefamMultiAccountVaultDto {
        val prefs = runCatching { context.telefamSecureSessionDataStore.data.first() }.getOrNull()
            ?: return TelefamMultiAccountVaultDto()
        val encryptedVault = prefs[vaultBlobKey]
        if (encryptedVault != null) {
            val decrypted = cipherBox.decrypt(encryptedVault)?.toString(Charsets.UTF_8)
            val parsed = decrypted?.let { runCatching { vaultAdapter.fromJson(it) }.getOrNull() }
            if (parsed != null) return parsed
        }
        // Migrate legacy single-session blob on first read
        val legacyBlob = prefs[sessionBlobKey] ?: return TelefamMultiAccountVaultDto()
        val legacyJson = cipherBox.decrypt(legacyBlob)?.toString(Charsets.UTF_8) ?: return TelefamMultiAccountVaultDto()
        val legacySession = runCatching { sessionAdapter.fromJson(legacyJson) }.getOrNull()
            ?: return TelefamMultiAccountVaultDto()
        val migrated = TelefamMultiAccountVaultDto(
            activeUserId = legacySession.userId,
            sessionsByUserId = mapOf(legacySession.userId to legacySession),
            lastActiveByUserId = mapOf(legacySession.userId to System.currentTimeMillis())
        )
        writeVaultLocked(migrated)
        return migrated
    }

    private suspend fun writeVaultLocked(vault: TelefamMultiAccountVaultDto) {
        val jsonBytes = vaultAdapter.toJson(vault).toByteArray(Charsets.UTF_8)
        val encryptedVault = cipherBox.encrypt(jsonBytes)
        val activeSession = vault.activeUserId?.let { vault.sessionsByUserId[it] }
        context.telefamSecureSessionDataStore.edit { prefs ->
            prefs[vaultBlobKey] = encryptedVault
            if (activeSession != null) {
                prefs[sessionBlobKey] = cipherBox.encrypt(sessionAdapter.toJson(activeSession).toByteArray(Charsets.UTF_8))
            } else {
                prefs.remove(sessionBlobKey)
            }
        }
    }

    override suspend fun loadSession(): TelefamAuthSessionResponseDto? = vaultMutex.withLock {
        val vault = readVaultLocked()
        val activeId = vault.activeUserId ?: return@withLock null
        vault.sessionsByUserId[activeId]
    }

    override suspend fun saveSession(session: TelefamAuthSessionResponseDto) = vaultMutex.withLock {
        val vault = readVaultLocked()
        val existing = vault.sessionsByUserId[session.userId]
        val mergedProfile = session.profile ?: existing?.profile
        val mergedSession = session.copy(profile = mergedProfile)
        val nextSessions = vault.sessionsByUserId.toMutableMap().apply {
            put(session.userId, mergedSession)
        }
        val nextLastActive = vault.lastActiveByUserId.toMutableMap().apply {
            put(session.userId, System.currentTimeMillis())
        }
        writeVaultLocked(
            TelefamMultiAccountVaultDto(
                activeUserId = session.userId,
                sessionsByUserId = nextSessions,
                lastActiveByUserId = nextLastActive
            )
        )
    }

    override suspend fun clearSession() = vaultMutex.withLock {
        val vault = readVaultLocked()
        val activeId = vault.activeUserId ?: return@withLock
        val nextSessions = vault.sessionsByUserId.toMutableMap().apply { remove(activeId) }
        val nextLastActive = vault.lastActiveByUserId.toMutableMap().apply { remove(activeId) }
        writeVaultLocked(
            TelefamMultiAccountVaultDto(
                activeUserId = null,
                sessionsByUserId = nextSessions,
                lastActiveByUserId = nextLastActive
            )
        )
    }

    override suspend fun loadSavedAccounts(): List<TelefamSavedAccountSummaryDto> = vaultMutex.withLock {
        val vault = readVaultLocked()
        vault.sessionsByUserId.values.map { session ->
            val p = session.profile
            TelefamSavedAccountSummaryDto(
                userId = session.userId,
                displayName = p?.displayName?.takeIf { it.isNotBlank() } ?: "Telefam User",
                username = p?.username?.takeIf { it.isNotBlank() } ?: ("tele" + session.userId.take(4).lowercase()),
                displayIdentifier = session.displayIdentifier,
                authMethod = session.authMethod,
                avatarMediaId = p?.avatarMediaId,
                lastActiveEpochMs = vault.lastActiveByUserId[session.userId] ?: 0L
            )
        }.sortedByDescending { it.lastActiveEpochMs }
    }

    override suspend fun switchActiveAccount(userId: String): TelefamAuthSessionResponseDto? = vaultMutex.withLock {
        val vault = readVaultLocked()
        val target = vault.sessionsByUserId[userId] ?: return@withLock null
        val nextLastActive = vault.lastActiveByUserId.toMutableMap().apply {
            put(userId, System.currentTimeMillis())
        }
        writeVaultLocked(
            vault.copy(
                activeUserId = userId,
                lastActiveByUserId = nextLastActive
            )
        )
        target
    }

    override suspend fun removeSavedAccount(userId: String): TelefamAuthSessionResponseDto? = vaultMutex.withLock {
        val vault = readVaultLocked()
        val wasActive = vault.activeUserId == userId
        val nextSessions = vault.sessionsByUserId.toMutableMap().apply { remove(userId) }
        val nextLastActive = vault.lastActiveByUserId.toMutableMap().apply { remove(userId) }
        val nextActiveId = if (wasActive) {
            nextSessions.keys.maxByOrNull { nextLastActive[it] ?: 0L }
        } else {
            vault.activeUserId
        }
        writeVaultLocked(
            TelefamMultiAccountVaultDto(
                activeUserId = nextActiveId,
                sessionsByUserId = nextSessions,
                lastActiveByUserId = nextLastActive
            )
        )
        nextActiveId?.let { nextSessions[it] }
    }

    override suspend fun updateSavedAccountProfile(userId: String, profile: TelefamUserProfileDto) = vaultMutex.withLock {
        val vault = readVaultLocked()
        val existing = vault.sessionsByUserId[userId] ?: return@withLock
        val nextSessions = vault.sessionsByUserId.toMutableMap().apply {
            put(userId, existing.copy(profile = profile))
        }
        writeVaultLocked(vault.copy(sessionsByUserId = nextSessions))
    }

    override suspend fun beginAddAccountFlow() = vaultMutex.withLock {
        val vault = readVaultLocked()
        if (vault.activeUserId != null) {
            writeVaultLocked(vault.copy(activeUserId = null))
        }
    }

    override suspend fun getSavedSessionForUser(userId: String): TelefamAuthSessionResponseDto? = vaultMutex.withLock {
        readVaultLocked().sessionsByUserId[userId]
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
