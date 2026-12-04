package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.AiAnalysisDraft
import com.example.data.model.ContentSourceType
import com.example.data.model.CoreCategory
import com.example.data.model.SavedContentItem
import com.example.data.model.UserCollection
import com.example.data.repository.AttachedBinaryFile
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.adaptive.AmberEstimate
import com.example.ui.theme.adaptive.AmberSoft
import com.example.ui.theme.adaptive.DeepPlum
import com.example.ui.theme.adaptive.ElectricLemon
import com.example.ui.theme.adaptive.HeatherSoft
import com.example.ui.theme.adaptive.MutedPlum
import com.example.ui.theme.adaptive.PorcelainBeige
import com.example.ui.theme.adaptive.PorcelainCard
import com.example.ui.theme.adaptive.PorcelainSurface
import com.example.ui.theme.adaptive.RoyalAmethyst
import com.example.ui.theme.adaptive.SandBorder
import com.example.ui.theme.adaptive.TerracottaAlert
import com.example.ui.theme.adaptive.TerracottaSoft
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TroveDashboardState

private data class ImportTileSpec(
    val sourceType: ContentSourceType,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddContentScreen(
    state: TroveDashboardState,
    analysisState: AiTaskState<AiAnalysisDraft>,
    incomingSharedUrl: String?,
    incomingSharedText: String?,
    incomingSharedImageUri: Uri?,
    incomingSharedFileUri: Uri?,
    incomingSharedFileMime: String?,
    onConsumeSharedIntent: () -> Unit,
    onAnalyze: (sourceType: String, url: String, rawText: String, bitmap: Bitmap?, attachedFile: AttachedBinaryFile?) -> Unit,
    onResetAnalysis: () -> Unit,
    onConfirmSave: (SavedContentItem) -> Unit
) {
    val context = LocalContext.current
    var selectedSource by remember { mutableStateOf(ContentSourceType.INSTAGRAM_REEL) }
    var urlInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedFile by remember { mutableStateOf<AttachedBinaryFile?>(null) }
    var attachmentHint by remember { mutableStateOf<String?>(null) }

    fun handlePickedFileUri(uri: Uri, fallbackMime: String, sourceHint: ContentSourceType) {
        val mime = context.contentResolver.getType(uri) ?: fallbackMime
        val fileName = queryDisplayName(context, uri) ?: "attachment"
        selectedSource = sourceHint
        when {
            mime.startsWith("text/") -> {
                val textBody = readSmallTextFile(context, uri)
                if (!textBody.isNullOrBlank()) {
                    notesInput = if (notesInput.isBlank()) textBody else "$notesInput\n\n$textBody"
                    attachmentHint = "Loaded text from $fileName"
                } else {
                    Toast.makeText(context, "Could not read text document", Toast.LENGTH_SHORT).show()
                }
            }
            mime.startsWith("video/") -> {
                val frame = extractVideoFrame(context, uri)
                if (frame != null) selectedBitmap = frame
                val loaded = readBinaryAttachment(context, uri, mime, fileName)
                if (loaded != null) {
                    attachedFile = loaded
                    attachmentHint = "Video ready (${loaded.bytes.size / 1024} KB)"
                } else {
                    attachedFile = null
                    attachmentHint = if (frame != null) {
                        "Video exceeds 12 MB inline cap — extracted keyframe for Gemini vision. Add caption for extra context."
                    } else {
                        "Video exceeds 12 MB — please paste caption or attach a screenshot."
                    }
                }
            }
            else -> {
                val loaded = readBinaryAttachment(context, uri, mime, fileName)
                if (loaded != null) {
                    attachedFile = loaded
                    attachmentHint = "Attached ${loaded.displayName} (${loaded.bytes.size / 1024} KB)"
                } else {
                    Toast.makeText(context, "File is over 12 MB or unreadable", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedBitmap = decodeScaledBitmap(context, uri)
            attachmentHint = null
            if (selectedSource == ContentSourceType.TEXT) {
                selectedSource = ContentSourceType.SCREENSHOT
            }
        }
    }

    // Zero-permission Android Video Picker
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handlePickedFileUri(uri, "video/mp4", ContentSourceType.VIDEO)
        }
    }

    // Document Picker (SAF — zero storage permissions)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            handlePickedFileUri(uri, "application/pdf", ContentSourceType.DOCUMENT)
        }
    }

    // Audio Voice File Picker (SAF — zero storage permissions)
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            handlePickedFileUri(uri, "audio/mpeg", ContentSourceType.VOICE_NOTE)
        }
    }

    // System Speech-to-Text Voice Capture (zero RECORD_AUDIO permission required)
    val voiceDictationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                notesInput = if (notesInput.isBlank()) spoken else "$notesInput\n$spoken"
                selectedSource = ContentSourceType.VOICE_NOTE
                attachmentHint = "Captured voice note transcript"
            }
        }
    }

    fun launchVoiceDictation() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your travel idea, recipe, expense, or note...")
        }
        try {
            voiceDictationLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Voice dictation unavailable on this device — you can attach an audio file or type below.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Populate fields when shared from Instagram / browser / gallery / files
    LaunchedEffect(incomingSharedUrl, incomingSharedText, incomingSharedImageUri, incomingSharedFileUri) {
        if (incomingSharedUrl != null || incomingSharedText != null || incomingSharedImageUri != null || incomingSharedFileUri != null) {
            if (!incomingSharedUrl.isNullOrBlank()) {
                urlInput = incomingSharedUrl
                selectedSource = if (incomingSharedUrl.contains("instagram.com/reel", ignoreCase = true)) {
                    ContentSourceType.INSTAGRAM_REEL
                } else if (incomingSharedUrl.contains("instagram.com", ignoreCase = true)) {
                    ContentSourceType.INSTAGRAM_POST
                } else {
                    ContentSourceType.LINK
                }
            }
            if (!incomingSharedText.isNullOrBlank()) {
                notesInput = incomingSharedText
            }
            if (incomingSharedImageUri != null) {
                selectedBitmap = decodeScaledBitmap(context, incomingSharedImageUri)
                selectedSource = ContentSourceType.SCREENSHOT
            }
            if (incomingSharedFileUri != null) {
                val mime = incomingSharedFileMime ?: "application/pdf"
                val src = when {
                    mime.startsWith("video/") -> ContentSourceType.VIDEO
                    mime.startsWith("audio/") -> ContentSourceType.VOICE_NOTE
                    else -> ContentSourceType.DOCUMENT
                }
                handlePickedFileUri(incomingSharedFileUri, mime, src)
            }
            onConsumeSharedIntent()
        }
    }

    val tiles = remember {
        listOf(
            ImportTileSpec(ContentSourceType.IMAGE, "Images", "Photos, screenshots", Icons.Filled.Image),
            ImportTileSpec(ContentSourceType.INSTAGRAM_REEL, "Reels & Videos", "Pick clip or paste link", Icons.Filled.PlayCircleOutline),
            ImportTileSpec(ContentSourceType.DOCUMENT, "Documents", "Pick PDF or text file", Icons.Filled.Description),
            ImportTileSpec(ContentSourceType.LINK, "Web & Posts", "Shared URLs, articles", Icons.Filled.Link),
            ImportTileSpec(ContentSourceType.VOICE_NOTE, "Voice Notes", "Speak or pick audio", Icons.Filled.GraphicEq),
            ImportTileSpec(ContentSourceType.TEXT, "Text / Notes", "Paste caption or type", Icons.Filled.Title)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Header matching user's Add screen design
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepPlum
                )
                Spacer(Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = RoyalAmethyst,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Import Content with AI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DeepPlum,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Share Instagram reels, screenshots, links or notes — Gemini extracts entities, budgets & collections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 2x3 Tile Input Source Selector Grid (matching reference)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tiles.chunked(2).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            val isSelected = selectedSource == tile.sourceType
                            Surface(
                                color = if (isSelected) HeatherSoft else PorcelainSurface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) RoyalAmethyst else SandBorder
                                ),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        selectedSource = tile.sourceType
                                        when (tile.sourceType) {
                                            ContentSourceType.IMAGE -> photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                            ContentSourceType.INSTAGRAM_REEL -> videoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                            ContentSourceType.DOCUMENT -> documentPickerLauncher.launch(
                                                arrayOf("application/pdf", "text/plain", "text/markdown")
                                            )
                                            ContentSourceType.VOICE_NOTE -> launchVoiceDictation()
                                            else -> Unit
                                        }
                                    }
                                    .testTag("add_tile_${tile.sourceType.key.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = tile.title,
                                        tint = if (isSelected) RoyalAmethyst else DeepPlum,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepPlum
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedPlum,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input Capture Card (URL + Caption/Notes + Screenshot Picker)
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Source Details (${selectedSource.label})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepPlum
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Instagram Reel / Post / Web URL (optional)") },
                    placeholder = { Text("https://instagram.com/reel/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalAmethyst,
                        unfocusedBorderColor = SandBorder,
                        focusedContainerColor = PorcelainCard,
                        unfocusedContainerColor = PorcelainCard
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_url_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("Caption, transcript, recipe, price or notes") },
                    placeholder = { Text("e.g., 3-day Coorg itinerary under ₹9,000, Abbey Falls, homestay + coffee estate...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalAmethyst,
                        unfocusedBorderColor = SandBorder,
                        focusedContainerColor = PorcelainCard,
                        unfocusedContainerColor = PorcelainCard
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_notes_input")
                )

                Spacer(Modifier.height(12.dp))

                // Multimodal Quick Attachment Row (Photo, Video, PDF, Voice/Audio)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, RoyalAmethyst),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_pick_image_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (selectedBitmap == null) "Screenshot" else "Change Image", color = RoyalAmethyst)
                    }
                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_pick_video_button")
                    ) {
                        Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, tint = DeepPlum, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Video", color = DeepPlum)
                    }
                    OutlinedButton(
                        onClick = {
                            documentPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "text/markdown"))
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_pick_doc_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = DeepPlum, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PDF/Doc", color = DeepPlum)
                    }
                    OutlinedButton(
                        onClick = { launchVoiceDictation() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_voice_dictate_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Speak", color = DeepPlum)
                    }
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_pick_audio_button")
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = DeepPlum, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Audio", color = DeepPlum)
                    }
                }

                // Attached Binary File Preview Chip
                if (attachedFile != null || !attachmentHint.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = HeatherSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoyalAmethyst.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachedFile?.displayName ?: "Media Status",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPlum
                                )
                                if (!attachmentHint.isNullOrBlank()) {
                                    Text(
                                        text = attachmentHint!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedPlum
                                    )
                                }
                            }
                            if (attachedFile != null) {
                                androidx.compose.material3.IconButton(
                                    onClick = {
                                        attachedFile = null
                                        attachmentHint = null
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove attached file", tint = TerracottaAlert, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                if (selectedBitmap != null) {
                    Spacer(Modifier.height(10.dp))
                    Box {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "Selected media preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Surface(
                            color = PorcelainSurface.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clickable { selectedBitmap = null }
                        ) {
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelSmall,
                                color = TerracottaAlert,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                ElectricLemonButton(
                    text = if (analysisState is AiTaskState.Loading) "Analyzing with Gemini..." else "Import & Organize",
                    onClick = {
                        onAnalyze(
                            selectedSource.key,
                            urlInput,
                            notesInput,
                            selectedBitmap,
                            attachedFile
                        )
                    },
                    enabled = analysisState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("add_analyze_button")
                )
            }
        }

        // AI Analysis Progress / Error / Editable Review & Confirmation
        when (analysisState) {
            is AiTaskState.Idle -> Unit

            is AiTaskState.Loading -> {
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = RoyalAmethyst,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Extracting entities, costs & collection...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPlum
                                )
                                Text(
                                    text = "Distinguishing verified details from AI estimates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        }
                    }
                }
            }

            is AiTaskState.Error -> {
                item {
                    PorcelainCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = TerracottaSoft
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = TerracottaAlert,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Analysis Failed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TerracottaAlert
                                )
                                Text(
                                    text = analysisState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepPlum
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onAnalyze(selectedSource.key, urlInput, notesInput, selectedBitmap, attachedFile)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry Analysis")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val fallbackCol = state.collections.firstOrNull()
                                            onConfirmSave(
                                                SavedContentItem(
                                                    title = notesInput.take(60).ifBlank { urlInput.ifBlank { attachedFile?.displayName ?: "Saved Link" } },
                                                    summary = notesInput.ifBlank { "Saved without AI analysis — retry anytime." },
                                                    sourceType = selectedSource.key,
                                                    sourceUrl = urlInput,
                                                    rawInputText = notesInput,
                                                    analysisStatus = "FAILED",
                                                    primaryCollectionId = fallbackCol?.id ?: "core_travel",
                                                    primaryCategory = fallbackCol?.categoryKey ?: CoreCategory.CUSTOM.key,
                                                    contentHash = FinancialEngine.computeContentHash(urlInput, notesInput)
                                                )
                                            )
                                            urlInput = ""
                                            notesInput = ""
                                            selectedBitmap = null
                                            attachedFile = null
                                            attachmentHint = null
                                        }
                                    ) {
                                        Text("Save Draft", color = DeepPlum)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is AiTaskState.Success -> {
                item {
                    EditableAnalysisReviewCard(
                        draft = analysisState.data,
                        collections = state.collections,
                        existingItems = state.savedItems,
                        currency = state.profile.currency,
                        onAttachScreenshot = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRetry = {
                            onAnalyze(selectedSource.key, urlInput, notesInput, selectedBitmap, attachedFile)
                        },
                        onDiscard = onResetAnalysis,
                        onConfirm = { finalItem ->
                            onConfirmSave(finalItem)
                            urlInput = ""
                            notesInput = ""
                            selectedBitmap = null
                            attachedFile = null
                            attachmentHint = null
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditableAnalysisReviewCard(
    draft: AiAnalysisDraft,
    collections: List<UserCollection>,
    existingItems: List<SavedContentItem>,
    currency: String,
    onAttachScreenshot: () -> Unit,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
    onConfirm: (SavedContentItem) -> Unit
) {
    val defaultCol = remember(draft, collections) {
        collections.firstOrNull { it.categoryKey == draft.recommendedCategory }
            ?: collections.firstOrNull()
    }
    var editedTitle by remember(draft) { mutableStateOf(draft.title) }
    var editedSummary by remember(draft) { mutableStateOf(draft.summary) }
    var editedCostText by remember(draft) {
        mutableStateOf(if (draft.estimatedCost > 0) draft.estimatedCost.toLong().toString() else "")
    }
    var editedLocation by remember(draft) { mutableStateOf(draft.locationName) }
    var editedMerchant by remember(draft) { mutableStateOf(draft.merchantName) }
    var editedTagsText by remember(draft) { mutableStateOf(draft.tags.joinToString(", ")) }
    var selectedCollectionId by remember(draft, defaultCol) {
        mutableStateOf(defaultCol?.id ?: "core_travel")
    }
    var selectedCategoryKey by remember(draft, defaultCol) {
        mutableStateOf(defaultCol?.categoryKey ?: draft.recommendedCategory)
    }

    val duplicateMatch = remember(existingItems, draft, editedTitle) {
        FinancialEngine.findPotentialDuplicate(
            existingItems = existingItems,
            sourceUrl = draft.sourceUrl,
            title = editedTitle,
            contentHash = draft.contentHash
        )
    }

    PorcelainCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = PorcelainSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Review & Confirm Extraction",
                style = MaterialTheme.typography.titleLarge,
                color = DeepPlum
            )
            VerificationBadge(verified = !draft.costIsEstimate && draft.analysisStatus == "ANALYZED")
        }

        // Content Access Limitation Warning (PRD 3.5)
        if (draft.analysisStatus == "LIMITED_ACCESS" || draft.accessLimitationNote.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = AmberSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Platform Access Limitation",
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberEstimate
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = draft.accessLimitationNote.ifBlank {
                            "This social platform restricts automated access. Your link is preserved without fabricating missing details. Attach a screenshot or paste the caption and retry."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlum
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onAttachScreenshot) {
                            Text("Add Screenshot", color = DeepPlum)
                        }
                        OutlinedButton(onClick = onRetry) {
                            Text("Retry AI", color = RoyalAmethyst)
                        }
                    }
                }
            }
        }

        // Duplicate Detection Warning (PRD 2.4)
        if (duplicateMatch != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = TerracottaSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Duplicate detected: You already saved \"${duplicateMatch.title}\". You can still edit & save if this is a new entry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TerracottaAlert,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = editedTitle,
            onValueChange = { editedTitle = it },
            label = { Text("Title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("review_title_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = editedSummary,
            onValueChange = { editedSummary = it },
            label = { Text("Summary") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = editedCostText,
                onValueChange = { editedCostText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Est. Cost ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = editedLocation,
                onValueChange = { editedLocation = it },
                label = { Text("Location") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = editedMerchant,
                onValueChange = { editedMerchant = it },
                label = { Text("Merchant / App") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = editedTagsText,
                onValueChange = { editedTagsText = it },
                label = { Text("Tags (comma)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        // Editable Collection Assignment (PRD 3.3 & 16)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Assign Collection",
            style = MaterialTheme.typography.titleSmall,
            color = DeepPlum
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            collections.forEach { col ->
                val selected = col.id == selectedCollectionId
                FilterChip(
                    selected = selected,
                    onClick = {
                        selectedCollectionId = col.id
                        selectedCategoryKey = col.categoryKey
                    },
                    label = { Text(col.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalAmethyst,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = PorcelainCard,
                        labelColor = DeepPlum
                    )
                )
            }
        }

        // Multi-Entity Recognition Preview (PRD 3.2)
        if (draft.entities.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Recognized Entities (${draft.entities.size})",
                style = MaterialTheme.typography.titleSmall,
                color = DeepPlum
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                draft.entities.forEach { entity ->
                    Surface(
                        color = PorcelainCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SandBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entity.name} (${entity.entityType})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepPlum
                                )
                                if (entity.detail.isNotBlank()) {
                                    Text(
                                        text = entity.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedPlum
                                    )
                                }
                            }
                            VerificationBadge(verified = entity.verified)
                        }
                    }
                }
            }
        }

        if (draft.missingInfoNotes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Missing / Unverified Notes:",
                style = MaterialTheme.typography.labelMedium,
                color = AmberEstimate
            )
            draft.missingInfoNotes.forEach { note ->
                Text(
                    text = "• $note",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDiscard,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f)
            ) {
                Text("Discard", color = MutedPlum)
            }
            Button(
                onClick = {
                    val parsedCost = editedCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val parsedTags = editedTagsText.split(",")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotBlank() }
                    onConfirm(
                        SavedContentItem(
                            title = editedTitle.ifBlank { draft.title },
                            summary = editedSummary,
                            sourceType = draft.sourceType,
                            sourceUrl = draft.sourceUrl,
                            rawInputText = draft.rawInputText,
                            analysisStatus = draft.analysisStatus,
                            accessLimitationNote = draft.accessLimitationNote,
                            primaryCollectionId = selectedCollectionId,
                            primaryCategory = selectedCategoryKey,
                            secondaryCategories = draft.secondaryCategories,
                            tags = parsedTags,
                            entities = draft.entities,
                            estimatedCost = parsedCost,
                            costIsEstimate = draft.costIsEstimate,
                            locationName = editedLocation,
                            merchantName = editedMerchant,
                            ottOrChannel = draft.ottOrChannel,
                            actionableSteps = draft.actionableSteps,
                            alternatives = draft.alternatives,
                            ingredients = draft.ingredients,
                            preparationSteps = draft.preparationSteps,
                            missingInfoNotes = draft.missingInfoNotes,
                            costBreakdown = draft.costBreakdown,
                            contentHash = draft.contentHash
                        )
                    )
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricLemon,
                    contentColor = LocalTroveColors.current.lemonInk
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("confirm_save_item_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm & Save", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        scaleBitmapToMax(raw, 1280)
    }.getOrNull()
}

private fun scaleBitmapToMax(raw: Bitmap, maxSide: Int): Bitmap {
    return if (raw.width > maxSide || raw.height > maxSide) {
        val ratio = maxSide.toFloat() / maxOf(raw.width, raw.height)
        Bitmap.createScaledBitmap(
            raw,
            (raw.width * ratio).toInt().coerceAtLeast(1),
            (raw.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else raw
}

private fun extractVideoFrame(context: Context, uri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        frame?.let { scaleBitmapToMax(it, 1024) }
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}

private fun readSmallTextFile(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
            reader.readText().take(6000)
        }
    }.getOrNull()
}

private fun readBinaryAttachment(
    context: Context,
    uri: Uri,
    mimeType: String,
    displayName: String
): AttachedBinaryFile? {
    val maxBytes = 12 * 1024 * 1024
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            if (bytes.isEmpty() || bytes.size > maxBytes) null
            else AttachedBinaryFile(bytes = bytes, mimeType = mimeType, displayName = displayName)
        }
    }.getOrNull()
}
