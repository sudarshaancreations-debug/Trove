package com.example.ui.screens.taste

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DeliveryImportPlatform
import com.example.data.model.ImportedFoodSpotDraft
import com.example.data.model.SavedImportChannel
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState

/**
 * Multi-channel importer supporting:
 * - Instagram Reels (2-step walkthrough + Open Instagram + caption/screenshot)
 * - Google Maps saved list URL / pasted text
 * - Copy/paste bulk list from WhatsApp/Notes
 * - Delivery order history & screenshots from Swiggy, Zomato, Toing, and Ownly
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveFromImporterDialog(
    initialChannel: SavedImportChannel = SavedImportChannel.INSTAGRAM,
    defaultCity: String,
    currency: String,
    importAiState: AiTaskState<List<ImportedFoodSpotDraft>>,
    onExtractWithAi: (rawInput: String, sourcePlatform: String, bitmap: Bitmap?) -> Unit,
    onSaveSelected: (drafts: List<ImportedFoodSpotDraft>, asBeen: Boolean, listTitle: String?) -> Unit,
    onClearImportState: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var activeChannel by remember { mutableStateOf(initialChannel) }
    var rawText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var saveAsBeen by remember {
        mutableStateOf(
            initialChannel in setOf(
                SavedImportChannel.SWIGGY,
                SavedImportChannel.ZOMATO,
                SavedImportChannel.TOING,
                SavedImportChannel.OWNLY
            )
        )
    }
    var createListName by remember { mutableStateOf("") }

    val selectedIndices = remember(importAiState) {
        mutableStateListOf<Int>().apply {
            if (importAiState is AiTaskState.Success) {
                addAll(importAiState.data.indices)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedBitmap = decodeSafeBitmap(context, uri)
        }
    }

    val matchingDeliveryPlatform = remember(activeChannel) {
        DeliveryImportPlatform.entries.firstOrNull { it.key == activeChannel.key }
    }

    Dialog(
        onDismissRequest = {
            onClearImportState()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add to your Saved list",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Import from Reels, Maps, WhatsApp lists, or Swiggy · Zomato · Toing · Ownly",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            onClearImportState()
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close importer", tint = tc.inkMuted)
                    }
                }

                // Channel selector pills (3 Saved Channels + 4 Delivery Apps)
                Text(
                    text = "SAVE FROM",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SavedImportChannel.INSTAGRAM,
                        SavedImportChannel.GOOGLE_MAPS,
                        SavedImportChannel.PASTE_LIST
                    ).forEach { channel ->
                        ImportChannelChip(
                            channel = channel,
                            selected = activeChannel == channel,
                            onClick = {
                                activeChannel = channel
                                saveAsBeen = false
                                onClearImportState()
                            }
                        )
                    }
                }

                Text(
                    text = "PULL DELIVERY ORDER HISTORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SavedImportChannel.SWIGGY,
                        SavedImportChannel.ZOMATO,
                        SavedImportChannel.TOING,
                        SavedImportChannel.OWNLY
                    ).forEach { channel ->
                        ImportChannelChip(
                            channel = channel,
                            selected = activeChannel == channel,
                            onClick = {
                                activeChannel = channel
                                saveAsBeen = true
                                onClearImportState()
                            }
                        )
                    }
                }

                HorizontalDivider(color = tc.border)

                // Contextual walkthrough card per channel
                when (activeChannel) {
                    SavedImportChannel.INSTAGRAM -> {
                        Surface(
                            color = tc.accentSoft,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Share a Reel straight to Saveyo",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.accentPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(text = "2 STEPS", backgroundColor = tc.lemon, contentColor = tc.lemonInk)
                                }
                                Text(
                                    text = "1. On any food Reel or post, tap Share -> select Saveyo from Android's share sheet.\n2. Or paste the caption / pick a screenshot below to extract every restaurant mentioned.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkPrimary
                                )
                                OutlinedButton(
                                    onClick = { launchPackageOrUrl(context, "com.instagram.android", "https://www.instagram.com/") },
                                    border = BorderStroke(1.dp, tc.accentPrimary),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("importer_open_instagram_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Instagram", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    SavedImportChannel.GOOGLE_MAPS -> {
                        Surface(
                            color = tc.card,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, tc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Import Google Maps Saved Places",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Paste your public Google Maps list link, copied restaurant names, or upload a screenshot of your Maps saved list.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                                TextButton(
                                    onClick = { launchPackageOrUrl(context, "com.google.android.apps.maps", "https://maps.google.com") },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open Google Maps", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    SavedImportChannel.PASTE_LIST -> {
                        Surface(
                            color = tc.card,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, tc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Bulk Copy / Paste from WhatsApp or Notes",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Paste any messy list of recommendations (e.g., \"CTR Malleshwaram for benne dosa, Shadab Charminar biryani, Roastery Banjara Hills\") and AI splits each spot cleanly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                            }
                        }
                    }

                    else -> {
                        val platform = matchingDeliveryPlatform ?: DeliveryImportPlatform.SWIGGY
                        Surface(
                            color = tc.lemonSoft,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Import from ${platform.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(text = "ORDER HISTORY", backgroundColor = tc.accentPrimary, contentColor = MaterialTheme.colorScheme.onPrimary)
                                }
                                Text(
                                    text = platform.pasteHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { launchPackageOrUrl(context, platform.packageName, platform.fallbackUrl) },
                                        border = BorderStroke(1.dp, tc.accentPrimary),
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("importer_open_${platform.key.lowercase()}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Open ${platform.label}", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Text input box
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = {
                        Text(
                            when (activeChannel) {
                                SavedImportChannel.INSTAGRAM -> "Paste Reel caption / restaurant names"
                                SavedImportChannel.GOOGLE_MAPS -> "Paste Maps link or place names"
                                SavedImportChannel.PASTE_LIST -> "Paste your restaurant list"
                                else -> "Paste ${activeChannel.label} order text / receipt"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (activeChannel) {
                                SavedImportChannel.SWIGGY, SavedImportChannel.ZOMATO, SavedImportChannel.TOING, SavedImportChannel.OWNLY ->
                                    "e.g., Meghana Foods Jayanagar - Boneless Chicken Biryani Rs 340\nVidyarthi Bhavan - Masala Dosa Rs 180"
                                else -> "e.g., 1. Toit Indiranagar\n2. Cafe Niloufer Banjara Hills - Irani Chai\n3. CTR Malleshwaram"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("importer_raw_text_input")
                )

                // Optional screenshot picker (zero storage permission Android Photo Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, tc.border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("importer_pick_screenshot_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (pickedBitmap != null) "Screenshot Attached ✓" else "Attach Order / List Screenshot",
                            color = tc.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pickedBitmap != null) {
                        IconButton(onClick = { pickedBitmap = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear screenshot", tint = tc.alert)
                        }
                    }
                }

                // Extract button
                ElectricLemonButton(
                    text = "Extract Places with AI",
                    icon = Icons.Filled.AutoAwesome,
                    enabled = (rawText.isNotBlank() || pickedBitmap != null) && importAiState !is AiTaskState.Loading,
                    onClick = {
                        onExtractWithAi(rawText.trim(), activeChannel.label, pickedBitmap)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("importer_extract_button")
                )

                // Extraction state UI
                when (importAiState) {
                    is AiTaskState.Idle -> Unit
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(color = tc.accentPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Reading ${activeChannel.label} places & dishes with Gemini AI...",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                    is AiTaskState.Error -> {
                        Surface(
                            color = tc.alertSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = importAiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.alert,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AiTaskState.Success -> {
                        val drafts = importAiState.data
                        HorizontalDivider(color = tc.border)
                        Text(
                            text = "Found ${drafts.size} ${if (drafts.size == 1) "place" else "places"} (${selectedIndices.size} selected)",
                            style = MaterialTheme.typography.titleSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        // Save destination toggle: Want to Try vs Been
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(false to "Save to Want to Try", true to "Log as Been").forEach { (isBeenOption, label) ->
                                val active = saveAsBeen == isBeenOption
                                Surface(
                                    color = if (active) tc.accentPrimary else tc.card,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { saveAsBeen = isBeenOption }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Optional new collection title
                        OutlinedTextField(
                            value = createListName,
                            onValueChange = { createListName = it },
                            label = { Text("Also group into a Saved Collection (optional)") },
                            placeholder = { Text("e.g., My ${activeChannel.label} Gems") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tc.accentPrimary,
                                unfocusedBorderColor = tc.border,
                                focusedTextColor = tc.inkPrimary,
                                unfocusedTextColor = tc.inkPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            drafts.forEachIndexed { idx, draft ->
                                val checked = idx in selectedIndices
                                Surface(
                                    color = if (checked) tc.accentSoft else tc.card,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (checked) tc.accentPrimary else tc.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                if (isChecked && idx !in selectedIndices) selectedIndices.add(idx)
                                                else if (!isChecked) selectedIndices.remove(idx)
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = tc.accentPrimary)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = draft.restaurantName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = tc.inkPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = buildString {
                                                    append(draft.cuisine)
                                                    if (draft.neighborhood.isNotBlank()) append(" · ${draft.neighborhood}")
                                                    append(" · ${draft.city}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tc.inkMuted
                                            )
                                            if (draft.signatureDishes.isNotEmpty()) {
                                                Text(
                                                    text = "Dishes: ${draft.signatureDishes.joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tc.accentPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ElectricLemonButton(
                            text = "Import ${selectedIndices.size} Selected ${if (selectedIndices.size == 1) "Place" else "Places"}",
                            icon = Icons.Filled.Check,
                            enabled = selectedIndices.isNotEmpty(),
                            onClick = {
                                val chosen = selectedIndices.sorted().mapNotNull { drafts.getOrNull(it) }
                                onSaveSelected(chosen, saveAsBeen, createListName.trim().ifBlank { null })
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("importer_save_selected_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportChannelChip(
    channel: SavedImportChannel,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tc = LocalTroveColors.current
    val icon = when (channel) {
        SavedImportChannel.INSTAGRAM -> Icons.Filled.Movie
        SavedImportChannel.GOOGLE_MAPS -> Icons.Filled.Map
        SavedImportChannel.PASTE_LIST -> Icons.Filled.ContentPaste
        else -> Icons.Filled.DeliveryDining
    }
    Surface(
        color = if (selected) tc.accentPrimary else tc.card,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (selected) tc.accentPrimary else tc.border),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("import_channel_${channel.key.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else tc.accentPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = channel.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun launchPackageOrUrl(context: Context, packageName: String, fallbackUrl: String) {
    try {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return
        }
    } catch (_: Exception) {
    }
    try {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(webIntent)
    } catch (_: Exception) {
    }
}

@Suppress("DEPRECATION")
private fun decodeSafeBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxDim = 1280
        val scale = minOf(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
        if (scale < 1f) {
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
    } catch (_: Exception) {
        null
    }
}
