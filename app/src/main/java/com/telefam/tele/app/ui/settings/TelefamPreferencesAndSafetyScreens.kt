package com.telefam.tele.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.BuildConfig
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamContentPreferencesDto
import com.telefam.tele.app.data.TelefamNotificationSettingsDto
import com.telefam.tele.app.data.TelefamPolicyStatusDto
import com.telefam.tele.app.data.TelefamProblemTicketDto
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TelefamNotificationsSettingsScreen(
    settings: TelefamNotificationSettingsDto,
    onUpdateSettings: (TelefamNotificationSettingsDto) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_notifications_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_notifications),
            backTestTag = "notifications_back_button",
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
                item("push") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_push),
                        subtitle = stringResource(R.string.telefam_notif_push_desc),
                        checked = settings.pushEnabled,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_push_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Bell, null, tint = Color(0xFFE00717), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(pushEnabled = it)) }
                    )
                }
                item("previews") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_previews),
                        subtitle = stringResource(R.string.telefam_notif_previews_desc),
                        checked = settings.messagePreviews,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_previews_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.MessageCircle, null, tint = Color(0xFF0A7AFF), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(messagePreviews = it)) }
                    )
                }
                item("activity") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_activity),
                        subtitle = stringResource(R.string.telefam_notif_activity_desc),
                        checked = settings.activityAlerts,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_activity_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Users, null, tint = Color(0xFF10A844), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(activityAlerts = it)) }
                    )
                }
                item("email") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_email),
                        subtitle = stringResource(R.string.telefam_notif_email_desc),
                        checked = settings.emailEnabled,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_email_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Mail, null, tint = Color(0xFFFF7A00), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(emailEnabled = it)) }
                    )
                }
                item("sms") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_sms),
                        subtitle = stringResource(R.string.telefam_notif_sms_desc),
                        checked = settings.smsEnabled,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_sms_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Phone, null, tint = Color(0xFF10A844), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(smsEnabled = it)) }
                    )
                }
                item("sound") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_notif_sound),
                        subtitle = stringResource(R.string.telefam_notif_sound_desc),
                        checked = settings.soundEnabled,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "notif_sound_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Sparkles, null, tint = Color(0xFFE00717), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
                    )
                }
            }
        }
    }
}

@Composable
fun TelefamContentPreferencesScreen(
    prefs: TelefamContentPreferencesDto,
    onUpdatePrefs: (TelefamContentPreferencesDto) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val languages = remember {
        listOf(
            "en" to "English",
            "es" to "Español",
            "fr" to "Français",
            "de" to "Deutsch",
            "pt" to "Português",
            "ar" to "العربية",
            "hi" to "हिन्दी",
            "sw" to "Kiswahili",
            "ja" to "日本語",
            "ko" to "한국어",
            "zh" to "中文",
            "it" to "Italiano"
        )
    }
    var languageMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_content_prefs_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_content_prefs),
            backTestTag = "content_prefs_back_button",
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
                item("suggestions") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_cprefs_suggestions),
                        subtitle = stringResource(R.string.telefam_cprefs_suggestions_desc),
                        checked = prefs.suggestedContent,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "cprefs_suggestions_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Sparkles, null, tint = Color(0xFFE00717), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdatePrefs(prefs.copy(suggestedContent = it)) }
                    )
                }

                item("autoplay") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_cprefs_autoplay),
                        subtitle = stringResource(R.string.telefam_cprefs_autoplay_desc),
                        checked = prefs.autoplayMedia,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "cprefs_autoplay_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.Heart, null, tint = Color(0xFFE00717), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdatePrefs(prefs.copy(autoplayMedia = it)) }
                    )
                }

                item("datasaver") {
                    PrivacyToggleOptionCard(
                        title = stringResource(R.string.telefam_cprefs_datasaver),
                        subtitle = stringResource(R.string.telefam_cprefs_datasaver_desc),
                        checked = prefs.dataSaver,
                        surfaceColor = cardBg,
                        borderColor = borderColor,
                        testTag = "cprefs_datasaver_switch",
                        leadingIcon = {
                            Icon(TelefamLucideIcons.EyeOff, null, tint = Color(0xFF8B00E8), modifier = Modifier.size(22.dp))
                        },
                        onCheckedChange = { onUpdatePrefs(prefs.copy(dataSaver = it)) }
                    )
                }

                item("language") {
                    val activeLabel = languages.firstOrNull { it.first == prefs.preferredLanguage }?.second ?: "English"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = TelefamLucideIcons.Globe,
                                contentDescription = null,
                                tint = Color(0xFF0A7AFF),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.telefam_cprefs_language),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                Surface(
                                    onClick = { languageMenuOpen = true },
                                    shape = RoundedCornerShape(50),
                                    color = if (isDark) Color(0xFF3A161D) else Color(0xFFFDECEF),
                                    modifier = Modifier.testTag("cprefs_language_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = activeLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFFE00717)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = TelefamLucideIcons.ChevronDown,
                                            contentDescription = null,
                                            tint = Color(0xFFE00717),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = languageMenuOpen,
                                    onDismissRequest = { languageMenuOpen = false }
                                ) {
                                    languages.forEach { (code, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name) },
                                            onClick = {
                                                languageMenuOpen = false
                                                onUpdatePrefs(prefs.copy(preferredLanguage = code))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item("quality") {
                    val qualityOptions = listOf(
                        "AUTO" to "Auto",
                        "HIGH" to "High",
                        "DATA_SAVER" to "Data saver"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = TelefamLucideIcons.SlidersHorizontal,
                                    contentDescription = null,
                                    tint = Color(0xFF10A844),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.telefam_cprefs_quality),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                qualityOptions.forEach { (wire, label) ->
                                    FilterOptionChip(
                                        label = label,
                                        selected = prefs.videoQuality == wire,
                                        onClick = { onUpdatePrefs(prefs.copy(videoQuality = wire)) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("cprefs_quality_$wire")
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

@Composable
fun TelefamBlockedAccountsScreen(
    blockedUsers: List<TelefamContactSummaryDto>,
    mediaBytesById: Map<String, ByteArray>,
    isLoading: Boolean,
    onUnblockUser: (String) -> Unit,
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
            .testTag("settings_blocked_accounts_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_blocked_accounts),
            backTestTag = "blocked_accounts_back_button",
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                isLoading && blockedUsers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFE00717))
                    }
                }

                blockedUsers.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE00717).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = TelefamLucideIcons.Ban,
                                contentDescription = null,
                                tint = Color(0xFFE00717),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.telefam_blocked_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.homeMutedText
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = blockedUsers,
                            key = { it.userId }
                        ) { user ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("blocked_user_row_${user.userId}"),
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TelefamContactAvatar(
                                        displayName = user.displayName,
                                        avatarBytes = user.avatarMediaId?.let { mediaBytesById[it] },
                                        size = 46.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.homeMutedText
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onUnblockUser(user.userId) },
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, Color(0xFFE00717)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE00717)),
                                        modifier = Modifier.testTag("unblock_user_btn_${user.userId}")
                                    ) {
                                        Text(stringResource(R.string.telefam_menu_unblock))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelefamReportProblemScreen(
    tickets: List<TelefamProblemTicketDto>,
    latestSubmittedTicket: TelefamProblemTicketDto?,
    isSubmitting: Boolean,
    onSubmitTicket: (category: String, subject: String, details: String) -> Unit,
    onDismissSuccessBanner: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val categories = remember { listOf("BUG", "ABUSE", "ACCOUNT", "PRIVACY", "OTHER") }
    var selectedCategory by remember { mutableStateOf("BUG") }
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_report_problem_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_report_problem),
            backTestTag = "report_problem_back_button",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (latestSubmittedTicket != null) {
                    item("success_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ticket_success_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color(0xFF172C24) else Color(0xFFEAF7F0),
                            border = BorderStroke(1.dp, Color(0xFF0E8A47).copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.CheckCircle2,
                                    contentDescription = null,
                                    tint = Color(0xFF0E8A47),
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.telefam_ticket_success_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) Color(0xFF4ADE80) else Color(0xFF0E8A47)
                                    )
                                    Text(
                                        text = "#${latestSubmittedTicket.ticketId.take(8)} • ${latestSubmittedTicket.subject}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = TelefamLucideIcons.X,
                                    contentDescription = stringResource(R.string.telefam_close),
                                    tint = colors.homeMutedText,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable(onClick = onDismissSuccessBanner)
                                )
                            }
                        }
                    }
                }

                item("form") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.telefam_ticket_category),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    FilterOptionChip(
                                        label = cat.lowercase().replaceFirstChar { it.uppercase() },
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        modifier = Modifier.testTag("ticket_cat_$cat")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = subject,
                                onValueChange = { subject = it.take(120) },
                                singleLine = true,
                                label = { Text(stringResource(R.string.telefam_ticket_subject)) },
                                placeholder = { Text(stringResource(R.string.telefam_ticket_subject_hint)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ticket_subject_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFE00717),
                                    unfocusedBorderColor = borderColor
                                )
                            )
                            OutlinedTextField(
                                value = details,
                                onValueChange = { details = it.take(1200) },
                                minLines = 3,
                                maxLines = 6,
                                label = { Text(stringResource(R.string.telefam_ticket_details)) },
                                placeholder = { Text(stringResource(R.string.telefam_ticket_details_hint)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ticket_details_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFE00717),
                                    unfocusedBorderColor = borderColor
                                )
                            )
                            Button(
                                onClick = {
                                    onSubmitTicket(selectedCategory, subject.trim(), details.trim())
                                    subject = ""
                                    details = ""
                                },
                                enabled = !isSubmitting && subject.trim().length >= 3 && details.trim().length >= 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("submit_ticket_button"),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFE00717),
                                    contentColor = Color.White
                                )
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(stringResource(R.string.telefam_ticket_submit_btn))
                            }
                        }
                    }
                }

                item("tickets_header") {
                    Text(
                        text = stringResource(R.string.telefam_ticket_your_tickets),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.homeMutedText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (tickets.isEmpty()) {
                    item("tickets_empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Text(
                                text = stringResource(R.string.telefam_ticket_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.homeMutedText,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(
                        items = tickets,
                        key = { it.ticketId }
                    ) { ticket ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ticket_row_${ticket.ticketId}"),
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ticket.subject,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (ticket.status == "PENDING_SYNC") {
                                            Color(0xFFFFF4E5)
                                        } else {
                                            Color(0xFFEAF7F0)
                                        }
                                    ) {
                                        Text(
                                            text = ticket.status.replace('_', ' '),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (ticket.status == "PENDING_SYNC") Color(0xFFB45309) else Color(0xFF0E8A47),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ticket.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${ticket.category} • ${formatShortDate(ticket.createdAtEpochMs)}",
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
}

private data class SafetyGuideEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val steps: List<String>
)

@Composable
fun TelefamSafetyCenterScreen(
    onOpenPrivacy: () -> Unit,
    onOpenReport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val guides = remember {
        listOf(
            SafetyGuideEntry(
                icon = TelefamLucideIcons.ShieldCheck,
                title = "Protect your account access",
                subtitle = "Keep sign-in verification and contact checks up to date.",
                steps = listOf(
                    "Verify a phone number you control before enabling Contacts-only rules.",
                    "Review saved accounts regularly and remove devices you no longer use.",
                    "Never share 6-digit verification codes with anyone, including people claiming to be support."
                )
            ),
            SafetyGuideEntry(
                icon = TelefamLucideIcons.Lock,
                title = "Private messaging & safety numbers",
                subtitle = "Confirm who you are chatting with and control message sharing.",
                steps = listOf(
                    "Open any chat menu and choose Verify Encryption to compare your 60-digit code in person or over video.",
                    "Turn on Disappearing Messages when discussing sensitive topics.",
                    "Restrict screenshots, media saving, and forwarding to Contacts or Nobody."
                )
            ),
            SafetyGuideEntry(
                icon = TelefamLucideIcons.Users,
                title = "Manage unwanted interactions",
                subtitle = "Decide who can view your profile, reply, or reach out.",
                steps = listOf(
                    "Switch to a Private Account so only approved followers can view your activity.",
                    "Enable Message Requests to review messages from people outside your contacts before replying.",
                    "Adjust video, comment, and mention permissions anytime under Privacy."
                )
            ),
            SafetyGuideEntry(
                icon = TelefamLucideIcons.Ban,
                title = "Block or report abusive behavior",
                subtitle = "Take immediate action if someone makes you feel unsafe.",
                steps = listOf(
                    "Use Block from a user's profile or chat menu to stop all messages and calls immediately.",
                    "Submit a report with clear context so our safety team can review policy violations.",
                    "You can manage or unblock accounts anytime in Blocked accounts."
                )
            ),
            SafetyGuideEntry(
                icon = TelefamLucideIcons.AlertCircle,
                title = "Spot scams and impersonation",
                subtitle = "Stay alert for phishing links, urgent requests, and fake profiles.",
                steps = listOf(
                    "Avoid opening unfamiliar external links or sending money to strangers.",
                    "Be cautious of accounts rushing conversations off Telefam or asking for personal details.",
                    "Report impersonation immediately through Report a problem."
                )
            ),
            SafetyGuideEntry(
                icon = TelefamLucideIcons.Clock,
                title = "Account deletion & 30-day recovery",
                subtitle = "Understand what happens if you decide to leave Telefam.",
                steps = listOf(
                    "Download a copy of your account data before starting deletion.",
                    "Accounts enter a 30-day grace window where signing back in restores your profile."
                )
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_safety_center_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_safety_center),
            backTestTag = "safety_center_back_button",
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
                items(guides, key = { it.title }) { guide ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE00717)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = guide.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = guide.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = guide.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = colors.homeMutedText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            guide.steps.forEach { step ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFE00717),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item("safety_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPrivacy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Text(stringResource(R.string.telefam_settings_account_privacy))
                        }
                        Button(
                            onClick = onOpenReport,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White)
                        ) {
                            Text(stringResource(R.string.telefam_settings_report_problem))
                        }
                    }
                }
            }
        }
    }
}

private data class HelpFaqEntry(
    val id: String,
    val question: String,
    val answer: String
)

@Composable
fun TelefamHelpSupportScreen(
    onOpenReportProblem: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val searchBg = if (isDark) Color(0xFF1F212B) else Color(0xFFEBECEF)
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val faqs = remember {
        listOf(
            HelpFaqEntry(
                id = "add_account",
                question = "How do I add or switch between accounts?",
                answer = "Open Settings and privacy > Add account. Each saved account stays isolated with its own messages, contacts, and preferences. Switching accounts previews logging out of the current session view before opening the next one."
            ),
            HelpFaqEntry(
                id = "contacts_privacy",
                question = "Why does Contacts privacy ask me to verify my phone number?",
                answer = "Setting interactions, calls, or media controls to Contacts requires a verified phone number on your profile so your contact circle can be matched reliably. You can verify directly from the prompt with a 6-digit SMS code."
            ),
            HelpFaqEntry(
                id = "offline",
                question = "Can I update my privacy or preferences while offline?",
                answer = "Yes. Changes to privacy, notifications, and content preferences apply right away on your device and sync silently in the background as soon as you reconnect."
            ),
            HelpFaqEntry(
                id = "delete_recover",
                question = "Can I recover my account after requesting deletion?",
                answer = "Yes. You can download a copy of your data first, and once deletion is confirmed you are signed out immediately. Logging back into Telefam within 30 days cancels the deletion request and restores your account."
            ),
            HelpFaqEntry(
                id = "verify_e2ee",
                question = "How do I verify end-to-end encryption in a chat?",
                answer = "Open any conversation, tap the top-right menu, and select Verify End-to-End Encryption. Compare the 60-digit safety code with your contact and mark them as verified."
            ),
            HelpFaqEntry(
                id = "share_qr",
                question = "How does Share profile QR code work?",
                answer = "Your Share profile screen creates a scannable QR code with your photo in the center along with a direct link you can copy or share to any app."
            )
        )
    }

    var query by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>("add_account") }

    val filtered = remember(query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) faqs
        else faqs.filter {
            it.question.lowercase().contains(needle) || it.answer.lowercase().contains(needle)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_help_support_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_help_support),
            backTestTag = "help_support_back_button",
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
                item("faq_search") {
                    SettingsSearchBar(
                        query = query,
                        placeholder = stringResource(R.string.telefam_help_search_hint),
                        backgroundColor = searchBg,
                        testTag = "help_search_input",
                        onQueryChange = { query = it }
                    )
                }

                items(filtered, key = { it.id }) { faq ->
                    val expanded = expandedId == faq.id
                    Surface(
                        onClick = { expandedId = if (expanded) null else faq.id },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = faq.question,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (expanded) TelefamLucideIcons.ChevronDown else TelefamLucideIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFFE00717),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = faq.answer,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }

                item("contact_btn") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onOpenReportProblem,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("help_open_report_button"),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White)
                    ) {
                        Icon(TelefamLucideIcons.Flag, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.telefam_help_contact_btn))
                    }
                }
            }
        }
    }
}

@Composable
fun TelefamTermsAndPoliciesScreen(
    policyStatus: TelefamPolicyStatusDto,
    onAgreePolicies: (tosVersion: String, privacyVersion: String, guidelinesVersion: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    var selectedTab by remember { mutableIntStateOf(0) }
    val hasAgreed = policyStatus.agreed

    val sections = remember(selectedTab) {
        when (selectedTab) {
            0 -> listOf(
                "1. Acceptance of Terms" to "By creating or using a Telefam account, you agree to follow these Terms of Service, our Privacy Policy, and our Community Guidelines across all devices linked to your account.",
                "2. Eligibility & Account Accuracy" to "You must provide accurate sign-in details, protect your access credentials, and be legally permitted to use messaging services in your region. One person may maintain separate saved accounts on a device, each subject to these terms.",
                "3. User Content & Licensing" to "You retain ownership of messages, profile photos, and media you share on Telefam. You grant Telefam only the limited license needed to deliver, display, and store your shared content according to your privacy selections.",
                "4. Acceptable Conduct" to "You may not distribute unlawful content, automate spam, impersonate others, attempt unauthorized access to another user's account or device, or interfere with service availability.",
                "5. Account Suspension & 30-Day Deletion" to "You may request account deletion anytime from Settings and privacy. Your account is signed out immediately and enters a 30-day recovery period, after which your profile and records are permanently removed."
            )
            1 -> listOf(
                "1. Information You Provide" to "Telefam processes the profile information you choose to enter—such as your display name, username, bio, profile photos, and verified phone number or sign-in identifier—to power your account and contacts directory.",
                "2. Private Messaging & Controls" to "Private chats use end-to-end encryption keys between participants. Privacy settings—including Private Account, Activity Status, Read Receipts, Message Requests, and Contacts-only permissions—are enforced across your devices.",
                "3. Offline Storage & Account Separation" to "Preferences and recent conversations are cached locally so the app works smoothly offline and syncs silently when connected. Saved accounts on a shared device remain isolated from one another.",
                "4. Your Data Rights & Exports" to "You can download a portable copy of your account summary using Download my data, update or remove profile media anytime, or initiate a 30-day permanent deletion.",
                "5. Support Tickets & Safety Reports" to "When you submit a problem ticket or safety report, we process the category, description, and relevant report metadata solely to investigate and resolve the issue."
            )
            else -> listOf(
                "1. Respect Every Community Member" to "Treat people with dignity. Harassment, hate speech, threats of violence, doxxing, and targeted intimidation have no place on Telefam.",
                "2. Keep Conversations Authentic" to "Do not impersonate individuals, brands, or support teams. Avoid deceptive spam, mass unsolicited messaging, or misleading links.",
                "3. Respect Consent & Boundaries" to "Honor privacy settings, disappearing messages, and blocks. Do not attempt to bypass screenshot, forwarding, or media-saving restrictions set by others.",
                "4. Safety Reporting & Enforcement" to "If you encounter harmful behavior, block the account and submit a report. Confirmed violations may result in content removal or permanent account restriction."
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_terms_policies_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_terms_policies),
            backTestTag = "terms_policies_back_button",
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterOptionChip(
                        label = stringResource(R.string.telefam_policy_terms_tab),
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("policy_tab_terms")
                    )
                    FilterOptionChip(
                        label = stringResource(R.string.telefam_policy_privacy_tab),
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("policy_tab_privacy")
                    )
                    FilterOptionChip(
                        label = stringResource(R.string.telefam_policy_guidelines_tab),
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("policy_tab_guidelines")
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item("version_pill") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.FileCheck2,
                                    contentDescription = null,
                                    tint = if (hasAgreed) Color(0xFF0E8A47) else Color(0xFFE00717),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Version ${policyStatus.tosVersion}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasAgreed) {
                                    Text(
                                        text = stringResource(R.string.telefam_policy_agreed_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF0E8A47)
                                    )
                                }
                            }
                        }
                    }

                    items(sections, key = { it.first }) { (heading, body) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = body,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Button(
                        onClick = {
                            onAgreePolicies(
                                policyStatus.tosVersion,
                                policyStatus.privacyVersion,
                                policyStatus.guidelinesVersion
                            )
                        },
                        enabled = !hasAgreed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .heightIn(min = 48.dp)
                            .testTag("policy_agree_button"),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE00717),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF0E8A47).copy(alpha = 0.16f),
                            disabledContentColor = Color(0xFF0E8A47)
                        )
                    ) {
                        if (hasAgreed) {
                            Icon(TelefamLucideIcons.Check, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = stringResource(
                                if (hasAgreed) R.string.telefam_policy_agreed_badge else R.string.telefam_policy_agree_btn
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TelefamAboutScreen(
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    val licenses = remember {
        listOf(
            "Jetpack Compose & Material 3" to "Apache License 2.0",
            "Kotlin Coroutines & Serialization" to "Apache License 2.0",
            "libsignal Protocol" to "GNU AGPLv3",
            "ZXing Core QR Engine" to "Apache License 2.0",
            "OkHttp & Moshi" to "Apache License 2.0"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_about_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_about),
            backTestTag = "about_back_button",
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item("brand_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE00717)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Send,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.telefam_brand_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.homeMutedText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.telefam_about_copyright),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                item("oss_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.telefam_about_open_source),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            licenses.forEachIndexed { idx, (lib, lic) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lib,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = lic,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.homeMutedText
                                    )
                                }
                                if (idx < licenses.lastIndex) {
                                    HorizontalDivider(color = borderColor)
                                }
                            }
                        }
                    }
                }

                item("terms_shortcut") {
                    OutlinedButton(
                        onClick = onOpenTerms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("about_terms_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text(stringResource(R.string.telefam_settings_terms_policies))
                    }
                }
            }
        }
    }
}

private fun formatShortDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMs))
}
