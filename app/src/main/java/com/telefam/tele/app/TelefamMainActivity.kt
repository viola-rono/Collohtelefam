package com.telefam.tele.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.telefam.tele.app.ui.auth.TelefamAuthRoute
import com.telefam.tele.app.ui.auth.TelefamAuthStep
import com.telefam.tele.app.ui.auth.TelefamAuthViewModel
import com.telefam.tele.app.ui.home.TelefamHomeScreen
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.TelefamTheme

class TelefamMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TelefamAuthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshSessionIfNeeded()
                        viewModel.syncPendingOnResume()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            TelefamTheme(themeMode = uiState.themeMode) {
                val colors = LocalTelefamColors.current
                when {
                    uiState.isInitializing -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.canvasBackground)
                        )
                    }

                    uiState.step == TelefamAuthStep.AUTHENTICATED -> {
                        TelefamHomeScreen(
                            activeTab = uiState.activeHomeTab,
                            profile = uiState.profile,
                            avatarBytes = uiState.avatarBytes,
                            backgroundBytesByKey = uiState.backgroundBytesByKey,
                            suggestedCountry = uiState.suggestedCountry,
                            isProfileRefreshing = uiState.isProfileRefreshing,
                            profileMessage = uiState.profileMessage,
                            contactsTab = uiState.contactsTab,
                            contactsSearchQuery = uiState.contactsSearchQuery,
                            contactsItems = uiState.contactsItems,
                            contactMediaBytesById = uiState.contactMediaBytesById,
                            isContactsInitialLoading = uiState.isContactsInitialLoading,
                            isContactsRefreshing = uiState.isContactsRefreshing,
                            isContactsLoadingMore = uiState.isContactsLoadingMore,
                            hasMoreContacts = uiState.hasMoreContacts,
                            selectedUserProfile = uiState.selectedUserProfile,
                            isUserProfileRefreshing = uiState.isUserProfileRefreshing,
                            connectionsSheetType = uiState.connectionsSheetType,
                            connectionsItems = uiState.connectionsItems,
                            isConnectionsLoading = uiState.isConnectionsLoading,
                            isConnectionsLoadingMore = uiState.isConnectionsLoadingMore,
                            hasMoreConnections = uiState.hasMoreConnections,
                            onClearProfileMessage = viewModel::clearProfileMessage,
                            onRefreshProfile = viewModel::pullToRefreshProfile,
                            onSaveProfileEdits = { name, username, bio, gender, countryIso ->
                                viewModel.saveProfileEdits(
                                    displayName = name,
                                    username = username,
                                    bio = bio,
                                    gender = gender,
                                    countryIso = countryIso,
                                    backgroundMediaIds = null,
                                    removeAvatar = false
                                )
                            },
                            onAvatarCropped = viewModel::stageCroppedAvatar,
                            onBackgroundCropped = viewModel::stageCroppedBackground,
                            onRemoveBackgroundAt = viewModel::removeBackgroundAt,
                            onSelectContactsTab = viewModel::selectContactsTab,
                            onContactsSearchQueryChange = viewModel::updateContactsSearchQuery,
                            onRefreshContacts = viewModel::refreshContacts,
                            onLoadMoreContacts = viewModel::loadMoreContacts,
                            onOpenUserProfile = viewModel::openUserProfile,
                            onCloseUserProfile = viewModel::closeUserProfile,
                            onRefreshUserProfile = viewModel::refreshSelectedUserProfile,
                            onToggleFollow = viewModel::toggleFollowUser,
                            onOpenConnections = viewModel::openConnectionsSheet,
                            onDismissConnections = viewModel::dismissConnectionsSheet,
                            onLoadMoreConnections = viewModel::loadMoreConnections,
                            onSaveContactNickname = viewModel::setContactNickname,
                            onBlockUser = viewModel::blockUser,
                            onSubmitUserReport = viewModel::submitUserReport,
                            activeHomeOverlay = uiState.activeHomeOverlay,
                            privacySettings = uiState.privacySettings,
                            appearanceSettings = uiState.appearanceSettings,
                            onOpenHomeOverlay = viewModel::openHomeOverlay,
                            onCloseHomeOverlay = viewModel::closeHomeOverlay,
                            onUpdatePrivacySettings = viewModel::updatePrivacySettings,
                            onSelectWallpaperTheme = viewModel::selectWallpaperTheme,
                            onSelectBubbleColor = viewModel::selectBubbleColor,
                            conversations = uiState.conversations,
                            activeChatPeer = uiState.activeChatPeer,
                            activeChatMessages = uiState.activeChatMessages,
                            activeChatMediaHistory = uiState.activeChatMediaHistory,
                            isPeerTyping = uiState.isPeerTyping,
                            activeSafetyNumber = uiState.activeSafetyNumber,
                            stickerCategory = uiState.stickerCategory,
                            stickerSearchQuery = uiState.stickerSearchQuery,
                            stickerItems = uiState.stickerItems,
                            stickerCachedBytesById = uiState.stickerCachedBytesById,
                            isStickersLoading = uiState.isStickersLoading,
                            isStickersLoadingMore = uiState.isStickersLoadingMore,
                            hasMoreStickers = uiState.hasMoreStickers,
                            onOpenChatWithUser = viewModel::openChatWithUser,
                            onCloseIndividualChat = viewModel::closeIndividualChat,
                            onOpenPeerProfileFromChat = viewModel::openPeerProfileFromChat,
                            onSendChatText = viewModel::sendTextMessage,
                            onSendChatSticker = viewModel::sendStickerMessage,
                            onSendGreetingSticker = viewModel::sendGreetingSticker,
                            onChatTypingChange = viewModel::updateTypingState,
                            onOpenChatMediaHistory = viewModel::openChatMediaHistory,
                            onUpdateChatMuteDuration = viewModel::updateChatMute,
                            onUpdateChatDisappearingTtl = viewModel::updateChatDisappearing,
                            onOpenVerifyE2ee = viewModel::openVerifyEncryption,
                            onTogglePeerSafetyVerified = viewModel::togglePeerVerified,
                            onSelectStickerCategory = viewModel::selectStickerCategory,
                            onStickerSearchQueryChange = viewModel::updateStickerSearchQuery,
                            onLoadMoreStickers = viewModel::loadMoreStickers,
                            onRequestStickerPreviewBytes = viewModel::ensureStickerPreviewBytes,
                            onRetryChatMessage = viewModel::retryChatMessage,
                            onSelectTab = viewModel::selectHomeTab,
                            onToggleTheme = viewModel::toggleThemeMode,
                            onSignOut = viewModel::signOut
                        )
                    }

                    else -> {
                        TelefamAuthRoute(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
