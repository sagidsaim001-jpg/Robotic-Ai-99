package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.PermissionSnapshot
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(
    permissions: PermissionSnapshot,
    micDeniedMessage: String?,
    onRequestMic: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onContinueToApi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    var showMic by remember { mutableStateOf(false) }
    var showAccess by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(80)
        showMic = true
        delay(150)
        showAccess = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top step pill + heading
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                GlassCard(
                    cornerRadius = 50.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    fillColor = palette.accentMid.copy(alpha = 0.16f),
                    borderColor = palette.accentStart.copy(alpha = 0.42f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.horizontalAccentBrush())
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        Text(
                            text = "STEP 1 / 2",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 1.6.sp,
                                color = palette.accentStart,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Shuru karte hain",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 33.sp),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Phone control aur voice command ke liye 2 zaroori permissions dein.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            // Center cascading luminous permission cards + orbs
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(vertical = 20.dp)
            ) {
                AnimatedVisibility(
                    visible = showMic,
                    enter = fadeIn(tween(280)) + slideInVertically(
                        initialOffsetY = { 54 },
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                ) {
                    GlassCard(
                        cornerRadius = 28.dp,
                        glowColor = if (permissions.micGranted) SuccessGreen else palette.accentMid,
                        borderColor = if (permissions.micGranted) SuccessGreen.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.28f),
                        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlowingPermissionOrb(
                                granted = permissions.micGranted,
                                sizeDp = 104,
                                icon = Icons.Rounded.Mic,
                                contentDesc = "Microphone permission button",
                                testTag = "perm_mic_button",
                                onClick = onRequestMic
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (permissions.micGranted) "Microphone ready hai ✓" else "Microphone allow karo",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (permissions.micGranted) SuccessGreen else TextPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Aapki awaz sun kar command run karne ke liye",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showAccess,
                    enter = fadeIn(tween(280)) + slideInVertically(
                        initialOffsetY = { 54 },
                        animationSpec = tween(300, easing = FastOutSlowInEasing)
                    )
                ) {
                    GlassCard(
                        cornerRadius = 28.dp,
                        glowColor = if (permissions.accessibilityEnabled) SuccessGreen else palette.accentStart,
                        borderColor = if (permissions.accessibilityEnabled) SuccessGreen.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.26f),
                        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlowingPermissionOrb(
                                granted = permissions.accessibilityEnabled,
                                sizeDp = 82,
                                icon = Icons.Rounded.AccessibilityNew,
                                contentDesc = "Accessibility control permission button",
                                testTag = "perm_accessibility_button",
                                onClick = onOpenAccessibility
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (permissions.accessibilityEnabled) "Phone control ON hai ✓" else "Accessibility on karo",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (permissions.accessibilityEnabled) SuccessGreen else TextPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Back, Home, Scroll, Tap aur Type actions chalane ke liye",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (micDeniedMessage != null && !permissions.micGranted) {
                    GlassCard(
                        cornerRadius = 18.dp,
                        borderColor = WarningAmber.copy(alpha = 0.5f),
                        fillColor = WarningAmber.copy(alpha = 0.14f),
                        glowColor = WarningAmber,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = micDeniedMessage,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRequestMic,
                                modifier = Modifier.testTag("perm_retry_mic_button")
                            ) {
                                Text(
                                    text = "Dobara koshish",
                                    color = palette.accentStart,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                GradientActionButton(
                    text = if (permissions.micGranted && permissions.accessibilityEnabled) {
                        "Aage barho"
                    } else {
                        "Abhi skip karke aage barho"
                    },
                    onClick = onContinueToApi,
                    isSelected = permissions.micGranted || permissions.accessibilityEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "perm_continue_button"
                )
                if (permissions.autoAccessGranted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AutoAccess (ADB) detected ✓",
                        style = MaterialTheme.typography.labelSmall.copy(color = SuccessGreen)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowingPermissionOrb(
    granted: Boolean,
    sizeDp: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalSajiPalette.current
    val inf = rememberInfiniteTransition(label = "perm_vip_orb")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "perm_pulse"
    )
    val popScale by animateFloatAsState(
        targetValue = if (granted) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "perm_pop"
    )
    val baseColor by animateColorAsState(
        targetValue = if (granted) SuccessGreen else palette.accentMid,
        animationSpec = tween(250),
        label = "perm_color"
    )
    val outer = (sizeDp + 44).dp

    Box(
        modifier = Modifier
            .size(outer)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = (sizeDp.dp.toPx()) / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = 0.50f), Color.Transparent),
                    center = c,
                    radius = r * 1.55f
                ),
                radius = r * 1.55f,
                center = c
            )
            if (!granted) {
                repeat(2) { idx ->
                    val p = (pulse + idx * 0.5f) % 1f
                    drawCircle(
                        color = palette.accentStart.copy(alpha = (1f - p) * 0.58f),
                        radius = r + p * 22.dp.toPx(),
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .testTag(testTag)
                .size(sizeDp.dp)
                .scale(popScale)
                .tvFocusRing(cornerRadius = sizeDp.dp, ringColor = palette.accentStart)
                .clip(CircleShape)
                .background(
                    if (granted) {
                        Brush.radialGradient(listOf(Color(0xFF86EFAC), SuccessGreen, Color(0xFF15803D)))
                    } else {
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.25f),
                                palette.accentMid,
                                palette.accentEnd
                            ),
                            center = Offset(0.32f * 200f, 0.22f * 200f),
                            radius = 250f
                        )
                    }
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.14f))),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = null,
                    indication = ripple(color = Color.White),
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size((sizeDp * 0.42f).dp)
            )
        }
    }
}
