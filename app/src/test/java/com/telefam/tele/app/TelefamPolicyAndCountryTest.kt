package com.telefam.tele.app

import com.telefam.tele.app.core.TelefamCountryDetector
import com.telefam.tele.app.core.TelefamCountrySignalSource
import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamCountries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TelefamPolicyAndCountryTest {

    @Test
    fun `country detector prioritizes carrier and consensus signals without hardcoding a single country`() {
        val usResult = TelefamCountryDetector.selectBestCandidate(
            listOf(
                "US" to TelefamCountrySignalSource.CARRIER_NETWORK,
                "US" to TelefamCountrySignalSource.TIMEZONE,
                "GB" to TelefamCountrySignalSource.DEVICE_LOCALE
            )
        )
        assertEquals("US", usResult.country.iso2)
        assertEquals("+1", usResult.country.dialCode)
        assertTrue(usResult.matchedSignals.contains(TelefamCountrySignalSource.CARRIER_NETWORK))

        val jpResult = TelefamCountryDetector.selectBestCandidate(
            listOf(
                "JP" to TelefamCountrySignalSource.HARDWARE_MCC,
                "JP" to TelefamCountrySignalSource.TIMEZONE
            )
        )
        assertEquals("JP", jpResult.country.iso2)
        assertEquals("+81", jpResult.country.dialCode)
    }

    @Test
    fun `timezone resolver maps multiple global regions cleanly`() {
        assertEquals("GB", TelefamCountryDetector.resolveIsoFromTimezone("Europe/London"))
        assertEquals("JP", TelefamCountryDetector.resolveIsoFromTimezone("Asia/Tokyo"))
        assertEquals("NG", TelefamCountryDetector.resolveIsoFromTimezone("Africa/Lagos"))
        assertEquals("US", TelefamCountryDetector.resolveIsoFromTimezone("America/New_York"))
    }

    @Test
    fun `country search handles names dial codes and iso codes`() {
        val us = TelefamCountries.filter("United States")
        assertTrue(us.any { it.iso2 == "US" && it.dialCode == "+1" })

        val byDial = TelefamCountries.filter("+44")
        assertTrue(byDial.any { it.iso2 == "GB" })
    }

    @Test
    fun `device fingerprint hashes deterministically and separates different salts`() {
        val fp1 = TelefamNativeCore.computeDeviceFingerprint("brand=Google|model=Pixel", "salt-a")
        val fp2 = TelefamNativeCore.computeDeviceFingerprint("brand=Google|model=Pixel", "salt-a")
        val fp3 = TelefamNativeCore.computeDeviceFingerprint("brand=Google|model=Pixel", "salt-b")

        assertEquals(64, fp1.length)
        assertEquals(fp1, fp2)
        assertNotEquals(fp1, fp3)
    }
}
