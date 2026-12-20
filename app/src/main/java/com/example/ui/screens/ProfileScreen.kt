package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.commands.CommandCatalog
import com.example.data.NoteItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.OutlineActionButton
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalSajiPalette
import com.example.ui.theme.NavyMid
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextHint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AssistantUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: AssistantUiState,
    onUpdateUserName: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSaveNote: (title: String, content: String, existingId: String?) -> Unit,
    onDeleteNote: (String) -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (String) -> Result<Unit>,
    deviceInfo: String,
    onResetSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSajiPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val stats = remember(state.settings.history) { state.computeStats() }
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    var nameDraft by rememberSaveable(state.settings.userName) { mutableStateOf(state.settings.userName) }
    var helpExpanded by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var noteDialogTarget by remember { mutableStateOf<NoteItem?>(null) }
    var showNewNoteDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val helpArrowRot by animateFloatAsState(
        targetValue = if (helpExpanded) 180f else 0f,
        animationSpec = tween(220),
        label = "help_arrow"
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. VIP Hero Profile Card with glowing avatar ring & floating LED dot
            GlassCard(
                cornerRadius = 28.dp,
                glowColor = palette.accentMid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val initial = state.settings.userName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, palette.accentBrush(), CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(palette.accentBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(NavyMid)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(if (state.settings.enabled) SuccessGreen else WarningAmber)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            singleLine = true,
                            label = { Text("Aapka naam", style = MaterialTheme.typography.labelSmall) },
                            trailingIcon = {
                                TextButton(onClick = {
                                    onUpdateUserName(nameDraft)
                                    statusBanner = "Naam save ho gaya!"
                                }) {
                                    Text("Save", color = palette.accentStart, fontWeight = FontWeight.Bold)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentStart,
                                unfocusedBorderColor = GlassBorder,
                                cursorColor = palette.accentStart
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (state.settings.enabled) SuccessGreen.copy(alpha = 0.16f)
                                        else WarningAmber.copy(alpha = 0.16f)
                                    )
                                    .border(
                                        1.dp,
                                        if (state.settings.enabled) SuccessGreen.copy(alpha = 0.4f)
                                        else WarningAmber.copy(alpha = 0.4f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (state.settings.enabled) "Assistant ON" else "Assistant OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (state.settings.enabled) SuccessGreen else WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            statusBanner?.let { msg ->
                GlassCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    fillColor = palette.accentStart.copy(alpha = 0.16f),
                    borderColor = palette.accentStart.copy(alpha = 0.45f),
                    glowColor = palette.accentStart,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary))
                }
            }

            // 2. Real Stats Metric Cards with glowing badges
            Text(text = "LIVE STATS", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard("Commands", stats.totalCommands.toString(), Icons.Rounded.Bolt, palette.accentStart, Modifier.weight(1f))
                StatCard("OK / Fail", "${stats.successCount}/${stats.failedCount}", Icons.Rounded.CheckCircle, SuccessGreen, Modifier.weight(1f))
                StatCard("Days", stats.daysUsed.toString(), Icons.Rounded.CalendarMonth, palette.accentEnd, Modifier.weight(1f))
            }
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassIconBadge(accent = palette.accentStart, size = 30.dp, cornerRadius = 10.dp) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(16.dp))
                        }
                        Text("Most used command", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = stats.mostUsedCommand,
                        style = MaterialTheme.typography.labelLarge.copy(color = palette.accentStart),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3. Command History
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassIconBadge(accent = palette.accentStart, size = 36.dp, cornerRadius = 12.dp) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(18.dp))
                            }
                            Text("HISTORY", style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary, fontSize = 13.sp))
                        }
                        if (state.settings.history.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.testTag("history_clear_all_button")
                            ) {
                                Text("Clear all", color = ErrorRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (state.settings.history.isEmpty()) {
                        Text(
                            text = "Abhi koi command history nahi. Home par voice ya text command chalao.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        state.settings.history.take(20).forEachIndexed { idx, entry ->
                            if (idx > 0) HorizontalDivider(color = GlassDivider)
                            val accent = if (entry.isSuccess) SuccessGreen else ErrorRed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = { onRunCommand(entry.command) },
                                        onLongClick = { onDeleteHistory(entry.id) }
                                    )
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (entry.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = if (entry.isSuccess) "Succeeded" else "Failed",
                                        tint = accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.command,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = timeFmt.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextHint, fontSize = 11.sp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.accentStart.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Re-run",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = palette.accentStart,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Yaad-dasht (Notes) with neon left accent bars
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassIconBadge(accent = palette.accentEnd, size = 36.dp, cornerRadius = 12.dp) {
                                Icon(Icons.Rounded.StickyNote2, contentDescription = null, tint = palette.accentEnd, modifier = Modifier.size(18.dp))
                            }
                            Text("YAAD-DASHT", style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary, fontSize = 13.sp))
                        }
                        IconButton(
                            onClick = { showNewNoteDialog = true },
                            modifier = Modifier.testTag("profile_add_note_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add note", tint = palette.accentStart)
                        }
                    }
                    if (state.settings.notes.isEmpty()) {
                        Text(
                            text = "Short notes save karo — AI unhein context mein parh sakta hai.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        state.settings.notes.forEach { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GlassFill)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.accentBrush())
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
                                    Text(note.content, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { noteDialogTarget = note }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit note", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Collapsible Quick Help ("Kya bol sakte ho")
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { helpExpanded = !helpExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassIconBadge(accent = palette.accentMid, size = 36.dp, cornerRadius = 12.dp) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "KYA BOL SAKTE HO",
                                style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary, fontSize = 13.sp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (helpExpanded) "Collapse help" else "Expand help",
                            tint = TextSecondary,
                            modifier = Modifier.rotate(helpArrowRot)
                        )
                    }
                    AnimatedVisibility(visible = helpExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CommandCatalog.helpCategories.forEach { cat ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = palette.accentStart,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        cat.phrases.forEach { phrase ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        Brush.verticalGradient(listOf(Color(0x22FFFFFF), Color(0x0EFFFFFF)))
                                                    )
                                                    .border(1.dp, GlassBorder, RoundedCornerShape(50))
                                                    .clickable { onRunCommand(phrase) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = phrase,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Backup / Restore & Report Problem
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlineActionButton(
                    text = "Backup copy",
                    onClick = {
                        clipboard.setText(AnnotatedString(onExportBackup()))
                        statusBanner = "Settings backup clipboard mein copy ho gaya!"
                    },
                    leadingContent = {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlineActionButton(
                    text = "Restore",
                    onClick = { showImportDialog = true },
                    leadingContent = {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = palette.accentEnd, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlineActionButton(
                    text = "Report problem",
                    onClick = {
                        clipboard.setText(AnnotatedString("SAJI Voice Device Info:\n$deviceInfo"))
                        statusBanner = "Device info clipboard mein copy ho gaya!"
                    },
                    leadingContent = {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlineActionButton(
                    text = "Setup dobara",
                    onClick = onResetSetup,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                    }
                }) {
                    Text("Gemini key lo", color = palette.accentStart)
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(14.dp))
                }
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://console.groq.com/keys")))
                    }
                }) {
                    Text("Groq key lo", color = palette.accentEnd)
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = palette.accentEnd, modifier = Modifier.size(14.dp))
                }
            }

            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconBadge(accent = SuccessGreen, size = 32.dp, cornerRadius = 10.dp) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "Privacy: Aapki API keys sirf is phone mein rehti hain. Awaz ya text sirf tab selected AI provider (Gemini ya Groq) ko jata hai jab AI jawab chahiye ho.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavyMid,
            title = { Text("History saaf karein?", color = TextPrimary) },
            text = { Text("Saari command history delete ho jayegi.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearDialog = false
                }) {
                    Text("Haan, clear karo", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showNewNoteDialog || noteDialogTarget != null) {
        var title by remember { mutableStateOf(noteDialogTarget?.title ?: "") }
        var content by remember { mutableStateOf(noteDialogTarget?.content ?: "") }
        AlertDialog(
            onDismissRequest = {
                showNewNoteDialog = false
                noteDialogTarget = null
            },
            containerColor = NavyMid,
            title = {
                Text(
                    if (noteDialogTarget != null) "Note edit karo" else "Nayi Yaad-dasht",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        minLines = 2,
                        label = { Text("Detail") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveNote(title, content, noteDialogTarget?.id)
                    showNewNoteDialog = false
                    noteDialogTarget = null
                }) {
                    Text("Save", color = palette.accentStart, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNewNoteDialog = false
                    noteDialogTarget = null
                }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showImportDialog) {
        var raw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = NavyMid,
            title = { Text("Backup Restore", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    minLines = 4,
                    label = { Text("Backup JSON paste karo") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = onImportBackup(raw)
                    statusBanner = if (res.isSuccess) "Backup restore ho gaya!" else "Invalid JSON backup."
                    showImportDialog = false
                }) {
                    Text("Restore", color = palette.accentStart, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(12.dp),
        glowColor = accent,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassIconBadge(accent = accent, size = 30.dp, cornerRadius = 10.dp) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
