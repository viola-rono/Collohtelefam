package com.telefam.tele.app.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamImageProcessor
import com.telefam.tele.app.data.TelefamProcessedUploadImage
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.components.TelefamTopWave
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TelefamProfileFeedTab {
    POSTS,
    REPOSTS,
    LOCKED,
    SAVED
}

private data class TelefamPendingCropRequest(
    val sourceBitmap: Bitmap,
    val isAvatar: Boolean,
    val slotIndex: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelefamProfileScreen(
    profile: TelefamUserProfileDto?,
    avatarBytes: ByteArray?,
    backgroundBytesByKey: Map<String, ByteArray>,
    suggestedCountry: TelefamCountry?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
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
    onComingSoon: () -> Unit,
    onOpenSettings: () -> Unit = onComingSoon,
    onOpenShareProfile: () -> Unit = onComingSoon,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val effectiveProfile = profile ?: TelefamUserProfileDto(
        userId = "",
        displayName = "Telefam User",
        username = "telefam"
    )

    var activeFeedTab by remember { mutableStateOf(TelefamProfileFeedTab.POSTS) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showBackgroundManager by remember { mutableStateOf(false) }
    var pendingCrop by remember { mutableStateOf<TelefamPendingCropRequest?>(null) }
    var targetIsAvatar by remember { mutableStateOf(true) }
    var targetBgSlot by remember { mutableIntStateOf(0) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = TelefamImageProcessor.loadPreviewBitmap(context, uri)
                if (bitmap != null) {
                    pendingCrop = TelefamPendingCropRequest(
                        sourceBitmap = bitmap,
                        isAvatar = targetIsAvatar,
                        slotIndex = targetBgSlot
                    )
                }
            }
        }
    }

    fun launchAvatarPicker() {
        targetIsAvatar = true
        targetBgSlot = 0
        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun launchBackgroundPicker(slotIndex: Int) {
        targetIsAvatar = false
        targetBgSlot = slotIndex.coerceIn(0, 4)
        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(colors.homeBodySurface)
            .testTag("telefam_profile_screen")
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
                // Full-width top crimson wave + cover banner + overlapping avatar & actions
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWide) 720.dp else 600.dp)
                        .fillMaxWidth()
                ) {
                    ProfileCoverAndAvatarHeader(
                        profile = effectiveProfile,
                        avatarBytes = avatarBytes,
                        backgroundBytesByKey = backgroundBytesByKey,
                        onChangeBackgroundClick = { showBackgroundManager = true },
                        onChangeAvatarClick = ::launchAvatarPicker,
                        onEditProfileClick = { showEditSheet = true },
                        onSettingsClick = onOpenSettings
                    )

                    ProfileIdentityAndStatsSection(
                        profile = effectiveProfile,
                        onFollowersClick = onComingSoon,
                        onFollowingClick = onComingSoon,
                        onShareProfileClick = onOpenShareProfile
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ProfileSegmentedTabsRow(
                        activeTab = activeFeedTab,
                        onSelectTab = { activeFeedTab = it }
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    ProfileTabEmptyState(
                        activeTab = activeFeedTab,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(36.dp))
                }
            }
        }
    }

    pendingCrop?.let { cropReq ->
        TelefamImageCropperDialog(
            sourceBitmap = cropReq.sourceBitmap,
            isAvatar = cropReq.isAvatar,
            onCropped = { processed ->
                if (cropReq.isAvatar) {
                    onAvatarCropped(processed)
                } else {
                    onBackgroundCropped(cropReq.slotIndex, processed)
                }
                pendingCrop = null
            },
            onDismiss = {
                pendingCrop = null
            }
        )
    }

    if (showEditSheet) {
        TelefamEditProfileSheet(
            profile = effectiveProfile,
            suggestedCountry = suggestedCountry,
            onSave = onSaveProfileEdits,
            onSignOut = onSignOut,
            onDismiss = { showEditSheet = false }
        )
    }

    if (showBackgroundManager) {
        TelefamBackgroundManagerSheet(
            backgroundIds = effectiveProfile.backgroundMediaIds,
            backgroundBytesByKey = backgroundBytesByKey,
            onAddBackground = { slot ->
                showBackgroundManager = false
                launchBackgroundPicker(slot)
            },
            onRemoveBackgroundAt = onRemoveBackgroundAt,
            onDismiss = { showBackgroundManager = false }
        )
    }
}

@Composable
private fun ProfileCoverAndAvatarHeader(
    profile: TelefamUserProfileDto,
    avatarBytes: ByteArray?,
    backgroundBytesByKey: Map<String, ByteArray>,
    onChangeBackgroundClick: () -> Unit,
    onChangeAvatarClick: () -> Unit,
    onEditProfileClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val density = LocalDensity.current
    val statusBarTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val bannerHeight = 200.dp + statusBarTop

    val bgKeys = profile.backgroundMediaIds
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
    val activeBgBytes = activeKey?.let { backgroundBytesByKey[it] }
    val decodedAvatar = remember(profile.avatarMediaId, avatarBytes) {
        avatarBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Cover banner + top crimson wave + curved bottom cutout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
                .clip(RoundedCornerShape(bottomStart = 24.dp))
        ) {
            AnimatedContent(
                targetState = activeKey to activeBgBytes,
                transitionSpec = {
                    fadeIn(tween(650)) togetherWith fadeOut(tween(650))
                },
                label = "profile_cover_crossfade",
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
                    DefaultScenicProfileCover(modifier = Modifier.fillMaxSize())
                }
            }

            // Signature top crimson wave matching uploaded profile screenshot
            TelefamTopWave(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarTop + 40.dp)
                    .align(Alignment.TopCenter)
            )

            // Subtle carousel dots when 2..5 background photos uploaded
            if (bgKeys.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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

            // Dark bottom-right "Change Background" pill matching reference screenshot
            Surface(
                onClick = onChangeBackgroundClick,
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp)
                    .heightIn(min = 44.dp)
                    .testTag("profile_change_background_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Camera,
                        contentDescription = stringResource(R.string.telefam_cd_change_background),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.telefam_profile_change_background),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White
                    )
                }
            }
        }

        // Row below banner: spacer for overlapping avatar + Edit Profile & Settings buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = bannerHeight + 12.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.width(126.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileOutlinedActionButton(
                    icon = TelefamLucideIcons.Pencil,
                    text = stringResource(R.string.telefam_profile_edit),
                    testTag = "profile_edit_button",
                    onClick = onEditProfileClick,
                    modifier = Modifier.weight(1.1f)
                )
                ProfileOutlinedActionButton(
                    icon = TelefamLucideIcons.Settings,
                    text = stringResource(R.string.telefam_profile_settings),
                    testTag = "profile_settings_button",
                    onClick = onSettingsClick,
                    modifier = Modifier.weight(0.95f)
                )
            }
        }

        // Overlapping circular owner avatar + camera badge
        Box(
            modifier = Modifier
                .padding(top = bannerHeight - 54.dp, start = 16.dp)
                .size(112.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = 6.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(colors.homeBodySurface)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.buttonGradientTop, colors.buttonGradientBottom)
                        )
                    )
                    .clickable(
                        role = Role.Button,
                        onClick = onChangeAvatarClick
                    )
                    .testTag("profile_owner_avatar"),
                contentAlignment = Alignment.Center
            ) {
                if (decodedAvatar != null) {
                    Image(
                        bitmap = decodedAvatar,
                        contentDescription = stringResource(R.string.telefam_cd_owner_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val initial = profile.displayName
                        .firstOrNull { !it.isWhitespace() }
                        ?.uppercaseChar()
                        ?.toString()
                        ?: "T"
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }

            Surface(
                onClick = onChangeAvatarClick,
                shape = CircleShape,
                color = colors.cardBackground,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(34.dp)
                    .testTag("profile_change_avatar_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = TelefamLucideIcons.Camera,
                        contentDescription = stringResource(R.string.telefam_cd_change_avatar),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultScenicProfileCover(modifier: Modifier = Modifier) {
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
                radius = w * 0.32f
            ),
            center = Offset(w * 0.44f, h * 0.52f),
            radius = w * 0.32f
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

        val mountainFront = Path().apply {
            moveTo(0f, h * 0.84f)
            lineTo(w * 0.18f, h * 0.66f)
            lineTo(w * 0.45f, h * 0.88f)
            lineTo(w * 0.76f, h * 0.64f)
            lineTo(w, h * 0.80f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(path = mountainFront, color = Color(0xFF151926).copy(alpha = 0.86f))
    }
}

@Composable
private fun ProfileOutlinedActionButton(
    icon: ImageVector,
    text: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.dividerColor),
        modifier = modifier
            .heightIn(min = 42.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileIdentityAndStatsSection(
    profile: TelefamUserProfileDto,
    onFollowersClick: () -> Unit,
    onFollowingClick: () -> Unit,
    onShareProfileClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val country = remember(profile.countryIso) { TelefamCountries.findByIso(profile.countryIso) }
    val flagEmoji = country?.flagEmoji.orEmpty()
    val displayBio = remember(profile.bio, flagEmoji) {
        val trimmed = profile.bio.trim()
        when {
            trimmed.isBlank() && flagEmoji.isNotBlank() -> flagEmoji
            trimmed.isNotBlank() && flagEmoji.isNotBlank() && !trimmed.contains(flagEmoji) -> "$trimmed $flagEmoji"
            else -> trimmed
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Display name only — zero verification badge per product requirement
        Text(
            text = profile.displayName,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("profile_display_name")
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "@${profile.username}",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.homeMutedText,
            modifier = Modifier.testTag("profile_username")
        )

        if (displayBio.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "“",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 24.sp
                    ),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = displayBio,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    color = colors.textSecondary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .testTag("profile_bio_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                ProfileStatColumn(
                    count = formatCompactCount(profile.followersCount),
                    label = stringResource(R.string.telefam_profile_followers),
                    testTag = "profile_followers_button",
                    onClick = onFollowersClick
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .width(1.dp)
                        .height(30.dp)
                        .background(colors.dividerColor)
                )

                ProfileStatColumn(
                    count = formatCompactCount(profile.followingCount),
                    label = stringResource(R.string.telefam_profile_following),
                    testTag = "profile_following_button",
                    onClick = onFollowingClick
                )
            }

            ShareProfileCrimsonPill(
                text = stringResource(R.string.telefam_profile_share),
                onClick = onShareProfileClick
            )
        }
    }
}

@Composable
private fun ProfileStatColumn(
    count: String,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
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
            color = colors.homeMutedText
        )
    }
}

@Composable
private fun ShareProfileCrimsonPill(
    text: String,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .height(44.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = colors.brandCrimson.copy(alpha = 0.45f),
                spotColor = colors.brandCrimson.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.buttonGradientTop, colors.buttonGradientBottom)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp)
            .testTag("profile_share_button"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = TelefamLucideIcons.Share2,
            contentDescription = stringResource(R.string.telefam_cd_share_profile),
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileSegmentedTabsRow(
    activeTab: TelefamProfileFeedTab,
    onSelectTab: (TelefamProfileFeedTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileFeedFilterPill(
            icon = TelefamLucideIcons.LayoutGrid,
            label = stringResource(R.string.telefam_profile_tab_posts),
            selected = activeTab == TelefamProfileFeedTab.POSTS,
            testTag = "profile_tab_posts",
            onClick = { onSelectTab(TelefamProfileFeedTab.POSTS) }
        )
        ProfileFeedFilterPill(
            icon = TelefamLucideIcons.Repeat2,
            label = stringResource(R.string.telefam_profile_tab_reposts),
            selected = activeTab == TelefamProfileFeedTab.REPOSTS,
            testTag = "profile_tab_reposts",
            onClick = { onSelectTab(TelefamProfileFeedTab.REPOSTS) }
        )
        ProfileFeedFilterPill(
            icon = TelefamLucideIcons.Lock,
            label = stringResource(R.string.telefam_profile_tab_locked),
            selected = activeTab == TelefamProfileFeedTab.LOCKED,
            testTag = "profile_tab_locked",
            onClick = { onSelectTab(TelefamProfileFeedTab.LOCKED) }
        )
        ProfileFeedFilterPill(
            icon = TelefamLucideIcons.Bookmark,
            label = stringResource(R.string.telefam_profile_tab_saved),
            selected = activeTab == TelefamProfileFeedTab.SAVED,
            testTag = "profile_tab_saved",
            onClick = { onSelectTab(TelefamProfileFeedTab.SAVED) }
        )
    }
}

@Composable
private fun ProfileFeedFilterPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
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
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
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
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileTabEmptyState(
    activeTab: TelefamProfileFeedTab,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val (icon, titleRes) = when (activeTab) {
        TelefamProfileFeedTab.POSTS -> TelefamLucideIcons.LayoutGrid to R.string.telefam_profile_tab_posts
        TelefamProfileFeedTab.REPOSTS -> TelefamLucideIcons.Repeat2 to R.string.telefam_profile_tab_reposts
        TelefamProfileFeedTab.LOCKED -> TelefamLucideIcons.Lock to R.string.telefam_profile_tab_locked
        TelefamProfileFeedTab.SAVED -> TelefamLucideIcons.Bookmark to R.string.telefam_profile_tab_saved
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.inputSurface.copy(alpha = 0.55f))
            .border(1.dp, colors.dividerColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(vertical = 32.dp, horizontal = 20.dp),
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
                imageVector = icon,
                contentDescription = stringResource(titleRes),
                tint = colors.brandCrimson,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.telefam_coming_soon),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = colors.homeMutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("profile_tab_coming_soon")
        )
    }
}

private fun formatCompactCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }
}
