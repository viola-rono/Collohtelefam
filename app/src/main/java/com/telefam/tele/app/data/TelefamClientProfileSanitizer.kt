package com.telefam.tele.app.data

import java.util.Locale

enum class TelefamGenderOption(val wireValue: String) {
    UNSPECIFIED("UNSPECIFIED"),
    FEMALE("FEMALE"),
    MALE("MALE"),
    NON_BINARY("NON_BINARY"),
    OTHER("OTHER");

    companion object {
        fun fromWire(value: String?): TelefamGenderOption =
            entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) }
                ?: UNSPECIFIED
    }
}

object TelefamClientProfileSanitizer {
    private val htmlTagRegex = Regex("<[^>]*>")
    private val multiSpaceRegex = Regex("[ \\t]{2,}")
    private val multiNewlineRegex = Regex("\\n{3,}")
    private val usernameAllowedRegex = Regex("^[a-z0-9_]{3,20}$")

    private fun isUnsafeControlOrBidi(cp: Int): Boolean {
        if (cp == 0x0000 || cp == 0x007F) return true
        if (cp < 0x0020 && cp != 0x000A) return true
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
        return multiSpaceRegex.replace(sb.toString().trim(), " ").ifBlank { "Telefam User" }
    }

    fun sanitizeUsernameDraft(raw: String): String {
        return raw.trim()
            .removePrefix("@")
            .lowercase(Locale.US)
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
            .take(20)
    }

    fun isValidUsername(username: String): Boolean =
        usernameAllowedRegex.matches(username.trim().removePrefix("@").lowercase(Locale.US))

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

    fun sanitizeCountryIso(raw: String?): String? {
        val clean = raw?.trim()?.uppercase(Locale.US) ?: return null
        return if (clean.length == 2 && clean.all { it in 'A'..'Z' }) clean else null
    }

    fun sanitizeNickname(raw: String): String {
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

    fun sanitizeReportReason(raw: String): String {
        val allowed = setOf("SPAM_BOT", "HARASSMENT", "IMPERSONATION", "SCAM_FRAUD", "INAPPROPRIATE", "OTHER")
        val upper = raw.trim().uppercase(Locale.US)
        val mapped = when (upper) {
            "SPAM" -> "SPAM_BOT"
            "SCAM", "FRAUD" -> "SCAM_FRAUD"
            else -> upper
        }
        return if (mapped in allowed) mapped else "OTHER"
    }

    fun sanitizeReportDetails(raw: String): String {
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

    fun matchesContactQuery(summary: TelefamContactSummaryDto, rawQuery: String): Boolean {
        val q = rawQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) return true
        val handleQuery = q.removePrefix("@")
        val countryName = TelefamCountries.findByIso(summary.countryIso)?.name.orEmpty().lowercase(Locale.US)
        val iso = summary.countryIso.orEmpty().lowercase(Locale.US)
        return summary.displayName.lowercase(Locale.US).contains(q) ||
            (handleQuery.isNotEmpty() && summary.username.lowercase(Locale.US).contains(handleQuery)) ||
            (summary.relation.nickname?.lowercase(Locale.US)?.contains(q) == true) ||
            countryName.contains(q) ||
            iso == q
    }

    fun sanitizePrivacyAudience(raw: String?): String {
        return when (raw?.trim()?.uppercase(Locale.US)) {
            "CONTACTS" -> "CONTACTS"
            "NOBODY" -> "NOBODY"
            else -> "ANYONE"
        }
    }

    fun sanitizePrivacySettings(raw: TelefamPrivacySettingsDto): TelefamPrivacySettingsDto {
        return raw.copy(
            whoCanScreenshot = sanitizePrivacyAudience(raw.whoCanScreenshot),
            onlineIndicators = sanitizePrivacyAudience(raw.onlineIndicators),
            typingIndicators = sanitizePrivacyAudience(raw.typingIndicators),
            forwardMessage = sanitizePrivacyAudience(raw.forwardMessage),
            copyMessage = sanitizePrivacyAudience(raw.copyMessage),
            saveMedia = sanitizePrivacyAudience(raw.saveMedia),
            allowCalls = sanitizePrivacyAudience(raw.allowCalls),
            whoCanSeeVideos = sanitizePrivacyAudience(raw.whoCanSeeVideos),
            whoCanSeeLikes = sanitizePrivacyAudience(raw.whoCanSeeLikes),
            whoCanComment = sanitizePrivacyAudience(raw.whoCanComment),
            whoCanSeeFollowing = sanitizePrivacyAudience(raw.whoCanSeeFollowing),
            whoCanMention = sanitizePrivacyAudience(raw.whoCanMention)
        )
    }

    fun sanitizeVideoQuality(raw: String?): String {
        return when (raw?.trim()?.uppercase(Locale.US)) {
            "HIGH" -> "HIGH"
            "DATA_SAVER" -> "DATA_SAVER"
            else -> "AUTO"
        }
    }

    fun sanitizePreferredLanguage(raw: String?): String {
        val allowed = setOf("en", "es", "fr", "de", "pt", "ar", "hi", "ja", "ko", "zh", "sw", "it")
        val clean = raw?.trim()?.lowercase(Locale.US) ?: return "en"
        return if (clean in allowed) clean else "en"
    }

    fun sanitizeTicketCategory(raw: String?): String {
        val allowed = setOf("BUG", "ACCOUNT", "PRIVACY", "ABUSE", "OTHER")
        val upper = raw?.trim()?.uppercase(Locale.US) ?: return "BUG"
        return if (upper in allowed) upper else "OTHER"
    }

    fun sanitizeTicketSubject(raw: String): String {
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

    fun sanitizeTicketDescription(raw: String): String {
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

    fun sanitizeThemeId(raw: String?): String {
        val clean = raw?.trim()?.lowercase(Locale.US).orEmpty()
        return if (TelefamThemesCatalog.findTheme(clean) != null) clean else "classic_crimson"
    }

    fun sanitizeBubbleColorId(raw: String?): String {
        val clean = raw?.trim()?.lowercase(Locale.US).orEmpty()
        return if (TelefamThemesCatalog.findBubble(clean) != null) clean else "crimson_classic"
    }

    fun sanitizeChatMessageText(raw: String): String {
        val noCr = raw.replace("\r\n", "\n").replace('\r', '\n')
        val strippedTags = htmlTagRegex.replace(noCr, "")
        val sb = StringBuilder()
        var i = 0
        var count = 0
        while (i < strippedTags.length && count < 2000) {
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

    fun sanitizeDisappearingTtl(seconds: Long?): Long? {
        if (seconds == null) return null
        return when (seconds) {
            0L, 30L, 86_400L, 604_800L, 2_592_000L -> seconds
            else -> null
        }
    }
}
