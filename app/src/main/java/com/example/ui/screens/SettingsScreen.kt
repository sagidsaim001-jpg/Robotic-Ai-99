package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.commands.FixAction
import com.example.data.AiModels
import com.example.data.PrefKeys
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GradientActionButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.RobotStyle
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.SajiThemes
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextHint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AssistantUiState

@Composable
fun SettingsScreen(
    state: AssistantUiState,
    onTogglePref: (String, Boolean) -> Unit,
    onSetPower: (Boolean) -> Unit,
    onSetTheme: (String) -> Unit,
    onSetRobotStyle: (String) -> Unit,
    onSetOrbSize: (Int) -> Unit,
    onSetOrbAlpha: (Int) -> Unit,
    onSaveKeys: (String, String, String, String, String) -> Unit,
    onTestGemini: (String, String) -> Unit,
    onTestGroq: (String, String) -> Unit,
    onSetModel: (String, String) -> Unit,
    onFixPermission: (FixAction) -> Unit,
    onResetSetup: () -> Unit,
    onStartTvLearn: () -> Unit,
    onStopTvLearn: () -> Unit,
    onClearTvKeys: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()

    val expanded = remember {
        mutableStateMapOf(
            "ai" to true,
            "voice" to true,
            "orb" to true,
            "perms" to false,
            "tv" to false,
            "power" to false,
            "about" to false
        )
    }

    var geminiDraft by rememberSaveable(state.settings.geminiKey) { mutableStateOf(state.settings.geminiKey) }
    var groqDraft by rememberSaveable(state.settings.groqKey) { mutableStateOf(state.settings.groqKey) }
    var showGemini by rememberSaveable { mutableStateOf(false) }
    var showGroq by rememberSaveable { mutableStateOf(false) }

    var sizeSlider by remember(state.settings.orbSizeDp) {
        mutableFloatStateOf(state.settings.orbSizeDp.toFloat())
    }
    var alphaSlider by remember(state.settings.orbAlphaPercent) {
        mutableFloatStateOf(state.settings.orbAlphaPercent.toFloat())
    }

    fun matches(vararg keywords: String): Boolean {
        if (q.isEmpty()) return true
        return keywords.any { it.lowercase().contains(q) }
    }

    val keyCount = listOf(state.settings.geminiKey, state.settings.groqKey).count { it.isNotBlank() }
    val permList = listOf(
        state.permissions.micGranted,
        state.permissions.accessibilityEnabled,
        state.permissions.notificationsGranted,
        state.permissions.contactsGranted,
        state.permissions.writeSettingsGranted,
        state.permissions.dndGranted,
        state.permissions.autoAccessGranted
    )
    val grantedCount = permList.count { it }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp)
                    )
                    Text(
                        text = "Har control, theme aur AI key yahan.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                GlassCard(
                    cornerRadius = 50.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    fillColor = palette.accentMid.copy(alpha = 0.16f),
                    borderColor = palette.accentStart.copy(alpha = 0.42f)
                ) {
                    Text(
                        text = "VIP PRO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                            color = palette.accentStart
                        )
                    )
                }
            }

            // Frosted search capsule
            GlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.accentStart,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    placeholder = {
                        Text(
                            text = "Settings dhoondo...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextHint)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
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
                        .testTag("settings_search_input")
                )
            }

            // 1. AI & Keys
            if (matches("ai", "key", "gemini", "groq", "model", "live")) {
                SettingsCategoryCard(
                    title = "AI & KEYS",
                    statusBadge = "$keyCount/2 keys",
                    badgeColor = if (keyCount > 0) SuccessGreen else WarningAmber,
                    icon = Icons.Rounded.Key,
                    accent = palette.accentStart,
                    expanded = expanded["ai"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["ai"] = !(expanded["ai"] ?: false) }
                ) {
                    ApiKeyInputSection(
                        label = "GEMINI KEY",
                        value = geminiDraft,
                        onValueChange = { geminiDraft = it },
                        placeholder = "Gemini API key",
                        exampleFormat = "Example: AIzaSy••••",
                        visible = showGemini,
                        onToggleVisible = { showGemini = !showGemini },
                        onPaste = { clipboard.getText()?.text?.let { geminiDraft = it.trim() } },
                        onClear = { geminiDraft = "" },
                        onGetFreeKey = { openUrl(context, "https://aistudio.google.com/apikey") },
                        isTesting = state.isTestingGemini,
                        testResult = state.geminiTestResult,
                        onTest = { onTestGemini(geminiDraft, state.settings.geminiModel) },
                        inputTag = "settings_gemini_input",
                        testTag = "settings_gemini_test"
                    )
                    ModelPillRow(
                        label = "GEMINI MODEL",
                        models = AiModels.ordered(AiModels.GEMINI_MODELS, state.settings.geminiModel),
                        selected = state.settings.geminiModel,
                        onSelect = { onSetModel(PrefKeys.GEMINI_MODEL, it) }
                    )
                    ModelPillRow(
                        label = "LIVE MODEL",
                        models = AiModels.ordered(AiModels.LIVE_MODELS, state.settings.liveModel),
                        selected = state.settings.liveModel,
                        onSelect = { onSetModel(PrefKeys.LIVE_MODEL, it) }
                    )

                    HorizontalDivider(color = GlassDivider)

                    ApiKeyInputSection(
                        label = "GROQ KEY",
                        value = groqDraft,
                        onValueChange = { groqDraft = it },
                        placeholder = "Groq API key",
                        exampleFormat = "Example: gsk_••••",
                        visible = showGroq,
                        onToggleVisible = { showGroq = !showGroq },
                        onPaste = { clipboard.getText()?.text?.let { groqDraft = it.trim() } },
                        onClear = { groqDraft = "" },
                        onGetFreeKey = { openUrl(context, "https://console.groq.com/keys") },
                        isTesting = state.isTestingGroq,
                        testResult = state.groqTestResult,
                        onTest = { onTestGroq(groqDraft, state.settings.groqModel) },
                        inputTag = "settings_groq_input",
                        testTag = "settings_groq_test"
                    )
                    ModelPillRow(
                        label = "GROQ MODEL",
                        models = AiModels.ordered(AiModels.GROQ_MODELS, state.settings.groqModel),
                        selected = state.settings.groqModel,
                        onSelect = { onSetModel(PrefKeys.GROQ_MODEL, it) }
                    )

                    GradientActionButton(
                        text = "Keys Save karo",
                        onClick = {
                            onSaveKeys(
                                geminiDraft,
                                groqDraft,
                                state.settings.geminiModel,
                                state.settings.liveModel,
                                state.settings.groqModel
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_save_keys_button"
                    )
                }
            }

            // 2. Voice & Live
            if (matches("voice", "live", "bolna", "speak", "screen", "audio")) {
                SettingsCategoryCard(
                    title = "VOICE & LIVE",
                    statusBadge = state.liveStatusLabel,
                    badgeColor = if (state.settings.liveEnabled) palette.accentStart else TextSecondary,
                    icon = Icons.Rounded.Mic,
                    accent = palette.accentMid,
                    expanded = expanded["voice"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["voice"] = !(expanded["voice"] ?: false) }
                ) {
                    SettingsSwitchRow(
                        title = "Gemini Live",
                        description = "Mic button se start/stop. Sirf mic audio Gemini ko jati hai, screen share nahi hoti. 10 min baad auto stop.",
                        checked = state.settings.liveEnabled,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.LIVE, it)
                        },
                        badge = if (state.settings.liveEnabled && state.settings.geminiKey.isBlank()) "Key chahiye" else null,
                        testTag = "switch_live"
                    )
                    HorizontalDivider(color = GlassDivider)
                    SettingsSwitchRow(
                        title = "Bolna (Speak replies)",
                        description = "Jawab awaz mein parh kar sunao",
                        checked = state.settings.speakReplies,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.SPEAK, it)
                        },
                        testTag = "switch_speak"
                    )
                    HorizontalDivider(color = GlassDivider)
                    SettingsSwitchRow(
                        title = "Screen text AI ko dikhao",
                        description = "Accessibility screen text context share karo",
                        checked = state.settings.systemScreen,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.SYSTEM_SCREEN, it)
                        },
                        badge = if (!state.permissions.accessibilityEnabled) "Permission chahiye" else null,
                        testTag = "switch_system_screen"
                    )
                }
            }

            // 3. Orb & Look
            if (matches("orb", "look", "theme", "size", "alpha", "transparency", "robot", "tv")) {
                SettingsCategoryCard(
                    title = "ORB & LOOK",
                    statusBadge = state.settings.themeId.replaceFirstChar { it.uppercase() },
                    badgeColor = palette.accentEnd,
                    icon = Icons.Rounded.Tune,
                    accent = palette.accentEnd,
                    expanded = expanded["orb"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["orb"] = !(expanded["orb"] ?: false) }
                ) {
                    SettingsSwitchRow(
                        title = "Accessibility orb",
                        description = "Screen par floating mic orb enable rakho",
                        checked = state.settings.aaOrb,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.AA, it)
                        },
                        testTag = "switch_aa_orb"
                    )
                    HorizontalDivider(color = GlassDivider)
                    SettingsSwitchRow(
                        title = "Orb on TV",
                        description = "Android TV screens par orb show karo",
                        checked = state.settings.tvOrb,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.TV_ORB, it)
                        },
                        testTag = "switch_tv_orb"
                    )
                    HorizontalDivider(color = GlassDivider)
                    SettingsSwitchRow(
                        title = "Animated 3D-style robot",
                        description = "Home par studio-lit buddy robot animations",
                        checked = state.settings.robot3dStyle,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePref(PrefKeys.ROBOT_3D_STYLE, it)
                        },
                        testTag = "switch_robot_style"
                    )
                    HorizontalDivider(color = GlassDivider)

                    Text(text = "ROBOT CHARACTER", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RobotStyle.entries.forEach { rStyle ->
                            val isSelected = state.settings.robotStyle.equals(rStyle.id, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .tvFocusRing(cornerRadius = 16.dp, ringColor = palette.accentStart)
                                    .clip(RoundedCornerShape(16.dp))
                                    .then(
                                        if (isSelected) Modifier
                                            .background(palette.horizontalAccentBrush())
                                            .border(
                                                1.dp,
                                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))),
                                                RoundedCornerShape(16.dp)
                                            )
                                        else Modifier
                                            .background(GlassFill)
                                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetRobotStyle(rStyle.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = rStyle.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        color = if (isSelected) Color.White else TextSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = GlassDivider)

                    Text(text = "THEME COLOR", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SajiThemes.forEach { t ->
                            val selected = t.id == state.settings.themeId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .tvFocusRing(cornerRadius = 18.dp, ringColor = t.accentStart)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetTheme(t.id)
                                    }
                                    .background(
                                        if (selected) Brush.verticalGradient(
                                            listOf(t.accentMid.copy(alpha = 0.28f), Color(0x16FFFFFF))
                                        ) else Brush.verticalGradient(listOf(Color(0x12FFFFFF), Color(0x0AFFFFFF)))
                                    )
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) t.accentStart else GlassBorder,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(t.accentStart, t.accentMid, t.accentEnd))
                                        )
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) TextPrimary else TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = GlassDivider)

                    // Spotlight live Orb Preview + Sliders
                    GlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(14.dp),
                        fillColor = palette.accentMid.copy(alpha = 0.08f),
                        borderColor = palette.accentStart.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Orb size: ${sizeSlider.toInt()} dp",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
                                )
                                Slider(
                                    value = sizeSlider,
                                    onValueChange = { sizeSlider = it },
                                    onValueChangeFinished = { onSetOrbSize(sizeSlider.toInt()) },
                                    valueRange = 56f..110f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accentStart,
                                        activeTrackColor = palette.accentStart,
                                        inactiveTrackColor = Color(0x33FFFFFF)
                                    )
                                )
                                Text(
                                    text = "Transparency: ${alphaSlider.toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
                                )
                                Slider(
                                    value = alphaSlider,
                                    onValueChange = { alphaSlider = it },
                                    onValueChangeFinished = { onSetOrbAlpha(alphaSlider.toInt()) },
                                    valueRange = 30f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accentEnd,
                                        activeTrackColor = palette.accentEnd,
                                        inactiveTrackColor = Color(0x33FFFFFF)
                                    )
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(palette.accentMid.copy(alpha = 0.34f), Color.Transparent)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((sizeSlider * 0.65f).dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    palette.accentStart.copy(alpha = alphaSlider / 100f),
                                                    palette.accentMid.copy(alpha = alphaSlider / 100f),
                                                    palette.accentEnd.copy(alpha = alphaSlider / 100f)
                                                )
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Orb live preview",
                                        tint = Color.White,
                                        modifier = Modifier.size((sizeSlider * 0.28f).dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Permissions & Setup
            if (matches("permission", "setup", "mic", "accessibility", "notification", "contact", "write", "dnd")) {
                val p = state.permissions
                SettingsCategoryCard(
                    title = "PERMISSIONS & SETUP",
                    statusBadge = "$grantedCount/7 OK",
                    badgeColor = if (grantedCount >= 5) SuccessGreen else WarningAmber,
                    icon = Icons.Rounded.Shield,
                    accent = SuccessGreen,
                    expanded = expanded["perms"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["perms"] = !(expanded["perms"] ?: false) }
                ) {
                    PermissionRow("Microphone", "Voice sunnay ke liye", p.micGranted) { onFixPermission(FixAction.MIC) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("Accessibility", "Phone control & gestures", p.accessibilityEnabled) { onFixPermission(FixAction.ACCESSIBILITY) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("Notifications", "Android 13+ alerts", p.notificationsGranted) { onFixPermission(FixAction.NOTIFICATIONS) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("Contacts", "Naam se call karne ke liye", p.contactsGranted) { onFixPermission(FixAction.CONTACTS) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("Write Settings", "Brightness control", p.writeSettingsGranted) { onFixPermission(FixAction.WRITE_SETTINGS) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("Do Not Disturb", "Silent / DND mode", p.dndGranted) { onFixPermission(FixAction.DND) }
                    HorizontalDivider(color = GlassDivider)
                    PermissionRow("AutoAccess (ADB)", "WRITE_SECURE_SETTINGS", p.autoAccessGranted) {}
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlineActionButton(
                        text = "Setup dobara dikhao",
                        onClick = onResetSetup,
                        accentBorder = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_reset_setup_button"
                    )
                }
            }

            // 5. TV Remote
            if (matches("tv", "remote", "learn", "key", "d-pad")) {
                SettingsCategoryCard(
                    title = "TV REMOTE",
                    statusBadge = "${state.settings.learnedKeys.size} keys",
                    badgeColor = palette.accentStart,
                    icon = Icons.Rounded.SettingsRemote,
                    accent = Color(0xFF38BDF8),
                    expanded = expanded["tv"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["tv"] = !(expanded["tv"] ?: false) }
                ) {
                    Text(
                        text = if (state.isLearningTvKey) {
                            "Remote ka koi button dabao... capture ho raha hai."
                        } else {
                            "TV remote ke shortcut buttons sikhao taake ek press par Mic khule."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (state.isLearningTvKey) palette.accentStart else TextSecondary
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineActionButton(
                            text = if (state.isLearningTvKey) "Cancel" else "Learn button",
                            onClick = { if (state.isLearningTvKey) onStopTvLearn() else onStartTvLearn() },
                            accentBorder = state.isLearningTvKey,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.settings.learnedKeys.isNotEmpty()) {
                            OutlineActionButton(
                                text = "Clear all",
                                onClick = onClearTvKeys,
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                    state.lastLearnedKeyText?.let {
                        Text(text = it, style = MaterialTheme.typography.labelSmall.copy(color = SuccessGreen))
                    }
                    state.settings.learnedKeys.forEach { k ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GlassFill)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k.keyName, style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary))
                            Text(k.action, style = MaterialTheme.typography.labelSmall.copy(color = palette.accentStart))
                        }
                    }
                }
            }

            // 6. Assistant Control
            if (matches("assistant", "start", "off", "power", "control")) {
                SettingsCategoryCard(
                    title = "ASSISTANT CONTROL",
                    statusBadge = if (state.settings.enabled) "ON" else "OFF",
                    badgeColor = if (state.settings.enabled) SuccessGreen else WarningAmber,
                    icon = Icons.Rounded.PowerSettingsNew,
                    accent = WarningAmber,
                    expanded = expanded["power"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["power"] = !(expanded["power"] ?: false) }
                ) {
                    SettingsSwitchRow(
                        title = "Assistant Power",
                        description = if (state.settings.enabled) "Assistant chal raha hai (Home ke saath synced)" else "Band hai",
                        checked = state.settings.enabled,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetPower(it)
                        },
                        testTag = "settings_power_switch"
                    )
                }
            }

            // 7. About
            if (matches("about", "version", "update", "repo", "github")) {
                SettingsCategoryCard(
                    title = "ABOUT",
                    statusBadge = "v${BuildConfig.VERSION_NAME}",
                    badgeColor = palette.accentStart,
                    icon = Icons.Rounded.Info,
                    accent = palette.accentStart,
                    expanded = expanded["about"] == true || q.isNotEmpty(),
                    onToggleExpand = { expanded["about"] = !(expanded["about"] ?: false) }
                ) {
                    Text(
                        text = "SAJI Voice v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Repo: github.com/sagidsaim001-jpg/Skydive-Android",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlineActionButton(
                        text = "Check update",
                        onClick = {
                            openUrl(context, "https://github.com/sagidsaim001-jpg/Skydive-Android/releases/latest")
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.accentStart,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    title: String,
    statusBadge: String,
    badgeColor: Color,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    val arrowRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "cat_arrow"
    )

    GlassCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(16.dp),
        glowColor = if (expanded) accent else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GlassIconBadge(accent = accent, size = 38.dp, cornerRadius = 12.dp) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            color = TextPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .border(1.dp, badgeColor.copy(alpha = 0.34f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(arrowRot)
                    )
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    testTag: String? = null
) {
    val palette = LocalSajiPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = WarningAmber,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WarningAmber.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(text = description, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accentMid,
                uncheckedThumbColor = Color(0xFFCBD5E1),
                uncheckedTrackColor = Color(0x33FFFFFF)
            ),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
            Text(text = description, style = MaterialTheme.typography.bodySmall)
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "$title granted",
                tint = SuccessGreen,
                modifier = Modifier.size(22.dp)
            )
        } else {
            TextButton(onClick = onAction) {
                Text(text = "Allow", color = WarningAmber, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
