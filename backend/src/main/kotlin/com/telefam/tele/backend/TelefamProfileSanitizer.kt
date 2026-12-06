package com.telefam.tele.backend

import java.security.SecureRandom
import java.util.Locale

object TelefamProfileSanitizer {
    private val secureRandom = SecureRandom()
    private val htmlTagRegex = Regex("<[^>]*>")
    private val multiSpaceRegex = Regex("[ \\t]{2,}")
    private val multiNewlineRegex = Regex("\\n{3,}")
    private val usernameRegex = Regex("^[a-z0-9_]{3,20}$")
    private val validGenders = setOf("UNSPECIFIED", "FEMALE", "MALE", "NON_BINARY", "OTHER")

    private fun isUnsafeControlOrBidi(cp: Int): Boolean {
        if (cp == 0x0000 || cp == 0x007F) return true
        if (cp < 0x0020 && cp != 0x000A) return true
        // Directional override / isolate spoofing characters
        if (cp in 0x202A..0x202E || cp in 0x2066..0x2069) return true
        return false
    }

    fun sanitizeDisplayName(raw: String): String {
        val strippedTags = htmlTagRegex.replace(raw, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 60) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (cp != 0x000A && cp != 0x000D && !isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        val normalized = multiSpaceRegex.replace(sb.toString().trim(), " ")
        return normalized.ifBlank { "Telefam User" }
    }

    fun sanitizeUsername(raw: String): String? {
        val clean = raw.trim().removePrefix("@").lowercase(Locale.US)
        if (!usernameRegex.matches(clean)) return null
        return clean
    }

    fun sanitizeBio(raw: String): String {
        val noCr = raw.replace("\r\n", "\n").replace('\r', '\n')
        val strippedTags = htmlTagRegex.replace(noCr, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 160) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (!isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        return multiNewlineRegex.replace(sb.toString().trim(), "\n\n")
    }

    fun sanitizeGender(raw: String?): String {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return "UNSPECIFIED"
        return if (upper in validGenders) upper else "UNSPECIFIED"
    }

    private val validReportReasons = setOf(
        "SPAM_BOT", "HARASSMENT", "IMPERSONATION", "INAPPROPRIATE", "SCAM_FRAUD", "OTHER"
    )

    fun sanitizeCountryIso(raw: String?): String? {
        val clean = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (clean.length == 2 && clean.all { it in 'A'..'Z' }) clean else null
    }

    fun sanitizeNickname(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val strippedTags = htmlTagRegex.replace(raw, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 40) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (cp != 0x000A && cp != 0x000D && !isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        return multiSpaceRegex.replace(sb.toString().trim(), " ")
    }

    fun sanitizeReportReason(raw: String?): String? {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return null
        val mapped = when (upper) {
            "SPAM" -> "SPAM_BOT"
            "SCAM", "FRAUD" -> "SCAM_FRAUD"
            else -> upper
        }
        return if (mapped in validReportReasons) mapped else null
    }

    private val validPrivacyAudiences = setOf("ANYONE", "CONTACTS", "NOBODY")
    private val validVideoQualities = setOf("AUTO", "HIGH", "DATA_SAVER")
    private val validLanguages = setOf("en", "es", "fr", "de", "pt", "ar", "hi", "ja", "ko", "zh", "sw", "it")
    private val validTicketCategories = setOf("BUG", "ACCOUNT", "PRIVACY", "ABUSE", "OTHER")

    private val validThemeIds = setOf(
        "classic_crimson", "classic_obsidian", "classic_emerald",
        "arch_vaulted_stair", "arch_golden_spiral", "arch_concrete_atrium",
        "arch_rotunda_dome", "arch_glass_lattice", "arch_serpentine_pool",
        "arch_amber_stairwell", "arch_obsidian_grid", "arch_azure_colonnade",
        "city_twilight_skyline", "city_canyon_sunbeam", "city_neon_marquee",
        "city_midnight_towers", "city_snowy_avenue", "city_signal_crosswalk",
        "city_rain_reflection", "city_pastel_hillstreet", "city_crimson_tower",
        "wild_alpine_horses", "wild_golden_macaque", "wild_pine_eagle",
        "wild_emerald_swan", "wild_canopy_toucan", "wild_meadow_sparrow",
        "wild_lagoon_flamingo", "wild_azure_honeybee", "wild_owl_butterfly",
        "land_slot_canyon_lake", "land_dolomite_peaks", "land_glacier_bay",
        "land_autumn_river", "land_basalt_gorge", "land_redwood_canopy",
        "land_pacific_cliffs", "land_turquoise_cove", "land_lone_meadow_tree"
    )

    private val validBubbleColorIds = setOf(
        "crimson_classic", "ocean_glass", "emerald_silk", "royal_amethyst", "sunset_amber",
        "midnight_carbon", "rose_quartz", "arctic_frost", "forest_moss", "aurora_teal"
    )

    fun sanitizePrivacyAudience(raw: String?): String? {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (upper in validPrivacyAudiences) upper else null
    }

    fun sanitizeVideoQuality(raw: String?): String? {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (upper in validVideoQualities) upper else null
    }

    fun sanitizePreferredLanguage(raw: String?): String {
        val clean = raw?.trim()?.lowercase(Locale.US) ?: return "en"
        return if (clean in validLanguages) clean else "en"
    }

    fun sanitizeTicketCategory(raw: String?): String? {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (upper in validTicketCategories) upper else null
    }

    fun sanitizeTicketSubject(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val strippedTags = htmlTagRegex.replace(raw, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 100) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (cp != 0x000A && cp != 0x000D && !isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        return multiSpaceRegex.replace(sb.toString().trim(), " ")
    }

    fun sanitizeTicketDescription(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val noCr = raw.replace("\r\n", "\n").replace('\r', '\n')
        val strippedTags = htmlTagRegex.replace(noCr, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 800) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (!isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        return multiNewlineRegex.replace(sb.toString().trim(), "\n\n")
    }

    fun sanitizeThemeId(raw: String?): String? {
        val clean = raw?.trim()?.lowercase(Locale.US) ?: return null
        return if (clean in validThemeIds) clean else null
    }

    fun sanitizeBubbleColorId(raw: String?): String? {
        val clean = raw?.trim()?.lowercase(Locale.US) ?: return null
        return if (clean in validBubbleColorIds) clean else null
    }

    fun sanitizeReportDetails(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val noCr = raw.replace("\r\n", "\n").replace('\r', '\n')
        val strippedTags = htmlTagRegex.replace(noCr, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 400) {
            val cp = strippedTags.codePointAt(i)
            val charCount = Character.charCount(cp)
            if (!isUnsafeControlOrBidi(cp)) {
                sb.appendCodePoint(cp)
                count += 1
            }
            i += charCount
        }
        return multiNewlineRegex.replace(sb.toString().trim(), "\n\n")
    }

    fun resolveCountryDisplayName(iso2: String?): String {
        val clean = sanitizeCountryIso(iso2) ?: return ""
        return runCatching {
            Locale.Builder().setRegion(clean).build().getDisplayCountry(Locale.ENGLISH)
        }.getOrDefault("")
    }

    fun generateDefaultPhoneDisplayName(): String = "Telefam User"

    fun generateUniqueUsername(isTaken: (String) -> Boolean): String {
        repeat(24) {
            val num = 1000 + secureRandom.nextInt(900_000)
            val candidate = "tele$num"
            if (!isTaken(candidate)) return candidate
        }
        val fallback = "tele" + (10_000_000 + secureRandom.nextInt(89_999_999))
        return fallback.take(20)
    }

    fun deriveDisplayNameFromEmail(email: String): String {
        val local = email.substringBefore('@').replace('.', ' ').replace('_', ' ').replace('-', ' ')
        val words = local.split(Regex("\\s+")).filter { it.isNotBlank() }.take(3)
        val joined = words.joinToString(" ") { w ->
            w.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase(Locale.US) else c.toString() }
        }
        return sanitizeDisplayName(joined)
    }

    fun inferIsoFromPhoneE164(phoneE164: String): String? {
        val digits = phoneE164.removePrefix("+").filter { it.isDigit() }
        if (digits.isEmpty()) return null
        for (len in 4 downTo 1) {
            if (digits.length >= len) {
                val prefix = digits.substring(0, len)
                dialPrefixToPrimaryIso[prefix]?.let { return it }
            }
        }
        return null
    }

    private val dialPrefixToPrimaryIso: Map<String, String> = mapOf(
        "1" to "US", "7" to "RU", "20" to "EG", "27" to "ZA", "30" to "GR",
        "31" to "NL", "32" to "BE", "33" to "FR", "34" to "ES", "36" to "HU",
        "39" to "IT", "40" to "RO", "41" to "CH", "43" to "AT", "44" to "GB",
        "45" to "DK", "46" to "SE", "47" to "NO", "48" to "PL", "49" to "DE",
        "51" to "PE", "52" to "MX", "54" to "AR", "55" to "BR", "56" to "CL",
        "57" to "CO", "58" to "VE", "60" to "MY", "61" to "AU", "62" to "ID",
        "63" to "PH", "64" to "NZ", "65" to "SG", "66" to "TH", "81" to "JP",
        "82" to "KR", "84" to "VN", "86" to "CN", "90" to "TR", "91" to "IN",
        "92" to "PK", "93" to "AF", "94" to "LK", "95" to "MM", "98" to "IR",
        "212" to "MA", "213" to "DZ", "216" to "TN", "218" to "LY", "220" to "GM",
        "221" to "SN", "223" to "ML", "225" to "CI", "226" to "BF", "227" to "NE",
        "228" to "TG", "229" to "BJ", "230" to "MU", "231" to "LR", "232" to "SL",
        "233" to "GH", "234" to "NG", "235" to "TD", "237" to "CM", "240" to "GQ",
        "241" to "GA", "242" to "CG", "243" to "CD", "244" to "AO", "248" to "SC",
        "249" to "SD", "250" to "RW", "251" to "ET", "252" to "SO", "253" to "DJ",
        "254" to "KE", "255" to "TZ", "256" to "UG", "257" to "BI", "258" to "MZ",
        "260" to "ZM", "261" to "MG", "263" to "ZW", "264" to "NA", "265" to "MW",
        "266" to "LS", "267" to "BW", "268" to "SZ", "291" to "ER", "351" to "PT",
        "352" to "LU", "353" to "IE", "354" to "IS", "355" to "AL", "356" to "MT",
        "357" to "CY", "358" to "FI", "359" to "BG", "370" to "LT", "371" to "LV",
        "372" to "EE", "373" to "MD", "374" to "AM", "375" to "BY", "376" to "AD",
        "377" to "MC", "380" to "UA", "381" to "RS", "382" to "ME", "383" to "XK",
        "385" to "HR", "386" to "SI", "387" to "BA", "389" to "MK", "420" to "CZ",
        "421" to "SK", "423" to "LI", "502" to "GT", "503" to "SV", "504" to "HN",
        "505" to "NI", "506" to "CR", "507" to "PA", "509" to "HT", "591" to "BO",
        "593" to "EC", "595" to "PY", "598" to "UY", "852" to "HK", "853" to "MO",
        "855" to "KH", "856" to "LA", "880" to "BD", "886" to "TW", "960" to "MV",
        "961" to "LB", "962" to "JO", "963" to "SY", "964" to "IQ", "965" to "KW",
        "966" to "SA", "967" to "YE", "968" to "OM", "971" to "AE", "972" to "IL",
        "973" to "BH", "974" to "QA", "975" to "BT", "976" to "MN", "977" to "NP",
        "992" to "TJ", "993" to "TM", "994" to "AZ", "995" to "GE", "996" to "KG",
        "998" to "UZ", "1242" to "BS", "1246" to "BB", "1264" to "AI", "1268" to "AG",
        "1284" to "VG", "1345" to "KY", "1441" to "BM", "1473" to "GD", "1649" to "TC",
        "1664" to "MS", "1758" to "LC", "1767" to "DM", "1784" to "VC", "1787" to "PR",
        "1809" to "DO", "1868" to "TT", "1869" to "KN", "1876" to "JM"
    )

    private val validStickerCategories = setOf("ALL", "STICKER", "GIF", "CLIP", "EMOJI")
    private val validContentKinds = setOf("TEXT", "STICKER", "GIF", "CLIP", "EMOJI", "LINK", "MEDIA", "DOC")
    private val allowedDisappearingTtls = setOf(0L, 86400L, 604800L, 2592000L)

    fun sanitizeStickerCategory(raw: String?): String {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return "STICKER"
        return if (upper in validStickerCategories) upper else "STICKER"
    }

    fun sanitizeSearchQuery(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return htmlTagRegex.replace(raw, "").trim().take(48)
    }

    fun sanitizeContentKind(raw: String?): String {
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return "TEXT"
        return if (upper in validContentKinds) upper else "TEXT"
    }

    fun sanitizeDisappearingTtl(seconds: Long?): Long? {
        if (seconds == null) return null
        return if (seconds in allowedDisappearingTtls) seconds else null
    }
}
