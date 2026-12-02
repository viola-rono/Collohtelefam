package com.telefam.tele.app.core

import android.content.Context
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.os.ConfigurationCompat
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import java.util.Locale
import java.util.TimeZone

enum class TelefamCountrySignalSource {
    CARRIER_NETWORK,
    SIM_CARD,
    HARDWARE_MCC,
    TIMEZONE,
    DEVICE_LOCALE
}

data class TelefamDetectedCountry(
    val country: TelefamCountry,
    val primarySignal: TelefamCountrySignalSource,
    val matchedSignals: Set<TelefamCountrySignalSource>
)

object TelefamCountryDetector {

    fun detect(context: Context): TelefamDetectedCountry {
        val candidates = mutableListOf<Pair<String, TelefamCountrySignalSource>>()

        val telephony = runCatching {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        }.getOrNull()

        // 1. Carrier cellular network ISO (no dangerous permissions required)
        val networkIso = runCatching { telephony?.networkCountryIso }.getOrNull()
        addIfValidIso(networkIso, TelefamCountrySignalSource.CARRIER_NETWORK, candidates)

        // 2. SIM card ISO (no dangerous permissions required)
        val simIso = runCatching { telephony?.simCountryIso }.getOrNull()
        addIfValidIso(simIso, TelefamCountrySignalSource.SIM_CARD, candidates)

        // 3. Hardware Radio MCC from Configuration and Telephony operator codes (ITU E.212)
        val mccValues = buildList {
            runCatching { context.resources.configuration.mcc }.getOrNull()
                ?.takeIf { it > 0 }
                ?.let { add(it) }
            runCatching { telephony?.networkOperator }.getOrNull()
                ?.takeIf { it.length >= 3 }
                ?.substring(0, 3)
                ?.toIntOrNull()
                ?.let { add(it) }
            runCatching { telephony?.simOperator }.getOrNull()
                ?.takeIf { it.length >= 3 }
                ?.substring(0, 3)
                ?.toIntOrNull()
                ?.let { add(it) }
        }.distinct()

        for (mcc in mccValues) {
            mccToIso2[mcc]?.let { iso ->
                addIfValidIso(iso, TelefamCountrySignalSource.HARDWARE_MCC, candidates)
            }
        }

        // 4. Device Timezone -> ISO region via Android ICU CLDR + IANA fallback
        val tzId = TimeZone.getDefault().id
        val tzIso = resolveIsoFromTimezone(tzId)
        addIfValidIso(tzIso, TelefamCountrySignalSource.TIMEZONE, candidates)

        // 5. Device System & Hardware Locale region
        val configLocales = runCatching {
            ConfigurationCompat.getLocales(context.resources.configuration)
        }.getOrNull()
        if (configLocales != null) {
            for (i in 0 until configLocales.size()) {
                addIfValidIso(configLocales[i]?.country, TelefamCountrySignalSource.DEVICE_LOCALE, candidates)
            }
        }
        addIfValidIso(Locale.getDefault().country, TelefamCountrySignalSource.DEVICE_LOCALE, candidates)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val icuCountry = runCatching { android.icu.util.ULocale.getDefault().country }.getOrNull()
            addIfValidIso(icuCountry, TelefamCountrySignalSource.DEVICE_LOCALE, candidates)
        }

        return selectBestCandidate(candidates)
    }

    internal fun selectBestCandidate(
        candidates: List<Pair<String, TelefamCountrySignalSource>>
    ): TelefamDetectedCountry {
        if (candidates.isEmpty()) {
            val localeCountry = TelefamCountries.findByIso(Locale.getDefault().country)
                ?: TelefamCountries.all.first()
            return TelefamDetectedCountry(
                country = localeCountry,
                primarySignal = TelefamCountrySignalSource.DEVICE_LOCALE,
                matchedSignals = emptySet()
            )
        }

        // Priority weights so live carrier & SIM beat locale if they disagree,
        // while consensus across timezone + locale + hardware reinforces confidence.
        fun weightOf(source: TelefamCountrySignalSource): Int = when (source) {
            TelefamCountrySignalSource.CARRIER_NETWORK -> 50
            TelefamCountrySignalSource.SIM_CARD -> 45
            TelefamCountrySignalSource.HARDWARE_MCC -> 40
            TelefamCountrySignalSource.TIMEZONE -> 30
            TelefamCountrySignalSource.DEVICE_LOCALE -> 20
        }

        val grouped = candidates.groupBy { it.first }
        val winnerIso = grouped.maxByOrNull { (_, list) ->
            list.distinctBy { it.second }.sumOf { weightOf(it.second) }
        }?.key

        val winningCountry = winnerIso?.let { TelefamCountries.findByIso(it) }
            ?: TelefamCountries.all.first()
        val matched = grouped[winnerIso].orEmpty().map { it.second }.toSet()
        val primary = candidates.firstOrNull { it.first == winnerIso }?.second
            ?: TelefamCountrySignalSource.DEVICE_LOCALE

        return TelefamDetectedCountry(
            country = winningCountry,
            primarySignal = primary,
            matchedSignals = matched
        )
    }

    internal fun resolveIsoFromTimezone(tzId: String): String? {
        if (tzId.isBlank()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val icuRegion = runCatching {
                android.icu.util.TimeZone.getRegion(tzId)
            }.getOrNull()
            if (!icuRegion.isNullOrBlank() && icuRegion != "001" && icuRegion != "ZZ") {
                return icuRegion.uppercase(Locale.US)
            }
        }
        return ianaTimezoneFallback[tzId]
    }

    private fun addIfValidIso(
        rawIso: String?,
        source: TelefamCountrySignalSource,
        out: MutableList<Pair<String, TelefamCountrySignalSource>>
    ) {
        val clean = rawIso?.trim()?.uppercase(Locale.US) ?: return
        if (clean.length == 2 && clean.all { it in 'A'..'Z' } && TelefamCountries.findByIso(clean) != null) {
            out.add(clean to source)
        }
    }

    // Complete ITU-T E.212 Mobile Country Code (MCC) -> ISO 3166-1 alpha-2 map
    private val mccToIso2: Map<Int, String> = mapOf(
        202 to "GR", 204 to "NL", 206 to "BE", 208 to "FR", 212 to "MC",
        213 to "AD", 214 to "ES", 216 to "HU", 218 to "BA", 219 to "HR",
        220 to "RS", 221 to "XK", 222 to "IT", 225 to "VA", 226 to "RO",
        228 to "CH", 230 to "CZ", 231 to "SK", 232 to "AT", 234 to "GB",
        235 to "GB", 238 to "DK", 240 to "SE", 242 to "NO", 244 to "FI",
        246 to "LT", 247 to "LV", 248 to "EE", 250 to "RU", 255 to "UA",
        257 to "BY", 259 to "MD", 260 to "PL", 262 to "DE", 266 to "GI",
        268 to "PT", 270 to "LU", 272 to "IE", 274 to "IS", 276 to "AL",
        278 to "MT", 280 to "CY", 282 to "GE", 283 to "AM", 284 to "BG",
        286 to "TR", 288 to "FO", 290 to "GL", 292 to "SM", 293 to "SI",
        294 to "MK", 295 to "LI", 297 to "ME",
        302 to "CA", 308 to "PM", 310 to "US", 311 to "US", 312 to "US",
        313 to "US", 314 to "US", 315 to "US", 316 to "US", 330 to "PR",
        332 to "VI", 334 to "MX", 338 to "JM", 340 to "GP", 342 to "BB",
        344 to "AG", 346 to "KY", 348 to "VG", 350 to "BM", 352 to "GD",
        354 to "MS", 356 to "KN", 358 to "LC", 360 to "VC", 362 to "CW",
        363 to "AW", 364 to "BS", 365 to "AI", 366 to "DM", 368 to "CU",
        370 to "DO", 372 to "HT", 374 to "TT", 376 to "TC",
        400 to "AZ", 401 to "KZ", 402 to "BT", 404 to "IN", 405 to "IN",
        406 to "IN", 410 to "PK", 412 to "AF", 413 to "LK", 414 to "MM",
        415 to "LB", 416 to "JO", 417 to "SY", 418 to "IQ", 419 to "KW",
        420 to "SA", 421 to "YE", 422 to "OM", 424 to "AE", 425 to "IL",
        426 to "BH", 427 to "QA", 428 to "MN", 429 to "NP", 430 to "AE",
        431 to "AE", 432 to "IR", 434 to "UZ", 436 to "TJ", 437 to "KG",
        438 to "TM", 440 to "JP", 441 to "JP", 450 to "KR", 452 to "VN",
        454 to "HK", 455 to "MO", 456 to "KH", 457 to "LA", 460 to "CN",
        461 to "CN", 466 to "TW", 467 to "KP", 470 to "BD", 472 to "MV",
        502 to "MY", 505 to "AU", 510 to "ID", 514 to "TL", 515 to "PH",
        520 to "TH", 525 to "SG", 528 to "BN", 530 to "NZ", 536 to "NR",
        537 to "PG", 539 to "TO", 540 to "SB", 541 to "VU", 542 to "FJ",
        543 to "WF", 544 to "AS", 545 to "KI", 546 to "NC", 547 to "PF",
        548 to "CK", 549 to "WS", 550 to "FM", 551 to "MH", 552 to "PW",
        553 to "TV", 555 to "NU",
        602 to "EG", 603 to "DZ", 604 to "MA", 605 to "TN", 606 to "LY",
        607 to "GM", 608 to "SN", 609 to "MR", 610 to "ML", 611 to "GN",
        612 to "CI", 613 to "BF", 614 to "NE", 615 to "TG", 616 to "BJ",
        617 to "MU", 618 to "LR", 619 to "SL", 620 to "GH", 621 to "NG",
        622 to "TD", 623 to "CF", 624 to "CM", 625 to "CV", 626 to "ST",
        627 to "GQ", 628 to "GA", 629 to "CG", 630 to "CD", 631 to "AO",
        632 to "GW", 633 to "SC", 634 to "SD", 635 to "RW", 636 to "ET",
        637 to "SO", 638 to "DJ", 639 to "KE", 640 to "TZ", 641 to "UG",
        642 to "BI", 643 to "MZ", 645 to "ZM", 646 to "MG", 647 to "RE",
        648 to "ZW", 649 to "NA", 650 to "MW", 651 to "LS", 652 to "BW",
        653 to "SZ", 654 to "KM", 655 to "ZA", 657 to "ER", 658 to "SH",
        659 to "SS",
        702 to "BZ", 704 to "GT", 706 to "SV", 708 to "HN", 710 to "NI",
        712 to "CR", 714 to "PA", 716 to "PE", 722 to "AR", 724 to "BR",
        730 to "CL", 732 to "CO", 734 to "VE", 736 to "BO", 738 to "GY",
        740 to "EC", 742 to "GF", 744 to "PY", 746 to "SR", 748 to "UY",
        750 to "FK"
    )

    // Fallback map for non-Android JVM environments; on Android API 24+ android.icu.util.TimeZone.getRegion handles all IANA zones.
    private val ianaTimezoneFallback: Map<String, String> = mapOf(
        "Africa/Nairobi" to "KE", "Africa/Kampala" to "UG", "Africa/Dar_es_Salaam" to "TZ",
        "Africa/Kigali" to "RW", "Africa/Lagos" to "NG", "Africa/Johannesburg" to "ZA",
        "Africa/Cairo" to "EG", "Africa/Accra" to "GH", "Africa/Addis_Ababa" to "ET",
        "Africa/Casablanca" to "MA", "Africa/Algiers" to "DZ", "Africa/Tunis" to "TN",
        "America/New_York" to "US", "America/Chicago" to "US", "America/Denver" to "US",
        "America/Los_Angeles" to "US", "America/Phoenix" to "US", "America/Anchorage" to "US",
        "Pacific/Honolulu" to "US", "America/Toronto" to "CA", "America/Vancouver" to "CA",
        "America/Mexico_City" to "MX", "America/Sao_Paulo" to "BR", "America/Argentina/Buenos_Aires" to "AR",
        "America/Bogota" to "CO", "America/Lima" to "PE", "America/Santiago" to "CL",
        "Europe/London" to "GB", "Europe/Dublin" to "IE", "Europe/Paris" to "FR",
        "Europe/Berlin" to "DE", "Europe/Madrid" to "ES", "Europe/Rome" to "IT",
        "Europe/Amsterdam" to "NL", "Europe/Brussels" to "BE", "Europe/Zurich" to "CH",
        "Europe/Stockholm" to "SE", "Europe/Oslo" to "NO", "Europe/Copenhagen" to "DK",
        "Europe/Helsinki" to "FI", "Europe/Warsaw" to "PL", "Europe/Athens" to "GR",
        "Europe/Istanbul" to "TR", "Europe/Kyiv" to "UA", "Europe/Moscow" to "RU",
        "Asia/Dubai" to "AE", "Asia/Riyadh" to "SA", "Asia/Jerusalem" to "IL",
        "Asia/Karachi" to "PK", "Asia/Kolkata" to "IN", "Asia/Calcutta" to "IN",
        "Asia/Dhaka" to "BD", "Asia/Bangkok" to "TH", "Asia/Singapore" to "SG",
        "Asia/Kuala_Lumpur" to "MY", "Asia/Jakarta" to "ID", "Asia/Manila" to "PH",
        "Asia/Shanghai" to "CN", "Asia/Hong_Kong" to "HK", "Asia/Taipei" to "TW",
        "Asia/Seoul" to "KR", "Asia/Tokyo" to "JP", "Australia/Sydney" to "AU",
        "Australia/Melbourne" to "AU", "Pacific/Auckland" to "NZ"
    )
}
