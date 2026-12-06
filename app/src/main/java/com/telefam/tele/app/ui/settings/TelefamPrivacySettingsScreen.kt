package com.telefam.tele.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark

@Composable
fun TelefamPrivacySettingsScreen(
    settings: TelefamPrivacySettingsDto,
    onBack: () -> Unit,
    onUpdateSettings: (TelefamPrivacySettingsDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current

    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF7F7F9)
    val rowSurface = if (isDark) Color(0xFF17181E) else Color.White
    val rowBorder = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)
    val heroSurface = if (isDark) Color(0xFF241418) else Color(0xFFFDF0F2)
    val heroBorder = if (isDark) Color(0xFF472329) else Color(0xFFF6D9DD)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("privacy_settings_screen")
    ) {
        TelefamWaveOverlayHeader(
            title = stringResource(R.string.telefam_menu_privacy_settings),
            rightIcon = TelefamLucideIcons.Lock,
            rightContentDescription = stringResource(R.string.telefam_menu_privacy_settings),
            backTestTag = "privacy_back_button",
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item("hero_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = heroSurface,
                        border = BorderStroke(1.dp, heroBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelefamPrivacyShieldBadge(accentColor = colors.brandCrimson)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.telefam_privacy_hero_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.telefam_privacy_hero_subtitle),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                    color = colors.homeMutedText
                                )
                            }
                        }
                    }
                }

                item("section_header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(colors.waveTopStart, colors.waveTopEnd)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.telefam_privacy_section_options),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White
                        )
                    }
                }

                item("screenshot") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_screenshot_title),
                        subtitle = stringResource(R.string.telefam_privacy_screenshot_desc),
                        value = settings.whoCanScreenshot,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_screenshot",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Camera,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(whoCanScreenshot = next))
                        }
                    )
                }

                item("online") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_online_title),
                        subtitle = stringResource(R.string.telefam_privacy_online_desc),
                        value = settings.onlineIndicators,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_online",
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10C800))
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(onlineIndicators = next))
                        }
                    )
                }

                item("typing") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_typing_title),
                        subtitle = stringResource(R.string.telefam_privacy_typing_desc),
                        value = settings.typingIndicators,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_typing",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.MessageSquareMore,
                                contentDescription = null,
                                tint = Color(0xFF0A7AFF),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(typingIndicators = next))
                        }
                    )
                }

                item("read_receipt") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_read_receipt_title),
                        subtitle = stringResource(R.string.telefam_privacy_read_receipt_desc),
                        checked = settings.readReceipt,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_read_receipt",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.CheckCheck,
                                contentDescription = null,
                                tint = Color(0xFF0A7AFF),
                                modifier = Modifier.size(26.dp)
                            )
                        },
                        onCheckedChange = { checked ->
                            onUpdateSettings(settings.copy(readReceipt = checked))
                        }
                    )
                }

                item("forward") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_forward_title),
                        subtitle = stringResource(R.string.telefam_privacy_forward_desc),
                        value = settings.forwardMessage,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_forward",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Forward,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(forwardMessage = next))
                        }
                    )
                }

                item("copy") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_copy_title),
                        subtitle = stringResource(R.string.telefam_privacy_copy_desc),
                        value = settings.copyMessage,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_copy",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Copy,
                                contentDescription = null,
                                tint = Color(0xFF8B00E8),
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(copyMessage = next))
                        }
                    )
                }

                item("save_media") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_save_media_title),
                        subtitle = stringResource(R.string.telefam_privacy_save_media_desc),
                        value = settings.saveMedia,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_save_media",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Download,
                                contentDescription = null,
                                tint = Color(0xFF10A844),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(saveMedia = next))
                        }
                    )
                }

                item("message_request") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_message_request_title),
                        subtitle = stringResource(R.string.telefam_privacy_message_request_desc),
                        checked = settings.messageRequest,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_message_request",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Mail,
                                contentDescription = null,
                                tint = Color(0xFFFF7A00),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        onCheckedChange = { checked ->
                            onUpdateSettings(settings.copy(messageRequest = checked))
                        }
                    )
                }

                item("call") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_call_title),
                        subtitle = stringResource(R.string.telefam_privacy_call_desc),
                        value = settings.allowCalls,
                        surfaceColor = rowSurface,
                        borderColor = rowBorder,
                        testTag = "privacy_opt_call",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Phone,
                                contentDescription = null,
                                tint = Color(0xFF10A844),
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onSelect = { next ->
                            onUpdateSettings(settings.copy(allowCalls = next))
                        }
                    )
                }

                item("bottom_pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun TelefamWaveOverlayHeader(
    title: String,
    rightIcon: ImageVector,
    rightContentDescription: String,
    backTestTag: String,
    onBack: () -> Unit
) {
    val colors = LocalTelefamColors.current

    Box(
        modifier = Modifier.fillMaxWidth()
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
        ) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.84f)
                cubicTo(
                    w * 0.72f, h * 1.03f,
                    w * 0.28f, h * 0.74f,
                    0f, h * 0.92f
                )
                close()
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(colors.waveTopStart, colors.waveTopEnd)
                )
            )
            // Subtle highlight ribbon matching reference wave
            val accentPath = Path().apply {
                moveTo(0f, h * 0.26f)
                cubicTo(
                    w * 0.34f, h * 0.56f,
                    w * 0.66f, h * 0.06f,
                    w, h * 0.38f
                )
                lineTo(w, h * 0.64f)
                cubicTo(
                    w * 0.64f, h * 0.36f,
                    w * 0.35f, h * 0.86f,
                    0f, h * 0.56f
                )
                close()
            }
            drawPath(
                path = accentPath,
                color = Color.White.copy(alpha = 0.08f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.telefam_cd_back),
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = rightIcon,
                        contentDescription = rightContentDescription,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelefamPrivacyShieldBadge(accentColor: Color) {
    Box(
        modifier = Modifier.size(38.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val shield = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.22f)
                lineTo(w * 0.92f, h * 0.52f)
                cubicTo(w * 0.92f, h * 0.77f, w * 0.72f, h * 0.92f, w * 0.5f, h * 0.98f)
                cubicTo(w * 0.28f, h * 0.92f, w * 0.08f, h * 0.77f, w * 0.08f, h * 0.52f)
                lineTo(w * 0.08f, h * 0.22f)
                close()
            }
            drawPath(shield, color = accentColor)
        }
        Icon(
            imageVector = TelefamLucideIcons.Lock,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
internal fun PrivacyAudienceOptionCard(
    title: String,
    subtitle: String,
    value: String,
    surfaceColor: Color,
    borderColor: Color,
    testTag: String,
    includeContacts: Boolean = false,
    leadingIcon: @Composable () -> Unit,
    onSelect: (String) -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    var expanded by remember { mutableStateOf(false) }
    val normalized = value.trim().uppercase()
    val isNobody = normalized == "NOBODY"
    val isContacts = normalized == "CONTACTS" && includeContacts
    val labelText = when {
        isNobody -> stringResource(R.string.telefam_privacy_nobody)
        isContacts -> stringResource(R.string.telefam_privacy_contacts)
        else -> stringResource(R.string.telefam_privacy_anyone)
    }
    val pillBg = when {
        isNobody -> if (isDark) Color(0xFF282B36) else Color(0xFFECEEF3)
        isContacts -> if (isDark) Color(0xFF172C24) else Color(0xFFEAF7F0)
        else -> if (isDark) Color(0xFF3A161D) else Color(0xFFFDECEF)
    }
    val pillContentColor = when {
        isNobody -> colors.textSecondary
        isContacts -> if (isDark) Color(0xFF4ADE80) else Color(0xFF0E8A47)
        else -> if (isDark) Color(0xFFFF6B76) else Color(0xFFE00717)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                leadingIcon()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = colors.homeMutedText
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box {
                Surface(
                    onClick = { expanded = true },
                    modifier = Modifier.testTag(testTag),
                    shape = RoundedCornerShape(50),
                    color = pillBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = pillContentColor
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = TelefamLucideIcons.ChevronDown,
                            contentDescription = null,
                            tint = pillContentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.telefam_privacy_anyone)) },
                        leadingIcon = {
                            if (!isNobody && !isContacts) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Check,
                                    contentDescription = null,
                                    tint = colors.brandCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect("ANYONE")
                        }
                    )
                    if (includeContacts) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.telefam_privacy_contacts)) },
                            leadingIcon = {
                                if (isContacts) {
                                    Icon(
                                        imageVector = TelefamLucideIcons.Check,
                                        contentDescription = null,
                                        tint = colors.brandCrimson,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            onClick = {
                                expanded = false
                                onSelect("CONTACTS")
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.telefam_privacy_nobody)) },
                        leadingIcon = {
                            if (isNobody) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Check,
                                    contentDescription = null,
                                    tint = colors.brandCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect("NOBODY")
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun PrivacyToggleOptionCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    surfaceColor: Color,
    borderColor: Color,
    testTag: String,
    leadingIcon: @Composable () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                leadingIcon()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = colors.homeMutedText
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            TelefamCrimsonPillSwitch(
                checked = checked,
                isDark = isDark,
                testTag = testTag,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
internal fun TelefamCrimsonPillSwitch(
    checked: Boolean,
    isDark: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            Color(0xFFE00717)
        } else {
            if (isDark) Color(0xFF343846) else Color(0xFFD1D5DF)
        },
        label = "privacy_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        label = "privacy_switch_thumb"
    )

    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp)
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
