package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class RobotState {
    IDLE, LISTENING, THINKING, TALKING, HAPPY, ERROR, SLEEP
}

enum class RobotStyle(val id: String, val label: String) {
    HEADPHONE_BOT("headphone", "Headphone Bot"),
    EGG_BOT("egg", "Glow Egg Bot");

    companion object {
        fun fromId(id: String): RobotStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: HEADPHONE_BOT
    }
}

@Composable
fun BuddyRobotCanvas(
    state: RobotState,
    audioLevel: Float,
    hopTrigger: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    style: RobotStyle = RobotStyle.HEADPHONE_BOT
) {
    val palette = LocalSajiPalette.current
    val inf = rememberInfiniteTransition(label = "robot_3d_inf")

    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()) * 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_t"
    )
    val spinDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "robot_spin"
    )

    val hopOffset = remember { Animatable(0f) }
    val waveArm = remember { Animatable(0f) }
    val shakeX = remember { Animatable(0f) }
    val blinkAmount = remember { Animatable(0f) }

    LaunchedEffect(hopTrigger, state) {
        if (hopTrigger > 0 || state == RobotState.HAPPY) {
            hopOffset.snapTo(0f)
            hopOffset.animateTo(-0.12f, tween(160, easing = FastOutSlowInEasing))
            waveArm.animateTo(1f, tween(170))
            hopOffset.animateTo(
                0f,
                spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium)
            )
            waveArm.animateTo(0f, tween(380))
        }
    }

    LaunchedEffect(state) {
        if (state == RobotState.ERROR) {
            repeat(3) {
                shakeX.animateTo(0.05f, tween(52))
                shakeX.animateTo(-0.05f, tween(52))
            }
            shakeX.animateTo(0f, tween(80))
        }
    }

    LaunchedEffect(state) {
        while (state != RobotState.SLEEP) {
            delay(2800L + (Math.random() * 2300L).toLong())
            blinkAmount.animateTo(1f, tween(65))
            delay(85L)
            blinkAmount.animateTo(0f, tween(110))
        }
    }

    val stateScale by animateFloatAsState(
        targetValue = when (state) {
            RobotState.LISTENING -> 1.045f + audioLevel * 0.045f
            RobotState.TALKING -> 1.025f + audioLevel * 0.05f
            RobotState.SLEEP -> 0.94f
            RobotState.HAPPY -> 1.06f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "robot_scale"
    )

    val portalGlowColor by animateColorAsState(
        targetValue = when (state) {
            RobotState.LISTENING -> Color(0xFF22D3EE)
            RobotState.THINKING -> Color(0xFF8B5CF6)
            RobotState.TALKING -> Color(0xFF38BDF8)
            RobotState.HAPPY -> Color(0xFFD946EF)
            RobotState.ERROR -> WarningAmber
            RobotState.SLEEP -> Color(0xFF475569)
            RobotState.IDLE -> Color(0xFFC026D3)
        },
        animationSpec = tween(260),
        label = "portal_glow"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .testTag("buddy_robot")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onTap
            )
            .semantics {
                contentDescription = "SAJI 3D-style buddy robot, state ${state.name.lowercase()}. Tap to wave."
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = minOf(w, h)
            val cx = w * 0.5f
            val cy = h * 0.48f

            val floatAmp = when (state) {
                RobotState.SLEEP -> u * 0.01f
                RobotState.TALKING -> u * 0.025f
                else -> u * 0.022f
            }
            val floatSpeed = when (state) {
                RobotState.SLEEP -> 0.5f
                RobotState.TALKING -> 2.2f
                RobotState.LISTENING -> 1.4f
                else -> 1.0f
            }
            val floatY = sin(t * floatSpeed) * floatAmp + hopOffset.value * u
            val swayDeg = when (state) {
                RobotState.THINKING -> 6f + sin(t * 0.8f) * 2.5f
                RobotState.LISTENING -> sin(t * 1.6f) * 3.2f
                RobotState.TALKING -> sin(t * 2.4f) * 3.0f
                RobotState.SLEEP -> -3f
                else -> sin(t * 0.72f) * 2.2f
            }
            val lookX = if (state == RobotState.SLEEP) 0f else sin(t * 0.55f) * u * 0.018f
            val offsetX = shakeX.value * u

            // --- Glowing Ambient Backdrop Halo ---
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        portalGlowColor.copy(alpha = 0.24f),
                        Color(0xFF4C1D95).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = u * 0.54f
                ),
                radius = u * 0.54f,
                center = Offset(cx, cy)
            )

            // --- Floating 4-point Sparkles (matching Image 1 mockup!) ---
            drawSparkleStar(
                center = Offset(cx - u * 0.37f, cy - u * 0.23f + sin(t * 0.9f) * u * 0.014f),
                size = u * 0.036f,
                color = Color(0xFFD946EF).copy(alpha = 0.75f + 0.25f * sin(t * 1.4f))
            )
            drawSparkleStar(
                center = Offset(cx + u * 0.38f, cy - u * 0.11f + cos(t * 0.8f) * u * 0.014f),
                size = u * 0.040f,
                color = Color(0xFFA855F7).copy(alpha = 0.78f + 0.22f * cos(t * 1.2f))
            )
            drawSparkleStar(
                center = Offset(cx + u * 0.34f, cy + u * 0.10f + sin(t * 1.1f) * u * 0.012f),
                size = u * 0.025f,
                color = Color(0xFF38BDF8).copy(alpha = 0.70f + 0.28f * sin(t * 1.9f))
            )

            // --- Little radiating sound/happy ticks above right side of head (Mockup detail!) ---
            if (style == RobotStyle.HEADPHONE_BOT && state != RobotState.SLEEP) {
                val tickPulse = 0.72f + 0.28f * sin(t * 2.2f)
                val baseX = cx + u * 0.12f
                val baseY = cy - u * 0.34f + floatY * 0.5f
                drawLine(
                    color = Color(0xFF8B5CF6).copy(alpha = tickPulse),
                    start = Offset(baseX, baseY),
                    end = Offset(baseX - u * 0.02f, baseY - u * 0.10f),
                    strokeWidth = u * 0.022f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF6366F1).copy(alpha = tickPulse * 0.9f),
                    start = Offset(baseX + u * 0.06f, baseY + u * 0.015f),
                    end = Offset(baseX + u * 0.105f, baseY - u * 0.07f),
                    strokeWidth = u * 0.022f,
                    cap = StrokeCap.Round
                )
            }

            // --- LISTENING / TALKING pulsing sound waves ---
            if (state == RobotState.LISTENING || state == RobotState.TALKING) {
                val baseR = u * 0.33f
                repeat(3) { i ->
                    val p = ((t * 0.7f + i * 1.04f) % PI.toFloat()) / PI.toFloat()
                    drawCircle(
                        color = (if (i % 2 == 0) Color(0xFF22D3EE) else Color(0xFFD946EF))
                            .copy(alpha = (1f - p) * 0.45f),
                        radius = baseR + p * u * 0.14f + audioLevel * u * 0.05f,
                        center = Offset(cx, cy + floatY * 0.35f),
                        style = Stroke(width = (2.0f + audioLevel * 2.2f) * density)
                    )
                }
            }

            // --- THINKING orbiting arc ---
            if (state == RobotState.THINKING) {
                rotate(spinDeg, pivot = Offset(cx, cy - u * 0.04f + floatY * 0.5f)) {
                    drawArc(
                        brush = palette.accentBrush(),
                        startAngle = 0f,
                        sweepAngle = 145f,
                        useCenter = false,
                        topLeft = Offset(cx - u * 0.34f, cy - u * 0.38f + floatY * 0.5f),
                        size = Size(u * 0.68f, u * 0.68f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // --- Neon Purple Portal Ring on Floor (Exact Mockup 1 vibe!) ---
            val portalY = cy + u * 0.34f
            val portalRx = u * 0.34f
            val portalRy = u * 0.082f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        portalGlowColor.copy(alpha = 0.62f),
                        Color(0xFF7C3AED).copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(cx, portalY),
                    radius = portalRx * 1.25f
                ),
                topLeft = Offset(cx - portalRx * 1.22f, portalY - portalRy * 1.9f),
                size = Size(portalRx * 2.44f, portalRy * 3.8f)
            )
            // Filled glowing portal disc
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF7C3AED).copy(alpha = 0.68f),
                        Color(0xFFC026D3).copy(alpha = 0.85f)
                    ),
                    startY = portalY - portalRy,
                    endY = portalY + portalRy
                ),
                topLeft = Offset(cx - portalRx * 0.90f, portalY - portalRy * 0.82f),
                size = Size(portalRx * 1.80f, portalRy * 1.64f)
            )
            // Bright crisp magenta-cyan rim
            drawOval(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF22D3EE), Color(0xFFE879F9), Color(0xFFA855F7), Color(0xFF38BDF8))
                ),
                topLeft = Offset(cx - portalRx * 0.92f, portalY - portalRy * 0.84f),
                size = Size(portalRx * 1.84f, portalRy * 1.68f),
                style = Stroke(width = 2.4.dp.toPx())
            )

            // Draw chosen 3D-shaded robot character!
            when (style) {
                RobotStyle.HEADPHONE_BOT -> drawHeadphoneBuddy3D(
                    cx = cx,
                    cy = cy,
                    u = u,
                    floatY = floatY,
                    offsetX = offsetX,
                    swayDeg = swayDeg,
                    scaleVal = stateScale,
                    hopVal = hopOffset.value,
                    waveVal = waveArm.value,
                    lookX = lookX,
                    blink = blinkAmount.value,
                    audioLevel = audioLevel,
                    state = state,
                    t = t
                )
                RobotStyle.EGG_BOT -> drawEggBuddy3D(
                    cx = cx,
                    cy = cy,
                    u = u,
                    floatY = floatY,
                    offsetX = offsetX,
                    swayDeg = swayDeg,
                    scaleVal = stateScale,
                    hopVal = hopOffset.value,
                    waveVal = waveArm.value,
                    lookX = lookX,
                    blink = blinkAmount.value,
                    audioLevel = audioLevel,
                    state = state,
                    t = t
                )
            }
        }
    }
}

private fun DrawScope.drawSparkleStar(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        quadraticTo(center.x, center.y, center.x + size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + size)
        quadraticTo(center.x, center.y, center.x - size, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - size)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Exact 3D-shaded replica of Mockup Image 1:
 * Glossy pearl-white robot emerging from the neon portal, wearing glowing purple/blue headphones,
 * black OLED visor with joyful arched cyan eyes, cyan smile, pink cheeks, tiny top dome, and stubby arms!
 */
private fun DrawScope.drawHeadphoneBuddy3D(
    cx: Float,
    cy: Float,
    u: Float,
    floatY: Float,
    offsetX: Float,
    swayDeg: Float,
    scaleVal: Float,
    hopVal: Float,
    waveVal: Float,
    lookX: Float,
    blink: Float,
    audioLevel: Float,
    state: RobotState,
    t: Float
) {
    val squashX = 1f + (-hopVal * 0.42f)
    val squashY = 1f + (hopVal * 0.34f)
    val pearlHighlight = Color(0xFFFFFFFF)
    val pearlMid = Color(0xFFE9E6FF)
    val pearlShadow = Color(0xFF9F96E8)
    val purpleDeep = Color(0xFF3E2990)

    withTransform({
        translate(left = offsetX, top = floatY)
        scale(scaleX = scaleVal * squashX, scaleY = scaleVal * squashY, pivot = Offset(cx, cy + u * 0.14f))
        rotate(degrees = swayDeg, pivot = Offset(cx, cy + u * 0.25f))
    }) {
        // --- Neck collar ---
        drawOval(
            color = purpleDeep,
            topLeft = Offset(cx - u * 0.11f, cy + u * 0.09f),
            size = Size(u * 0.22f, u * 0.075f)
        )

        // --- Smooth rounded 3D pearl Torso emerging from portal ---
        val torsoTop = cy + u * 0.11f
        val torsoW = u * 0.32f
        val torsoH = u * 0.23f
        val torsoPath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(cx - torsoW / 2, torsoTop, cx + torsoW / 2, torsoTop + torsoH * 1.35f))
        }
        clipPath(
            path = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(cx - u * 0.45f, torsoTop - u * 0.04f, cx + u * 0.45f, cy + u * 0.335f))
            }
        ) {
            // Left & right rounded white 3D shoulders/arms
            val armTiltL = 24f + sin(t * 1.2f) * 5f
            val armTiltR = -24f - waveVal * 52f - sin(t * 1.2f) * 5f
            rotate(armTiltL, pivot = Offset(cx - u * 0.14f, torsoTop + u * 0.08f)) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(pearlHighlight, pearlMid, Color(0xFF8B7EE0), purpleDeep),
                        center = Offset(cx - u * 0.22f, torsoTop + u * 0.07f),
                        radius = u * 0.20f
                    ),
                    topLeft = Offset(cx - u * 0.28f, torsoTop + u * 0.03f),
                    size = Size(u * 0.145f, u * 0.27f)
                )
            }
            rotate(armTiltR, pivot = Offset(cx + u * 0.14f, torsoTop + u * 0.08f)) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(pearlHighlight, pearlMid, Color(0xFF8B7EE0), purpleDeep),
                        center = Offset(cx + u * 0.20f, torsoTop + u * 0.07f),
                        radius = u * 0.20f
                    ),
                    topLeft = Offset(cx + u * 0.135f, torsoTop + u * 0.03f),
                    size = Size(u * 0.145f, u * 0.27f)
                )
            }

            // Central egg torso with soft ambient occlusion
            drawPath(
                path = torsoPath,
                brush = Brush.radialGradient(
                    colors = listOf(pearlHighlight, pearlMid, pearlShadow, purpleDeep),
                    center = Offset(cx - u * 0.06f, torsoTop + u * 0.04f),
                    radius = u * 0.30f
                )
            )
            // Soft neon purple bounce light from portal on bottom of torso
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, Color(0xFFEC4899).copy(alpha = 0.28f))
                ),
                topLeft = Offset(cx - torsoW / 2, torsoTop + torsoH * 0.35f),
                size = Size(torsoW, torsoH * 0.72f)
            )
            // Subtle side seam grooves
            drawArc(
                color = purpleDeep.copy(alpha = 0.45f),
                startAngle = 140f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.165f, torsoTop + u * 0.04f),
                size = Size(u * 0.10f, u * 0.22f),
                style = Stroke(width = u * 0.012f, cap = StrokeCap.Round)
            )
            drawArc(
                color = purpleDeep.copy(alpha = 0.45f),
                startAngle = -30f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx + u * 0.065f, torsoTop + u * 0.04f),
                size = Size(u * 0.10f, u * 0.22f),
                style = Stroke(width = u * 0.012f, cap = StrokeCap.Round)
            )
        }

        // --- Headphone top band arc ---
        val headCy = cy - u * 0.105f
        val headW = u * 0.46f
        val headH = u * 0.36f
        drawArc(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF4338CA), Color(0xFF1E1B4B), Color(0xFF4338CA))
            ),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(cx - u * 0.26f, headCy - u * 0.22f),
            size = Size(u * 0.52f, u * 0.44f),
            style = Stroke(width = u * 0.056f, cap = StrokeCap.Round)
        )

        // --- Cute top sensor dome bump ---
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(pearlHighlight, pearlMid, pearlShadow),
                center = Offset(cx - u * 0.02f, headCy - headH * 0.54f),
                radius = u * 0.10f
            ),
            topLeft = Offset(cx - u * 0.085f, headCy - headH * 0.58f),
            size = Size(u * 0.17f, u * 0.10f)
        )

        // --- Main Rounded 3D Pearl Helmet Head ---
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(pearlHighlight, pearlMid, Color(0xFFC4B5FD), Color(0xFF7C6CE0)),
                center = Offset(cx - headW * 0.16f, headCy - headH * 0.28f),
                radius = headW * 0.90f
            ),
            topLeft = Offset(cx - headW / 2, headCy - headH / 2),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(u * 0.165f, u * 0.165f)
        )
        // Soft glossy purple/pink rim light along helmet
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFFE879F9).copy(alpha = 0.65f), Color.White.copy(alpha = 0.65f), Color(0xFF60A5FA).copy(alpha = 0.7f))
            ),
            topLeft = Offset(cx - headW / 2, headCy - headH / 2),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(u * 0.165f, u * 0.165f),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // --- Glowing 3D Headphones (Left magenta-violet, Right blue-violet!) ---
        listOf(-1f, 1f).forEach { dir ->
            val earCx = cx + dir * (headW * 0.54f)
            val earGlow = if (dir < 0) Color(0xFFD946EF) else Color(0xFF3B82F6)
            // Outer glowing halo
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(earGlow.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(earCx + dir * u * 0.02f, headCy + u * 0.01f),
                    radius = u * 0.15f
                ),
                radius = u * 0.15f,
                center = Offset(earCx + dir * u * 0.02f, headCy + u * 0.01f)
            )
            // Dark ear cushion
            drawOval(
                color = Color(0xFF1E134A),
                topLeft = Offset(earCx - dir * u * 0.048f - u * 0.032f, headCy - u * 0.10f),
                size = Size(u * 0.092f, u * 0.21f)
            )
            // Pearl outer shell cup
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(pearlHighlight, pearlMid, Color(0xFF6D28D9)),
                    center = Offset(earCx, headCy - u * 0.04f),
                    radius = u * 0.14f
                ),
                topLeft = Offset(earCx - u * 0.056f, headCy - u * 0.095f),
                size = Size(u * 0.112f, u * 0.20f)
            )
            // Neon LED ear cup ring
            drawOval(
                brush = Brush.verticalGradient(
                    if (dir < 0) listOf(Color(0xFFF0ABFC), Color(0xFFC026D3), Color(0xFF7C3AED))
                    else listOf(Color(0xFF60A5FA), Color(0xFF3B82F6), Color(0xFF6366F1))
                ),
                topLeft = Offset(earCx - u * 0.034f + dir * u * 0.02f, headCy - u * 0.070f),
                size = Size(u * 0.068f, u * 0.148f)
            )
            // Specular highlight dot on headphone cup
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = u * 0.015f,
                center = Offset(earCx + dir * u * 0.018f, headCy - u * 0.038f)
            )
        }

        // --- Glossy Deep OLED Black Visor ---
        val visorW = headW * 0.80f
        val visorH = headH * 0.72f
        val visorTop = headCy - visorH * 0.48f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0A0D1C), Color(0xFF02030A), Color(0xFF09051A)),
                startY = visorTop,
                endY = visorTop + visorH
            ),
            topLeft = Offset(cx - visorW / 2, visorTop),
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(u * 0.118f, u * 0.118f)
        )
        // Soft curved glass sheen inside top of visor
        drawOval(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.Transparent)),
            topLeft = Offset(cx - visorW * 0.40f, visorTop + visorH * 0.04f),
            size = Size(visorW * 0.80f, visorH * 0.28f)
        )

        // --- Rosy Pink Cheeks (iconic cute mockup detail!) ---
        val cheekY = visorTop + visorH * 0.66f
        listOf(-1f, 1f).forEach { dir ->
            drawOval(
                color = Color(0xFFF472B6).copy(alpha = if (state == RobotState.SLEEP) 0.22f else 0.78f),
                topLeft = Offset(cx + dir * visorW * 0.30f - u * 0.025f, cheekY - u * 0.014f),
                size = Size(u * 0.050f, u * 0.028f)
            )
        }

        // --- Glowing Cyan Happy Arched Eyes (matching Mockup Image 1!) ---
        val eyeCy = visorTop + visorH * 0.44f
        val eyeSpacing = visorW * 0.23f
        val eyeR = u * 0.062f
        val isBlinking = blink > 0.65f || state == RobotState.SLEEP

        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * eyeSpacing + lookX
            val eyeColor = when (state) {
                RobotState.ERROR -> WarningAmber
                RobotState.SLEEP -> Color(0xFF64748B)
                RobotState.THINKING -> Color(0xFFA855F7)
                else -> Color(0xFF38BDF8)
            }
            if (isBlinking) {
                drawLine(
                    color = eyeColor,
                    start = Offset(ex - eyeR * 0.75f, eyeCy + eyeR * 0.1f),
                    end = Offset(ex + eyeR * 0.75f, eyeCy + eyeR * 0.1f),
                    strokeWidth = u * 0.024f,
                    cap = StrokeCap.Round
                )
            } else {
                // Neon cyan outer glow behind happy eye arch
                drawArc(
                    color = eyeColor.copy(alpha = 0.38f),
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(ex - eyeR * 0.92f, eyeCy - eyeR * 0.62f),
                    size = Size(eyeR * 1.84f, eyeR * 1.65f),
                    style = Stroke(width = u * 0.052f, cap = StrokeCap.Round)
                )
                // Crisp bright glowing arch
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFBAE6FD), eyeColor)),
                    startAngle = 192f,
                    sweepAngle = 156f,
                    useCenter = false,
                    topLeft = Offset(ex - eyeR * 0.85f, eyeCy - eyeR * 0.56f),
                    size = Size(eyeR * 1.70f, eyeR * 1.50f),
                    style = Stroke(width = u * 0.029f, cap = StrokeCap.Round)
                )
            }
        }

        // --- Glowing Cyan Smile (turns into live equalizer bar when TALKING / LISTENING!) ---
        val mouthY = visorTop + visorH * 0.66f
        if (state == RobotState.TALKING || state == RobotState.LISTENING) {
            val count = 5
            val gap = visorW * 0.056f
            for (i in 0 until count) {
                val rel = i - (count - 1) / 2f
                val barH = u * (0.015f + 0.042f * audioLevel.coerceAtLeast(0.32f) * abs(sin(t * 4f + i * 0.85f)))
                drawLine(
                    color = if (i % 2 == 0) Color(0xFF22D3EE) else Color(0xFF38BDF8),
                    start = Offset(cx + rel * gap + lookX * 0.5f, mouthY - barH / 2),
                    end = Offset(cx + rel * gap + lookX * 0.5f, mouthY + barH / 2),
                    strokeWidth = u * 0.016f,
                    cap = StrokeCap.Round
                )
            }
        } else if (state == RobotState.ERROR) {
            drawArc(
                color = WarningAmber,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.055f, mouthY - u * 0.01f),
                size = Size(u * 0.11f, u * 0.06f),
                style = Stroke(width = u * 0.022f, cap = StrokeCap.Round)
            )
        } else {
            drawArc(
                color = Color(0xFF22D3EE).copy(alpha = 0.36f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.072f + lookX * 0.4f, mouthY - u * 0.046f),
                size = Size(u * 0.144f, u * 0.088f),
                style = Stroke(width = u * 0.040f, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF38BDF8),
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.066f + lookX * 0.4f, mouthY - u * 0.042f),
                size = Size(u * 0.132f, u * 0.078f),
                style = Stroke(width = u * 0.022f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Exact 3D-shaded replica of Image 2:
 * Glossy white egg-shaped buddy with glowing cyan circular halo ring on top of its head,
 * connected cute black goggle eyes with bright white reflections, sweet smile, and black-tipped arms & legs!
 */
private fun DrawScope.drawEggBuddy3D(
    cx: Float,
    cy: Float,
    u: Float,
    floatY: Float,
    offsetX: Float,
    swayDeg: Float,
    scaleVal: Float,
    hopVal: Float,
    waveVal: Float,
    lookX: Float,
    blink: Float,
    audioLevel: Float,
    state: RobotState,
    t: Float
) {
    val squashX = 1f + (-hopVal * 0.40f)
    val squashY = 1f + (hopVal * 0.34f)
    val topGlowColor = when (state) {
        RobotState.ERROR -> WarningAmber
        RobotState.HAPPY -> SuccessGreen
        RobotState.SLEEP -> Color(0xFF64748B)
        else -> Color(0xFF38BDF8)
    }

    withTransform({
        translate(left = offsetX, top = floatY)
        scale(scaleX = scaleVal * squashX, scaleY = scaleVal * squashY, pivot = Offset(cx, cy + u * 0.10f))
        rotate(degrees = swayDeg, pivot = Offset(cx, cy + u * 0.25f))
    }) {
        // --- Stubby Legs with black rounded shoes ---
        val legY = cy + u * 0.20f
        listOf(-u * 0.088f, u * 0.088f).forEach { dx ->
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFDDE3F2), Color.White, Color(0xFFCBD5E1))),
                topLeft = Offset(cx + dx - u * 0.048f, legY),
                size = Size(u * 0.096f, u * 0.115f),
                cornerRadius = CornerRadius(u * 0.045f, u * 0.045f)
            )
            drawRoundRect(
                color = Color(0xFF0A0A0D),
                topLeft = Offset(cx + dx - u * 0.052f, legY + u * 0.068f),
                size = Size(u * 0.104f, u * 0.056f),
                cornerRadius = CornerRadius(u * 0.036f, u * 0.036f)
            )
        }

        // --- Little white arms with glossy black rounded tips ---
        val armY = cy + u * 0.02f
        val leftAngle = 22f + sin(t * 1.3f) * 6f
        val rightAngle = -22f - waveVal * 55f - sin(t * 1.3f) * 6f
        rotate(leftAngle, pivot = Offset(cx - u * 0.18f, armY)) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFB8C2D6)),
                    center = Offset(cx - u * 0.23f, armY + u * 0.03f),
                    radius = u * 0.12f
                ),
                topLeft = Offset(cx - u * 0.265f, armY - u * 0.02f),
                size = Size(u * 0.10f, u * 0.19f)
            )
            drawOval(
                color = Color(0xFF0A0A0D),
                topLeft = Offset(cx - u * 0.265f, armY + u * 0.105f),
                size = Size(u * 0.096f, u * 0.080f)
            )
        }
        rotate(rightAngle, pivot = Offset(cx + u * 0.18f, armY)) {
            drawOval(
                brush = Brush.radialGradient(
                    listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFB8C2D6)),
                    center = Offset(cx + u * 0.21f, armY + u * 0.03f),
                    radius = u * 0.12f
                ),
                topLeft = Offset(cx + u * 0.165f, armY - u * 0.02f),
                size = Size(u * 0.10f, u * 0.19f)
            )
            drawOval(
                color = Color(0xFF0A0A0D),
                topLeft = Offset(cx + u * 0.169f, armY + u * 0.105f),
                size = Size(u * 0.096f, u * 0.080f)
            )
        }

        // --- Smooth Glossy White Egg Body ---
        val bodyPath = Path().apply {
            moveTo(cx, cy - u * 0.30f)
            cubicTo(cx + u * 0.20f, cy - u * 0.30f, cx + u * 0.26f, cy - u * 0.04f, cx + u * 0.24f, cy + u * 0.12f)
            cubicTo(cx + u * 0.22f, cy + u * 0.26f, cx + u * 0.11f, cy + u * 0.28f, cx, cy + u * 0.28f)
            cubicTo(cx - u * 0.11f, cy + u * 0.28f, cx - u * 0.22f, cy + u * 0.26f, cx - u * 0.24f, cy + u * 0.12f)
            cubicTo(cx - u * 0.26f, cy - u * 0.04f, cx - u * 0.20f, cy - u * 0.30f, cx, cy - u * 0.30f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1), Color(0xFF94A3B8)),
                center = Offset(cx - u * 0.06f, cy - u * 0.12f),
                radius = u * 0.42f
            )
        )
        // Subtle cyan bounce glow from top light
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(topGlowColor.copy(alpha = 0.22f), Color.Transparent),
                startY = cy - u * 0.30f,
                endY = cy - u * 0.14f
            )
        )

        // --- Glowing Circular Cyan Halo Ring on Top of Head (Iconic Image 2 detail!) ---
        val haloPulse = 0.78f + 0.22f * sin(t * 2.2f)
        val haloY = cy - u * 0.268f
        drawOval(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(cx - u * 0.10f, haloY - u * 0.032f),
            size = Size(u * 0.20f, u * 0.064f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = haloPulse),
                    topGlowColor.copy(alpha = 0.92f),
                    topGlowColor.copy(alpha = 0.28f)
                ),
                center = Offset(cx, haloY),
                radius = u * 0.09f
            ),
            topLeft = Offset(cx - u * 0.075f, haloY - u * 0.022f),
            size = Size(u * 0.15f, u * 0.044f)
        )
        // Vertical glowing light cone puff above head
        drawCircle(
            brush = Brush.radialGradient(
                listOf(topGlowColor.copy(alpha = 0.36f * haloPulse), Color.Transparent),
                center = Offset(cx, haloY - u * 0.01f),
                radius = u * 0.15f
            ),
            radius = u * 0.15f,
            center = Offset(cx, haloY - u * 0.01f)
        )

        // --- Cute Connected Black Goggle Eyes with big white round sparkles ---
        val eyeCy = cy - u * 0.065f
        val eyeR = u * 0.068f
        val eyeScaleY = if (state == RobotState.SLEEP) 0.16f else (1f - blink * 0.88f).coerceAtLeast(0.14f)
        // Black bridge bar connecting both eyes
        drawRoundRect(
            color = Color(0xFF0A0A0D),
            topLeft = Offset(cx - u * 0.055f + lookX, eyeCy - u * 0.022f * eyeScaleY),
            size = Size(u * 0.11f, u * 0.044f * eyeScaleY),
            cornerRadius = CornerRadius(u * 0.02f, u * 0.02f)
        )
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * u * 0.074f + lookX
            drawOval(
                color = Color(0xFF0A0A0D),
                topLeft = Offset(ex - eyeR * 0.86f, eyeCy - eyeR * 1.05f * eyeScaleY),
                size = Size(eyeR * 1.72f, eyeR * 2.10f * eyeScaleY)
            )
            if (eyeScaleY > 0.35f) {
                // Big glossy white top-inner sparkle reflection (exact Image 2 look!)
                drawCircle(
                    color = Color.White,
                    radius = eyeR * 0.44f,
                    center = Offset(ex - dir * eyeR * 0.16f, eyeCy - eyeR * 0.36f * eyeScaleY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = eyeR * 0.14f,
                    center = Offset(ex + dir * eyeR * 0.25f, eyeCy + eyeR * 0.36f * eyeScaleY)
                )
            }
        }

        // --- Sweet Curved Smile (or live voice bars when TALKING/LISTENING) ---
        val mouthY = cy + u * 0.065f
        if (state == RobotState.TALKING || state == RobotState.LISTENING) {
            val count = 5
            val gap = u * 0.028f
            for (i in 0 until count) {
                val rel = i - (count - 1) / 2f
                val barH = u * (0.012f + 0.036f * audioLevel.coerceAtLeast(0.3f) * abs(sin(t * 4f + i)))
                drawLine(
                    color = Color(0xFF0A0A0D),
                    start = Offset(cx + rel * gap + lookX * 0.4f, mouthY - barH / 2),
                    end = Offset(cx + rel * gap + lookX * 0.4f, mouthY + barH / 2),
                    strokeWidth = u * 0.014f,
                    cap = StrokeCap.Round
                )
            }
        } else {
            drawArc(
                color = Color(0xFF0A0A0D),
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = Offset(cx - u * 0.056f + lookX * 0.3f, mouthY - u * 0.032f),
                size = Size(u * 0.112f, u * 0.064f),
                style = Stroke(width = u * 0.020f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun MicOrbButton(
    state: RobotState,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    alpha: Float = 1f,
    testTag: String = "mic_orb_button"
) {
    val palette = LocalSajiPalette.current
    val inf = rememberInfiniteTransition(label = "orb_vip_inf")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_pulse"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "orb_press"
    )

    val coreColor by animateColorAsState(
        targetValue = when (state) {
            RobotState.LISTENING -> Color(0xFF22D3EE)
            RobotState.HAPPY -> SuccessGreen
            RobotState.ERROR -> ErrorRed
            RobotState.SLEEP -> Color(0xFF475569)
            else -> Color(0xFF9333EA)
        },
        animationSpec = tween(220),
        label = "orb_core"
    )

    Box(
        modifier = modifier
            .size(size + 36.dp)
            .semantics {
                contentDescription = when (state) {
                    RobotState.LISTENING -> "Listening. Tap to stop."
                    RobotState.THINKING -> "Thinking. Tap to cancel."
                    else -> "Speak command"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseR = size.toPx() / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.65f * alpha),
                        Color(0xFFC026D3).copy(alpha = 0.25f * alpha),
                        Color.Transparent
                    ),
                    center = c,
                    radius = baseR * 1.65f
                ),
                radius = baseR * 1.65f,
                center = c
            )

            // Pulsing rings when listening OR soft breathing halo when idle
            val ringAlpha = if (state == RobotState.LISTENING) 0.80f else 0.35f
            val r = baseR + pulse * (if (state == RobotState.LISTENING) 20.dp.toPx() else 12.dp.toPx()) + audioLevel * 10.dp.toPx()
            drawCircle(
                color = (if (state == RobotState.LISTENING) Color(0xFF22D3EE) else Color(0xFFE879F9))
                    .copy(alpha = (1f - pulse) * ringAlpha),
                radius = r,
                center = c,
                style = Stroke(width = 2.2.dp.toPx())
            )

            if (state == RobotState.THINKING || state == RobotState.LISTENING) {
                rotate(spin, pivot = c) {
                    drawArc(
                        brush = palette.accentBrush(),
                        startAngle = 0f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(c.x - baseR - 5.dp.toPx(), c.y - baseR - 5.dp.toPx()),
                        size = Size((baseR + 5.dp.toPx()) * 2, (baseR + 5.dp.toPx()) * 2),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .testTag(testTag)
                .size(size)
                .scale(pressScale)
                .tvFocusRing(cornerRadius = size, ringColor = palette.accentStart)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE879F9).copy(alpha = (0.95f * alpha).coerceAtLeast(0.4f)),
                            coreColor.copy(alpha = (0.96f * alpha).coerceAtLeast(0.4f)),
                            Color(0xFF5B21B6).copy(alpha = (0.95f * alpha).coerceAtLeast(0.4f))
                        ),
                        center = Offset(0.35f * 180f, 0.25f * 180f),
                        radius = 220f
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.72f), Color(0xFFE879F9).copy(alpha = 0.35f))
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (state) {
                    RobotState.LISTENING -> Icons.Rounded.Stop
                    RobotState.HAPPY -> Icons.Rounded.Check
                    else -> Icons.Rounded.Mic
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
