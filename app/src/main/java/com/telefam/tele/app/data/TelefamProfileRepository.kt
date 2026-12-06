package com.telefam.tele.app.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.core.TelefamCountryDetector
import com.telefam.tele.app.core.TelefamFingerprintProvider
import com.telefam.tele.app.data.local.TelefamCachedContactEntity
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
import com.telefam.tele.app.data.local.TelefamPendingSyncEntity
import com.telefam.tele.app.data.local.TelefamProblemTicketEntity
import com.telefam.tele.app.data.local.TelefamProfileDao
import com.telefam.tele.app.data.local.TelefamProfileEntity
import com.telefam.tele.app.data.local.TelefamRoomDatabase
import com.telefam.tele.app.data.local.TelefamUserSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TelefamPendingProfilePayloadDto(
    val displayName: String,
    val username: String,
    val bio: String,
    val gender: String,
    val countryIso: String?,
    val backgroundMediaIds: List<String>?,
    val removeAvatar: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPendingMediaPayloadDto(
    val mediaType: String,
    val slotIndex: Int,
    val localMediaKey: String,
    val clientSha256: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingFollowPayloadDto(
    val targetUserId: String,
    val follow: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPendingNicknamePayloadDto(
    val targetUserId: String,
    val nickname: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingBlockPayloadDto(
    val targetUserId: String,
    val block: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPendingReportPayloadDto(
    val targetUserId: String,
    val reasonCode: String,
    val details: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingPrivacyPayloadDto(
    val whoCanScreenshot: String,
    val onlineIndicators: String,
    val typingIndicators: String,
    val readReceipt: Boolean,
    val forwardMessage: String,
    val copyMessage: String,
    val saveMedia: String,
    val messageRequest: Boolean,
    val allowCalls: String,
    val privateAccount: Boolean = false,
    val activityStatus: Boolean = true,
    val whoCanSeeVideos: String = "ANYONE",
    val whoCanSeeLikes: String = "ANYONE",
    val whoCanComment: String = "ANYONE",
    val whoCanSeeFollowing: String = "ANYONE",
    val whoCanMention: String = "ANYONE"
)

@JsonClass(generateAdapter = true)
data class TelefamPendingAppearancePayloadDto(
    val themeId: String,
    val bubbleColorId: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingNotificationsPayloadDto(
    val pushEnabled: Boolean,
    val messagePreviews: Boolean,
    val emailEnabled: Boolean,
    val smsEnabled: Boolean,
    val activityAlerts: Boolean,
    val soundEnabled: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPendingContentPrefsPayloadDto(
    val suggestedContent: Boolean,
    val preferredLanguage: String,
    val videoQuality: String,
    val autoplayMedia: Boolean,
    val dataSaver: Boolean
)

@JsonClass(generateAdapter = true)
data class TelefamPendingAgreePoliciesPayloadDto(
    val tosVersion: String,
    val privacyVersion: String,
    val guidelinesVersion: String
)

@JsonClass(generateAdapter = true)
data class TelefamPendingSubmitTicketPayloadDto(
    val localTicketId: String,
    val category: String,
    val subject: String,
    val description: String
)

data class TelefamCachedProfileState(
    val profile: TelefamUserProfileDto?,
    val pendingSyncCount: Int = 0
)

interface TelefamProfileStoreApi {
    fun observeProfile(userId: String): Flow<TelefamCachedProfileState>
    fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamContactSummaryDto>>
    fun observeSettingsBundle(userId: String): Flow<TelefamCachedSettingsBundleDto>
    suspend fun seedInitialProfile(session: TelefamAuthSessionResponseDto)
    suspend fun updateProfileOfflineFirst(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?,
        backgroundMediaIds: List<String>?,
        removeAvatar: Boolean = false
    )
    suspend fun stageMediaOfflineFirst(
        userId: String,
        mediaType: String,
        slotIndex: Int,
        processed: TelefamProcessedUploadImage
    )
    suspend fun pullToRefreshProfile(userId: String): TelefamResult<TelefamUserProfileDto>
    suspend fun fetchContactsDirectory(
        viewerUserId: String,
        tab: String,
        targetUserId: String? = null,
        query: String = "",
        cursor: String? = null,
        limit: Int = 20
    ): TelefamResult<TelefamContactsDirectoryResponseDto>
    suspend fun fetchUserProfile(
        viewerUserId: String,
        targetUserId: String
    ): TelefamResult<TelefamContactSummaryDto>
    suspend fun toggleFollowOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        follow: Boolean
    ): TelefamResult<TelefamFollowActionResponseDto>
    suspend fun setNicknameOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        nickname: String
    )
    suspend fun setBlockOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        block: Boolean
    ): TelefamResult<TelefamBlockUserResponseDto>
    suspend fun submitReportOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        reasonCode: String,
        details: String
    ): TelefamResult<Unit>
    suspend fun refreshSettings(userId: String)
    suspend fun updatePrivacyOfflineFirst(userId: String, settings: TelefamPrivacySettingsDto)
    suspend fun updateAppearanceOfflineFirst(userId: String, themeId: String, bubbleColorId: String)
    fun observeProblemTickets(ownerUserId: String): Flow<List<TelefamProblemTicketDto>> = emptyFlow()
    suspend fun updateNotificationsOfflineFirst(userId: String, settings: TelefamNotificationSettingsDto) = Unit
    suspend fun updateContentPreferencesOfflineFirst(userId: String, prefs: TelefamContentPreferencesDto) = Unit
    suspend fun agreePoliciesOfflineFirst(
        userId: String,
        tosVersion: String = "2026.1",
        privacyVersion: String = "2026.1",
        guidelinesVersion: String = "2026.1"
    ) = Unit
    suspend fun submitProblemTicketOfflineFirst(
        userId: String,
        category: String,
        subject: String,
        description: String
    ): TelefamProblemTicketDto? = null
    suspend fun refreshProblemTickets(userId: String) = Unit
    suspend fun fetchBlockedUsers(viewerUserId: String): TelefamResult<List<TelefamContactSummaryDto>> =
        TelefamResult.Success(emptyList())
    suspend fun exportAccountData(userId: String): TelefamResult<TelefamAccountDataExportDto> =
        TelefamResult.Failure(TelefamApiFailure.GenericError("Unsupported"))
    suspend fun syncPendingOperations(): Boolean
    suspend fun loadDecryptedMediaBytes(mediaKey: String): ByteArray?
    suspend fun clearProfileCache(userId: String)
}

class TelefamProfileRepository(
    private val profileDao: TelefamProfileDao,
    private val mediaCache: TelefamEncryptedMediaCache,
    private val sessionStorage: TelefamSessionStorage,
    private val authApi: TelefamAuthApi,
    private val cipherBox: TelefamCipherBox,
    private val deviceFingerprintProvider: suspend () -> String,
    private val isNetworkAvailable: () -> Boolean,
    private val detectedCountryIsoProvider: () -> String,
    private val noInternetMessageProvider: () -> String,
    private val genericErrorMessageProvider: () -> String,
    private val scheduleBackgroundSync: () -> Unit
) : TelefamProfileStoreApi {

    constructor(
        context: Context,
        profileDao: TelefamProfileDao = TelefamRoomDatabase.getInstance(context).profileDao(),
        mediaCache: TelefamEncryptedMediaCache = TelefamEncryptedMediaCache(context),
        sessionStorage: TelefamSessionStorage = TelefamEncryptedSessionStore(context),
        authApi: TelefamAuthApi = TelefamEncryptedApiClient(context),
        fingerprintProvider: TelefamFingerprintProvider = TelefamFingerprintProvider(context),
        cipherBox: TelefamCipherBox = TelefamAndroidKeystoreCipherBox(keyAlias = "telefam_profile_room_key_v1"),
        scheduleBackgroundSync: () -> Unit = { scheduleWorkManagerSync(context) }
    ) : this(
        profileDao = profileDao,
        mediaCache = mediaCache,
        sessionStorage = sessionStorage,
        authApi = authApi,
        cipherBox = cipherBox,
        deviceFingerprintProvider = { fingerprintProvider.getDeviceFingerprintHash() },
        isNetworkAvailable = { TelefamErrorMapper.isNetworkAvailable(context) },
        detectedCountryIsoProvider = { TelefamCountryDetector.detect(context).country.iso2 },
        noInternetMessageProvider = { TelefamErrorMapper.noInternetMessage(context) },
        genericErrorMessageProvider = { TelefamErrorMapper.genericErrorMessage(context) },
        scheduleBackgroundSync = scheduleBackgroundSync
    )

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val profileAdapter = moshi.adapter(TelefamUserProfileDto::class.java)
    private val contactSummaryAdapter = moshi.adapter(TelefamContactSummaryDto::class.java)
    private val pendingProfileAdapter = moshi.adapter(TelefamPendingProfilePayloadDto::class.java)
    private val pendingMediaAdapter = moshi.adapter(TelefamPendingMediaPayloadDto::class.java)
    private val pendingFollowAdapter = moshi.adapter(TelefamPendingFollowPayloadDto::class.java)
    private val pendingNicknameAdapter = moshi.adapter(TelefamPendingNicknamePayloadDto::class.java)
    private val pendingBlockAdapter = moshi.adapter(TelefamPendingBlockPayloadDto::class.java)
    private val pendingReportAdapter = moshi.adapter(TelefamPendingReportPayloadDto::class.java)
    private val settingsBundleAdapter = moshi.adapter(TelefamCachedSettingsBundleDto::class.java)
    private val pendingPrivacyAdapter = moshi.adapter(TelefamPendingPrivacyPayloadDto::class.java)
    private val pendingAppearanceAdapter = moshi.adapter(TelefamPendingAppearancePayloadDto::class.java)
    private val pendingNotificationsAdapter = moshi.adapter(TelefamPendingNotificationsPayloadDto::class.java)
    private val pendingContentPrefsAdapter = moshi.adapter(TelefamPendingContentPrefsPayloadDto::class.java)
    private val pendingAgreePoliciesAdapter = moshi.adapter(TelefamPendingAgreePoliciesPayloadDto::class.java)
    private val pendingSubmitTicketAdapter = moshi.adapter(TelefamPendingSubmitTicketPayloadDto::class.java)
    private val problemTicketAdapter = moshi.adapter(TelefamProblemTicketDto::class.java)

    override fun observeProfile(userId: String): Flow<TelefamCachedProfileState> {
        return combine(
            profileDao.observeProfile(userId),
            profileDao.observePendingCount(userId)
        ) { entity, pendingCount ->
            val decrypted = entity?.let { decryptProfileEntity(it) }
            TelefamCachedProfileState(
                profile = decrypted,
                pendingSyncCount = pendingCount
            )
        }
    }

    override fun observeCachedContacts(viewerUserId: String): Flow<List<TelefamContactSummaryDto>> {
        return profileDao.observeCachedContacts(viewerUserId).map { entities ->
            entities.mapNotNull { decryptContactEntity(it) }
                .filter { !it.relation.isBlockedByViewer }
        }
    }

    override fun observeSettingsBundle(userId: String): Flow<TelefamCachedSettingsBundleDto> {
        return profileDao.observeSettings(userId).map { entity ->
            entity?.let { decryptSettingsEntity(it) } ?: TelefamCachedSettingsBundleDto()
        }
    }

    override fun observeProblemTickets(ownerUserId: String): Flow<List<TelefamProblemTicketDto>> {
        return profileDao.observeTickets(ownerUserId).map { entities ->
            entities.mapNotNull { decryptTicketEntity(it) }
                .sortedByDescending { it.createdAtEpochMs }
        }
    }

    override suspend fun seedInitialProfile(session: TelefamAuthSessionResponseDto) {
        val existing = profileDao.getProfileOnce(session.userId)?.let { decryptProfileEntity(it) }
        val serverProfile = session.profile ?: TelefamUserProfileDto(
            userId = session.userId,
            displayName = "Telefam User",
            username = "tele" + session.userId.take(4).lowercase(),
            phoneVerified = session.authMethod == "PHONE_OTP",
            countryTrustLevel = if (session.authMethod == "PHONE_OTP") "VERIFIED_PHONE" else "UNVERIFIED"
        )
        val detectedIso = if (!serverProfile.phoneVerified && serverProfile.countryIso.isNullOrBlank()) {
            detectedCountryIsoProvider()
        } else {
            serverProfile.countryIso
        }
        val enriched = serverProfile.copy(
            countryIso = detectedIso,
            countryTrustLevel = if (serverProfile.phoneVerified && detectedIso == serverProfile.verifiedPhoneCountryIso) {
                "VERIFIED_PHONE"
            } else {
                "UNVERIFIED"
            }
        )
        val pending = profileDao.getPendingOps(session.userId)
        if (existing == null || (pending.isEmpty() && enriched.profileVersion >= existing.profileVersion)) {
            saveEncryptedProfileEntity(enriched, syncStatus = if (pending.isEmpty()) "SYNCED" else "PENDING_SYNC")
            sessionStorage.updateSavedAccountProfile(session.userId, enriched)
        }
    }

    override suspend fun updateProfileOfflineFirst(
        userId: String,
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?,
        backgroundMediaIds: List<String>?,
        removeAvatar: Boolean
    ) {
        val cleanName = TelefamClientProfileSanitizer.sanitizeDisplayName(displayName)
        val cleanUsername = TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
        val cleanBio = TelefamClientProfileSanitizer.sanitizeBio(bio)
        val cleanGender = TelefamGenderOption.fromWire(gender).wireValue
        val cleanCountry = TelefamClientProfileSanitizer.sanitizeCountryIso(countryIso)

        val current = profileDao.getProfileOnce(userId)?.let { decryptProfileEntity(it) }
            ?: TelefamUserProfileDto(
                userId = userId,
                displayName = cleanName,
                username = cleanUsername.ifBlank { "telefam" }
            )

        val nextCountry = cleanCountry ?: current.countryIso
        val nextTrust = if (current.phoneVerified && nextCountry == current.verifiedPhoneCountryIso) {
            "VERIFIED_PHONE"
        } else {
            "UNVERIFIED"
        }
        val nextBackgrounds = backgroundMediaIds?.take(5) ?: current.backgroundMediaIds
        val removedBgs = current.backgroundMediaIds.filter { it !in nextBackgrounds }
        removedBgs.forEach { mediaCache.delete(it) }
        if (removeAvatar && current.avatarMediaId != null) {
            mediaCache.delete(current.avatarMediaId)
        }

        val updatedLocal = current.copy(
            displayName = cleanName,
            username = cleanUsername.ifBlank { current.username },
            bio = cleanBio,
            gender = cleanGender,
            countryIso = nextCountry,
            countryTrustLevel = nextTrust,
            avatarMediaId = if (removeAvatar) null else current.avatarMediaId,
            backgroundMediaIds = nextBackgrounds,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedProfileEntity(updatedLocal, syncStatus = "PENDING_SYNC")

        val opPayload = TelefamPendingProfilePayloadDto(
            displayName = updatedLocal.displayName,
            username = updatedLocal.username,
            bio = updatedLocal.bio,
            gender = updatedLocal.gender,
            countryIso = updatedLocal.countryIso,
            backgroundMediaIds = backgroundMediaIds?.take(5),
            removeAvatar = removeAvatar
        )
        val encPayload = cipherBox.encrypt(pendingProfileAdapter.toJson(opPayload).toByteArray(Charsets.UTF_8))
        profileDao.upsertPendingOp(
            TelefamPendingSyncEntity(
                opId = "prof_${UUID.randomUUID()}",
                userId = userId,
                opType = OP_UPDATE_PROFILE,
                encryptedPayloadJson = encPayload,
                createdAtMs = System.currentTimeMillis()
            )
        )

        scheduleBackgroundSync()
        if (isNetworkAvailable()) {
            syncPendingOperations()
        }
    }

    override suspend fun stageMediaOfflineFirst(
        userId: String,
        mediaType: String,
        slotIndex: Int,
        processed: TelefamProcessedUploadImage
    ) {
        val cleanType = if (mediaType.equals("AVATAR", ignoreCase = true)) "AVATAR" else "BACKGROUND"
        val cleanSlot = if (cleanType == "AVATAR") 0 else slotIndex.coerceIn(0, 4)
        val localKey = "local_${if (cleanType == "AVATAR") "av" else "bg"}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        mediaCache.writeEncrypted(localKey, processed.jpegBytes)

        val current = profileDao.getProfileOnce(userId)?.let { decryptProfileEntity(it) }
            ?: TelefamUserProfileDto(
                userId = userId,
                displayName = "Telefam User",
                username = "tele" + userId.take(4).lowercase()
            )

        val updatedLocal = if (cleanType == "AVATAR") {
            current.avatarMediaId?.takeIf { it.startsWith("local_") }?.let { mediaCache.delete(it) }
            current.copy(
                avatarMediaId = localKey,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            val bgs = current.backgroundMediaIds.toMutableList()
            if (cleanSlot < bgs.size) {
                val old = bgs[cleanSlot]
                if (old.startsWith("local_")) mediaCache.delete(old)
                bgs[cleanSlot] = localKey
            } else if (bgs.size < 5) {
                bgs.add(localKey)
            } else {
                val old = bgs[4]
                if (old.startsWith("local_")) mediaCache.delete(old)
                bgs[4] = localKey
            }
            current.copy(
                backgroundMediaIds = bgs.take(5),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }

        saveEncryptedProfileEntity(updatedLocal, syncStatus = "PENDING_SYNC")

        val opPayload = TelefamPendingMediaPayloadDto(
            mediaType = cleanType,
            slotIndex = cleanSlot,
            localMediaKey = localKey,
            clientSha256 = processed.sha256Hex
        )
        val encPayload = cipherBox.encrypt(pendingMediaAdapter.toJson(opPayload).toByteArray(Charsets.UTF_8))
        profileDao.upsertPendingOp(
            TelefamPendingSyncEntity(
                opId = "media_${UUID.randomUUID()}",
                userId = userId,
                opType = OP_UPLOAD_MEDIA,
                encryptedPayloadJson = encPayload,
                createdAtMs = System.currentTimeMillis()
            )
        )

        scheduleBackgroundSync()
        if (isNetworkAvailable()) {
            syncPendingOperations()
        }
    }

    override suspend fun pullToRefreshProfile(userId: String): TelefamResult<TelefamUserProfileDto> {
        if (!isNetworkAvailable()) {
            return TelefamResult.Failure(
                TelefamApiFailure.NoInternet(noInternetMessageProvider())
            )
        }

        syncPendingOperations()

        var activeSession = ensureValidAccessToken()
            ?: return TelefamResult.Failure(
                TelefamApiFailure.Unauthorized(genericErrorMessageProvider())
            )
        val fpHash = deviceFingerprintProvider()
        var result = authApi.fetchProfile(activeSession.sessionToken, fpHash)
        if (result is TelefamResult.Failure && result.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(activeSession.sessionToken)
            if (refreshed != null) {
                activeSession = refreshed
                result = authApi.fetchProfile(activeSession.sessionToken, fpHash)
            }
        }
        return when (result) {
            is TelefamResult.Success -> {
                val remote = result.data
                val pending = profileDao.getPendingOps(userId)
                if (pending.isEmpty()) {
                    saveEncryptedProfileEntity(remote, syncStatus = "SYNCED")
                    sessionStorage.updateSavedAccountProfile(userId, remote)
                    prefetchRemoteMediaIfMissing(activeSession.sessionToken, fpHash, remote)
                }
                TelefamResult.Success(remote)
            }
            is TelefamResult.Failure -> result
        }
    }

    override suspend fun fetchContactsDirectory(
        viewerUserId: String,
        tab: String,
        targetUserId: String?,
        query: String,
        cursor: String?,
        limit: Int
    ): TelefamResult<TelefamContactsDirectoryResponseDto> {
        val cleanTab = tab.trim().uppercase()
        if (!isNetworkAvailable()) {
            val offlineItems = queryOfflineCachedContacts(viewerUserId, cleanTab, targetUserId, query)
            return TelefamResult.Success(
                TelefamContactsDirectoryResponseDto(
                    items = offlineItems,
                    nextCursor = null,
                    hasMore = false,
                    totalCount = offlineItems.size
                )
            )
        }

        var activeSession = ensureValidAccessToken()
            ?: return TelefamResult.Failure(TelefamApiFailure.Unauthorized(genericErrorMessageProvider()))
        val fpHash = deviceFingerprintProvider()
        val req = TelefamContactsDirectoryRequestDto(
            sessionToken = activeSession.sessionToken,
            deviceFingerprintHash = fpHash,
            tab = cleanTab,
            targetUserId = targetUserId,
            query = query.trim(),
            cursor = cursor,
            limit = limit
        )

        var res = authApi.listContactsDirectory(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession()
            if (refreshed != null) {
                activeSession = refreshed
                res = authApi.listContactsDirectory(req.copy(sessionToken = activeSession.sessionToken))
            }
        }

        return when (res) {
            is TelefamResult.Success -> {
                val directory = res.data
                val baseOrder = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                cacheContacts(viewerUserId, directory.items, baseOrder)
                TelefamResult.Success(directory)
            }
            is TelefamResult.Failure -> {
                if (res.error is TelefamApiFailure.NoInternet) {
                    val offlineItems = queryOfflineCachedContacts(viewerUserId, cleanTab, targetUserId, query)
                    TelefamResult.Success(
                        TelefamContactsDirectoryResponseDto(
                            items = offlineItems,
                            nextCursor = null,
                            hasMore = false,
                            totalCount = offlineItems.size
                        )
                    )
                } else {
                    res
                }
            }
        }
    }

    override suspend fun fetchUserProfile(
        viewerUserId: String,
        targetUserId: String
    ): TelefamResult<TelefamContactSummaryDto> {
        val cached = profileDao.getCachedContact(viewerUserId, targetUserId)?.let { decryptContactEntity(it) }
        if (!isNetworkAvailable()) {
            return if (cached != null) {
                TelefamResult.Success(cached)
            } else {
                TelefamResult.Failure(TelefamApiFailure.NoInternet(noInternetMessageProvider()))
            }
        }

        val activeSession = ensureValidAccessToken()
            ?: return if (cached != null) {
                TelefamResult.Success(cached)
            } else {
                TelefamResult.Failure(TelefamApiFailure.Unauthorized(genericErrorMessageProvider()))
            }
        val fpHash = deviceFingerprintProvider()
        val req = TelefamViewUserProfileRequestDto(
            sessionToken = activeSession.sessionToken,
            deviceFingerprintHash = fpHash,
            targetUserId = targetUserId
        )
        var res = authApi.fetchContactProfile(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession()
            if (refreshed != null) {
                res = authApi.fetchContactProfile(req.copy(sessionToken = refreshed.sessionToken))
            }
        }
        return when (res) {
            is TelefamResult.Success -> {
                cacheContact(viewerUserId, res.data, displayOrder = 0)
                TelefamResult.Success(res.data)
            }
            is TelefamResult.Failure -> {
                if (res.error is TelefamApiFailure.NoInternet && cached != null) {
                    TelefamResult.Success(cached)
                } else {
                    res
                }
            }
        }
    }

    override suspend fun toggleFollowOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        follow: Boolean
    ): TelefamResult<TelefamFollowActionResponseDto> {
        val existingTarget = profileDao.getCachedContact(viewerUserId, targetUserId)?.let { decryptContactEntity(it) }
        val existingOwner = profileDao.getProfileOnce(viewerUserId)?.let { decryptProfileEntity(it) }
            ?: TelefamUserProfileDto(
                userId = viewerUserId,
                displayName = "Telefam User",
                username = "telefam"
            )

        fun buildOptimisticPair(): Pair<TelefamContactSummaryDto, TelefamUserProfileDto> {
            val prevFollowing = existingTarget?.relation?.followingByViewer == true
            val delta = when {
                follow && !prevFollowing -> 1
                !follow && prevFollowing -> -1
                else -> 0
            }
            val updatedTarget = (existingTarget ?: TelefamContactSummaryDto(
                userId = targetUserId,
                displayName = "Telefam User",
                username = "telefam"
            )).let { cur ->
                val followedByTarget = cur.relation.followedByTarget
                cur.copy(
                    followersCount = (cur.followersCount + delta).coerceAtLeast(0),
                    relation = cur.relation.copy(
                        followingByViewer = follow,
                        isFriends = follow && followedByTarget
                    )
                )
            }
            val updatedOwner = existingOwner.copy(
                followingCount = (existingOwner.followingCount + delta).coerceAtLeast(0),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            return updatedTarget to updatedOwner
        }

        if (!isNetworkAvailable()) {
            val (optTarget, optOwner) = buildOptimisticPair()
            cacheContact(viewerUserId, optTarget, displayOrder = 0)
            saveEncryptedProfileEntity(optOwner, syncStatus = "PENDING_SYNC")
            enqueuePendingSocialOp(
                userId = viewerUserId,
                opPrefix = "fol",
                opType = OP_FOLLOW_USER,
                json = pendingFollowAdapter.toJson(TelefamPendingFollowPayloadDto(targetUserId, follow))
            )
            return TelefamResult.Success(TelefamFollowActionResponseDto(optTarget, optOwner))
        }

        val activeSession = ensureValidAccessToken()
            ?: return TelefamResult.Failure(TelefamApiFailure.Unauthorized(genericErrorMessageProvider()))
        val fpHash = deviceFingerprintProvider()
        val req = TelefamFollowActionRequestDto(
            sessionToken = activeSession.sessionToken,
            deviceFingerprintHash = fpHash,
            targetUserId = targetUserId,
            follow = follow
        )
        var res = authApi.mutateFollow(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession()
            if (refreshed != null) {
                res = authApi.mutateFollow(req.copy(sessionToken = refreshed.sessionToken))
            }
        }

        return when (res) {
            is TelefamResult.Success -> {
                cacheContact(viewerUserId, res.data.targetProfile, displayOrder = 0)
                mergeServerProfileReplacingPending(viewerUserId, res.data.ownerProfile)
                TelefamResult.Success(res.data)
            }
            is TelefamResult.Failure -> {
                if (res.error is TelefamApiFailure.NoInternet) {
                    val (optTarget, optOwner) = buildOptimisticPair()
                    cacheContact(viewerUserId, optTarget, displayOrder = 0)
                    saveEncryptedProfileEntity(optOwner, syncStatus = "PENDING_SYNC")
                    enqueuePendingSocialOp(
                        userId = viewerUserId,
                        opPrefix = "fol",
                        opType = OP_FOLLOW_USER,
                        json = pendingFollowAdapter.toJson(TelefamPendingFollowPayloadDto(targetUserId, follow))
                    )
                    TelefamResult.Success(TelefamFollowActionResponseDto(optTarget, optOwner))
                } else {
                    res
                }
            }
        }
    }

    override suspend fun setNicknameOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        nickname: String
    ) {
        val cleanNickname = TelefamClientProfileSanitizer.sanitizeNickname(nickname)
        val existing = profileDao.getCachedContact(viewerUserId, targetUserId)?.let { decryptContactEntity(it) }
        if (existing != null) {
            val updated = existing.copy(
                relation = existing.relation.copy(nickname = cleanNickname.takeIf { it.isNotBlank() }),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            cacheContact(viewerUserId, updated, displayOrder = 0)
        }

        enqueuePendingSocialOp(
            userId = viewerUserId,
            opPrefix = "nick",
            opType = OP_SET_NICKNAME,
            json = pendingNicknameAdapter.toJson(TelefamPendingNicknamePayloadDto(targetUserId, cleanNickname))
        )
        if (isNetworkAvailable()) {
            syncPendingOperations()
        }
    }

    override suspend fun setBlockOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        block: Boolean
    ): TelefamResult<TelefamBlockUserResponseDto> {
        val existingTarget = profileDao.getCachedContact(viewerUserId, targetUserId)?.let { decryptContactEntity(it) }
            ?: TelefamContactSummaryDto(
                userId = targetUserId,
                displayName = "Telefam User",
                username = "telefam"
            )
        val existingOwner = profileDao.getProfileOnce(viewerUserId)?.let { decryptProfileEntity(it) }
            ?: TelefamUserProfileDto(
                userId = viewerUserId,
                displayName = "Telefam User",
                username = "telefam"
            )

        val wasFollowing = existingTarget.relation.followingByViewer
        val wasFollower = existingTarget.relation.followedByTarget
        val optimisticTarget = existingTarget.copy(
            followersCount = if (block && wasFollowing) (existingTarget.followersCount - 1).coerceAtLeast(0) else existingTarget.followersCount,
            followingCount = if (block && wasFollower) (existingTarget.followingCount - 1).coerceAtLeast(0) else existingTarget.followingCount,
            relation = existingTarget.relation.copy(
                followingByViewer = if (block) false else existingTarget.relation.followingByViewer,
                followedByTarget = if (block) false else existingTarget.relation.followedByTarget,
                isFriends = if (block) false else existingTarget.relation.isFriends,
                isBlockedByViewer = block
            ),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        val optimisticOwner = existingOwner.copy(
            followingCount = if (block && wasFollowing) (existingOwner.followingCount - 1).coerceAtLeast(0) else existingOwner.followingCount,
            followersCount = if (block && wasFollower) (existingOwner.followersCount - 1).coerceAtLeast(0) else existingOwner.followersCount,
            updatedAtEpochMs = System.currentTimeMillis()
        )

        cacheContact(viewerUserId, optimisticTarget, displayOrder = 0)
        saveEncryptedProfileEntity(optimisticOwner, syncStatus = "PENDING_SYNC")

        enqueuePendingSocialOp(
            userId = viewerUserId,
            opPrefix = "blk",
            opType = OP_BLOCK_USER,
            json = pendingBlockAdapter.toJson(TelefamPendingBlockPayloadDto(targetUserId, block))
        )
        if (isNetworkAvailable()) {
            syncPendingOperations()
        }
        return TelefamResult.Success(TelefamBlockUserResponseDto(optimisticTarget, optimisticOwner))
    }

    override suspend fun submitReportOfflineFirst(
        viewerUserId: String,
        targetUserId: String,
        reasonCode: String,
        details: String
    ): TelefamResult<Unit> {
        val cleanReason = TelefamClientProfileSanitizer.sanitizeReportReason(reasonCode)
        val cleanDetails = TelefamClientProfileSanitizer.sanitizeReportDetails(details)

        enqueuePendingSocialOp(
            userId = viewerUserId,
            opPrefix = "rpt",
            opType = OP_REPORT_USER,
            json = pendingReportAdapter.toJson(TelefamPendingReportPayloadDto(targetUserId, cleanReason, cleanDetails))
        )
        if (isNetworkAvailable()) {
            syncPendingOperations()
        }
        return TelefamResult.Success(Unit)
    }

    override suspend fun refreshSettings(userId: String) {
        if (!isNetworkAvailable()) return
        var session = ensureValidAccessToken() ?: return
        val fpHash = deviceFingerprintProvider()
        var req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)

        val pending = profileDao.getPendingOps(userId)
        val hasPendingPrivacy = pending.any { it.opType == OP_UPDATE_PRIVACY }
        val hasPendingAppearance = pending.any { it.opType == OP_UPDATE_APPEARANCE }
        val hasPendingNotifications = pending.any { it.opType == OP_UPDATE_NOTIFICATIONS }
        val hasPendingContentPrefs = pending.any { it.opType == OP_UPDATE_CONTENT_PREFS }
        val hasPendingPolicyAgree = pending.any { it.opType == OP_AGREE_POLICIES }

        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()

        suspend fun <T> fetchWithRefresh(call: suspend (TelefamGetSettingsRequestDto) -> TelefamResult<T>): T? {
            var res = call(req)
            if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
                val refreshed = forceRefreshSession(session.sessionToken)
                if (refreshed != null) {
                    session = refreshed
                    req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
                    res = call(req)
                }
            }
            return (res as? TelefamResult.Success)?.data
        }

        val fetchedPrivacy = if (!hasPendingPrivacy) fetchWithRefresh { authApi.fetchPrivacySettings(it) } else null
        val fetchedAppearance = if (!hasPendingAppearance) fetchWithRefresh { authApi.fetchAppearanceSettings(it) } else null
        val fetchedNotifications = if (!hasPendingNotifications) fetchWithRefresh { authApi.fetchNotificationSettings(it) } else null
        val fetchedContentPrefs = if (!hasPendingContentPrefs) fetchWithRefresh { authApi.fetchContentPreferences(it) } else null
        val fetchedPolicyStatus = if (!hasPendingPolicyAgree) fetchWithRefresh { authApi.fetchPolicyStatus(it) } else null

        if (fetchedPrivacy != null ||
            fetchedAppearance != null ||
            fetchedNotifications != null ||
            fetchedContentPrefs != null ||
            fetchedPolicyStatus != null
        ) {
            val next = currentBundle.copy(
                privacy = fetchedPrivacy ?: currentBundle.privacy,
                appearance = fetchedAppearance ?: currentBundle.appearance,
                notifications = fetchedNotifications ?: currentBundle.notifications,
                contentPreferences = fetchedContentPrefs ?: currentBundle.contentPreferences,
                policyStatus = fetchedPolicyStatus ?: currentBundle.policyStatus
            )
            saveEncryptedSettingsBundle(userId, next)
        }
    }

    override suspend fun updatePrivacyOfflineFirst(userId: String, settings: TelefamPrivacySettingsDto) {
        val sanitized = TelefamClientProfileSanitizer.sanitizePrivacySettings(settings)
        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()
        val nextPrivacy = sanitized.copy(
            settingsVersion = currentBundle.privacy.settingsVersion + 1L,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedSettingsBundle(userId, currentBundle.copy(privacy = nextPrivacy))

        profileDao.getPendingOps(userId)
            .filter { it.opType == OP_UPDATE_PRIVACY }
            .forEach { profileDao.deletePendingOp(it.opId) }

        val payload = TelefamPendingPrivacyPayloadDto(
            whoCanScreenshot = nextPrivacy.whoCanScreenshot,
            onlineIndicators = nextPrivacy.onlineIndicators,
            typingIndicators = nextPrivacy.typingIndicators,
            readReceipt = nextPrivacy.readReceipt,
            forwardMessage = nextPrivacy.forwardMessage,
            copyMessage = nextPrivacy.copyMessage,
            saveMedia = nextPrivacy.saveMedia,
            messageRequest = nextPrivacy.messageRequest,
            allowCalls = nextPrivacy.allowCalls,
            privateAccount = nextPrivacy.privateAccount,
            activityStatus = nextPrivacy.activityStatus,
            whoCanSeeVideos = nextPrivacy.whoCanSeeVideos,
            whoCanSeeLikes = nextPrivacy.whoCanSeeLikes,
            whoCanComment = nextPrivacy.whoCanComment,
            whoCanSeeFollowing = nextPrivacy.whoCanSeeFollowing,
            whoCanMention = nextPrivacy.whoCanMention
        )
        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "priv",
            opType = OP_UPDATE_PRIVACY,
            json = pendingPrivacyAdapter.toJson(payload)
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
    }

    override suspend fun updateAppearanceOfflineFirst(userId: String, themeId: String, bubbleColorId: String) {
        val cleanTheme = TelefamClientProfileSanitizer.sanitizeThemeId(themeId)
        val cleanBubble = TelefamClientProfileSanitizer.sanitizeBubbleColorId(bubbleColorId)
        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()
        val nextAppearance = TelefamAppearanceSettingsDto(
            themeId = cleanTheme,
            bubbleColorId = cleanBubble,
            appearanceVersion = currentBundle.appearance.appearanceVersion + 1L,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedSettingsBundle(userId, currentBundle.copy(appearance = nextAppearance))

        profileDao.getPendingOps(userId)
            .filter { it.opType == OP_UPDATE_APPEARANCE }
            .forEach { profileDao.deletePendingOp(it.opId) }

        val payload = TelefamPendingAppearancePayloadDto(
            themeId = cleanTheme,
            bubbleColorId = cleanBubble
        )
        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "appear",
            opType = OP_UPDATE_APPEARANCE,
            json = pendingAppearanceAdapter.toJson(payload)
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
    }

    override suspend fun updateNotificationsOfflineFirst(userId: String, settings: TelefamNotificationSettingsDto) {
        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()
        val nextNotif = settings.copy(
            settingsVersion = currentBundle.notifications.settingsVersion + 1L,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedSettingsBundle(userId, currentBundle.copy(notifications = nextNotif))

        profileDao.getPendingOps(userId)
            .filter { it.opType == OP_UPDATE_NOTIFICATIONS }
            .forEach { profileDao.deletePendingOp(it.opId) }

        val payload = TelefamPendingNotificationsPayloadDto(
            pushEnabled = nextNotif.pushEnabled,
            messagePreviews = nextNotif.messagePreviews,
            emailEnabled = nextNotif.emailEnabled,
            smsEnabled = nextNotif.smsEnabled,
            activityAlerts = nextNotif.activityAlerts,
            soundEnabled = nextNotif.soundEnabled
        )
        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "notif",
            opType = OP_UPDATE_NOTIFICATIONS,
            json = pendingNotificationsAdapter.toJson(payload)
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
    }

    override suspend fun updateContentPreferencesOfflineFirst(userId: String, prefs: TelefamContentPreferencesDto) {
        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()
        val cleanLang = TelefamClientProfileSanitizer.sanitizePreferredLanguage(prefs.preferredLanguage)
        val cleanQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(prefs.videoQuality)
        val nextPrefs = prefs.copy(
            preferredLanguage = cleanLang,
            videoQuality = cleanQuality,
            prefsVersion = currentBundle.contentPreferences.prefsVersion + 1L,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedSettingsBundle(userId, currentBundle.copy(contentPreferences = nextPrefs))

        profileDao.getPendingOps(userId)
            .filter { it.opType == OP_UPDATE_CONTENT_PREFS }
            .forEach { profileDao.deletePendingOp(it.opId) }

        val payload = TelefamPendingContentPrefsPayloadDto(
            suggestedContent = nextPrefs.suggestedContent,
            preferredLanguage = cleanLang,
            videoQuality = cleanQuality,
            autoplayMedia = nextPrefs.autoplayMedia,
            dataSaver = nextPrefs.dataSaver
        )
        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "cprefs",
            opType = OP_UPDATE_CONTENT_PREFS,
            json = pendingContentPrefsAdapter.toJson(payload)
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
    }

    override suspend fun agreePoliciesOfflineFirst(
        userId: String,
        tosVersion: String,
        privacyVersion: String,
        guidelinesVersion: String
    ) {
        val cleanTos = tosVersion.trim().ifBlank { "2026.1" }.take(32)
        val cleanPriv = privacyVersion.trim().ifBlank { "2026.1" }.take(32)
        val cleanGuide = guidelinesVersion.trim().ifBlank { "2026.1" }.take(32)
        val currentBundle = profileDao.getSettingsOnce(userId)?.let { decryptSettingsEntity(it) }
            ?: TelefamCachedSettingsBundleDto()
        val nextPolicy = currentBundle.policyStatus.copy(
            tosVersion = cleanTos,
            privacyVersion = cleanPriv,
            guidelinesVersion = cleanGuide,
            agreed = true,
            agreedAtEpochMs = System.currentTimeMillis()
        )
        saveEncryptedSettingsBundle(userId, currentBundle.copy(policyStatus = nextPolicy))

        profileDao.getPendingOps(userId)
            .filter { it.opType == OP_AGREE_POLICIES }
            .forEach { profileDao.deletePendingOp(it.opId) }

        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "pol",
            opType = OP_AGREE_POLICIES,
            json = pendingAgreePoliciesAdapter.toJson(
                TelefamPendingAgreePoliciesPayloadDto(cleanTos, cleanPriv, cleanGuide)
            )
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
    }

    override suspend fun submitProblemTicketOfflineFirst(
        userId: String,
        category: String,
        subject: String,
        description: String
    ): TelefamProblemTicketDto? {
        val cleanCat = TelefamClientProfileSanitizer.sanitizeTicketCategory(category)
        val cleanSubj = TelefamClientProfileSanitizer.sanitizeTicketSubject(subject)
        val cleanDesc = TelefamClientProfileSanitizer.sanitizeTicketDescription(description)
        if (cleanSubj.isBlank() || cleanDesc.isBlank()) return null

        val now = System.currentTimeMillis()
        val localId = "tkt_local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val localTicket = TelefamProblemTicketDto(
            ticketId = localId,
            category = cleanCat,
            subject = cleanSubj,
            description = cleanDesc,
            status = "PENDING_SYNC",
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        saveEncryptedTicketEntity(userId, localTicket)

        val payload = TelefamPendingSubmitTicketPayloadDto(
            localTicketId = localId,
            category = cleanCat,
            subject = cleanSubj,
            description = cleanDesc
        )
        enqueuePendingSocialOp(
            userId = userId,
            opPrefix = "tkt",
            opType = OP_SUBMIT_TICKET,
            json = pendingSubmitTicketAdapter.toJson(payload)
        )
        if (isNetworkAvailable()) {
            runCatching { syncPendingOperations() }
        }
        return localTicket
    }

    override suspend fun refreshProblemTickets(userId: String) {
        if (!isNetworkAvailable()) return
        var session = ensureValidAccessToken() ?: return
        val fpHash = deviceFingerprintProvider()
        var req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
        var res = authApi.listProblemTickets(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(session.sessionToken)
            if (refreshed != null) {
                session = refreshed
                req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
                res = authApi.listProblemTickets(req)
            }
        }
        if (res is TelefamResult.Success) {
            val entities = res.data.items.map { ticket ->
                val enc = cipherBox.encrypt(problemTicketAdapter.toJson(ticket).toByteArray(Charsets.UTF_8))
                TelefamProblemTicketEntity(
                    ownerUserId = userId,
                    ticketId = ticket.ticketId,
                    encryptedTicketJson = enc,
                    createdAtMs = ticket.createdAtEpochMs
                )
            }
            if (entities.isNotEmpty()) {
                profileDao.upsertTickets(entities)
            }
        }
    }

    override suspend fun exportAccountData(userId: String): TelefamResult<TelefamAccountDataExportDto> {
        if (!isNetworkAvailable()) {
            return TelefamResult.Failure(TelefamApiFailure.NoInternet(noInternetMessageProvider()))
        }
        var session = ensureValidAccessToken()
            ?: return TelefamResult.Failure(TelefamApiFailure.Unauthorized(genericErrorMessageProvider()))
        val fpHash = deviceFingerprintProvider()
        var req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
        var res = authApi.exportAccountData(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(session.sessionToken)
            if (refreshed != null) {
                session = refreshed
                req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
                res = authApi.exportAccountData(req)
            }
        }
        return res
    }

    override suspend fun fetchBlockedUsers(viewerUserId: String): TelefamResult<List<TelefamContactSummaryDto>> {
        val offlineBlocked = profileDao.getCachedContactsOnce(viewerUserId)
            .mapNotNull { decryptContactEntity(it) }
            .filter { it.relation.isBlockedByViewer }
        if (!isNetworkAvailable()) {
            return TelefamResult.Success(offlineBlocked)
        }
        var session = ensureValidAccessToken() ?: return TelefamResult.Success(offlineBlocked)
        val fpHash = deviceFingerprintProvider()
        var req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
        var res = authApi.listBlockedUsers(req)
        if (res is TelefamResult.Failure && res.error is TelefamApiFailure.Unauthorized) {
            val refreshed = forceRefreshSession(session.sessionToken)
            if (refreshed != null) {
                session = refreshed
                req = TelefamGetSettingsRequestDto(session.sessionToken, fpHash)
                res = authApi.listBlockedUsers(req)
            }
        }
        return when (res) {
            is TelefamResult.Success -> {
                val remoteIds = res.data.items.map { it.userId }.toSet()
                offlineBlocked.filter { it.userId !in remoteIds }.forEach { old ->
                    cacheContact(
                        viewerUserId = viewerUserId,
                        summary = old.copy(relation = old.relation.copy(isBlockedByViewer = false)),
                        displayOrder = 0
                    )
                }
                cacheContacts(viewerUserId, res.data.items, baseOrder = 0)
                TelefamResult.Success(res.data.items)
            }
            is TelefamResult.Failure -> {
                if (res.error is TelefamApiFailure.NoInternet) {
                    TelefamResult.Success(offlineBlocked)
                } else {
                    res
                }
            }
        }
    }

    override suspend fun syncPendingOperations(): Boolean = processSyncMutex.withLock {
        val pendingOps = profileDao.getAllPendingOps()
        if (pendingOps.isEmpty()) return@withLock true
        if (!isNetworkAvailable()) return@withLock false

        var activeSession = ensureValidAccessToken() ?: return@withLock false
        val fpHash = deviceFingerprintProvider()
        val localKeyToServerId = mutableMapOf<String, String>()
        var allSucceeded = true

        for (op in pendingOps) {
            if (op.userId != activeSession.userId) continue
            val payloadBytes = cipherBox.decrypt(op.encryptedPayloadJson)
            if (payloadBytes == null) {
                profileDao.deletePendingOp(op.opId)
                continue
            }
            val payloadJson = payloadBytes.toString(Charsets.UTF_8)

            when (op.opType) {
                OP_UPLOAD_MEDIA -> {
                    val mediaOp = runCatching { pendingMediaAdapter.fromJson(payloadJson) }.getOrNull()
                    if (mediaOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val bytes = mediaCache.readDecrypted(mediaOp.localMediaKey)
                    if (bytes == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamUploadMediaRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        mediaType = mediaOp.mediaType,
                        slotIndex = mediaOp.slotIndex,
                        fileExtension = "jpg",
                        rawBytesB64 = TelefamImageProcessor.encodeBase64(bytes),
                        clientSha256 = mediaOp.clientSha256
                    )
                    when (val res = authApi.uploadSanitizedMedia(req)) {
                        is TelefamResult.Success -> {
                            val serverMediaId = res.data.mediaId
                            localKeyToServerId[mediaOp.localMediaKey] = serverMediaId
                            mediaCache.writeEncrypted("idmap_${mediaOp.localMediaKey}", serverMediaId.toByteArray(Charsets.UTF_8))
                            mediaCache.renameKey(mediaOp.localMediaKey, serverMediaId)
                            profileDao.deletePendingOp(op.opId)
                            mergeServerProfileReplacingPending(op.userId, res.data.profile)
                        }
                        is TelefamResult.Failure -> {
                            if (res.error is TelefamApiFailure.Unauthorized) {
                                activeSession = forceRefreshSession(activeSession.sessionToken) ?: return@withLock false
                                allSucceeded = false
                            } else {
                                allSucceeded = false
                            }
                        }
                    }
                }

                OP_UPDATE_PROFILE -> {
                    val profOp = runCatching { pendingProfileAdapter.fromJson(payloadJson) }.getOrNull()
                    if (profOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val mappedBackgrounds = profOp.backgroundMediaIds?.mapNotNull { id ->
                        val resolved = localKeyToServerId[id]
                            ?: if (id.startsWith("local_")) {
                                mediaCache.readDecrypted("idmap_$id")?.toString(Charsets.UTF_8)
                            } else {
                                id
                            }
                        resolved?.takeUnless { it.startsWith("local_") }
                    }

                    val req = TelefamUpdateProfileRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        displayName = profOp.displayName,
                        username = profOp.username,
                        bio = profOp.bio,
                        gender = profOp.gender,
                        countryIso = profOp.countryIso,
                        backgroundMediaIds = mappedBackgrounds,
                        removeAvatar = profOp.removeAvatar
                    )
                    when (val res = authApi.updateProfile(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            mergeServerProfileReplacingPending(op.userId, res.data)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_FOLLOW_USER -> {
                    val followOp = runCatching { pendingFollowAdapter.fromJson(payloadJson) }.getOrNull()
                    if (followOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamFollowActionRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        targetUserId = followOp.targetUserId,
                        follow = followOp.follow
                    )
                    when (val res = authApi.mutateFollow(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            cacheContact(op.userId, res.data.targetProfile, displayOrder = 0)
                            mergeServerProfileReplacingPending(op.userId, res.data.ownerProfile)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_SET_NICKNAME -> {
                    val nickOp = runCatching { pendingNicknameAdapter.fromJson(payloadJson) }.getOrNull()
                    if (nickOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamSetNicknameRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        targetUserId = nickOp.targetUserId,
                        nickname = nickOp.nickname
                    )
                    when (val res = authApi.setContactNickname(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            cacheContact(op.userId, res.data, displayOrder = 0)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_BLOCK_USER -> {
                    val blockOp = runCatching { pendingBlockAdapter.fromJson(payloadJson) }.getOrNull()
                    if (blockOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamBlockUserRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        targetUserId = blockOp.targetUserId,
                        block = blockOp.block
                    )
                    when (val res = authApi.setUserBlockState(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            cacheContact(op.userId, res.data.targetProfile, displayOrder = 0)
                            mergeServerProfileReplacingPending(op.userId, res.data.ownerProfile)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_REPORT_USER -> {
                    val reportOp = runCatching { pendingReportAdapter.fromJson(payloadJson) }.getOrNull()
                    if (reportOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamReportUserRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        targetUserId = reportOp.targetUserId,
                        reasonCode = reportOp.reasonCode,
                        details = reportOp.details
                    )
                    when (val res = authApi.submitUserReport(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_UPDATE_PRIVACY -> {
                    val privOp = runCatching { pendingPrivacyAdapter.fromJson(payloadJson) }.getOrNull()
                    if (privOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamUpdatePrivacyRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        whoCanScreenshot = privOp.whoCanScreenshot,
                        onlineIndicators = privOp.onlineIndicators,
                        typingIndicators = privOp.typingIndicators,
                        readReceipt = privOp.readReceipt,
                        forwardMessage = privOp.forwardMessage,
                        copyMessage = privOp.copyMessage,
                        saveMedia = privOp.saveMedia,
                        messageRequest = privOp.messageRequest,
                        allowCalls = privOp.allowCalls,
                        privateAccount = privOp.privateAccount,
                        activityStatus = privOp.activityStatus,
                        whoCanSeeVideos = privOp.whoCanSeeVideos,
                        whoCanSeeLikes = privOp.whoCanSeeLikes,
                        whoCanComment = privOp.whoCanComment,
                        whoCanSeeFollowing = privOp.whoCanSeeFollowing,
                        whoCanMention = privOp.whoCanMention
                    )
                    when (val res = authApi.updatePrivacySettings(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val cur = profileDao.getSettingsOnce(op.userId)?.let { decryptSettingsEntity(it) }
                                ?: TelefamCachedSettingsBundleDto()
                            saveEncryptedSettingsBundle(op.userId, cur.copy(privacy = res.data))
                        }
                        is TelefamResult.Failure -> {
                            if (res.error is TelefamApiFailure.ServerCode &&
                                res.error.code == "PHONE_VERIFICATION_REQUIRED"
                            ) {
                                profileDao.deletePendingOp(op.opId)
                                refreshSettings(op.userId)
                                allSucceeded = false
                            } else {
                                if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                    activeSession = it
                                })) {
                                    return@withLock false
                                }
                                allSucceeded = false
                            }
                        }
                    }
                }

                OP_UPDATE_APPEARANCE -> {
                    val appOp = runCatching { pendingAppearanceAdapter.fromJson(payloadJson) }.getOrNull()
                    if (appOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamUpdateAppearanceRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        themeId = appOp.themeId,
                        bubbleColorId = appOp.bubbleColorId
                    )
                    when (val res = authApi.updateAppearanceSettings(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val cur = profileDao.getSettingsOnce(op.userId)?.let { decryptSettingsEntity(it) }
                                ?: TelefamCachedSettingsBundleDto()
                            saveEncryptedSettingsBundle(op.userId, cur.copy(appearance = res.data))
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_UPDATE_NOTIFICATIONS -> {
                    val notifOp = runCatching { pendingNotificationsAdapter.fromJson(payloadJson) }.getOrNull()
                    if (notifOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamUpdateNotificationsRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        pushEnabled = notifOp.pushEnabled,
                        messagePreviews = notifOp.messagePreviews,
                        emailEnabled = notifOp.emailEnabled,
                        smsEnabled = notifOp.smsEnabled,
                        activityAlerts = notifOp.activityAlerts,
                        soundEnabled = notifOp.soundEnabled
                    )
                    when (val res = authApi.updateNotificationSettings(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val cur = profileDao.getSettingsOnce(op.userId)?.let { decryptSettingsEntity(it) }
                                ?: TelefamCachedSettingsBundleDto()
                            saveEncryptedSettingsBundle(op.userId, cur.copy(notifications = res.data))
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_UPDATE_CONTENT_PREFS -> {
                    val prefsOp = runCatching { pendingContentPrefsAdapter.fromJson(payloadJson) }.getOrNull()
                    if (prefsOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamUpdateContentPrefsRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        suggestedContent = prefsOp.suggestedContent,
                        preferredLanguage = prefsOp.preferredLanguage,
                        videoQuality = prefsOp.videoQuality,
                        autoplayMedia = prefsOp.autoplayMedia,
                        dataSaver = prefsOp.dataSaver
                    )
                    when (val res = authApi.updateContentPreferences(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val cur = profileDao.getSettingsOnce(op.userId)?.let { decryptSettingsEntity(it) }
                                ?: TelefamCachedSettingsBundleDto()
                            saveEncryptedSettingsBundle(op.userId, cur.copy(contentPreferences = res.data))
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_AGREE_POLICIES -> {
                    val polOp = runCatching { pendingAgreePoliciesAdapter.fromJson(payloadJson) }.getOrNull()
                    if (polOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamAgreePoliciesRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        tosVersion = polOp.tosVersion,
                        privacyVersion = polOp.privacyVersion,
                        guidelinesVersion = polOp.guidelinesVersion
                    )
                    when (val res = authApi.agreePolicies(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            val cur = profileDao.getSettingsOnce(op.userId)?.let { decryptSettingsEntity(it) }
                                ?: TelefamCachedSettingsBundleDto()
                            saveEncryptedSettingsBundle(op.userId, cur.copy(policyStatus = res.data))
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }

                OP_SUBMIT_TICKET -> {
                    val ticketOp = runCatching { pendingSubmitTicketAdapter.fromJson(payloadJson) }.getOrNull()
                    if (ticketOp == null) {
                        profileDao.deletePendingOp(op.opId)
                        continue
                    }
                    val req = TelefamSubmitProblemTicketRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        category = ticketOp.category,
                        subject = ticketOp.subject,
                        description = ticketOp.description
                    )
                    when (val res = authApi.submitProblemTicket(req)) {
                        is TelefamResult.Success -> {
                            profileDao.deletePendingOp(op.opId)
                            profileDao.deleteTicket(op.userId, ticketOp.localTicketId)
                            saveEncryptedTicketEntity(op.userId, res.data)
                        }
                        is TelefamResult.Failure -> {
                            if (!handlePendingFailure(op, res.error, activeSession.sessionToken, onRefreshSession = {
                                activeSession = it
                            })) {
                                return@withLock false
                            }
                            allSucceeded = false
                        }
                    }
                }
            }
        }
        allSucceeded
    }

    private suspend fun handlePendingFailure(
        op: TelefamPendingSyncEntity,
        error: TelefamApiFailure,
        failedAccessToken: String,
        onRefreshSession: (TelefamAuthSessionResponseDto) -> Unit
    ): Boolean {
        return when (error) {
            is TelefamApiFailure.Unauthorized -> {
                val refreshed = forceRefreshSession(failedAccessToken) ?: return false
                onRefreshSession(refreshed)
                true
            }
            is TelefamApiFailure.NoInternet -> false
            else -> {
                if (op.attemptCount >= 8) {
                    profileDao.deletePendingOp(op.opId)
                } else {
                    profileDao.upsertPendingOp(op.copy(attemptCount = op.attemptCount + 1))
                }
                true
            }
        }
    }

    override suspend fun loadDecryptedMediaBytes(mediaKey: String): ByteArray? {
        mediaCache.readDecrypted(mediaKey)?.let { return it }
        if (mediaKey.startsWith("local_") || !isNetworkAvailable()) {
            return null
        }
        val activeSession = ensureValidAccessToken() ?: return null
        val fpHash = deviceFingerprintProvider()
        return when (val dl = authApi.downloadSanitizedMedia(activeSession.sessionToken, fpHash, mediaKey)) {
            is TelefamResult.Success -> {
                val decoded = TelefamImageProcessor.decodeBase64(dl.data.bytesB64) ?: return null
                mediaCache.writeEncrypted(mediaKey, decoded)
                decoded
            }
            is TelefamResult.Failure -> null
        }
    }

    override suspend fun clearProfileCache(userId: String) {
        val removedProfile = profileDao.getProfileOnce(userId)?.let { decryptProfileEntity(it) }
        val removedMediaIds = buildSet {
            removedProfile?.avatarMediaId?.let { add(it) }
            removedProfile?.backgroundMediaIds?.let { addAll(it) }
        }
        profileDao.deletePendingOpsForUser(userId)
        profileDao.deleteProfile(userId)
        profileDao.deleteCachedContactsForViewer(userId)
        profileDao.deleteSettings(userId)
        profileDao.deleteTicketsForUser(userId)
        val remainingAccounts = sessionStorage.loadSavedAccounts().filterNot { it.userId == userId }
        if (remainingAccounts.isEmpty()) {
            mediaCache.clearNonStickerMedia()
        } else {
            val retainedMediaIds = remainingAccounts.mapNotNull { it.avatarMediaId }.toSet()
            removedMediaIds.filterNot { it in retainedMediaIds }.forEach { mediaKey ->
                if (!mediaKey.startsWith("stk_")) {
                    mediaCache.delete(mediaKey)
                }
            }
        }
    }

    private suspend fun queryOfflineCachedContacts(
        viewerUserId: String,
        tab: String,
        targetUserId: String?,
        query: String
    ): List<TelefamContactSummaryDto> {
        val cached = profileDao.getCachedContactsOnce(viewerUserId)
            .mapNotNull { decryptContactEntity(it) }
            .filter { !it.relation.isBlockedByViewer }
        val byTab = when (tab) {
            "SUGGESTIONS" -> cached.filter { !it.relation.followingByViewer }
            "FOLLOWERS" -> if (targetUserId == null || targetUserId == viewerUserId) {
                cached.filter { it.relation.followedByTarget }
            } else {
                emptyList()
            }
            "FOLLOWING" -> if (targetUserId == null || targetUserId == viewerUserId) {
                cached.filter { it.relation.followingByViewer }
            } else {
                emptyList()
            }
            "SUBSCRIBERS" -> if (targetUserId == null || targetUserId == viewerUserId) {
                cached.filter { it.relation.subscribedByViewer }
            } else {
                emptyList()
            }
            else -> cached
        }
        return byTab.filter { TelefamClientProfileSanitizer.matchesContactQuery(it, query) }
    }

    private suspend fun cacheContacts(
        viewerUserId: String,
        items: List<TelefamContactSummaryDto>,
        baseOrder: Int
    ) {
        if (items.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = items.mapIndexed { idx, summary ->
            val enc = cipherBox.encrypt(contactSummaryAdapter.toJson(summary).toByteArray(Charsets.UTF_8))
            TelefamCachedContactEntity(
                viewerUserId = viewerUserId,
                userId = summary.userId,
                encryptedContactJson = enc,
                displayOrder = baseOrder + idx,
                updatedAtMs = now
            )
        }
        profileDao.upsertCachedContacts(entities)
    }

    private suspend fun cacheContact(
        viewerUserId: String,
        summary: TelefamContactSummaryDto,
        displayOrder: Int
    ) {
        val enc = cipherBox.encrypt(contactSummaryAdapter.toJson(summary).toByteArray(Charsets.UTF_8))
        profileDao.upsertCachedContact(
            TelefamCachedContactEntity(
                viewerUserId = viewerUserId,
                userId = summary.userId,
                encryptedContactJson = enc,
                displayOrder = displayOrder,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private suspend fun enqueuePendingSocialOp(
        userId: String,
        opPrefix: String,
        opType: String,
        json: String
    ) {
        val encPayload = cipherBox.encrypt(json.toByteArray(Charsets.UTF_8))
        profileDao.upsertPendingOp(
            TelefamPendingSyncEntity(
                opId = "${opPrefix}_${UUID.randomUUID()}",
                userId = userId,
                opType = opType,
                encryptedPayloadJson = encPayload,
                createdAtMs = System.currentTimeMillis()
            )
        )
        scheduleBackgroundSync()
    }

    private suspend fun prefetchRemoteMediaIfMissing(
        sessionToken: String,
        fpHash: String,
        profile: TelefamUserProfileDto
    ) {
        val ids = buildList {
            profile.avatarMediaId?.let { add(it) }
            addAll(profile.backgroundMediaIds)
        }.distinct()
        for (id in ids) {
            if (!id.startsWith("local_") && !mediaCache.exists(id)) {
                val res = authApi.downloadSanitizedMedia(sessionToken, fpHash, id)
                if (res is TelefamResult.Success) {
                    val bytes = TelefamImageProcessor.decodeBase64(res.data.bytesB64)
                    if (bytes != null) {
                        mediaCache.writeEncrypted(id, bytes)
                    }
                }
            }
        }
    }

    private suspend fun mergeServerProfileReplacingPending(userId: String, serverProfile: TelefamUserProfileDto) {
        val remainingOps = profileDao.getPendingOps(userId)
        saveEncryptedProfileEntity(
            serverProfile,
            syncStatus = if (remainingOps.isEmpty()) "SYNCED" else "PENDING_SYNC"
        )
        sessionStorage.updateSavedAccountProfile(userId, serverProfile)
    }

    private suspend fun ensureValidAccessToken(): TelefamAuthSessionResponseDto? {
        return when (
            val outcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                sessionStorage = sessionStorage,
                authApi = authApi,
                deviceFpHashProvider = deviceFingerprintProvider
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> outcome.session
            else -> null
        }
    }

    private suspend fun forceRefreshSession(failedAccessToken: String? = null): TelefamAuthSessionResponseDto? {
        return when (
            val outcome = TelefamSessionRefreshCoordinator.forceRefreshSession(
                sessionStorage = sessionStorage,
                authApi = authApi,
                failedAccessToken = failedAccessToken,
                deviceFpHashProvider = deviceFingerprintProvider
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> outcome.session
            else -> null
        }
    }

    private suspend fun saveEncryptedProfileEntity(profile: TelefamUserProfileDto, syncStatus: String) {
        val json = profileAdapter.toJson(profile).toByteArray(Charsets.UTF_8)
        val enc = cipherBox.encrypt(json)
        profileDao.upsertProfile(
            TelefamProfileEntity(
                userId = profile.userId,
                encryptedProfileJson = enc,
                syncStatus = syncStatus,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun decryptProfileEntity(entity: TelefamProfileEntity): TelefamUserProfileDto? {
        val bytes = cipherBox.decrypt(entity.encryptedProfileJson) ?: return null
        return runCatching { profileAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private fun decryptContactEntity(entity: TelefamCachedContactEntity): TelefamContactSummaryDto? {
        val bytes = cipherBox.decrypt(entity.encryptedContactJson) ?: return null
        return runCatching { contactSummaryAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private suspend fun saveEncryptedSettingsBundle(userId: String, bundle: TelefamCachedSettingsBundleDto) {
        val json = settingsBundleAdapter.toJson(bundle).toByteArray(Charsets.UTF_8)
        val enc = cipherBox.encrypt(json)
        profileDao.upsertSettings(
            TelefamUserSettingsEntity(
                userId = userId,
                encryptedSettingsJson = enc,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun decryptSettingsEntity(entity: TelefamUserSettingsEntity): TelefamCachedSettingsBundleDto? {
        val bytes = cipherBox.decrypt(entity.encryptedSettingsJson) ?: return null
        return runCatching { settingsBundleAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    private suspend fun saveEncryptedTicketEntity(ownerUserId: String, ticket: TelefamProblemTicketDto) {
        val enc = cipherBox.encrypt(problemTicketAdapter.toJson(ticket).toByteArray(Charsets.UTF_8))
        profileDao.upsertTicket(
            TelefamProblemTicketEntity(
                ownerUserId = ownerUserId,
                ticketId = ticket.ticketId,
                encryptedTicketJson = enc,
                createdAtMs = ticket.createdAtEpochMs
            )
        )
    }

    private fun decryptTicketEntity(entity: TelefamProblemTicketEntity): TelefamProblemTicketDto? {
        val bytes = cipherBox.decrypt(entity.encryptedTicketJson) ?: return null
        return runCatching { problemTicketAdapter.fromJson(bytes.toString(Charsets.UTF_8)) }.getOrNull()
    }

    companion object {
        const val OP_UPDATE_PROFILE = "UPDATE_PROFILE"
        const val OP_UPLOAD_MEDIA = "UPLOAD_MEDIA"
        const val OP_FOLLOW_USER = "FOLLOW_USER"
        const val OP_SET_NICKNAME = "SET_NICKNAME"
        const val OP_BLOCK_USER = "BLOCK_USER"
        const val OP_REPORT_USER = "REPORT_USER"
        const val OP_UPDATE_PRIVACY = "UPDATE_PRIVACY"
        const val OP_UPDATE_APPEARANCE = "UPDATE_APPEARANCE"
        const val OP_UPDATE_NOTIFICATIONS = "UPDATE_NOTIFICATIONS"
        const val OP_UPDATE_CONTENT_PREFS = "UPDATE_CONTENT_PREFS"
        const val OP_AGREE_POLICIES = "AGREE_POLICIES"
        const val OP_SUBMIT_TICKET = "SUBMIT_TICKET"
        private const val UNIQUE_SYNC_WORK_NAME = "telefam_profile_background_sync"
        private val processSyncMutex = Mutex()

        fun scheduleWorkManagerSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val workRequest = OneTimeWorkRequestBuilder<TelefamProfileSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_SYNC_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    workRequest
                )
        }
    }
}
