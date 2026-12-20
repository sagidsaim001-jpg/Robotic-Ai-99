package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.commands.FixAction
import com.example.ui.components.BuddyRobotCanvas
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MicOrbButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.RobotStyle
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextHint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AssistantUiState

@Composable
fun HomeScreen(
    state: AssistantUiState,
    onMicTap: () -> Unit,
    onRobotTap: () -> Unit,
    onSetPower: (Boolean) -> Unit,
    onChipClick: (FixAction) -> Unit,
    onSendCommand: (String) -> Unit,
    onOpenLiveSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val focusManager = LocalFocusManager.current
    var commandText by rememberSaveable { mutableStateOf("") }
    val robotStyle = remember(state.settings.robotStyle) {
        RobotStyle.fromId(state.settings.robotStyle)
    }

    val submitCommand = {
        val trimmed = commandText.trim()
        if (trimmed.isNotEmpty()) {
            onSendCommand(trimmed)
            commandText = ""
            focusManager.clearFocus()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val heroHeight = (maxHeight * 0.40f).coerceIn(230.dp, 340.dp)

        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Centered Greeting matching Mockup Image 1 ("Salam 👋" / "Bolo. Phone karega.")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (state.settings.userName.isBlank() || state.settings.userName == "Dost") {
                    "Salam 👋"
                } else {
                    "Salam, ${state.settings.userName} 👋"
                },
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bolo. Phone karega.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color(0xFFD5D2F2),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center
            )

            // 2. Hero Stage: Exact Mockup 1 composition (3D-shaded Buddy Robot in portal + floating Mic Orb on the LEFT!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight),
                contentAlignment = Alignment.Center
            ) {
                BuddyRobotCanvas(
                    state = state.robotState,
                    audioLevel = state.audioLevel,
                    hopTrigger = state.hopTrigger,
                    style = robotStyle,
                    onTap = onRobotTap,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, top = 4.dp, bottom = 6.dp)
                )

                // Floating purple glowing Mic button positioned on the LEFT (exact Mockup 1 placement!)
                MicOrbButton(
                    state = state.robotState,
                    audioLevel = state.audioLevel,
                    size = state.settings.orbSizeDp.coerceIn(58, 72).dp,
                    alpha = (state.settings.orbAlphaPercent / 100f).coerceIn(0.55f, 1f),
                    onClick = onMicTap,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(bottom = 16.dp)
                )
            }

            // 3. Two wide side-by-side glossy Start & Off buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GradientActionButton(
                    text = "Start",
                    onClick = { onSetPower(true) },
                    isSelected = state.settings.enabled,
                    cornerRadius = 22.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    testTag = "home_start_button",
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                )
                OutlineActionButton(
                    text = "Off",
                    onClick = { onSetPower(false) },
                    accentBorder = !state.settings.enabled,
                    cornerRadius = 22.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    testTag = "home_off_button",
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (!state.settings.enabled) WarningAmber else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. 2x2 Grid of rounded glass status pills (Exact Mockup 1 layout!)
            val p = state.permissions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MockupStatusPill(
                        icon = Icons.Rounded.Mic,
                        iconTint = Color(0xFF38BDF8),
                        text = if (p.micGranted) "Mic: ON ✓" else "Mic: OFF",
                        onClick = { onChipClick(FixAction.MIC) },
                        modifier = Modifier.weight(1f),
                        testTag = "chip_mic"
                    )
                    MockupStatusPill(
                        icon = Icons.Rounded.AccessibilityNew,
                        iconTint = Color(0xFF60A5FA),
                        text = if (p.accessibilityEnabled) "Control: ON ✓" else "Control: OFF",
                        onClick = { onChipClick(FixAction.ACCESSIBILITY) },
                        modifier = Modifier.weight(1f),
                        testTag = "chip_control"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MockupStatusPill(
                        icon = Icons.Rounded.Public,
                        iconTint = Color(0xFF38BDF8),
                        text = if (state.settings.liveEnabled) "Live: ON" else "Live: OFF",
                        onClick = onOpenLiveSettings,
                        modifier = Modifier.weight(1f),
                        testTag = "chip_live"
                    )
                    MockupStatusPill(
                        icon = Icons.Rounded.Psychology,
                        iconTint = Color(0xFFF472B6),
                        text = if (state.hasAnyAiKey) "AI key: mojood ✓" else "AI key: lagao",
                        onClick = { onChipClick(FixAction.API_KEYS) },
                        modifier = Modifier.weight(1f),
                        testTag = "chip_ai_key"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Optional floating result toast above command input
            AnimatedVisibility(
                visible = state.lastToast != null,
                enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { 16 }),
                exit = fadeOut(tween(180))
            ) {
                state.lastToast?.let { toast ->
                    val accent = if (toast.isSuccess) SuccessGreen else ErrorRed
                    GlassCard(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        fillColor = accent.copy(alpha = 0.16f),
                        borderColor = accent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .testTag("home_result_toast")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (toast.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = toast.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (toast.fixAction != null) {
                                TextButton(
                                    onClick = { onChipClick(toast.fixAction) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Fix", color = palette.accentStart, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Command Input Row + Rounded-Square Vivid Send Button (Exact Mockup 1 match!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = commandText,
                        onValueChange = { commandText = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Command likho, jaise: YouTube kholo",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextHint, fontSize = 14.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCommand() }),
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = palette.accentStart
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_command_input")
                    )
                }

                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .testTag("home_send_button")
                        .size(56.dp)
                        .tvFocusRing(cornerRadius = 18.dp, ringColor = palette.accentStart)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFFC026D3), Color(0xFF8B5CF6)))
                        )
                        .border(
                            1.2.dp,
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.14f))),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(color = Color.White),
                            role = Role.Button,
                            onClick = submitCommand
                        )
                        .semantics { contentDescription = "Send command" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MockupStatusPill(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val palette = LocalSajiPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .testTag(testTag)
            .height(50.dp)
            .tvFocusRing(cornerRadius = 25.dp, ringColor = palette.accentStart)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF231B54).copy(alpha = 0.90f), Color(0xFF151238).copy(alpha = 0.94f))
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color(0xFF8B5CF6).copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f))
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
