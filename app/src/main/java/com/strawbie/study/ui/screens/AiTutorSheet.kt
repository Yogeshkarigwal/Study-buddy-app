package com.strawbie.study.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.strawbie.study.data.db.ChatMessageEntity
import com.strawbie.study.ui.theme.LocalStrawbieColors
import java.io.File

@Composable
fun AiTutorSheetContent(
    messages: List<ChatMessageEntity>,
    isThinking: Boolean,
    isSpeaking: Boolean,
    hasGeminiKey: Boolean,
    memoryEnabled: Boolean,
    memoryCount: Int,
    onSendMessage: (text: String, attachmentUri: Uri?, attachmentLabel: String?, mimeType: String?) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearChat: () -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showAttachMenu by remember { mutableStateOf(false) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingLabel by remember { mutableStateOf<String?>(null) }
    var pendingMime by remember { mutableStateOf<String?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pendingUri = uri
            pendingLabel = "Photo attached"
            pendingMime = context.contentResolver.getType(uri) ?: "image/jpeg"
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingUri = uri
            pendingLabel = "PDF / Document"
            pendingMime = context.contentResolver.getType(uri) ?: "application/pdf"
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraTempUri != null) {
            pendingUri = cameraTempUri
            pendingLabel = "Camera snapshot"
            pendingMime = "image/jpeg"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "tutor_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            // Instant voice barge-in + send directly!
            onStopSpeaking()
            onSendMessage(spoken, pendingUri, pendingLabel, pendingMime)
            pendingUri = null
            pendingLabel = null
            pendingMime = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onStopSpeaking()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Focus Lab AI Tutor...")
            }
            runCatching { speechLauncher.launch(intent) }
        }
    }

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Study Tutor", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                Text(
                    text = buildString {
                        append(if (hasGeminiKey) "Gemini 2.5 Flash" else "Offline Commands")
                        append(" · Memory: ")
                        append(if (memoryEnabled) "$memoryCount notes" else "Off")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            if (isSpeaking) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onStopSpeaking() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop speaking", tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop Voice", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            IconButton(onClick = onClearChat) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat", tint = c.textSecondary)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.textPrimary)
            }
        }

        // Quick command pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                "Start a 25-minute timer",
                "Play music",
                "Add Review STM32 notes to my list",
                "Switch to Midnight Lab",
            ).forEach { cmd ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.chipFill,
                    border = BorderStroke(1.dp, c.borderGlass),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSendMessage(cmd, null, null, null) },
                ) {
                    Text(
                        text = cmd,
                        color = c.textPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Chat transcript
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 330.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.accentMuted,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Ask me anything — math, coding, STM32 circuits, or upload a homework photo/PDF with `+`. You can also speak commands like \"Start a 25-minute timer\" or \"Remember my exam is Friday\".\n\n(AI companion · not a real person)",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "USER"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isUser) c.accent else c.chipFill,
                        border = if (isUser) null else BorderStroke(1.dp, c.borderGlass),
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!msg.attachmentLabel.isNullOrBlank()) {
                                Text(
                                    text = "📎 ${msg.attachmentLabel}",
                                    fontSize = 10.sp,
                                    color = if (isUser) Color.White.copy(alpha = 0.85f) else c.accent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = msg.text,
                                fontSize = 13.sp,
                                color = if (isUser) Color.White else c.textPrimary,
                            )
                            if (!msg.toolActionLabel.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = c.accent.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "⚡ ${msg.toolActionLabel}",
                                        fontSize = 10.sp,
                                        color = c.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (isThinking) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                        Text("Thinking...", fontSize = 12.sp, color = c.textSecondary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Pending attachment chip
        if (pendingLabel != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = c.accentMuted,
                border = BorderStroke(1.dp, c.accent),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("📎 $pendingLabel", fontSize = 11.sp, color = c.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove attachment",
                        tint = c.textPrimary,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable {
                                pendingUri = null
                                pendingLabel = null
                                pendingMime = null
                            },
                    )
                }
            }
        }

        // Input bar (+ menu, text field, mic voice barge-in, send)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                IconButton(onClick = { showAttachMenu = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Attach photo or PDF", tint = c.textPrimary)
                }
                DropdownMenu(
                    expanded = showAttachMenu,
                    onDismissRequest = { showAttachMenu = false },
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                        text = { Text("Camera (Homework / Circuit)") },
                        onClick = {
                            showAttachMenu = false
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                val file = File(dir, "tutor_${System.currentTimeMillis()}.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                cameraTempUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                        text = { Text("Photo Gallery") },
                        onClick = {
                            showAttachMenu = false
                            galleryLauncher.launch("image/*")
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        text = { Text("PDF / Document") },
                        onClick = {
                            showAttachMenu = false
                            pdfLauncher.launch(arrayOf("application/pdf", "text/plain"))
                        },
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask or give a command...", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f),
            )

            // Voice Mic / Barge-in
            Surface(
                shape = CircleShape,
                color = c.chipFill,
                border = BorderStroke(1.dp, c.borderGlass),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        onStopSpeaking()
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Focus Lab AI Tutor...")
                            }
                            runCatching { speechLauncher.launch(intent) }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice tutor", tint = c.accent, modifier = Modifier.size(20.dp))
                }
            }

            Surface(
                shape = CircleShape,
                color = c.accent,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (inputText.isNotBlank() || pendingUri != null) {
                            onStopSpeaking()
                            onSendMessage(inputText, pendingUri, pendingLabel, pendingMime)
                            inputText = ""
                            pendingUri = null
                            pendingLabel = null
                            pendingMime = null
                        }
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
