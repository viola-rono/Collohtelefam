package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.ui.auth.TelefamAuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelefamSecurityAndCooldownTest {

    @Test
    fun `escalating cooldown schedule matches 60s, 60s, 2m, 1h, 24h`() {
        assertEquals(60L, TelefamNativeCore.cooldownSecondsForAttempt(1))
        assertEquals(60L, TelefamNativeCore.cooldownSecondsForAttempt(2))
        assertEquals(120L, TelefamNativeCore.cooldownSecondsForAttempt(3))
        assertEquals(3600L, TelefamNativeCore.cooldownSecondsForAttempt(4))
        assertEquals(86400L, TelefamNativeCore.cooldownSecondsForAttempt(5))
        assertEquals(86400L, TelefamNativeCore.cooldownSecondsForAttempt(8))
    }

    @Test
    fun `duration formatter formats minutes and hours accurately`() {
        assertEquals("01:00", TelefamAuthViewModel.formatDuration(60L))
        assertEquals("02:00", TelefamAuthViewModel.formatDuration(120L))
        assertEquals("01:00:00", TelefamAuthViewModel.formatDuration(3600L))
        assertEquals("24:00:00", TelefamAuthViewModel.formatDuration(86400L))
    }

    @Test
    fun `e164 normalization strips leading zero and non digits`() {
        assertEquals("+254712345678", TelefamNativeCore.normalizeE164("+254", "0712 345 678"))
        assertEquals("+14155552671", TelefamNativeCore.normalizeE164("+1", "(415) 555-2671"))
    }

    @Test
    fun `chacha20 hmac envelope roundtrip and aad tamper rejection`() {
        val psk = ByteArray(32) { (it + 7).toByte() }
        val aad = "/api/v1/auth/otp/send|1700000000|fp123"
        val plaintext = """{"phoneE164":"+254712345678"}"""

        val encrypted = TelefamNativeCore.encryptEnvelope(psk, aad, plaintext)
        val decrypted = TelefamNativeCore.decryptEnvelope(
            psk32 = psk,
            nonceB64 = encrypted.nonceB64,
            aad = aad,
            ciphertextB64 = encrypted.ciphertextB64,
            tagB64 = encrypted.tagB64
        )
        assertEquals(plaintext, decrypted)

        val tampered = TelefamNativeCore.decryptEnvelope(
            psk32 = psk,
            nonceB64 = encrypted.nonceB64,
            aad = "/api/v1/auth/otp/verify|1700000000|fp123",
            ciphertextB64 = encrypted.ciphertextB64,
            tagB64 = encrypted.tagB64
        )
        assertNull(tampered)
    }

    @Test
    fun `country list covers world countries and supports name and dial code search`() {
        assertTrue(TelefamCountries.all.size > 230)
        val kenya = TelefamCountries.filter("254")
        assertNotNull(kenya.firstOrNull { it.iso2 == "KE" })
        val japan = TelefamCountries.filter("Japan")
        assertEquals("JP", japan.first().iso2)
    }
}
