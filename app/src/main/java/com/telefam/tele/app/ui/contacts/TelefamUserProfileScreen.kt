package com.telefam.tele.app.ui.contacts

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamClientProfileSanitizer
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.ui.auth.TelefamConnectionsListType
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import kotlinx.coroutines.delay

private enum class TelefamPublicProfileTab {
    POSTS,
    REPOSTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelefamUserProfileScreen(
    user: TelefamContactSummaryDto,
    mediaBytesById: Map<String, ByteArray>,
    isRefreshing: Boolean,
    connectionsSheetType: TelefamConnectionsListType?,
    connectionsItems: List<TelefamContactSummaryDto>,
    isConnectionsLoading: Boolean,
    isConnectionsLoadingMore: Boolean,
    hasMoreConnections: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFollow: (targetUserId: String, follow: Boolean) -> Unit,
    onOpenConnections: (TelefamConnectionsListType) -> Unit,
    onDismissConnections: () -> Unit,
    onLoadMoreConnections: () -> Unit,
    onSelectConnectionUser: (TelefamContactSummaryDto) -> Unit,
    onSaveNickname: (nickname: String) -> Unit,
    onBlockToggle: (block: Boolean) -> Unit,
    onSubmitReport: (reasonCode: String, details: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onComingSoon: () -> Unit,
    onMessageClick: () -> Unit = onComingSoon,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val context = LocalContext.current
    val linkCopiedMsg = stringResource(R.string.telefam_link_copied)

    BackHandler(onBack = onBack)

    var activeFeedTab by remember { mutableStateOf(TelefamPublicProfileTab.POSTS) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showAvatarLightbox by remember { mutableStateOf(false) }
    var showNicknameDialog by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }

    val avatarBytes = user.avatarMediaId?.let { mediaBytesById[it] }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(colors.homeBodySurface)
            .testTag("telefam_user_profile_screen")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 720.dp else 600.dp)
                        .fillMaxWidth()
                ) {
                    UserProfileCoverAndIdentity(
                        user = user,
                        avatarBytes = avatarBytes,
                        mediaBytesById = mediaBytesById,
                        showMoreMenu = showMoreMenu,
                        onShowMoreMenuChange = { showMoreMenu = it },
                        onBack = onBack,
                        onAvatarClick = { showAvatarLightbox = true },
                        onGiveNicknameClick = {
                            showMoreMenu = false
                            showNicknameDialog = true
                        },
                        onCopyLinkClick = {
                            showMoreMenu = false
                            val link = user.profileLink.ifBlank { "https://telefam.app/@${user.username}" }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Telefam Profile", link))
                            onShowMessage(linkCopiedMsg)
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bio full-width below avatar header
                    if (user.bio.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = user.bio,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_profile_bio")
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // 3-Column Stats Row (Followers | Following | Subscribers)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserStatColumn(
                            count = formatCompactStat(user.followersCount),
                            label = stringResource(R.string.telefam_profile_followers),
                            onClick = { onOpenConnections(TelefamConnectionsListType.FOLLOWERS) },
                            testTag = "user_profile_followers_stat",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(colors.dividerColor)
                        )
                        UserStatColumn(
                            count = formatCompactStat(user.followingCount),
                            label = stringResource(R.string.telefam_profile_following),
                            onClick = { onOpenConnections(TelefamConnectionsListType.FOLLOWING) },
                            testTag = "user_profile_following_stat",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(colors.dividerColor)
                        )
                        UserStatColumn(
                            count = formatCompactStat(user.subscribersCount),
                            label = stringResource(R.string.telefam_profile_subscribers),
                            onClick = { onOpenConnections(TelefamConnectionsListType.SUBSCRIBERS) },
                            testTag = "user_profile_subscribers_stat",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // 3-Button Action Row: Follow/Follow Back/Following/Friends | Message | Subscribe
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TelefamRelationshipPillButton(
                            relation = user.relation,
                            onClick = {
                                onToggleFollow(user.userId, !user.relation.followingByViewer)
                            },
                            testTag = "user_profile_follow_button",
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        )

                        Surface(
                            onClick = onMessageClick,
                            shape = RoundedCornerShape(23.dp),
                            color = colors.cardBackground,
                            border = BorderStroke(1.dp, colors.dividerColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("user_profile_message_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.MessageCircle,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.telefam_message),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onComingSoon,
                            shape = RoundedCornerShape(23.dp),
                            color = colors.brandCrimson,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("user_profile_subscribe_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Crown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.telefam_subscribe),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Posts / Reposts Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PublicFeedTabPill(
                            icon = TelefamLucideIcons.LayoutGrid,
                            label = stringResource(R.string.telefam_profile_tab_posts),
                            selected = activeFeedTab == TelefamPublicProfileTab.POSTS,
                            onClick = { activeFeedTab = TelefamPublicProfileTab.POSTS },
                            testTag = "user_profile_tab_posts"
                        )
                        PublicFeedTabPill(
                            icon = TelefamLucideIcons.Repeat2,
                            label = stringResource(R.string.telefam_profile_tab_reposts),
                            selected = activeFeedTab == TelefamPublicProfileTab.REPOSTS,
                            onClick = { activeFeedTab = TelefamPublicProfileTab.REPOSTS },
                            testTag = "user_profile_tab_reposts"
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Future Posts placeholder
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.inputSurface.copy(alpha = 0.55f))
                            .border(1.dp, colors.dividerColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(colors.homeIconBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeFeedTab == TelefamPublicProfileTab.POSTS) {
                                    TelefamLucideIcons.LayoutGrid
                                } else {
                                    TelefamLucideIcons.Repeat2
                                },
                                contentDescription = null,
                                tint = colors.brandCrimson,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(
                                if (activeFeedTab == TelefamPublicProfileTab.POSTS) {
                                    R.string.telefam_profile_tab_posts
                                } else {
                                    R.string.telefam_profile_tab_reposts
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.telefam_coming_soon),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = colors.homeMutedText
                        )
                    }

                    Spacer(modifier = Modifier.height(36.dp))
                }
            }
        }
    }

    if (showAvatarLightbox) {
        UserProfileAvatarLightbox(
            displayName = user.displayName,
            avatarBytes = avatarBytes,
            onDismiss = { showAvatarLightbox = false }
        )
    }

    if (showNicknameDialog) {
        UserNicknameDialog(
            initialNickname = user.relation.nickname.orEmpty(),
            onSave = { nick ->
                showNicknameDialog = false
                onSaveNickname(nick)
            },
            onDismiss = { showNicknameDialog = false }
        )
    }

    if (showBlockConfirm) {
        val isBlocked = user.relation.isBlockedByViewer
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = stringResource(
                        if (isBlocked) R.string.telefam_menu_unblock else R.string.telefam_block_confirm_title
                    ),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.telefam_block_confirm_body),
                    color = colors.textSecondary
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
                    Text(
                        text = stringResource(R.string.telefam_cancel),
                        color = colors.textPrimary
                    )
                }
            }
        )
    }

    if (showReportSheet) {
        TelefamReportUserSheet(
            onDismiss = { showReportSheet = false },
            onSubmit = { reasonCode, details ->
                onSubmitReport(reasonCode, details)
            }
        )
    }

    if (connectionsSheetType != null) {
        TelefamConnectionsModalSheet(
            type = connectionsSheetType,
            items = connectionsItems,
            mediaBytesById = mediaBytesById,
            isLoading = isConnectionsLoading,
            isLoadingMore = isConnectionsLoadingMore,
            hasMore = hasMoreConnections,
            onLoadMore = onLoadMoreConnections,
            onSelectUser = onSelectConnectionUser,
            onToggleFollow = onToggleFollow,
            onDismiss = onDismissConnections
        )
    }
}

@Composable
private fun UserProfileCoverAndIdentity(
    user: TelefamContactSummaryDto,
    avatarBytes: ByteArray?,
    mediaBytesById: Map<String, ByteArray>,
    showMoreMenu: Boolean,
    onShowMoreMenuChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onAvatarClick: () -> Unit,
    onGiveNicknameClick: () -> Unit,
    onCopyLinkClick: () -> Unit,
    onBlockClick: () -> Unit,
    onReportClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val density = LocalDensity.current
    val statusBarTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val bannerHeight = 200.dp + statusBarTop

    val bgKeys = user.backgroundMediaIds
    var activeBgIndex by remember(bgKeys) { mutableIntStateOf(0) }
    LaunchedEffect(bgKeys) {
        activeBgIndex = 0
        if (bgKeys.size > 1) {
            while (true) {
                delay(5_000L)
                activeBgIndex = (activeBgIndex + 1) % bgKeys.size
            }
        }
    }

    val activeKey = bgKeys.getOrNull(activeBgIndex)
    val activeBgBytes = activeKey?.let { mediaBytesById[it] }
    val country = remember(user.countryIso) { TelefamCountries.findByIso(user.countryIso) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
        ) {
            AnimatedContent(
                targetState = activeKey to activeBgBytes,
                transitionSpec = { fadeIn(tween(650)) togetherWith fadeOut(tween(650)) },
                label = "user_profile_cover_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { (key, bytes) ->
                val bmp = remember(key, bytes) {
                    bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = stringResource(R.string.telefam_cd_cover_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    UserScenicCoverBanner(modifier = Modifier.fillMaxSize())
                }
            }

            if (bgKeys.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    bgKeys.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == activeBgIndex) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == activeBgIndex) Color.White else Color.White.copy(alpha = 0.45f)
                                )
                        )
                    }
                }
            }

            // Floating Back button (top-left)
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = statusBarTop + 10.dp, start = 12.dp)
                    .size(48.dp)
                    .testTag("user_profile_back_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.telefam_cd_back),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Floating 3-dots menu button (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusBarTop + 10.dp, end = 12.dp)
            ) {
                IconButton(
                    onClick = { onShowMoreMenuChange(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("user_profile_more_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.EllipsisVertical,
                            contentDescription = stringResource(R.string.telefam_cd_more_options),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { onShowMoreMenuChange(false) },
                    containerColor = colors.cardBackground
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.telefam_menu_give_nickname), color = colors.textPrimary) },
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Tag, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        },
                        onClick = onGiveNicknameClick
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.telefam_menu_copy_link), color = colors.textPrimary) },
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Link2, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        },
                        onClick = onCopyLinkClick
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (user.relation.isBlockedByViewer) R.string.telefam_menu_unblock else R.string.telefam_menu_block
                                ),
                                color = colors.brandCrimson
                            )
                        },
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Ban, contentDescription = null, tint = colors.brandCrimson, modifier = Modifier.size(18.dp))
                        },
                        onClick = onBlockClick
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.telefam_menu_report), color = colors.brandCrimson) },
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Flag, contentDescription = null, tint = colors.brandCrimson, modifier = Modifier.size(18.dp))
                        },
                        onClick = onReportClick
                    )
                }
            }
        }

        // Identity text right next to overlapping avatar (matching Image 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = bannerHeight + 10.dp, start = 142.dp, end = 16.dp)
        ) {
            Text(
                text = user.displayName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("user_profile_display_name")
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    append("@")
                    append(user.username)
                    if (country != null) {
                        append("  ")
                        append(country.flagEmoji)
                        append(" ")
                        append(country.name)
                    }
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = colors.homeMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("user_profile_username")
            )
            if (!user.relation.nickname.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.homeIconBadgeBg
                ) {
                    Text(
                        text = user.relation.nickname,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.brandCrimson,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Overlapping tappable circular avatar
        Box(
            modifier = Modifier
                .padding(top = bannerHeight - 54.dp, start = 16.dp)
                .size(114.dp)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(colors.homeBodySurface)
                .padding(4.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAvatarClick)
                .testTag("user_profile_avatar")
        ) {
            TelefamContactAvatar(
                displayName = user.displayName,
                avatarBytes = avatarBytes,
                size = 106.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun UserScenicCoverBanner(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF4A1942),
                    Color(0xFFD94F26),
                    Color(0xFFFFB347),
                    Color(0xFF1F3B4D)
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF2A6), Color(0xFFFF9A2E).copy(alpha = 0f)),
                center = Offset(w * 0.44f, h * 0.52f),
                radius = w * 0.34f
            ),
            center = Offset(w * 0.44f, h * 0.52f),
            radius = w * 0.34f
        )
        val mountainBack = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.25f, h * 0.48f)
            lineTo(w * 0.55f, h * 0.66f)
            lineTo(w * 0.80f, h * 0.38f)
            lineTo(w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = mountainBack, color = Color(0xFF28203B).copy(alpha = 0.72f))
    }
}

@Composable
private fun UserStatColumn(
    count: String,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = colors.homeMutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun PublicFeedTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalTelefamColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) colors.brandCrimson else colors.cardBackground,
        border = if (selected) null else BorderStroke(1.dp, colors.dividerColor),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else colors.textPrimary
            )
        }
    }
}

@Composable
private fun UserProfileAvatarLightbox(
    displayName: String,
    avatarBytes: ByteArray?,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
                .testTag("user_profile_avatar_lightbox"),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 16.dp)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.X,
                    contentDescription = stringResource(R.string.telefam_close),
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            TelefamContactAvatar(
                displayName = displayName,
                avatarBytes = avatarBytes,
                size = 260.dp,
                modifier = Modifier.padding(24.dp)
            )
        }
    }
}

@Composable
private fun UserNicknameDialog(
    initialNickname: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    var draft by remember(initialNickname) { mutableStateOf(initialNickname) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.telefam_menu_give_nickname),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 40) draft = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.telefam_nickname_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nickname_input_field")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(TelefamClientProfileSanitizer.sanitizeNickname(draft)) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.brandCrimson)
            ) {
                Text(stringResource(R.string.telefam_save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.telefam_cancel), color = colors.textPrimary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TelefamReportUserSheet(
    onDismiss: () -> Unit,
    onSubmit: (reasonCode: String, details: String) -> Unit
) {
    val colors = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableIntStateOf(1) }
    var selectedReason by remember { mutableStateOf("SPAM_BOT") }
    var details by remember { mutableStateOf("") }

    val reasons = listOf(
        "SPAM_BOT" to R.string.telefam_report_reason_spam,
        "HARASSMENT" to R.string.telefam_report_reason_harassment,
        "IMPERSONATION" to R.string.telefam_report_reason_impersonation,
        "SCAM_FRAUD" to R.string.telefam_report_reason_scam,
        "INAPPROPRIATE" to R.string.telefam_report_reason_inappropriate,
        "OTHER" to R.string.telefam_report_reason_other
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("report_user_sheet")
        ) {
            when (step) {
                1 -> {
                    Text(
                        text = stringResource(R.string.telefam_report_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.telefam_report_step_reason),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.homeMutedText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    reasons.forEach { (code, labelRes) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedReason = code }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedReason == code,
                                onClick = { selectedReason = code },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.brandCrimson)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { step = 2 },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.brandCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("report_step1_next")
                    ) {
                        Text(stringResource(R.string.telefam_next), color = Color.White)
                    }
                }

                2 -> {
                    Text(
                        text = stringResource(R.string.telefam_report_step_details),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 400) details = it },
                        minLines = 3,
                        maxLines = 5,
                        placeholder = { Text(stringResource(R.string.telefam_report_details_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_details_field")
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.telefam_back), color = colors.textPrimary)
                        }
                        Button(
                            onClick = {
                                onSubmit(
                                    selectedReason,
                                    TelefamClientProfileSanitizer.sanitizeReportDetails(details)
                                )
                                step = 3
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.brandCrimson),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_submit_button")
                        ) {
                            Text(stringResource(R.string.telefam_submit), color = Color.White)
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.CheckCircle2,
                            contentDescription = null,
                            tint = colors.emeraldBezelMid,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.telefam_report_submitted_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.telefam_report_submitted_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.homeMutedText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.brandCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("report_done_button")
                        ) {
                            Text(stringResource(R.string.telefam_done), color = Color.White)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelefamConnectionsModalSheet(
    type: TelefamConnectionsListType,
    items: List<TelefamContactSummaryDto>,
    mediaBytesById: Map<String, ByteArray>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onSelectUser: (TelefamContactSummaryDto) -> Unit,
    onToggleFollow: (targetUserId: String, follow: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            layout.totalItemsCount > 0 && last >= layout.totalItemsCount - 3
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoadingMore) {
        if (shouldLoadMore && hasMore && !isLoadingMore) {
            onLoadMore()
        }
    }

    val titleRes = when (type) {
        TelefamConnectionsListType.FOLLOWERS -> R.string.telefam_profile_followers
        TelefamConnectionsListType.FOLLOWING -> R.string.telefam_profile_following
        TelefamConnectionsListType.SUBSCRIBERS -> R.string.telefam_profile_subscribers
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp, max = 540.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            if (isLoading && items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.brandCrimson)
                }
            } else if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.telefam_contacts_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.homeMutedText
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(items, key = { it.userId }) { contact ->
                        ContactDirectoryRow(
                            contact = contact,
                            avatarBytes = contact.avatarMediaId?.let { mediaBytesById[it] },
                            onClick = {
                                onDismiss()
                                onSelectUser(contact)
                            },
                            onFollowToggle = {
                                onToggleFollow(contact.userId, !contact.relation.followingByViewer)
                            }
                        )
                    }
                    if (isLoadingMore) {
                        item(key = "connections_load_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = colors.brandCrimson,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatCompactStat(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }
}
