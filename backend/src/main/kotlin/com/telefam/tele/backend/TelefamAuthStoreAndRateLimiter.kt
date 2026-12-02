package com.telefam.tele.backend

import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

data class TelefamAuditRecord(
    val eventId: String = UUID.randomUUID().toString(),
    val userId: String? = null,
    val action: String,
    val outcome: String,
    val phoneHash: String? = null,
    val deviceFpHash: String? = null,
    val ipFpHash: String? = null,
    val riskScore: Int = 0,
    val detail: String = "",
    val createdAt: Instant = Instant.now()
)

interface TelefamAuditSink {
    fun record(entry: TelefamAuditRecord)
    fun snapshot(): List<TelefamAuditRecord>
}

class InMemoryTelefamAuditSink : TelefamAuditSink {
    private val queue = ConcurrentLinkedQueue<TelefamAuditRecord>()
    override fun record(entry: TelefamAuditRecord) {
        queue.add(entry)
    }

    override fun snapshot(): List<TelefamAuditRecord> = queue.toList()
}

data class TelefamFingerprintAssessment(
    val deviceFpHash: String,
    val ipHash: String,
    val ipSubnetHash: String,
    val riskScore: Int,
    val isBlocked: Boolean
)

data class CooldownCheckResult(
    val allowed: Boolean,
    val remainingSeconds: Long,
    val attemptCount: Int,
    val cooldownSeconds: Long,
    val nextCooldownSeconds: Long,
    val cooldownUntilEpochMs: Long
)

data class ChallengeRecord(
    val challengeId: String,
    val phoneHash: String,
    val otpHmac: String,
    val attemptCount: Int,
    val verifyAttempts: AtomicInteger = AtomicInteger(0),
    val expiresAtMs: Long,
    var consumed: Boolean = false,
    val deviceFpHash: String,
    val ipHash: String
)

class TelefamAuthStoreAndRateLimiter(
    private val security: TelefamBackendSecurityEngine,
    private val auditSink: TelefamAuditSink,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val subjectLocks = ConcurrentHashMap<String, ReentrantLock>()
    private val cooldownStates = ConcurrentHashMap<String, MutableCooldownState>()
    private val rateBuckets = ConcurrentHashMap<String, MutableRateBucket>()
    private val ipVelocity = ConcurrentHashMap<String, AtomicInteger>()
    private val deviceVelocity = ConcurrentHashMap<String, AtomicInteger>()
    private val challenges = ConcurrentHashMap<String, ChallengeRecord>()
    private val usersByPhoneHash = ConcurrentHashMap<String, StoredUser>()
    private val usersByGoogleSubHash = ConcurrentHashMap<String, StoredUser>()
    private val usersByAppleSubHash = ConcurrentHashMap<String, StoredUser>()
    private val sessions = ConcurrentHashMap<String, StoredSession>()
    private val sessionsByRefreshHash = ConcurrentHashMap<String, StoredSession>()
    private val profilesByUserId = ConcurrentHashMap<String, StoredProfile>()
    private val usernamesIndex = ConcurrentHashMap<String, String>()
    private val followingMap = ConcurrentHashMap<String, MutableSet<String>>()
    private val followersMap = ConcurrentHashMap<String, MutableSet<String>>()
    private val subscribersMap = ConcurrentHashMap<String, MutableSet<String>>()
    private val nicknamesMap = ConcurrentHashMap<String, MutableMap<String, String>>() // ownerId -> (targetId -> encNickname)
    private val blocksMap = ConcurrentHashMap<String, MutableSet<String>>() // blockerId -> Set<blockedId>
    private val reportsMap = ConcurrentHashMap<String, StoredReport>()
    private val privacySettingsMap = ConcurrentHashMap<String, TelefamPrivacySettingsDto>()
    private val appearanceSettingsMap = ConcurrentHashMap<String, TelefamAppearanceSettingsDto>()
    private val userSocialTimestamps = ConcurrentHashMap<String, MutableList<Long>>()
    private val userTargetToggleCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val profileMutationLock = ReentrantLock()
    private val socialMutationLock = ReentrantLock()
    private val settingsMutationLock = ReentrantLock()

    private data class StoredReport(
        val reportId: String,
        val reporterId: String,
        val targetId: String,
        val reasonCode: String,
        val detailsEnc: String,
        val riskScore: Int,
        val createdAtMs: Long
    )

    private data class MutableCooldownState(
        var sendCount: Int,
        var cooldownUntilMs: Long,
        var resetAtMs: Long
    )

    private data class MutableRateBucket(
        var count: Int,
        var resetAtMs: Long
    )

    data class StoredUser(
        val userId: String,
        val phoneHash: String?,
        val googleSubHash: String?,
        val encryptedIdentifier: String,
        val authMethod: String,
        val displayIdentifier: String
    )

    data class StoredSession(
        val sessionId: String,
        val userId: String,
        val tokenHash: String,
        val refreshTokenHash: String,
        val tokenFamilyId: String,
        val authMethod: String,
        val displayIdentifier: String,
        val deviceFpHash: String,
        val ipHash: String,
        val expiresAtMs: Long,
        val refreshExpiresAtMs: Long,
        var refreshRotated: Boolean = false,
        var revoked: Boolean = false
    )

    data class StoredProfile(
        val userId: String,
        val displayNameEnc: String,
        val username: String,
        val bioEnc: String,
        val gender: String,
        val countryIso: String?,
        val verifiedPhoneCountryIso: String?,
        val phoneVerified: Boolean,
        val countryTrustLevel: String,
        val avatarMediaId: String?,
        val backgroundMediaIds: List<String>,
        val followersCount: Int = 0,
        val followingCount: Int = 0,
        val subscribersCount: Int = 0,
        val profileVersion: Long = 1L,
        val updatedAtMs: Long
    )

    sealed class RefreshSessionResult {
        data class Success(val session: TelefamAuthSessionResponse) : RefreshSessionResult()
        data class Denied(val reason: String) : RefreshSessionResult()
    }

    sealed class ProfileUpdateResult {
        data class Success(val profile: TelefamUserProfileResponse) : ProfileUpdateResult()
        data class Rejected(val code: String) : ProfileUpdateResult()
    }

    sealed class FollowMutationResult {
        data class Success(val response: TelefamFollowActionResponse) : FollowMutationResult()
        data class RateLimitedOrBot(val riskScore: Int, val reason: String) : FollowMutationResult()
        data class Rejected(val code: String) : FollowMutationResult()
    }

    data class SocialBotAssessment(
        val riskScore: Int,
        val isBotBlocked: Boolean,
        val signals: List<String>
    )

    companion object {
        const val MAX_VERIFY_ATTEMPTS = 5
        const val OTP_TTL_MS = 5 * 60 * 1000L
        const val COOLDOWN_RESET_WINDOW_MS = 24 * 60 * 60 * 1000L
        const val ACCESS_TOKEN_TTL_MS = 15 * 60 * 1000L
        const val REFRESH_TOKEN_TTL_MS = 30L * 24 * 60 * 60 * 1000L
        const val MAX_FOLLOWS_PER_MINUTE = 20
        const val BOT_RISK_BLOCK_THRESHOLD = 85

        fun cooldownSecondsForAttempt(sendAttemptCount: Int): Long = when {
            sendAttemptCount <= 1 -> 60L
            sendAttemptCount == 2 -> 60L
            sendAttemptCount == 3 -> 120L
            sendAttemptCount == 4 -> 3600L
            else -> 86400L
        }
    }

    fun assessFingerprints(rawIp: String, deviceFpHash: String): TelefamFingerprintAssessment {
        val cleanIp = rawIp.trim().ifEmpty { "0.0.0.0" }
        val subnet = if (cleanIp.contains('.')) {
            cleanIp.split('.').take(3).joinToString(".")
        } else {
            cleanIp.split(':').take(4).joinToString(":")
        }
        val ipHash = TelefamBackendSecurityEngine.sha256Hex("ip:$cleanIp")
        val ipSubnetHash = TelefamBackendSecurityEngine.sha256Hex("subnet:$subnet")

        val ipHits = ipVelocity.computeIfAbsent(ipHash) { AtomicInteger(0) }.incrementAndGet()
        val devHits = deviceVelocity.computeIfAbsent(deviceFpHash) { AtomicInteger(0) }.incrementAndGet()

        var risk = 0
        if (deviceFpHash.length != 64 || !deviceFpHash.all { it in '0'..'9' || it in 'a'..'f' }) risk += 70
        if (ipHits > 40) risk += 35
        if (devHits > 30) risk += 35
        val clamped = risk.coerceIn(0, 100)
        return TelefamFingerprintAssessment(
            deviceFpHash = deviceFpHash,
            ipHash = ipHash,
            ipSubnetHash = ipSubnetHash,
            riskScore = clamped,
            isBlocked = clamped >= 90
        )
    }

    fun checkSlidingWindowRateLimit(bucketKey: String, maxRequests: Int, windowMs: Long): Boolean {
        val now = clockMs()
        val lock = subjectLocks.computeIfAbsent("rl:$bucketKey") { ReentrantLock() }
        return lock.withLock {
            val bucket = rateBuckets.compute(bucketKey) { _, existing ->
                if (existing == null || now >= existing.resetAtMs) {
                    MutableRateBucket(1, now + windowMs)
                } else {
                    existing.count += 1
                    existing
                }
            }!!
            bucket.count <= maxRequests
        }
    }

    fun acquireOtpSendSlot(phoneHash: String, deviceFpHash: String, ipHash: String): CooldownCheckResult {
        val now = clockMs()
        val phoneSubject = "PHONE:$phoneHash"
        val deviceSubject = "DEVICE:$deviceFpHash"
        val ipSubject = "IP:$ipHash"

        val lock = subjectLocks.computeIfAbsent(phoneSubject) { ReentrantLock() }
        return lock.withLock {
            val current = cooldownStates[phoneSubject]
            val activeState = if (current == null || now >= current.resetAtMs) {
                MutableCooldownState(sendCount = 0, cooldownUntilMs = 0L, resetAtMs = now + COOLDOWN_RESET_WINDOW_MS)
            } else {
                current
            }

            if (now < activeState.cooldownUntilMs) {
                val remaining = ((activeState.cooldownUntilMs - now) + 999L) / 1000L
                val currentCooldown = cooldownSecondsForAttempt(activeState.sendCount)
                val nextCooldown = cooldownSecondsForAttempt(activeState.sendCount + 1)
                return@withLock CooldownCheckResult(
                    allowed = false,
                    remainingSeconds = remaining,
                    attemptCount = activeState.sendCount,
                    cooldownSeconds = currentCooldown,
                    nextCooldownSeconds = nextCooldown,
                    cooldownUntilEpochMs = activeState.cooldownUntilMs
                )
            }

            // Also enforce device & IP cooldown guard to stop phone-rotation abuse
            val devState = cooldownStates[deviceSubject]
            if (devState != null && now < devState.cooldownUntilMs && devState.sendCount >= 3) {
                val remaining = ((devState.cooldownUntilMs - now) + 999L) / 1000L
                return@withLock CooldownCheckResult(
                    allowed = false,
                    remainingSeconds = remaining,
                    attemptCount = devState.sendCount,
                    cooldownSeconds = cooldownSecondsForAttempt(devState.sendCount),
                    nextCooldownSeconds = cooldownSecondsForAttempt(devState.sendCount + 1),
                    cooldownUntilEpochMs = devState.cooldownUntilMs
                )
            }

            val nextAttempt = activeState.sendCount + 1
            val cooldownSec = cooldownSecondsForAttempt(nextAttempt)
            val nextTierSec = cooldownSecondsForAttempt(nextAttempt + 1)
            val untilMs = now + (cooldownSec * 1000L)

            activeState.sendCount = nextAttempt
            activeState.cooldownUntilMs = untilMs
            activeState.resetAtMs = maxOf(activeState.resetAtMs, untilMs + COOLDOWN_RESET_WINDOW_MS)
            cooldownStates[phoneSubject] = activeState

            cooldownStates.compute(deviceSubject) { _, prev ->
                val count = if (prev == null || now >= prev.resetAtMs) 1 else prev.sendCount + 1
                MutableCooldownState(count, untilMs, now + COOLDOWN_RESET_WINDOW_MS)
            }
            cooldownStates.compute(ipSubject) { _, prev ->
                val count = if (prev == null || now >= prev.resetAtMs) 1 else prev.sendCount + 1
                MutableCooldownState(count, untilMs, now + COOLDOWN_RESET_WINDOW_MS)
            }

            CooldownCheckResult(
                allowed = true,
                remainingSeconds = cooldownSec,
                attemptCount = nextAttempt,
                cooldownSeconds = cooldownSec,
                nextCooldownSeconds = nextTierSec,
                cooldownUntilEpochMs = untilMs
            )
        }
    }

    fun createChallenge(
        phoneHash: String,
        attemptCount: Int,
        cooldownUntilMs: Long,
        deviceFpHash: String,
        ipHash: String
    ): Pair<ChallengeRecord, String> {
        val now = clockMs()
        val challengeId = UUID.randomUUID().toString()
        val otpCode = security.generateOtpCode()
        val otpHmac = security.hashOtp(challengeId, phoneHash, otpCode)
        val record = ChallengeRecord(
            challengeId = challengeId,
            phoneHash = phoneHash,
            otpHmac = otpHmac,
            attemptCount = attemptCount,
            expiresAtMs = now + OTP_TTL_MS,
            deviceFpHash = deviceFpHash,
            ipHash = ipHash
        )
        challenges[challengeId] = record
        return record to otpCode
    }

    fun verifyChallengeAndIssueSession(
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        fp: TelefamFingerprintAssessment
    ): TelefamAuthSessionResponse? {
        val now = clockMs()
        val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:$phoneE164")
        val challenge = challenges[challengeId] ?: return null
        if (challenge.consumed || now > challenge.expiresAtMs || challenge.phoneHash != phoneHash) {
            return null
        }
        val attempt = challenge.verifyAttempts.incrementAndGet()
        if (attempt > MAX_VERIFY_ATTEMPTS) {
            challenge.consumed = true
            return null
        }
        val ok = security.verifyOtpConstantTime(challenge.otpHmac, challengeId, phoneHash, otpCode)
        if (!ok) {
            return null
        }
        challenge.consumed = true

        val displayId = maskPhone(phoneE164)
        val user = usersByPhoneHash.computeIfAbsent(phoneHash) {
            StoredUser(
                userId = UUID.randomUUID().toString(),
                phoneHash = phoneHash,
                googleSubHash = null,
                encryptedIdentifier = security.encryptSensitiveField(phoneE164),
                authMethod = "PHONE_OTP",
                displayIdentifier = displayId
            )
        }
        val inferredCountryIso = TelefamProfileSanitizer.inferIsoFromPhoneE164(phoneE164)
        ensureProfileCreated(
            userId = user.userId,
            defaultDisplayName = TelefamProfileSanitizer.generateDefaultPhoneDisplayName(),
            phoneVerified = true,
            verifiedPhoneCountryIso = inferredCountryIso,
            now = now
        )
        val response = mintSessionTokens(
            userId = user.userId,
            authMethod = "PHONE_OTP",
            displayIdentifier = displayId,
            tokenFamilyId = UUID.randomUUID().toString(),
            fp = fp,
            now = now
        )
        auditSink.record(
            TelefamAuditRecord(
                userId = user.userId,
                action = "OTP_VERIFY_SUCCESS",
                outcome = "SUCCESS",
                phoneHash = phoneHash,
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return response
    }

    fun issueGoogleSession(
        googleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): TelefamAuthSessionResponse {
        val now = clockMs()
        val subHash = TelefamBackendSecurityEngine.sha256Hex("gsub:$googleSub")
        val user = usersByGoogleSubHash.computeIfAbsent(subHash) {
            StoredUser(
                userId = UUID.randomUUID().toString(),
                phoneHash = null,
                googleSubHash = subHash,
                encryptedIdentifier = security.encryptSensitiveField(email),
                authMethod = "GOOGLE",
                displayIdentifier = email
            )
        }
        ensureProfileCreated(
            userId = user.userId,
            defaultDisplayName = TelefamProfileSanitizer.deriveDisplayNameFromEmail(email),
            phoneVerified = false,
            verifiedPhoneCountryIso = null,
            now = now
        )
        val response = mintSessionTokens(
            userId = user.userId,
            authMethod = "GOOGLE",
            displayIdentifier = email,
            tokenFamilyId = UUID.randomUUID().toString(),
            fp = fp,
            now = now
        )
        auditSink.record(
            TelefamAuditRecord(
                userId = user.userId,
                action = "GOOGLE_AUTH_SUCCESS",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return response
    }

    fun issueAppleSession(
        appleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): TelefamAuthSessionResponse {
        val now = clockMs()
        val subHash = TelefamBackendSecurityEngine.sha256Hex("asub:$appleSub")
        val user = usersByAppleSubHash.computeIfAbsent(subHash) {
            StoredUser(
                userId = UUID.randomUUID().toString(),
                phoneHash = null,
                googleSubHash = null,
                encryptedIdentifier = security.encryptSensitiveField(email),
                authMethod = "APPLE",
                displayIdentifier = email
            )
        }
        ensureProfileCreated(
            userId = user.userId,
            defaultDisplayName = TelefamProfileSanitizer.deriveDisplayNameFromEmail(email),
            phoneVerified = false,
            verifiedPhoneCountryIso = null,
            now = now
        )
        val response = mintSessionTokens(
            userId = user.userId,
            authMethod = "APPLE",
            displayIdentifier = email,
            tokenFamilyId = UUID.randomUUID().toString(),
            fp = fp,
            now = now
        )
        auditSink.record(
            TelefamAuditRecord(
                userId = user.userId,
                action = "APPLE_AUTH_SUCCESS",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return response
    }

    fun rotateRefreshSession(
        refreshToken: String,
        fp: TelefamFingerprintAssessment
    ): RefreshSessionResult {
        if (refreshToken.isBlank()) {
            return RefreshSessionResult.Denied("EMPTY_TOKEN")
        }
        val now = clockMs()
        val refreshHash = TelefamBackendSecurityEngine.sha256Hex("rt:$refreshToken")
        val stored = sessionsByRefreshHash[refreshHash]
            ?: return RefreshSessionResult.Denied("UNKNOWN_REFRESH_TOKEN")

        val familyLock = subjectLocks.computeIfAbsent("fam:${stored.tokenFamilyId}") { ReentrantLock() }
        return familyLock.withLock {
            if (stored.refreshRotated) {
                // Reuse of a rotated refresh token -> revoke entire token family immediately
                revokeTokenFamily(stored.tokenFamilyId)
                auditSink.record(
                    TelefamAuditRecord(
                        userId = stored.userId,
                        action = "REFRESH_TOKEN_REUSE_DETECTED",
                        outcome = "BLOCKED",
                        deviceFpHash = fp.deviceFpHash,
                        ipFpHash = fp.ipHash,
                        riskScore = maxOf(fp.riskScore, 85)
                    )
                )
                return@withLock RefreshSessionResult.Denied("TOKEN_REUSE")
            }

            if (stored.revoked || now > stored.refreshExpiresAtMs) {
                return@withLock RefreshSessionResult.Denied("TOKEN_EXPIRED_OR_REVOKED")
            }

            if (stored.deviceFpHash != fp.deviceFpHash) {
                revokeTokenFamily(stored.tokenFamilyId)
                auditSink.record(
                    TelefamAuditRecord(
                        userId = stored.userId,
                        action = "REFRESH_DEVICE_MISMATCH",
                        outcome = "DENIED",
                        deviceFpHash = fp.deviceFpHash,
                        ipFpHash = fp.ipHash,
                        riskScore = maxOf(fp.riskScore, 80)
                    )
                )
                return@withLock RefreshSessionResult.Denied("DEVICE_MISMATCH")
            }

            stored.refreshRotated = true
            stored.revoked = true

            val rotated = mintSessionTokens(
                userId = stored.userId,
                authMethod = stored.authMethod,
                displayIdentifier = stored.displayIdentifier,
                tokenFamilyId = stored.tokenFamilyId,
                fp = fp,
                now = now
            )
            auditSink.record(
                TelefamAuditRecord(
                    userId = stored.userId,
                    action = "TOKEN_REFRESH_SUCCESS",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            RefreshSessionResult.Success(rotated)
        }
    }

    private fun mintSessionTokens(
        userId: String,
        authMethod: String,
        displayIdentifier: String,
        tokenFamilyId: String,
        fp: TelefamFingerprintAssessment,
        now: Long
    ): TelefamAuthSessionResponse {
        val accessToken = security.generateToken()
        val refreshToken = security.generateToken()
        val accessHash = TelefamBackendSecurityEngine.sha256Hex(accessToken)
        val refreshHash = TelefamBackendSecurityEngine.sha256Hex("rt:$refreshToken")
        val accessExpiresAt = now + ACCESS_TOKEN_TTL_MS
        val refreshExpiresAt = now + REFRESH_TOKEN_TTL_MS

        val sessionRecord = StoredSession(
            sessionId = UUID.randomUUID().toString(),
            userId = userId,
            tokenHash = accessHash,
            refreshTokenHash = refreshHash,
            tokenFamilyId = tokenFamilyId,
            authMethod = authMethod,
            displayIdentifier = displayIdentifier,
            deviceFpHash = fp.deviceFpHash,
            ipHash = fp.ipHash,
            expiresAtMs = accessExpiresAt,
            refreshExpiresAtMs = refreshExpiresAt
        )
        sessions[accessHash] = sessionRecord
        sessionsByRefreshHash[refreshHash] = sessionRecord

        return TelefamAuthSessionResponse(
            userId = userId,
            sessionToken = accessToken,
            refreshToken = refreshToken,
            authMethod = authMethod,
            displayIdentifier = displayIdentifier,
            expiresAtEpochMs = accessExpiresAt,
            refreshExpiresAtEpochMs = refreshExpiresAt,
            profile = getProfileForUser(userId)
        )
    }

    fun resolveActiveSession(sessionToken: String, fp: TelefamFingerprintAssessment): StoredSession? {
        if (sessionToken.isBlank()) return null
        val now = clockMs()
        val tokenHash = TelefamBackendSecurityEngine.sha256Hex(sessionToken)
        val stored = sessions[tokenHash] ?: return null
        if (stored.revoked || now > stored.expiresAtMs) return null
        if (stored.deviceFpHash != fp.deviceFpHash) return null
        return stored
    }

    fun getProfileForUser(userId: String): TelefamUserProfileResponse? {
        val p = profilesByUserId[userId] ?: return null
        return toProfileResponse(p)
    }

    fun updateProfileForUser(
        userId: String,
        payload: TelefamUpdateProfilePayload,
        fp: TelefamFingerprintAssessment
    ): ProfileUpdateResult {
        val cleanName = TelefamProfileSanitizer.sanitizeDisplayName(payload.displayName)
        val cleanUsername = TelefamProfileSanitizer.sanitizeUsername(payload.username)
            ?: return ProfileUpdateResult.Rejected("INVALID_USERNAME")
        val cleanBio = TelefamProfileSanitizer.sanitizeBio(payload.bio)
        val cleanGender = TelefamProfileSanitizer.sanitizeGender(payload.gender)
        val requestedCountry = TelefamProfileSanitizer.sanitizeCountryIso(payload.countryIso)
        val now = clockMs()

        return profileMutationLock.withLock {
            val current = profilesByUserId[userId]
                ?: return@withLock ProfileUpdateResult.Rejected("PROFILE_NOT_FOUND")

            val existingOwner = usernamesIndex[cleanUsername]
            if (existingOwner != null && existingOwner != userId) {
                return@withLock ProfileUpdateResult.Rejected("USERNAME_TAKEN")
            }

            if (current.username != cleanUsername) {
                usernamesIndex.remove(current.username, userId)
                usernamesIndex[cleanUsername] = userId
            }

            // Never trust client-supplied country as verified when phone number is not verified
            val finalCountryIso: String?
            val trustLevel: String
            if (current.phoneVerified && current.verifiedPhoneCountryIso != null) {
                finalCountryIso = requestedCountry ?: current.verifiedPhoneCountryIso
                trustLevel = if (finalCountryIso == current.verifiedPhoneCountryIso) {
                    "VERIFIED_PHONE"
                } else {
                    "UNVERIFIED"
                }
            } else {
                finalCountryIso = requestedCountry
                trustLevel = "UNVERIFIED"
            }

            val retainedBackgrounds = if (payload.backgroundMediaIds != null) {
                payload.backgroundMediaIds
                    .filter { it in current.backgroundMediaIds }
                    .distinct()
                    .take(5)
            } else {
                current.backgroundMediaIds
            }

            val updated = current.copy(
                displayNameEnc = security.encryptSensitiveField(cleanName),
                username = cleanUsername,
                bioEnc = security.encryptSensitiveField(cleanBio),
                gender = cleanGender,
                countryIso = finalCountryIso,
                countryTrustLevel = trustLevel,
                avatarMediaId = if (payload.removeAvatar) null else current.avatarMediaId,
                backgroundMediaIds = retainedBackgrounds,
                profileVersion = current.profileVersion + 1L,
                updatedAtMs = now
            )
            profilesByUserId[userId] = updated

            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "PROFILE_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            ProfileUpdateResult.Success(toProfileResponse(updated))
        }
    }

    fun attachSanitizedMediaForUser(
        userId: String,
        media: TelefamSanitizedMediaResult,
        fp: TelefamFingerprintAssessment
    ): TelefamUserProfileResponse? {
        val now = clockMs()
        return profileMutationLock.withLock {
            val current = profilesByUserId[userId] ?: return@withLock null
            val updated = if (media.mediaType == "AVATAR") {
                current.copy(
                    avatarMediaId = media.mediaId,
                    profileVersion = current.profileVersion + 1L,
                    updatedAtMs = now
                )
            } else {
                val list = current.backgroundMediaIds.toMutableList()
                val slot = media.slotIndex.coerceIn(0, 4)
                if (slot < list.size) {
                    list[slot] = media.mediaId
                } else if (list.size < 5) {
                    list.add(media.mediaId)
                } else {
                    list[4] = media.mediaId
                }
                current.copy(
                    backgroundMediaIds = list.take(5),
                    profileVersion = current.profileVersion + 1L,
                    updatedAtMs = now
                )
            }
            profilesByUserId[userId] = updated
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "MEDIA_UPLOAD_SUCCESS",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore,
                    detail = "${media.mediaType}:${media.mediaId}:${media.sha256Fingerprint.take(12)}"
                )
            )
            toProfileResponse(updated)
        }
    }

    private fun ensureProfileCreated(
        userId: String,
        defaultDisplayName: String,
        phoneVerified: Boolean,
        verifiedPhoneCountryIso: String?,
        now: Long
    ) {
        if (profilesByUserId.containsKey(userId)) return
        profileMutationLock.withLock {
            if (profilesByUserId.containsKey(userId)) return
            val username = TelefamProfileSanitizer.generateUniqueUsername { candidate ->
                usernamesIndex.containsKey(candidate)
            }
            usernamesIndex[username] = userId
            val trustLevel = if (phoneVerified && verifiedPhoneCountryIso != null) "VERIFIED_PHONE" else "UNVERIFIED"
            val profile = StoredProfile(
                userId = userId,
                displayNameEnc = security.encryptSensitiveField(TelefamProfileSanitizer.sanitizeDisplayName(defaultDisplayName)),
                username = username,
                bioEnc = security.encryptSensitiveField(""),
                gender = "UNSPECIFIED",
                countryIso = verifiedPhoneCountryIso,
                verifiedPhoneCountryIso = verifiedPhoneCountryIso,
                phoneVerified = phoneVerified,
                countryTrustLevel = trustLevel,
                avatarMediaId = null,
                backgroundMediaIds = emptyList(),
                followersCount = 0,
                followingCount = 0,
                profileVersion = 1L,
                updatedAtMs = now
            )
            profilesByUserId[userId] = profile
        }
    }

    private fun toProfileResponse(p: StoredProfile): TelefamUserProfileResponse {
        val displayName = security.decryptSensitiveField(p.displayNameEnc) ?: "Telefam User"
        val bio = security.decryptSensitiveField(p.bioEnc) ?: ""
        return TelefamUserProfileResponse(
            userId = p.userId,
            displayName = displayName,
            username = p.username,
            bio = bio,
            gender = p.gender,
            countryIso = p.countryIso,
            verifiedPhoneCountryIso = p.verifiedPhoneCountryIso,
            phoneVerified = p.phoneVerified,
            countryTrustLevel = p.countryTrustLevel,
            avatarMediaId = p.avatarMediaId,
            backgroundMediaIds = p.backgroundMediaIds,
            followersCount = p.followersCount,
            followingCount = p.followingCount,
            subscribersCount = p.subscribersCount,
            profileVersion = p.profileVersion,
            updatedAtEpochMs = p.updatedAtMs
        )
    }

    fun canAccessMedia(viewerUserId: String, ownerUserId: String): Boolean {
        if (ownerUserId.isBlank() || viewerUserId == ownerUserId) return true
        if (isEitherBlocked(viewerUserId, ownerUserId)) return false
        return profilesByUserId.containsKey(ownerUserId)
    }

    private fun isEitherBlocked(userA: String, userB: String): Boolean {
        val aBlocksB = blocksMap[userA]?.contains(userB) == true
        val bBlocksA = blocksMap[userB]?.contains(userA) == true
        return aBlocksB || bBlocksA
    }

    fun assessSocialBotRisk(
        viewerId: String,
        targetId: String,
        fp: TelefamFingerprintAssessment
    ): SocialBotAssessment {
        val now = clockMs()
        val signals = mutableListOf<String>()
        var score = fp.riskScore

        val timestamps = userSocialTimestamps.computeIfAbsent(viewerId) { mutableListOf() }
        val recentBurstCount: Int
        val rapidIntervalDetected: Boolean
        synchronized(timestamps) {
            timestamps.removeAll { now - it > 60_000L }
            rapidIntervalDetected = timestamps.lastOrNull()?.let { now - it < 250L } == true
            timestamps.add(now)
            recentBurstCount = timestamps.size
        }

        if (rapidIntervalDetected) {
            score += 35
            signals.add("RAPID_SUB_250MS_BURST")
        }
        if (recentBurstCount > 15) {
            score += 30
            signals.add("HIGH_VELOCITY_1M_$recentBurstCount")
        }

        val toggleCount = userTargetToggleCounts
            .computeIfAbsent("$viewerId:$targetId") { AtomicInteger(0) }
            .incrementAndGet()
        if (toggleCount >= 6) {
            score += 40
            signals.add("TARGET_CHURN_$toggleCount")
        }

        val clamped = score.coerceIn(0, 100)
        return SocialBotAssessment(
            riskScore = clamped,
            isBotBlocked = clamped >= BOT_RISK_BLOCK_THRESHOLD,
            signals = signals
        )
    }

    fun listContactsDirectory(
        viewerUserId: String,
        tab: String,
        targetUserId: String?,
        query: String,
        cursor: String?,
        limit: Int,
        fp: TelefamFingerprintAssessment
    ): TelefamContactsDirectoryResponse {
        val normalizedTab = tab.trim().uppercase()
        val safeLimit = limit.coerceIn(1, 40)
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val cleanQuery = query.trim().lowercase()
        val subjectId = targetUserId?.takeIf { it.isNotBlank() } ?: viewerUserId

        val candidateUsers: List<StoredProfile> = when (normalizedTab) {
            "FOLLOWERS" -> {
                val ids = followersMap[subjectId]?.toList().orEmpty()
                ids.mapNotNull { profilesByUserId[it] }
            }
            "FOLLOWING" -> {
                val ids = followingMap[subjectId]?.toList().orEmpty()
                ids.mapNotNull { profilesByUserId[it] }
            }
            "SUBSCRIBERS" -> {
                val ids = subscribersMap[subjectId]?.toList().orEmpty()
                ids.mapNotNull { profilesByUserId[it] }
            }
            "SUGGESTIONS" -> {
                val viewerFollowing = followingMap[viewerUserId].orEmpty()
                profilesByUserId.values.filter {
                    it.userId != viewerUserId && !viewerFollowing.contains(it.userId)
                }
            }
            else -> {
                profilesByUserId.values.filter { it.userId != viewerUserId }
            }
        }

        val filtered = candidateUsers
            .filter { candidate ->
                if (candidate.userId != viewerUserId && isEitherBlocked(viewerUserId, candidate.userId)) {
                    false
                } else {
                    true
                }
            }
            .map { toContactSummary(viewerUserId = viewerUserId, target = it) }
            .filter { summary ->
                if (cleanQuery.isEmpty()) {
                    true
                } else {
                    val countryName = TelefamProfileSanitizer.resolveCountryDisplayName(summary.countryIso).lowercase()
                    val iso = summary.countryIso.orEmpty().lowercase()
                    summary.displayName.lowercase().contains(cleanQuery) ||
                        summary.username.lowercase().contains(cleanQuery) ||
                        (summary.relation.nickname?.lowercase()?.contains(cleanQuery) == true) ||
                        countryName.contains(cleanQuery) ||
                        iso == cleanQuery
                }
            }
            .sortedWith(
                compareByDescending<TelefamContactSummaryDto> { it.relation.isFriends }
                    .thenByDescending { it.relation.followedByTarget && !it.relation.followingByViewer }
                    .thenByDescending { it.updatedAtEpochMs }
                    .thenBy { it.displayName.lowercase() }
            )

        val totalCount = filtered.size
        val pageItems = if (offset >= totalCount) {
            emptyList()
        } else {
            filtered.subList(offset, minOf(offset + safeLimit, totalCount))
        }
        val nextOffset = offset + pageItems.size
        val hasMore = nextOffset < totalCount

        auditSink.record(
            TelefamAuditRecord(
                userId = viewerUserId,
                action = "CONTACTS_LIST",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore,
                detail = "tab=$normalizedTab,count=${pageItems.size}"
            )
        )

        return TelefamContactsDirectoryResponse(
            items = pageItems,
            nextCursor = if (hasMore) nextOffset.toString() else null,
            hasMore = hasMore,
            totalCount = totalCount
        )
    }

    fun getContactProfile(
        viewerUserId: String,
        targetUserId: String,
        fp: TelefamFingerprintAssessment
    ): TelefamContactSummaryDto? {
        if (targetUserId.isBlank()) return null
        val target = profilesByUserId[targetUserId] ?: return null
        if (viewerUserId != targetUserId && blocksMap[targetUserId]?.contains(viewerUserId) == true) {
            return null
        }
        auditSink.record(
            TelefamAuditRecord(
                userId = viewerUserId,
                action = "CONTACT_PROFILE_VIEW",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return toContactSummary(viewerUserId = viewerUserId, target = target)
    }

    fun mutateFollow(
        viewerUserId: String,
        targetUserId: String,
        follow: Boolean,
        fp: TelefamFingerprintAssessment
    ): FollowMutationResult {
        if (targetUserId.isBlank() || viewerUserId == targetUserId) {
            return FollowMutationResult.Rejected("INVALID_TARGET")
        }
        if (!profilesByUserId.containsKey(targetUserId) || !profilesByUserId.containsKey(viewerUserId)) {
            return FollowMutationResult.Rejected("TARGET_NOT_FOUND")
        }
        if (isEitherBlocked(viewerUserId, targetUserId)) {
            return FollowMutationResult.Rejected("BLOCKED")
        }

        // Enforce strict 20 follow/unfollow actions per minute per user
        if (!checkSlidingWindowRateLimit("user:$viewerUserId:follow", MAX_FOLLOWS_PER_MINUTE, 60_000L)) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = "FOLLOW_RATE_LIMITED",
                    outcome = "RATE_LIMITED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = maxOf(fp.riskScore, 65)
                )
            )
            return FollowMutationResult.RateLimitedOrBot(maxOf(fp.riskScore, 65), "RATE_LIMIT_20_MIN")
        }

        val botAssessment = assessSocialBotRisk(viewerUserId, targetUserId, fp)
        if (botAssessment.isBotBlocked) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = "SOCIAL_BOT_DETECTED",
                    outcome = "BLOCKED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = botAssessment.riskScore,
                    detail = botAssessment.signals.joinToString(",")
                )
            )
            return FollowMutationResult.RateLimitedOrBot(botAssessment.riskScore, "BOT_RISK_HIGH")
        }

        return socialMutationLock.withLock {
            val viewerFollowing = followingMap.computeIfAbsent(viewerUserId) { ConcurrentHashMap.newKeySet() }
            val targetFollowers = followersMap.computeIfAbsent(targetUserId) { ConcurrentHashMap.newKeySet() }

            if (follow) {
                viewerFollowing.add(targetUserId)
                targetFollowers.add(viewerUserId)
            } else {
                viewerFollowing.remove(targetUserId)
                targetFollowers.remove(viewerUserId)
            }

            syncProfileSocialCounts(viewerUserId)
            syncProfileSocialCounts(targetUserId)

            val updatedTarget = profilesByUserId[targetUserId]!!
            val updatedOwner = profilesByUserId[viewerUserId]!!

            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = if (follow) "FOLLOW_USER" else "UNFOLLOW_USER",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = botAssessment.riskScore
                )
            )

            FollowMutationResult.Success(
                TelefamFollowActionResponse(
                    targetProfile = toContactSummary(viewerUserId = viewerUserId, target = updatedTarget),
                    ownerProfile = toProfileResponse(updatedOwner)
                )
            )
        }
    }

    fun setContactNickname(
        viewerUserId: String,
        targetUserId: String,
        rawNickname: String,
        fp: TelefamFingerprintAssessment
    ): TelefamContactSummaryDto? {
        if (targetUserId.isBlank() || viewerUserId == targetUserId) return null
        val target = profilesByUserId[targetUserId] ?: return null
        val cleanNickname = TelefamProfileSanitizer.sanitizeNickname(rawNickname)

        val ownerMap = nicknamesMap.computeIfAbsent(viewerUserId) { ConcurrentHashMap() }
        if (cleanNickname.isBlank()) {
            ownerMap.remove(targetUserId)
        } else {
            ownerMap[targetUserId] = security.encryptSensitiveField(cleanNickname)
        }

        auditSink.record(
            TelefamAuditRecord(
                userId = viewerUserId,
                action = if (cleanNickname.isBlank()) "NICKNAME_CLEARED" else "NICKNAME_SET",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return toContactSummary(viewerUserId = viewerUserId, target = target)
    }

    fun setUserBlockState(
        viewerUserId: String,
        targetUserId: String,
        block: Boolean,
        fp: TelefamFingerprintAssessment
    ): TelefamBlockUserResponse? {
        if (targetUserId.isBlank() || viewerUserId == targetUserId) return null
        if (!profilesByUserId.containsKey(targetUserId) || !profilesByUserId.containsKey(viewerUserId)) return null

        return socialMutationLock.withLock {
            val viewerBlocks = blocksMap.computeIfAbsent(viewerUserId) { ConcurrentHashMap.newKeySet() }
            if (block) {
                viewerBlocks.add(targetUserId)
                followingMap[viewerUserId]?.remove(targetUserId)
                followersMap[targetUserId]?.remove(viewerUserId)
                followingMap[targetUserId]?.remove(viewerUserId)
                followersMap[viewerUserId]?.remove(targetUserId)
                syncProfileSocialCounts(viewerUserId)
                syncProfileSocialCounts(targetUserId)
            } else {
                viewerBlocks.remove(targetUserId)
            }

            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = if (block) "BLOCK_USER" else "UNBLOCK_USER",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            TelefamBlockUserResponse(
                targetProfile = toContactSummary(viewerUserId = viewerUserId, target = profilesByUserId[targetUserId]!!),
                ownerProfile = toProfileResponse(profilesByUserId[viewerUserId]!!)
            )
        }
    }

    fun submitUserReport(
        reporterUserId: String,
        targetUserId: String,
        reasonCodeRaw: String,
        detailsRaw: String,
        fp: TelefamFingerprintAssessment
    ): TelefamReportUserResponse? {
        if (targetUserId.isBlank() || reporterUserId == targetUserId) return null
        if (!profilesByUserId.containsKey(targetUserId)) return null
        val reason = TelefamProfileSanitizer.sanitizeReportReason(reasonCodeRaw) ?: return null
        val cleanDetails = TelefamProfileSanitizer.sanitizeReportDetails(detailsRaw)
        val now = clockMs()
        val reportId = UUID.randomUUID().toString()
        reportsMap[reportId] = StoredReport(
            reportId = reportId,
            reporterId = reporterUserId,
            targetId = targetUserId,
            reasonCode = reason,
            detailsEnc = security.encryptSensitiveField(cleanDetails),
            riskScore = fp.riskScore,
            createdAtMs = now
        )
        auditSink.record(
            TelefamAuditRecord(
                userId = reporterUserId,
                action = "REPORT_USER",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore,
                detail = "reason=$reason"
            )
        )
        return TelefamReportUserResponse(
            reportId = reportId,
            status = "SUBMITTED",
            submittedAtEpochMs = now
        )
    }

    fun getPrivacySettings(userId: String): TelefamPrivacySettingsDto {
        return privacySettingsMap[userId] ?: TelefamPrivacySettingsDto(
            updatedAtEpochMs = clockMs()
        )
    }

    fun updatePrivacySettings(
        userId: String,
        payload: TelefamUpdatePrivacyPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamPrivacySettingsDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        val screenshot = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanScreenshot)
        val online = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.onlineIndicators)
        val typing = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.typingIndicators)
        val forward = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.forwardMessage)
        val copy = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.copyMessage)
        val save = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.saveMedia)
        val calls = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.allowCalls)

        if (screenshot == null || online == null || typing == null ||
            forward == null || copy == null || save == null || calls == null
        ) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "PRIVACY_SETTINGS_INVALID",
                    outcome = "DENIED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            return null
        }

        return settingsMutationLock.withLock {
            val prev = privacySettingsMap[userId]
            val next = TelefamPrivacySettingsDto(
                whoCanScreenshot = screenshot,
                onlineIndicators = online,
                typingIndicators = typing,
                readReceipt = payload.readReceipt,
                forwardMessage = forward,
                copyMessage = copy,
                saveMedia = save,
                messageRequest = payload.messageRequest,
                allowCalls = calls,
                settingsVersion = (prev?.settingsVersion ?: 0L) + 1L,
                updatedAtEpochMs = clockMs()
            )
            privacySettingsMap[userId] = next
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "PRIVACY_SETTINGS_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            next
        }
    }

    fun getAppearanceSettings(userId: String): TelefamAppearanceSettingsDto {
        return appearanceSettingsMap[userId] ?: TelefamAppearanceSettingsDto(
            updatedAtEpochMs = clockMs()
        )
    }

    fun updateAppearanceSettings(
        userId: String,
        payload: TelefamUpdateAppearancePayload,
        fp: TelefamFingerprintAssessment
    ): TelefamAppearanceSettingsDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        val cleanTheme = TelefamProfileSanitizer.sanitizeThemeId(payload.themeId)
        val cleanBubble = TelefamProfileSanitizer.sanitizeBubbleColorId(payload.bubbleColorId)
        if (cleanTheme == null || cleanBubble == null) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "APPEARANCE_SETTINGS_INVALID",
                    outcome = "DENIED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            return null
        }

        return settingsMutationLock.withLock {
            val prev = appearanceSettingsMap[userId]
            val next = TelefamAppearanceSettingsDto(
                themeId = cleanTheme,
                bubbleColorId = cleanBubble,
                appearanceVersion = (prev?.appearanceVersion ?: 0L) + 1L,
                updatedAtEpochMs = clockMs()
            )
            appearanceSettingsMap[userId] = next
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "APPEARANCE_SETTINGS_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            next
        }
    }

    private fun syncProfileSocialCounts(userId: String) {
        val current = profilesByUserId[userId] ?: return
        profilesByUserId[userId] = current.copy(
            followersCount = followersMap[userId]?.size ?: 0,
            followingCount = followingMap[userId]?.size ?: 0,
            subscribersCount = subscribersMap[userId]?.size ?: 0
        )
    }

    private fun toContactSummary(viewerUserId: String, target: StoredProfile): TelefamContactSummaryDto {
        val displayName = security.decryptSensitiveField(target.displayNameEnc) ?: "Telefam User"
        val bio = security.decryptSensitiveField(target.bioEnc) ?: ""
        val followingByViewer = followingMap[viewerUserId]?.contains(target.userId) == true
        val followedByTarget = followingMap[target.userId]?.contains(viewerUserId) == true
        val isFriends = followingByViewer && followedByTarget
        val isBlockedByViewer = blocksMap[viewerUserId]?.contains(target.userId) == true
        val subscribedByViewer = subscribersMap[target.userId]?.contains(viewerUserId) == true
        val nickname = nicknamesMap[viewerUserId]?.get(target.userId)?.let { security.decryptSensitiveField(it) }

        return TelefamContactSummaryDto(
            userId = target.userId,
            displayName = displayName,
            username = target.username,
            bio = bio,
            countryIso = target.countryIso,
            avatarMediaId = target.avatarMediaId,
            backgroundMediaIds = target.backgroundMediaIds,
            followersCount = target.followersCount,
            followingCount = target.followingCount,
            subscribersCount = target.subscribersCount,
            relation = TelefamContactRelationDto(
                followingByViewer = followingByViewer,
                followedByTarget = followedByTarget,
                isFriends = isFriends,
                isBlockedByViewer = isBlockedByViewer,
                subscribedByViewer = subscribedByViewer,
                nickname = nickname?.takeIf { it.isNotBlank() }
            ),
            profileLink = "https://telefam.app/@${target.username}",
            updatedAtEpochMs = target.updatedAtMs
        )
    }

    private fun revokeTokenFamily(tokenFamilyId: String) {
        sessions.values
            .filter { it.tokenFamilyId == tokenFamilyId }
            .forEach { it.revoked = true }
    }

    fun revokeSession(
        sessionToken: String,
        refreshToken: String? = null,
        fp: TelefamFingerprintAssessment
    ): Boolean {
        val tokenHash = TelefamBackendSecurityEngine.sha256Hex(sessionToken)
        val storedByAccess = sessions[tokenHash]
        val storedByRefresh = refreshToken?.takeIf { it.isNotBlank() }?.let {
            sessionsByRefreshHash[TelefamBackendSecurityEngine.sha256Hex("rt:$it")]
        }
        val target = storedByAccess ?: storedByRefresh ?: return false
        revokeTokenFamily(target.tokenFamilyId)
        auditSink.record(
            TelefamAuditRecord(
                userId = target.userId,
                action = "SESSION_LOGOUT",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return true
    }

    fun maskPhone(phoneE164: String): String {
        if (phoneE164.length <= 6) return phoneE164
        val prefix = phoneE164.take(4)
        val suffix = phoneE164.takeLast(3)
        return "$prefix **** $suffix"
    }
}
