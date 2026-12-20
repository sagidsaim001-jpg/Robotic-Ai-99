package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.PureBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val baseAlpha: Float,
    val tinted: Boolean
)

private data class AuroraMote(
    val x: Float,
    val y: Float,
    val speedY: Float,
    val radius: Float,
    val phase: Float
)

@Composable
fun StarsAndWavesBackground(
    onboardingMode: Boolean,
    animationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val stars = remember {
        val rng = Random(4207)
        List(84) { idx ->
            StarPoint(
                x = rng.nextFloat(),
                y = rng.nextFloat() * if (onboardingMode) 1f else 0.78f,
                radius = 0.85f + rng.nextFloat() * 2.1f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.55f + rng.nextFloat() * 1.75f,
                baseAlpha = 0.25f + rng.nextFloat() * 0.70f,
                tinted = idx % 5 == 0
            )
        }
    }
    val motes = remember {
        val rng = Random(9182)
        List(14) {
            AuroraMote(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speedY = 0.04f + rng.nextFloat() * 0.08f,
                radius = 2.5f + rng.nextFloat() * 4.5f,
                phase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "bg_vip_anim")
    val timeSec by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()) * 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (animationsEnabled) 26000 else 120000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_vip_time"
    )

    val phase = if (animationsEnabled) timeSec else 0.7f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (onboardingMode) {
                    Brush.verticalGradient(
                        listOf(PureBlack, Color(0xFF050412), Color(0xFF08051A), PureBlack)
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(Color(0xFF07071E), Color(0xFF100C31), Color(0xFF171044), Color(0xFF110A33))
                    )
                }
            )
    ) {
        val w = size.width
        val h = size.height

        if (!onboardingMode) {
            // Drifting multi-layer aurora light mesh
            val orb1 = Offset(
                w * (0.22f + 0.08f * sin(phase * 0.5f)),
                h * (0.14f + 0.04f * cos(phase * 0.4f))
            )
            val orb2 = Offset(
                w * (0.82f - 0.09f * cos(phase * 0.45f)),
                h * (0.26f + 0.06f * sin(phase * 0.6f))
            )
            val orb3 = Offset(
                w * (0.50f + 0.06f * sin(phase * 0.35f)),
                h * (0.40f + 0.04f * cos(phase * 0.5f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentStart.copy(alpha = 0.17f), Color.Transparent),
                    center = orb1,
                    radius = w * 0.66f
                ),
                radius = w * 0.66f,
                center = orb1
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentEnd.copy(alpha = 0.16f), Color.Transparent),
                    center = orb2,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = orb2
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentMid.copy(alpha = 0.22f), Color.Transparent),
                    center = orb3,
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = orb3
            )
        } else {
            val spotlight = Offset(w * 0.5f, h * (0.46f + 0.03f * sin(phase * 0.5f)))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accentMid.copy(alpha = 0.22f), palette.accentStart.copy(alpha = 0.06f), Color.Transparent),
                    center = spotlight,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = spotlight
            )
        }

        // Twinkling starfield with subtle tinted stars & soft glow on brightest ones
        stars.forEach { s ->
            val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * s.speed + s.phase))
            val alpha = (s.baseAlpha * twinkle).coerceIn(0.08f, 1f)
            val color = if (s.tinted) palette.accentStart else Color.White
            val center = Offset(s.x * w, s.y * h)
            val r = s.radius * density * 0.8f
            if (s.radius > 2.2f) {
                drawCircle(
                    color = color.copy(alpha = alpha * 0.22f),
                    radius = r * 2.6f,
                    center = center
                )
            }
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = r,
                center = center
            )
        }

        // Gentle upward drifting glowing bokeh motes
        if (!onboardingMode) {
            motes.forEachIndexed { idx, m ->
                val yFrac = (1f - ((m.y + phase * m.speedY * 0.14f) % 1f)).coerceIn(0f, 1f)
                val xOff = sin(phase * 0.6f + m.phase) * w * 0.03f
                val alpha = sin(yFrac * PI.toFloat()).coerceAtLeast(0f) * 0.22f
                val c = when (idx % 3) {
                    0 -> palette.accentStart
                    1 -> palette.accentMid
                    else -> palette.accentEnd
                }
                drawCircle(
                    color = c.copy(alpha = alpha),
                    radius = m.radius * density,
                    center = Offset((m.x * w + xOff).coerceIn(0f, w), yFrac * h * 0.85f)
                )
            }
        }

        // Four silky purple liquid waves with luminous crest highlights
        if (!onboardingMode) {
            val waveSpecs = listOf(
                Triple(0.69f, 0.048f, palette.waveColorA),
                Triple(0.745f, 0.040f, palette.waveColorB),
                Triple(0.805f, 0.035f, palette.waveColorC),
                Triple(0.865f, 0.030f, palette.waveColorD)
            )
            waveSpecs.forEachIndexed { idx, (baseYFrac, ampFrac, color) ->
                val p = phase * (0.48f + idx * 0.19f) + idx * 1.45f
                val baseY = h * baseYFrac
                val amp = h * ampFrac
                val crestPath = Path().apply {
                    moveTo(0f, baseY + sin(p) * amp)
                    cubicTo(
                        w * 0.26f, baseY - cos(p * 0.85f) * amp * 1.28f,
                        w * 0.54f, baseY + sin(p + 1.9f) * amp * 1.15f,
                        w * 0.80f, baseY - sin(p * 0.72f + 1.0f) * amp * 0.95f
                    )
                    cubicTo(
                        w * 0.90f, baseY + cos(p) * amp * 0.72f,
                        w * 0.96f, baseY - sin(p + 2.2f) * amp * 0.58f,
                        w, baseY + cos(p * 1.1f) * amp
                    )
                }
                val fillPath = Path().apply {
                    addPath(crestPath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = (color.alpha * 1.35f).coerceAtMost(0.52f)), Color(0x66090822)),
                        startY = baseY - amp,
                        endY = h
                    )
                )
                drawPath(
                    path = crestPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.04f),
                            palette.accentStart.copy(alpha = 0.20f + idx * 0.04f),
                            Color.White.copy(alpha = 0.18f),
                            palette.accentEnd.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    ),
                    style = Stroke(width = (1.3f + idx * 0.2f) * density)
                )
            }
        }
    }
}

fun Modifier.tvFocusRing(
    cornerRadius: Dp = 20.dp,
    ringColor: Color = Color(0xFF22D3EE)
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { focused = it.isFocused }
        .then(
            if (focused) {
                Modifier.border(
                    width = 2.dp,
                    color = ringColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
            } else {
                Modifier
            }
        )
}

/**
 * Multi-layer Liquid Glass Card with vertical sheen, diagonal specular rim border,
 * and delicate top inner reflection highlight.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    fillColor: Color = Color(0x1DFFFFFF),
    borderColor: Color = Color(0x36FFFFFF),
    glowColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalSajiPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseFillTop = fillColor.copy(alpha = (fillColor.alpha * 1.25f).coerceAtMost(0.28f))
    val baseFillMid = fillColor.copy(alpha = (fillColor.alpha * 0.65f).coerceAtLeast(0.05f))
    val baseFillBottom = fillColor.copy(alpha = (fillColor.alpha * 0.92f).coerceAtMost(0.24f))

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            borderColor.copy(alpha = 0.24f),
            palette.accentStart.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.08f)
        )
    )

    Box(
        modifier = modifier
            .then(
                if (glowColor != null) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = glowColor.copy(alpha = 0.16f),
                            topLeft = Offset(-3.dp.toPx(), 2.dp.toPx()),
                            size = Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()),
                            cornerRadius = CornerRadius(cornerRadius.toPx() + 4.dp.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(baseFillTop, baseFillMid, baseFillBottom)
                )
            )
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .drawWithContent {
                drawContent()
                // Crisp specular top glass edge highlight
                val inset = cornerRadius.toPx() * 0.55f
                if (size.width > inset * 2.2f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.32f),
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            startX = inset,
                            endX = size.width - inset
                        ),
                        start = Offset(inset, 1.dp.toPx()),
                        end = Offset(size.width - inset, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    isSelected: Boolean = true,
    cornerRadius: Dp = 20.dp,
    testTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalSajiPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val inf = rememberInfiniteTransition(label = "btn_sheen")
    val sheenX by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_x"
    )

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .heightIn(min = 52.dp)
            .drawBehind {
                if (enabled && isSelected) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.accentStart.copy(alpha = 0.30f),
                                palette.accentMid.copy(alpha = 0.34f),
                                palette.accentEnd.copy(alpha = 0.30f)
                            )
                        ),
                        topLeft = Offset(-2.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width + 4.dp.toPx(), size.height + 2.dp.toPx()),
                        cornerRadius = CornerRadius(cornerRadius.toPx() + 4.dp.toPx())
                    )
                }
            }
            .tvFocusRing(cornerRadius = cornerRadius, ringColor = palette.accentStart)
            .clip(shape)
            .then(
                if (enabled && isSelected) {
                    Modifier
                        .background(palette.horizontalAccentBrush())
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.14f))
                            ),
                            shape = shape
                        )
                } else {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x20FFFFFF), Color(0x0EFFFFFF))
                            )
                        )
                        .border(1.dp, Color(0x2BFFFFFF), shape)
                }
            )
            .drawWithContent {
                drawContent()
                if (enabled && isSelected) {
                    // Subtle top glass sheen band
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.48f
                        )
                    )
                    // Travelling VIP specular light sweep
                    val bandStart = size.width * sheenX
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            start = Offset(bandStart - size.width * 0.22f, 0f),
                            end = Offset(bandStart + size.width * 0.22f, size.height)
                        )
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled && !isLoading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = Color.White
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leadingContent?.invoke()
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.5f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OutlineActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentBorder: Boolean = false,
    cornerRadius: Dp = 20.dp,
    testTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalSajiPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.945f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "outline_btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .heightIn(min = 52.dp)
            .tvFocusRing(cornerRadius = cornerRadius, ringColor = palette.accentStart)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (accentBorder) {
                        listOf(palette.accentMid.copy(alpha = 0.24f), palette.accentMid.copy(alpha = 0.10f))
                    } else {
                        listOf(Color(0x20FFFFFF), Color(0x0DFFFFFF))
                    }
                )
            )
            .border(
                width = if (accentBorder) 1.4.dp else 1.dp,
                brush = if (accentBorder) {
                    Brush.linearGradient(
                        listOf(palette.accentStart.copy(alpha = 0.9f), palette.accentEnd.copy(alpha = 0.65f))
                    )
                } else {
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f))
                    )
                },
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled && !isLoading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = palette.accentStart
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leadingContent?.invoke()
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.5f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusDotChip(
    label: String,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val palette = LocalSajiPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "chip_scale"
    )
    val inf = rememberInfiniteTransition(label = "chip_led")
    val haloAlpha by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "led_halo"
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .heightIn(min = 48.dp)
            .tvFocusRing(cornerRadius = 24.dp, ringColor = palette.accentStart)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color(0x0EFFFFFF)))
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.30f), dotColor.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(12.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = haloAlpha * 0.45f))
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Glowing rounded icon badge used across VIP Settings, Profile, and API cards.
 */
@Composable
fun GlassIconBadge(
    accent: Color,
    size: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.14f))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.65f), Color.White.copy(alpha = 0.12f))
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

enum class MainTab(val label: String, val testTag: String) {
    HOME("Home", "tab_home"),
    SETTINGS("Settings", "tab_settings"),
    PROFILE("Profile", "tab_profile")
}

/**
 * Floating Liquid-Glass VIP Navigation Dock with glowing active aura pill,
 * Canvas-drawn icons, and spring-animated gradient underline.
 */
@Composable
fun SajiBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val dockShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.accentStart.copy(alpha = 0.16f),
                                palette.accentMid.copy(alpha = 0.20f),
                                palette.accentEnd.copy(alpha = 0.16f)
                            )
                        ),
                        topLeft = Offset(0f, 6.dp.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(32.dp.toPx())
                    )
                }
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xE01A1644), Color(0xEA0E0D2A))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.36f),
                            palette.accentStart.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.10f)
                        )
                    ),
                    shape = dockShape
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .padding(horizontal = 10.dp)
            ) {
                val itemWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex + (itemWidth - 54.dp) / 2,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                    label = "nav_underline"
                )
                val pillOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex + 6.dp,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                    label = "nav_pill"
                )

                // Soft glowing active pill behind selected tab
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = pillOffset)
                        .width(itemWidth - 12.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.accentMid.copy(alpha = 0.28f),
                                    palette.accentStart.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = palette.accentStart.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(22.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) TextPrimary else Color(0x8CFFFFFF),
                            animationSpec = tween(durationMillis = 200),
                            label = "nav_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 0.96f,
                            animationSpec = spring(dampingRatio = 0.6f),
                            label = "nav_icon_scale"
                        )
                        val interactionSource = remember { MutableInteractionSource() }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag(tab.testTag)
                                .tvFocusRing(cornerRadius = 20.dp, ringColor = palette.accentStart)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(color = Color.White.copy(alpha = 0.4f)),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) }
                                )
                                .semantics { contentDescription = "${tab.label} tab" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            NavCanvasIcon(
                                tab = tab,
                                color = tint,
                                isSelected = isSelected,
                                modifier = Modifier
                                    .size(23.dp)
                                    .scale(iconScale)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tint
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Sliding glowing gradient underline
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = indicatorOffset, y = (-4).dp)
                        .width(54.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.horizontalAccentBrush())
                )
            }
        }
    }
}

@Composable
private fun NavCanvasIcon(
    tab: MainTab,
    color: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.092f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            MainTab.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.14f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.48f)
                }
                val body = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.24f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                if (isSelected) {
                    drawPath(
                        path = Path().apply {
                            moveTo(w * 0.24f, h * 0.44f)
                            lineTo(w * 0.50f, h * 0.20f)
                            lineTo(w * 0.76f, h * 0.44f)
                            lineTo(w * 0.76f, h * 0.84f)
                            lineTo(w * 0.24f, h * 0.84f)
                            close()
                        },
                        color = color.copy(alpha = 0.26f)
                    )
                }
                drawPath(roof, color = color, style = stroke)
                drawPath(body, color = color, style = stroke)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.42f, h * 0.58f),
                    size = Size(w * 0.16f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                    style = stroke
                )
            }

            MainTab.SETTINGS -> {
                val ys = listOf(h * 0.26f, h * 0.50f, h * 0.74f)
                val knobs = listOf(w * 0.36f, w * 0.66f, w * 0.44f)
                ys.forEachIndexed { i, y ->
                    drawLine(
                        color = color,
                        start = Offset(w * 0.14f, y),
                        end = Offset(w * 0.86f, y),
                        strokeWidth = w * 0.088f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFF141136),
                        radius = w * 0.12f,
                        center = Offset(knobs[i], y)
                    )
                    drawCircle(
                        color = color,
                        radius = w * 0.12f,
                        center = Offset(knobs[i], y),
                        style = Stroke(width = w * 0.088f)
                    )
                }
            }

            MainTab.PROFILE -> {
                if (isSelected) {
                    drawCircle(
                        color = color.copy(alpha = 0.26f),
                        radius = w * 0.18f,
                        center = Offset(w * 0.50f, h * 0.32f)
                    )
                }
                drawCircle(
                    color = color,
                    radius = w * 0.18f,
                    center = Offset(w * 0.50f, h * 0.32f),
                    style = stroke
                )
                drawPath(
                    path = Path().apply {
                        moveTo(w * 0.18f, h * 0.84f)
                        cubicTo(
                            w * 0.18f, h * 0.58f,
                            w * 0.82f, h * 0.58f,
                            w * 0.82f, h * 0.84f
                        )
                    },
                    color = color,
                    style = stroke
                )
            }
        }
    }
}
