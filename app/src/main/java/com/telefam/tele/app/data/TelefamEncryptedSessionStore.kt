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
import kotlinx.coroutines.flow.first
import java.security.KeyStore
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
