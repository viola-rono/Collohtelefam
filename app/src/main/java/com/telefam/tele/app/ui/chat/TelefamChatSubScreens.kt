package com.telefam.tele.app.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamBubbleStyle
import com.telefam.tele.app.data.TelefamChatMessageItem
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamSafetyNumberSummary
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.settings.TelefamWaveOverlayHeader
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark
import java.text.DateFormat
import java.util.Date

private enum class MediaHistoryTab {
    MEDIA,
    LINKS,
    DOCS
}

@Composable
fun TelefamMediaHistoryScreen(
    peer: TelefamContactSummaryDto,
    items: List<TelefamChatMessageItem>,
    cachedStickerBytes: Map<String, ByteArray>,
    bubbleStyle: TelefamBubbleStyle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    var activeTab by remember { mutableStateOf(MediaHistoryTab.MEDIA) }

    val mediaItems = remember(items) {
        items.filter { it.contentKind in setOf("STICKER", "GIF", "CLIP") }
    }
    val linkItems = remember(items) {
        items.filter { !it.linkUrl.isNullOrBlank() }
    }
    val docItems = remember(items) {
        items.filter { it.contentKind == "DOC" || !it.docName.isNullOrBlank() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0E0E11) else Color(0xFFF6F6F9))
            .testTag("chat_media_history_screen")
    ) {
        TelefamWaveOverlayHeader(
            title = stringResource(R.string.telefam_chat_menu_media_history),
            rightIcon = TelefamLucideIcons.ImageIcon,
            rightContentDescription = stringResource(R.string.telefam_chat_menu_media_history),
            backTestTag = "media_history_back_button",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    MediaHistoryTab.MEDIA to R.string.telefam_chat_tab_media,
                    MediaHistoryTab.LINKS to R.string.telefam_chat_tab_links,
                    MediaHistoryTab.DOCS to R.string.telefam_chat_tab_docs
                ).forEach { (tab, labelRes) ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) Color(bubbleStyle.startHex) else colors.cardBackground,
                        border = if (selected) null else BorderStroke(1.dp, colors.dividerColor),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("media_history_tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) Color(bubbleStyle.textHex) else colors.textPrimary
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                MediaHistoryTab.MEDIA -> {
                    if (mediaItems.isEmpty()) {
                        EmptyHistoryPlaceholder(
                            icon = TelefamLucideIcons.ImageIcon,
                            label = stringResource(R.string.telefam_chat_no_media),
                            accentColor = Color(bubbleStyle.startHex)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 96.dp),
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(mediaItems, key = { it.messageId }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.cardBackground,
                                    border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TelefamAnimatedStickerArtwork(
                                            stickerId = msg.stickerId,
                                            mediaUrl = msg.stickerUrl,
                                            category = msg.contentKind,
                                            title = msg.stickerTitle ?: msg.text,
                                            emoji = msg.stickerEmoji,
                                            cachedBytes = msg.stickerId?.let { cachedStickerBytes[it] },
                                            size = 76.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MediaHistoryTab.LINKS -> {
                    if (linkItems.isEmpty()) {
                        EmptyHistoryPlaceholder(
                            icon = TelefamLucideIcons.Link2,
                            label = stringResource(R.string.telefam_chat_no_links),
                            accentColor = Color(bubbleStyle.startHex)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(linkItems, key = { it.messageId }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardBackground,
                                    border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color(bubbleStyle.startHex).copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = TelefamLucideIcons.Link2,
                                                contentDescription = null,
                                                tint = Color(bubbleStyle.startHex),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.linkUrl.orEmpty(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color(bubbleStyle.startHex),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                                    .format(Date(msg.createdAtEpochMs)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.homeMutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MediaHistoryTab.DOCS -> {
                    if (docItems.isEmpty()) {
                        EmptyHistoryPlaceholder(
                            icon = TelefamLucideIcons.FileText,
                            label = stringResource(R.string.telefam_chat_no_docs),
                            accentColor = Color(bubbleStyle.startHex)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(docItems, key = { it.messageId }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.cardBackground,
                                    border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = TelefamLucideIcons.FileText,
                                            contentDescription = null,
                                            tint = Color(bubbleStyle.startHex),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = msg.docName ?: msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.homeMutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun TelefamVerifyEncryptionScreen(
    peer: TelefamContactSummaryDto,
    peerAvatarBytes: ByteArray?,
    safetyNumber: TelefamSafetyNumberSummary?,
    bubbleStyle: TelefamBubbleStyle,
    onToggleVerified: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val verified = safetyNumber?.isVerified == true
    val digits60 = safetyNumber?.digits60.orEmpty().padEnd(60, '0').take(60)
    val blocks = remember(digits60) {
        digits60.chunked(5).chunked(4)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0E0E11) else Color(0xFFF6F6F9))
            .testTag("verify_e2ee_screen")
    ) {
        TelefamWaveOverlayHeader(
            title = stringResource(R.string.telefam_e2ee_safety_number_title),
            rightIcon = TelefamLucideIcons.ShieldCheck,
            rightContentDescription = stringResource(R.string.telefam_e2ee_safety_number_title),
            backTestTag = "verify_e2ee_back_button",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    TelefamContactAvatar(
                        displayName = peer.displayName,
                        avatarBytes = peerAvatarBytes,
                        size = 76.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (verified) Color(0xFF10B981) else Color(bubbleStyle.startHex))
                            .border(2.dp, colors.cardBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.ShieldCheck,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = peer.relation.nickname?.takeIf { it.isNotBlank() } ?: peer.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "@${peer.username}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.homeMutedText
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Deterministic visual verification matrix from the 60-digit safety number
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.5f)),
                    shadowElevation = 2.dp
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(144.dp)
                            .padding(14.dp)
                    ) {
                        val grid = 10
                        val cell = size.width / grid
                        for (r in 0 until grid) {
                            for (c in 0 until grid) {
                                val digit = digits60[(r * grid + c) % digits60.length].digitToIntOrNull() ?: 0
                                val isCorner = (r < 2 && c < 2) || (r < 2 && c >= grid - 2) || (r >= grid - 2 && c < 2)
                                if (isCorner || (digit + r + c) % 2 == 0) {
                                    drawRect(
                                        color = if (isCorner) Color(bubbleStyle.startHex) else Color(0xFF111827),
                                        topLeft = Offset(c * cell + 1.5f, r * cell + 1.5f),
                                        size = Size(cell - 3f, cell - 3f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 60-digit Safety Number formatted in 3 rows x 4 groups of 5 digits
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("safety_number_blocks")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        blocks.forEach { rowBlocks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowBlocks.forEach { fiveDigits ->
                                    Text(
                                        text = fiveDigits,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp,
                                            letterSpacing = 1.sp
                                        ),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.telefam_e2ee_safety_number_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = colors.homeMutedText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = { onToggleVerified(!verified) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (verified) Color(0xFF10B981) else Color(bubbleStyle.startHex)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("safety_verify_toggle_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.ShieldCheck,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (verified) R.string.telefam_e2ee_verified else R.string.telefam_e2ee_mark_verified
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun TelefamMuteDurationDialog(
    isCurrentlyMuted: Boolean,
    accentColor: Color,
    onSelectDurationSeconds: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val options = buildList {
        add(3_600L to R.string.telefam_chat_mute_1h)
        add(28_800L to R.string.telefam_chat_mute_8h)
        add(315_360_000L to R.string.telefam_chat_mute_always)
        if (isCurrentlyMuted) {
            add(0L to R.string.telefam_chat_menu_unmute)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.telefam_chat_menu_mute),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (seconds, labelRes) ->
                    Surface(
                        onClick = {
                            onSelectDurationSeconds(seconds)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.inputSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mute_option_$seconds")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = if (seconds == 0L) accentColor else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.telefam_cancel), color = colors.textPrimary)
            }
        }
    )
}

@Composable
fun TelefamDisappearingTimerDialog(
    currentTtlSeconds: Long,
    accentColor: Color,
    onSelectTtlSeconds: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val options = listOf(
        0L to R.string.telefam_chat_disappearing_off,
        86_400L to R.string.telefam_chat_disappearing_24h,
        604_800L to R.string.telefam_chat_disappearing_7d,
        2_592_000L to R.string.telefam_chat_disappearing_30d
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = stringResource(R.string.telefam_chat_menu_disappearing),
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (ttl, labelRes) ->
                    val selected = currentTtlSeconds == ttl
                    Surface(
                        onClick = {
                            onSelectTtlSeconds(ttl)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accentColor.copy(alpha = 0.14f) else colors.inputSurface,
                        border = if (selected) BorderStroke(1.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disappearing_option_$ttl")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) accentColor else colors.textPrimary
                            )
                            if (selected) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Check,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.telefam_cancel), color = colors.textPrimary)
            }
        }
    )
}
