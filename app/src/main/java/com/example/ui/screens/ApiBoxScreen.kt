package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiTestResult
import com.example.data.AiModels
import com.example.data.AppSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GradientActionButton
import com.example.ui.components.OutlineActionButton
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextHint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ApiBoxScreen(
    settings: AppSettings,
    isTestingGemini: Boolean,
    geminiTestResult: AiTestResult?,
    isTestingGroq: Boolean,
    groqTestResult: AiTestResult?,
    onTestGemini: (key: String, model: String) -> Unit,
    onTestGroq: (key: String, model: String) -> Unit,
    onSave: (geminiKey: String, groqKey: String, geminiModel: String, liveModel: String, groqModel: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var geminiKey by rememberSaveable { mutableStateOf(settings.geminiKey) }
    var groqKey by rememberSaveable { mutableStateOf(settings.groqKey) }
    var geminiModel by rememberSaveable { mutableStateOf(settings.geminiModel) }
    var liveModel by rememberSaveable { mutableStateOf(settings.liveModel) }
    var groqModel by rememberSaveable { mutableStateOf(settings.groqModel) }
    var showGemini by rememberSaveable { mutableStateOf(false) }
    var showGroq by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Step pill + hero heading
            GlassCard(
                cornerRadius = 50.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                fillColor = palette.accentStart.copy(alpha = 0.14f),
                borderColor = palette.accentStart.copy(alpha = 0.40f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.horizontalAccentBrush())
                    )
                    Text(
                        text = "STEP 2 / 2",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = 1.6.sp,
                            color = palette.accentStart,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            GlassCard(
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp),
                glowColor = palette.accentMid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassIconBadge(accent = palette.accentStart, size = 46.dp, cornerRadius = 15.dp) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = palette.accentStart,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AI key lagao",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp)
                            )
                            Text(
                                text = "Free Gemini ya Groq key se full AI brain active karo.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    // Nested Liquid-Glass Card: Gemini
                    GlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        fillColor = palette.accentStart.copy(alpha = 0.08f),
                        borderColor = palette.accentStart.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ApiKeyInputSection(
                                label = "GEMINI KEY",
                                value = geminiKey,
                                onValueChange = { geminiKey = it },
                                placeholder = "Gemini API key paste karo",
                                exampleFormat = "Example: AIzaSy••••••••••••",
                                visible = showGemini,
                                onToggleVisible = { showGemini = !showGemini },
                                onPaste = { clipboard.getText()?.text?.let { geminiKey = it.trim() } },
                                onClear = { geminiKey = "" },
                                onGetFreeKey = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                                        )
                                    }
                                },
                                isTesting = isTestingGemini,
                                testResult = geminiTestResult,
                                onTest = { onTestGemini(geminiKey, geminiModel) },
                                inputTag = "api_gemini_input",
                                testTag = "api_gemini_test_button"
                            )
                            ModelPillRow(
                                label = "GEMINI MODEL",
                                models = AiModels.ordered(AiModels.GEMINI_MODELS, geminiModel),
                                selected = geminiModel,
                                onSelect = { geminiModel = it }
                            )
                            ModelPillRow(
                                label = "LIVE MODEL",
                                models = AiModels.ordered(AiModels.LIVE_MODELS, liveModel),
                                selected = liveModel,
                                onSelect = { liveModel = it }
                            )
                        }
                    }

                    // Nested Liquid-Glass Card: Groq
                    GlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(14.dp),
                        fillColor = palette.accentEnd.copy(alpha = 0.08f),
                        borderColor = palette.accentEnd.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ApiKeyInputSection(
                                label = "GROQ KEY (BACKUP / FAST)",
                                value = groqKey,
                                onValueChange = { groqKey = it },
                                placeholder = "Groq API key paste karo",
                                exampleFormat = "Example: gsk_••••••••••••",
                                visible = showGroq,
                                onToggleVisible = { showGroq = !showGroq },
                                onPaste = { clipboard.getText()?.text?.let { groqKey = it.trim() } },
                                onClear = { groqKey = "" },
                                onGetFreeKey = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://console.groq.com/keys"))
                                        )
                                    }
                                },
                                isTesting = isTestingGroq,
                                testResult = groqTestResult,
                                onTest = { onTestGroq(groqKey, groqModel) },
                                inputTag = "api_groq_input",
                                testTag = "api_groq_test_button"
                            )
                            ModelPillRow(
                                label = "GROQ MODEL",
                                models = AiModels.ordered(AiModels.GROQ_MODELS, groqModel),
                                selected = groqModel,
                                onSelect = { groqModel = it }
                            )
                        }
                    }

                    // Privacy footer strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Keys sirf aapke device par encrypted prefs mein rehti hain.",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                        )
                    }

                    GradientActionButton(
                        text = "Save & Shuru karo",
                        onClick = { onSave(geminiKey, groqKey, geminiModel, liveModel, groqModel) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "api_save_button"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.testTag("api_skip_button")
                        ) {
                            Text(
                                text = "Baad mein (local commands chalengi)",
                                style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApiKeyInputSection(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    exampleFormat: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onGetFreeKey: () -> Unit,
    isTesting: Boolean,
    testResult: AiTestResult?,
    onTest: () -> Unit,
    inputTag: String,
    testTag: String
) {
    val palette = LocalSajiPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextHint)
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = MonoFontFamily,
                color = TextPrimary,
                fontSize = 13.sp
            ),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleVisible) {
                        Icon(
                            imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (visible) "Hide key" else "Show key",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onPaste) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste key",
                            tint = palette.accentStart,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (value.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear key",
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accentStart,
                unfocusedBorderColor = GlassBorder,
                focusedContainerColor = Color(0x20FFFFFF),
                unfocusedContainerColor = GlassFill,
                cursorColor = palette.accentStart
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x16FFFFFF))
                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = exampleFormat,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = TextHint
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onGetFreeKey)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Free key lo",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = palette.accentStart,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.size(4.dp))
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = "Open free key page",
                    tint = palette.accentStart,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlineActionButton(
                text = "Test",
                onClick = onTest,
                isLoading = isTesting,
                accentBorder = true,
                cornerRadius = 14.dp,
                testTag = testTag
            )
            if (testResult != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (testResult.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (testResult.ok) SuccessGreen else ErrorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = testResult.message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (testResult.ok) SuccessGreen else ErrorRed,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ModelPillRow(
    label: String,
    models: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val palette = LocalSajiPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            models.forEach { model ->
                val isSelected = model == selected
                Box(
                    modifier = Modifier
                        .tvFocusRing(cornerRadius = 50.dp, ringColor = palette.accentStart)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(palette.horizontalAccentBrush())
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
                                        ),
                                        RoundedCornerShape(50)
                                    )
                            } else {
                                Modifier
                                    .background(GlassFill)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                            }
                        )
                        .clickable { onSelect(model) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = model,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextSecondary
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
