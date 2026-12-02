package com.telefam.tele.app.ui.contacts

import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamContactRelationDto
import com.telefam.tele.app.data.TelefamContactSummaryDto
import com.telefam.tele.app.data.TelefamCountries
import com.telefam.tele.app.ui.auth.TelefamContactsTab
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelefamContactsScreen(
    activeTab: TelefamContactsTab,
    searchQuery: String,
    contacts: List<TelefamContactSummaryDto>,
    mediaBytesById: Map<String, ByteArray>,
    isInitialLoading: Boolean,
    isRefreshing: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    onSelectTab: (TelefamContactsTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleTheme: (currentlyDark: Boolean) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenUserProfile: (TelefamContactSummaryDto) -> Unit,
    onToggleFollow: (targetUserId: String, follow: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = layoutInfo.totalItemsCount
            total > 0 && lastIndex >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoadingMore) {
        if (shouldLoadMore && hasMore && !isLoadingMore) {
            onLoadMore()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.homeHeaderCrimson)
            .testTag("telefam_contacts_screen")
    ) {
        ContactsCrimsonHeader(
            activeTab = activeTab,
            searchQuery = searchQuery,
            isDark = isDark,
            onSearchQueryChange = onSearchQueryChange,
            onToggleTheme = { onToggleTheme(isDark) },
            onSelectTab = onSelectTab
        )

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.homeBodySurface
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp)
                    ) {
                        item(key = "section_header") {
                            val sectionLabel = when (activeTab) {
                                TelefamContactsTab.ALL -> stringResource(R.string.telefam_contacts_tab_all)
                                TelefamContactsTab.SUGGESTIONS -> stringResource(R.string.telefam_contacts_tab_suggestions)
                                TelefamContactsTab.FOLLOWERS -> stringResource(R.string.telefam_contacts_tab_followers)
                                TelefamContactsTab.FOLLOWING -> stringResource(R.string.telefam_contacts_tab_following)
                            }.uppercase()

                            Text(
                                text = sectionLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.homeMutedText,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )
                        }

                        if (isInitialLoading && contacts.isEmpty()) {
                            items(6, key = { "skeleton_$it" }) {
                                ContactSkeletonRow()
                            }
                        } else if (contacts.isEmpty()) {
                            item(key = "empty_contacts") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 56.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(colors.homeIconBadgeBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = TelefamLucideIcons.Users,
                                                contentDescription = null,
                                                tint = colors.brandCrimson,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = stringResource(R.string.telefam_contacts_empty),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = contacts,
                                key = { it.userId }
                            ) { contact ->
                                ContactDirectoryRow(
                                    contact = contact,
                                    avatarBytes = contact.avatarMediaId?.let { mediaBytesById[it] },
                                    onClick = { onOpenUserProfile(contact) },
                                    onFollowToggle = {
                                        onToggleFollow(
                                            contact.userId,
                                            !contact.relation.followingByViewer
                                        )
                                    }
                                )
                            }

                            if (isLoadingMore) {
                                item(key = "loading_more_footer") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = colors.brandCrimson,
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp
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
private fun ContactsCrimsonHeader(
    activeTab: TelefamContactsTab,
    searchQuery: String,
    isDark: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectTab: (TelefamContactsTab) -> Unit
) {
    val colors = LocalTelefamColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(top = 8.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag("contacts_search_input_container"),
                shape = RoundedCornerShape(23.dp),
                color = colors.homeSearchPillSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 15.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.Search,
                        contentDescription = stringResource(R.string.telefam_cd_search),
                        tint = colors.homeSearchText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.telefam_contacts_search_placeholder),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = colors.homeSearchText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(colors.brandCrimson),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                color = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contacts_search_field")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = TelefamLucideIcons.X,
                                contentDescription = stringResource(R.string.telefam_close),
                                tint = colors.homeSearchText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                onClick = onToggleTheme,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("contacts_theme_toggle_button"),
                shape = RoundedCornerShape(20.dp),
                color = colors.homeThemePillSurface,
                border = BorderStroke(1.dp, colors.homeThemePillBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDark) TelefamLucideIcons.Moon else TelefamLucideIcons.Sun,
                        contentDescription = stringResource(R.string.telefam_cd_theme_toggle),
                        tint = colors.homeThemePillIcon,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isDark) R.string.telefam_theme_dark else R.string.telefam_theme_light
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.homeThemePillText,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                TelefamContactsTab.ALL to R.string.telefam_contacts_tab_all,
                TelefamContactsTab.SUGGESTIONS to R.string.telefam_contacts_tab_suggestions,
                TelefamContactsTab.FOLLOWERS to R.string.telefam_contacts_tab_followers,
                TelefamContactsTab.FOLLOWING to R.string.telefam_contacts_tab_following
            )
            tabs.forEach { (tab, labelRes) ->
                val selected = activeTab == tab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) Color.White else Color.Transparent,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("contacts_filter_${tab.wireValue.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) colors.brandCrimson else Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContactDirectoryRow(
    contact: TelefamContactSummaryDto,
    avatarBytes: ByteArray?,
    onClick: () -> Unit,
    onFollowToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val countryDisplay = remember(contact.countryIso) {
        TelefamCountries.findByIso(contact.countryIso)?.name.orEmpty()
    }
    val subtitle = remember(contact.username, countryDisplay) {
        if (countryDisplay.isNotBlank()) {
            "@${contact.username} • $countryDisplay"
        } else {
            "@${contact.username}"
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("contact_row_${contact.userId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TelefamContactAvatar(
            displayName = contact.displayName,
            avatarBytes = avatarBytes,
            size = 50.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val nick = contact.relation.nickname
                if (!nick.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.homeIconBadgeBg
                    ) {
                        Text(
                            text = nick,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.brandCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = colors.homeMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        TelefamRelationshipPillButton(
            relation = contact.relation,
            onClick = onFollowToggle,
            testTag = "contact_follow_btn_${contact.userId}"
        )
    }
}

@Composable
fun TelefamContactAvatar(
    displayName: String,
    avatarBytes: ByteArray?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val decoded = remember(avatarBytes) {
        avatarBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val initials = remember(displayName) {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.isEmpty() -> "T"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF1D3B5C)),
        contentAlignment = Alignment.Center
    ) {
        if (decoded != null) {
            Image(
                bitmap = decoded,
                contentDescription = stringResource(R.string.telefam_cd_user_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFF60A5FA)
            )
        }
    }
}

@Composable
fun TelefamRelationshipPillButton(
    relation: TelefamContactRelationDto,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val (labelRes, icon, containerColor, contentColor, border) = when {
        relation.isFriends -> RelationshipButtonStyle(
            labelRes = R.string.telefam_friends,
            icon = TelefamLucideIcons.Users,
            containerColor = colors.homeIconBadgeBg.copy(alpha = 0.25f),
            contentColor = colors.brandCrimson,
            border = BorderStroke(1.dp, colors.brandCrimson.copy(alpha = 0.7f))
        )
        relation.followingByViewer -> RelationshipButtonStyle(
            labelRes = R.string.telefam_following,
            icon = TelefamLucideIcons.UserCheck,
            containerColor = colors.cardBackground,
            contentColor = colors.textPrimary,
            border = BorderStroke(1.dp, colors.dividerColor)
        )
        relation.followedByTarget -> RelationshipButtonStyle(
            labelRes = R.string.telefam_follow_back,
            icon = TelefamLucideIcons.UserPlus,
            containerColor = colors.brandCrimson,
            contentColor = Color.White,
            border = null
        )
        else -> RelationshipButtonStyle(
            labelRes = R.string.telefam_follow,
            icon = TelefamLucideIcons.UserPlus,
            containerColor = colors.brandCrimson,
            contentColor = Color.White,
            border = null
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = border,
        modifier = modifier
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

private data class RelationshipButtonStyle(
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val border: BorderStroke?
)

@Composable
private fun ContactSkeletonRow() {
    val colors = LocalTelefamColors.current
    val transition = rememberInfiniteTransition(label = "contact_skeleton_shimmer")
    val shimmerShift by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    val baseColor = colors.dividerColor.copy(alpha = shimmerShift * 0.45f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("contacts_skeleton_row"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(baseColor)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(15.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(baseColor)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(baseColor)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(baseColor)
        )
    }
}
