package com.telefam.tele.app.ui.profile

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.telefam.tele.app.R
import com.telefam.tele.app.data.TelefamImageProcessor
import com.telefam.tele.app.data.TelefamProcessedUploadImage
import com.telefam.tele.app.ui.components.TelefamLucideIcons
import com.telefam.tele.app.ui.theme.LocalTelefamColors
import kotlinx.coroutines.launch

@Composable
fun TelefamImageCropperDialog(
    sourceBitmap: Bitmap,
    isAvatar: Boolean,
    onCropped: (TelefamProcessedUploadImage) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTelefamColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var zoom by remember { mutableFloatStateOf(1f) }
    var panFractionX by remember { mutableFloatStateOf(0f) }
    var panFractionY by remember { mutableFloatStateOf(0f) }
    var isProcessing by remember { mutableStateOf(false) }

    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0B0E))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("telefam_cropper_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (!isProcessing) onDismiss() },
                    modifier = Modifier.testTag("cropper_cancel_button")
                ) {
                    Icon(
                        imageVector = TelefamLucideIcons.X,
                        contentDescription = stringResource(R.string.telefam_cancel),
                        tint = Color.White
                    )
                }

                Text(
                    text = stringResource(R.string.telefam_crop_photo),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )

                TextButton(
                    enabled = !isProcessing,
                    onClick = {
                        isProcessing = true
                        scope.launch {
                            val result = TelefamImageProcessor.cropAndCompress(
                                source = sourceBitmap,
                                isAvatar = isAvatar,
                                zoom = zoom,
                                panFractionX = panFractionX,
                                panFractionY = panFractionY
                            )
                            isProcessing = false
                            if (result != null) {
                                onCropped(result)
                            }
                        }
                    },
                    modifier = Modifier.testTag("cropper_apply_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colors.brandCrimson,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = TelefamLucideIcons.Check,
                            contentDescription = stringResource(R.string.telefam_apply_crop),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .aspectRatio(if (isAvatar) 1f else 16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14161C))
                ) {
                    val vpWidthPx = with(density) { maxWidth.toPx() }
                    val vpHeightPx = with(density) { maxHeight.toPx() }
                    val srcW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
                    val srcH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
                    val baseScale = maxOf(vpWidthPx / srcW, vpHeightPx / srcH)
                    val scaledW = srcW * baseScale * zoom
                    val scaledH = srcH * baseScale * zoom
                    val maxOffsetX = ((scaledW - vpWidthPx) / 2f).coerceAtLeast(0f)
                    val maxOffsetY = ((scaledH - vpHeightPx) / 2f).coerceAtLeast(0f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(vpWidthPx, vpHeightPx) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                    val nextScaledW = srcW * baseScale * nextZoom
                                    val nextScaledH = srcH * baseScale * nextZoom
                                    val nextMaxX = ((nextScaledW - vpWidthPx) / 2f).coerceAtLeast(1f)
                                    val nextMaxY = ((nextScaledH - vpHeightPx) / 2f).coerceAtLeast(1f)

                                    val curTx = panFractionX * nextMaxX
                                    val curTy = panFractionY * nextMaxY
                                    panFractionX = ((curTx + pan.x) / nextMaxX).coerceIn(-1f, 1f)
                                    panFractionY = ((curTy + pan.y) / nextMaxY).coerceIn(-1f, 1f)
                                    zoom = nextZoom
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = stringResource(R.string.telefam_crop_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = panFractionX * maxOffsetX
                                    translationY = panFractionY * maxOffsetY
                                }
                        )

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (isAvatar) {
                                val radius = size.minDimension / 2f
                                val mask = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(Offset.Zero, size))
                                    addOval(
                                        Rect(
                                            center = Offset(size.width / 2f, size.height / 2f),
                                            radius = radius
                                        )
                                    )
                                }
                                drawPath(path = mask, color = Color.Black.copy(alpha = 0.56f))
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = radius - 1.dp.toPx(),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            } else {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.9f),
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            Slider(
                value = zoom,
                onValueChange = { zoom = it.coerceIn(1f, 4f) },
                valueRange = 1f..4f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.brandCrimson,
                    activeTrackColor = colors.brandCrimson,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                ),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .testTag("cropper_zoom_slider")
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
