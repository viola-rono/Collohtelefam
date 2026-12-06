package com.telefam.tele.app.data.local

import android.content.Context
import com.telefam.tele.app.data.TelefamAndroidKeystoreCipherBox
import com.telefam.tele.app.data.TelefamCipherBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class TelefamEncryptedMediaCache(
    private val rootDir: File,
    private val cipherBox: TelefamCipherBox
) {
    constructor(context: Context) : this(
        rootDir = File(context.applicationContext.filesDir, "telefam_enc_media").apply { mkdirs() },
        cipherBox = TelefamAndroidKeystoreCipherBox(keyAlias = "telefam_media_cache_key_v1")
    )

    private val safeKeyRegex = Regex("^[a-zA-Z0-9._-]{3,96}$")

    suspend fun writeEncrypted(mediaKey: String, rawBytes: ByteArray) = withContext(Dispatchers.IO) {
        if (!safeKeyRegex.matches(mediaKey)) return@withContext
        if (!rootDir.exists()) rootDir.mkdirs()
        val target = resolveSafeFile(mediaKey) ?: return@withContext
        val encryptedText = cipherBox.encrypt(rawBytes)
        target.writeText(encryptedText, Charsets.UTF_8)
    }

    suspend fun readDecrypted(mediaKey: String): ByteArray? = withContext(Dispatchers.IO) {
        if (!safeKeyRegex.matches(mediaKey)) return@withContext null
        val target = resolveSafeFile(mediaKey) ?: return@withContext null
        if (!target.exists()) return@withContext null
        val encoded = runCatching { target.readText(Charsets.UTF_8) }.getOrNull() ?: return@withContext null
        cipherBox.decrypt(encoded)
    }

    suspend fun exists(mediaKey: String): Boolean = withContext(Dispatchers.IO) {
        if (!safeKeyRegex.matches(mediaKey)) return@withContext false
        val target = resolveSafeFile(mediaKey) ?: return@withContext false
        target.exists()
    }

    suspend fun renameKey(oldKey: String, newKey: String) = withContext(Dispatchers.IO) {
        if (!safeKeyRegex.matches(oldKey) || !safeKeyRegex.matches(newKey)) return@withContext
        val src = resolveSafeFile(oldKey) ?: return@withContext
        val dst = resolveSafeFile(newKey) ?: return@withContext
        if (src.exists()) {
            src.copyTo(dst, overwrite = true)
            src.delete()
        }
    }

    suspend fun delete(mediaKey: String) = withContext(Dispatchers.IO) {
        if (!safeKeyRegex.matches(mediaKey)) return@withContext
        resolveSafeFile(mediaKey)?.delete()
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        rootDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun clearNonStickerMedia() = withContext(Dispatchers.IO) {
        rootDir.listFiles()?.forEach { file ->
            if (!file.name.startsWith("stk_")) {
                file.delete()
            }
        }
    }

    private fun resolveSafeFile(mediaKey: String): File? {
        val candidate = File(rootDir, "$mediaKey.enc").canonicalFile
        val rootCanonical = rootDir.canonicalFile
        return if (candidate.parentFile == rootCanonical) candidate else null
    }
}
