package com.telefam.tele.backend

import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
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
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val statePersistence: TelefamStatePersistence? = null
) {
    constructor(
        security: TelefamBackendSecurityEngine,
        auditSink: TelefamAuditSink,
        clockMs: () -> Long
    ) : this(security, auditSink, clockMs, null)

    private val dirtyRevision = AtomicLong(0L)
    private val persistedRevision = AtomicLong(0L)
    private val persistenceLock = ReentrantLock()
    private val stateJson = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    private val subjectLocks = ConcurrentHashMap<String, ReentrantLock>()
    private val cooldownStates = ConcurrentHashMap<String, MutableCooldownState>()
    private val rateBuckets = ConcurrentHashMap<String, MutableRateBucket>()
    private val ipVelocity = ConcurrentHashMap<String, AtomicInteger>()
    private val deviceVelocity = ConcurrentHashMap<String, AtomicInteger>()
    private val challenges = ConcurrentHashMap<String, ChallengeRecord>()
    private val usersByPhoneHash = ConcurrentHashMap<String, StoredUser>()
    private val usersByGoogleSubHash = ConcurrentHashMap<String, StoredUser>()
    private val usersByAppleSubHash = ConcurrentHashMap<String, StoredUser>()
    private val usersById = ConcurrentHashMap<String, StoredUser>()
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
    private val notificationSettingsMap = ConcurrentHashMap<String, TelefamNotificationSettingsDto>()
    private val contentPreferencesMap = ConcurrentHashMap<String, TelefamContentPreferencesDto>()
    private val policyAgreementsMap = ConcurrentHashMap<String, TelefamPolicyStatusDto>()
    private val supportTicketsMap = ConcurrentHashMap<String, MutableList<StoredSupportTicket>>()
    private val deletionRequestsMap = ConcurrentHashMap<String, StoredDeletionRequest>()
    private val userSocialTimestamps = ConcurrentHashMap<String, MutableList<Long>>()
    private val userTargetToggleCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val profileMutationLock = ReentrantLock()
    private val socialMutationLock = ReentrantLock()
    private val settingsMutationLock = ReentrantLock()
    private val e2eeLock = ReentrantLock()
    private val chatLock = ReentrantLock()
    private val e2eeBundlesMap = ConcurrentHashMap<String, StoredE2eeBundle>()
    private val e2eePreKeysMap = ConcurrentHashMap<String, MutableList<TelefamPreKeyDto>>()
    private val e2eeBackupsMap = ConcurrentHashMap<String, StoredE2eeBackup>()
    private val conversationsMap = ConcurrentHashMap<String, StoredConversation>()
    private val messagesByConversation = ConcurrentHashMap<String, MutableList<StoredChatMessage>>()
    private val userPresenceMap = ConcurrentHashMap<String, MutablePresenceState>()

    @Serializable
    private data class StoredReport(
        val reportId: String,
        val reporterId: String,
        val targetId: String,
        val reasonCode: String,
        val detailsEnc: String,
        val riskScore: Int,
        val createdAtMs: Long
    )

    @Serializable
    private data class StoredE2eeBundle(
        val userId: String,
        val registrationId: Int,
        val deviceId: Int,
        val identityKeyB64: String,
        val signedPreKeyId: Int,
        val signedPreKeyB64: String,
        val signedPreKeySignatureB64: String,
        val kyberPreKeyId: Int,
        val kyberPreKeyB64: String,
        val kyberPreKeySignatureB64: String,
        val updatedAtMs: Long
    )

    @Serializable
    private data class StoredE2eeBackup(
        val userId: String,
        val wrappedPayloadB64: String,
        val nonceB64: String,
        val tagB64: String,
        val saltB64: String,
        val kdfIterations: Int,
        val keyVersion: Long,
        val updatedAtMs: Long
    )

    @Serializable
    private data class StoredConversation(
        val conversationId: String,
        val userAId: String,
        val userBId: String,
        var lastMessageAtMs: Long = 0L,
        var muteAProtectedUntilMs: Long = 0L,
        var muteBProtectedUntilMs: Long = 0L,
        var disappearingTtlSeconds: Long = 0L
    )

    @Serializable
    private data class StoredChatMessage(
        val messageId: String,
        val conversationId: String,
        val senderId: String,
        val recipientId: String,
        val ciphertextType: Int,
        val ciphertextB64: String,
        val senderDeviceId: Int,
        val replyToMessageId: String?,
        val contentKind: String,
        val disappearingTtlSeconds: Long,
        val expiresAtMs: Long?,
        var deliveredAtMs: Long?,
        var readAtMs: Long?,
        val createdAtMs: Long
    )

    private data class MutablePresenceState(
        var onlineConnections: Int = 0,
        var lastSeenMs: Long = 0L
    )

    @Serializable
    private data class MutableCooldownState(
        var sendCount: Int,
        var cooldownUntilMs: Long,
        var resetAtMs: Long
    )

    @Serializable
    private data class MutableRateBucket(
        var count: Int,
        var resetAtMs: Long
    )

    @Serializable
    private data class StoredSupportTicket(
        val ticketId: String,
        val userId: String,
        val category: String,
        val subject: String,
        val descriptionEnc: String,
        val status: String,
        val createdAtMs: Long,
        val updatedAtMs: Long
    )

    @Serializable
    private data class StoredDeletionRequest(
        val userId: String,
        val authMethod: String,
        var status: String, // PENDING_DELETION | RECOVERED | PURGED
        val requestedAtMs: Long,
        val scheduledPurgeAtMs: Long,
        var recoveredAtMs: Long? = null
    )

    @Serializable
    data class StoredUser(
        val userId: String,
        var phoneHash: String?,
        val googleSubHash: String?,
        var encryptedIdentifier: String,
        val authMethod: String,
        var displayIdentifier: String,
        val appleSubHash: String? = null
    )

    @Serializable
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
        var rotatedAtMs: Long = 0L,
        var rotatedReplacementSession: TelefamAuthSessionResponse? = null,
        var revoked: Boolean = false
    )

    @Serializable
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

    @Serializable
    private data class PersistedChallenge(
        val challengeId: String,
        val phoneHash: String,
        val otpHmac: String,
        val attemptCount: Int,
        val verifyAttempts: Int,
        val expiresAtMs: Long,
        val consumed: Boolean,
        val deviceFpHash: String,
        val ipHash: String
    )

    @Serializable
    private data class PersistentStateSnapshot(
        val cooldownStates: Map<String, MutableCooldownState> = emptyMap(),
        val challenges: Map<String, PersistedChallenge> = emptyMap(),
        val usersByPhoneHash: Map<String, StoredUser> = emptyMap(),
        val usersByGoogleSubHash: Map<String, StoredUser> = emptyMap(),
        val usersByAppleSubHash: Map<String, StoredUser> = emptyMap(),
        val sessions: Map<String, StoredSession> = emptyMap(),
        val profilesByUserId: Map<String, StoredProfile> = emptyMap(),
        val followingMap: Map<String, Set<String>> = emptyMap(),
        val followersMap: Map<String, Set<String>> = emptyMap(),
        val subscribersMap: Map<String, Set<String>> = emptyMap(),
        val nicknamesMap: Map<String, Map<String, String>> = emptyMap(),
        val blocksMap: Map<String, Set<String>> = emptyMap(),
        val reportsMap: Map<String, StoredReport> = emptyMap(),
        val privacySettingsMap: Map<String, TelefamPrivacySettingsDto> = emptyMap(),
        val appearanceSettingsMap: Map<String, TelefamAppearanceSettingsDto> = emptyMap(),
        val notificationSettingsMap: Map<String, TelefamNotificationSettingsDto> = emptyMap(),
        val contentPreferencesMap: Map<String, TelefamContentPreferencesDto> = emptyMap(),
        val policyAgreementsMap: Map<String, TelefamPolicyStatusDto> = emptyMap(),
        val supportTicketsMap: Map<String, List<StoredSupportTicket>> = emptyMap(),
        val deletionRequestsMap: Map<String, StoredDeletionRequest> = emptyMap(),
        val userSocialTimestamps: Map<String, List<Long>> = emptyMap(),
        val userTargetToggleCounts: Map<String, Int> = emptyMap(),
        val e2eeBundlesMap: Map<String, StoredE2eeBundle> = emptyMap(),
        val e2eePreKeysMap: Map<String, List<TelefamPreKeyDto>> = emptyMap(),
        val e2eeBackupsMap: Map<String, StoredE2eeBackup> = emptyMap(),
        val conversationsMap: Map<String, StoredConversation> = emptyMap(),
        val messagesByConversation: Map<String, List<StoredChatMessage>> = emptyMap()
    )

    init {
        restorePersistentState()
    }

    private fun markPersistentStateDirty() {
        dirtyRevision.incrementAndGet()
    }

    fun persistPendingState() {
        val persistence = statePersistence ?: return
        if (dirtyRevision.get() <= persistedRevision.get()) return
        persistenceLock.withLock {
            val revision = dirtyRevision.get()
            if (revision <= persistedRevision.get()) return
            persistence.saveState(stateJson.encodeToString(exportPersistentState()))
            persistedRevision.set(revision)
        }
    }

    fun persistenceHealthCheck(): Boolean = statePersistence?.healthCheck() ?: true

    private fun exportPersistentState(): PersistentStateSnapshot {
        val cooldownCopy = cooldownStates.mapValues { (_, value) ->
            synchronized(value) { MutableCooldownState(value.sendCount, value.cooldownUntilMs, value.resetAtMs) }
        }
        val challengeCopy = challenges.mapValues { (_, value) ->
            PersistedChallenge(
                challengeId = value.challengeId,
                phoneHash = value.phoneHash,
                otpHmac = value.otpHmac,
                attemptCount = value.attemptCount,
                verifyAttempts = value.verifyAttempts.get(),
                expiresAtMs = value.expiresAtMs,
                consumed = value.consumed,
                deviceFpHash = value.deviceFpHash,
                ipHash = value.ipHash
            )
        }
        val profileCopy = profileMutationLock.withLock { profilesByUserId.toMap() }
        val followingCopy = socialMutationLock.withLock { followingMap.mapValues { it.value.toSet() } }
        val followersCopy = socialMutationLock.withLock { followersMap.mapValues { it.value.toSet() } }
        val subscribersCopy = socialMutationLock.withLock { subscribersMap.mapValues { it.value.toSet() } }
        val blocksCopy = socialMutationLock.withLock { blocksMap.mapValues { it.value.toSet() } }
        val nicknameCopy = socialMutationLock.withLock { nicknamesMap.mapValues { it.value.toMap() } }
        val privacyCopy = settingsMutationLock.withLock { privacySettingsMap.toMap() }
        val appearanceCopy = settingsMutationLock.withLock { appearanceSettingsMap.toMap() }
        val notificationsCopy = settingsMutationLock.withLock { notificationSettingsMap.toMap() }
        val contentPrefsCopy = settingsMutationLock.withLock { contentPreferencesMap.toMap() }
        val policiesCopy = settingsMutationLock.withLock { policyAgreementsMap.toMap() }
        val ticketsCopy = settingsMutationLock.withLock { supportTicketsMap.mapValues { it.value.toList() } }
        val deletionCopy = settingsMutationLock.withLock { deletionRequestsMap.mapValues { it.value.copy() } }
        val e2eeBundlesCopy = e2eeLock.withLock { e2eeBundlesMap.toMap() }
        val e2eePreKeysCopy = e2eeLock.withLock { e2eePreKeysMap.mapValues { it.value.toList() } }
        val e2eeBackupsCopy = e2eeLock.withLock { e2eeBackupsMap.toMap() }
        val conversationsCopy = chatLock.withLock { conversationsMap.mapValues { it.value.copy() } }
        val messagesCopy = chatLock.withLock { messagesByConversation.mapValues { (_, list) -> list.map { it.copy() } } }
        val timestampsCopy = userSocialTimestamps.mapValues { (_, values) -> synchronized(values) { values.toList() } }
        return PersistentStateSnapshot(
            cooldownStates = cooldownCopy,
            challenges = challengeCopy,
            usersByPhoneHash = usersByPhoneHash.toMap(),
            usersByGoogleSubHash = usersByGoogleSubHash.toMap(),
            usersByAppleSubHash = usersByAppleSubHash.toMap(),
            sessions = sessions.mapValues { it.value.copy() },
            profilesByUserId = profileCopy,
            followingMap = followingCopy,
            followersMap = followersCopy,
            subscribersMap = subscribersCopy,
            nicknamesMap = nicknameCopy,
            blocksMap = blocksCopy,
            reportsMap = reportsMap.toMap(),
            privacySettingsMap = privacyCopy,
            appearanceSettingsMap = appearanceCopy,
            notificationSettingsMap = notificationsCopy,
            contentPreferencesMap = contentPrefsCopy,
            policyAgreementsMap = policiesCopy,
            supportTicketsMap = ticketsCopy,
            deletionRequestsMap = deletionCopy,
            userSocialTimestamps = timestampsCopy,
            userTargetToggleCounts = userTargetToggleCounts.mapValues { it.value.get() },
            e2eeBundlesMap = e2eeBundlesCopy,
            e2eePreKeysMap = e2eePreKeysCopy,
            e2eeBackupsMap = e2eeBackupsCopy,
            conversationsMap = conversationsCopy,
            messagesByConversation = messagesCopy
        )
    }

    private fun restorePersistentState() {
        val serialized = statePersistence?.loadState() ?: return
        val snapshot = stateJson.decodeFromString<PersistentStateSnapshot>(serialized)
        cooldownStates.putAll(snapshot.cooldownStates.mapValues { (_, value) ->
            MutableCooldownState(value.sendCount, value.cooldownUntilMs, value.resetAtMs)
        })
        challenges.putAll(snapshot.challenges.mapValues { (_, value) ->
            ChallengeRecord(
                challengeId = value.challengeId,
                phoneHash = value.phoneHash,
                otpHmac = value.otpHmac,
                attemptCount = value.attemptCount,
                verifyAttempts = AtomicInteger(value.verifyAttempts),
                expiresAtMs = value.expiresAtMs,
                consumed = value.consumed,
                deviceFpHash = value.deviceFpHash,
                ipHash = value.ipHash
            )
        })
        usersByPhoneHash.putAll(snapshot.usersByPhoneHash)
        usersByGoogleSubHash.putAll(snapshot.usersByGoogleSubHash)
        usersByAppleSubHash.putAll(snapshot.usersByAppleSubHash)
        snapshot.usersByPhoneHash.values.forEach { usersById[it.userId] = it }
        snapshot.usersByGoogleSubHash.values.forEach { usersById[it.userId] = it }
        snapshot.usersByAppleSubHash.values.forEach { usersById[it.userId] = it }
        sessions.putAll(snapshot.sessions.mapValues { it.value.copy() })
        sessions.values.forEach { sessionsByRefreshHash[it.refreshTokenHash] = it }
        profilesByUserId.putAll(snapshot.profilesByUserId)
        snapshot.profilesByUserId.values.forEach { usernamesIndex[it.username] = it.userId }
        snapshot.followingMap.forEach { (key, values) -> followingMap[key] = ConcurrentHashMap.newKeySet<String>().apply { addAll(values) } }
        snapshot.followersMap.forEach { (key, values) -> followersMap[key] = ConcurrentHashMap.newKeySet<String>().apply { addAll(values) } }
        snapshot.subscribersMap.forEach { (key, values) -> subscribersMap[key] = ConcurrentHashMap.newKeySet<String>().apply { addAll(values) } }
        snapshot.blocksMap.forEach { (key, values) -> blocksMap[key] = ConcurrentHashMap.newKeySet<String>().apply { addAll(values) } }
        snapshot.nicknamesMap.forEach { (key, values) -> nicknamesMap[key] = ConcurrentHashMap<String, String>().apply { putAll(values) } }
        reportsMap.putAll(snapshot.reportsMap)
        privacySettingsMap.putAll(snapshot.privacySettingsMap)
        appearanceSettingsMap.putAll(snapshot.appearanceSettingsMap)
        notificationSettingsMap.putAll(snapshot.notificationSettingsMap)
        contentPreferencesMap.putAll(snapshot.contentPreferencesMap)
        policyAgreementsMap.putAll(snapshot.policyAgreementsMap)
        snapshot.supportTicketsMap.forEach { (key, values) -> supportTicketsMap[key] = values.toMutableList() }
        deletionRequestsMap.putAll(snapshot.deletionRequestsMap.mapValues { it.value.copy() })
        snapshot.userSocialTimestamps.forEach { (key, values) -> userSocialTimestamps[key] = values.toMutableList() }
        snapshot.userTargetToggleCounts.forEach { (key, value) -> userTargetToggleCounts[key] = AtomicInteger(value) }
        e2eeBundlesMap.putAll(snapshot.e2eeBundlesMap)
        snapshot.e2eePreKeysMap.forEach { (key, values) -> e2eePreKeysMap[key] = values.toMutableList() }
        e2eeBackupsMap.putAll(snapshot.e2eeBackupsMap)
        conversationsMap.putAll(snapshot.conversationsMap.mapValues { it.value.copy() })
        snapshot.messagesByConversation.forEach { (key, values) -> messagesByConversation[key] = values.map { it.copy() }.toMutableList() }
        dirtyRevision.set(0L)
        persistedRevision.set(0L)
    }

    sealed class AuthLoginOutcome {
        data class Success(val session: TelefamAuthSessionResponse) : AuthLoginOutcome()
        data object AccountPurged : AuthLoginOutcome()
        data object InvalidCredentials : AuthLoginOutcome()
    }

    sealed class PrivacyUpdateResult {
        data class Success(val settings: TelefamPrivacySettingsDto) : PrivacyUpdateResult()
        data object PhoneVerificationRequired : PrivacyUpdateResult()
        data object InvalidInput : PrivacyUpdateResult()
    }

    sealed class DeleteAccountResult {
        data class Scheduled(val response: TelefamDeleteAccountResponse) : DeleteAccountResult()
        data object OwnershipVerificationFailed : DeleteAccountResult()
        data object InvalidRequest : DeleteAccountResult()
    }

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
        const val ACCESS_TOKEN_TTL_MS = 60L * 60 * 1000L
        const val REFRESH_TOKEN_TTL_MS = 90L * 24 * 60 * 60 * 1000L
        const val REFRESH_ROTATION_GRACE_MS = 15_000L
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

    private fun incrementWindowCount(map: ConcurrentHashMap<String, AtomicInteger>, key: String, windowMs: Long): Int {
        val now = clockMs()
        val windowBucket = "$key:${now / windowMs}"
        val counter = map.computeIfAbsent(windowBucket) { AtomicInteger(0) }
        if (map.size > 4096) {
            val activeSuffix = ":${now / windowMs}"
            map.keys.removeIf { !it.endsWith(activeSuffix) }
        }
        return counter.incrementAndGet()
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

        val ipHitsPerMin = incrementWindowCount(ipVelocity, ipHash, 60_000L)
        val devHitsPerMin = incrementWindowCount(deviceVelocity, deviceFpHash, 60_000L)

        var risk = 0
        if (deviceFpHash.length != 64 || !deviceFpHash.all { it in '0'..'9' || it in 'a'..'f' }) risk += 70
        if (ipHitsPerMin > 240) risk += 35
        if (devHitsPerMin > 180) risk += 35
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
            markPersistentStateDirty()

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
        markPersistentStateDirty()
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
        markPersistentStateDirty()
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
        usersById[user.userId] = user
        val recoveryCheck = checkAndRecoverOrPurgeOnLogin(user.userId, now)
        if (recoveryCheck == LoginDeletionCheck.PURGED) {
            return null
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
            now = now,
            recoveredFromDeletion = recoveryCheck == LoginDeletionCheck.RECOVERED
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

    fun tryVerifyChallengeAndIssueSession(
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        fp: TelefamFingerprintAssessment
    ): AuthLoginOutcome {
        val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:$phoneE164")
        val existingUser = usersByPhoneHash[phoneHash]
        if (existingUser != null && isUserPurgedOrExpired(existingUser.userId, clockMs())) {
            // Check challenge first so invalid OTPs don't leak purge status
            val ch = challenges[challengeId]
            if (ch == null || ch.consumed || clockMs() > ch.expiresAtMs || ch.phoneHash != phoneHash ||
                !security.verifyOtpConstantTime(ch.otpHmac, challengeId, phoneHash, otpCode)
            ) {
                return AuthLoginOutcome.InvalidCredentials
            }
            return AuthLoginOutcome.AccountPurged
        }
        val res = verifyChallengeAndIssueSession(challengeId, phoneE164, otpCode, fp)
            ?: return AuthLoginOutcome.InvalidCredentials
        return AuthLoginOutcome.Success(res)
    }

    fun issueGoogleSession(
        googleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): TelefamAuthSessionResponse {
        return when (val out = tryIssueGoogleSession(googleSub, email, fp)) {
            is AuthLoginOutcome.Success -> out.session
            else -> throw IllegalStateException("ACCOUNT_PURGED")
        }
    }

    fun tryIssueGoogleSession(
        googleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): AuthLoginOutcome {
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
        usersById[user.userId] = user
        val recoveryCheck = checkAndRecoverOrPurgeOnLogin(user.userId, now)
        if (recoveryCheck == LoginDeletionCheck.PURGED) {
            return AuthLoginOutcome.AccountPurged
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
            now = now,
            recoveredFromDeletion = recoveryCheck == LoginDeletionCheck.RECOVERED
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
        return AuthLoginOutcome.Success(response)
    }

    fun issueAppleSession(
        appleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): TelefamAuthSessionResponse {
        return when (val out = tryIssueAppleSession(appleSub, email, fp)) {
            is AuthLoginOutcome.Success -> out.session
            else -> throw IllegalStateException("ACCOUNT_PURGED")
        }
    }

    fun tryIssueAppleSession(
        appleSub: String,
        email: String,
        fp: TelefamFingerprintAssessment
    ): AuthLoginOutcome {
        val now = clockMs()
        val subHash = TelefamBackendSecurityEngine.sha256Hex("asub:$appleSub")
        val user = usersByAppleSubHash.computeIfAbsent(subHash) {
            StoredUser(
                userId = UUID.randomUUID().toString(),
                phoneHash = null,
                googleSubHash = null,
                encryptedIdentifier = security.encryptSensitiveField(email),
                authMethod = "APPLE",
                displayIdentifier = email,
                appleSubHash = subHash
            )
        }
        usersById[user.userId] = user
        val recoveryCheck = checkAndRecoverOrPurgeOnLogin(user.userId, now)
        if (recoveryCheck == LoginDeletionCheck.PURGED) {
            return AuthLoginOutcome.AccountPurged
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
            now = now,
            recoveredFromDeletion = recoveryCheck == LoginDeletionCheck.RECOVERED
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
        return AuthLoginOutcome.Success(response)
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
                val replacement = stored.rotatedReplacementSession
                if (fp.deviceFpHash == stored.deviceFpHash &&
                    replacement != null &&
                    now - stored.rotatedAtMs <= REFRESH_ROTATION_GRACE_MS &&
                    now <= stored.refreshExpiresAtMs
                ) {
                    return@withLock RefreshSessionResult.Success(replacement)
                }
                // Reuse outside same-device retry grace window -> revoke entire token family immediately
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
            stored.rotatedAtMs = now
            stored.revoked = true

            val rotated = mintSessionTokens(
                userId = stored.userId,
                authMethod = stored.authMethod,
                displayIdentifier = stored.displayIdentifier,
                tokenFamilyId = stored.tokenFamilyId,
                fp = fp,
                now = now
            )
            stored.rotatedReplacementSession = rotated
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
        now: Long,
        recoveredFromDeletion: Boolean = false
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
        markPersistentStateDirty()

        return TelefamAuthSessionResponse(
            userId = userId,
            sessionToken = accessToken,
            refreshToken = refreshToken,
            authMethod = authMethod,
            displayIdentifier = displayIdentifier,
            expiresAtEpochMs = accessExpiresAt,
            refreshExpiresAtEpochMs = refreshExpiresAt,
            profile = getProfileForUser(userId),
            recoveredFromDeletion = recoveredFromDeletion
        )
    }

    fun resolveActiveSession(sessionToken: String, fp: TelefamFingerprintAssessment): StoredSession? {
        if (sessionToken.isBlank()) return null
        val now = clockMs()
        val tokenHash = TelefamBackendSecurityEngine.sha256Hex(sessionToken)
        val stored = sessions[tokenHash] ?: return null
        if (stored.revoked || now > stored.expiresAtMs) return null
        if (stored.deviceFpHash != fp.deviceFpHash) return null
        val deletionReq = deletionRequestsMap[stored.userId]
        if (deletionReq != null && (deletionReq.status == "PENDING_DELETION" || deletionReq.status == "PURGED")) {
            return null
        }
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
            markPersistentStateDirty()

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
            markPersistentStateDirty()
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
        markPersistentStateDirty()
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
            markPersistentStateDirty()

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
        markPersistentStateDirty()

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
            markPersistentStateDirty()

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
        markPersistentStateDirty()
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

    fun updatePrivacySettingsValidated(
        userId: String,
        payload: TelefamUpdatePrivacyPayload,
        fp: TelefamFingerprintAssessment
    ): PrivacyUpdateResult {
        val profile = profilesByUserId[userId] ?: return PrivacyUpdateResult.InvalidInput
        val screenshot = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanScreenshot)
        val online = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.onlineIndicators)
        val typing = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.typingIndicators)
        val forward = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.forwardMessage)
        val copy = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.copyMessage)
        val save = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.saveMedia)
        val calls = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.allowCalls)
        val seeVideos = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanSeeVideos)
        val seeLikes = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanSeeLikes)
        val comment = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanComment)
        val seeFollowing = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanSeeFollowing)
        val mention = TelefamProfileSanitizer.sanitizePrivacyAudience(payload.whoCanMention)

        val audiences = listOf(
            screenshot, online, typing, forward, copy, save, calls,
            seeVideos, seeLikes, comment, seeFollowing, mention
        )
        if (audiences.any { it == null }) {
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
            return PrivacyUpdateResult.InvalidInput
        }

        if (!profile.phoneVerified && audiences.any { it == "CONTACTS" }) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "PRIVACY_CONTACTS_PHONE_REQUIRED",
                    outcome = "DENIED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            return PrivacyUpdateResult.PhoneVerificationRequired
        }

        return settingsMutationLock.withLock {
            val prev = privacySettingsMap[userId]
            val next = TelefamPrivacySettingsDto(
                whoCanScreenshot = screenshot!!,
                onlineIndicators = online!!,
                typingIndicators = typing!!,
                readReceipt = payload.readReceipt,
                forwardMessage = forward!!,
                copyMessage = copy!!,
                saveMedia = save!!,
                messageRequest = payload.messageRequest,
                allowCalls = calls!!,
                privateAccount = payload.privateAccount,
                activityStatus = payload.activityStatus,
                whoCanSeeVideos = seeVideos!!,
                whoCanSeeLikes = seeLikes!!,
                whoCanComment = comment!!,
                whoCanSeeFollowing = seeFollowing!!,
                whoCanMention = mention!!,
                settingsVersion = (prev?.settingsVersion ?: 0L) + 1L,
                updatedAtEpochMs = clockMs()
            )
            privacySettingsMap[userId] = next
            markPersistentStateDirty()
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
            PrivacyUpdateResult.Success(next)
        }
    }

    fun updatePrivacySettings(
        userId: String,
        payload: TelefamUpdatePrivacyPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamPrivacySettingsDto? {
        return when (val res = updatePrivacySettingsValidated(userId, payload, fp)) {
            is PrivacyUpdateResult.Success -> res.settings
            else -> null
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
            markPersistentStateDirty()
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

    fun getNotificationSettings(userId: String): TelefamNotificationSettingsDto {
        return notificationSettingsMap[userId] ?: TelefamNotificationSettingsDto(
            updatedAtEpochMs = clockMs()
        )
    }

    fun updateNotificationSettings(
        userId: String,
        payload: TelefamUpdateNotificationsPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamNotificationSettingsDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        return settingsMutationLock.withLock {
            val prev = notificationSettingsMap[userId]
            val next = TelefamNotificationSettingsDto(
                pushEnabled = payload.pushEnabled,
                messagePreviews = payload.messagePreviews,
                emailEnabled = payload.emailEnabled,
                smsEnabled = payload.smsEnabled,
                activityAlerts = payload.activityAlerts,
                soundEnabled = payload.soundEnabled,
                settingsVersion = (prev?.settingsVersion ?: 0L) + 1L,
                updatedAtEpochMs = clockMs()
            )
            notificationSettingsMap[userId] = next
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "NOTIFICATION_SETTINGS_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            next
        }
    }

    fun getContentPreferences(userId: String): TelefamContentPreferencesDto {
        return contentPreferencesMap[userId] ?: TelefamContentPreferencesDto(
            updatedAtEpochMs = clockMs()
        )
    }

    fun updateContentPreferences(
        userId: String,
        payload: TelefamUpdateContentPrefsPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamContentPreferencesDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        val quality = TelefamProfileSanitizer.sanitizeVideoQuality(payload.videoQuality) ?: return null
        val lang = TelefamProfileSanitizer.sanitizePreferredLanguage(payload.preferredLanguage)
        return settingsMutationLock.withLock {
            val prev = contentPreferencesMap[userId]
            val next = TelefamContentPreferencesDto(
                suggestedContent = payload.suggestedContent,
                preferredLanguage = lang,
                videoQuality = quality,
                autoplayMedia = payload.autoplayMedia,
                dataSaver = payload.dataSaver,
                prefsVersion = (prev?.prefsVersion ?: 0L) + 1L,
                updatedAtEpochMs = clockMs()
            )
            contentPreferencesMap[userId] = next
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "CONTENT_PREFERENCES_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            next
        }
    }

    fun getPolicyStatus(userId: String): TelefamPolicyStatusDto {
        return policyAgreementsMap[userId] ?: TelefamPolicyStatusDto()
    }

    fun agreePolicies(
        userId: String,
        payload: TelefamAgreePoliciesPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamPolicyStatusDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        val now = clockMs()
        val tos = payload.tosVersion.trim().ifBlank { "2026.1" }.take(32)
        val priv = payload.privacyVersion.trim().ifBlank { "2026.1" }.take(32)
        val guide = payload.guidelinesVersion.trim().ifBlank { "2026.1" }.take(32)
        return settingsMutationLock.withLock {
            val next = TelefamPolicyStatusDto(
                tosVersion = tos,
                privacyVersion = priv,
                guidelinesVersion = guide,
                agreed = true,
                agreedAtEpochMs = now
            )
            policyAgreementsMap[userId] = next
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "POLICIES_AGREED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            next
        }
    }

    fun listBlockedUsers(viewerUserId: String): TelefamBlockedUsersResponse {
        val blockedIds = blocksMap[viewerUserId].orEmpty()
        val list = blockedIds.mapNotNull { targetId ->
            profilesByUserId[targetId]?.let { toContactSummary(viewerUserId, it) }
        }.sortedBy { it.displayName.lowercase() }
        return TelefamBlockedUsersResponse(
            items = list,
            totalCount = list.size
        )
    }

    fun submitProblemTicket(
        userId: String,
        payload: TelefamSubmitProblemTicketPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamProblemTicketDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        val category = TelefamProfileSanitizer.sanitizeTicketCategory(payload.category) ?: return null
        val subject = TelefamProfileSanitizer.sanitizeTicketSubject(payload.subject)
        val description = TelefamProfileSanitizer.sanitizeTicketDescription(payload.description)
        if (subject.length < 3 || description.length < 6) return null
        val now = clockMs()
        val ticket = StoredSupportTicket(
            ticketId = UUID.randomUUID().toString(),
            userId = userId,
            category = category,
            subject = subject,
            descriptionEnc = security.encryptSensitiveField(description),
            status = "OPEN",
            createdAtMs = now,
            updatedAtMs = now
        )
        settingsMutationLock.withLock {
            supportTicketsMap.computeIfAbsent(userId) { mutableListOf() }.add(0, ticket)
            markPersistentStateDirty()
        }
        auditSink.record(
            TelefamAuditRecord(
                userId = userId,
                action = "SUPPORT_TICKET_SUBMITTED",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore,
                detail = category
            )
        )
        return TelefamProblemTicketDto(
            ticketId = ticket.ticketId,
            category = ticket.category,
            subject = ticket.subject,
            description = description,
            status = ticket.status,
            createdAtEpochMs = ticket.createdAtMs,
            updatedAtEpochMs = ticket.updatedAtMs
        )
    }

    fun listProblemTickets(userId: String): TelefamListProblemTicketsResponse {
        val list = settingsMutationLock.withLock {
            supportTicketsMap[userId].orEmpty().toList()
        }.map { t ->
            TelefamProblemTicketDto(
                ticketId = t.ticketId,
                category = t.category,
                subject = t.subject,
                description = security.decryptSensitiveField(t.descriptionEnc) ?: "",
                status = t.status,
                createdAtEpochMs = t.createdAtMs,
                updatedAtEpochMs = t.updatedAtMs
            )
        }
        return TelefamListProblemTicketsResponse(items = list)
    }

    fun confirmPhoneVerificationForUser(
        userId: String,
        challengeId: String,
        phoneE164: String,
        otpCode: String,
        fp: TelefamFingerprintAssessment
    ): TelefamUserProfileResponse? {
        val now = clockMs()
        val phoneHash = TelefamBackendSecurityEngine.sha256Hex("phone:$phoneE164")
        val challenge = challenges[challengeId] ?: return null
        if (challenge.consumed || now > challenge.expiresAtMs || challenge.phoneHash != phoneHash) {
            return null
        }
        val attempt = challenge.verifyAttempts.incrementAndGet()
        markPersistentStateDirty()
        if (attempt > MAX_VERIFY_ATTEMPTS) {
            challenge.consumed = true
            return null
        }
        if (!security.verifyOtpConstantTime(challenge.otpHmac, challengeId, phoneHash, otpCode)) {
            return null
        }
        challenge.consumed = true

        val existingOwner = usersByPhoneHash[phoneHash]
        if (existingOwner != null && existingOwner.userId != userId) {
            return null
        }

        val inferredIso = TelefamProfileSanitizer.inferIsoFromPhoneE164(phoneE164)
        return profileMutationLock.withLock {
            val currentProfile = profilesByUserId[userId] ?: return@withLock null
            val storedUser = usersById[userId]
            if (storedUser != null) {
                storedUser.phoneHash = phoneHash
                usersByPhoneHash[phoneHash] = storedUser
                if (storedUser.authMethod == "PHONE_OTP") {
                    storedUser.encryptedIdentifier = security.encryptSensitiveField(phoneE164)
                    storedUser.displayIdentifier = maskPhone(phoneE164)
                }
            }
            val updated = currentProfile.copy(
                phoneVerified = true,
                verifiedPhoneCountryIso = inferredIso ?: currentProfile.verifiedPhoneCountryIso,
                countryTrustLevel = "VERIFIED_PHONE",
                profileVersion = currentProfile.profileVersion + 1L,
                updatedAtMs = now
            )
            profilesByUserId[userId] = updated
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "PHONE_VERIFIED_FOR_ACCOUNT",
                    outcome = "SUCCESS",
                    phoneHash = phoneHash,
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            toProfileResponse(updated)
        }
    }

    fun exportAccountData(userId: String): TelefamAccountDataExportDto? {
        val profile = getProfileForUser(userId) ?: return null
        val user = usersById[userId]
        val convCount = chatLock.withLock {
            conversationsMap.values.count { it.userAId == userId || it.userBId == userId }
        }
        return TelefamAccountDataExportDto(
            exportedAtEpochMs = clockMs(),
            authMethod = user?.authMethod ?: "UNKNOWN",
            displayIdentifier = user?.displayIdentifier ?: "@${profile.username}",
            profile = profile,
            privacy = getPrivacySettings(userId),
            notifications = getNotificationSettings(userId),
            contentPreferences = getContentPreferences(userId),
            appearance = getAppearanceSettings(userId),
            policyStatus = getPolicyStatus(userId),
            blockedUsersCount = blocksMap[userId]?.size ?: 0,
            conversationsCount = convCount,
            tickets = listProblemTickets(userId).items
        )
    }

    fun resolvePhoneForDeleteOtp(userId: String): String? {
        val user = usersById[userId] ?: return null
        if (user.authMethod == "PHONE_OTP") {
            return security.decryptSensitiveField(user.encryptedIdentifier)
                ?.takeIf { it.matches(Regex("^\\+[1-9]\\d{6,14}$")) }
        }
        return null
    }

    suspend fun confirmDeleteAccount(
        userId: String,
        payload: TelefamDeleteAccountConfirmPayload,
        fp: TelefamFingerprintAssessment,
        googleVerifier: GoogleIdTokenVerifier,
        appleVerifier: AppleIdentityTokenVerifier
    ): DeleteAccountResult {
        val user = usersById[userId] ?: return DeleteAccountResult.InvalidRequest
        val method = payload.verificationMethod.trim().uppercase()
        if (method != user.authMethod.uppercase()) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "ACCOUNT_DELETE_METHOD_MISMATCH",
                    outcome = "DENIED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = maxOf(fp.riskScore, 60)
                )
            )
            return DeleteAccountResult.OwnershipVerificationFailed
        }

        val now = clockMs()
        val verified = when (method) {
            "GOOGLE" -> {
                val token = payload.googleIdToken.orEmpty()
                val res = googleVerifier.verify(token)
                res != null && TelefamBackendSecurityEngine.sha256Hex("gsub:${res.first}") == user.googleSubHash
            }
            "APPLE" -> {
                val token = payload.appleIdentityToken.orEmpty()
                val res = appleVerifier.verify(token)
                res != null && TelefamBackendSecurityEngine.sha256Hex("asub:${res.first}") == user.appleSubHash
            }
            "PHONE_OTP" -> {
                val cid = payload.challengeId.orEmpty()
                val code = payload.otpCode.orEmpty()
                val phoneHash = user.phoneHash
                val challenge = challenges[cid]
                if (phoneHash == null || challenge == null || challenge.consumed ||
                    now > challenge.expiresAtMs || challenge.phoneHash != phoneHash
                ) {
                    false
                } else {
                    val attempts = challenge.verifyAttempts.incrementAndGet()
                    markPersistentStateDirty()
                    if (attempts > MAX_VERIFY_ATTEMPTS) {
                        challenge.consumed = true
                        false
                    } else if (security.verifyOtpConstantTime(challenge.otpHmac, cid, phoneHash, code)) {
                        challenge.consumed = true
                        true
                    } else {
                        false
                    }
                }
            }
            else -> false
        }

        if (!verified) {
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "ACCOUNT_DELETE_OWNERSHIP_FAILED",
                    outcome = "DENIED",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = maxOf(fp.riskScore, 70)
                )
            )
            return DeleteAccountResult.OwnershipVerificationFailed
        }

        val purgeAtMs = now + 30L * 24L * 60L * 60L * 1000L
        settingsMutationLock.withLock {
            deletionRequestsMap[userId] = StoredDeletionRequest(
                userId = userId,
                authMethod = user.authMethod,
                status = "PENDING_DELETION",
                requestedAtMs = now,
                scheduledPurgeAtMs = purgeAtMs,
                recoveredAtMs = null
            )
            sessions.values.filter { it.userId == userId }.forEach { it.revoked = true }
            markPersistentStateDirty()
        }
        auditSink.record(
            TelefamAuditRecord(
                userId = userId,
                action = "ACCOUNT_DELETION_SCHEDULED",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore,
                detail = "30d_grace"
            )
        )
        return DeleteAccountResult.Scheduled(
            TelefamDeleteAccountResponse(
                status = "PENDING_DELETION",
                scheduledPurgeAtEpochMs = purgeAtMs,
                recoveryWindowDays = 30
            )
        )
    }

    private enum class LoginDeletionCheck { ACTIVE, RECOVERED, PURGED }

    private fun isUserPurgedOrExpired(userId: String, now: Long): Boolean {
        val req = deletionRequestsMap[userId] ?: return false
        return req.status == "PURGED" || (req.status == "PENDING_DELETION" && now >= req.scheduledPurgeAtMs)
    }

    private fun checkAndRecoverOrPurgeOnLogin(userId: String, now: Long): LoginDeletionCheck {
        val req = deletionRequestsMap[userId] ?: return LoginDeletionCheck.ACTIVE
        if (req.status == "PURGED") return LoginDeletionCheck.PURGED
        if (req.status == "PENDING_DELETION") {
            if (now >= req.scheduledPurgeAtMs) {
                purgeUserPermanently(userId)
                return LoginDeletionCheck.PURGED
            }
            settingsMutationLock.withLock {
                req.status = "RECOVERED"
                req.recoveredAtMs = now
                markPersistentStateDirty()
            }
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "ACCOUNT_RECOVERED_FROM_DELETION",
                    outcome = "SUCCESS"
                )
            )
            return LoginDeletionCheck.RECOVERED
        }
        return LoginDeletionCheck.ACTIVE
    }

    private fun purgeUserPermanently(userId: String) {
        settingsMutationLock.withLock {
            val req = deletionRequestsMap[userId]
            if (req != null) {
                req.status = "PURGED"
            }
            sessions.values.filter { it.userId == userId }.forEach { it.revoked = true }
            val profile = profilesByUserId.remove(userId)
            if (profile != null) {
                usernamesIndex.remove(profile.username)
            }
            privacySettingsMap.remove(userId)
            appearanceSettingsMap.remove(userId)
            notificationSettingsMap.remove(userId)
            contentPreferencesMap.remove(userId)
            policyAgreementsMap.remove(userId)
            supportTicketsMap.remove(userId)
            markPersistentStateDirty()
        }
        auditSink.record(
            TelefamAuditRecord(
                userId = userId,
                action = "ACCOUNT_PURGED",
                outcome = "SUCCESS"
            )
        )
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
        markPersistentStateDirty()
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

    // ==================== E2EE (libsignal) & Chat Operations ====================

    fun canonicalConversationId(userOne: String, userTwo: String): String {
        return if (userOne <= userTwo) "$userOne::$userTwo" else "$userTwo::$userOne"
    }

    fun markUserOnline(userId: String, online: Boolean) {
        val now = clockMs()
        val state = userPresenceMap.computeIfAbsent(userId) { MutablePresenceState(0, now) }
        synchronized(state) {
            if (online) {
                state.onlineConnections += 1
            } else {
                state.onlineConnections = maxOf(0, state.onlineConnections - 1)
                state.lastSeenMs = now
            }
        }
    }

    fun visiblePresenceForViewer(viewerUserId: String, targetUserId: String): Pair<Boolean, Long?> {
        if (isEitherBlocked(viewerUserId, targetUserId)) return false to null
        val targetPrivacy = getPrivacySettings(targetUserId)
        val viewerPrivacy = getPrivacySettings(viewerUserId)
        if (targetPrivacy.onlineIndicators == "NOBODY" || viewerPrivacy.onlineIndicators == "NOBODY") {
            return false to null
        }
        val state = userPresenceMap[targetUserId] ?: return false to profilesByUserId[targetUserId]?.updatedAtMs
        return synchronized(state) {
            (state.onlineConnections > 0) to (if (state.onlineConnections > 0) null else state.lastSeenMs)
        }
    }

    fun canTransmitTypingIndicator(senderUserId: String, recipientUserId: String): Boolean {
        if (isEitherBlocked(senderUserId, recipientUserId)) return false
        val senderPriv = getPrivacySettings(senderUserId)
        val recipientPriv = getPrivacySettings(recipientUserId)
        return senderPriv.typingIndicators == "ANYONE" && recipientPriv.typingIndicators == "ANYONE"
    }

    fun registerE2eeKeys(
        userId: String,
        payload: TelefamRegisterE2eeKeysPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamRegisterE2eeKeysResponse? {
        if (!profilesByUserId.containsKey(userId)) return null
        if (payload.identityKeyB64.isBlank() ||
            payload.signedPreKeyB64.isBlank() ||
            payload.signedPreKeySignatureB64.isBlank()
        ) {
            return null
        }
        val now = clockMs()
        return e2eeLock.withLock {
            e2eeBundlesMap[userId] = StoredE2eeBundle(
                userId = userId,
                registrationId = payload.registrationId,
                deviceId = payload.deviceId.coerceAtLeast(1),
                identityKeyB64 = payload.identityKeyB64,
                signedPreKeyId = payload.signedPreKeyId,
                signedPreKeyB64 = payload.signedPreKeyB64,
                signedPreKeySignatureB64 = payload.signedPreKeySignatureB64,
                kyberPreKeyId = payload.kyberPreKeyId,
                kyberPreKeyB64 = payload.kyberPreKeyB64,
                kyberPreKeySignatureB64 = payload.kyberPreKeySignatureB64,
                updatedAtMs = now
            )
            val preKeys = e2eePreKeysMap.computeIfAbsent(userId) { mutableListOf() }
            if (payload.oneTimePreKeys.isNotEmpty()) {
                val existingIds = preKeys.map { it.keyId }.toMutableSet()
                payload.oneTimePreKeys.take(100).forEach { pk ->
                    if (pk.publicKeyB64.isNotBlank() && existingIds.add(pk.keyId)) {
                        preKeys.add(pk)
                    }
                }
            }
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "E2EE_KEYS_REGISTERED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore,
                    detail = "preKeys=${preKeys.size}"
                )
            )
            TelefamRegisterE2eeKeysResponse(
                registered = true,
                remainingPreKeys = preKeys.size,
                updatedAtEpochMs = now
            )
        }
    }

    fun fetchE2eeBundle(
        viewerUserId: String,
        targetUserId: String,
        fp: TelefamFingerprintAssessment
    ): TelefamE2eePreKeyBundleDto? {
        if (targetUserId.isBlank() || isEitherBlocked(viewerUserId, targetUserId)) return null
        return e2eeLock.withLock {
            val bundle = e2eeBundlesMap[targetUserId] ?: return@withLock null
            val preKeys = e2eePreKeysMap[targetUserId]
            val popped = if (!preKeys.isNullOrEmpty()) preKeys.removeAt(0) else null
            if (popped != null) markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = "E2EE_BUNDLE_FETCHED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore,
                    detail = "target=$targetUserId,otpk=${popped != null}"
                )
            )
            TelefamE2eePreKeyBundleDto(
                userId = bundle.userId,
                registrationId = bundle.registrationId,
                deviceId = bundle.deviceId,
                identityKeyB64 = bundle.identityKeyB64,
                signedPreKeyId = bundle.signedPreKeyId,
                signedPreKeyB64 = bundle.signedPreKeyB64,
                signedPreKeySignatureB64 = bundle.signedPreKeySignatureB64,
                kyberPreKeyId = bundle.kyberPreKeyId,
                kyberPreKeyB64 = bundle.kyberPreKeyB64,
                kyberPreKeySignatureB64 = bundle.kyberPreKeySignatureB64,
                oneTimePreKeyId = popped?.keyId,
                oneTimePreKeyB64 = popped?.publicKeyB64
            )
        }
    }

    fun saveE2eeBackup(
        userId: String,
        payload: TelefamSaveE2eeBackupPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamE2eeBackupDto? {
        if (!profilesByUserId.containsKey(userId)) return null
        if (payload.wrappedPayloadB64.isBlank() || payload.nonceB64.isBlank() ||
            payload.tagB64.isBlank() || payload.saltB64.isBlank()
        ) {
            return null
        }
        val now = clockMs()
        return e2eeLock.withLock {
            val nextVersion = (e2eeBackupsMap[userId]?.keyVersion ?: 0L) + 1L
            val stored = StoredE2eeBackup(
                userId = userId,
                wrappedPayloadB64 = payload.wrappedPayloadB64,
                nonceB64 = payload.nonceB64,
                tagB64 = payload.tagB64,
                saltB64 = payload.saltB64,
                kdfIterations = payload.kdfIterations.coerceIn(1000, 100_000),
                keyVersion = nextVersion,
                updatedAtMs = now
            )
            e2eeBackupsMap[userId] = stored
            markPersistentStateDirty()
            auditSink.record(
                TelefamAuditRecord(
                    userId = userId,
                    action = "E2EE_BACKUP_SAVED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            TelefamE2eeBackupDto(
                exists = true,
                wrappedPayloadB64 = stored.wrappedPayloadB64,
                nonceB64 = stored.nonceB64,
                tagB64 = stored.tagB64,
                saltB64 = stored.saltB64,
                kdfIterations = stored.kdfIterations,
                keyVersion = stored.keyVersion,
                updatedAtEpochMs = stored.updatedAtMs
            )
        }
    }

    fun restoreE2eeBackup(
        userId: String,
        fp: TelefamFingerprintAssessment
    ): TelefamE2eeBackupDto {
        val stored = e2eeBackupsMap[userId] ?: return TelefamE2eeBackupDto(exists = false)
        auditSink.record(
            TelefamAuditRecord(
                userId = userId,
                action = "E2EE_BACKUP_RESTORED",
                outcome = "SUCCESS",
                deviceFpHash = fp.deviceFpHash,
                ipFpHash = fp.ipHash,
                riskScore = fp.riskScore
            )
        )
        return TelefamE2eeBackupDto(
            exists = true,
            wrappedPayloadB64 = stored.wrappedPayloadB64,
            nonceB64 = stored.nonceB64,
            tagB64 = stored.tagB64,
            saltB64 = stored.saltB64,
            kdfIterations = stored.kdfIterations,
            keyVersion = stored.keyVersion,
            updatedAtEpochMs = stored.updatedAtMs
        )
    }

    sealed class SendChatResult {
        data class Success(val message: TelefamChatMessageWireDto, val recipientMuted: Boolean) : SendChatResult()
        data class Rejected(val code: String) : SendChatResult()
    }

    fun sendEncryptedChatMessage(
        senderUserId: String,
        payload: TelefamSendChatMessagePayload,
        fp: TelefamFingerprintAssessment
    ): SendChatResult {
        val recipientId = payload.recipientUserId.trim()
        if (recipientId.isBlank() || senderUserId == recipientId) {
            return SendChatResult.Rejected("INVALID_TARGET")
        }
        if (!profilesByUserId.containsKey(recipientId) || !profilesByUserId.containsKey(senderUserId)) {
            return SendChatResult.Rejected("USER_NOT_FOUND")
        }
        if (isEitherBlocked(senderUserId, recipientId)) {
            return SendChatResult.Rejected("BLOCKED")
        }
        if (payload.ciphertextB64.isBlank() || payload.ciphertextB64.length > 65536) {
            return SendChatResult.Rejected("INVALID_CIPHERTEXT")
        }
        val recipientPrivacy = getPrivacySettings(recipientId)
        val isFollowingOrFriends = followingMap[recipientId]?.contains(senderUserId) == true ||
            followingMap[senderUserId]?.contains(recipientId) == true
        if (!recipientPrivacy.messageRequest && !isFollowingOrFriends) {
            // If recipient disabled message requests from non-contacts, allow if a conversation already exists
            val existingConv = conversationsMap[canonicalConversationId(senderUserId, recipientId)]
            if (existingConv == null) {
                return SendChatResult.Rejected("MESSAGE_REQUEST_DISABLED")
            }
        }

        val now = clockMs()
        val convId = canonicalConversationId(senderUserId, recipientId)
        val userA = minOf(senderUserId, recipientId)
        val userB = maxOf(senderUserId, recipientId)
        val msgId = payload.clientMessageId.trim().take(96).ifBlank { UUID.randomUUID().toString() }
        val cleanKind = TelefamProfileSanitizer.sanitizeContentKind(payload.contentKind)

        return chatLock.withLock {
            val conv = conversationsMap.computeIfAbsent(convId) {
                StoredConversation(
                    conversationId = convId,
                    userAId = userA,
                    userBId = userB,
                    lastMessageAtMs = now
                )
            }
            val list = messagesByConversation.computeIfAbsent(convId) { mutableListOf() }
            val duplicate = list.firstOrNull { it.messageId == msgId }
            if (duplicate != null) {
                return@withLock SendChatResult.Success(toWireMessage(duplicate), false)
            }

            val ttl = conv.disappearingTtlSeconds
            val expiresAt = if (ttl > 0L) now + ttl * 1000L else null
            val recipientOnline = userPresenceMap[recipientId]?.let { synchronized(it) { it.onlineConnections > 0 } } ?: false

            val stored = StoredChatMessage(
                messageId = msgId,
                conversationId = convId,
                senderId = senderUserId,
                recipientId = recipientId,
                ciphertextType = payload.ciphertextType,
                ciphertextB64 = payload.ciphertextB64,
                senderDeviceId = payload.senderDeviceId.coerceAtLeast(1),
                replyToMessageId = payload.replyToMessageId?.trim()?.take(96)?.ifBlank { null },
                contentKind = cleanKind,
                disappearingTtlSeconds = ttl,
                expiresAtMs = expiresAt,
                deliveredAtMs = if (recipientOnline) now else null,
                readAtMs = null,
                createdAtMs = now
            )
            list.add(stored)
            conv.lastMessageAtMs = now
            markPersistentStateDirty()

            val recipientMuteUntil = if (recipientId == conv.userAId) conv.muteAProtectedUntilMs else conv.muteBProtectedUntilMs
            val recipientMuted = recipientMuteUntil > now

            auditSink.record(
                TelefamAuditRecord(
                    userId = senderUserId,
                    action = "CHAT_MESSAGE_SENT",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore,
                    detail = "kind=$cleanKind"
                )
            )
            SendChatResult.Success(toWireMessage(stored), recipientMuted)
        }
    }

    fun listConversationsForUser(
        viewerUserId: String,
        cursor: String?,
        limit: Int
    ): TelefamListConversationsResponse {
        val now = clockMs()
        val safeLimit = limit.coerceIn(1, 50)
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0

        val summaries = chatLock.withLock {
            purgeExpiredMessagesLocked(now)
            conversationsMap.values
                .filter { it.userAId == viewerUserId || it.userBId == viewerUserId }
                .mapNotNull { conv ->
                    val peerId = if (conv.userAId == viewerUserId) conv.userBId else conv.userAId
                    if (isEitherBlocked(viewerUserId, peerId)) return@mapNotNull null
                    val peerProfileObj = profilesByUserId[peerId] ?: return@mapNotNull null
                    val msgs = messagesByConversation[conv.conversationId].orEmpty()
                    val lastMsg = msgs.lastOrNull()
                    val unread = msgs.count { it.recipientId == viewerUserId && it.readAtMs == null }
                    val mutedUntil = if (viewerUserId == conv.userAId) conv.muteAProtectedUntilMs else conv.muteBProtectedUntilMs
                    val (online, lastSeen) = visiblePresenceForViewer(viewerUserId, peerId)
                    TelefamConversationSummaryDto(
                        conversationId = conv.conversationId,
                        peerProfile = toContactSummary(viewerUserId, peerProfileObj),
                        peerOnline = online,
                        peerLastSeenEpochMs = lastSeen,
                        unreadCount = unread,
                        mutedUntilEpochMs = if (mutedUntil > now) mutedUntil else 0L,
                        disappearingTtlSeconds = conv.disappearingTtlSeconds,
                        lastMessage = lastMsg?.let { toWireMessage(it) },
                        peerJoinedNotice = lastMsg == null,
                        updatedAtEpochMs = maxOf(conv.lastMessageAtMs, peerProfileObj.updatedAtMs)
                    )
                }
                .sortedByDescending { it.updatedAtEpochMs }
        }

        val page = if (offset >= summaries.size) {
            emptyList()
        } else {
            summaries.subList(offset, minOf(offset + safeLimit, summaries.size))
        }
        val nextOffset = offset + page.size
        val hasMore = nextOffset < summaries.size
        return TelefamListConversationsResponse(
            items = page,
            nextCursor = if (hasMore) nextOffset.toString() else null,
            hasMore = hasMore
        )
    }

    fun listMessagesForConversation(
        viewerUserId: String,
        peerUserId: String,
        afterEpochMs: Long,
        limit: Int
    ): TelefamListMessagesResponse? {
        if (peerUserId.isBlank() || viewerUserId == peerUserId) return null
        val peerProfileObj = profilesByUserId[peerUserId] ?: return null
        if (isEitherBlocked(viewerUserId, peerUserId)) return null
        val now = clockMs()
        val convId = canonicalConversationId(viewerUserId, peerUserId)
        val safeLimit = limit.coerceIn(1, 150)

        return chatLock.withLock {
            purgeExpiredMessagesLocked(now)
            val conv = conversationsMap[convId]
            val allMsgs = messagesByConversation[convId].orEmpty()
            // Mark any incoming messages without delivered timestamp as delivered now
            var deliveryChanged = false
            allMsgs.forEach { m ->
                if (m.recipientId == viewerUserId && m.deliveredAtMs == null) {
                    m.deliveredAtMs = now
                    deliveryChanged = true
                }
            }
            if (deliveryChanged) markPersistentStateDirty()
            val filtered = allMsgs.filter { it.createdAtMs > afterEpochMs }.takeLast(safeLimit)
            val mutedUntil = conv?.let {
                if (viewerUserId == it.userAId) it.muteAProtectedUntilMs else it.muteBProtectedUntilMs
            } ?: 0L
            val (online, lastSeen) = visiblePresenceForViewer(viewerUserId, peerUserId)

            TelefamListMessagesResponse(
                conversationId = convId,
                peerProfile = toContactSummary(viewerUserId, peerProfileObj),
                peerOnline = online,
                peerLastSeenEpochMs = lastSeen,
                mutedUntilEpochMs = if (mutedUntil > now) mutedUntil else 0L,
                disappearingTtlSeconds = conv?.disappearingTtlSeconds ?: 0L,
                messages = filtered.map { toWireMessage(it) }
            )
        }
    }

    fun markMessageReceipts(
        viewerUserId: String,
        peerUserId: String,
        messageIds: List<String>,
        receiptTypeRaw: String
    ): TelefamChatReceiptResponse {
        val now = clockMs()
        val convId = canonicalConversationId(viewerUserId, peerUserId)
        val normalizedType = if (receiptTypeRaw.trim().uppercase() == "READ") "READ" else "DELIVERED"
        val viewerPrivacy = getPrivacySettings(viewerUserId)
        val peerPrivacy = getPrivacySettings(peerUserId)
        val allowReadReceipt = viewerPrivacy.readReceipt && peerPrivacy.readReceipt

        var updated = 0
        chatLock.withLock {
            val msgs = messagesByConversation[convId].orEmpty()
            val targetSet = messageIds.toSet()
            msgs.forEach { msg ->
                if (msg.recipientId == viewerUserId && (targetSet.isEmpty() || msg.messageId in targetSet)) {
                    if (msg.deliveredAtMs == null) {
                        msg.deliveredAtMs = now
                        updated += 1
                    }
                    if (normalizedType == "READ" && allowReadReceipt && msg.readAtMs == null) {
                        msg.readAtMs = now
                        updated += 1
                    }
                }
            }
        }
        if (updated > 0) markPersistentStateDirty()
        return TelefamChatReceiptResponse(
            updatedCount = updated,
            receiptType = if (normalizedType == "READ" && allowReadReceipt) "READ" else "DELIVERED",
            timestampEpochMs = now
        )
    }

    fun updateConversationPreferences(
        viewerUserId: String,
        payload: TelefamUpdateChatPrefsPayload,
        fp: TelefamFingerprintAssessment
    ): TelefamChatPrefsResponse? {
        val peerId = payload.peerUserId.trim()
        if (peerId.isBlank() || viewerUserId == peerId || !profilesByUserId.containsKey(peerId)) return null
        if (isEitherBlocked(viewerUserId, peerId)) return null

        val validatedTtl = payload.disappearingTtlSeconds?.let { TelefamProfileSanitizer.sanitizeDisappearingTtl(it) }
        if (payload.disappearingTtlSeconds != null && validatedTtl == null) {
            return null
        }

        val now = clockMs()
        val convId = canonicalConversationId(viewerUserId, peerId)
        val userA = minOf(viewerUserId, peerId)
        val userB = maxOf(viewerUserId, peerId)

        return chatLock.withLock {
            val conv = conversationsMap.computeIfAbsent(convId) {
                StoredConversation(
                    conversationId = convId,
                    userAId = userA,
                    userBId = userB,
                    lastMessageAtMs = now
                )
            }
            payload.muteDurationSeconds?.let { sec ->
                val until = when {
                    sec <= 0L -> 0L
                    sec >= 315_360_000L -> now + 315_360_000_000L
                    else -> now + sec * 1000L
                }
                if (viewerUserId == conv.userAId) {
                    conv.muteAProtectedUntilMs = until
                } else {
                    conv.muteBProtectedUntilMs = until
                }
            }
            validatedTtl?.let { conv.disappearingTtlSeconds = it }
            markPersistentStateDirty()

            val activeMuteUntil = if (viewerUserId == conv.userAId) conv.muteAProtectedUntilMs else conv.muteBProtectedUntilMs
            auditSink.record(
                TelefamAuditRecord(
                    userId = viewerUserId,
                    action = "CHAT_PREFS_UPDATED",
                    outcome = "SUCCESS",
                    deviceFpHash = fp.deviceFpHash,
                    ipFpHash = fp.ipHash,
                    riskScore = fp.riskScore
                )
            )
            TelefamChatPrefsResponse(
                conversationId = convId,
                mutedUntilEpochMs = if (activeMuteUntil > now) activeMuteUntil else 0L,
                disappearingTtlSeconds = conv.disappearingTtlSeconds
            )
        }
    }

    fun listChatMediaHistory(
        viewerUserId: String,
        peerUserId: String,
        filterKindRaw: String
    ): TelefamChatMediaHistoryResponse? {
        if (peerUserId.isBlank() || viewerUserId == peerUserId || !profilesByUserId.containsKey(peerUserId)) return null
        if (isEitherBlocked(viewerUserId, peerUserId)) return null
        val convId = canonicalConversationId(viewerUserId, peerUserId)
        val now = clockMs()
        val normalizedFilter = filterKindRaw.trim().uppercase()

        return chatLock.withLock {
            purgeExpiredMessagesLocked(now)
            val msgs = messagesByConversation[convId].orEmpty()
                .filter { msg ->
                    when (normalizedFilter) {
                        "MEDIA" -> msg.contentKind in setOf("MEDIA", "STICKER", "GIF", "CLIP")
                        "LINKS" -> msg.contentKind == "LINK"
                        "DOCS" -> msg.contentKind == "DOC"
                        else -> msg.contentKind != "TEXT"
                    }
                }
                .map { toWireMessage(it) }
            TelefamChatMediaHistoryResponse(
                conversationId = convId,
                messages = msgs
            )
        }
    }

    private fun purgeExpiredMessagesLocked(now: Long) {
        var removed = false
        messagesByConversation.values.forEach { list ->
            if (list.removeAll { it.expiresAtMs != null && now >= it.expiresAtMs }) removed = true
        }
        if (removed) markPersistentStateDirty()
    }

    private fun toWireMessage(m: StoredChatMessage): TelefamChatMessageWireDto {
        return TelefamChatMessageWireDto(
            messageId = m.messageId,
            conversationId = m.conversationId,
            senderId = m.senderId,
            recipientId = m.recipientId,
            ciphertextType = m.ciphertextType,
            ciphertextB64 = m.ciphertextB64,
            senderDeviceId = m.senderDeviceId,
            replyToMessageId = m.replyToMessageId,
            contentKind = m.contentKind,
            disappearingTtlSeconds = m.disappearingTtlSeconds,
            expiresAtEpochMs = m.expiresAtMs,
            deliveredAtEpochMs = m.deliveredAtMs,
            readAtEpochMs = m.readAtMs,
            createdAtEpochMs = m.createdAtMs
        )
    }
}
