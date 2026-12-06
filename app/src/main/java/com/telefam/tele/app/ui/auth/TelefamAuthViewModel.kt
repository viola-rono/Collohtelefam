package com.telefam.tele.app.ui.auth

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.telefam.tele.app.R
import com.telefam.tele.app.core.TelefamCountryDetector
import com.telefam.tele.app.core.TelefamCountrySignalSource
import com.telefam.tele.app.core.TelefamFingerprintProvider
import com.telefam.tele.app.core.TelefamNativeCore
import com.telefam.tele.app.data.TelefamAccountDataExportDto
import com.telefam.tele.app.data.TelefamAndroidKeystoreCipherBox
import com.telefam.tele.app.data.TelefamApiFailure
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamAuthApi
import com.telefam.tele.app.data.TelefamAuthSessionResponseDto
import com.telefam.tele.app.data.TelefamBlockUserResponseDto
import com.telefam.tele.app.data.TelefamChatMessageItem
import com.telefam.tele.app.data.TelefamChatRepository
import com.telefam.tele.app.data.TelefamClientProfileSanitizer
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContentPreferencesDto
import com.telefam.tele.app.data.TelefamConversationUiItem
import com.telefam.tele.app.data.TelefamCooldownStore
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamDecryptedChatPayloadDto
import com.telefam.tele.app.data.TelefamDeleteAccountConfirmRequestDto
import com.telefam.tele.app.data.TelefamDeleteOtpSendRequestDto
import com.telefam.tele.app.data.TelefamEncryptedApiClient
import com.telefam.tele.app.data.TelefamEncryptedSessionStore
import com.telefam.tele.app.data.TelefamErrorMapper
import com.telefam.tele.app.data.TelefamFollowActionResponseDto
import com.telefam.tele.app.data.TelefamGetSettingsRequestDto
import com.telefam.tele.app.data.TelefamGoogleCredentialResult
import com.telefam.tele.app.data.TelefamGoogleSignInHelper
import com.telefam.tele.app.data.TelefamNotificationSettingsDto
import com.telefam.tele.app.data.TelefamPhoneVerifyConfirmRequestDto
import com.telefam.tele.app.data.TelefamPhoneVerifySendRequestDto
import com.telefam.tele.app.data.TelefamPolicyStatusDto
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamProblemTicketDto
import com.telefam.tele.app.data.TelefamProcessedUploadImage
import com.telefam.tele.app.data.TelefamProfileRepository
import com.telefam.tele.app.data.TelefamProfileStoreApi
import com.telefam.tele.app.data.TelefamResult
import com.telefam.tele.app.data.TelefamSafetyNumberSummary
import com.telefam.tele.app.data.TelefamSavedAccountSummaryDto
import com.telefam.tele.app.data.TelefamSendSoundPlayer
import com.telefam.tele.app.data.TelefamSessionRefreshCoordinator
import com.telefam.tele.app.data.TelefamSessionRefreshOutcome
import com.telefam.tele.app.data.TelefamSessionStorage
import com.telefam.tele.app.data.TelefamSignalEngine
import com.telefam.tele.app.data.TelefamStickerItemDto
import com.telefam.tele.app.data.TelefamStickerRepository
import com.telefam.tele.app.data.TelefamThemeMode
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.data.TelefamWebSocketClient
import com.telefam.tele.app.data.local.TelefamEncryptedMediaCache
import com.telefam.tele.app.data.local.TelefamRoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

enum class TelefamAuthStep {
    PHONE_ENTRY,
    OTP_ENTRY,
    AUTHENTICATED
}

enum class TelefamHomeTab {
    CHATS,
    CONTACTS,
    POST,
    FEEDS,
    PROFILE
}

enum class TelefamContactsTab(val wireValue: String) {
    ALL("ALL"),
    SUGGESTIONS("SUGGESTIONS"),
    FOLLOWERS("FOLLOWERS"),
    FOLLOWING("FOLLOWING")
}

enum class TelefamConnectionsListType(val wireValue: String) {
    FOLLOWERS("FOLLOWERS"),
    FOLLOWING("FOLLOWING"),
    SUBSCRIBERS("SUBSCRIBERS")
}

enum class TelefamHomeOverlay {
    NONE,
    PRIVACY_SETTINGS,
    THEMES_AND_BUBBLES,
    INDIVIDUAL_CHAT,
    CHAT_MEDIA_HISTORY,
    CHAT_VERIFY_ENCRYPTION,
    SETTINGS_HOME,
    SETTINGS_ADD_ACCOUNT,
    SETTINGS_DELETE_ACCOUNT,
    SETTINGS_ACCOUNT_PRIVACY,
    SETTINGS_INTERACTION_PRIVACY,
    SETTINGS_SHARE_PROFILE,
    SETTINGS_NOTIFICATIONS,
    SETTINGS_CONTENT_PREFS,
    SETTINGS_BLOCKED_ACCOUNTS,
    SETTINGS_REPORT_PROBLEM,
    SETTINGS_SAFETY_CENTER,
    SETTINGS_HELP_SUPPORT,
    SETTINGS_TERMS_POLICIES,
    SETTINGS_ABOUT
}

data class TelefamAuthUiState(
    val isInitializing: Boolean = true,
    val step: TelefamAuthStep = TelefamAuthStep.PHONE_ENTRY,
    val themeMode: TelefamThemeMode = TelefamThemeMode.SYSTEM,
    val activeHomeTab: TelefamHomeTab = TelefamHomeTab.CHATS,
    val selectedCountry: TelefamCountry = TelefamCountries.all.first(),
    val suggestedCountry: TelefamCountry? = null,
    val detectedSignals: Set<TelefamCountrySignalSource> = emptySet(),
    val phoneInput: String = "",
    val formattedDisplayPhone: String = "",
    val activePhoneE164: String = "",
    val otpCode: String = "",
    val challengeId: String = "",
    val sendAttemptCount: Int = 0,
    val cooldownRemainingSeconds: Long = 0L,
    val currentTierSeconds: Long = 60L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val session: TelefamAuthSessionResponseDto? = null,
    val profile: TelefamUserProfileDto? = null,
    val pendingSyncCount: Int = 0,
    val isProfileRefreshing: Boolean = false,
    val isProfileSaving: Boolean = false,
    val profileMessage: String? = null,
    val avatarBytes: ByteArray? = null,
    val backgroundBytesByKey: Map<String, ByteArray> = emptyMap(),
    val contactsTab: TelefamContactsTab = TelefamContactsTab.ALL,
    val contactsSearchQuery: String = "",
    val contactsItems: List<TelefamContactSummaryDto> = emptyList(),
    val isContactsInitialLoading: Boolean = false,
    val isContactsRefreshing: Boolean = false,
    val isContactsLoadingMore: Boolean = false,
    val hasMoreContacts: Boolean = false,
    val contactsNextCursor: String? = null,
    val selectedUserProfile: TelefamContactSummaryDto? = null,
    val isUserProfileRefreshing: Boolean = false,
    val connectionsSheetType: TelefamConnectionsListType? = null,
    val connectionsTargetUserId: String? = null,
    val connectionsItems: List<TelefamContactSummaryDto> = emptyList(),
    val isConnectionsLoading: Boolean = false,
    val isConnectionsLoadingMore: Boolean = false,
    val hasMoreConnections: Boolean = false,
    val connectionsNextCursor: String? = null,
    val contactMediaBytesById: Map<String, ByteArray> = emptyMap(),
    val activeHomeOverlay: TelefamHomeOverlay = TelefamHomeOverlay.NONE,
    val privacySettings: TelefamPrivacySettingsDto = TelefamPrivacySettingsDto(),
    val appearanceSettings: TelefamAppearanceSettingsDto = TelefamAppearanceSettingsDto(),
    val notificationSettings: TelefamNotificationSettingsDto = TelefamNotificationSettingsDto(),
    val contentPreferences: TelefamContentPreferencesDto = TelefamContentPreferencesDto(),
    val policyStatus: TelefamPolicyStatusDto = TelefamPolicyStatusDto(),
    val savedAccounts: List<TelefamSavedAccountSummaryDto> = emptyList(),
    val isAddingAccountMode: Boolean = false,
    val showAddAccountLogoutPreview: Boolean = false,
    val accountSwitchPreviewTarget: TelefamSavedAccountSummaryDto? = null,
    val accountSwitchSuccessMessage: String? = null,
    val settingsSearchQuery: String = "",
    val phoneVerifyForContactsDialogOpen: Boolean = false,
    val phoneVerifyForContactsChallengeId: String = "",
    val phoneVerifyForContactsPhoneE164: String = "",
    val phoneVerifyForContactsCountryIso: String = "",
    val phoneVerifyForContactsLoading: Boolean = false,
    val phoneVerifyForContactsError: String? = null,
    val phoneVerifyPendingPrivacyPatch: TelefamPrivacySettingsDto? = null,
    val blockedUsers: List<TelefamContactSummaryDto> = emptyList(),
    val isBlockedUsersLoading: Boolean = false,
    val problemTickets: List<TelefamProblemTicketDto> = emptyList(),
    val latestSubmittedTicket: TelefamProblemTicketDto? = null,
    val isSubmittingTicket: Boolean = false,
    val accountDataExport: TelefamAccountDataExportDto? = null,
    val isExportingData: Boolean = false,
    val deleteAccountOtpChallengeId: String = "",
    val deleteAccountOtpMaskedTarget: String = "",
    val deleteAccountLoading: Boolean = false,
    val deleteAccountError: String? = null,
    val recoveredFromDeletionNotice: Boolean = false,
    val accountDeletionScheduledUntilMs: Long? = null,
    val conversations: List<TelefamConversationUiItem> = emptyList(),
    val activeChatPeer: TelefamContactSummaryDto? = null,
    val activeChatMessages: List<TelefamChatMessageItem> = emptyList(),
    val activeChatMediaHistory: List<TelefamChatMessageItem> = emptyList(),
    val isPeerTyping: Boolean = false,
    val activeSafetyNumber: TelefamSafetyNumberSummary? = null,
    val stickerCategory: String = "STICKER",
    val stickerSearchQuery: String = "",
    val stickerItems: List<TelefamStickerItemDto> = emptyList(),
    val stickerCachedBytesById: Map<String, ByteArray> = emptyMap(),
    val isStickersLoading: Boolean = false,
    val isStickersLoadingMore: Boolean = false,
    val hasMoreStickers: Boolean = false,
    val stickerNextCursor: String? = null
)

class TelefamAuthViewModel(
    application: Application,
    private val authApi: TelefamAuthApi,
    private val fingerprintProvider: TelefamFingerprintProvider,
    private val cooldownStore: TelefamCooldownStore,
    private val googleSignInHelper: TelefamGoogleSignInHelper,
    private val sessionStorage: TelefamSessionStorage,
    private val profileStore: TelefamProfileStoreApi,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : AndroidViewModel(application) {

    @Suppress("unused")
    constructor(application: Application) : this(
        application = application,
        authApi = TelefamEncryptedApiClient(application),
        fingerprintProvider = TelefamFingerprintProvider(application),
        cooldownStore = TelefamCooldownStore(application),
        googleSignInHelper = TelefamGoogleSignInHelper(),
        sessionStorage = TelefamEncryptedSessionStore(application),
        profileStore = TelefamProfileRepository(application)
    )

    private val _uiState: MutableStateFlow<TelefamAuthUiState> = run {
        val detected = TelefamCountryDetector.detect(application)
        MutableStateFlow(
            TelefamAuthUiState(
                selectedCountry = detected.country,
                suggestedCountry = detected.country,
                detectedSignals = detected.matchedSignals
            )
        )
    }
    val uiState: StateFlow<TelefamAuthUiState> = _uiState.asStateFlow()

    private val roomDb = TelefamRoomDatabase.getInstance(application)
    private val profileDao = roomDb.profileDao()
    private val mediaCache = TelefamEncryptedMediaCache(application)
    private val cipherBox = TelefamAndroidKeystoreCipherBox(keyAlias = "telefam_profile_room_key_v1")
    private val networkCheck: () -> Boolean = { TelefamErrorMapper.isNetworkAvailable(application) }

    private val signalEngine = TelefamSignalEngine(
        profileDao = profileDao,
        authApi = authApi,
        cipherBox = cipherBox,
        isNetworkAvailable = networkCheck
    )

    private val chatRepository = TelefamChatRepository(
        profileDao = profileDao,
        sessionStorage = sessionStorage,
        authApi = authApi,
        signalEngine = signalEngine,
        cipherBox = cipherBox,
        deviceFingerprintProvider = { fingerprintProvider.getDeviceFingerprintHash() },
        isNetworkAvailable = networkCheck,
        scheduleBackgroundSync = { TelefamProfileRepository.scheduleWorkManagerSync(application) }
    )

    private val stickerRepository = TelefamStickerRepository(
        profileDao = profileDao,
        mediaCache = mediaCache,
        authApi = authApi,
        assetDownloader = { url ->
            (authApi as? TelefamEncryptedApiClient)?.downloadStickerAsset(url)
        },
        isNetworkAvailable = networkCheck,
        directAtlasFetcher = { url ->
            (authApi as? TelefamEncryptedApiClient)?.fetchPlainTextUrl(url)
        }
    )

    private val webSocketClient = TelefamWebSocketClient(
        okHttpClient = (authApi as? TelefamEncryptedApiClient)?.sharedOkHttpClient() ?: OkHttpClient(),
        urlProvider = { (authApi as? TelefamEncryptedApiClient)?.buildWebSocketUrl() }
    )

    private var tickerJob: Job? = null
    private var profileObserverJob: Job? = null
    private var settingsObserverJob: Job? = null
    private var ticketsObserverJob: Job? = null
    private var conversationsObserverJob: Job? = null
    private var chatMessagesObserverJob: Job? = null
    private var wsEventsJob: Job? = null
    private var typingClearJob: Job? = null
    private var contactsSearchJob: Job? = null
    private var contactsLoadJob: Job? = null
    private var stickersSearchJob: Job? = null
    private var stickersLoadJob: Job? = null
    private var sessionUpdatesJob: Job? = null
    private var proactiveRefreshJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var lastResolvedAvatarKey: String? = null

    init {
        observeCoordinatorSessionUpdates()
        registerConnectivityWatcher()
        restoreEncryptedSessionOnLaunch()
    }

    private fun observeCoordinatorSessionUpdates() {
        sessionUpdatesJob?.cancel()
        sessionUpdatesJob = viewModelScope.launch {
            TelefamSessionRefreshCoordinator.sessionUpdates.collect { updatedSession ->
                val currentUserId = _uiState.value.session?.userId
                if (currentUserId == updatedSession.userId) {
                    _uiState.update { it.copy(session = updatedSession) }
                    val fpHash = runCatching { fingerprintProvider.getDeviceFingerprintHash() }.getOrNull()
                    if (fpHash != null) {
                        webSocketClient.updateCredentials(updatedSession.sessionToken, fpHash)
                    }
                }
            }
        }
    }

    private fun registerConnectivityWatcher() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (_uiState.value.step == TelefamAuthStep.AUTHENTICATED) {
                    syncPendingOnResume()
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
            networkCallback = callback
        }
    }

    private fun startProactiveSessionRefreshLoop() {
        proactiveRefreshJob?.cancel()
        proactiveRefreshJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                delay(4 * 60_000L)
                val current = _uiState.value.session ?: break
                if (_uiState.value.step != TelefamAuthStep.AUTHENTICATED) break
                if (current.refreshToken.isNotBlank() && clockMs() + 180_000L >= current.expiresAtEpochMs) {
                    refreshSessionSilently(current)
                }
            }
        }
    }

    private fun restoreEncryptedSessionOnLaunch() {
        viewModelScope.launch {
            val savedTheme = sessionStorage.loadThemeMode()
            val cachedSession = sessionStorage.loadSession()
            val accounts = sessionStorage.loadSavedAccounts()
            val now = clockMs()

            if (cachedSession != null &&
                (cachedSession.refreshExpiresAtEpochMs == 0L || now < cachedSession.refreshExpiresAtEpochMs)
            ) {
                profileStore.seedInitialProfile(cachedSession)
                observeActiveUserProfile(cachedSession.userId)
                // Immediately enter authenticated home using encrypted offline cache
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        themeMode = savedTheme,
                        step = TelefamAuthStep.AUTHENTICATED,
                        session = cachedSession,
                        savedAccounts = accounts,
                        recoveredFromDeletionNotice = cachedSession.recoveredFromDeletion
                    )
                }
                prefetchSavedAccountAvatars(accounts)
                // Rotate expired access token BEFORE publishing E2EE keys or connecting WebSocket
                val effectiveSession = if (cachedSession.refreshToken.isNotBlank() &&
                    now + 120_000L >= cachedSession.expiresAtEpochMs
                ) {
                    refreshSessionSilently(cachedSession) ?: return@launch
                } else {
                    cachedSession
                }
                startAuthenticatedChatServices(effectiveSession)
                startProactiveSessionRefreshLoop()
                profileStore.syncPendingOperations()
                profileStore.refreshSettings(effectiveSession.userId)
                profileStore.refreshProblemTickets(effectiveSession.userId)
            } else {
                if (cachedSession != null) {
                    sessionStorage.clearSession()
                }
                val updatedAccounts = sessionStorage.loadSavedAccounts()
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        themeMode = savedTheme,
                        savedAccounts = updatedAccounts
                    )
                }
                prefetchSavedAccountAvatars(updatedAccounts)
            }
        }
    }

    private fun observeActiveUserProfile(userId: String) {
        profileObserverJob?.cancel()
        settingsObserverJob?.cancel()
        ticketsObserverJob?.cancel()
        lastResolvedAvatarKey = null
        profileObserverJob = viewModelScope.launch {
            profileStore.observeProfile(userId).collect { cached ->
                val p = cached.profile
                _uiState.update { state ->
                    state.copy(
                        profile = p,
                        pendingSyncCount = cached.pendingSyncCount,
                        avatarBytes = if (p?.avatarMediaId == null) null else state.avatarBytes,
                        backgroundBytesByKey = if (p == null) {
                            emptyMap()
                        } else {
                            state.backgroundBytesByKey.filterKeys { it in p.backgroundMediaIds }
                        }
                    )
                }
                if (p != null) {
                    resolveProfileMedia(p)
                }
            }
        }
        settingsObserverJob = viewModelScope.launch {
            profileStore.observeSettingsBundle(userId).collect { bundle ->
                _uiState.update { state ->
                    state.copy(
                        privacySettings = bundle.privacy,
                        appearanceSettings = bundle.appearance,
                        notificationSettings = bundle.notifications,
                        contentPreferences = bundle.contentPreferences,
                        policyStatus = bundle.policyStatus
                    )
                }
            }
        }
        ticketsObserverJob = viewModelScope.launch {
            profileStore.observeProblemTickets(userId).collect { tickets ->
                _uiState.update { state ->
                    state.copy(problemTickets = tickets)
                }
            }
        }
    }

    private suspend fun resolveProfileMedia(profile: TelefamUserProfileDto) {
        val avId = profile.avatarMediaId
        if (avId != null && (avId != lastResolvedAvatarKey || _uiState.value.avatarBytes == null)) {
            val bytes = profileStore.loadDecryptedMediaBytes(avId)
            if (bytes != null) {
                lastResolvedAvatarKey = avId
                _uiState.update { state ->
                    if (state.profile?.avatarMediaId == avId) {
                        state.copy(avatarBytes = bytes)
                    } else {
                        state
                    }
                }
            }
        } else if (avId == null) {
            lastResolvedAvatarKey = null
        }

        val currentMap = _uiState.value.backgroundBytesByKey.toMutableMap()
        var changed = false
        for (bgId in profile.backgroundMediaIds) {
            if (!currentMap.containsKey(bgId)) {
                val bytes = profileStore.loadDecryptedMediaBytes(bgId)
                if (bytes != null) {
                    currentMap[bgId] = bytes
                    changed = true
                }
            }
        }
        if (changed) {
            _uiState.update { state ->
                val validIds = state.profile?.backgroundMediaIds?.toSet().orEmpty()
                state.copy(backgroundBytesByKey = currentMap.filterKeys { it in validIds })
            }
        }
    }

    fun refreshSessionIfNeeded() {
        val currentSession = _uiState.value.session ?: return
        if (currentSession.refreshToken.isBlank()) return
        val now = clockMs()
        if (now + 120_000L < currentSession.expiresAtEpochMs) return

        viewModelScope.launch {
            refreshSessionSilently(currentSession)
        }
    }

    fun syncPendingOnResume() {
        val session = _uiState.value.session ?: return
        val userId = session.userId
        viewModelScope.launch(Dispatchers.IO) {
            val latestSession = when (
                val refreshOutcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                    sessionStorage = sessionStorage,
                    authApi = authApi,
                    deviceFpHashProvider = { fingerprintProvider.getDeviceFingerprintHash() },
                    clockMs = clockMs
                )
            ) {
                is TelefamSessionRefreshOutcome.Valid -> refreshOutcome.session
                is TelefamSessionRefreshOutcome.Unauthorized -> {
                    if (networkCheck()) {
                        handleConfirmedUnauthorizedLogout(userId)
                    }
                    return@launch
                }
                TelefamSessionRefreshOutcome.TransientFailure -> session
            }
            _uiState.update { it.copy(session = latestSession) }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            signalEngine.ensureInitializedAndBackedUp(latestSession, fpHash)
            profileStore.syncPendingOperations()
            chatRepository.syncPendingChatOps()
            profileStore.refreshSettings(userId)
            chatRepository.refreshConversations(userId)
            if (_uiState.value.profile == null) {
                profileStore.pullToRefreshProfile(userId)
            }
            if (_uiState.value.activeHomeTab == TelefamHomeTab.CONTACTS) {
                loadContactsDirectory(reset = true, isPullToRefresh = false)
            }
            _uiState.value.selectedUserProfile?.let { target ->
                val res = profileStore.fetchUserProfile(userId, target.userId)
                if (res is TelefamResult.Success) {
                    applyUpdatedContact(res.data)
                    prefetchMediaIds(listOfNotNull(res.data.avatarMediaId) + res.data.backgroundMediaIds)
                }
            }
            _uiState.value.activeChatPeer?.let { activePeer ->
                chatRepository.refreshConversationMessages(
                    ownerUserId = userId,
                    peerProfile = activePeer,
                    readReceiptEnabled = _uiState.value.privacySettings.readReceipt
                )
            }
            if (!webSocketClient.isConnected.value) {
                webSocketClient.connect(latestSession.sessionToken, fpHash)
            } else {
                webSocketClient.updateCredentials(latestSession.sessionToken, fpHash)
            }
        }
    }

    fun openHomeOverlay(overlay: TelefamHomeOverlay) {
        _uiState.update { it.copy(activeHomeOverlay = overlay) }
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            profileStore.refreshSettings(userId)
            when (overlay) {
                TelefamHomeOverlay.SETTINGS_ADD_ACCOUNT -> {
                    val accounts = sessionStorage.loadSavedAccounts()
                    _uiState.update { it.copy(savedAccounts = accounts) }
                    prefetchSavedAccountAvatars(accounts)
                }
                TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS -> loadBlockedUsers()
                TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM -> profileStore.refreshProblemTickets(userId)
                else -> Unit
            }
        }
    }

    fun closeHomeOverlay() {
        _uiState.update {
            it.copy(
                activeHomeOverlay = TelefamHomeOverlay.NONE,
                settingsSearchQuery = "",
                latestSubmittedTicket = null,
                accountDataExport = null,
                deleteAccountError = null,
                deleteAccountOtpChallengeId = "",
                deleteAccountOtpMaskedTarget = ""
            )
        }
    }

    fun updateSettingsSearchQuery(query: String) {
        _uiState.update { it.copy(settingsSearchQuery = query) }
    }

    private fun startAuthenticatedChatServices(session: TelefamAuthSessionResponseDto) {
        conversationsObserverJob?.cancel()
        conversationsObserverJob = viewModelScope.launch {
            chatRepository.observeConversations(session.userId).collect { items ->
                _uiState.update { it.copy(conversations = items) }
                prefetchMediaIds(items.mapNotNull { it.peerProfile.avatarMediaId })
            }
        }

        wsEventsJob?.cancel()
        wsEventsJob = viewModelScope.launch {
            webSocketClient.events.collect { event ->
                val currentState = _uiState.value
                val ownerId = currentState.session?.userId ?: return@collect
                if (event.eventType == "TYPING") {
                    if (event.senderId == currentState.activeChatPeer?.userId) {
                        val typing = event.isTyping == true
                        _uiState.update { it.copy(isPeerTyping = typing) }
                        typingClearJob?.cancel()
                        if (typing) {
                            typingClearJob = viewModelScope.launch {
                                delay(4_000L)
                                _uiState.update { it.copy(isPeerTyping = false) }
                            }
                        }
                    }
                } else {
                    chatRepository.handleIncomingWebSocketEvent(
                        ownerUserId = ownerId,
                        event = event,
                        activeChatPeerId = if (currentState.activeHomeOverlay == TelefamHomeOverlay.INDIVIDUAL_CHAT) {
                            currentState.activeChatPeer?.userId
                        } else {
                            null
                        },
                        readReceiptEnabled = currentState.privacySettings.readReceipt
                    )
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            signalEngine.ensureInitializedAndBackedUp(session, fpHash)
            chatRepository.syncPendingChatOps()
            chatRepository.refreshConversations(session.userId)
            stickerRepository.prefetchDefaultStickersSilently(session, fpHash)
            val currentItems = _uiState.value.stickerItems
            if (currentItems.isNotEmpty()) {
                val cachedMap = stickerRepository.loadCachedBytesForItems(currentItems)
                if (cachedMap.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(stickerCachedBytesById = state.stickerCachedBytesById + cachedMap)
                    }
                }
            }
            webSocketClient.connect(session.sessionToken, fpHash)
        }
        loadStickersPage(reset = true)
    }

    fun openChatWithUser(peer: TelefamContactSummaryDto) {
        val session = _uiState.value.session ?: return
        chatMessagesObserverJob?.cancel()
        _uiState.update {
            it.copy(
                activeChatPeer = peer,
                selectedUserProfile = null,
                connectionsSheetType = null,
                activeHomeOverlay = TelefamHomeOverlay.INDIVIDUAL_CHAT,
                isPeerTyping = false,
                activeSafetyNumber = null
            )
        }
        chatMessagesObserverJob = viewModelScope.launch {
            chatRepository.observeMessages(session.userId, peer.userId).collect { msgs ->
                _uiState.update { it.copy(activeChatMessages = msgs) }
                hydrateMessageStickers(msgs)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefetchMediaIds(listOfNotNull(peer.avatarMediaId))
            chatRepository.refreshConversationMessages(
                ownerUserId = session.userId,
                peerProfile = peer,
                readReceiptEnabled = _uiState.value.privacySettings.readReceipt
            )
        }
        if (_uiState.value.stickerItems.isEmpty()) {
            loadStickersPage(reset = true)
        }
    }

    fun closeIndividualChat() {
        chatMessagesObserverJob?.cancel()
        typingClearJob?.cancel()
        _uiState.update {
            it.copy(
                activeHomeOverlay = TelefamHomeOverlay.NONE,
                activeChatPeer = null,
                activeChatMessages = emptyList(),
                activeChatMediaHistory = emptyList(),
                isPeerTyping = false
            )
        }
    }

    fun openPeerProfileFromChat() {
        val peer = _uiState.value.activeChatPeer ?: return
        _uiState.update { it.copy(activeHomeOverlay = TelefamHomeOverlay.NONE) }
        openUserProfile(peer)
    }

    fun sendTextMessage(text: String, replyTo: TelefamChatMessageItem?) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        val clean = TelefamClientProfileSanitizer.sanitizeChatMessageText(text)
        if (clean.isBlank()) return
        val replySender = replyTo?.let {
            if (it.isOutgoing) {
                _uiState.value.profile?.displayName ?: "You"
            } else {
                peer.relation.nickname?.takeIf { n -> n.isNotBlank() } ?: peer.displayName
            }
        }
        TelefamSendSoundPlayer.playSendChime()
        viewModelScope.launch(Dispatchers.IO) {
            chatRepository.sendMessageOfflineFirst(
                ownerUserId = session.userId,
                peerProfile = peer,
                payload = TelefamDecryptedChatPayloadDto(
                    text = clean,
                    contentKind = "TEXT",
                    replyToMessageId = replyTo?.messageId,
                    replyPreviewText = replyTo?.text?.take(120),
                    replySenderName = replySender
                )
            )
        }
    }

    fun sendStickerMessage(item: TelefamStickerItemDto, replyTo: TelefamChatMessageItem?) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        val replySender = replyTo?.let {
            if (it.isOutgoing) {
                _uiState.value.profile?.displayName ?: "You"
            } else {
                peer.relation.nickname?.takeIf { n -> n.isNotBlank() } ?: peer.displayName
            }
        }
        TelefamSendSoundPlayer.playSendChime()
        viewModelScope.launch(Dispatchers.IO) {
            chatRepository.sendMessageOfflineFirst(
                ownerUserId = session.userId,
                peerProfile = peer,
                payload = TelefamDecryptedChatPayloadDto(
                    text = item.emoji.ifBlank { item.title },
                    contentKind = item.category,
                    stickerId = item.stickerId,
                    stickerUrl = item.mediaUrl,
                    stickerTitle = item.title,
                    stickerEmoji = item.emoji,
                    replyToMessageId = replyTo?.messageId,
                    replyPreviewText = replyTo?.text?.take(120),
                    replySenderName = replySender
                )
            )
        }
    }

    fun sendGreetingSticker() {
        val foxSticker = TelefamStickerRepository.fallbackBuiltinStickers().first()
        sendStickerMessage(foxSticker, null)
    }

    fun retryChatMessage(message: TelefamChatMessageItem) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        TelefamSendSoundPlayer.playSendChime()
        viewModelScope.launch(Dispatchers.IO) {
            chatRepository.retryFailedMessage(session.userId, peer, message.messageId)
        }
    }

    fun updateTypingState(isTyping: Boolean) {
        val peer = _uiState.value.activeChatPeer ?: return
        if (_uiState.value.privacySettings.typingIndicators == "NOBODY") return
        webSocketClient.sendTyping(peer.userId, isTyping)
    }

    fun updateChatMute(durationSeconds: Long) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        viewModelScope.launch(Dispatchers.IO) {
            chatRepository.updateChatPreferencesOfflineFirst(
                ownerUserId = session.userId,
                peerProfile = peer,
                muteDurationSeconds = durationSeconds
            )
        }
    }

    fun updateChatDisappearing(ttlSeconds: Long) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        viewModelScope.launch(Dispatchers.IO) {
            chatRepository.updateChatPreferencesOfflineFirst(
                ownerUserId = session.userId,
                peerProfile = peer,
                disappearingTtlSeconds = ttlSeconds
            )
        }
    }

    fun openChatMediaHistory() {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        _uiState.update { it.copy(activeHomeOverlay = TelefamHomeOverlay.CHAT_MEDIA_HISTORY) }
        viewModelScope.launch(Dispatchers.IO) {
            val items = chatRepository.listMediaLinksDocsLocal(session.userId, peer.userId)
            _uiState.update { it.copy(activeChatMediaHistory = items) }
        }
    }

    fun openVerifyEncryption() {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        _uiState.update { it.copy(activeHomeOverlay = TelefamHomeOverlay.CHAT_VERIFY_ENCRYPTION) }
        viewModelScope.launch(Dispatchers.IO) {
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            val summary = signalEngine.computeSafetyNumber(session, fpHash, peer.userId)
            _uiState.update { it.copy(activeSafetyNumber = summary) }
        }
    }

    fun togglePeerVerified(verified: Boolean) {
        val session = _uiState.value.session ?: return
        val peer = _uiState.value.activeChatPeer ?: return
        val current = _uiState.value.activeSafetyNumber ?: return
        _uiState.update { it.copy(activeSafetyNumber = current.copy(isVerified = verified)) }
        viewModelScope.launch(Dispatchers.IO) {
            signalEngine.setPeerSafetyVerified(session.userId, peer.userId, current.digits60, verified)
        }
    }

    fun selectStickerCategory(category: String) {
        if (_uiState.value.stickerCategory.equals(category, ignoreCase = true) &&
            _uiState.value.stickerItems.isNotEmpty()
        ) {
            return
        }
        _uiState.update {
            it.copy(
                stickerCategory = category.uppercase(),
                stickerItems = emptyList(),
                stickerNextCursor = null,
                hasMoreStickers = false
            )
        }
        loadStickersPage(reset = true)
    }

    fun updateStickerSearchQuery(query: String) {
        _uiState.update { it.copy(stickerSearchQuery = query) }
        stickersSearchJob?.cancel()
        stickersSearchJob = viewModelScope.launch {
            delay(250L)
            loadStickersPage(reset = true)
        }
    }

    fun loadMoreStickers() {
        val s = _uiState.value
        if (s.isStickersLoading || s.isStickersLoadingMore || !s.hasMoreStickers) return
        loadStickersPage(reset = false)
    }

    fun ensureStickerPreviewBytes(item: TelefamStickerItemDto) {
        if (_uiState.value.stickerCachedBytesById.containsKey(item.stickerId)) return
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = stickerRepository.loadOrFetchStickerBytes(item) ?: return@launch
            _uiState.update { state ->
                state.copy(
                    stickerCachedBytesById = state.stickerCachedBytesById + (item.stickerId to bytes)
                )
            }
        }
    }

    private fun loadStickersPage(reset: Boolean) {
        val state = _uiState.value
        val cursor = if (reset) null else state.stickerNextCursor
        stickersLoadJob?.cancel()
        stickersLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isStickersLoading = reset,
                    isStickersLoadingMore = !reset
                )
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            val page = stickerRepository.loadCatalogPage(
                session = _uiState.value.session,
                deviceFpHash = fpHash,
                category = _uiState.value.stickerCategory,
                query = _uiState.value.stickerSearchQuery,
                cursor = cursor,
                limit = 24
            )
            val cachedMap = stickerRepository.loadCachedBytesForItems(page.items)
            _uiState.update { current ->
                val merged = if (reset) {
                    page.items
                } else {
                    (current.stickerItems + page.items).distinctBy { it.stickerId }
                }
                current.copy(
                    stickerItems = merged,
                    stickerNextCursor = page.nextCursor,
                    hasMoreStickers = page.hasMore,
                    stickerCachedBytesById = if (cachedMap.isEmpty()) {
                        current.stickerCachedBytesById
                    } else {
                        current.stickerCachedBytesById + cachedMap
                    },
                    isStickersLoading = false,
                    isStickersLoadingMore = false
                )
            }
            page.items.take(12).forEach { item ->
                if (!cachedMap.containsKey(item.stickerId)) {
                    ensureStickerPreviewBytes(item)
                }
            }
        }
    }

    private fun hydrateMessageStickers(msgs: List<TelefamChatMessageItem>) {
        val targets = msgs.mapNotNull { m ->
            val sid = m.stickerId ?: return@mapNotNull null
            val url = m.stickerUrl ?: return@mapNotNull null
            if (_uiState.value.stickerCachedBytesById.containsKey(sid)) null else (sid to url)
        }.distinctBy { it.first }
        if (targets.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = mutableMapOf<String, ByteArray>()
            for ((sid, url) in targets) {
                val bytes = stickerRepository.loadOrFetchStickerByIdAndUrl(sid, url)
                if (bytes != null) {
                    loaded[sid] = bytes
                }
            }
            if (loaded.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(stickerCachedBytesById = state.stickerCachedBytesById + loaded)
                }
            }
        }
    }

    fun updatePrivacySettings(next: TelefamPrivacySettingsDto) {
        val userId = _uiState.value.session?.userId ?: return
        val sanitized = TelefamClientProfileSanitizer.sanitizePrivacySettings(next)
        val usesContacts = listOf(
            sanitized.whoCanScreenshot,
            sanitized.onlineIndicators,
            sanitized.typingIndicators,
            sanitized.forwardMessage,
            sanitized.copyMessage,
            sanitized.saveMedia,
            sanitized.allowCalls,
            sanitized.whoCanSeeVideos,
            sanitized.whoCanSeeLikes,
            sanitized.whoCanComment,
            sanitized.whoCanSeeFollowing,
            sanitized.whoCanMention
        ).any { it == "CONTACTS" }
        val phoneVerified = _uiState.value.profile?.phoneVerified == true
        if (usesContacts && !phoneVerified) {
            _uiState.update {
                it.copy(
                    phoneVerifyForContactsDialogOpen = true,
                    phoneVerifyPendingPrivacyPatch = sanitized,
                    phoneVerifyForContactsError = null
                )
            }
            return
        }
        _uiState.update { it.copy(privacySettings = sanitized) }
        viewModelScope.launch {
            profileStore.updatePrivacyOfflineFirst(userId, sanitized)
        }
    }

    fun sendPhoneVerifyOtpForContacts(phoneDigits: String, country: TelefamCountry) {
        val session = _uiState.value.session ?: return
        val app = getApplication<Application>()
        val normalizedE164 = TelefamNativeCore.normalizeE164(country.dialCode, phoneDigits)
        if (!normalizedE164.matches(Regex("^\\+[1-9]\\d{6,14}$"))) {
            _uiState.update {
                it.copy(phoneVerifyForContactsError = app.getString(R.string.telefam_error_invalid_phone))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(phoneVerifyForContactsLoading = true, phoneVerifyForContactsError = null) }
            val activeSession = ensureSessionForSettingsCall(session)
            if (activeSession == null) {
                _uiState.update {
                    it.copy(
                        phoneVerifyForContactsLoading = false,
                        phoneVerifyForContactsError = TelefamErrorMapper.genericErrorMessage(app)
                    )
                }
                return@launch
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (
                val res = authApi.sendPhoneVerifyOtp(
                    TelefamPhoneVerifySendRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        phoneE164 = normalizedE164,
                        countryIso = country.iso2
                    )
                )
            ) {
                is TelefamResult.Success -> {
                    _uiState.update {
                        it.copy(
                            phoneVerifyForContactsLoading = false,
                            phoneVerifyForContactsChallengeId = res.data.challengeId,
                            phoneVerifyForContactsPhoneE164 = normalizedE164,
                            phoneVerifyForContactsCountryIso = country.iso2,
                            phoneVerifyForContactsError = null
                        )
                    }
                }
                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            phoneVerifyForContactsLoading = false,
                            phoneVerifyForContactsError = res.error.userMessage
                        )
                    }
                }
            }
        }
    }

    fun confirmPhoneVerifyOtpForContacts(otpCode: String) {
        val state = _uiState.value
        val session = state.session ?: return
        val app = getApplication<Application>()
        val cleanOtp = otpCode.filter { it.isDigit() }.take(6)
        if (cleanOtp.length != 6 || state.phoneVerifyForContactsChallengeId.isBlank()) {
            _uiState.update {
                it.copy(phoneVerifyForContactsError = app.getString(R.string.telefam_error_invalid_otp))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(phoneVerifyForContactsLoading = true, phoneVerifyForContactsError = null) }
            val activeSession = ensureSessionForSettingsCall(session) ?: run {
                _uiState.update {
                    it.copy(
                        phoneVerifyForContactsLoading = false,
                        phoneVerifyForContactsError = TelefamErrorMapper.genericErrorMessage(app)
                    )
                }
                return@launch
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (
                val res = authApi.confirmPhoneVerifyOtp(
                    TelefamPhoneVerifyConfirmRequestDto(
                        sessionToken = activeSession.sessionToken,
                        deviceFingerprintHash = fpHash,
                        challengeId = state.phoneVerifyForContactsChallengeId,
                        phoneE164 = state.phoneVerifyForContactsPhoneE164,
                        otpCode = cleanOtp
                    )
                )
            ) {
                is TelefamResult.Success -> {
                    val updatedProfile = res.data
                    val updatedSession = activeSession.copy(profile = updatedProfile)
                    sessionStorage.saveSession(updatedSession)
                    profileStore.seedInitialProfile(updatedSession)
                    val pendingPatch = _uiState.value.phoneVerifyPendingPrivacyPatch
                    _uiState.update {
                        it.copy(
                            session = updatedSession,
                            profile = updatedProfile,
                            savedAccounts = sessionStorage.loadSavedAccounts(),
                            phoneVerifyForContactsLoading = false,
                            phoneVerifyForContactsDialogOpen = false,
                            phoneVerifyForContactsChallengeId = "",
                            phoneVerifyForContactsPhoneE164 = "",
                            phoneVerifyForContactsError = null,
                            phoneVerifyPendingPrivacyPatch = null
                        )
                    }
                    if (pendingPatch != null) {
                        _uiState.update { it.copy(privacySettings = pendingPatch) }
                        profileStore.updatePrivacyOfflineFirst(updatedSession.userId, pendingPatch)
                    }
                }
                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            phoneVerifyForContactsLoading = false,
                            phoneVerifyForContactsError = res.error.userMessage
                        )
                    }
                }
            }
        }
    }

    fun dismissPhoneVerifyForContactsDialog() {
        _uiState.update {
            it.copy(
                phoneVerifyForContactsDialogOpen = false,
                phoneVerifyForContactsChallengeId = "",
                phoneVerifyForContactsPhoneE164 = "",
                phoneVerifyForContactsError = null,
                phoneVerifyPendingPrivacyPatch = null
            )
        }
    }

    fun selectWallpaperTheme(themeId: String) {
        val userId = _uiState.value.session?.userId ?: return
        val cleanTheme = TelefamClientProfileSanitizer.sanitizeThemeId(themeId)
        val currentBubble = _uiState.value.appearanceSettings.bubbleColorId
        _uiState.update {
            it.copy(
                appearanceSettings = it.appearanceSettings.copy(themeId = cleanTheme)
            )
        }
        viewModelScope.launch {
            profileStore.updateAppearanceOfflineFirst(userId, cleanTheme, currentBubble)
        }
    }

    fun selectBubbleColor(bubbleColorId: String) {
        val userId = _uiState.value.session?.userId ?: return
        val cleanBubble = TelefamClientProfileSanitizer.sanitizeBubbleColorId(bubbleColorId)
        val currentTheme = _uiState.value.appearanceSettings.themeId
        _uiState.update {
            it.copy(
                appearanceSettings = it.appearanceSettings.copy(bubbleColorId = cleanBubble)
            )
        }
        viewModelScope.launch {
            profileStore.updateAppearanceOfflineFirst(userId, currentTheme, cleanBubble)
        }
    }

    fun updateNotificationSettings(next: TelefamNotificationSettingsDto) {
        val userId = _uiState.value.session?.userId ?: return
        _uiState.update { it.copy(notificationSettings = next) }
        viewModelScope.launch {
            profileStore.updateNotificationsOfflineFirst(userId, next)
        }
    }

    fun updateContentPreferences(next: TelefamContentPreferencesDto) {
        val userId = _uiState.value.session?.userId ?: return
        val clean = next.copy(
            preferredLanguage = TelefamClientProfileSanitizer.sanitizePreferredLanguage(next.preferredLanguage),
            videoQuality = TelefamClientProfileSanitizer.sanitizeVideoQuality(next.videoQuality)
        )
        _uiState.update { it.copy(contentPreferences = clean) }
        viewModelScope.launch {
            profileStore.updateContentPreferencesOfflineFirst(userId, clean)
        }
    }

    fun agreeToPolicies(
        tosVersion: String = "2026.1",
        privacyVersion: String = "2026.1",
        guidelinesVersion: String = "2026.1"
    ) {
        val userId = _uiState.value.session?.userId ?: return
        val now = clockMs()
        _uiState.update {
            it.copy(
                policyStatus = TelefamPolicyStatusDto(
                    tosVersion = tosVersion,
                    privacyVersion = privacyVersion,
                    guidelinesVersion = guidelinesVersion,
                    agreed = true,
                    agreedAtEpochMs = now
                )
            )
        }
        viewModelScope.launch {
            profileStore.agreePoliciesOfflineFirst(userId, tosVersion, privacyVersion, guidelinesVersion)
        }
    }

    fun loadBlockedUsers() {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBlockedUsersLoading = true) }
            when (val res = profileStore.fetchBlockedUsers(userId)) {
                is TelefamResult.Success -> {
                    _uiState.update {
                        it.copy(
                            blockedUsers = res.data,
                            isBlockedUsersLoading = false
                        )
                    }
                    prefetchMediaIds(res.data.mapNotNull { it.avatarMediaId })
                }
                is TelefamResult.Failure -> {
                    _uiState.update { it.copy(isBlockedUsersLoading = false) }
                }
            }
        }
    }

    fun submitProblemTicket(category: String, subject: String, details: String) {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingTicket = true) }
            val created = profileStore.submitProblemTicketOfflineFirst(
                userId = userId,
                category = category,
                subject = subject,
                description = details
            )
            _uiState.update {
                it.copy(
                    isSubmittingTicket = false,
                    latestSubmittedTicket = created
                )
            }
        }
    }

    fun clearLatestTicketBanner() {
        _uiState.update { it.copy(latestSubmittedTicket = null) }
    }

    fun requestAddAnotherAccount() {
        _uiState.update { it.copy(showAddAccountLogoutPreview = true) }
    }

    fun dismissAddAccountLogoutPreview() {
        _uiState.update { it.copy(showAddAccountLogoutPreview = false) }
    }

    fun confirmAddAnotherAccount() {
        val currentTheme = _uiState.value.themeMode
        viewModelScope.launch {
            teardownActiveUserRuntimeState()
            sessionStorage.beginAddAccountFlow()
            val accounts = sessionStorage.loadSavedAccounts()
            val detected = TelefamCountryDetector.detect(getApplication())
            _uiState.value = TelefamAuthUiState(
                isInitializing = false,
                themeMode = currentTheme,
                selectedCountry = detected.country,
                suggestedCountry = detected.country,
                detectedSignals = detected.matchedSignals,
                savedAccounts = accounts,
                isAddingAccountMode = true
            )
            prefetchSavedAccountAvatars(accounts)
        }
    }

    fun cancelAddAnotherAccount() {
        val firstAccount = _uiState.value.savedAccounts.firstOrNull()
        if (firstAccount != null) {
            switchToSavedAccountDirectly(firstAccount)
        } else {
            _uiState.update { it.copy(isAddingAccountMode = false) }
        }
    }

    fun requestSwitchAccount(account: TelefamSavedAccountSummaryDto) {
        if (account.userId == _uiState.value.session?.userId) return
        _uiState.update { it.copy(accountSwitchPreviewTarget = account) }
    }

    fun dismissAccountSwitchPreview() {
        _uiState.update { it.copy(accountSwitchPreviewTarget = null) }
    }

    fun confirmSwitchAccount() {
        val target = _uiState.value.accountSwitchPreviewTarget ?: return
        switchToSavedAccountDirectly(target)
    }

    fun switchToSavedAccountDirectly(account: TelefamSavedAccountSummaryDto) {
        val currentTheme = _uiState.value.themeMode
        viewModelScope.launch {
            teardownActiveUserRuntimeState()
            val switchedSession = sessionStorage.switchActiveAccount(account.userId)
            val accounts = sessionStorage.loadSavedAccounts()
            if (switchedSession == null) {
                val detected = TelefamCountryDetector.detect(getApplication())
                _uiState.value = TelefamAuthUiState(
                    isInitializing = false,
                    themeMode = currentTheme,
                    selectedCountry = detected.country,
                    suggestedCountry = detected.country,
                    detectedSignals = detected.matchedSignals,
                    savedAccounts = accounts
                )
                return@launch
            }
            profileStore.seedInitialProfile(switchedSession)
            val detected = TelefamCountryDetector.detect(getApplication())
            _uiState.value = TelefamAuthUiState(
                isInitializing = false,
                step = TelefamAuthStep.AUTHENTICATED,
                themeMode = currentTheme,
                activeHomeTab = TelefamHomeTab.CHATS,
                selectedCountry = detected.country,
                suggestedCountry = detected.country,
                detectedSignals = detected.matchedSignals,
                session = switchedSession,
                savedAccounts = accounts,
                accountSwitchSuccessMessage = getApplication<Application>().getString(
                    R.string.telefam_account_switched_notice,
                    account.displayName
                ),
                recoveredFromDeletionNotice = switchedSession.recoveredFromDeletion
            )
            prefetchSavedAccountAvatars(accounts)
            observeActiveUserProfile(switchedSession.userId)
            val effective = refreshSessionSilently(switchedSession) ?: return@launch
            startAuthenticatedChatServices(effective)
            startProactiveSessionRefreshLoop()
            profileStore.syncPendingOperations()
            profileStore.refreshSettings(effective.userId)
            profileStore.refreshProblemTickets(effective.userId)
        }
    }

    fun removeSavedAccount(userId: String) {
        val isRemovingActive = _uiState.value.session?.userId == userId
        val currentTheme = _uiState.value.themeMode
        viewModelScope.launch {
            val savedSession = sessionStorage.getSavedSessionForUser(userId)
            if (isRemovingActive) {
                teardownActiveUserRuntimeState()
            }
            profileStore.clearProfileCache(userId)
            chatRepository.clearChatDataForUser(userId)
            if (savedSession != null && savedSession.sessionToken.isNotBlank()) {
                val fpHash = fingerprintProvider.getDeviceFingerprintHash()
                authApi.logout(
                    sessionToken = savedSession.sessionToken,
                    deviceFpHash = fpHash,
                    refreshToken = savedSession.refreshToken.takeIf { it.isNotBlank() }
                )
            }
            sessionStorage.removeSavedAccount(userId)
            val remaining = sessionStorage.loadSavedAccounts()
            if (isRemovingActive) {
                val detected = TelefamCountryDetector.detect(getApplication())
                _uiState.value = TelefamAuthUiState(
                    isInitializing = false,
                    themeMode = currentTheme,
                    selectedCountry = detected.country,
                    suggestedCountry = detected.country,
                    detectedSignals = detected.matchedSignals,
                    savedAccounts = remaining
                )
            } else {
                _uiState.update { it.copy(savedAccounts = remaining) }
            }
            prefetchSavedAccountAvatars(remaining)
        }
    }

    fun exportMyAccountData() {
        val session = _uiState.value.session ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingData = true, deleteAccountError = null) }
            val activeSession = ensureSessionForSettingsCall(session) ?: run {
                _uiState.update {
                    it.copy(
                        isExportingData = false,
                        deleteAccountError = TelefamErrorMapper.genericErrorMessage(app)
                    )
                }
                return@launch
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (val res = authApi.exportAccountData(TelefamGetSettingsRequestDto(activeSession.sessionToken, fpHash))) {
                is TelefamResult.Success -> {
                    _uiState.update { it.copy(isExportingData = false, accountDataExport = res.data) }
                }
                is TelefamResult.Failure -> {
                    _uiState.update { it.copy(isExportingData = false, deleteAccountError = res.error.userMessage) }
                }
            }
        }
    }

    fun clearAccountDataExport() {
        _uiState.update { it.copy(accountDataExport = null) }
    }

    fun sendDeleteAccountOtp() {
        val session = _uiState.value.session ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(deleteAccountLoading = true, deleteAccountError = null) }
            val activeSession = ensureSessionForSettingsCall(session) ?: run {
                _uiState.update {
                    it.copy(
                        deleteAccountLoading = false,
                        deleteAccountError = TelefamErrorMapper.genericErrorMessage(app)
                    )
                }
                return@launch
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (
                val res = authApi.sendDeleteAccountOtp(
                    TelefamDeleteOtpSendRequestDto(activeSession.sessionToken, fpHash)
                )
            ) {
                is TelefamResult.Success -> {
                    _uiState.update {
                        it.copy(
                            deleteAccountLoading = false,
                            deleteAccountOtpChallengeId = res.data.challengeId,
                            deleteAccountOtpMaskedTarget = res.data.maskedPhone,
                            deleteAccountError = null
                        )
                    }
                }
                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            deleteAccountLoading = false,
                            deleteAccountError = res.error.userMessage
                        )
                    }
                }
            }
        }
    }

    fun confirmDeleteAccountWithOtp(otpCode: String) {
        val state = _uiState.value
        val session = state.session ?: return
        val app = getApplication<Application>()
        val cleanOtp = otpCode.filter { it.isDigit() }.take(6)
        if (cleanOtp.length != 6 || state.deleteAccountOtpChallengeId.isBlank()) {
            _uiState.update {
                it.copy(deleteAccountError = app.getString(R.string.telefam_error_invalid_otp))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(deleteAccountLoading = true, deleteAccountError = null) }
            val activeSession = ensureSessionForSettingsCall(session) ?: run {
                _uiState.update {
                    it.copy(
                        deleteAccountLoading = false,
                        deleteAccountError = TelefamErrorMapper.genericErrorMessage(app)
                    )
                }
                return@launch
            }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            val res = authApi.confirmDeleteAccount(
                TelefamDeleteAccountConfirmRequestDto(
                    sessionToken = activeSession.sessionToken,
                    deviceFingerprintHash = fpHash,
                    verificationMethod = "PHONE_OTP",
                    challengeId = state.deleteAccountOtpChallengeId,
                    otpCode = cleanOtp
                )
            )
            when (res) {
                is TelefamResult.Success -> {
                    finishAccountDeletionLogout(activeSession.userId, res.data.scheduledPurgeAtEpochMs)
                }
                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(deleteAccountLoading = false, deleteAccountError = res.error.userMessage)
                    }
                }
            }
        }
    }

    fun confirmDeleteAccountWithGoogle(activity: Activity) {
        val session = _uiState.value.session ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            if (!TelefamErrorMapper.isNetworkAvailable(app)) {
                _uiState.update { it.copy(deleteAccountError = TelefamErrorMapper.noInternetMessage(app)) }
                return@launch
            }
            _uiState.update { it.copy(deleteAccountLoading = true, deleteAccountError = null) }
            when (val cred = googleSignInHelper.requestGoogleIdToken(activity)) {
                is TelefamGoogleCredentialResult.Success -> {
                    val activeSession = ensureSessionForSettingsCall(session) ?: run {
                        _uiState.update {
                            it.copy(
                                deleteAccountLoading = false,
                                deleteAccountError = TelefamErrorMapper.genericErrorMessage(app)
                            )
                        }
                        return@launch
                    }
                    val fpHash = fingerprintProvider.getDeviceFingerprintHash()
                    when (
                        val res = authApi.confirmDeleteAccount(
                            TelefamDeleteAccountConfirmRequestDto(
                                sessionToken = activeSession.sessionToken,
                                deviceFingerprintHash = fpHash,
                                verificationMethod = "GOOGLE",
                                googleIdToken = cred.idToken
                            )
                        )
                    ) {
                        is TelefamResult.Success -> {
                            finishAccountDeletionLogout(activeSession.userId, res.data.scheduledPurgeAtEpochMs)
                        }
                        is TelefamResult.Failure -> {
                            _uiState.update {
                                it.copy(deleteAccountLoading = false, deleteAccountError = res.error.userMessage)
                            }
                        }
                    }
                }
                TelefamGoogleCredentialResult.Cancelled -> {
                    _uiState.update { it.copy(deleteAccountLoading = false) }
                }
                TelefamGoogleCredentialResult.UnavailableOrFailed -> {
                    _uiState.update {
                        it.copy(
                            deleteAccountLoading = false,
                            deleteAccountError = TelefamErrorMapper.genericErrorMessage(app)
                        )
                    }
                }
            }
        }
    }

    private suspend fun finishAccountDeletionLogout(userId: String, permanentDeleteAtEpochMs: Long) {
        val currentTheme = _uiState.value.themeMode
        teardownActiveUserRuntimeState()
        profileStore.clearProfileCache(userId)
        chatRepository.clearChatDataForUser(userId)
        sessionStorage.removeSavedAccount(userId)
        val remaining = sessionStorage.loadSavedAccounts()
        val detected = TelefamCountryDetector.detect(getApplication())
        _uiState.value = TelefamAuthUiState(
            isInitializing = false,
            themeMode = currentTheme,
            selectedCountry = detected.country,
            suggestedCountry = detected.country,
            detectedSignals = detected.matchedSignals,
            savedAccounts = remaining,
            accountDeletionScheduledUntilMs = permanentDeleteAtEpochMs
        )
    }

    fun dismissAccountNotices() {
        _uiState.update {
            it.copy(
                recoveredFromDeletionNotice = false,
                accountDeletionScheduledUntilMs = null,
                accountSwitchSuccessMessage = null
            )
        }
    }

    private suspend fun ensureSessionForSettingsCall(current: TelefamAuthSessionResponseDto): TelefamAuthSessionResponseDto? {
        return when (
            val outcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                sessionStorage = sessionStorage,
                authApi = authApi,
                deviceFpHashProvider = { fingerprintProvider.getDeviceFingerprintHash() },
                clockMs = clockMs
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> outcome.session
            else -> current.takeIf { it.sessionToken.isNotBlank() }
        }
    }

    private fun prefetchSavedAccountAvatars(accounts: List<TelefamSavedAccountSummaryDto>) {
        val ids = accounts.mapNotNull { it.avatarMediaId }.distinct()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            prefetchMediaIds(ids)
        }
    }

    private fun teardownActiveUserRuntimeState() {
        proactiveRefreshJob?.cancel()
        profileObserverJob?.cancel()
        settingsObserverJob?.cancel()
        ticketsObserverJob?.cancel()
        conversationsObserverJob?.cancel()
        chatMessagesObserverJob?.cancel()
        wsEventsJob?.cancel()
        typingClearJob?.cancel()
        contactsSearchJob?.cancel()
        contactsLoadJob?.cancel()
        webSocketClient.disconnect()
        tickerJob?.cancel()
    }

    fun pullToRefreshProfile() {
        val userId = _uiState.value.session?.userId ?: return
        if (_uiState.value.isProfileRefreshing) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isProfileRefreshing = true, profileMessage = null) }
            when (val res = profileStore.pullToRefreshProfile(userId)) {
                is TelefamResult.Success -> {
                    _uiState.update { it.copy(isProfileRefreshing = false) }
                }

                is TelefamResult.Failure -> {
                    val msg = when (res.error) {
                        is TelefamApiFailure.NoInternet -> TelefamErrorMapper.noInternetMessage(app)
                        else -> TelefamErrorMapper.genericErrorMessage(app)
                    }
                    _uiState.update { it.copy(isProfileRefreshing = false, profileMessage = msg) }
                }
            }
        }
    }

    fun clearProfileMessage() {
        _uiState.update { it.copy(profileMessage = null) }
    }

    fun saveProfileEdits(
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?,
        backgroundMediaIds: List<String>? = null,
        removeAvatar: Boolean = false
    ) {
        val userId = _uiState.value.session?.userId ?: return
        val app = getApplication<Application>()
        val cleanUsername = TelefamClientProfileSanitizer.sanitizeUsernameDraft(username)
        if (!TelefamClientProfileSanitizer.isValidUsername(cleanUsername)) {
            _uiState.update {
                it.copy(profileMessage = app.getString(R.string.telefam_error_invalid_username))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isProfileSaving = true, profileMessage = null) }
            profileStore.updateProfileOfflineFirst(
                userId = userId,
                displayName = displayName,
                username = cleanUsername,
                bio = bio,
                gender = gender,
                countryIso = countryIso,
                backgroundMediaIds = backgroundMediaIds,
                removeAvatar = removeAvatar
            )
            _uiState.update { it.copy(isProfileSaving = false) }
        }
    }

    fun stageCroppedAvatar(processed: TelefamProcessedUploadImage) {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProfileSaving = true,
                    avatarBytes = processed.jpegBytes,
                    profileMessage = null
                )
            }
            profileStore.stageMediaOfflineFirst(
                userId = userId,
                mediaType = "AVATAR",
                slotIndex = 0,
                processed = processed
            )
            _uiState.update { it.copy(isProfileSaving = false) }
        }
    }

    fun stageCroppedBackground(slotIndex: Int, processed: TelefamProcessedUploadImage) {
        val userId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProfileSaving = true, profileMessage = null) }
            profileStore.stageMediaOfflineFirst(
                userId = userId,
                mediaType = "BACKGROUND",
                slotIndex = slotIndex,
                processed = processed
            )
            _uiState.update { it.copy(isProfileSaving = false) }
        }
    }

    fun removeBackgroundAt(index: Int) {
        val userId = _uiState.value.session?.userId ?: return
        val current = _uiState.value.profile ?: return
        if (index !in current.backgroundMediaIds.indices) return
        val nextIds = current.backgroundMediaIds.toMutableList().apply { removeAt(index) }
        viewModelScope.launch {
            _uiState.update { it.copy(isProfileSaving = true, profileMessage = null) }
            profileStore.updateProfileOfflineFirst(
                userId = userId,
                displayName = current.displayName,
                username = current.username,
                bio = current.bio,
                gender = current.gender,
                countryIso = current.countryIso,
                backgroundMediaIds = nextIds,
                removeAvatar = false
            )
            _uiState.update { it.copy(isProfileSaving = false) }
        }
    }

    private suspend fun refreshSessionSilently(
        currentSession: TelefamAuthSessionResponseDto
    ): TelefamAuthSessionResponseDto? {
        if (currentSession.refreshToken.isBlank()) return currentSession
        return when (
            val outcome = TelefamSessionRefreshCoordinator.ensureValidAccessToken(
                sessionStorage = sessionStorage,
                authApi = authApi,
                deviceFpHashProvider = { fingerprintProvider.getDeviceFingerprintHash() },
                clockMs = clockMs
            )
        ) {
            is TelefamSessionRefreshOutcome.Valid -> {
                _uiState.update { it.copy(session = outcome.session) }
                val fpHash = fingerprintProvider.getDeviceFingerprintHash()
                webSocketClient.updateCredentials(outcome.session.sessionToken, fpHash)
                outcome.session
            }
            is TelefamSessionRefreshOutcome.Unauthorized -> {
                handleConfirmedUnauthorizedLogout(currentSession.userId)
                null
            }
            TelefamSessionRefreshOutcome.TransientFailure -> {
                // Offline or transient failure: preserve encrypted offline session
                currentSession
            }
        }
    }

    private suspend fun handleConfirmedUnauthorizedLogout(userId: String) {
        teardownActiveUserRuntimeState()
        profileStore.clearProfileCache(userId)
        chatRepository.clearChatDataForUser(userId)
        sessionStorage.clearSession()
        val remaining = sessionStorage.loadSavedAccounts()
        val detected = TelefamCountryDetector.detect(getApplication())
        _uiState.update { state ->
            TelefamAuthUiState(
                isInitializing = false,
                themeMode = state.themeMode,
                selectedCountry = detected.country,
                suggestedCountry = detected.country,
                detectedSignals = detected.matchedSignals,
                savedAccounts = remaining
            )
        }
    }

    fun toggleThemeMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) TelefamThemeMode.LIGHT else TelefamThemeMode.DARK
        _uiState.update { it.copy(themeMode = next) }
        viewModelScope.launch {
            sessionStorage.saveThemeMode(next)
        }
    }

    fun selectHomeTab(tab: TelefamHomeTab) {
        _uiState.update { it.copy(activeHomeTab = tab) }
        if (tab == TelefamHomeTab.CONTACTS && _uiState.value.contactsItems.isEmpty()) {
            loadContactsDirectory(reset = true, isPullToRefresh = false)
        }
    }

    fun selectContactsTab(tab: TelefamContactsTab) {
        if (_uiState.value.contactsTab == tab && _uiState.value.contactsItems.isNotEmpty()) return
        _uiState.update {
            it.copy(
                contactsTab = tab,
                contactsItems = emptyList(),
                contactsNextCursor = null,
                hasMoreContacts = false
            )
        }
        loadContactsDirectory(reset = true, isPullToRefresh = false)
    }

    fun updateContactsSearchQuery(query: String) {
        _uiState.update { it.copy(contactsSearchQuery = query) }
        contactsSearchJob?.cancel()
        contactsSearchJob = viewModelScope.launch {
            delay(280L)
            loadContactsDirectory(reset = true, isPullToRefresh = false)
        }
    }

    fun refreshContacts() {
        loadContactsDirectory(reset = true, isPullToRefresh = true)
    }

    fun loadMoreContacts() {
        val state = _uiState.value
        if (state.isContactsInitialLoading || state.isContactsLoadingMore || !state.hasMoreContacts) return
        loadContactsDirectory(reset = false, isPullToRefresh = false)
    }

    private fun loadContactsDirectory(reset: Boolean, isPullToRefresh: Boolean) {
        val viewerId = _uiState.value.session?.userId ?: return
        val tab = _uiState.value.contactsTab
        val query = _uiState.value.contactsSearchQuery
        val cursor = if (reset) null else _uiState.value.contactsNextCursor

        contactsLoadJob?.cancel()
        contactsLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isContactsInitialLoading = reset && !isPullToRefresh && it.contactsItems.isEmpty(),
                    isContactsRefreshing = isPullToRefresh,
                    isContactsLoadingMore = !reset
                )
            }
            if (isPullToRefresh) {
                profileStore.syncPendingOperations()
            }
            when (
                val res = profileStore.fetchContactsDirectory(
                    viewerUserId = viewerId,
                    tab = tab.wireValue,
                    targetUserId = null,
                    query = query,
                    cursor = cursor,
                    limit = 20
                )
            ) {
                is TelefamResult.Success -> {
                    val merged = if (reset) {
                        res.data.items
                    } else {
                        (_uiState.value.contactsItems + res.data.items).distinctBy { it.userId }
                    }
                    _uiState.update {
                        it.copy(
                            contactsItems = merged,
                            contactsNextCursor = res.data.nextCursor,
                            hasMoreContacts = res.data.hasMore,
                            isContactsInitialLoading = false,
                            isContactsRefreshing = false,
                            isContactsLoadingMore = false
                        )
                    }
                    prefetchMediaIds(merged.mapNotNull { it.avatarMediaId })
                }

                is TelefamResult.Failure -> {
                    val app = getApplication<Application>()
                    val msg = when (res.error) {
                        is TelefamApiFailure.NoInternet -> TelefamErrorMapper.noInternetMessage(app)
                        else -> TelefamErrorMapper.genericErrorMessage(app)
                    }
                    _uiState.update {
                        it.copy(
                            isContactsInitialLoading = false,
                            isContactsRefreshing = false,
                            isContactsLoadingMore = false,
                            profileMessage = if (isPullToRefresh) msg else it.profileMessage
                        )
                    }
                }
            }
        }
    }

    fun openUserProfile(contact: TelefamContactSummaryDto) {
        val viewerId = _uiState.value.session?.userId ?: return
        _uiState.update {
            it.copy(
                selectedUserProfile = contact,
                connectionsSheetType = null,
                isUserProfileRefreshing = false
            )
        }
        viewModelScope.launch {
            prefetchMediaIds(listOfNotNull(contact.avatarMediaId) + contact.backgroundMediaIds)
            when (val res = profileStore.fetchUserProfile(viewerId, contact.userId)) {
                is TelefamResult.Success -> {
                    applyUpdatedContact(res.data)
                    prefetchMediaIds(listOfNotNull(res.data.avatarMediaId) + res.data.backgroundMediaIds)
                }
                is TelefamResult.Failure -> Unit
            }
        }
    }

    fun closeUserProfile() {
        _uiState.update {
            it.copy(
                selectedUserProfile = null,
                connectionsSheetType = null,
                connectionsItems = emptyList()
            )
        }
    }

    fun refreshSelectedUserProfile() {
        val viewerId = _uiState.value.session?.userId ?: return
        val targetId = _uiState.value.selectedUserProfile?.userId ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isUserProfileRefreshing = true) }
            profileStore.syncPendingOperations()
            when (val res = profileStore.fetchUserProfile(viewerId, targetId)) {
                is TelefamResult.Success -> {
                    applyUpdatedContact(res.data)
                    prefetchMediaIds(listOfNotNull(res.data.avatarMediaId) + res.data.backgroundMediaIds)
                    _uiState.update { it.copy(isUserProfileRefreshing = false) }
                }
                is TelefamResult.Failure -> {
                    val msg = when (res.error) {
                        is TelefamApiFailure.NoInternet -> TelefamErrorMapper.noInternetMessage(app)
                        else -> TelefamErrorMapper.genericErrorMessage(app)
                    }
                    _uiState.update { it.copy(isUserProfileRefreshing = false, profileMessage = msg) }
                }
            }
        }
    }

    fun toggleFollowUser(targetUserId: String, follow: Boolean) {
        val viewerId = _uiState.value.session?.userId ?: return
        val app = getApplication<Application>()
        viewModelScope.launch {
            when (val res = profileStore.toggleFollowOfflineFirst(viewerId, targetUserId, follow)) {
                is TelefamResult.Success -> {
                    applyFollowActionResult(res.data)
                }
                is TelefamResult.Failure -> {
                    val msg = when (res.error) {
                        is TelefamApiFailure.NoInternet -> TelefamErrorMapper.noInternetMessage(app)
                        else -> TelefamErrorMapper.genericErrorMessage(app)
                    }
                    _uiState.update { it.copy(profileMessage = msg) }
                }
            }
        }
    }

    fun openConnectionsSheet(targetUserId: String, type: TelefamConnectionsListType) {
        _uiState.update {
            it.copy(
                connectionsSheetType = type,
                connectionsTargetUserId = targetUserId,
                connectionsItems = emptyList(),
                connectionsNextCursor = null,
                hasMoreConnections = false,
                isConnectionsLoading = true
            )
        }
        loadConnectionsPage(reset = true)
    }

    fun dismissConnectionsSheet() {
        _uiState.update {
            it.copy(
                connectionsSheetType = null,
                connectionsItems = emptyList(),
                connectionsNextCursor = null,
                hasMoreConnections = false
            )
        }
    }

    fun loadMoreConnections() {
        val state = _uiState.value
        if (state.isConnectionsLoading || state.isConnectionsLoadingMore || !state.hasMoreConnections) return
        loadConnectionsPage(reset = false)
    }

    private fun loadConnectionsPage(reset: Boolean) {
        val viewerId = _uiState.value.session?.userId ?: return
        val type = _uiState.value.connectionsSheetType ?: return
        val targetId = _uiState.value.connectionsTargetUserId ?: return
        val cursor = if (reset) null else _uiState.value.connectionsNextCursor
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isConnectionsLoading = reset,
                    isConnectionsLoadingMore = !reset
                )
            }
            when (
                val res = profileStore.fetchContactsDirectory(
                    viewerUserId = viewerId,
                    tab = type.wireValue,
                    targetUserId = targetId,
                    query = "",
                    cursor = cursor,
                    limit = 20
                )
            ) {
                is TelefamResult.Success -> {
                    val merged = if (reset) {
                        res.data.items
                    } else {
                        (_uiState.value.connectionsItems + res.data.items).distinctBy { it.userId }
                    }
                    _uiState.update {
                        it.copy(
                            connectionsItems = merged,
                            connectionsNextCursor = res.data.nextCursor,
                            hasMoreConnections = res.data.hasMore,
                            isConnectionsLoading = false,
                            isConnectionsLoadingMore = false
                        )
                    }
                    prefetchMediaIds(merged.mapNotNull { it.avatarMediaId })
                }
                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isConnectionsLoading = false,
                            isConnectionsLoadingMore = false
                        )
                    }
                }
            }
        }
    }

    fun setContactNickname(targetUserId: String, rawNickname: String) {
        val viewerId = _uiState.value.session?.userId ?: return
        val cleanNickname = TelefamClientProfileSanitizer.sanitizeNickname(rawNickname)
        viewModelScope.launch {
            profileStore.setNicknameOfflineFirst(viewerId, targetUserId, cleanNickname)
            _uiState.update { state ->
                val patch: (TelefamContactSummaryDto) -> TelefamContactSummaryDto = { item ->
                    if (item.userId == targetUserId) {
                        item.copy(relation = item.relation.copy(nickname = cleanNickname.takeIf { it.isNotBlank() }))
                    } else {
                        item
                    }
                }
                state.copy(
                    contactsItems = state.contactsItems.map(patch),
                    connectionsItems = state.connectionsItems.map(patch),
                    selectedUserProfile = state.selectedUserProfile?.let(patch)
                )
            }
        }
    }

    fun blockUser(targetUserId: String, block: Boolean) {
        val viewerId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            when (val res = profileStore.setBlockOfflineFirst(viewerId, targetUserId, block)) {
                is TelefamResult.Success -> {
                    applyBlockResult(res.data, block)
                }
                is TelefamResult.Failure -> Unit
            }
        }
    }

    fun submitUserReport(targetUserId: String, reasonCode: String, details: String) {
        val viewerId = _uiState.value.session?.userId ?: return
        viewModelScope.launch {
            profileStore.submitReportOfflineFirst(viewerId, targetUserId, reasonCode, details)
        }
    }

    private fun applyFollowActionResult(result: TelefamFollowActionResponseDto) {
        applyUpdatedContact(result.targetProfile)
        _uiState.update { it.copy(profile = result.ownerProfile) }
    }

    private fun applyBlockResult(result: TelefamBlockUserResponseDto, blocked: Boolean) {
        _uiState.update { state ->
            val updatedList = if (blocked) {
                state.contactsItems.filterNot { it.userId == result.targetProfile.userId }
            } else {
                state.contactsItems.map { if (it.userId == result.targetProfile.userId) result.targetProfile else it }
            }
            val updatedConnections = if (blocked) {
                state.connectionsItems.filterNot { it.userId == result.targetProfile.userId }
            } else {
                state.connectionsItems.map { if (it.userId == result.targetProfile.userId) result.targetProfile else it }
            }
            val updatedBlocked = if (blocked) {
                (listOf(result.targetProfile) + state.blockedUsers.filterNot { it.userId == result.targetProfile.userId })
            } else {
                state.blockedUsers.filterNot { it.userId == result.targetProfile.userId }
            }
            state.copy(
                contactsItems = updatedList,
                connectionsItems = updatedConnections,
                blockedUsers = updatedBlocked,
                selectedUserProfile = if (blocked && state.selectedUserProfile?.userId == result.targetProfile.userId) {
                    null
                } else {
                    state.selectedUserProfile
                },
                activeChatPeer = if (state.activeChatPeer?.userId == result.targetProfile.userId) {
                    result.targetProfile
                } else {
                    state.activeChatPeer
                },
                profile = result.ownerProfile
            )
        }
    }

    private fun applyUpdatedContact(updated: TelefamContactSummaryDto) {
        _uiState.update { state ->
            state.copy(
                contactsItems = state.contactsItems.map { if (it.userId == updated.userId) updated else it },
                connectionsItems = state.connectionsItems.map { if (it.userId == updated.userId) updated else it },
                selectedUserProfile = if (state.selectedUserProfile?.userId == updated.userId) updated else state.selectedUserProfile,
                activeChatPeer = if (state.activeChatPeer?.userId == updated.userId) updated else state.activeChatPeer
            )
        }
    }

    private suspend fun prefetchMediaIds(mediaIds: List<String>) {
        val distinct = mediaIds.distinct().filter { it.isNotBlank() && !_uiState.value.contactMediaBytesById.containsKey(it) }
        if (distinct.isEmpty()) return
        val downloaded = mutableMapOf<String, ByteArray>()
        for (id in distinct) {
            val bytes = profileStore.loadDecryptedMediaBytes(id)
            if (bytes != null) {
                downloaded[id] = bytes
            }
        }
        if (downloaded.isNotEmpty()) {
            _uiState.update { state ->
                state.copy(contactMediaBytesById = state.contactMediaBytesById + downloaded)
            }
        }
    }

    fun selectCountry(country: TelefamCountry) {
        _uiState.update { it.copy(selectedCountry = country, errorMessage = null) }
    }

    fun updatePhoneInput(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(phoneInput = digitsOnly, errorMessage = null) }
    }

    fun updateOtpCode(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digitsOnly, errorMessage = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun returnToPhoneEntry() {
        tickerJob?.cancel()
        _uiState.update {
            it.copy(
                step = TelefamAuthStep.PHONE_ENTRY,
                otpCode = "",
                errorMessage = null,
                isLoading = false
            )
        }
    }

    fun sendOtp() {
        val state = _uiState.value
        val app = getApplication<Application>()
        val normalizedE164 = TelefamNativeCore.normalizeE164(
            state.selectedCountry.dialCode,
            state.phoneInput
        )
        if (!normalizedE164.matches(Regex("^\\+[1-9]\\d{6,14}$"))) {
            _uiState.update {
                it.copy(errorMessage = app.getString(R.string.telefam_error_invalid_phone))
            }
            return
        }

        val displayPhone = formatPhoneForDisplay(state.selectedCountry.dialCode, state.phoneInput)
        requestOtpInternal(
            phoneE164 = normalizedE164,
            countryIso = state.selectedCountry.iso2,
            displayPhone = displayPhone,
            isResend = false
        )
    }

    fun resendOtp() {
        val state = _uiState.value
        if (state.cooldownRemainingSeconds > 0L || state.isLoading) return
        val phoneE164 = state.activePhoneE164
        if (phoneE164.isBlank()) return

        requestOtpInternal(
            phoneE164 = phoneE164,
            countryIso = state.selectedCountry.iso2,
            displayPhone = state.formattedDisplayPhone,
            isResend = true
        )
    }

    private fun requestOtpInternal(
        phoneE164: String,
        countryIso: String,
        displayPhone: String,
        isResend: Boolean
    ) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val persisted = cooldownStore.load(phoneE164)
            val nowMs = clockMs()
            if (persisted != null && nowMs < persisted.cooldownUntilEpochMs && isResend) {
                val remaining = ((persisted.cooldownUntilEpochMs - nowMs) + 999L) / 1000L
                startCooldownTicker(remaining, persisted.currentTierSeconds, persisted.sendAttemptCount)
                return@launch
            }

            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (val result = authApi.sendOtp(phoneE164, countryIso, fpHash)) {
                is TelefamResult.Success -> {
                    val data = result.data
                    val cooldownSec = TelefamNativeCore.cooldownSecondsForAttempt(data.sendAttemptCount)
                        .coerceAtLeast(data.cooldownSeconds)
                    cooldownStore.save(
                        phoneE164 = phoneE164,
                        sendAttemptCount = data.sendAttemptCount,
                        cooldownUntilEpochMs = data.cooldownUntilEpochMs,
                        currentTierSeconds = cooldownSec
                    )
                    _uiState.update {
                        it.copy(
                            step = TelefamAuthStep.OTP_ENTRY,
                            activePhoneE164 = phoneE164,
                            formattedDisplayPhone = displayPhone,
                            challengeId = data.challengeId,
                            otpCode = "",
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    startCooldownTicker(
                        initialSeconds = cooldownSec,
                        tierSeconds = cooldownSec,
                        attemptCount = data.sendAttemptCount
                    )
                }

                is TelefamResult.Failure -> {
                    when (val err = result.error) {
                        is TelefamApiFailure.CooldownActive -> {
                            cooldownStore.save(
                                phoneE164 = phoneE164,
                                sendAttemptCount = err.attemptCount,
                                cooldownUntilEpochMs = clockMs() + (err.remainingSeconds * 1000L),
                                currentTierSeconds = TelefamNativeCore.cooldownSecondsForAttempt(err.attemptCount)
                            )
                            _uiState.update {
                                it.copy(
                                    step = TelefamAuthStep.OTP_ENTRY,
                                    activePhoneE164 = phoneE164,
                                    formattedDisplayPhone = displayPhone,
                                    isLoading = false,
                                    errorMessage = null
                                )
                            }
                            startCooldownTicker(
                                initialSeconds = err.remainingSeconds,
                                tierSeconds = TelefamNativeCore.cooldownSecondsForAttempt(err.attemptCount),
                                attemptCount = err.attemptCount
                            )
                        }

                        is TelefamApiFailure.NoInternet -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = TelefamErrorMapper.noInternetMessage(app)
                                )
                            }
                        }

                        is TelefamApiFailure.Unauthorized,
                        is TelefamApiFailure.ServerCode,
                        is TelefamApiFailure.GenericError -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = TelefamErrorMapper.genericErrorMessage(app)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun verifyOtp() {
        val state = _uiState.value
        val app = getApplication<Application>()
        if (state.otpCode.length != 6 || !state.otpCode.all { it.isDigit() }) {
            _uiState.update {
                it.copy(errorMessage = app.getString(R.string.telefam_error_invalid_otp))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val fpHash = fingerprintProvider.getDeviceFingerprintHash()
            when (
                val result = authApi.verifyOtp(
                    challengeId = state.challengeId,
                    phoneE164 = state.activePhoneE164,
                    otpCode = state.otpCode,
                    deviceFpHash = fpHash
                )
            ) {
                is TelefamResult.Success -> {
                    teardownActiveUserRuntimeState()
                    cooldownStore.clear()
                    sessionStorage.saveSession(result.data)
                    profileStore.seedInitialProfile(result.data)
                    val accounts = sessionStorage.loadSavedAccounts()
                    val currentTheme = _uiState.value.themeMode
                    val detected = TelefamCountryDetector.detect(getApplication())
                    _uiState.value = TelefamAuthUiState(
                        isInitializing = false,
                        step = TelefamAuthStep.AUTHENTICATED,
                        themeMode = currentTheme,
                        activeHomeTab = TelefamHomeTab.CHATS,
                        selectedCountry = detected.country,
                        suggestedCountry = detected.country,
                        detectedSignals = detected.matchedSignals,
                        session = result.data,
                        savedAccounts = accounts,
                        recoveredFromDeletionNotice = result.data.recoveredFromDeletion
                    )
                    observeActiveUserProfile(result.data.userId)
                    startAuthenticatedChatServices(result.data)
                    startProactiveSessionRefreshLoop()
                    profileStore.refreshSettings(result.data.userId)
                    profileStore.refreshProblemTickets(result.data.userId)
                    prefetchSavedAccountAvatars(accounts)
                }

                is TelefamResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.error.userMessage
                        )
                    }
                }
            }
        }
    }

    fun continueWithGoogle(activity: Activity) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            if (!TelefamErrorMapper.isNetworkAvailable(app)) {
                _uiState.update {
                    it.copy(errorMessage = TelefamErrorMapper.noInternetMessage(app))
                }
                return@launch
            }
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val credResult = googleSignInHelper.requestGoogleIdToken(activity)) {
                is TelefamGoogleCredentialResult.Success -> {
                    val fpHash = fingerprintProvider.getDeviceFingerprintHash()
                    when (val apiRes = authApi.authenticateWithGoogle(credResult.idToken, fpHash)) {
                        is TelefamResult.Success -> {
                            teardownActiveUserRuntimeState()
                            sessionStorage.saveSession(apiRes.data)
                            profileStore.seedInitialProfile(apiRes.data)
                            val accounts = sessionStorage.loadSavedAccounts()
                            val currentTheme = _uiState.value.themeMode
                            val detected = TelefamCountryDetector.detect(app)
                            _uiState.value = TelefamAuthUiState(
                                isInitializing = false,
                                step = TelefamAuthStep.AUTHENTICATED,
                                themeMode = currentTheme,
                                activeHomeTab = TelefamHomeTab.CHATS,
                                selectedCountry = detected.country,
                                suggestedCountry = detected.country,
                                detectedSignals = detected.matchedSignals,
                                session = apiRes.data,
                                savedAccounts = accounts,
                                recoveredFromDeletionNotice = apiRes.data.recoveredFromDeletion
                            )
                            observeActiveUserProfile(apiRes.data.userId)
                            startAuthenticatedChatServices(apiRes.data)
                            startProactiveSessionRefreshLoop()
                            profileStore.refreshSettings(apiRes.data.userId)
                            profileStore.refreshProblemTickets(apiRes.data.userId)
                            prefetchSavedAccountAvatars(accounts)
                        }

                        is TelefamResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = apiRes.error.userMessage
                                )
                            }
                        }
                    }
                }

                TelefamGoogleCredentialResult.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }

                TelefamGoogleCredentialResult.UnavailableOrFailed -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = TelefamErrorMapper.genericErrorMessage(app)
                        )
                    }
                }
            }
        }
    }

    fun signOut() {
        val currentSession = _uiState.value.session
        val currentTheme = _uiState.value.themeMode
        viewModelScope.launch {
            teardownActiveUserRuntimeState()
            if (currentSession != null) {
                profileStore.clearProfileCache(currentSession.userId)
                chatRepository.clearChatDataForUser(currentSession.userId)
            }
            if (currentSession != null && currentSession.sessionToken.isNotBlank()) {
                val fpHash = fingerprintProvider.getDeviceFingerprintHash()
                authApi.logout(
                    sessionToken = currentSession.sessionToken,
                    deviceFpHash = fpHash,
                    refreshToken = currentSession.refreshToken.takeIf { it.isNotBlank() }
                )
            }
            sessionStorage.clearSession()
            val remaining = sessionStorage.loadSavedAccounts()
            val detected = TelefamCountryDetector.detect(getApplication())
            _uiState.value = TelefamAuthUiState(
                isInitializing = false,
                themeMode = currentTheme,
                selectedCountry = detected.country,
                suggestedCountry = detected.country,
                detectedSignals = detected.matchedSignals,
                savedAccounts = remaining
            )
            prefetchSavedAccountAvatars(remaining)
        }
    }

    private fun startCooldownTicker(
        initialSeconds: Long,
        tierSeconds: Long,
        attemptCount: Int
    ) {
        tickerJob?.cancel()
        _uiState.update {
            it.copy(
                cooldownRemainingSeconds = initialSeconds.coerceAtLeast(0L),
                currentTierSeconds = tierSeconds,
                sendAttemptCount = attemptCount
            )
        }
        if (initialSeconds <= 0L) return

        tickerJob = viewModelScope.launch {
            var remaining = initialSeconds
            while (remaining > 0L) {
                delay(1000L)
                remaining -= 1L
                _uiState.update { it.copy(cooldownRemainingSeconds = remaining) }
            }
        }
    }

    private fun formatPhoneForDisplay(dialCode: String, nationalInput: String): String {
        val cleanNat = nationalInput.filter { it.isDigit() }.trimStart('0')
        return if (cleanNat.length >= 6) {
            val part1 = cleanNat.take(3)
            val part2 = cleanNat.drop(3)
            "$dialCode $part1 $part2"
        } else {
            "$dialCode $cleanNat"
        }
    }

    override fun onCleared() {
        super.onCleared()
        sessionUpdatesJob?.cancel()
        networkCallback?.let { cb ->
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        teardownActiveUserRuntimeState()
        stickersSearchJob?.cancel()
        stickersLoadJob?.cancel()
    }

    companion object {
        fun formatDuration(seconds: Long): String {
            val safe = seconds.coerceAtLeast(0L)
            val hours = safe / 3600L
            val minutes = (safe % 3600L) / 60L
            val secs = safe % 60L
            return if (hours > 0L) {
                "%02d:%02d:%02d".format(hours, minutes, secs)
            } else {
                "%02d:%02d".format(minutes, secs)
            }
        }
    }
}
