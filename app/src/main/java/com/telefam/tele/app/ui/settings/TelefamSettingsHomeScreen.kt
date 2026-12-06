package com.telefam.tele.app.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.ui.auth.TelefamHomeOverlay
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark

private data class TelefamSettingsRowSpec(
    val id: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val keywords: String,
    val icon: ImageVector,
    val overlay: TelefamHomeOverlay,
    val testTag: String
)

private data class TelefamSettingsSectionSpec(
    val id: String,
    val titleRes: Int,
    val rows: List<TelefamSettingsRowSpec>
)

private val settingsSections = listOf(
    TelefamSettingsSectionSpec(
        id = "account",
        titleRes = R.string.telefam_settings_sec_account,
        rows = listOf(
            TelefamSettingsRowSpec(
                id = "add_account",
                titleRes = R.string.telefam_settings_add_account,
                subtitleRes = R.string.telefam_settings_add_account_sub,
                keywords = "switch accounts multi logout sign in saved profile",
                icon = TelefamLucideIcons.Plus,
                overlay = TelefamHomeOverlay.SETTINGS_ADD_ACCOUNT,
                testTag = "settings_row_add_account"
            ),
            TelefamSettingsRowSpec(
                id = "delete_account",
                titleRes = R.string.telefam_settings_delete_account,
                subtitleRes = R.string.telefam_settings_delete_account_sub,
                keywords = "remove export download data 30 days otp google verify",
                icon = TelefamLucideIcons.Trash2,
                overlay = TelefamHomeOverlay.SETTINGS_DELETE_ACCOUNT,
                testTag = "settings_row_delete_account"
            ),
            TelefamSettingsRowSpec(
                id = "account_privacy",
                titleRes = R.string.telefam_settings_account_privacy,
                subtitleRes = R.string.telefam_settings_account_privacy_sub,
                keywords = "private account activity status contacts block calls read receipt",
                icon = TelefamLucideIcons.ShieldCheck,
                overlay = TelefamHomeOverlay.SETTINGS_ACCOUNT_PRIVACY,
                testTag = "settings_row_account_privacy"
            ),
            TelefamSettingsRowSpec(
                id = "share_profile",
                titleRes = R.string.telefam_settings_share_profile,
                subtitleRes = R.string.telefam_settings_share_profile_sub,
                keywords = "qr code link copy url username avatar scan",
                icon = TelefamLucideIcons.Share2,
                overlay = TelefamHomeOverlay.SETTINGS_SHARE_PROFILE,
                testTag = "settings_row_share_profile"
            )
        )
    ),
    TelefamSettingsSectionSpec(
        id = "content_activity",
        titleRes = R.string.telefam_settings_sec_content,
        rows = listOf(
            TelefamSettingsRowSpec(
                id = "notifications",
                titleRes = R.string.telefam_settings_notifications,
                subtitleRes = R.string.telefam_settings_notifications_sub,
                keywords = "push email sms alerts sound vibration mentions messages",
                icon = TelefamLucideIcons.Bell,
                overlay = TelefamHomeOverlay.SETTINGS_NOTIFICATIONS,
                testTag = "settings_row_notifications"
            ),
            TelefamSettingsRowSpec(
                id = "content_prefs",
                titleRes = R.string.telefam_settings_content_prefs,
                subtitleRes = R.string.telefam_settings_content_prefs_sub,
                keywords = "suggested content language video quality autoplay sensitive filter",
                icon = TelefamLucideIcons.Heart,
                overlay = TelefamHomeOverlay.SETTINGS_CONTENT_PREFS,
                testTag = "settings_row_content_prefs"
            )
        )
    ),
    TelefamSettingsSectionSpec(
        id = "privacy_safety",
        titleRes = R.string.telefam_settings_sec_privacy_safety,
        rows = listOf(
            TelefamSettingsRowSpec(
                id = "interaction_privacy",
                titleRes = R.string.telefam_settings_interaction_privacy,
                subtitleRes = R.string.telefam_settings_interaction_privacy_sub,
                keywords = "videos likes comments following mention anyone contacts nobody phone",
                icon = TelefamLucideIcons.Lock,
                overlay = TelefamHomeOverlay.SETTINGS_INTERACTION_PRIVACY,
                testTag = "settings_row_interaction_privacy"
            ),
            TelefamSettingsRowSpec(
                id = "blocked_accounts",
                titleRes = R.string.telefam_settings_blocked_accounts,
                subtitleRes = R.string.telefam_settings_blocked_accounts_sub,
                keywords = "block unblock manage users muted",
                icon = TelefamLucideIcons.Ban,
                overlay = TelefamHomeOverlay.SETTINGS_BLOCKED_ACCOUNTS,
                testTag = "settings_row_blocked_accounts"
            ),
            TelefamSettingsRowSpec(
                id = "report_problem",
                titleRes = R.string.telefam_settings_report_problem,
                subtitleRes = R.string.telefam_settings_report_problem_sub,
                keywords = "ticket support bug abuse feedback submit",
                icon = TelefamLucideIcons.Flag,
                overlay = TelefamHomeOverlay.SETTINGS_REPORT_PROBLEM,
                testTag = "settings_row_report_problem"
            ),
            TelefamSettingsRowSpec(
                id = "safety_center",
                titleRes = R.string.telefam_settings_safety_center,
                subtitleRes = R.string.telefam_settings_safety_center_sub,
                keywords = "tips tools resources scam safety protection guide",
                icon = TelefamLucideIcons.ShieldCheck,
                overlay = TelefamHomeOverlay.SETTINGS_SAFETY_CENTER,
                testTag = "settings_row_safety_center"
            )
        )
    ),
    TelefamSettingsSectionSpec(
        id = "support_about",
        titleRes = R.string.telefam_settings_sec_support_about,
        rows = listOf(
            TelefamSettingsRowSpec(
                id = "help_support",
                titleRes = R.string.telefam_settings_help_support,
                subtitleRes = R.string.telefam_settings_help_support_sub,
                keywords = "faq questions contact help issue",
                icon = TelefamLucideIcons.CircleHelp,
                overlay = TelefamHomeOverlay.SETTINGS_HELP_SUPPORT,
                testTag = "settings_row_help_support"
            ),
            TelefamSettingsRowSpec(
                id = "terms_policies",
                titleRes = R.string.telefam_settings_terms_policies,
                subtitleRes = R.string.telefam_settings_terms_policies_sub,
                keywords = "terms of service privacy policy community guidelines agree legal",
                icon = TelefamLucideIcons.FileText,
                overlay = TelefamHomeOverlay.SETTINGS_TERMS_POLICIES,
                testTag = "settings_row_terms_policies"
            ),
            TelefamSettingsRowSpec(
                id = "about",
                titleRes = R.string.telefam_settings_about,
                subtitleRes = R.string.telefam_settings_about_sub,
                keywords = "version copyright open source licenses telefam",
                icon = TelefamLucideIcons.Info,
                overlay = TelefamHomeOverlay.SETTINGS_ABOUT,
                testTag = "settings_row_about"
            )
        )
    )
)

@Composable
fun TelefamSettingsHomeScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectOverlay: (TelefamHomeOverlay) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current

    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF5F5F7)
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val searchBg = if (isDark) Color(0xFF1F212B) else Color(0xFFEBECEF)
    val dividerColor = if (isDark) Color(0xFF282B36) else Color(0xFFECEEF2)

    val titleStrings = settingsSections.associate { sec ->
        sec.id to sec.rows.associate { row ->
            row.id to (stringResource(row.titleRes) to stringResource(row.subtitleRes))
        }
    }
    val sectionTitles = settingsSections.associate { sec ->
        sec.id to stringResource(sec.titleRes)
    }

    val filteredSections = remember(searchQuery, titleStrings, sectionTitles) {
        val needle = searchQuery.trim().lowercase()
        if (needle.isEmpty()) {
            settingsSections
        } else {
            settingsSections.mapNotNull { section ->
                val secTitle = sectionTitles[section.id].orEmpty().lowercase()
                val matchingRows = section.rows.filter { row ->
                    val (title, subtitle) = titleStrings[section.id]?.get(row.id) ?: ("" to "")
                    title.lowercase().contains(needle) ||
                        subtitle.lowercase().contains(needle) ||
                        row.keywords.contains(needle) ||
                        secTitle.contains(needle)
                }
                if (matchingRows.isEmpty()) null else section.copy(rows = matchingRows)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("settings_home_screen")
    ) {
        TelefamCrimsonTopBar(
            title = stringResource(R.string.telefam_settings_title),
            backTestTag = "settings_home_back_button",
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item("search_bar") {
                    SettingsSearchBar(
                        query = searchQuery,
                        placeholder = stringResource(R.string.telefam_settings_search_hint),
                        backgroundColor = searchBg,
                        testTag = "settings_search_input",
                        onQueryChange = onSearchQueryChange
                    )
                }

                if (filteredSections.isEmpty()) {
                    item("empty_results") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, dividerColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = TelefamLucideIcons.Search,
                                    contentDescription = null,
                                    tint = colors.homeMutedText,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.telefam_settings_no_results),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.homeMutedText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    filteredSections.forEach { section ->
                        item("sec_${section.id}") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(section.titleRes),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.homeMutedText,
                                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp, top = 2.dp)
                                )
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = cardBg,
                                    tonalElevation = 0.dp,
                                    shadowElevation = if (isDark) 0.dp else 1.dp
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        section.rows.forEachIndexed { idx, row ->
                                            SettingsSectionRowItem(
                                                title = stringResource(row.titleRes),
                                                subtitle = stringResource(row.subtitleRes),
                                                icon = row.icon,
                                                testTag = row.testTag,
                                                onClick = { onSelectOverlay(row.overlay) }
                                            )
                                            if (idx < section.rows.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                                                    color = dividerColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item("bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun TelefamCrimsonTopBar(
    title: String,
    backTestTag: String,
    onBack: () -> Unit,
    rightAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.homeHeaderCrimson)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.statusBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .heightIn(min = 52.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.telefam_cd_back),
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            )

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                rightAction?.invoke()
            }
        }
    }
}

@Composable
internal fun SettingsSearchBar(
    query: String,
    placeholder: String,
    backgroundColor: Color,
    testTag: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(22.dp),
        color = backgroundColor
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
                tint = colors.homeMutedText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = 14.5.sp,
                    color = colors.textPrimary
                ),
                cursorBrush = SolidColor(colors.brandCrimson),
                modifier = Modifier
                    .weight(1f)
                    .testTag(testTag),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                color = colors.homeMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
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

@Composable
private fun SettingsSectionRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFFE00717)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                ),
                color = colors.homeMutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = TelefamLucideIcons.ChevronRight,
            contentDescription = null,
            tint = Color(0xFFE00717),
            modifier = Modifier.size(18.dp)
        )
    }
}
