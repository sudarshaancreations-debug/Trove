package com.example.ui.screens.taste

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DietaryPreference
import com.example.data.model.TasteNotificationItem
import com.example.data.model.TasteTwinSummary
import com.example.data.model.TasteUnlockProgress
import com.example.data.model.TasteUserProfilePrefs
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.shareTextExport
import com.example.ui.theme.LocalTroveColors

/**
 * Clink-style Profile Hero Card displayed at the top of the Palate/Profile tab:
 * - @handle · City · Bio · Instagram link
 * - RANK (🔒 until unlocked) | PLACES | DISHES
 * - followers · following · Edit profile · Share my QR · Settings
 * - Fav Go-To Dish & Place spotlight card
 */
@Composable
fun TasteProfileHeroCard(
    displayName: String,
    profilePrefs: TasteUserProfilePrefs,
    unlockProgress: TasteUnlockProgress,
    followersCount: Int,
    followingCount: Int,
    onEditProfile: () -> Unit,
    onShareQr: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tc = LocalTroveColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PorcelainCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("taste_profile_hero_card"),
            containerColor = tc.surface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(tc.accentPrimary)
                    ) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "F",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = displayName.ifBlank { "Foodie" },
                                style = MaterialTheme.typography.titleLarge,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profilePrefs.isPrivateAccount) {
                                Icon(Icons.Filled.Lock, contentDescription = "Private account", tint = tc.inkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "@${profilePrefs.handle.removePrefix("@")} · ${profilePrefs.selectedCity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                        if (profilePrefs.instagramHandle.isNotBlank()) {
                            Text(
                                text = "IG: @${profilePrefs.instagramHandle.removePrefix("@")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(tc.card)
                        .testTag("taste_profile_settings_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Taste Club settings & FAQs", tint = tc.inkPrimary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            if (profilePrefs.bio.isNotBlank()) {
                Text(
                    text = profilePrefs.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkPrimary
                )
            } else {
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onEditProfile)
                ) {
                    Text(
                        text = "+ Add a bio",
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.inkMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            // RANK (🔒 or Unlocked) | PLACES | DISHES
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tc.card)
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (unlockProgress.rankScoreUnlocked) {
                        Text(
                            text = "#1",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = "Rank score locked until ${unlockProgress.rankScoreTarget} spots", tint = tc.inkMuted, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = if (unlockProgress.rankScoreUnlocked) "RANKED" else "RANK (${unlockProgress.rankedSpotsCount}/${unlockProgress.rankScoreTarget})",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${unlockProgress.rankedSpotsCount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("PLACES", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${unlockProgress.totalDishesCount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("DISHES", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$followersCount followers · $followingCount following",
                    style = MaterialTheme.typography.labelMedium,
                    color = tc.inkMuted
                )
                StatusPill(
                    text = profilePrefs.dietaryPreference.shortLabel,
                    backgroundColor = tc.lemonSoft,
                    contentColor = tc.inkPrimary
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditProfile,
                    border = BorderStroke(1.dp, tc.border),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("taste_edit_profile_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit profile", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onShareQr,
                    border = BorderStroke(1.dp, tc.accentPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("taste_share_qr_button")
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share my QR", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // FAV GO-TO DISH & PLACE spotlight card
        Surface(
            color = tc.accentSoft,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onEditProfile)
                .testTag("fav_goto_dish_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tc.lemon)
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = tc.lemonInk, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "FAV GO-TO DISH & PLACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (profilePrefs.favGoToPlace.isNotBlank() || profilePrefs.favGoToDish.isNotBlank()) {
                            Text(
                                text = listOf(profilePrefs.favGoToDish, profilePrefs.favGoToPlace)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" at "),
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Add your fav go-to place",
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "The one order that according to you is a must have",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                }
                Icon(Icons.Filled.Edit, contentDescription = "Edit fav go-to dish", tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTasteProfileDialog(
    initial: TasteUserProfilePrefs,
    onSave: (TasteUserProfilePrefs) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    var handle by remember { mutableStateOf(initial.handle) }
    var bio by remember { mutableStateOf(initial.bio) }
    var igHandle by remember { mutableStateOf(initial.instagramHandle) }
    var favPlace by remember { mutableStateOf(initial.favGoToPlace) }
    var favDish by remember { mutableStateOf(initial.favGoToDish) }
    var dietary by remember { mutableStateOf(initial.dietaryPreference) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Foodie Profile",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = tc.inkMuted)
                    }
                }

                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.replace(" ", "_").take(32) },
                    label = { Text("Handle (@username)") },
                    prefix = { Text("@") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_handle_input")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(160) },
                    label = { Text("Bio") },
                    placeholder = { Text("Chasing crispy benne dosas & late-night dum biryani") },
                    minLines = 2,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = igHandle,
                    onValueChange = { igHandle = it.removePrefix("@").take(32) },
                    label = { Text("Instagram Handle (optional)") },
                    prefix = { Text("@") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Fav Go-To Dish & Place",
                    style = MaterialTheme.typography.titleSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = favPlace,
                    onValueChange = { favPlace = it.take(80) },
                    label = { Text("Go-To Place") },
                    placeholder = { Text("e.g., CTR Shri Sagar / Hotel Shadab") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_fav_place_input")
                )
                OutlinedTextField(
                    value = favDish,
                    onValueChange = { favDish = it.take(80) },
                    label = { Text("Must-Have Order") },
                    placeholder = { Text("e.g., Benne Masala Dosa / Mutton Dum Biryani") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_fav_dish_input")
                )

                Text(
                    text = "Dietary Preference",
                    style = MaterialTheme.typography.titleSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DietaryPreference.entries.forEach { pref ->
                        val active = dietary == pref
                        Surface(
                            color = if (active) tc.accentPrimary else tc.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { dietary = pref }
                        ) {
                            Text(
                                text = pref.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                ElectricLemonButton(
                    text = "Save Profile",
                    icon = Icons.Filled.Check,
                    onClick = {
                        onSave(
                            initial.copy(
                                handle = handle.trim().removePrefix("@").ifBlank { initial.handle },
                                bio = bio.trim(),
                                instagramHandle = igHandle.trim().removePrefix("@"),
                                favGoToPlace = favPlace.trim(),
                                favGoToDish = favDish.trim(),
                                dietaryPreference = dietary
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_taste_profile_button")
                )
            }
        }
    }
}

/**
 * Custom Canvas QR Code dialog ("Share my QR") + invite share sheet.
 */
@Composable
fun ShareProfileQrDialog(
    displayName: String,
    profilePrefs: TasteUserProfilePrefs,
    rankedCount: Int,
    onInviteShared: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val cleanHandle = profilePrefs.handle.removePrefix("@").ifBlank { "saveyo_foodie" }
    val shareLink = "https://saveyo.tasteclub/foodie/$cleanHandle"
    val shareMessage = buildString {
        appendLine("Follow my unfiltered food trail on Saveyo Taste Club (@$cleanHandle):")
        appendLine(shareLink)
        if (profilePrefs.favGoToPlace.isNotBlank()) {
            appendLine("My go-to order: ${profilePrefs.favGoToDish.ifBlank { "House special" }} at ${profilePrefs.favGoToPlace}")
        }
        append("No stars, no paid placements — just honest food thoughts in ${profilePrefs.selectedCity}.")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = "FOOD TRAIL QR", backgroundColor = tc.lemon, contentColor = tc.lemonInk)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close QR", tint = tc.inkMuted)
                    }
                }

                Text(
                    text = displayName.ifBlank { "Foodie" },
                    style = MaterialTheme.typography.titleLarge,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "@$cleanHandle · ${profilePrefs.selectedCity} · $rankedCount ranked spots",
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )

                // Deterministic stylized QR matrix
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(2.dp, tc.accentPrimary),
                    modifier = Modifier.size(204.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                        DeterministicQrCanvas(
                            seed = shareLink,
                            darkColor = Color(0xFF1D132A),
                            accentColor = Color(0xFF5D2F9E),
                            modifier = Modifier.size(174.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Taste Club Handle", "@$cleanHandle · $shareLink"))
                        },
                        border = BorderStroke(1.dp, tc.border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Link", color = tc.inkPrimary)
                    }
                    ElectricLemonButton(
                        text = "Share Trail",
                        icon = Icons.Filled.Share,
                        onClick = {
                            onInviteShared()
                            shareTextExport(context, "Follow my food trail", shareMessage)
                        },
                        modifier = Modifier.weight(1f).testTag("qr_share_trail_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun DeterministicQrCanvas(
    seed: String,
    darkColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val gridSize = 21
    val matrix = remember(seed) {
        val hash = seed.hashCode().toLong()
        Array(gridSize) { r ->
            BooleanArray(gridSize) { c ->
                val inTopLeft = r < 7 && c < 7
                val inTopRight = r < 7 && c >= gridSize - 7
                val inBottomLeft = r >= gridSize - 7 && c < 7
                when {
                    inTopLeft || inTopRight || inBottomLeft -> {
                        val lr = if (r >= gridSize - 7) r - (gridSize - 7) else r
                        val lc = if (c >= gridSize - 7) c - (gridSize - 7) else c
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    r == 6 || c == 6 -> (r + c) % 2 == 0
                    else -> {
                        val bitSeed = (hash * 31L + r * 73L + c * 137L) xor (seed[(r * gridSize + c) % seed.length].code.toLong() * 19L)
                        (bitSeed and 3L) != 0L && ((r + c + (bitSeed.toInt() and 7)) % 2 == 0)
                    }
                }
            }
        }
    }
    Canvas(modifier = modifier) {
        val cell = size.width / gridSize.toFloat()
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (matrix[r][c]) {
                    val isFinderCore = (r in 2..4 && c in 2..4) ||
                        (r in 2..4 && c in (gridSize - 5)..(gridSize - 3)) ||
                        (r in (gridSize - 5)..(gridSize - 3) && c in 2..4)
                    drawRect(
                        color = if (isFinderCore) accentColor else darkColor,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.92f, cell * 0.92f)
                    )
                }
            }
        }
    }
}

/**
 * Clink-style Notifications Inbox + Suggested Foodies + dark CTA card with `+ Rank a place`.
 */
@Composable
fun TasteNotificationsDialog(
    notifications: List<TasteNotificationItem>,
    suggestedTwins: List<TasteTwinSummary>,
    followedUids: Set<String>,
    onToggleFollow: (String, String) -> Unit,
    onOpenFoodieProfile: (String, String) -> Unit,
    onRankPlace: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 660.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Notifications",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close notifications", tint = tc.inkMuted)
                    }
                }

                if (notifications.isEmpty()) {
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No new clinks or replies yet. Share a take to the Taste Feed to spark conversations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    notifications.forEach { item ->
                        Surface(
                            color = tc.card,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, tc.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = item.targetUid != null) {
                                    if (item.targetUid != null && item.targetName != null) {
                                        onDismiss()
                                        onOpenFoodieProfile(item.targetUid, item.targetName)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.Bold)
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
                                }
                                Spacer(Modifier.width(8.dp))
                                StatusPill(text = item.badge, backgroundColor = tc.lemonSoft, contentColor = tc.inkPrimary)
                            }
                        }
                    }
                }

                if (suggestedTwins.isNotEmpty()) {
                    Text(
                        text = "Suggested Foodies",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    suggestedTwins.take(3).forEach { twin ->
                        val isFollowing = twin.userId in followedUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tc.card)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(twin.authorName, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.Bold)
                                Text("${twin.overallMatchPercent}% palate match · ${twin.city}", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                            }
                            TextButton(onClick = { onToggleFollow(twin.userId, twin.authorName) }) {
                                Text(if (isFollowing) "Following" else "Follow", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Editorial CTA card
                Surface(
                    color = tc.accentPrimary,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Keep your food trail alive",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rank where you ate last to sharpen Taste Matches and unlock 0–10 derived scores.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        ElectricLemonButton(
                            text = "Rank a place",
                            icon = Icons.Filled.Add,
                            onClick = {
                                onDismiss()
                                onRankPlace()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Find Friends & Ticket-style Invite Friends Dialog.
 */
@Composable
fun FindFriendsInviteDialog(
    twins: List<TasteTwinSummary>,
    followedUids: Set<String>,
    handle: String,
    city: String,
    onToggleFollow: (String, String) -> Unit,
    onOpenFoodieProfile: (String, String) -> Unit,
    onInviteShared: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(twins, query) {
        if (query.isBlank()) twins
        else twins.filter {
            it.authorName.contains(query, ignoreCase = true) ||
                it.handle.contains(query, ignoreCase = true) ||
                it.city.contains(query, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 650.dp)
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
                    Text(
                        text = "Find & Invite Friends",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = tc.inkMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search by name, @handle, or city") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = tc.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("find_friends_search_input")
                )

                // Ticket-style invite card
                Surface(
                    color = tc.lemonSoft,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, tc.accentPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Have friends with good taste?",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Invite 1 friend to unlock Taste Twins and compare Biryani, Dosa & Café rankings without star-rating noise.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkPrimary
                        )
                        ElectricLemonButton(
                            text = "Invite friends",
                            icon = Icons.Filled.Share,
                            onClick = {
                                onInviteShared()
                                shareTextExport(
                                    context,
                                    "Invite to Saveyo Taste Club",
                                    "Join me (@${handle.removePrefix("@")}) on Saveyo Taste Club — rank restaurants in $city with quick this-or-that picks instead of fake 4.2-star reviews!"
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("invite_friends_cta_button")
                        )
                    }
                }

                Text(
                    text = "SUGGESTED FOR YOU",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    fontWeight = FontWeight.Bold
                )
                filtered.forEach { twin ->
                    val isFollowing = twin.userId in followedUids
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tc.card)
                            .clickable {
                                onDismiss()
                                onOpenFoodieProfile(twin.userId, twin.authorName)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(twin.authorName, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.Bold)
                            Text("${twin.handle} · ${twin.overallMatchPercent}% match · ${twin.city}", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                        }
                        Surface(
                            color = if (isFollowing) tc.accentSoft else tc.accentPrimary,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleFollow(twin.userId, twin.authorName) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (!isFollowing) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFollowing) tc.accentPrimary else MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clink-style Settings & Tabbed Help Center (Privacy | Terms | FAQ) + Private Account + Blocked Users.
 */
@Composable
fun TasteSettingsAndTrustDialog(
    displayName: String,
    profilePrefs: TasteUserProfilePrefs,
    wantToGoCount: Int,
    onEditProfile: () -> Unit,
    onOpenWantToGo: () -> Unit,
    onTogglePrivateAccount: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    var showTrustCenter by remember { mutableStateOf(false) }
    var trustTab by remember { mutableIntStateOf(2) } // 0=Privacy, 1=Terms, 2=FAQ
    var expandedFaqIdx by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 690.dp)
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
                    Text(
                        text = if (showTrustCenter) "Help & Trust Center" else "Taste Club Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close settings", tint = tc.inkMuted)
                    }
                }

                if (!showTrustCenter) {
                    // Profile row
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onDismiss()
                                onEditProfile()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(displayName.ifBlank { "Foodie" }, style = MaterialTheme.typography.titleMedium, color = tc.inkPrimary, fontWeight = FontWeight.Bold)
                                Text("Edit profile · @${profilePrefs.handle.removePrefix("@")}", style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
                            }
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = tc.accentPrimary)
                        }
                    }

                    Text("ACCOUNT", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted, fontWeight = FontWeight.Bold)

                    // Want to go places
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onDismiss()
                                onOpenWantToGo()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Bookmark, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Want to go places", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            StatusPill(text = "$wantToGoCount", backgroundColor = tc.accentSoft, contentColor = tc.accentPrimary)
                        }
                    }

                    // Private account toggle
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Private account", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                                    Text("Keep new ranks private unless you share them", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                                }
                            }
                            Switch(
                                checked = profilePrefs.isPrivateAccount,
                                onCheckedChange = onTogglePrivateAccount,
                                colors = SwitchDefaults.colors(checkedTrackColor = tc.accentPrimary),
                                modifier = Modifier.testTag("settings_private_account_switch")
                            )
                        }
                    }

                    // Blocked users list
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Block, contentDescription = null, tint = tc.alert, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Blocked users (${profilePrefs.blockedUsers.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (profilePrefs.blockedUsers.isEmpty()) {
                                Text(
                                    text = "No blocked accounts. You can block any user from their foodie profile.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                            } else {
                                profilePrefs.blockedUsers.forEach { (uid, name) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(name, style = MaterialTheme.typography.bodyMedium, color = tc.inkPrimary)
                                        TextButton(onClick = { onUnblockUser(uid) }) {
                                            Text("Unblock", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text("SUPPORT & TRUST", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted, fontWeight = FontWeight.Bold)

                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                trustTab = 2
                                showTrustCenter = true
                            }
                            .testTag("settings_open_faq_button")
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("FAQs · How Ranking & Taste Match Work", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Verdicts, this-or-that, 0–10 unlocks, delivery imports", style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
                            }
                        }
                    }

                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                trustTab = 0
                                showTrustCenter = true
                            }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Privacy Policy & Terms · Bangalore & Hyderabad", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    // Tabbed Help Center: Privacy | Terms | FAQ
                    TextButton(
                        onClick = { showTrustCenter = false },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("<- Back to Settings", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(tc.card)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Privacy", "Terms", "FAQ").forEachIndexed { idx, label ->
                            val active = trustTab == idx
                            Surface(
                                color = if (active) tc.accentPrimary else Color.Transparent,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { trustTab = idx }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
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

                    when (trustTab) {
                        0 -> {
                            TrustInfoBlock(
                                title = "Your food trail belongs to you",
                                body = "Only spots where you explicitly toggle \"Share to Taste Feed\" appear to other foodies. Private accounts keep your personal ranks and Want-to-Try lists strictly to yourself. Screenshots or pasted order text from Swiggy, Zomato, Toing, or Ownly are only parsed to extract restaurant names and dishes—never used for ad targeting."
                            )
                            TrustInfoBlock(
                                title = "Zero-permission media & optional GPS",
                                body = "Dish photos and order screenshots use the zero-permission Android Photo Picker. Location is optional—you can pick any Bangalore or Hyderabad neighborhood manually anytime."
                            )
                        }
                        1 -> {
                            TrustInfoBlock(
                                title = "Trust Principles: A Mirror, Never a Megaphone",
                                body = "No paid placements. No sponsored rankings. No fake or bought reviews. Rankings reflect real meals logged through verdicts and head-to-head this-or-that comparisons across Bangalore and Hyderabad."
                            )
                            TrustInfoBlock(
                                title = "Respectful Community",
                                body = "Share honest, unfiltered takes about the food and experience. You can block any account at any time from their foodie profile."
                            )
                        }
                        else -> {
                            val faqs = listOf(
                                "Why verdicts instead of star ratings?" to
                                    "Generic 4.2-star averages flatten every restaurant together. Logging how the meal actually felt (Loved It, It Was Fine, Not For Me) plus quick this-or-that picks produces an honest personal order.",
                                "What is the this-or-that comparison?" to
                                    "When you log a spot you've been to, we compare it against spots you already ranked in the same tier. Two or three quick taps place it in the exact right rank.",
                                "What does the 0 to 10 score mean, and why is it locked?" to
                                    "You never type a number manually. Once you rank 5+ places, we unlock your derived 0–10 rank score computed strictly from your verdicts and head-to-head matchups.",
                                "What is a Taste Twin, and why is my match different for Dosa vs Cafés?" to
                                    "Taste Twins are foodies whose rankings align closely with yours. Because someone might share your love for crispy Malleshwaram dosas but differ on coffee, we compute separate match % per dish category!",
                                "How do Swiggy, Zomato, Toing & Ownly imports work?" to
                                    "Tap Import on your Taste Club screen, choose Swiggy, Zomato, Toing, or Ownly, and paste order text or attach an order history screenshot. AI extracts every restaurant and dish so you can save or rank them in seconds."
                            )
                            faqs.forEachIndexed { idx, (q, a) ->
                                val expanded = expandedFaqIdx == idx
                                Surface(
                                    color = tc.card,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { expandedFaqIdx = if (expanded) -1 else idx }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = q,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = tc.inkPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = tc.inkMuted
                                            )
                                        }
                                        AnimatedVisibility(visible = expanded) {
                                            Column {
                                                Spacer(Modifier.height(6.dp))
                                                HorizontalDivider(color = tc.border)
                                                Spacer(Modifier.height(6.dp))
                                                Text(text = a, style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustInfoBlock(title: String, body: String) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.card,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
        }
    }
}
