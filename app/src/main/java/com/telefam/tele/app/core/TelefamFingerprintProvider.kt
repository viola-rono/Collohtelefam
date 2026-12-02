package com.telefam.tele.app.core

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.util.Locale
import java.util.UUID

private val Context.telefamSecurityDataStore by preferencesDataStore(name = "telefam_security_store")

class TelefamFingerprintProvider(private val context: Context) {

    private val installSaltKey = stringPreferencesKey("telefam_install_salt")

    suspend fun getDeviceFingerprintHash(): String {
        val salt = getOrCreateInstallSalt()
        val canonicalSignals = buildString {
            append("brand=").append(Build.BRAND)
            append("|manufacturer=").append(Build.MANUFACTURER)
            append("|model=").append(Build.MODEL)
            append("|device=").append(Build.DEVICE)
            append("|hardware=").append(Build.HARDWARE)
            append("|sdk=").append(Build.VERSION.SDK_INT)
            append("|locale=").append(Locale.getDefault().toLanguageTag())
            append("|pkg=").append(context.packageName)
        }
        return TelefamNativeCore.computeDeviceFingerprint(canonicalSignals, salt)
    }

    private suspend fun getOrCreateInstallSalt(): String {
        val prefs = context.telefamSecurityDataStore.data.first()
        val existing = prefs[installSaltKey]
        if (!existing.isNullOrBlank()) return existing

        val generated = UUID.randomUUID().toString()
        context.telefamSecurityDataStore.edit { mutable ->
            mutable[installSaltKey] = generated
        }
        return generated
    }
}
