package com.telefam.tele.app.ui.chat

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.ImageLoader
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamBubbleStyle
import com.telefam.tele.app.data.TelefamStickerItemDto
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import kotlin.math.sin

@Composable
fun rememberTelefamAnimatedImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }
}

/**
 * Tappable background-less waving fox greeting sticker inside an animated golden ring.
 */
@Composable
fun TelefamWavingFoxGreetingSticker(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp
) {
    val greetingDesc = stringResource(R.string.telefam_cd_greeting_sticker)
    val transition = rememberInfiniteTransition(label = "fox_greeting_anim")
    val waveAngle by transition.animateFloat(
        initialValue = -14f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fox_paw_wave"
    )
    val bobOffset by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fox_bob"
    )
    val ringPulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fox_ring_pulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = greetingDesc }
            .testTag("chat_greeting_sticker"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f + bobOffset
            val ringRadius = w * 0.42f * ringPulse

            // Golden aura ring (transparent background inside and outside)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFFFD54F),
                        Color(0xFFFF9100),
                        Color(0xFFFFEA78),
                        Color(0xFFFFAB00),
                        Color(0xFFFFD54F)
                    )
                ),
                radius = ringRadius,
                center = Offset(cx, h * 0.52f),
                style = Stroke(width = w * 0.042f)
            )

            // Subtle sparkles around ring
            drawCircle(
                color = Color(0xFFFFE082).copy(alpha = 0.85f),
                radius = w * 0.022f,
                center = Offset(cx - ringRadius * 0.86f, cy - ringRadius * 0.65f)
            )
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = 0.9f),
                radius = w * 0.018f,
                center = Offset(cx + ringRadius * 0.88f, cy - ringRadius * 0.58f)
            )

            // Fluffy tail
            rotate(degrees = waveAngle * 0.3f, pivot = Offset(cx - w * 0.14f, cy + h * 0.18f)) {
                val tailPath = Path().apply {
                    moveTo(cx - w * 0.12f, cy + h * 0.18f)
                    cubicTo(
                        cx - w * 0.34f, cy + h * 0.24f,
                        cx - w * 0.38f, cy - h * 0.02f,
                        cx - w * 0.24f, cy - h * 0.05f
                    )
                    cubicTo(
                        cx - w * 0.16f, cy - h * 0.02f,
                        cx - w * 0.12f, cy + h * 0.10f,
                        cx - w * 0.12f, cy + h * 0.18f
                    )
                    close()
                }
                drawPath(tailPath, Color(0xFFFF6D1F))
                drawCircle(
                    color = Color(0xFFFFF5EB),
                    radius = w * 0.055f,
                    center = Offset(cx - w * 0.26f, cy - h * 0.02f)
                )
            }

            // Fox torso
            drawOval(
                color = Color(0xFFFF7A26),
                topLeft = Offset(cx - w * 0.15f, cy + h * 0.05f),
                size = Size(w * 0.30f, h * 0.27f)
            )
            drawOval(
                color = Color(0xFFFFF3E6),
                topLeft = Offset(cx - w * 0.09f, cy + h * 0.09f),
                size = Size(w * 0.18f, h * 0.20f)
            )

            // Waving paw
            rotate(degrees = waveAngle, pivot = Offset(cx + w * 0.12f, cy + h * 0.08f)) {
                drawRoundRect(
                    color = Color(0xFFFF7A26),
                    topLeft = Offset(cx + w * 0.10f, cy - h * 0.12f),
                    size = Size(w * 0.09f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
                )
                drawCircle(
                    color = Color(0xFF3A2418),
                    radius = w * 0.042f,
                    center = Offset(cx + w * 0.145f, cy - h * 0.12f)
                )
            }

            // Fox head
            val headCenterY = cy - h * 0.07f
            // Left & right ears
            val leftEar = Path().apply {
                moveTo(cx - w * 0.17f, headCenterY - h * 0.04f)
                lineTo(cx - w * 0.21f, headCenterY - h * 0.24f)
                lineTo(cx - w * 0.04f, headCenterY - h * 0.14f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + w * 0.17f, headCenterY - h * 0.04f)
                lineTo(cx + w * 0.21f, headCenterY - h * 0.24f)
                lineTo(cx + w * 0.04f, headCenterY - h * 0.14f)
                close()
            }
            drawPath(leftEar, Color(0xFFFF6D1F))
            drawPath(rightEar, Color(0xFFFF6D1F))

            val innerLeftEar = Path().apply {
                moveTo(cx - w * 0.15f, headCenterY - h * 0.06f)
                lineTo(cx - w * 0.18f, headCenterY - h * 0.19f)
                lineTo(cx - w * 0.07f, headCenterY - h * 0.12f)
                close()
            }
            val innerRightEar = Path().apply {
                moveTo(cx + w * 0.15f, headCenterY - h * 0.06f)
                lineTo(cx + w * 0.18f, headCenterY - h * 0.19f)
                lineTo(cx + w * 0.07f, headCenterY - h * 0.12f)
                close()
            }
            drawPath(innerLeftEar, Color(0xFFFFDFC4))
            drawPath(innerRightEar, Color(0xFFFFDFC4))

            drawOval(
                color = Color(0xFFFF7A26),
                topLeft = Offset(cx - w * 0.20f, headCenterY - h * 0.16f),
                size = Size(w * 0.40f, h * 0.28f)
            )
            // White cheek tufts
            drawOval(
                color = Color(0xFFFFF7EE),
                topLeft = Offset(cx - w * 0.19f, headCenterY - h * 0.02f),
                size = Size(w * 0.19f, h * 0.14f)
            )
            drawOval(
                color = Color(0xFFFFF7EE),
                topLeft = Offset(cx, headCenterY - h * 0.02f),
                size = Size(w * 0.19f, h * 0.14f)
            )

            // Happy eyes
            drawCircle(
                color = Color(0xFF1F1612),
                radius = w * 0.024f,
                center = Offset(cx - w * 0.08f, headCenterY - h * 0.04f)
            )
            drawCircle(
                color = Color(0xFF1F1612),
                radius = w * 0.024f,
                center = Offset(cx + w * 0.08f, headCenterY - h * 0.04f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.008f,
                center = Offset(cx - w * 0.088f, headCenterY - h * 0.048f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.008f,
                center = Offset(cx + w * 0.072f, headCenterY - h * 0.048f)
            )

            // Nose & smile
            drawCircle(
                color = Color(0xFF231814),
                radius = w * 0.022f,
                center = Offset(cx, headCenterY + h * 0.03f)
            )
            drawArc(
                color = Color(0xFF3E2723),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.045f, headCenterY + h * 0.04f),
                size = Size(w * 0.09f, h * 0.04f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Renders animated transparent stickers/GIFs/clips from encrypted offline cache bytes or network URL,
 * with smooth transparent animated artwork fallback when offline or uncached.
 */
@Composable
fun TelefamAnimatedStickerArtwork(
    stickerId: String?,
    mediaUrl: String?,
    category: String,
    title: String,
    emoji: String?,
    cachedBytes: ByteArray?,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp
) {
    if (stickerId == "stk_fox_wave") {
        TelefamWavingFoxGreetingSticker(
            onClick = {},
            modifier = modifier,
            size = size
        )
        return
    }

    val context = LocalContext.current
    val imageLoader = rememberTelefamAnimatedImageLoader()
    val model: Any? = remember(cachedBytes, mediaUrl) {
        when {
            cachedBytes != null && cachedBytes.isNotEmpty() -> cachedBytes
            !mediaUrl.isNullOrBlank() -> mediaUrl
            else -> null
        }
    }

    val painter = if (model != null) {
        rememberAsyncImagePainter(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .build(),
            imageLoader = imageLoader
        )
    } else {
        null
    }

    val isImageLoaded = painter?.state is AsyncImagePainter.State.Success

    val transition = rememberInfiniteTransition(label = "sticker_motion_${stickerId ?: title}")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val tilt by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = title.ifBlank { emoji ?: "Sticker" },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isImageLoaded) {
            // Transparent animated mood artwork (zero opaque card/background)
            val displayEmoji = emoji.orEmpty().ifBlank { "✨" }
            val accentColor = remember(stickerId, category) {
                when (category.uppercase()) {
                    "GIF" -> Color(0xFF00C2FF)
                    "CLIP" -> Color(0xFFFF6B35)
                    "EMOJI" -> Color(0xFFFFC300)
                    else -> Color(0xFFFF2E63)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulse)
                    .rotate(if (category.equals("CLIP", ignoreCase = true)) tilt * 0.5f else tilt),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = this.size.minDimension * 0.36f
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                accentColor.copy(alpha = 0.0f)
                            ),
                            center = center,
                            radius = r * 1.35f
                        ),
                        radius = r * 1.35f,
                        center = center
                    )
                    // Animated orbiting sparkles around transparent artwork
                    val phase = (pulse - 0.94f) / 0.13f * 6.28f
                    for (i in 0 until 3) {
                        val a = phase + i * 2.09f
                        val sx = center.x + kotlin.math.cos(a) * r
                        val sy = center.y + sin(a) * r
                        drawCircle(
                            color = accentColor.copy(alpha = 0.65f),
                            radius = this.size.minDimension * 0.025f,
                            center = Offset(sx, sy)
                        )
                    }
                }
                Text(
                    text = displayEmoji,
                    fontSize = (size.value * 0.44f).sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelefamStickerPickerSheet(
    activeCategory: String,
    searchQuery: String,
    items: List<TelefamStickerItemDto>,
    cachedBytesByStickerId: Map<String, ByteArray>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    bubbleStyle: TelefamBubbleStyle,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRequestPreviewBytes: (TelefamStickerItemDto) -> Unit,
    onSendItem: (TelefamStickerItemDto) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gridState = rememberLazyGridState()
    var previewItem by remember { mutableStateOf<TelefamStickerItemDto?>(null) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 6
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoadingMore) {
        if (shouldLoadMore && hasMore && !isLoadingMore) {
            onLoadMore()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        modifier = Modifier.testTag("sticker_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
            // Search input
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
                color = colors.inputSurface,
                border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.6f))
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
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.telefam_sticker_search_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = colors.homeMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(Color(bubbleStyle.startHex)),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_search_field")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(34.dp)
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

            Spacer(modifier = Modifier.height(10.dp))

            // 4 subtabs: Stickers, GIFs, Clips, Emojis
            val categories = listOf(
                "STICKER" to R.string.telefam_sticker_tab_stickers,
                "GIF" to R.string.telefam_sticker_tab_gifs,
                "CLIP" to R.string.telefam_sticker_tab_clips,
                "EMOJI" to R.string.telefam_sticker_tab_emojis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { (catKey, labelRes) ->
                    val selected = activeCategory.equals(catKey, ignoreCase = true)
                    Surface(
                        onClick = { onSelectCategory(catKey) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) Color(bubbleStyle.startHex) else colors.inputSurface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .testTag("sticker_tab_${catKey.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) Color(bubbleStyle.textHex) else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading && items.isEmpty()) {
                    items(12, key = { "stk_skel_$it" }) {
                        StickerSkeletonTile()
                    }
                } else {
                    items(
                        items = items,
                        key = { it.stickerId }
                    ) { item ->
                        LaunchedEffect(item.stickerId) {
                            if (!cachedBytesByStickerId.containsKey(item.stickerId)) {
                                onRequestPreviewBytes(item)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) {
                                    previewItem = item
                                    onRequestPreviewBytes(item)
                                }
                                .testTag("sticker_item_${item.stickerId}"),
                            contentAlignment = Alignment.Center
                        ) {
                            TelefamAnimatedStickerArtwork(
                                stickerId = item.stickerId,
                                mediaUrl = item.mediaUrl,
                                category = item.category,
                                title = item.title,
                                emoji = item.emoji,
                                cachedBytes = cachedBytesByStickerId[item.stickerId],
                                size = 76.dp
                            )
                        }
                    }

                    if (isLoadingMore) {
                        item(span = { GridItemSpan(4) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color(bubbleStyle.startHex),
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        Dialog(onDismissRequest = { previewItem = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.dividerColor.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sticker_preview_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TelefamAnimatedStickerArtwork(
                        stickerId = item.stickerId,
                        mediaUrl = item.mediaUrl,
                        category = item.category,
                        title = item.title,
                        emoji = item.emoji,
                        cachedBytes = cachedBytesByStickerId[item.stickerId],
                        size = 156.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewItem = null },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("sticker_preview_cancel")
                        ) {
                            Text(
                                text = stringResource(R.string.telefam_cancel),
                                color = colors.textPrimary
                            )
                        }
                        Button(
                            onClick = {
                                val toSend = item
                                previewItem = null
                                onSendItem(toSend)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(bubbleStyle.startHex)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("sticker_preview_send")
                        ) {
                            Icon(
                                imageVector = TelefamLucideIcons.Send,
                                contentDescription = null,
                                tint = Color(bubbleStyle.textHex),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.telefam_send),
                                color = Color(bubbleStyle.textHex),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerSkeletonTile() {
    val colors = LocalTelefamColors.current
    val transition = rememberInfiniteTransition(label = "sticker_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stk_alpha"
    )
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.dividerColor.copy(alpha = alpha * 0.45f))
            .testTag("sticker_skeleton_tile")
    )
}
