package com.telefam.tele.app.ui.home

import android.app.Activity
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamAccountDataExportDto
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamChatDeliveryState
import com.telefam.tele.app.data.TelefamChatMessageItem
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContentPreferencesDto
import com.telefam.tele.app.data.TelefamConversationUiItem
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamNotificationSettingsDto
import com.telefam.tele.app.data.TelefamPolicyStatusDto
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamProblemTicketDto
import com.telefam.tele.app.data.TelefamProcessedUploadImage
import com.telefam.tele.app.data.TelefamSafetyNumberSummary
import com.telefam.tele.app.data.TelefamSavedAccountSummaryDto
import com.telefam.tele.app.data.TelefamStickerItemDto
import com.telefam.tele.app.data.TelefamThemesCatalog
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.ui.auth.TelefamConnectionsListType
import com.telefam.tele.app.ui.auth.TelefamContactsTab
import com.telefam.tele.app.ui.auth.TelefamHomeOverlay
import com.telefam.tele.app.ui.auth.TelefamHomeTab
import com.telefam.tele.app.ui.chat.TelefamIndividualChatScreen
import com.telefam.tele.app.ui.chat.TelefamMediaHistoryScreen
import com.telefam.tele.app.ui.chat.TelefamVerifyEncryptionScreen
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.contacts.TelefamContactsScreen
import com.telefam.tele.app.ui.contacts.TelefamUserProfileScreen
import com.telefam.tele.app.ui.profile.TelefamProfileScreen
import com.telefam.tele.app.ui.settings.TelefamAboutScreen
import com.telefam.tele.app.ui.settings.TelefamAccountPrivacyScreen
import com.telefam.tele.app.ui.settings.TelefamAddAccountScreen
import com.telefam.tele.app.ui.settings.TelefamBlockedAccountsScreen
import com.telefam.tele.app.ui.settings.TelefamContentPreferencesScreen
import com.telefam.tele.app.ui.settings.TelefamDeleteAccountScreen
import com.telefam.tele.app.ui.settings.TelefamHelpSupportScreen
import com.telefam.tele.app.ui.settings.TelefamInteractionPrivacyScreen
import com.telefam.tele.app.ui.settings.TelefamNotificationsSettingsScreen
import com.telefam.tele.app.ui.settings.TelefamPhoneVerificationForContactsDialog
import com.telefam.tele.app.ui.settings.TelefamPrivacySettingsScreen
import com.telefam.tele.app.ui.settings.TelefamReportProblemScreen
import com.telefam.tele.app.ui.settings.TelefamSafetyCenterScreen
import com.telefam.tele.app.ui.settings.TelefamSettingsHomeScreen
import com.telefam.tele.app.ui.settings.TelefamShareProfileScreen
import com.telefam.tele.app.ui.settings.TelefamTermsAndPoliciesScreen
import com.telefam.tele.app.ui.settings.TelefamThemeWallpaperLayer
import com.telefam.tele.app.ui.settings.TelefamThemesScreen
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TelefamHomeScreen(
    activeTab: TelefamHomeTab,
    profile: TelefamUserProfileDto?,
    avatarBytes: ByteArray?,
    backgroundBytesByKey: Map<String, ByteArray>,
    suggestedCountry: TelefamCountry?,
    isProfileRefreshing: Boolean,
    profileMessage: String?,
    contactsTab: TelefamContactsTab,
    contactsSearchQuery: String,
    contactsItems: List<TelefamContactSummaryDto>,
    contactMediaBytesById: Map<String, ByteArray>,
    isContactsInitialLoading: Boolean,
    isContactsRefreshing: Boolean,
    isContactsLoadingMore: Boolean,
    hasMoreContacts: Boolean,
    selectedUserProfile: TelefamContactSummaryDto?,
    isUserProfileRefreshing: Boolean,
    connectionsSheetType: TelefamConnectionsListType?,
    connectionsItems: List<TelefamContactSummaryDto>,
    isConnectionsLoading: Boolean,
    isConnectionsLoadingMore: Boolean,
    hasMoreConnections: Boolean,
    onClearProfileMessage: () -> Unit,
    onRefreshProfile: () -> Unit,
    onSaveProfileEdits: (
        displayName: String,
        username: String,
        bio: String,
        gender: String,
        countryIso: String?
    ) -> Unit,
    onAvatarCropped: (TelefamProcessedUploadImage) -> Unit,
    onBackgroundCropped: (slotIndex: Int, TelefamProcessedUploadImage) -> Unit,
    onRemoveBackgroundAt: (index: Int) -> Unit,
    onSelectContactsTab: (TelefamContactsTab) -> Unit,
    onContactsSearchQueryChange: (String) -> Unit,
    onRefreshContacts: () -> Unit,
    onLoadMoreContacts: () -> Unit,
    onOpenUserProfile: (TelefamContactSummaryDto) -> Unit,
    onCloseUserProfile: () -> Unit,
    onRefreshUserProfile: () -> Unit,
    onToggleFollow: (targetUserId: String, follow: Boolean) -> Unit,
    onOpenConnections: (targetUserId: String, type: TelefamConnectionsListType) -> Unit,
    onDismissConnections: () -> Unit,
    onLoadMoreConnections: () -> Unit,
    onSaveContactNickname: (targetUserId: String, nickname: String) -> Unit,
    onBlockUser: (targetUserId: String, block: Boolean) -> Unit,
    onSubmitUserReport: (targetUserId: String, reasonCode: String, details: String) -> Unit,
    activeHomeOverlay: TelefamHomeOverlay,
    privacySettings: TelefamPrivacySettingsDto,
    appearanceSettings: TelefamAppearanceSettingsDto,
    onOpenHomeOverlay: (TelefamHomeOverlay) -> Unit,
    onCloseHomeOverlay: () -> Unit,
    onUpdatePrivacySettings: (TelefamPrivacySettingsDto) -> Unit,
    onSelectWallpaperTheme: (String) -> Unit,
    onSelectBubbleColor: (String) -> Unit,
    conversations: List<TelefamConversationUiItem> = emptyList(),
    activeChatPeer: TelefamContactSummaryDto? = null,
    activeChatMessages: List<TelefamChatMessageItem> = emptyList(),
    activeChatMediaHistory: List<TelefamChatMessageItem> = emptyList(),
    isPeerTyping: Boolean = false,
    activeSafetyNumber: TelefamSafetyNumberSummary? = null,
    stickerCategory: String = "STICKER",
    stickerSearchQuery: String = "",
    stickerItems: List<TelefamStickerItemDto> = emptyList(),
    stickerCachedBytesById: Map<String, ByteArray> = emptyMap(),
    isStickersLoading: Boolean = false,
    isStickersLoadingMore: Boolean = false,
    hasMoreStickers: Boolean = false,
    onOpenChatWithUser: (TelefamContactSummaryDto) -> Unit = {},
    onCloseIndividualChat: () -> Unit = {},
    onOpenPeerProfileFromChat: () -> Unit = {},
    onSendChatText: (text: String, replyTo: TelefamChatMessageItem?) -> Unit = { _, _ -> },
    onSendChatSticker: (item: TelefamStickerItemDto, replyTo: TelefamChatMessageItem?) -> Unit = { _, _ -> },
    onSendGreetingSticker: () -> Unit = {},
    onChatTypingChange: (Boolean) -> Unit = {},
    onOpenChatMediaHistory: () -> Unit = {},
    onUpdateChatMuteDuration: (Long) -> Unit = {},
    onUpdateChatDisappearingTtl: (Long) -> Unit = {},
    onOpenVerifyE2ee: () -> Unit = {},
    onTogglePeerSafetyVerified: (Boolean) -> Unit = {},
    onSelectStickerCategory: (String) -> Unit = {},
    onStickerSearchQueryChange: (String) -> Unit = {},
    onLoadMoreStickers: () -> Unit = {},
    onRequestStickerPreviewBytes: (TelefamStickerItemDto) -> Unit = {},
    onRetryChatMessage: (TelefamChatMessageItem) -> Unit = {},
    authMethod: String = "",
    displayIdentifier: String = "",
    notificationSettings: TelefamNotificationSettingsDto = TelefamNotificationSettingsDto(),
    contentPreferences: TelefamContentPreferencesDto = TelefamContentPreferencesDto(),
    policyStatus: TelefamPolicyStatusDto = TelefamPolicyStatusDto(),
    savedAccounts: List<TelefamSavedAccountSummaryDto> = emptyList(),
    showAddAccountLogoutPreview: Boolean = false,
    accountSwitchPreviewTarget: TelefamSavedAccountSummaryDto? = null,
    accountSwitchSuccessMessage: String? = null,
    recoveredFromDeletionNotice: Boolean = false,
    settingsSearchQuery: String = "",
    phoneVerifyForContactsDialogOpen: Boolean = false,
    phoneVerifyForContactsChallengeId: String = "",
    phoneVerifyForContactsLoading: Boolean = false,
    phoneVerifyForContactsError: String? = null,
    blockedUsers: List<TelefamContactSummaryDto> = emptyList(),
    isBlockedUsersLoading: Boolean = false,
    problemTickets: List<TelefamProblemTicketDto> = emptyList(),
    latestSubmittedTicket: TelefamProblemTicketDto? = null,
    isSubmittingTicket: Boolean = false,
    accountDataExport: TelefamAccountDataExportDto? = null,
    isExportingData: Boolean = false,
    deleteAccountOtpChallengeId: String = "",
    deleteAccountOtpMaskedTarget: String = "",
    deleteAccountLoading: Boolean = false,
    deleteAccountError: String? = null,
    onSettingsSearchQueryChange: (String) -> Unit = {},
    onUpdateNotificationSettings: (TelefamNotificationSettingsDto) -> Unit = {},
    onUpdateContentPreferences: (TelefamContentPreferencesDto) -> Unit = {},
    onAgreePolicies: (String, String, String) -> Unit = { _, _, _ -> },
    onSubmitProblemTicket: (category: String, subject: String, details: String) -> Unit = { _, _, _ -> },
    onClearLatestTicketBanner: () -> Unit = {},
    onRequestAddAnotherAccount: () -> Unit = {},
    onDismissAddAccountLogoutPreview: () -> Unit = {},
    onConfirmAddAnotherAccount: () -> Unit = {},
    onRequestSwitchAccount: (TelefamSavedAccountSummaryDto) -> Unit = {},
    onDismissAccountSwitchPreview: () -> Unit = {},
    onConfirmSwitchAccount: () -> Unit = {},
    onRemoveSavedAccount: (String) -> Unit = {},
    onExportMyAccountData: () -> Unit = {},
    onSendDeleteAccountOtp: () -> Unit = {},
    onConfirmDeleteAccountWithOtp: (String) -> Unit = {},
    onConfirmDeleteAccountWithGoogle: (Activity) -> Unit = {},
    onSendPhoneVerifyOtpForContacts: (phoneDigits: String, country: TelefamCountry) -> Unit = { _, _ -> },
    onConfirmPhoneVerifyOtpForContacts: (String) -> Unit = {},
    onDismissPhoneVerifyForContactsDialog: () -> Unit = {},
    onDismissAccountNotices: () -> Unit = {},
    onSelectTab: (TelefamHomeTab) -> Unit,
    onToggleTheme: (currentlyDark: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val comingSoonText = stringResource(R.string.telefam_coming_soon)
    val recoveredText = stringResource(R.string.telefam_account_recovered_notice)

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun showComingSoon() {
        showMessage(comingSoonText)
    }

    LaunchedEffect(profileMessage) {
        if (!profileMessage.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(profileMessage)
            onClearProfileMessage()
        }
    }

    LaunchedEffect(accountSwitchSuccessMessage, recoveredFromDeletionNotice) {
        if (recoveredFromDeletionNotice) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(recoveredText)
            onDismissAccountNotices()
        } else if (!accountSwitchSuccessMessage.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(accountSwitchSuccessMessage)
            onDismissAccountNotices()
        }
    }

    BackHandler(
        enabled = activeHomeOverlay != TelefamHomeOverlay.NONE ||
            selectedUserProfile != null ||
            activeTab != TelefamHomeTab.CHATS
    ) {
        when (activeHomeOverlay) {
            TelefamHomeOverlay.CHAT_MEDIA_HISTORY,
            TelefamHomeOverlay.CHAT_VERIFY_ENCRYPTION -> {
                if (activeChatPeer != null) {
                    onOpenHomeOverlay(TelefamHomeOverlay.INDIVIDUAL_CHAT)
                } else {
                    onCloseHomeOverlay()
                }
            }
            TelefamHomeOverlay.INDIVIDUAL_CHAT -> onCloseIndividualChat()
            TelefamHomeOverlay.SETTINGS_ADD_ACCOUNT,
            TelefamHomeOverlay.SETTINGS_DELETE_ACCOUNT,
            TelefamHomeOverlay.SETTINGS_ACCOUNT_PRIVACY,
            TelefamHomeOverlay.SETTINGS_INTERACTION_PRIVACY,
            TelefamHomeOverlay.SETTINGS_SHARE_PROFILE,
            TelefamHomeOverlay.SETTINGS_NOTIFICATIONS,
            TelefamHomeOverlay.SETTINGS_CONTENT_PREFS,
            TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS,
            TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM,
            TelefamHomeOverlay.SETTINGS_SAFETY_CENTER,
            TelefamHomeOverlay.SETTINGS_HELP_SUPPORT,
            TelefamHomeOverlay.SETTINGS_TERMS_POLICIES,
            TelefamHomeOverlay.SETTINGS_ABOUT -> onOpenHomeOverlay(TelefamHomeOverlay.SETTINGS_HOME)
            TelefamHomeOverlay.SETTINGS_HOME,
            TelefamHomeOverlay.PRIVACY_SETTINGS,
            TelefamHomeOverlay.THEMES_AND_BUBBLES -> onCloseHomeOverlay()
            TelefamHomeOverlay.NONE -> {
                if (selectedUserProfile != null) {
                    onCloseUserProfile()
                } else {
                    onSelectTab(TelefamHomeTab.CHATS)
                }
            }
        }
    }

    val useBodyContainerColor = activeHomeOverlay != TelefamHomeOverlay.NONE ||
        selectedUserProfile != null ||
        activeTab == TelefamHomeTab.PROFILE

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("telefam_home_screen"),
        containerColor = if (useBodyContainerColor) {
            colors.homeBodySurface
        } else {
            colors.homeHeaderCrimson
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 600.dp

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    TelefamAdaptiveNavRail(
                        activeTab = activeTab,
                        avatarBytes = avatarBytes,
                        ownerName = profile?.displayName.orEmpty(),
                        onSelectTab = { next ->
                            if (activeHomeOverlay != TelefamHomeOverlay.NONE) onCloseHomeOverlay()
                            if (selectedUserProfile != null) onCloseUserProfile()
                            onSelectTab(next)
                        },
                        onPostClick = {
                            if (activeHomeOverlay != TelefamHomeOverlay.NONE) onCloseHomeOverlay()
                            if (selectedUserProfile != null) onCloseUserProfile()
                            onSelectTab(TelefamHomeTab.POST)
                            showComingSoon()
                        }
                    )

                    when {
                        activeHomeOverlay == TelefamHomeOverlay.PRIVACY_SETTINGS -> {
                            TelefamPrivacySettingsScreen(
                                settings = privacySettings,
                                onBack = onCloseHomeOverlay,
                                onUpdateSettings = onUpdatePrivacySettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeHomeOverlay.isSettingsOverlay() -> {
                            TelefamSettingsOverlayHost(
                                overlay = activeHomeOverlay,
                                profile = profile,
                                avatarBytes = avatarBytes,
                                contactMediaBytesById = contactMediaBytesById,
                                authMethod = authMethod,
                                displayIdentifier = displayIdentifier,
                                suggestedCountry = suggestedCountry,
                                privacySettings = privacySettings,
                                notificationSettings = notificationSettings,
                                contentPreferences = contentPreferences,
                                policyStatus = policyStatus,
                                savedAccounts = savedAccounts,
                                showAddAccountLogoutPreview = showAddAccountLogoutPreview,
                                accountSwitchPreviewTarget = accountSwitchPreviewTarget,
                                settingsSearchQuery = settingsSearchQuery,
                                blockedUsers = blockedUsers,
                                isBlockedUsersLoading = isBlockedUsersLoading,
                                problemTickets = problemTickets,
                                latestSubmittedTicket = latestSubmittedTicket,
                                isSubmittingTicket = isSubmittingTicket,
                                accountDataExport = accountDataExport,
                                isExportingData = isExportingData,
                                deleteAccountOtpChallengeId = deleteAccountOtpChallengeId,
                                deleteAccountOtpMaskedTarget = deleteAccountOtpMaskedTarget,
                                deleteAccountLoading = deleteAccountLoading,
                                deleteAccountError = deleteAccountError,
                                onSettingsSearchQueryChange = onSettingsSearchQueryChange,
                                onOpenOverlay = onOpenHomeOverlay,
                                onCloseOverlay = onCloseHomeOverlay,
                                onUpdatePrivacySettings = onUpdatePrivacySettings,
                                onUpdateNotificationSettings = onUpdateNotificationSettings,
                                onUpdateContentPreferences = onUpdateContentPreferences,
                                onAgreePolicies = onAgreePolicies,
                                onUnblockUser = { targetId -> onBlockUser(targetId, false) },
                                onSubmitTicket = onSubmitProblemTicket,
                                onDismissTicketSuccess = onClearLatestTicketBanner,
                                onRequestAddAccount = onRequestAddAnotherAccount,
                                onDismissAddLogoutPreview = onDismissAddAccountLogoutPreview,
                                onConfirmAddAccount = onConfirmAddAnotherAccount,
                                onRequestSwitchAccount = onRequestSwitchAccount,
                                onDismissSwitchPreview = onDismissAccountSwitchPreview,
                                onConfirmSwitchAccount = onConfirmSwitchAccount,
                                onRemoveAccount = onRemoveSavedAccount,
                                onExportData = onExportMyAccountData,
                                onSendDeleteOtp = onSendDeleteAccountOtp,
                                onConfirmDeleteWithOtp = onConfirmDeleteAccountWithOtp,
                                onConfirmDeleteWithGoogle = onConfirmDeleteAccountWithGoogle,
                                onMessageToast = ::showMessage,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.THEMES_AND_BUBBLES -> {
                            TelefamThemesScreen(
                                appearance = appearanceSettings,
                                onBack = onCloseHomeOverlay,
                                onSelectTheme = onSelectWallpaperTheme,
                                onSelectBubbleColor = onSelectBubbleColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.CHAT_MEDIA_HISTORY && activeChatPeer != null -> {
                            TelefamMediaHistoryScreen(
                                peer = activeChatPeer,
                                items = activeChatMediaHistory,
                                cachedStickerBytes = stickerCachedBytesById,
                                bubbleStyle = TelefamThemesCatalog.resolveBubble(appearanceSettings.bubbleColorId),
                                onBack = { onOpenHomeOverlay(TelefamHomeOverlay.INDIVIDUAL_CHAT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.CHAT_VERIFY_ENCRYPTION && activeChatPeer != null -> {
                            TelefamVerifyEncryptionScreen(
                                peer = activeChatPeer,
                                peerAvatarBytes = activeChatPeer.avatarMediaId?.let { contactMediaBytesById[it] },
                                safetyNumber = activeSafetyNumber,
                                bubbleStyle = TelefamThemesCatalog.resolveBubble(appearanceSettings.bubbleColorId),
                                onToggleVerified = onTogglePeerSafetyVerified,
                                onBack = { onOpenHomeOverlay(TelefamHomeOverlay.INDIVIDUAL_CHAT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.INDIVIDUAL_CHAT && activeChatPeer != null -> {
                            val activeConv = conversations.firstOrNull { it.peerProfile.userId == activeChatPeer.userId }
                            TelefamIndividualChatScreen(
                                peer = activeChatPeer,
                                ownerUserId = profile?.userId.orEmpty(),
                                conversation = activeConv,
                                messages = activeChatMessages,
                                peerAvatarBytes = activeChatPeer.avatarMediaId?.let { contactMediaBytesById[it] },
                                isPeerTyping = isPeerTyping,
                                privacySettings = privacySettings,
                                appearanceSettings = appearanceSettings,
                                stickerCategory = stickerCategory,
                                stickerSearchQuery = stickerSearchQuery,
                                stickerItems = stickerItems,
                                stickerCachedBytesById = stickerCachedBytesById,
                                isStickersLoading = isStickersLoading,
                                isStickersLoadingMore = isStickersLoadingMore,
                                hasMoreStickers = hasMoreStickers,
                                onBack = onCloseIndividualChat,
                                onOpenPeerProfile = onOpenPeerProfileFromChat,
                                onSendTextMessage = onSendChatText,
                                onSendStickerMessage = onSendChatSticker,
                                onSendGreetingSticker = onSendGreetingSticker,
                                onTypingChange = onChatTypingChange,
                                onOpenMediaHistory = onOpenChatMediaHistory,
                                onUpdateMuteDurationSeconds = onUpdateChatMuteDuration,
                                onUpdateDisappearingTtlSeconds = onUpdateChatDisappearingTtl,
                                onOpenVerifyE2ee = onOpenVerifyE2ee,
                                onBlockToggle = { block -> onBlockUser(activeChatPeer.userId, block) },
                                onSubmitReport = { reason, details ->
                                    onSubmitUserReport(activeChatPeer.userId, reason, details)
                                },
                                onSelectStickerCategory = onSelectStickerCategory,
                                onStickerSearchQueryChange = onStickerSearchQueryChange,
                                onLoadMoreStickers = onLoadMoreStickers,
                                onRequestStickerPreviewBytes = onRequestStickerPreviewBytes,
                                onRetryMessage = onRetryChatMessage,
                                onComingSoon = ::showComingSoon,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        selectedUserProfile != null -> {
                            TelefamUserProfileScreen(
                                user = selectedUserProfile,
                                mediaBytesById = contactMediaBytesById,
                                isRefreshing = isUserProfileRefreshing,
                                connectionsSheetType = connectionsSheetType,
                                connectionsItems = connectionsItems,
                                isConnectionsLoading = isConnectionsLoading,
                                isConnectionsLoadingMore = isConnectionsLoadingMore,
                                hasMoreConnections = hasMoreConnections,
                                onBack = onCloseUserProfile,
                                onRefresh = onRefreshUserProfile,
                                onToggleFollow = onToggleFollow,
                                onOpenConnections = { type ->
                                    onOpenConnections(selectedUserProfile.userId, type)
                                },
                                onDismissConnections = onDismissConnections,
                                onLoadMoreConnections = onLoadMoreConnections,
                                onSelectConnectionUser = onOpenUserProfile,
                                onSaveNickname = { nick ->
                                    onSaveContactNickname(selectedUserProfile.userId, nick)
                                },
                                onBlockToggle = { block ->
                                    onBlockUser(selectedUserProfile.userId, block)
                                },
                                onSubmitReport = { reason, details ->
                                    onSubmitUserReport(selectedUserProfile.userId, reason, details)
                                },
                                onShowMessage = ::showMessage,
                                onComingSoon = ::showComingSoon,
                                onMessageClick = { onOpenChatWithUser(selectedUserProfile) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeTab == TelefamHomeTab.PROFILE -> {
                            TelefamProfileScreen(
                                profile = profile,
                                avatarBytes = avatarBytes,
                                backgroundBytesByKey = backgroundBytesByKey,
                                suggestedCountry = suggestedCountry,
                                isRefreshing = isProfileRefreshing,
                                onRefresh = onRefreshProfile,
                                onSaveProfileEdits = onSaveProfileEdits,
                                onAvatarCropped = onAvatarCropped,
                                onBackgroundCropped = onBackgroundCropped,
                                onRemoveBackgroundAt = onRemoveBackgroundAt,
                                onComingSoon = ::showComingSoon,
                                onOpenSettings = { onOpenHomeOverlay(TelefamHomeOverlay.SETTINGS_HOME) },
                                onOpenShareProfile = { onOpenHomeOverlay(TelefamHomeOverlay.SETTINGS_SHARE_PROFILE) },
                                onSignOut = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        activeTab == TelefamHomeTab.CONTACTS -> {
                            TelefamContactsScreen(
                                activeTab = contactsTab,
                                searchQuery = contactsSearchQuery,
                                contacts = contactsItems,
                                mediaBytesById = contactMediaBytesById,
                                isInitialLoading = isContactsInitialLoading,
                                isRefreshing = isContactsRefreshing,
                                isLoadingMore = isContactsLoadingMore,
                                hasMore = hasMoreContacts,
                                onSelectTab = onSelectContactsTab,
                                onSearchQueryChange = onContactsSearchQueryChange,
                                onToggleTheme = onToggleTheme,
                                onRefresh = onRefreshContacts,
                                onLoadMore = onLoadMoreContacts,
                                onOpenUserProfile = onOpenUserProfile,
                                onToggleFollow = onToggleFollow,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(colors.homeHeaderCrimson)
                            ) {
                                TelefamHomeTopBar(
                                    isDark = isDark,
                                    onSearchClick = ::showComingSoon,
                                    onToggleTheme = { onToggleTheme(isDark) },
                                    onNotificationsClick = ::showComingSoon,
                                    onOpenPrivacySettings = {
                                        onOpenHomeOverlay(TelefamHomeOverlay.PRIVACY_SETTINGS)
                                    },
                                    onOpenThemes = {
                                        onOpenHomeOverlay(TelefamHomeOverlay.THEMES_AND_BUBBLES)
                                    },
                                    onComingSoon = ::showComingSoon
                                )

                                TelefamHomeSheetBody(
                                    activeTab = activeTab,
                                    ownerUserId = profile?.userId.orEmpty(),
                                    conversations = conversations,
                                    contactMediaBytesById = contactMediaBytesById,
                                    showOnlineIndicators = privacySettings.onlineIndicators != "NOBODY",
                                    appearanceThemeId = appearanceSettings.themeId,
                                    isWideScreen = true,
                                    onOpenConversation = { conv -> onOpenChatWithUser(conv.peerProfile) },
                                    onStartChatClick = { onSelectTab(TelefamHomeTab.CONTACTS) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (useBodyContainerColor) {
                                colors.homeBodySurface
                            } else {
                                colors.homeHeaderCrimson
                            }
                        )
                ) {
                    when {
                        activeHomeOverlay == TelefamHomeOverlay.PRIVACY_SETTINGS -> {
                            TelefamPrivacySettingsScreen(
                                settings = privacySettings,
                                onBack = onCloseHomeOverlay,
                                onUpdateSettings = onUpdatePrivacySettings,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeHomeOverlay.isSettingsOverlay() -> {
                            TelefamSettingsOverlayHost(
                                overlay = activeHomeOverlay,
                                profile = profile,
                                avatarBytes = avatarBytes,
                                contactMediaBytesById = contactMediaBytesById,
                                authMethod = authMethod,
                                displayIdentifier = displayIdentifier,
                                suggestedCountry = suggestedCountry,
                                privacySettings = privacySettings,
                                notificationSettings = notificationSettings,
                                contentPreferences = contentPreferences,
                                policyStatus = policyStatus,
                                savedAccounts = savedAccounts,
                                showAddAccountLogoutPreview = showAddAccountLogoutPreview,
                                accountSwitchPreviewTarget = accountSwitchPreviewTarget,
                                settingsSearchQuery = settingsSearchQuery,
                                blockedUsers = blockedUsers,
                                isBlockedUsersLoading = isBlockedUsersLoading,
                                problemTickets = problemTickets,
                                latestSubmittedTicket = latestSubmittedTicket,
                                isSubmittingTicket = isSubmittingTicket,
                                accountDataExport = accountDataExport,
                                isExportingData = isExportingData,
                                deleteAccountOtpChallengeId = deleteAccountOtpChallengeId,
                                deleteAccountOtpMaskedTarget = deleteAccountOtpMaskedTarget,
                                deleteAccountLoading = deleteAccountLoading,
                                deleteAccountError = deleteAccountError,
                                onSettingsSearchQueryChange = onSettingsSearchQueryChange,
                                onOpenOverlay = onOpenHomeOverlay,
                                onCloseOverlay = onCloseHomeOverlay,
                                onUpdatePrivacySettings = onUpdatePrivacySettings,
                                onUpdateNotificationSettings = onUpdateNotificationSettings,
                                onUpdateContentPreferences = onUpdateContentPreferences,
                                onAgreePolicies = onAgreePolicies,
                                onUnblockUser = { targetId -> onBlockUser(targetId, false) },
                                onSubmitTicket = onSubmitProblemTicket,
                                onDismissTicketSuccess = onClearLatestTicketBanner,
                                onRequestAddAccount = onRequestAddAnotherAccount,
                                onDismissAddLogoutPreview = onDismissAddAccountLogoutPreview,
                                onConfirmAddAccount = onConfirmAddAnotherAccount,
                                onRequestSwitchAccount = onRequestSwitchAccount,
                                onDismissSwitchPreview = onDismissAccountSwitchPreview,
                                onConfirmSwitchAccount = onConfirmSwitchAccount,
                                onRemoveAccount = onRemoveSavedAccount,
                                onExportData = onExportMyAccountData,
                                onSendDeleteOtp = onSendDeleteAccountOtp,
                                onConfirmDeleteWithOtp = onConfirmDeleteAccountWithOtp,
                                onConfirmDeleteWithGoogle = onConfirmDeleteAccountWithGoogle,
                                onMessageToast = ::showMessage,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.THEMES_AND_BUBBLES -> {
                            TelefamThemesScreen(
                                appearance = appearanceSettings,
                                onBack = onCloseHomeOverlay,
                                onSelectTheme = onSelectWallpaperTheme,
                                onSelectBubbleColor = onSelectBubbleColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.CHAT_MEDIA_HISTORY && activeChatPeer != null -> {
                            TelefamMediaHistoryScreen(
                                peer = activeChatPeer,
                                items = activeChatMediaHistory,
                                cachedStickerBytes = stickerCachedBytesById,
                                bubbleStyle = TelefamThemesCatalog.resolveBubble(appearanceSettings.bubbleColorId),
                                onBack = { onOpenHomeOverlay(TelefamHomeOverlay.INDIVIDUAL_CHAT) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.CHAT_VERIFY_ENCRYPTION && activeChatPeer != null -> {
                            TelefamVerifyEncryptionScreen(
                                peer = activeChatPeer,
                                peerAvatarBytes = activeChatPeer.avatarMediaId?.let { contactMediaBytesById[it] },
                                safetyNumber = activeSafetyNumber,
                                bubbleStyle = TelefamThemesCatalog.resolveBubble(appearanceSettings.bubbleColorId),
                                onToggleVerified = onTogglePeerSafetyVerified,
                                onBack = { onOpenHomeOverlay(TelefamHomeOverlay.INDIVIDUAL_CHAT) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeHomeOverlay == TelefamHomeOverlay.INDIVIDUAL_CHAT && activeChatPeer != null -> {
                            val activeConv = conversations.firstOrNull { it.peerProfile.userId == activeChatPeer.userId }
                            TelefamIndividualChatScreen(
                                peer = activeChatPeer,
                                ownerUserId = profile?.userId.orEmpty(),
                                conversation = activeConv,
                                messages = activeChatMessages,
                                peerAvatarBytes = activeChatPeer.avatarMediaId?.let { contactMediaBytesById[it] },
                                isPeerTyping = isPeerTyping,
                                privacySettings = privacySettings,
                                appearanceSettings = appearanceSettings,
                                stickerCategory = stickerCategory,
                                stickerSearchQuery = stickerSearchQuery,
                                stickerItems = stickerItems,
                                stickerCachedBytesById = stickerCachedBytesById,
                                isStickersLoading = isStickersLoading,
                                isStickersLoadingMore = isStickersLoadingMore,
                                hasMoreStickers = hasMoreStickers,
                                onBack = onCloseIndividualChat,
                                onOpenPeerProfile = onOpenPeerProfileFromChat,
                                onSendTextMessage = onSendChatText,
                                onSendStickerMessage = onSendChatSticker,
                                onSendGreetingSticker = onSendGreetingSticker,
                                onTypingChange = onChatTypingChange,
                                onOpenMediaHistory = onOpenChatMediaHistory,
                                onUpdateMuteDurationSeconds = onUpdateChatMuteDuration,
                                onUpdateDisappearingTtlSeconds = onUpdateChatDisappearingTtl,
                                onOpenVerifyE2ee = onOpenVerifyE2ee,
                                onBlockToggle = { block -> onBlockUser(activeChatPeer.userId, block) },
                                onSubmitReport = { reason, details ->
                                    onSubmitUserReport(activeChatPeer.userId, reason, details)
                                },
                                onSelectStickerCategory = onSelectStickerCategory,
                                onStickerSearchQueryChange = onStickerSearchQueryChange,
                                onLoadMoreStickers = onLoadMoreStickers,
                                onRequestStickerPreviewBytes = onRequestStickerPreviewBytes,
                                onRetryMessage = onRetryChatMessage,
                                onComingSoon = ::showComingSoon,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        selectedUserProfile != null -> {
                            TelefamUserProfileScreen(
                                user = selectedUserProfile,
                                mediaBytesById = contactMediaBytesById,
                                isRefreshing = isUserProfileRefreshing,
                                connectionsSheetType = connectionsSheetType,
                                connectionsItems = connectionsItems,
                                isConnectionsLoading = isConnectionsLoading,
                                isConnectionsLoadingMore = isConnectionsLoadingMore,
                                hasMoreConnections = hasMoreConnections,
                                onBack = onCloseUserProfile,
                                onRefresh = onRefreshUserProfile,
                                onToggleFollow = onToggleFollow,
                                onOpenConnections = { type ->
                                    onOpenConnections(selectedUserProfile.userId, type)
                                },
                                onDismissConnections = onDismissConnections,
                                onLoadMoreConnections = onLoadMoreConnections,
                                onSelectConnectionUser = onOpenUserProfile,
                                onSaveNickname = { nick ->
                                    onSaveContactNickname(selectedUserProfile.userId, nick)
                                },
                                onBlockToggle = { block ->
                                    onBlockUser(selectedUserProfile.userId, block)
                                },
                                onSubmitReport = { reason, details ->
                                    onSubmitUserReport(selectedUserProfile.userId, reason, details)
                                },
                                onShowMessage = ::showMessage,
                                onComingSoon = ::showComingSoon,
                                onMessageClick = { onOpenChatWithUser(selectedUserProfile) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeTab == TelefamHomeTab.PROFILE -> {
                            TelefamProfileScreen(
                                profile = profile,
                                avatarBytes = avatarBytes,
                                backgroundBytesByKey = backgroundBytesByKey,
                                suggestedCountry = suggestedCountry,
                                isRefreshing = isProfileRefreshing,
                                onRefresh = onRefreshProfile,
                                onSaveProfileEdits = onSaveProfileEdits,
                                onAvatarCropped = onAvatarCropped,
                                onBackgroundCropped = onBackgroundCropped,
                                onRemoveBackgroundAt = onRemoveBackgroundAt,
                                onComingSoon = ::showComingSoon,
                                onOpenSettings = { onOpenHomeOverlay(TelefamHomeOverlay.SETTINGS_HOME) },
                                onOpenShareProfile = { onOpenHomeOverlay(TelefamHomeOverlay.SETTINGS_SHARE_PROFILE) },
                                onSignOut = onSignOut,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        activeTab == TelefamHomeTab.CONTACTS -> {
                            TelefamContactsScreen(
                                activeTab = contactsTab,
                                searchQuery = contactsSearchQuery,
                                contacts = contactsItems,
                                mediaBytesById = contactMediaBytesById,
                                isInitialLoading = isContactsInitialLoading,
                                isRefreshing = isContactsRefreshing,
                                isLoadingMore = isContactsLoadingMore,
                                hasMore = hasMoreContacts,
                                onSelectTab = onSelectContactsTab,
                                onSearchQueryChange = onContactsSearchQueryChange,
                                onToggleTheme = onToggleTheme,
                                onRefresh = onRefreshContacts,
                                onLoadMore = onLoadMoreContacts,
                                onOpenUserProfile = onOpenUserProfile,
                                onToggleFollow = onToggleFollow,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        else -> {
                            TelefamHomeTopBar(
                                isDark = isDark,
                                onSearchClick = ::showComingSoon,
                                onToggleTheme = { onToggleTheme(isDark) },
                                onNotificationsClick = ::showComingSoon,
                                onOpenPrivacySettings = {
                                    onOpenHomeOverlay(TelefamHomeOverlay.PRIVACY_SETTINGS)
                                },
                                onOpenThemes = {
                                    onOpenHomeOverlay(TelefamHomeOverlay.THEMES_AND_BUBBLES)
                                },
                                onComingSoon = ::showComingSoon
                            )

                            TelefamHomeSheetBody(
                                activeTab = activeTab,
                                ownerUserId = profile?.userId.orEmpty(),
                                conversations = conversations,
                                contactMediaBytesById = contactMediaBytesById,
                                showOnlineIndicators = privacySettings.onlineIndicators != "NOBODY",
                                appearanceThemeId = appearanceSettings.themeId,
                                isWideScreen = false,
                                onOpenConversation = { conv -> onOpenChatWithUser(conv.peerProfile) },
                                onStartChatClick = { onSelectTab(TelefamHomeTab.CONTACTS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (selectedUserProfile == null && activeHomeOverlay == TelefamHomeOverlay.NONE) {
                        TelefamHomeBottomBar(
                            activeTab = activeTab,
                            avatarBytes = avatarBytes,
                            ownerName = profile?.displayName.orEmpty(),
                            onSelectTab = onSelectTab,
                            onPostClick = {
                                onSelectTab(TelefamHomeTab.POST)
                                showComingSoon()
                            }
                        )
                    }
                }
            }
        }
    }

    if (phoneVerifyForContactsDialogOpen) {
        TelefamPhoneVerificationForContactsDialog(
            suggestedCountry = suggestedCountry ?: TelefamCountries.all.first(),
            challengeId = phoneVerifyForContactsChallengeId,
            isLoading = phoneVerifyForContactsLoading,
            errorMessage = phoneVerifyForContactsError,
            onSendOtp = onSendPhoneVerifyOtpForContacts,
            onConfirmOtp = onConfirmPhoneVerifyOtpForContacts,
            onDismiss = onDismissPhoneVerifyForContactsDialog
        )
    }
}

private fun TelefamHomeOverlay.isSettingsOverlay(): Boolean = when (this) {
    TelefamHomeOverlay.SETTINGS_HOME,
    TelefamHomeOverlay.SETTINGS_ADD_ACCOUNT,
    TelefamHomeOverlay.SETTINGS_DELETE_ACCOUNT,
    TelefamHomeOverlay.SETTINGS_ACCOUNT_PRIVACY,
    TelefamHomeOverlay.SETTINGS_INTERACTION_PRIVACY,
    TelefamHomeOverlay.SETTINGS_SHARE_PROFILE,
    TelefamHomeOverlay.SETTINGS_NOTIFICATIONS,
    TelefamHomeOverlay.SETTINGS_CONTENT_PREFS,
    TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS,
    TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM,
    TelefamHomeOverlay.SETTINGS_SAFETY_CENTER,
    TelefamHomeOverlay.SETTINGS_HELP_SUPPORT,
    TelefamHomeOverlay.SETTINGS_TERMS_POLICIES,
    TelefamHomeOverlay.SETTINGS_ABOUT -> true
    else -> false
}

@Composable
private fun TelefamSettingsOverlayHost(
    overlay: TelefamHomeOverlay,
    profile: TelefamUserProfileDto?,
    avatarBytes: ByteArray?,
    contactMediaBytesById: Map<String, ByteArray>,
    authMethod: String,
    displayIdentifier: String,
    suggestedCountry: TelefamCountry?,
    privacySettings: TelefamPrivacySettingsDto,
    notificationSettings: TelefamNotificationSettingsDto,
    contentPreferences: TelefamContentPreferencesDto,
    policyStatus: TelefamPolicyStatusDto,
    savedAccounts: List<TelefamSavedAccountSummaryDto>,
    showAddAccountLogoutPreview: Boolean,
    accountSwitchPreviewTarget: TelefamSavedAccountSummaryDto?,
    settingsSearchQuery: String,
    blockedUsers: List<TelefamContactSummaryDto>,
    isBlockedUsersLoading: Boolean,
    problemTickets: List<TelefamProblemTicketDto>,
    latestSubmittedTicket: TelefamProblemTicketDto?,
    isSubmittingTicket: Boolean,
    accountDataExport: TelefamAccountDataExportDto?,
    isExportingData: Boolean,
    deleteAccountOtpChallengeId: String,
    deleteAccountOtpMaskedTarget: String,
    deleteAccountLoading: Boolean,
    deleteAccountError: String?,
    onSettingsSearchQueryChange: (String) -> Unit,
    onOpenOverlay: (TelefamHomeOverlay) -> Unit,
    onCloseOverlay: () -> Unit,
    onUpdatePrivacySettings: (TelefamPrivacySettingsDto) -> Unit,
    onUpdateNotificationSettings: (TelefamNotificationSettingsDto) -> Unit,
    onUpdateContentPreferences: (TelefamContentPreferencesDto) -> Unit,
    onAgreePolicies: (String, String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSubmitTicket: (category: String, subject: String, details: String) -> Unit,
    onDismissTicketSuccess: () -> Unit,
    onRequestAddAccount: () -> Unit,
    onDismissAddLogoutPreview: () -> Unit,
    onConfirmAddAccount: () -> Unit,
    onRequestSwitchAccount: (TelefamSavedAccountSummaryDto) -> Unit,
    onDismissSwitchPreview: () -> Unit,
    onConfirmSwitchAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onExportData: () -> Unit,
    onSendDeleteOtp: () -> Unit,
    onConfirmDeleteWithOtp: (String) -> Unit,
    onConfirmDeleteWithGoogle: (Activity) -> Unit,
    onMessageToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val goBackToSettingsHome: () -> Unit = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_HOME) }

    AnimatedContent(
        targetState = overlay,
        transitionSpec = {
            (fadeIn() + slideInHorizontally { it / 10 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 10 })
        },
        label = "telefam_settings_subscreen_transition",
        modifier = modifier
    ) { currentOverlay ->
        when (currentOverlay) {
            TelefamHomeOverlay.SETTINGS_HOME -> {
                TelefamSettingsHomeScreen(
                    searchQuery = settingsSearchQuery,
                    onSearchQueryChange = onSettingsSearchQueryChange,
                    onSelectOverlay = onOpenOverlay,
                    onBack = onCloseOverlay
                )
            }
            TelefamHomeOverlay.SETTINGS_ADD_ACCOUNT -> {
                TelefamAddAccountScreen(
                    activeUserId = profile?.userId.orEmpty(),
                    savedAccounts = savedAccounts,
                    activeAvatarBytes = avatarBytes,
                    contactMediaBytesById = contactMediaBytesById,
                    showAddLogoutPreview = showAddAccountLogoutPreview,
                    switchPreviewTarget = accountSwitchPreviewTarget,
                    onRequestAddAccount = onRequestAddAccount,
                    onDismissAddLogoutPreview = onDismissAddLogoutPreview,
                    onConfirmAddAccount = onConfirmAddAccount,
                    onRequestSwitchAccount = onRequestSwitchAccount,
                    onDismissSwitchPreview = onDismissSwitchPreview,
                    onConfirmSwitchAccount = onConfirmSwitchAccount,
                    onRemoveAccount = onRemoveAccount,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_DELETE_ACCOUNT -> {
                TelefamDeleteAccountScreen(
                    profile = profile,
                    authMethod = authMethod,
                    displayIdentifier = displayIdentifier,
                    isExportingData = isExportingData,
                    accountDataExport = accountDataExport,
                    otpChallengeId = deleteAccountOtpChallengeId,
                    otpMaskedTarget = deleteAccountOtpMaskedTarget,
                    isLoading = deleteAccountLoading,
                    errorMessage = deleteAccountError,
                    onExportData = onExportData,
                    onSendDeleteOtp = onSendDeleteOtp,
                    onConfirmDeleteWithOtp = onConfirmDeleteWithOtp,
                    onConfirmDeleteWithGoogle = onConfirmDeleteWithGoogle,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_ACCOUNT_PRIVACY -> {
                TelefamAccountPrivacyScreen(
                    settings = privacySettings,
                    phoneVerified = profile?.phoneVerified == true,
                    onUpdateSettings = onUpdatePrivacySettings,
                    onOpenBlockedAccounts = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS) },
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_INTERACTION_PRIVACY -> {
                TelefamInteractionPrivacyScreen(
                    settings = privacySettings,
                    phoneVerified = profile?.phoneVerified == true,
                    onUpdateSettings = onUpdatePrivacySettings,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_SHARE_PROFILE -> {
                TelefamShareProfileScreen(
                    profile = profile,
                    avatarBytes = avatarBytes,
                    onBack = goBackToSettingsHome,
                    onMessageToast = onMessageToast
                )
            }
            TelefamHomeOverlay.SETTINGS_NOTIFICATIONS -> {
                TelefamNotificationsSettingsScreen(
                    settings = notificationSettings,
                    onUpdateSettings = onUpdateNotificationSettings,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_CONTENT_PREFS -> {
                TelefamContentPreferencesScreen(
                    prefs = contentPreferences,
                    onUpdatePrefs = onUpdateContentPreferences,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS -> {
                TelefamBlockedAccountsScreen(
                    blockedUsers = blockedUsers,
                    mediaBytesById = contactMediaBytesById,
                    isLoading = isBlockedUsersLoading,
                    onUnblockUser = onUnblockUser,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM -> {
                TelefamReportProblemScreen(
                    tickets = problemTickets,
                    latestSubmittedTicket = latestSubmittedTicket,
                    isSubmitting = isSubmittingTicket,
                    onSubmitTicket = onSubmitTicket,
                    onDismissSuccessBanner = onDismissTicketSuccess,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_SAFETY_CENTER -> {
                TelefamSafetyCenterScreen(
                    onOpenPrivacy = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_ACCOUNT_PRIVACY) },
                    onOpenReport = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM) },
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_HELP_SUPPORT -> {
                TelefamHelpSupportScreen(
                    onOpenReportProblem = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM) },
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_TERMS_POLICIES -> {
                TelefamTermsAndPoliciesScreen(
                    policyStatus = policyStatus,
                    onAgreePolicies = onAgreePolicies,
                    onBack = goBackToSettingsHome
                )
            }
            TelefamHomeOverlay.SETTINGS_ABOUT -> {
                TelefamAboutScreen(
                    onOpenTerms = { onOpenOverlay(TelefamHomeOverlay.SETTINGS_TERMS_POLICIES) },
                    onBack = goBackToSettingsHome
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun TelefamHomeTopBar(
    isDark: Boolean,
    onSearchClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    onOpenThemes: () -> Unit,
    onComingSoon: () -> Unit
) {
    val colors = LocalTelefamColors.current
    var showMoreMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onSearchClick,
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .testTag("home_search_bar"),
            shape = RoundedCornerShape(22.dp),
            color = colors.homeSearchPillSurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.Search,
                    contentDescription = stringResource(R.string.telefam_cd_search),
                    tint = colors.homeSearchText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.telefam_home_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.homeSearchText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            onClick = onToggleTheme,
            modifier = Modifier
                .heightIn(min = 36.dp)
                .testTag("home_theme_toggle_button"),
            shape = RoundedCornerShape(20.dp),
            color = colors.homeThemePillSurface,
            border = BorderStroke(1.dp, colors.homeThemePillBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isDark) TelefamLucideIcons.Moon else TelefamLucideIcons.Sun,
                    contentDescription = stringResource(R.string.telefam_cd_theme_toggle),
                    tint = colors.homeThemePillIcon,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isDark) R.string.telefam_theme_dark else R.string.telefam_theme_light
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.homeThemePillText,
                    maxLines = 1
                )
            }
        }

        IconButton(
            onClick = onNotificationsClick,
            modifier = Modifier
                .size(44.dp)
                .testTag("home_notifications_button")
        ) {
            Icon(
                imageVector = TelefamLucideIcons.Bell,
                contentDescription = stringResource(R.string.telefam_cd_notifications),
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        Box {
            IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("home_more_button")
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.EllipsisVertical,
                    contentDescription = stringResource(R.string.telefam_cd_more_options),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.telefam_menu_privacy_settings)) },
                    leadingIcon = {
                        Icon(
                            imageVector = TelefamLucideIcons.Shield,
                            contentDescription = null,
                            tint = colors.brandCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_menu_privacy"),
                    onClick = {
                        showMoreMenu = false
                        onOpenPrivacySettings()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.telefam_menu_themes_bubbles)) },
                    leadingIcon = {
                        Icon(
                            imageVector = TelefamLucideIcons.Palette,
                            contentDescription = null,
                            tint = colors.brandCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_menu_themes"),
                    onClick = {
                        showMoreMenu = false
                        onOpenThemes()
                    }
                )
                HorizontalDivider(color = colors.dividerColor.copy(alpha = 0.5f))
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.telefam_menu_archived)) },
                    leadingIcon = {
                        Icon(
                            imageVector = TelefamLucideIcons.Archive,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_menu_archived"),
                    onClick = {
                        showMoreMenu = false
                        onComingSoon()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.telefam_menu_message_requests)) },
                    leadingIcon = {
                        Icon(
                            imageVector = TelefamLucideIcons.Mail,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_menu_requests"),
                    onClick = {
                        showMoreMenu = false
                        onComingSoon()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.telefam_menu_locked_chats)) },
                    leadingIcon = {
                        Icon(
                            imageVector = TelefamLucideIcons.Lock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("home_menu_locked"),
                    onClick = {
                        showMoreMenu = false
                        onComingSoon()
                    }
                )
            }
        }
    }
}

@Composable
private fun TelefamHomeSheetBody(
    activeTab: TelefamHomeTab,
    ownerUserId: String,
    conversations: List<TelefamConversationUiItem>,
    contactMediaBytesById: Map<String, ByteArray>,
    showOnlineIndicators: Boolean,
    appearanceThemeId: String,
    isWideScreen: Boolean,
    onOpenConversation: (TelefamConversationUiItem) -> Unit,
    onStartChatClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val showConversationsList = activeTab == TelefamHomeTab.CHATS && conversations.isNotEmpty()
    val customWallpaper = appearanceThemeId != "classic_crimson" && !showConversationsList
    val resolvedTheme = remember(appearanceThemeId) {
        TelefamThemesCatalog.resolveTheme(appearanceThemeId)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = sheetShape,
        color = colors.homeBodySurface
    ) {
        if (showConversationsList) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_conversations_list"),
                contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp)
            ) {
                items(
                    items = conversations,
                    key = { it.conversationId }
                ) { conv ->
                    HomeConversationRow(
                        conversation = conv,
                        ownerUserId = ownerUserId,
                        avatarBytes = conv.peerProfile.avatarMediaId?.let { contactMediaBytesById[it] },
                        showOnlineIndicator = showOnlineIndicators,
                        onClick = { onOpenConversation(conv) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (customWallpaper) {
                    TelefamThemeWallpaperLayer(
                        theme = resolvedTheme,
                        isDark = isDark,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = if (isWideScreen) 480.dp else 400.dp)
                        .fillMaxWidth()
                        .then(
                            if (customWallpaper) {
                                Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        colors.homeBodySurface.copy(alpha = if (isDark) 0.78f else 0.86f)
                                    )
                                    .padding(horizontal = 20.dp, vertical = 28.dp)
                            } else {
                                Modifier
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (activeTab) {
                        TelefamHomeTab.CHATS -> {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(colors.homeIconBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.MessagesSquare,
                                    contentDescription = stringResource(R.string.telefam_cd_chats_empty),
                                    tint = colors.brandCrimson,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = stringResource(R.string.telefam_home_empty_title),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("home_chats_empty_title")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = stringResource(R.string.telefam_home_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp
                                ),
                                color = colors.homeMutedText,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(22.dp))

                            StartChatPillButton(
                                text = stringResource(R.string.telefam_home_start_chat),
                                onClick = onStartChatClick
                            )
                        }

                        TelefamHomeTab.CONTACTS -> {
                            ComingSoonTabContent(
                                icon = TelefamLucideIcons.Users,
                                title = stringResource(R.string.telefam_nav_contacts)
                            )
                        }

                        TelefamHomeTab.POST -> {
                            ComingSoonTabContent(
                                icon = TelefamLucideIcons.Plus,
                                title = stringResource(R.string.telefam_nav_post)
                            )
                        }

                        TelefamHomeTab.FEEDS -> {
                            ComingSoonTabContent(
                                icon = TelefamLucideIcons.FeedsStack,
                                title = stringResource(R.string.telefam_nav_feeds)
                            )
                        }

                        TelefamHomeTab.PROFILE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeConversationRow(
    conversation: TelefamConversationUiItem,
    ownerUserId: String,
    avatarBytes: ByteArray?,
    showOnlineIndicator: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val peerName = conversation.peerProfile.relation.nickname?.takeIf { it.isNotBlank() }
        ?: conversation.peerProfile.displayName
    val isMuted = conversation.mutedUntilEpochMs > System.currentTimeMillis()
    val isOnline = conversation.peerOnline && showOnlineIndicator
    val showJoined = conversation.peerJoinedNotice && conversation.lastMessagePreview.isBlank()
    val timestampText = remember(conversation.lastMessageTimestampMs, conversation.updatedAtEpochMs) {
        val ts = maxOf(conversation.lastMessageTimestampMs, conversation.updatedAtEpochMs)
        formatHomeConvTimestamp(ts)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("home_conversation_${conversation.peerProfile.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TelefamContactAvatar(
                    displayName = peerName,
                    avatarBytes = avatarBytes,
                    size = 54.dp
                )
                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10C800))
                            .border(2.dp, colors.homeBodySurface, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (conversation.lastMessageSenderId == ownerUserId && !showJoined) {
                        val statusIcon = when (conversation.lastMessageDeliveryState) {
                            TelefamChatDeliveryState.FAILED.name -> TelefamLucideIcons.AlertCircle
                            TelefamChatDeliveryState.PENDING.name -> TelefamLucideIcons.Clock
                            TelefamChatDeliveryState.SENT.name -> TelefamLucideIcons.Check
                            else -> TelefamLucideIcons.CheckCheck
                        }
                        val statusTint = when (conversation.lastMessageDeliveryState) {
                            TelefamChatDeliveryState.FAILED.name -> colors.brandCrimson
                            TelefamChatDeliveryState.READ.name -> Color(0xFF38BDF8)
                            else -> colors.homeMutedText
                        }
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusTint,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (timestampText.isNotEmpty()) {
                        Text(
                            text = timestampText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = if (conversation.unreadCount > 0) colors.brandCrimson else colors.homeMutedText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isMuted) {
                        Icon(
                            imageVector = TelefamLucideIcons.BellOff,
                            contentDescription = null,
                            tint = colors.homeMutedText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = if (showJoined) {
                            stringResource(R.string.telefam_chat_joined_notice, peerName)
                        } else {
                            conversation.lastMessagePreview
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (showJoined) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (showJoined) Color(0xFF2563EB) else colors.homeMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (conversation.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 21.dp)
                                .clip(CircleShape)
                                .background(colors.brandCrimson)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(start = 82.dp, end = 16.dp),
            color = colors.dividerColor.copy(alpha = 0.35f)
        )
    }
}

private fun formatHomeConvTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = epochMs }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "MMM d"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMs))
}

@Composable
private fun StartChatPillButton(
    text: String,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .height(48.dp)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = colors.brandCrimson.copy(alpha = 0.55f),
                spotColor = colors.brandCrimson.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.buttonGradientTop, colors.buttonGradientBottom)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 24.dp)
            .testTag("home_start_chat_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = TelefamLucideIcons.MessageSquarePlus,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White
        )
    }
}

@Composable
private fun ComingSoonTabContent(
    icon: ImageVector,
    title: String
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(colors.homeIconBadgeBg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = colors.brandCrimson,
            modifier = Modifier.size(28.dp)
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = colors.textPrimary,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
        text = stringResource(R.string.telefam_coming_soon),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
        color = colors.homeMutedText,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("home_coming_soon_label")
    )
}

@Composable
private fun TelefamHomeBottomBar(
    activeTab: TelefamHomeTab,
    avatarBytes: ByteArray?,
    ownerName: String,
    onSelectTab: (TelefamHomeTab) -> Unit,
    onPostClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.homeBottomBarSurface
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            if (!isDark) {
                HorizontalDivider(color = colors.dividerColor.copy(alpha = 0.6f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = stringResource(R.string.telefam_nav_chats),
                    icon = if (activeTab == TelefamHomeTab.CHATS) {
                        TelefamLucideIcons.MessageSquareFilled
                    } else {
                        TelefamLucideIcons.MessageSquare
                    },
                    selected = activeTab == TelefamHomeTab.CHATS,
                    testTag = "nav_tab_chats",
                    onClick = { onSelectTab(TelefamHomeTab.CHATS) },
                    modifier = Modifier.weight(1f)
                )

                BottomNavItem(
                    label = stringResource(R.string.telefam_nav_contacts),
                    icon = TelefamLucideIcons.Users,
                    selected = activeTab == TelefamHomeTab.CONTACTS,
                    testTag = "nav_tab_contacts",
                    onClick = { onSelectTab(TelefamHomeTab.CONTACTS) },
                    modifier = Modifier.weight(1f)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onPostClick)
                        .testTag("nav_tab_post"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = colors.brandCrimson.copy(alpha = 0.55f),
                                spotColor = colors.brandCrimson.copy(alpha = 0.55f)
                            )
                            .clip(CircleShape)
                            .background(colors.homeHeaderCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.Plus,
                            contentDescription = stringResource(R.string.telefam_nav_post),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.telefam_nav_post),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (activeTab == TelefamHomeTab.POST) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Medium
                            }
                        ),
                        color = if (activeTab == TelefamHomeTab.POST) {
                            colors.homeHeaderCrimson
                        } else {
                            colors.homeNavInactive
                        },
                        maxLines = 1
                    )
                }

                BottomNavItem(
                    label = stringResource(R.string.telefam_nav_feeds),
                    icon = TelefamLucideIcons.FeedsStack,
                    selected = activeTab == TelefamHomeTab.FEEDS,
                    testTag = "nav_tab_feeds",
                    onClick = { onSelectTab(TelefamHomeTab.FEEDS) },
                    modifier = Modifier.weight(1f)
                )

                BottomAvatarNavItem(
                    label = stringResource(R.string.telefam_nav_profile),
                    avatarBytes = avatarBytes,
                    ownerName = ownerName,
                    selected = activeTab == TelefamHomeTab.PROFILE,
                    testTag = "nav_tab_profile",
                    onClick = { onSelectTab(TelefamHomeTab.PROFILE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val tint = if (selected) colors.homeHeaderCrimson else colors.homeNavInactive

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun BottomAvatarNavItem(
    label: String,
    avatarBytes: ByteArray?,
    ownerName: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val tint = if (selected) colors.homeHeaderCrimson else colors.homeNavInactive
    val decoded = remember(avatarBytes) {
        avatarBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val initial = ownerName.firstOrNull { !it.isWhitespace() }?.uppercaseChar()?.toString() ?: "T"

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.2.dp,
                    color = tint,
                    shape = CircleShape
                )
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(
                    if (decoded != null) Color.Transparent else colors.homeHeaderCrimson.copy(alpha = 0.85f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (decoded != null) {
                Image(
                    bitmap = decoded,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun TelefamAdaptiveNavRail(
    activeTab: TelefamHomeTab,
    avatarBytes: ByteArray?,
    ownerName: String,
    onSelectTab: (TelefamHomeTab) -> Unit,
    onPostClick: () -> Unit
) {
    val colors = LocalTelefamColors.current

    Surface(
        modifier = Modifier
            .width(86.dp)
            .fillMaxHeight(),
        color = colors.homeBottomBarSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = CircleShape,
                        ambientColor = colors.brandCrimson.copy(alpha = 0.55f),
                        spotColor = colors.brandCrimson.copy(alpha = 0.55f)
                    )
                    .clip(CircleShape)
                    .background(colors.homeHeaderCrimson)
                    .clickable(role = Role.Button, onClick = onPostClick)
                    .testTag("rail_tab_post"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.Plus,
                    contentDescription = stringResource(R.string.telefam_nav_post),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            BottomNavItem(
                label = stringResource(R.string.telefam_nav_chats),
                icon = if (activeTab == TelefamHomeTab.CHATS) {
                    TelefamLucideIcons.MessageSquareFilled
                } else {
                    TelefamLucideIcons.MessageSquare
                },
                selected = activeTab == TelefamHomeTab.CHATS,
                testTag = "rail_tab_chats",
                onClick = { onSelectTab(TelefamHomeTab.CHATS) },
                modifier = Modifier.fillMaxWidth()
            )

            BottomNavItem(
                label = stringResource(R.string.telefam_nav_contacts),
                icon = TelefamLucideIcons.Users,
                selected = activeTab == TelefamHomeTab.CONTACTS,
                testTag = "rail_tab_contacts",
                onClick = { onSelectTab(TelefamHomeTab.CONTACTS) },
                modifier = Modifier.fillMaxWidth()
            )

            BottomNavItem(
                label = stringResource(R.string.telefam_nav_feeds),
                icon = TelefamLucideIcons.FeedsStack,
                selected = activeTab == TelefamHomeTab.FEEDS,
                testTag = "rail_tab_feeds",
                onClick = { onSelectTab(TelefamHomeTab.FEEDS) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(1f))

            BottomAvatarNavItem(
                label = stringResource(R.string.telefam_nav_profile),
                avatarBytes = avatarBytes,
                ownerName = ownerName,
                selected = activeTab == TelefamHomeTab.PROFILE,
                testTag = "rail_tab_profile",
                onClick = { onSelectTab(TelefamHomeTab.PROFILE) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
