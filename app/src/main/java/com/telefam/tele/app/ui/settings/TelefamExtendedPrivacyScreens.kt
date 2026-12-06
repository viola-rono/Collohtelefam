package com.telefam.tele.app.ui.settings

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.data.TelefamCountry
import com.telefam.tele.app.data.TelefamPrivacySettingsDto
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.ui.components.TelefamCountryPickerSheet
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark

@Composable
fun TelefamAccountPrivacyScreen(
    settings: TelefamPrivacySettingsDto,
    phoneVerified: Boolean,
    onUpdateSettings: (TelefamPrivacySettingsDto) -> Unit,
    onOpenBlockedAccounts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_account_privacy_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_account_privacy),
            backTestTag = "account_privacy_back_button",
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item("private_account") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_private_account_title),
                        subtitle = stringResource(R.string.telefam_privacy_private_account_desc),
                        checked = settings.privateAccount,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "privacy_private_account_switch",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Lock,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onCheckedChange = { checked ->
                            onUpdateSettings(settings.copy(privateAccount = checked))
                        }
                    )
                }

                item("activity_status") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_activity_status_title),
                        subtitle = stringResource(R.string.telefam_privacy_activity_status_desc),
                        checked = settings.activityStatus,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "privacy_activity_status_switch",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Eye,
                                contentDescription = null,
                                tint = Color(0xFF10A844),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onCheckedChange = { checked ->
                            onUpdateSettings(settings.copy(activityStatus = checked))
                        }
                    )
                }

                item("blocked_shortcut") {
                    Surface(
                        onClick = onOpenBlockedAccounts,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("privacy_open_blocked_shortcut"),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Ban,
                                    contentDescription = null,
                                    tint = Color(0xFFE00717),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.telefam_settings_blocked_accounts),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.telefam_settings_blocked_accounts_sub),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = colors.homeMutedText
                                )
                            }
                            Icon(
                                imageVector = TelefamLucideIcons.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                item("contacts_badge_hint") {
                    if (!phoneVerified) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF23161B) else Color(0xFFFDF0F2)
                        ) {
                            Text(
                                text = stringResource(R.string.telefam_phone_verify_contacts_body),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item("calls") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_call_title),
                        subtitle = stringResource(R.string.telefam_privacy_call_desc),
                        value = settings.allowCalls,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "account_privacy_calls",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Phone,
                                contentDescription = null,
                                tint = Color(0xFF10A844),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(allowCalls = it)) }
                    )
                }

                item("online") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_online_title),
                        subtitle = stringResource(R.string.telefam_privacy_online_desc),
                        value = settings.onlineIndicators,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "account_privacy_online",
                        includeContacts = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10C800))
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(onlineIndicators = it)) }
                    )
                }

                item("screenshot") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_screenshot_title),
                        subtitle = stringResource(R.string.telefam_privacy_screenshot_desc),
                        value = settings.whoCanScreenshot,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "account_privacy_screenshot",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Camera,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanScreenshot = it)) }
                    )
                }

                item("read_receipt") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_read_receipt_title),
                        subtitle = stringResource(R.string.telefam_privacy_read_receipt_desc),
                        checked = settings.readReceipt,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "account_privacy_read_receipt",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.CheckCheck,
                                contentDescription = null,
                                tint = Color(0xFF0A7AFF),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(readReceipt = it)) }
                    )
                }

                item("message_req") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_privacy_message_request_title),
                        subtitle = stringResource(R.string.telefam_privacy_message_request_desc),
                        checked = settings.messageRequest,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "account_privacy_msg_req",
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Mail,
                                contentDescription = null,
                                tint = Color(0xFFFF7A00),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(messageRequest = it)) }
                    )
                }
            }
        }
    }
}

@Composable
fun TelefamInteractionPrivacyScreen(
    settings: TelefamPrivacySettingsDto,
    phoneVerified: Boolean,
    onUpdateSettings: (TelefamPrivacySettingsDto) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_interaction_privacy_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_interaction_privacy),
            backTestTag = "interaction_privacy_back_button",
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
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!phoneVerified) {
                    item("verify_hint") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF23161B) else Color(0xFFFDF0F2)
                        ) {
                            Text(
                                text = stringResource(R.string.telefam_phone_verify_contacts_body),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = colors.textSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item("videos") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_see_videos_title),
                        subtitle = stringResource(R.string.telefam_privacy_see_videos_desc),
                        value = settings.whoCanSeeVideos,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "interaction_see_videos",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Eye,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanSeeVideos = it)) }
                    )
                }

                item("likes") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_see_likes_title),
                        subtitle = stringResource(R.string.telefam_privacy_see_likes_desc),
                        value = settings.whoCanSeeLikes,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "interaction_see_likes",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Heart,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanSeeLikes = it)) }
                    )
                }

                item("comment") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_comment_title),
                        subtitle = stringResource(R.string.telefam_privacy_comment_desc),
                        value = settings.whoCanComment,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "interaction_comment",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.MessageCircle,
                                contentDescription = null,
                                tint = Color(0xFF0A7AFF),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanComment = it)) }
                    )
                }

                item("following") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_see_following_title),
                        subtitle = stringResource(R.string.telefam_privacy_see_following_desc),
                        value = settings.whoCanSeeFollowing,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "interaction_see_following",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.Users,
                                contentDescription = null,
                                tint = Color(0xFF10A844),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanSeeFollowing = it)) }
                    )
                }

                item("mention") {
                    PrivacyAudienceOptionCard(
                        title = stringResource(R.string.telefam_privacy_mention_title),
                        subtitle = stringResource(R.string.telefam_privacy_mention_desc),
                        value = settings.whoCanMention,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "interaction_mention",
                        includeContacts = true,
                        leadingIcon = {
                            Icon(
                                imageVector = TelefamLucideIcons.UserCheck,
                                contentDescription = null,
                                tint = Color(0xFF8B00E8),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onSelect = { onUpdateSettings(settings.copy(whoCanMention = it)) }
                    )
                }
            }
        }
    }
}

@Composable
fun TelefamPhoneVerificationForContactsDialog(
    suggestedCountry: TelefamCountry,
    challengeId: String,
    isLoading: Boolean,
    errorMessage: String?,
    onSendOtp: (phoneDigits: String, country: TelefamCountry) -> Unit,
    onConfirmOtp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    var selectedCountry by remember(suggestedCountry.iso2) { mutableStateOf(suggestedCountry) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember(challengeId) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = TelefamLucideIcons.Phone,
                contentDescription = null,
                tint = Color(0xFFE00717)
            )
        },
        title = { Text(stringResource(R.string.telefam_phone_verify_contacts_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.telefam_phone_verify_contacts_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showCountryPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.dividerColor),
                        color = colors.inputSurface,
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedCountry.flagEmoji, fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = selectedCountry.dialCode,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = phoneDigits,
                        onValueChange = { raw -> phoneDigits = raw.filter { it.isDigit() }.take(15) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.telefam_phone_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contacts_verify_phone_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (challengeId.isNotBlank()) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { raw -> otpCode = raw.filter { it.isDigit() }.take(6) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.telefam_otp_heading)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contacts_verify_otp_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.errorText
                    )
                }
            }
        },
        confirmButton = {
            if (challengeId.isBlank()) {
                Button(
                    onClick = { onSendOtp(phoneDigits, selectedCountry) },
                    enabled = !isLoading && phoneDigits.length >= 7,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("contacts_verify_send_otp_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.telefam_send_otp))
                }
            } else {
                Button(
                    onClick = { onConfirmOtp(otpCode) },
                    enabled = !isLoading && otpCode.length == 6,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("contacts_verify_confirm_otp_btn")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.telefam_verify_btn))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.telefam_cancel))
            }
        }
    )

    if (showCountryPicker) {
        TelefamCountryPickerSheet(
            selectedCountry = selectedCountry,
            suggestedCountry = TelefamCountries.all.firstOrNull(),
            onSelect = {
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }
}

@Composable
fun TelefamShareProfileScreen(
    profile: TelefamUserProfileDto?,
    avatarBytes: ByteArray?,
    onBack: () -> Unit,
    onMessageToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val username = profile?.username?.takeIf { it.isNotBlank() } ?: "telefam"
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Telefam User"
    val profileUrl = "https://telefam.app/@$username"
    val copiedNotice = stringResource(R.string.telefam_link_copied)

    val qrBitmap = remember(profileUrl) {
        generateHighCorrectionQrBitmap(
            content = profileUrl,
            sizePx = 720,
            foregroundArgb = Color(0xFF9E0010).toArgb(),
            backgroundArgb = Color.White.toArgb()
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_share_profile_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_share_profile),
            backTestTag = "share_profile_back_button",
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
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item("qr_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        shadowElevation = if (isDark) 0.dp else 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@$username",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color(0xFFE00717)
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Box(
                                modifier = Modifier
                                    .size(252.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .border(1.5.dp, Color(0xFFF2D4D8), RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (qrBitmap != null) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = profileUrl,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("share_profile_qr_image")
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TelefamContactAvatar(
                                        displayName = displayName,
                                        avatarBytes = avatarBytes,
                                        size = 48.dp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = stringResource(R.string.telefam_share_scan_caption),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = colors.homeMutedText,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF1F212B) else Color(0xFFF3F4F6),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = profileUrl,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(profileUrl))
                                        onMessageToast(copiedNotice)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("share_profile_copy_url_button"),
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, Color(0xFFE00717)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE00717))
                                ) {
                                    Icon(
                                        imageVector = TelefamLucideIcons.Copy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.telefam_share_copy_url))
                                }

                                Button(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, profileUrl)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, null))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("share_profile_share_button"),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE00717),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = TelefamLucideIcons.Share2,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.telefam_share_btn))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun generateHighCorrectionQrBitmap(
    content: String,
    sizePx: Int,
    foregroundArgb: Int,
    backgroundArgb: Int
): Bitmap? = runCatching {
    val hints = mapOf(
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
        EncodeHintType.MARGIN to 1
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        val offset = y * sizePx
        for (x in 0 until sizePx) {
            pixels[offset + x] = if (matrix.get(x, y)) foregroundArgb else backgroundArgb
        }
    }
    Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    }
}.getOrNull()
