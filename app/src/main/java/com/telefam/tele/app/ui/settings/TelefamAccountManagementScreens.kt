package com.telefam.tele.app.ui.settings

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamAccountDataExportDto
import com.telefam.tele.app.data.TelefamSavedAccountSummaryDto
import com.telefam.tele.app.data.TelefamUserProfileDto
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.contacts.TelefamContactAvatar
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark

@Composable
fun TelefamAddAccountScreen(
    activeUserId: String,
    savedAccounts: List<TelefamSavedAccountSummaryDto>,
    activeAvatarBytes: ByteArray?,
    contactMediaBytesById: Map<String, ByteArray>,
    showAddLogoutPreview: Boolean,
    switchPreviewTarget: TelefamSavedAccountSummaryDto?,
    onRequestAddAccount: () -> Unit,
    onDismissAddLogoutPreview: () -> Unit,
    onConfirmAddAccount: () -> Unit,
    onRequestSwitchAccount: (TelefamSavedAccountSummaryDto) -> Unit,
    onDismissSwitchPreview: () -> Unit,
    onConfirmSwitchAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    var pendingRemoveTarget by remember { mutableStateOf<TelefamSavedAccountSummaryDto?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_add_account_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_add_account),
            backTestTag = "add_account_back_button",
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
                item("isolation_banner") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) Color(0xFF231317) else Color(0xFFFDF0F2),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF472329) else Color(0xFFF6D9DD))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE00717)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.ShieldCheck,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.telefam_accounts_isolation_note),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                item("saved_header") {
                    Text(
                        text = stringResource(R.string.telefam_accounts_saved_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = colors.homeMutedText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                items(
                    items = savedAccounts,
                    key = { it.userId }
                ) { account ->
                    val isActive = account.userId == activeUserId
                    val avBytes = if (isActive && activeAvatarBytes != null) {
                        activeAvatarBytes
                    } else {
                        account.avatarMediaId?.let { contactMediaBytesById[it] }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_account_card_${account.userId}"),
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) Color(0xFFE00717) else borderColor
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelefamContactAvatar(
                                displayName = account.displayName,
                                avatarBytes = avBytes,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = account.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isActive) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isDark) Color(0xFF172C24) else Color(0xFFEAF7F0)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.telefam_accounts_active_badge),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (isDark) Color(0xFF4ADE80) else Color(0xFF0E8A47),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "@${account.username} • ${account.displayIdentifier}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = colors.homeMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (!isActive) {
                                Surface(
                                    onClick = { onRequestSwitchAccount(account) },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE00717),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .testTag("switch_account_btn_${account.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = TelefamLucideIcons.ArrowRightLeft,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.telefam_accounts_switch),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            IconButton(
                                onClick = { pendingRemoveTarget = account },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("remove_account_btn_${account.userId}")
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.UserMinus,
                                    contentDescription = stringResource(R.string.telefam_remove),
                                    tint = colors.homeMutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item("add_another_btn") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onRequestAddAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("add_another_account_button"),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE00717),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = TelefamLucideIcons.Plus,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.telefam_accounts_add_button),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }

    if (showAddLogoutPreview) {
        AlertDialog(
            onDismissRequest = onDismissAddLogoutPreview,
            icon = {
                Icon(
                    imageVector = TelefamLucideIcons.LogOut,
                    contentDescription = null,
                    tint = Color(0xFFE00717)
                )
            },
            title = { Text(stringResource(R.string.telefam_accounts_logout_preview_title)) },
            text = { Text(stringResource(R.string.telefam_accounts_logout_preview_add_body)) },
            confirmButton = {
                Button(
                    onClick = onConfirmAddAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_add_account_logout_btn")
                ) {
                    Text(stringResource(R.string.telefam_accounts_continue_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissAddLogoutPreview) {
                    Text(stringResource(R.string.telefam_cancel))
                }
            }
        )
    }

    switchPreviewTarget?.let { target ->
        AlertDialog(
            onDismissRequest = onDismissSwitchPreview,
            icon = {
                Icon(
                    imageVector = TelefamLucideIcons.ArrowRightLeft,
                    contentDescription = null,
                    tint = Color(0xFFE00717)
                )
            },
            title = { Text(stringResource(R.string.telefam_accounts_logout_preview_title)) },
            text = {
                Text(stringResource(R.string.telefam_accounts_logout_preview_switch_body, target.displayName))
            },
            confirmButton = {
                Button(
                    onClick = onConfirmSwitchAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_switch_account_btn")
                ) {
                    Text(stringResource(R.string.telefam_accounts_continue_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSwitchPreview) {
                    Text(stringResource(R.string.telefam_cancel))
                }
            }
        )
    }

    pendingRemoveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoveTarget = null },
            icon = {
                Icon(
                    imageVector = TelefamLucideIcons.UserMinus,
                    contentDescription = null,
                    tint = Color(0xFFE00717)
                )
            },
            title = { Text(stringResource(R.string.telefam_accounts_remove_title)) },
            text = {
                Text(stringResource(R.string.telefam_accounts_remove_body, target.displayName))
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.userId
                        pendingRemoveTarget = null
                        onRemoveAccount(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_remove_account_btn")
                ) {
                    Text(stringResource(R.string.telefam_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveTarget = null }) {
                    Text(stringResource(R.string.telefam_cancel))
                }
            }
        )
    }
}

@Composable
fun TelefamDeleteAccountScreen(
    profile: TelefamUserProfileDto?,
    authMethod: String,
    displayIdentifier: String,
    isExportingData: Boolean,
    accountDataExport: TelefamAccountDataExportDto?,
    otpChallengeId: String,
    otpMaskedTarget: String,
    isLoading: Boolean,
    errorMessage: String?,
    onExportData: () -> Unit,
    onSendDeleteOtp: () -> Unit,
    onConfirmDeleteWithOtp: (String) -> Unit,
    onConfirmDeleteWithGoogle: (Activity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val context = LocalContext.current
    val activity = context as? Activity
    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE7E8EC)

    var otpInput by remember(otpChallengeId) { mutableStateOf("") }
    var usePhoneOtpFallback by remember(authMethod) { mutableStateOf(authMethod != "GOOGLE") }
    var showFinalConfirmDialog by remember { mutableStateOf(false) }

    val exportJsonString = remember(accountDataExport) {
        accountDataExport?.let { exportDto ->
            runCatching {
                Moshi.Builder()
                    .addLast(KotlinJsonAdapterFactory())
                    .build()
                    .adapter(TelefamAccountDataExportDto::class.java)
                    .indent("  ")
                    .toJson(exportDto)
            }.getOrNull()
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = exportJsonString ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_delete_account_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_delete_account),
            backTestTag = "delete_account_back_button",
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
                item("recovery_notice") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color(0xFF261216) else Color(0xFFFDF0F2),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF4F222A) else Color(0xFFF6D5DA))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE00717)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Clock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.telefam_delete_notice_title),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.telefam_delete_notice_body),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }

                item("export_card") {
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
                                        imageVector = TelefamLucideIcons.Download,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.telefam_delete_export_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.telefam_delete_export_sub),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                                        color = colors.homeMutedText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onExportData,
                                enabled = !isExportingData,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .testTag("export_account_data_button"),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, Color(0xFFE00717)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE00717))
                            ) {
                                if (isExportingData) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFE00717)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.telefam_delete_export_btn),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }

                            if (accountDataExport != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isDark) Color(0xFF172C24) else Color(0xFFEAF7F0)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${stringResource(R.string.telefam_delete_export_ready)} • @${accountDataExport.profile.username}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDark) Color(0xFF4ADE80) else Color(0xFF0E8A47)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${accountDataExport.profile.followersCount} followers • ${accountDataExport.profile.followingCount} following • ${accountDataExport.conversationsCount} conversations",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = {
                                                    saveJsonLauncher.launch("telefam_${accountDataExport.profile.username}_data.json")
                                                },
                                                enabled = !exportJsonString.isNullOrBlank(),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("save_export_json_button"),
                                                shape = RoundedCornerShape(20.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF0E8A47),
                                                    contentColor = Color.White
                                                )
                                            ) {
                                                Text(stringResource(R.string.telefam_delete_save_json))
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val jsonPayload = exportJsonString ?: return@OutlinedButton
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/json"
                                                        putExtra(Intent.EXTRA_SUBJECT, "Telefam Data Export")
                                                        putExtra(Intent.EXTRA_TEXT, jsonPayload)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, null))
                                                },
                                                enabled = !exportJsonString.isNullOrBlank(),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("share_export_json_button"),
                                                shape = RoundedCornerShape(20.dp)
                                            ) {
                                                Text(stringResource(R.string.telefam_delete_share_json))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item("verify_card") {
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
                                        imageVector = TelefamLucideIcons.KeyRound,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.telefam_delete_verify_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = displayIdentifier,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                        color = colors.homeMutedText
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (authMethod == "GOOGLE" && profile?.phoneVerified == true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterOptionChip(
                                        label = "Google",
                                        selected = !usePhoneOtpFallback,
                                        onClick = { usePhoneOtpFallback = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterOptionChip(
                                        label = "Phone OTP",
                                        selected = usePhoneOtpFallback,
                                        onClick = { usePhoneOtpFallback = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            if (authMethod == "GOOGLE" && !usePhoneOtpFallback) {
                                Text(
                                    text = stringResource(R.string.telefam_delete_verify_google_sub),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showFinalConfirmDialog = true },
                                    enabled = !isLoading && activity != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("delete_google_verify_button"),
                                    shape = RoundedCornerShape(25.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE00717),
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(stringResource(R.string.telefam_delete_verify_google_btn))
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.telefam_delete_verify_otp_sub),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onSendDeleteOtp,
                                    enabled = !isLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp)
                                        .testTag("send_delete_otp_button"),
                                    shape = RoundedCornerShape(22.dp)
                                ) {
                                    Text(
                                        text = if (otpMaskedTarget.isNotBlank()) {
                                            "${stringResource(R.string.telefam_delete_send_otp_btn)} ($otpMaskedTarget)"
                                        } else {
                                            stringResource(R.string.telefam_delete_send_otp_btn)
                                        }
                                    )
                                }
                                if (otpChallengeId.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedTextField(
                                        value = otpInput,
                                        onValueChange = { raw -> otpInput = raw.filter { it.isDigit() }.take(6) },
                                        singleLine = true,
                                        label = { Text(stringResource(R.string.telefam_otp_heading)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("delete_otp_input"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFFE00717),
                                            unfocusedBorderColor = borderColor
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { showFinalConfirmDialog = true },
                                        enabled = !isLoading && otpInput.length == 6,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("confirm_delete_account_otp_button"),
                                        shape = RoundedCornerShape(25.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFE00717),
                                            contentColor = Color.White
                                        )
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }
                                        Text(stringResource(R.string.telefam_delete_confirm_btn))
                                    }
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.errorSurface
                                ) {
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.errorText,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFinalConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showFinalConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = TelefamLucideIcons.Trash2,
                    contentDescription = null,
                    tint = Color(0xFFE00717)
                )
            },
            title = { Text(stringResource(R.string.telefam_settings_delete_account)) },
            text = { Text(stringResource(R.string.telefam_delete_notice_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showFinalConfirmDialog = false
                        if (authMethod == "GOOGLE" && !usePhoneOtpFallback) {
                            activity?.let(onConfirmDeleteWithGoogle)
                        } else {
                            onConfirmDeleteWithOtp(otpInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE00717), contentColor = Color.White),
                    modifier = Modifier.testTag("final_confirm_delete_dialog_btn")
                ) {
                    Text(stringResource(R.string.telefam_delete_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalConfirmDialog = false }) {
                    Text(stringResource(R.string.telefam_cancel))
                }
            }
        )
    }
}

@Composable
internal fun FilterOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Color(0xFFE00717) else (if (isDark) Color(0xFF222530) else Color(0xFFF1F2F6)),
        modifier = modifier.heightIn(min = 38.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) Color.White else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
