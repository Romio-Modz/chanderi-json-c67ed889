// language: Kotlin, file: ui/components/Glass.kt, target: Jetpack Compose liquid-glass kit
package com.romio.remotecontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.romio.remotecontrol.ui.theme.Cyan
import com.romio.remotecontrol.ui.theme.Rose
import com.romio.remotecontrol.ui.theme.Violet

/** Full-bleed gradient canvas with two liquid light pools. */
@Composable
fun LiquidBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val base = if (dark) {
        listOf(Color(0xFF05060B), Color(0xFF0A0D18), Color(0xFF070A12))
    } else {
        listOf(Color(0xFFF5F7FC), Color(0xFFE8EDF8), Color(0xFFF8F9FE))
    }
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.linearGradient(base))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val violetAlpha = if (dark) 0.30f else 0.18f
            val cyanAlpha = if (dark) 0.20f else 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Violet.copy(alpha = violetAlpha), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.10f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.12f, size.height * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Cyan.copy(alpha = cyanAlpha), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.72f),
                    radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f,
                center = Offset(size.width * 0.92f, size.height * 0.72f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Rose.copy(alpha = cyanAlpha * 0.5f), Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.95f),
                    radius = size.width * 0.5f
                ),
                radius = size.width * 0.5f,
                center = Offset(size.width * 0.10f, size.height * 0.95f)
            )
        }
        content()
    }
}

@Composable
fun isDarkGlass(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.35f

/**
 * Frosted panel: translucent gradient fill, hairline light border, optional
 * pulsing sweep-gradient glow. Press scale gives the panel physical weight.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    padding: Dp = 18.dp,
    glow: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = isDarkGlass()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassPressScale"
    )
    val fill = if (dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.025f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.55f))
        )
    }
    val border = if (dark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.04f),
                Cyan.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White, Color.White.copy(alpha = 0.35f), Violet.copy(alpha = 0.22f))
        )
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier
            .graphicsScale(scale)
            .clip(shape)
            .background(fill)
            .border(width = 1.dp, brush = border, shape = shape)
            .then(clickModifier)
    ) {
        if (glow) {
            val transition = rememberInfiniteTransition(label = "edgeGlow")
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 0.85f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "edgeGlowAlpha"
            )
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 1.2.dp,
                        brush = Brush.sweepGradient(
                            listOf(
                                Violet.copy(alpha = alpha),
                                Cyan.copy(alpha = alpha * 0.7f),
                                Color.Transparent,
                                Violet.copy(alpha = alpha)
                            )
                        ),
                        shape = shape
                    )
            )
        }
        Box(Modifier.padding(padding)) {
            content()
        }
    }
}

/** Tiny helper so the scale modifier stays readable. */
private fun Modifier.graphicsScale(scale: Float): Modifier =
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        label = "buttonScale"
    )
    val alpha = if (enabled) 1f else 0.4f
    Box(
        modifier
            .graphicsScale(scale)
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Violet.copy(alpha = alpha),
                        Color(0xFF6E8BFF).copy(alpha = alpha),
                        Cyan.copy(alpha = alpha)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                ),
                RoundedCornerShape(18.dp)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading,
                onClick = onClick
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            PremiumLoader(modifier = Modifier.size(22.dp), color = Color.White)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val knob by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "toggleKnob"
    )
    val track by animateColorAsState(
        targetValue = if (checked) Violet.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
        label = "toggleTrack"
    )
    Box(
        modifier
            .size(50.dp, 30.dp)
            .clip(CircleShape)
            .background(track)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(3.dp)
    ) {
        Box(
            Modifier
                .offset(x = knob)
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Color.White, Color(0xFFD9DEF3)))
                )
        )
    }
}

@Composable
fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    val dark = isDarkGlass()
    Column(modifier) {
        if (label != null) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.55f)
            ),
            cursorBrush = SolidColor(Violet),
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (dark) Color.White.copy(alpha = 0.055f)
                    else Color.White.copy(alpha = 0.75f)
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent,
                            Violet.copy(alpha = 0.18f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        inner()
                    }
                    if (trailing != null) {
                        Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                }
            }
        )
    }
}

@Composable
fun PremiumLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "premiumLoader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loaderAngle"
    )
    Canvas(modifier.size(44.dp)) {
        drawArc(
            color = color.copy(alpha = 0.12f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
        rotate(angle) {
            drawArc(
                brush = Brush.sweepGradient(listOf(color.copy(alpha = 0f), color)),
                startAngle = 0f,
                sweepAngle = 280f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Violet, Cyan)))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(text: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (ok) Cyan.copy(alpha = 0.14f) else Rose.copy(alpha = 0.14f)
            )
            .border(
                1.dp,
                (if (ok) Cyan else Rose).copy(alpha = 0.35f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (ok) Cyan else Rose)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (ok) Cyan else Rose,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    GlassSurface(modifier = modifier.fillMaxWidth(), padding = 26.dp) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(Modifier.height(16.dp))
                action()
            }
        }
    }
}
