package com.telefam.tele.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telefam.tele.app.ui.theme.LocalTelefamColors

@Composable
fun TelefamTopWave(modifier: Modifier = Modifier) {
    val colors = LocalTelefamColors.current
    Canvas(modifier = modifier.fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, h * 0.88f)
            cubicTo(
                w * 0.14f, h * 1.02f,
                w * 0.34f, h * 0.32f,
                w * 0.56f, h * 0.28f
            )
            cubicTo(
                w * 0.74f, h * 0.25f,
                w * 0.88f, h * 0.96f,
                w, h * 0.86f
            )
            lineTo(w, 0f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(colors.waveTopStart, colors.waveTopEnd)
            )
        )
    }
}

@Composable
fun TelefamBottomWave(modifier: Modifier = Modifier) {
    val colors = LocalTelefamColors.current
    Canvas(modifier = modifier.fillMaxWidth()) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.28f)
            cubicTo(
                w * 0.16f, h * 0.02f,
                w * 0.34f, h * 0.14f,
                w * 0.54f, h * 0.42f
            )
            cubicTo(
                w * 0.72f, h * 0.66f,
                w * 0.86f, h * 0.18f,
                w, h * 0.26f
            )
            lineTo(w, h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(colors.waveTopStart, colors.waveTopEnd)
            )
        )
    }
}

@Composable
fun TelefamPaperPlaneLogo(
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = modifier
            .size(74.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = colors.brandCrimson.copy(alpha = 0.45f),
                spotColor = colors.brandCrimson.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        colors.buttonGradientTop,
                        colors.buttonGradientBottom
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(180f, 180f)
                )
            )
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val w = size.width
            val h = size.height
            // Outer paper plane silhouette pointing top-right
            val plane = Path().apply {
                moveTo(w * 0.94f, h * 0.08f)
                lineTo(w * 0.05f, h * 0.44f)
                lineTo(w * 0.36f, h * 0.58f)
                lineTo(w * 0.82f, h * 0.20f)
                lineTo(w * 0.46f, h * 0.66f)
                lineTo(w * 0.74f, h * 0.90f)
                close()
            }
            drawPath(path = plane, color = Color.White)
            // Inner bottom fold triangle
            val fold = Path().apply {
                moveTo(w * 0.36f, h * 0.58f)
                lineTo(w * 0.41f, h * 0.88f)
                lineTo(w * 0.55f, h * 0.72f)
                lineTo(w * 0.46f, h * 0.66f)
                close()
            }
            drawPath(path = fold, color = Color.White.copy(alpha = 0.86f))
        }
    }
}

@Composable
fun TelefamShieldBadge(
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 52.dp)
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shieldPath = Path().apply {
                moveTo(w * 0.50f, h * 0.05f)
                lineTo(w * 0.92f, h * 0.20f)
                cubicTo(
                    w * 0.92f, h * 0.56f,
                    w * 0.78f, h * 0.80f,
                    w * 0.50f, h * 0.95f
                )
                cubicTo(
                    w * 0.22f, h * 0.80f,
                    w * 0.08f, h * 0.56f,
                    w * 0.08f, h * 0.20f
                )
                close()
            }
            // Outer glow
            drawPath(
                path = shieldPath,
                color = colors.emeraldGlow.copy(alpha = 0.35f),
                style = Stroke(width = 10f)
            )
            // Metallic shield body
            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.emeraldBezelLight, colors.emeraldBezelMid, colors.emeraldBezelDark)
                )
            )
            // Bright rim highlight
            drawPath(
                path = shieldPath,
                color = colors.emeraldBezelLight,
                style = Stroke(width = 3.5f, join = StrokeJoin.Round)
            )
            // White checkmark inside shield
            val checkPath = Path().apply {
                moveTo(w * 0.30f, h * 0.50f)
                lineTo(w * 0.45f, h * 0.65f)
                lineTo(w * 0.72f, h * 0.36f)
            }
            drawPath(
                path = checkPath,
                color = Color.White,
                style = Stroke(
                    width = w * 0.11f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun TelefamEmeraldFrameCard(
    shieldContentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalTelefamColors.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        // Outer emerald metallic 3D frame + soft green glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .drawBehind {
                    // Ambient outer green glow matching reference image
                    for (step in 3 downTo 1) {
                        val spread = step * 7.dp.toPx()
                        drawRoundRect(
                            color = colors.emeraldGlow.copy(alpha = 0.11f / step),
                            topLeft = Offset(-spread / 2f, -spread / 2f),
                            size = Size(size.width + spread, size.height + spread),
                            cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx())
                        )
                    }
                }
                .clip(RoundedCornerShape(26.dp))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            colors.emeraldBezelDark,
                            colors.emeraldBezelLight,
                            colors.emeraldBezelMid,
                            colors.emeraldBezelLight,
                            colors.emeraldBezelDark
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.emeraldBezelLight,
                            colors.emeraldBezelDark,
                            colors.emeraldBezelLight
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(9.dp)
        ) {
            // Inner crisp card surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(19.dp),
                        ambientColor = Color.Black.copy(alpha = 0.18f)
                    )
                    .clip(RoundedCornerShape(19.dp))
                    .background(colors.cardBackground)
                    .padding(horizontal = 20.dp, vertical = 26.dp),
                content = content
            )
        }

        // Top-center overlapping shield badge
        TelefamShieldBadge(
            contentDescriptionText = shieldContentDescription,
            modifier = Modifier.offset(y = 0.dp)
        )
    }
}

@Composable
fun TelefamPrimaryButton(
    text: String,
    isLoading: Boolean,
    enabled: Boolean,
    testTag: String,
    sendIconDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val alpha = if (enabled || isLoading) 1f else 0.55f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 6.dp else 0.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = colors.brandCrimson.copy(alpha = 0.45f),
                spotColor = colors.brandCrimson.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(14.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.buttonGradientTop.copy(alpha = alpha),
                        colors.buttonGradientBottom.copy(alpha = alpha)
                    )
                )
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .semantics { contentDescription = sendIconDescription }
                ) {
                    val w = size.width
                    val h = size.height
                    val plane = Path().apply {
                        moveTo(w * 0.96f, h * 0.08f)
                        lineTo(w * 0.04f, h * 0.45f)
                        lineTo(w * 0.37f, h * 0.59f)
                        lineTo(w * 0.82f, h * 0.21f)
                        lineTo(w * 0.47f, h * 0.67f)
                        lineTo(w * 0.74f, h * 0.90f)
                        close()
                    }
                    drawPath(path = plane, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun TelefamGoogleButton(
    text: String,
    isLoading: Boolean,
    googleIconDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTelefamColors.current
    Surface(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(14.dp),
        color = colors.googleButtonSurface,
        border = BorderStroke(1.dp, colors.googleButtonBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            GoogleMultiColorIcon(
                contentDescriptionText = googleIconDescription,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
fun GoogleMultiColorIcon(
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.semantics { contentDescription = contentDescriptionText }
    ) {
        val stroke = size.width * 0.21f
        val pad = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(pad, pad)

        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 35f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -12f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue horizontal crossbar of 'G'
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - pad * 0.45f, size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
