package com.telefam.tele.app.ui.settings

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamAppearanceSettingsDto
import com.telefam.tele.app.data.TelefamBubbleDecoration
import com.telefam.tele.app.data.TelefamBubbleStyle
import com.telefam.tele.app.data.TelefamThemeCategory
import com.telefam.tele.app.data.TelefamThemeSceneKind
import com.telefam.tele.app.data.TelefamThemesCatalog
import com.telefam.tele.app.data.TelefamWallpaperTheme
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import com.telefam.tele.app.ui.theme.LocalTelefamIsDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TelefamThemesScreen(
    appearance: TelefamAppearanceSettingsDto,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectBubbleColor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current
    var selectedCategory by remember { mutableStateOf<TelefamThemeCategory?>(null) }

    val activeTheme = TelefamThemesCatalog.resolveTheme(appearance.themeId)
    val activeBubble = TelefamThemesCatalog.resolveBubble(appearance.bubbleColorId)
    val filteredThemes = remember(selectedCategory) {
        if (selectedCategory == null) {
            TelefamThemesCatalog.themes
        } else {
            TelefamThemesCatalog.themes.filter { it.category == selectedCategory }
        }
    }

    val pageBg = if (isDark) Color(0xFF0E0E11) else Color(0xFFF6F6F9)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .testTag("themes_bubbles_screen")
    ) {
        TelefamWaveOverlayHeader(
            title = stringResource(R.string.telefam_themes_title),
            rightIcon = TelefamLucideIcons.Palette,
            rightContentDescription = stringResource(R.string.telefam_themes_title),
            backTestTag = "themes_back_button",
            onBack = onBack
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val columnCount = when {
                maxWidth >= 860.dp -> 5
                maxWidth >= 600.dp -> 4
                else -> 3
            }
            val chunkedThemes = remember(filteredThemes, columnCount) {
                filteredThemes.chunked(columnCount)
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item("chat_preview") {
                    TelefamLiveThemeBubblePreview(
                        theme = activeTheme,
                        bubble = activeBubble,
                        isDark = isDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                item("bubbles_header") {
                    Text(
                        text = stringResource(R.string.telefam_themes_bubble_colours),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item("bubbles_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("bubble_colors_row")
                    ) {
                        items(TelefamThemesCatalog.bubbles, key = { it.id }) { style ->
                            TelefamBubblePreviewSwatchCard(
                                style = style,
                                selected = style.id == activeBubble.id,
                                isDark = isDark,
                                onClick = { onSelectBubbleColor(style.id) }
                            )
                        }
                    }
                }

                item("themes_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.telefam_themes_wallpapers),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item("cat_all") {
                                ThemeCategoryChip(
                                    label = stringResource(R.string.telefam_theme_cat_all),
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null }
                                )
                            }
                            items(TelefamThemeCategory.entries, key = { it.id }) { cat ->
                                val label = when (cat) {
                                    TelefamThemeCategory.CLASSIC -> stringResource(R.string.telefam_theme_cat_classic)
                                    TelefamThemeCategory.ARCHITECTURE -> stringResource(R.string.telefam_theme_cat_architecture)
                                    TelefamThemeCategory.CITYSCAPES -> stringResource(R.string.telefam_theme_cat_cityscapes)
                                    TelefamThemeCategory.WILDLIFE -> stringResource(R.string.telefam_theme_cat_wildlife)
                                    TelefamThemeCategory.LANDSCAPES -> stringResource(R.string.telefam_theme_cat_landscapes)
                                }
                                ThemeCategoryChip(
                                    label = label,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }
                    }
                }

                items(
                    count = chunkedThemes.size,
                    key = { idx -> "row_${chunkedThemes[idx].first().id}" }
                ) { rowIdx ->
                    val rowThemes = chunkedThemes[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        rowThemes.forEach { theme ->
                            TelefamThemeGalleryTile(
                                theme = theme,
                                selected = theme.id == activeTheme.id,
                                onClick = { onSelectTheme(theme.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columnCount - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelefamLiveThemeBubblePreview(
    theme: TelefamWallpaperTheme,
    bubble: TelefamBubbleStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val incomingBg = if (isDark) {
        Color(0xFF1F2330).copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val incomingTextColor = if (isDark) Color(0xFFF3F5FA) else Color(0xFF1A2233)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.35f),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("theme_live_preview")
    ) {
        TelefamThemeWallpaperLayer(
            theme = theme,
            isDark = isDark,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Incoming bubble
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomEnd = 18.dp,
                    bottomStart = 5.dp
                ),
                color = incomingBg,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = stringResource(R.string.telefam_themes_preview_incoming),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = incomingTextColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "09:40",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = incomingTextColor.copy(alpha = 0.6f)
                    )
                }
            }

            // Outgoing decorated bubble
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterEnd
            ) {
                TelefamDecoratedBubble(
                    style = bubble,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 5.dp
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = stringResource(R.string.telefam_themes_preview_outgoing),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color(bubble.textHex)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "09:41",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(bubble.textHex).copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = TelefamLucideIcons.CheckCheck,
                            contentDescription = null,
                            tint = Color(bubble.textHex).copy(alpha = 0.9f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelefamBubblePreviewSwatchCard(
    style: TelefamBubbleStyle,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val cardBg = if (isDark) Color(0xFF17181E) else Color.White
    val borderColor = if (selected) {
        Color(style.startHex)
    } else {
        if (isDark) Color(0xFF282B36) else Color(0xFFE5E7EB)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(108.dp)
            .testTag("bubble_swatch_${style.id}"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Small miniature decorated chat bubble preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isDark) Color(0xFF101218) else Color(0xFFF3F4F6))
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(34.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 2.dp))
                        .background(if (isDark) Color(0xFF2B303E) else Color.White)
                )
                TelefamDecoratedBubble(
                    style = style,
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 8.dp, bottomEnd = 2.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .width(62.dp)
                        .height(21.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(Color(style.textHex).copy(alpha = 0.85f))
                        )
                        Icon(
                            imageVector = TelefamLucideIcons.CheckCheck,
                            contentDescription = null,
                            tint = Color(style.textHex).copy(alpha = 0.9f),
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = style.name,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = TelefamLucideIcons.CheckCircle2,
                        contentDescription = null,
                        tint = Color(style.startHex),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TelefamDecoratedBubble(
    style: TelefamBubbleStyle,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val startColor = Color(style.startHex)
    val endColor = Color(style.endHex)
    val borderColor = Color(style.borderHex)
    val decoColor = Color(style.decorationHex)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(colors = listOf(startColor, endColor))
            )
            .border(
                width = 1.dp,
                color = borderColor.copy(alpha = 0.55f),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawBubbleDecoration(style.decoration, decoColor)
        }
        content()
    }
}

private fun DrawScope.drawBubbleDecoration(
    decoration: TelefamBubbleDecoration,
    decoColor: Color
) {
    val w = size.width
    val h = size.height
    when (decoration) {
        TelefamBubbleDecoration.GLOSSY_CLASSIC -> {
            drawOval(
                color = decoColor.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.05f, -h * 0.45f),
                size = Size(w * 0.9f, h * 0.85f)
            )
        }
        TelefamBubbleDecoration.FROSTED_GLASS -> {
            drawCircle(
                color = decoColor.copy(alpha = 0.18f),
                radius = h * 0.72f,
                center = Offset(w * 0.88f, h * 0.15f)
            )
            drawLine(
                color = decoColor.copy(alpha = 0.25f),
                start = Offset(0f, h * 0.12f),
                end = Offset(w, h * 0.12f),
                strokeWidth = 2f
            )
        }
        TelefamBubbleDecoration.SILK_PINSTRIPES -> {
            var x = -h
            while (x < w + h) {
                drawLine(
                    color = decoColor.copy(alpha = 0.14f),
                    start = Offset(x, h),
                    end = Offset(x + h * 0.7f, 0f),
                    strokeWidth = 2.5f
                )
                x += 16f
            }
        }
        TelefamBubbleDecoration.STARLIGHT_SPARKLE -> {
            val pts = listOf(
                Offset(w * 0.18f, h * 0.28f),
                Offset(w * 0.48f, h * 0.22f),
                Offset(w * 0.76f, h * 0.34f),
                Offset(w * 0.34f, h * 0.72f),
                Offset(w * 0.86f, h * 0.75f)
            )
            pts.forEachIndexed { idx, p ->
                val r = if (idx % 2 == 0) 3.4f else 2.2f
                drawCircle(color = decoColor.copy(alpha = 0.38f), radius = r, center = p)
            }
        }
        TelefamBubbleDecoration.HORIZON_RIM -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(decoColor.copy(alpha = 0.24f), Color.Transparent)
                ),
                size = Size(w, h * 0.45f)
            )
            drawCircle(
                color = decoColor.copy(alpha = 0.15f),
                radius = h * 0.55f,
                center = Offset(w * 0.15f, h * 0.9f)
            )
        }
        TelefamBubbleDecoration.CARBON_TECH -> {
            val step = 14f
            var x = 0f
            while (x < w) {
                var y = 0f
                while (y < h) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = 1.4f,
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
            drawLine(
                color = decoColor.copy(alpha = 0.65f),
                start = Offset(w * 0.06f, 3f),
                end = Offset(w * 0.36f, 3f),
                strokeWidth = 3f
            )
        }
        TelefamBubbleDecoration.PETAL_WAVE -> {
            val wave = Path().apply {
                moveTo(0f, h * 0.72f)
                cubicTo(w * 0.3f, h * 0.25f, w * 0.65f, h * 0.95f, w, h * 0.38f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wave, color = decoColor.copy(alpha = 0.18f))
        }
        TelefamBubbleDecoration.ARCTIC_LATTICE -> {
            val step = 20f
            var x = -h
            while (x < w + h) {
                drawLine(
                    color = decoColor.copy(alpha = 0.14f),
                    start = Offset(x, 0f),
                    end = Offset(x + h, h),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = decoColor.copy(alpha = 0.14f),
                    start = Offset(x + h, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1.5f
                )
                x += step
            }
        }
        TelefamBubbleDecoration.BOTANICAL_CONTOUR -> {
            drawCircle(
                color = decoColor.copy(alpha = 0.16f),
                radius = h * 0.7f,
                center = Offset(w * 0.9f, h * 0.85f),
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = decoColor.copy(alpha = 0.12f),
                radius = h * 1.05f,
                center = Offset(w * 0.9f, h * 0.85f),
                style = Stroke(width = 1.8f)
            )
        }
        TelefamBubbleDecoration.AURORA_RIBBON -> {
            val ribbon = Path().apply {
                moveTo(0f, h * 0.22f)
                cubicTo(w * 0.35f, h * 0.78f, w * 0.72f, -h * 0.1f, w, h * 0.56f)
                lineTo(w, h * 0.82f)
                cubicTo(w * 0.68f, h * 0.22f, w * 0.32f, h * 1.02f, 0f, h * 0.48f)
                close()
            }
            drawPath(ribbon, color = decoColor.copy(alpha = 0.22f))
        }
    }
}

@Composable
private fun ThemeCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val isDark = LocalTelefamIsDark.current

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            colors.brandCrimson
        } else {
            if (isDark) Color(0xFF191B22) else Color.White
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.brandCrimson else colors.dividerColor.copy(alpha = 0.5f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun TelefamThemeGalleryTile(
    theme: TelefamWallpaperTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(shape)
            .border(
                width = if (selected) 3.dp else 0.5.dp,
                color = if (selected) colors.brandCrimson else Color.Black.copy(alpha = 0.08f),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = theme.title }
            .testTag("theme_tile_${theme.id}")
    ) {
        TelefamThemeWallpaperLayer(
            theme = theme,
            isDark = false,
            modifier = Modifier.fillMaxSize()
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.brandCrimson),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TelefamLucideIcons.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun TelefamThemeWallpaperLayer(
    theme: TelefamWallpaperTheme,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (theme.drawableRes != null) {
            Image(
                painter = painterResource(id = theme.drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val paletteColors = theme.gradientColors.map { Color(it) }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(colors = paletteColors)
                )
                drawThemeSceneIllustration(theme.sceneKind, paletteColors)
            }
        }

        if (isDark || theme.scrimAlpha > 0f) {
            val overlayAlpha = if (isDark) maxOf(theme.scrimAlpha, 0.28f) else theme.scrimAlpha
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = overlayAlpha))
            )
        }
    }
}

private fun DrawScope.drawThemeSceneIllustration(
    kind: TelefamThemeSceneKind,
    colors: List<Color>
) {
    val w = size.width
    val h = size.height
    when (kind) {
        TelefamThemeSceneKind.ARCH_SPIRAL -> {
            drawOval(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.2f, h * 0.08f),
                size = Size(w * 0.6f, h * 0.42f)
            )
            drawArc(
                color = Color.Black.copy(alpha = 0.26f),
                startAngle = 140f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.22f),
                size = Size(w * 0.84f, h * 0.72f),
                style = Stroke(width = w * 0.14f)
            )
        }
        TelefamThemeSceneKind.ARCH_ATRIUM -> {
            val beam = Path().apply {
                moveTo(w * 0.15f, h * 0.05f)
                lineTo(w * 0.78f, h * 0.18f)
                lineTo(w * 0.55f, h * 0.56f)
                lineTo(w * 0.08f, h * 0.42f)
                close()
            }
            drawPath(beam, Color(0xFFE0F2FE).copy(alpha = 0.75f))
            drawRect(Color.Black.copy(alpha = 0.22f), topLeft = Offset(w * 0.62f, 0f), size = Size(w * 0.22f, h))
        }
        TelefamThemeSceneKind.ARCH_ROTUNDA -> {
            for (i in 1..6) {
                val frac = i * 0.13f
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = w * frac,
                    center = Offset(w * 0.58f, h * 0.34f),
                    style = Stroke(width = 3f)
                )
            }
        }
        TelefamThemeSceneKind.ARCH_LATTICE, TelefamThemeSceneKind.ARCH_OBSIDIAN_GRID -> {
            val cols = 6
            for (i in -cols..cols) {
                val x = w * (i.toFloat() / cols)
                drawLine(Color.White.copy(alpha = 0.2f), Offset(x, 0f), Offset(x + w * 0.45f, h), strokeWidth = 2.5f)
                drawLine(Color.White.copy(alpha = 0.16f), Offset(x + w * 0.45f, 0f), Offset(x, h), strokeWidth = 2.5f)
            }
        }
        TelefamThemeSceneKind.ARCH_TERRACE, TelefamThemeSceneKind.ARCH_COURTYARD -> {
            for (row in 0..5) {
                val y = h * (0.38f + row * 0.11f)
                val curve = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.35f, y - h * 0.06f, w * 0.65f, y + h * 0.06f, w, y - h * 0.02f)
                    lineTo(w, y + h * 0.08f)
                    lineTo(0f, y + h * 0.08f)
                    close()
                }
                drawPath(curve, Color.White.copy(alpha = 0.12f + row * 0.02f))
            }
        }
        TelefamThemeSceneKind.ARCH_COLONNADE -> {
            val archCount = 4
            val archW = w / archCount
            for (i in 0 until archCount) {
                drawArc(
                    color = Color(0xFF8C5A1E),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(i * archW, h * 0.48f),
                    size = Size(archW * 0.85f, h * 0.36f)
                )
                drawRect(
                    color = Color(0xFF714614),
                    topLeft = Offset(i * archW, h * 0.66f),
                    size = Size(archW * 0.22f, h * 0.34f)
                )
            }
        }
        TelefamThemeSceneKind.CITY_CANYON_SUN, TelefamThemeSceneKind.CITY_NEON_NIGHT, TelefamThemeSceneKind.CITY_TOWERS_DUSK -> {
            val heights = listOf(0.55f, 0.72f, 0.42f, 0.82f, 0.64f)
            val bw = w / heights.size
            heights.forEachIndexed { idx, hf ->
                drawRect(
                    color = Color.Black.copy(alpha = 0.38f),
                    topLeft = Offset(idx * bw + 3f, h * (1f - hf)),
                    size = Size(bw - 6f, h * hf)
                )
            }
            if (kind == TelefamThemeSceneKind.CITY_NEON_NIGHT) {
                drawRect(
                    color = Color(0xFFFF2E55).copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.42f, h * 0.32f),
                    size = Size(w * 0.14f, h * 0.34f)
                )
            }
        }
        TelefamThemeSceneKind.CITY_SNOW_STREET, TelefamThemeSceneKind.CITY_SIGNAL_MIST, TelefamThemeSceneKind.CITY_RAIN_PUDDLE -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.32f))),
                topLeft = Offset(0f, h * 0.5f),
                size = Size(w, h * 0.5f)
            )
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(w * 0.15f, h), Offset(w * 0.45f, h * 0.48f), strokeWidth = 5f)
            drawLine(Color.Black.copy(alpha = 0.22f), Offset(w * 0.85f, h), Offset(w * 0.55f, h * 0.48f), strokeWidth = 5f)
        }
        TelefamThemeSceneKind.CITY_PASTEL_HILL, TelefamThemeSceneKind.CITY_CRIMSON_TOWER -> {
            val spire = Path().apply {
                moveTo(w * 0.34f, h * 0.12f)
                lineTo(w * 0.54f, h * 0.92f)
                lineTo(w * 0.16f, h * 0.92f)
                close()
            }
            drawPath(spire, colors.getOrElse(1) { Color.Red }.copy(alpha = 0.65f))
        }
        TelefamThemeSceneKind.WILD_GOLDEN_LIGHT, TelefamThemeSceneKind.WILD_MEADOW_DAWN, TelefamThemeSceneKind.WILD_BLOSSOM_FIELD -> {
            drawCircle(
                color = Color(0xFFFDE68A).copy(alpha = 0.42f),
                radius = w * 0.32f,
                center = Offset(w * 0.72f, h * 0.22f)
            )
            val hill = Path().apply {
                moveTo(0f, h * 0.72f)
                cubicTo(w * 0.35f, h * 0.56f, w * 0.68f, h * 0.84f, w, h * 0.65f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill, Color.Black.copy(alpha = 0.22f))
        }
        TelefamThemeSceneKind.WILD_EMERALD_RIPPLE, TelefamThemeSceneKind.WILD_LAGOON_CORAL -> {
            for (i in 1..4) {
                drawOval(
                    color = Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(w * (0.45f - i * 0.1f), h * (0.55f - i * 0.04f)),
                    size = Size(w * i * 0.2f, h * i * 0.08f),
                    style = Stroke(width = 2.2f)
                )
            }
        }
        TelefamThemeSceneKind.WILD_PINE_RIDGE, TelefamThemeSceneKind.WILD_CANOPY_LEAF, TelefamThemeSceneKind.WILD_VELVET_WINGS -> {
            for (a in 0..5) {
                val angle = (a * 30f) * (PI / 180.0)
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(w * 0.2f, h),
                    end = Offset((w * 0.2f + cos(angle) * w * 0.8).toFloat(), (h - sin(angle) * h * 0.7).toFloat()),
                    strokeWidth = 3f
                )
            }
        }
        TelefamThemeSceneKind.LAND_DOLOMITE_PEAKS, TelefamThemeSceneKind.LAND_GLACIER_BAY, TelefamThemeSceneKind.LAND_BASALT_GORGE -> {
            val peak1 = Path().apply {
                moveTo(0f, h * 0.72f)
                lineTo(w * 0.42f, h * 0.22f)
                lineTo(w * 0.85f, h * 0.72f)
                close()
            }
            drawPath(peak1, Color.Black.copy(alpha = 0.26f))
            val peak2 = Path().apply {
                moveTo(w * 0.35f, h * 0.78f)
                lineTo(w * 0.76f, h * 0.34f)
                lineTo(w, h * 0.78f)
                close()
            }
            drawPath(peak2, Color.Black.copy(alpha = 0.2f))
        }
        TelefamThemeSceneKind.LAND_AUTUMN_VALLEY, TelefamThemeSceneKind.LAND_COASTAL_CLIFFS, TelefamThemeSceneKind.LAND_TURQUOISE_ISLE, TelefamThemeSceneKind.LAND_MEADOW_SKY -> {
            val river = Path().apply {
                moveTo(w * 0.62f, h * 0.25f)
                cubicTo(w * 0.25f, h * 0.45f, w * 0.85f, h * 0.68f, w * 0.32f, h)
                lineTo(w * 0.52f, h)
                cubicTo(w * 0.96f, h * 0.68f, w * 0.42f, h * 0.45f, w * 0.72f, h * 0.25f)
                close()
            }
            drawPath(river, Color.White.copy(alpha = 0.28f))
        }
        TelefamThemeSceneKind.LAND_REDWOOD_MIST -> {
            val trunks = listOf(0.12f, 0.28f, 0.48f, 0.66f, 0.84f)
            trunks.forEach { tx ->
                drawLine(Color(0xFF1F1209).copy(alpha = 0.75f), Offset(w * tx, h), Offset(w * (0.5f + (tx - 0.5f) * 0.45f), 0f), strokeWidth = w * 0.06f)
            }
        }
        TelefamThemeSceneKind.CLASSIC_CRIMSON, TelefamThemeSceneKind.CLASSIC_OBSIDIAN, TelefamThemeSceneKind.CLASSIC_EMERALD -> {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.55f,
                center = Offset(w * 0.85f, h * 0.15f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = w * 0.45f,
                center = Offset(w * 0.15f, h * 0.85f)
            )
        }
        TelefamThemeSceneKind.PHOTO_DRAWABLE -> Unit
    }
}
