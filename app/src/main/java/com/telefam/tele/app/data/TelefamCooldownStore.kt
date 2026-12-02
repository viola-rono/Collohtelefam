package com.telefam.tele.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.telefamCooldownDataStore by preferencesDataStore(name = "telefam_cooldown_store")

data class TelefamPersistedCooldown(
    val phoneE164: String,
    val sendAttemptCount: Int,
    val cooldownUntilEpochMs: Long,
    val currentTierSeconds: Long
)

class TelefamCooldownStore(private val context: Context) {

    private val phoneKey = stringPreferencesKey("cooldown_phone")
    private val countKey = intPreferencesKey("cooldown_send_count")
    private val untilKey = longPreferencesKey("cooldown_until_ms")
    private val tierKey = longPreferencesKey("cooldown_tier_sec")
    private val windowResetKey = longPreferencesKey("cooldown_window_reset_ms")

    suspend fun load(phoneE164: String): TelefamPersistedCooldown? {
        val prefs = context.telefamCooldownDataStore.data.first()
        val storedPhone = prefs[phoneKey] ?: return null
        if (storedPhone != phoneE164) return null
        val now = System.currentTimeMillis()
        val resetAt = prefs[windowResetKey] ?: 0L
        if (now > resetAt) return null
        return TelefamPersistedCooldown(
            phoneE164 = storedPhone,
            sendAttemptCount = prefs[countKey] ?: 0,
            cooldownUntilEpochMs = prefs[untilKey] ?: 0L,
            currentTierSeconds = prefs[tierKey] ?: 60L
        )
    }

    suspend fun save(
        phoneE164: String,
        sendAttemptCount: Int,
        cooldownUntilEpochMs: Long,
        currentTierSeconds: Long
    ) {
        val resetWindowMs = System.currentTimeMillis() + 24L * 60 * 60 * 1000L
        context.telefamCooldownDataStore.edit { prefs ->
            prefs[phoneKey] = phoneE164
            prefs[countKey] = sendAttemptCount
            prefs[untilKey] = cooldownUntilEpochMs
            prefs[tierKey] = currentTierSeconds
            prefs[windowResetKey] = maxOf(resetWindowMs, cooldownUntilEpochMs + 3600_000L)
        }
    }

    suspend fun clear() {
        context.telefamCooldownDataStore.edit { it.clear() }
    }
}
