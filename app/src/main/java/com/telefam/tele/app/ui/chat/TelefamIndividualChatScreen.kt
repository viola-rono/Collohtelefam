package com.telefam.tele.app.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamBubbleStyle
import com.telefam.tele.app.data.TelefamChatDeliveryState
import com.telefam.tele.app.data.TelefamChatMessageItem
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamConversationUiItem
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamStickerItemDto
import com.telefam.tele.app.data.TelefamThemesCatalog
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.contacts.TelefamReportUserSheet
import com.telefam.tele.app.ui.settings.TelefamDecoratedBubble
import com.telefam.tele.app.ui.settings.TelefamThemeWallpaperLayer
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TelefamIndividualChatScreen(
    peer: TelefamContactSummaryDto,
    ownerUserId: String,
    conversation: TelefamConversationUiItem?,
    messages: List<TelefamChatMessageItem>,
    peerAvatarBytes: ByteArray?,
    isPeerTyping: Boolean,
    privacySettings: TelefamPrivacySettingsDto,
    appearanceSettings: TelefamAppearanceSettingsDto,
    stickerCategory: String,
    stickerSearchQuery: String,
    stickerItems: List<TelefamStickerItemDto>,
    stickerCachedBytesById: Map<String, ByteArray>,
    isStickersLoading: Boolean,
    isStickersLoadingMore: Boolean,
    hasMoreStickers: Boolean,
    onBack: () -> Unit,
    onOpenPeerProfile: () -> Unit,
    onSendTextMessage: (text: String, replyTo: TelefamChatMessageItem?) -> Unit,
    onSendStickerMessage: (item: TelefamStickerItemDto, replyTo: TelefamChatMessageItem?) -> Unit,
    onSendGreetingSticker: () -> Unit,
    onTypingChange: (Boolean) -> Unit,
    onOpenMediaHistory: () -> Unit,
    onUpdateMuteDurationSeconds: (Long) -> Unit,
    onUpdateDisappearingTtlSeconds: (Long) -> Unit,
    onOpenVerifyE2ee: () -> Unit,
    onBlockToggle: (Boolean) -> Unit,
    onSubmitReport: (reasonCode: String, details: String) -> Unit,
    onSelectStickerCategory: (String) -> Unit,
    onStickerSearchQueryChange: (String) -> Unit,
    onLoadMoreStickers: () -> Unit,
    onRequestStickerPreviewBytes: (TelefamStickerItemDto) -> Unit,
    onRetryMessage: (TelefamChatMessageItem) -> Unit = {},
    onComingSoon: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val theme = remember(appearanceSettings.themeId) {
        TelefamThemesCatalog.resolveTheme(appearanceSettings.themeId)
    }
    val bubbleStyle = remember(appearanceSettings.bubbleColorId) {
        TelefamThemesCatalog.resolveBubble(appearanceSettings.bubbleColorId)
    }

    var draftText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<TelefamChatMessageItem?>(null) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showMuteDialog by remember { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val isOnlineVisible = (conversation?.peerOnline == true) &&
        privacySettings.onlineIndicators != "NOBODY"
    val showTypingVisible = isPeerTyping && privacySettings.typingIndicators != "NOBODY"
    val isMuted = (conversation?.mutedUntilEpochMs ?: 0L) > System.currentTimeMillis()
    val currentTtl = conversation?.disappearingTtlSeconds ?: 0L
    val isBlocked = peer.relation.isBlockedByViewer

    val isAtBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) {
                true
            } else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0 && (isAtBottom || messages.lastOrNull()?.isOutgoing == true)) {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    val displayPeerName = peer.relation.nickname?.takeIf { it.isNotBlank() } ?: peer.displayName
    val subtitleText = when {
        showTypingVisible -> stringResource(R.string.telefam_chat_typing)
        isOnlineVisible -> stringResource(R.string.telefam_chat_online)
        conversation?.peerLastSeenEpochMs != null -> {
            val ageMs = System.currentTimeMillis() - conversation.peerLastSeenEpochMs
            if (ageMs < 7L * 86_400_000L) {
                stringResource(R.string.telefam_chat_last_seen_recently)
            } else {
                stringResource(R.string.telefam_chat_last_seen_long_ago)
            }
        }
        else -> stringResource(R.string.telefam_chat_last_seen_recently)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("individual_chat_screen")
    ) {
        TelefamThemeWallpaperLayer(
            theme = theme,
            isDark = isDark,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating translucent 3-pill header
            ChatFloatingTopHeader(
                displayName = displayPeerName,
                subtitle = subtitleText,
                isOnline = isOnlineVisible,
                isTyping = showTypingVisible,
                isMuted = isMuted,
                disappearingTtlSeconds = currentTtl,
                isBlocked = isBlocked,
                avatarBytes = peerAvatarBytes,
                accentColor = Color(bubbleStyle.startHex),
                showMoreMenu = showMoreMenu,
                onShowMoreMenuChange = { showMoreMenu = it },
                onBack = onBack,
                onOpenPeerProfile = onOpenPeerProfile,
                onCallClick = onComingSoon,
                onMediaHistoryClick = {
                    showMoreMenu = false
                    onOpenMediaHistory()
                },
                onMuteClick = {
                    showMoreMenu = false
                    showMuteDialog = true
                },
                onDisappearingClick = {
                    showMoreMenu = false
                    showDisappearingDialog = true
                },
                onVerifyE2eeClick = {
                    showMoreMenu = false
                    onOpenVerifyE2ee()
                },
                onBlockClick = {
                    showMoreMenu = false
                    showBlockConfirm = true
                },
                onReportClick = {
                    showMoreMenu = false
                    showReportSheet = true
                }
            )

            // Message timeline / Empty greeting state
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xBD151722),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .testTag("chat_empty_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.telefam_chat_empty_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.telefam_chat_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                    color = Color.White.copy(alpha = 0.82f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Background-less tappable waving fox inside golden ring
                        TelefamWavingFoxGreetingSticker(
                            onClick = onSendGreetingSticker,
                            size = 156.dp
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("chat_messages_list"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = messages,
                            key = { _, item -> item.messageId }
                        ) { index, msg ->
                            val showDatePill = index == 0 ||
                                !isSameCalendarDay(messages[index - 1].createdAtEpochMs, msg.createdAtEpochMs)

                            if (showDatePill) {
                                ChatDateSeparatorPill(epochMs = msg.createdAtEpochMs)
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            ChatMessageBubbleRow(
                                message = msg,
                                bubbleStyle = bubbleStyle,
                                isDark = isDark,
                                cachedStickerBytes = msg.stickerId?.let { stickerCachedBytesById[it] },
                                onRequestStickerBytes = {
                                    if (!msg.stickerId.isNullOrBlank() && !msg.stickerUrl.isNullOrBlank()) {
                                        onRequestStickerPreviewBytes(
                                            TelefamStickerItemDto(
                                                stickerId = msg.stickerId,
                                                category = msg.contentKind,
                                                title = msg.stickerTitle.orEmpty(),
                                                emoji = msg.stickerEmoji.orEmpty(),
                                                mediaUrl = msg.stickerUrl
                                            )
                                        )
                                    }
                                },
                                onSwipeToReply = { replyTarget = msg },
                                onRetry = { onRetryMessage(msg) }
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isAtBottom,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 12.dp)
                    ) {
                        Surface(
                            onClick = {
                                scope.launch {
                                    if (messages.isNotEmpty()) {
                                        listState.animateScrollToItem(messages.lastIndex)
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = Color(bubbleStyle.startHex),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("chat_scroll_bottom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = TelefamLucideIcons.ChevronDown,
                                    contentDescription = stringResource(R.string.telefam_cd_scroll_bottom),
                                    tint = Color(bubbleStyle.textHex),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Reply bar above composer
            AnimatedVisibility(visible = replyTarget != null) {
                replyTarget?.let { target ->
                    val senderLabel = if (target.senderId == ownerUserId) {
                        stringResource(R.string.telefam_nav_profile)
                    } else {
                        displayPeerName
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xDE1B1D27) else Color(0xECFFFFFF),
                        border = BorderStroke(1.dp, Color(bubbleStyle.startHex).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("chat_reply_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(bubbleStyle.startHex))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = senderLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(bubbleStyle.startHex),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatReplySummary(target),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.homeMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { replyTarget = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.X,
                                    contentDescription = stringResource(R.string.telefam_close),
                                    tint = colors.homeMutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Composer bar
            ChatComposerBar(
                draftText = draftText,
                bubbleStyle = bubbleStyle,
                isDark = isDark,
                onDraftTextChange = { next ->
                    val wasBlank = draftText.isBlank()
                    draftText = next
                    val isNowBlank = next.isBlank()
                    if (wasBlank != isNowBlank) {
                        onTypingChange(!isNowBlank)
                    }
                },
                onOpenGifPicker = {
                    onSelectStickerCategory("GIF")
                    showStickerSheet = true
                },
                onOpenStickerPicker = {
                    onSelectStickerCategory("STICKER")
                    showStickerSheet = true
                },
                onGiftClick = onComingSoon,
                onAttachClick = onComingSoon,
                onMicClick = onComingSoon,
                onSendClick = {
                    val trimmed = draftText.trim()
                    if (trimmed.isNotEmpty()) {
                        onSendTextMessage(trimmed, replyTarget)
                        draftText = ""
                        replyTarget = null
                        onTypingChange(false)
                    }
                },
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            )
        }
    }

    if (showStickerSheet) {
        TelefamStickerPickerSheet(
            activeCategory = stickerCategory,
            searchQuery = stickerSearchQuery,
            items = stickerItems,
            cachedBytesByStickerId = stickerCachedBytesById,
            isLoading = isStickersLoading,
            isLoadingMore = isStickersLoadingMore,
            hasMore = hasMoreStickers,
            bubbleStyle = bubbleStyle,
            onSelectCategory = onSelectStickerCategory,
            onSearchQueryChange = onStickerSearchQueryChange,
            onLoadMore = onLoadMoreStickers,
            onRequestPreviewBytes = onRequestStickerPreviewBytes,
            onSendItem = { item ->
                onSendStickerMessage(item, replyTarget)
                replyTarget = null
            },
            onDismiss = { showStickerSheet = false }
        )
    }

    if (showMuteDialog) {
        TelefamMuteDurationDialog(
            isCurrentlyMuted = isMuted,
            accentColor = Color(bubbleStyle.startHex),
            onSelectDurationSeconds = onUpdateMuteDurationSeconds,
            onDismiss = { showMuteDialog = false }
        )
    }

    if (showDisappearingDialog) {
        TelefamDisappearingTimerDialog(
            currentTtlSeconds = currentTtl,
            accentColor = Color(bubbleStyle.startHex),
            onSelectTtlSeconds = onUpdateDisappearingTtlSeconds,
            onDismiss = { showDisappearingDialog = false }
        )
    }

    if (showBlockConfirm) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = stringResource(R.string.telefam_block_confirm_title, peer.displayName),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.telefam_block_confirm_body),
                    color = colors.homeMutedText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockConfirm = false
                        onBlockToggle(!isBlocked)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandCrimson)
                ) {
                    Text(
                        text = stringResource(
                            if (isBlocked) R.string.telefam_menu_unblock else R.string.telefam_menu_block
                        ),
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) {
                    Text(stringResource(R.string.telefam_cancel), color = colors.textPrimary)
                }
            }
        )
    }

    if (showReportSheet) {
        TelefamReportUserSheet(
            onDismiss = { showReportSheet = false },
            onSubmit = { reason, details ->
                onSubmitReport(reason, details)
            }
        )
    }
}

@Composable
private fun ChatFloatingTopHeader(
    displayName: String,
    subtitle: String,
    isOnline: Boolean,
    isTyping: Boolean,
    isMuted: Boolean,
    disappearingTtlSeconds: Long,
    isBlocked: Boolean,
    avatarBytes: ByteArray?,
    accentColor: Color,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenPeerProfile: () -> Unit,
    onCallClick: () -> Unit,
    onMediaHistoryClick: () -> Unit,
    onMuteClick: () -> Unit,
    onDisappearingClick: () -> Unit,
    onVerifyE2eeClick: () -> Unit,
    onBlockClick: () -> Unit,
    onReportClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pillBg = if (isDark) Color(0xCF181A24) else Color(0xDCFFFFFF)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val pillFg = if (isDark) Color.White else Color(0xFF141824)
    val pillSub = if (isTyping) {
        accentColor
    } else if (isOnline) {
        Color(0xFF10B981)
    } else if (isDark) {
        Color(0xFFB4B9C9)
    } else {
        Color(0xFF5A6275)
    }

    Row(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left circular Back pill
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(44.dp)
                .testTag("chat_back_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = TelefamLucideIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.telefam_back),
                    tint = pillFg,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Center peer info capsule
        Surface(
            onClick = onOpenPeerProfile,
            shape = RoundedCornerShape(24.dp),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("chat_header_peer_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    TelefamContactAvatar(
                        displayName = displayName,
                        avatarBytes = avatarBytes,
                        size = 34.dp
                    )
                    if (isOnline) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10C800))
                                .border(1.5.dp, pillBg, CircleShape)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            ),
                            color = pillFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isMuted) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = TelefamLucideIcons.BellOff,
                                contentDescription = null,
                                tint = pillSub,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        if (disappearingTtlSeconds > 0L) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = TelefamLucideIcons.Timer,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = if (isTyping || isOnline) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = pillSub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Right Phone + 3-dots capsule
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.height(44.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCallClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("chat_call_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Phone,
                        contentDescription = stringResource(R.string.telefam_cd_call),
                        tint = pillFg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { onShowMoreMenuChange(true) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("chat_more_button")
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.EllipsisVertical,
                            contentDescription = stringResource(R.string.telefam_cd_more_options),
                            tint = pillFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { onShowMoreMenuChange(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.telefam_chat_menu_media_history)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = TelefamLucideIcons.ImageIcon,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_media_history"),
                            onClick = onMediaHistoryClick
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (isMuted) R.string.telefam_chat_menu_unmute else R.string.telefam_chat_menu_mute
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isMuted) TelefamLucideIcons.Bell else TelefamLucideIcons.BellOff,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_mute"),
                            onClick = onMuteClick
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.telefam_chat_menu_disappearing)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = TelefamLucideIcons.Timer,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_disappearing"),
                            onClick = onDisappearingClick
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.telefam_chat_menu_verify_e2ee)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = TelefamLucideIcons.ShieldCheck,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_verify_e2ee"),
                            onClick = onVerifyE2eeClick
                        )
                        HorizontalDivider(color = colors.dividerColor.copy(alpha = 0.45f))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (isBlocked) R.string.telefam_menu_unblock else R.string.telefam_menu_block
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = TelefamLucideIcons.Ban,
                                    contentDescription = null,
                                    tint = colors.brandCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_block"),
                            onClick = onBlockClick
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.telefam_menu_report)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = TelefamLucideIcons.Flag,
                                    contentDescription = null,
                                    tint = colors.brandCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("chat_menu_report"),
                            onClick = onReportClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatDateSeparatorPill(epochMs: Long) {
    val label = remember(epochMs) { formatDayPill(epochMs) }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0x8814161F),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageBubbleRow(
    message: TelefamChatMessageItem,
    bubbleStyle: TelefamBubbleStyle,
    isDark: Boolean,
    cachedStickerBytes: ByteArray?,
    onRequestStickerBytes: () -> Unit,
    onSwipeToReply: () -> Unit,
    onRetry: () -> Unit = {}
) {
    val colors = LocalTelefamColors.current
    val haptic = LocalHapticFeedback.current
    var dragOffsetPx by remember(message.messageId) { mutableFloatStateOf(0f) }
    val isMediaSticker = message.contentKind in setOf("STICKER", "GIF", "CLIP", "EMOJI")
    val isFailedOutgoing = message.isOutgoing && message.deliveryState == TelefamChatDeliveryState.FAILED.name

    LaunchedEffect(message.messageId, message.stickerId) {
        if (isMediaSticker && cachedStickerBytes == null) {
            onRequestStickerBytes()
        }
    }

    val incomingBg = if (isDark) Color(0xDE1F2330) else Color(0xEDFFFFFF)
    val incomingText = if (isDark) Color(0xFFF3F5FA) else Color(0xFF171E2E)
    val timeText = remember(message.createdAtEpochMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAtEpochMs))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isFailedOutgoing) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.telefam_chat_tap_to_retry),
                        onClick = onRetry
                    )
                } else {
                    Modifier
                }
            )
            .pointerInput(message.messageId) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetPx > 64f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeToReply()
                        }
                        dragOffsetPx = 0f
                    },
                    onDragCancel = { dragOffsetPx = 0f },
                    onHorizontalDrag = { _, delta ->
                        dragOffsetPx = (dragOffsetPx + delta).coerceIn(0f, 110f)
                    }
                )
            }
            .testTag("chat_message_${message.messageId}")
    ) {
        if (dragOffsetPx > 14f) {
            Icon(
                imageVector = TelefamLucideIcons.Reply,
                contentDescription = null,
                tint = Color(bubbleStyle.startHex),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(20.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffsetPx.roundToInt(), 0) },
            horizontalArrangement = if (message.isOutgoing) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom
        ) {
            if (isFailedOutgoing) {
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chat_retry_${message.messageId}")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.AlertCircle,
                        contentDescription = stringResource(R.string.telefam_chat_tap_to_retry),
                        tint = colors.brandCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (isMediaSticker) {
                // Background-less animated sticker/GIF/clip + compact translucent timestamp pill
                Column(
                    horizontalAlignment = if (message.isOutgoing) Alignment.End else Alignment.Start
                ) {
                    if (!message.replyPreviewText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (message.isOutgoing) Color(bubbleStyle.startHex).copy(alpha = 0.88f) else incomingBg,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            ReplyQuoteBlock(
                                senderName = message.replySenderName.orEmpty(),
                                preview = message.replyPreviewText,
                                stripeColor = if (message.isOutgoing) Color.White else Color(bubbleStyle.startHex),
                                titleColor = if (message.isOutgoing) Color(bubbleStyle.textHex) else Color(bubbleStyle.startHex),
                                bodyColor = if (message.isOutgoing) Color(bubbleStyle.textHex).copy(alpha = 0.88f) else incomingText.copy(alpha = 0.8f)
                            )
                        }
                    }

                    TelefamAnimatedStickerArtwork(
                        stickerId = message.stickerId,
                        mediaUrl = message.stickerUrl,
                        category = message.contentKind,
                        title = message.stickerTitle ?: message.text,
                        emoji = message.stickerEmoji,
                        cachedBytes = cachedStickerBytes,
                        size = 138.dp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x9912141E)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            if (message.isOutgoing) {
                                Spacer(modifier = Modifier.width(4.dp))
                                DeliveryStateIcon(
                                    deliveryState = message.deliveryState,
                                    tint = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }
            } else if (message.isOutgoing) {
                TelefamDecoratedBubble(
                    style = bubbleStyle,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 5.dp
                    ),
                    modifier = Modifier.widthIn(min = 72.dp, max = 296.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                        if (!message.replyPreviewText.isNullOrBlank()) {
                            ReplyQuoteBlock(
                                senderName = message.replySenderName.orEmpty(),
                                preview = message.replyPreviewText,
                                stripeColor = Color(bubbleStyle.textHex),
                                titleColor = Color(bubbleStyle.textHex),
                                bodyColor = Color(bubbleStyle.textHex).copy(alpha = 0.84f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = Color(bubbleStyle.textHex)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color(bubbleStyle.textHex).copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            DeliveryStateIcon(
                                deliveryState = message.deliveryState,
                                tint = Color(bubbleStyle.textHex).copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomEnd = 18.dp,
                        bottomStart = 5.dp
                    ),
                    color = incomingBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier.widthIn(min = 72.dp, max = 296.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                        if (!message.replyPreviewText.isNullOrBlank()) {
                            ReplyQuoteBlock(
                                senderName = message.replySenderName.orEmpty(),
                                preview = message.replyPreviewText,
                                stripeColor = Color(bubbleStyle.startHex),
                                titleColor = Color(bubbleStyle.startHex),
                                bodyColor = incomingText.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp
                            ),
                            color = incomingText
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = incomingText.copy(alpha = 0.62f),
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyQuoteBlock(
    senderName: String,
    preview: String,
    stripeColor: Color,
    titleColor: Color,
    bodyColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(stripeColor.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(stripeColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            if (senderName.isNotBlank()) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = bodyColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeliveryStateIcon(
    deliveryState: String,
    tint: Color
) {
    val colors = LocalTelefamColors.current
    when (deliveryState) {
        TelefamChatDeliveryState.FAILED.name -> {
            Icon(
                imageVector = TelefamLucideIcons.AlertCircle,
                contentDescription = stringResource(R.string.telefam_chat_tap_to_retry),
                tint = colors.brandCrimson,
                modifier = Modifier.size(13.dp)
            )
        }
        TelefamChatDeliveryState.PENDING.name -> {
            Icon(
                imageVector = TelefamLucideIcons.Clock,
                contentDescription = null,
                tint = tint.copy(alpha = 0.85f),
                modifier = Modifier.size(12.dp)
            )
        }
        TelefamChatDeliveryState.SENT.name -> {
            Icon(
                imageVector = TelefamLucideIcons.Check,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
        TelefamChatDeliveryState.READ.name -> {
            Icon(
                imageVector = TelefamLucideIcons.CheckCheck,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(14.dp)
            )
        }
        else -> {
            Icon(
                imageVector = TelefamLucideIcons.CheckCheck,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ChatComposerBar(
    draftText: String,
    bubbleStyle: TelefamBubbleStyle,
    isDark: Boolean,
    onDraftTextChange: (String) -> Unit,
    onOpenGifPicker: () -> Unit,
    onOpenStickerPicker: () -> Unit,
    onGiftClick: () -> Unit,
    onAttachClick: () -> Unit,
    onMicClick: () -> Unit,
    onSendClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barBg = if (isDark) Color(0xDF181A24) else Color(0xEBFFFFFF)
    val barBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val barFg = if (isDark) Color.White else Color(0xFF151923)
    val hintColor = if (isDark) Color(0xFF9BA1B2) else Color(0xFF6B7280)
    val accent = Color(bubbleStyle.startHex)

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = barBg,
            border = BorderStroke(1.dp, barBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp, max = 128.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // GIF rounded badge pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.3.dp, hintColor, RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onOpenGifPicker)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("chat_gif_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.telefam_chat_gif_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = hintColor
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (draftText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.telefam_chat_message_hint),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = hintColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 2000) onDraftTextChange(it) },
                        maxLines = 5,
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp,
                            color = barFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_message_input")
                    )
                }

                IconButton(
                    onClick = onOpenStickerPicker,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chat_sticker_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Smile,
                        contentDescription = stringResource(R.string.telefam_cd_stickers),
                        tint = hintColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onGiftClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chat_gift_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Gift,
                        contentDescription = stringResource(R.string.telefam_cd_gift),
                        tint = hintColor,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onAttachClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("chat_attach_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Paperclip,
                        contentDescription = stringResource(R.string.telefam_cd_attach),
                        tint = hintColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Circular Send / Mic FAB tinted with active bubble gradient
        val hasText = draftText.isNotBlank()
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color(bubbleStyle.startHex).copy(alpha = 0.5f),
                    spotColor = Color(bubbleStyle.endHex).copy(alpha = 0.5f)
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(bubbleStyle.startHex), Color(bubbleStyle.endHex))
                    )
                )
                .clickable(
                    role = Role.Button,
                    onClick = if (hasText) onSendClick else onMicClick
                )
                .testTag(if (hasText) "chat_send_button" else "chat_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (hasText) TelefamLucideIcons.Send else TelefamLucideIcons.Mic,
                contentDescription = stringResource(
                    if (hasText) R.string.telefam_send else R.string.telefam_cd_voice_note
                ),
                tint = Color(bubbleStyle.textHex),
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

private fun formatReplySummary(msg: TelefamChatMessageItem): String {
    return when (msg.contentKind) {
        "STICKER" -> "${msg.stickerEmoji.orEmpty()} Sticker".trim()
        "GIF" -> "${msg.stickerEmoji.orEmpty()} GIF".trim()
        "CLIP" -> "${msg.stickerEmoji.orEmpty()} Clip".trim()
        "EMOJI" -> msg.stickerEmoji.orEmpty().ifBlank { msg.text }
        else -> msg.text
    }
}

private fun isSameCalendarDay(tsA: Long, tsB: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = tsA }
    val b = Calendar.getInstance().apply { timeInMillis = tsB }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

private fun formatDayPill(epochMs: Long): String {
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochMs))
}
