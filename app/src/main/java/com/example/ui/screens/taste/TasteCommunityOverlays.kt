package com.example.ui.screens.taste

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.TastePhotoHelper
import com.example.data.domain.FinancialEngine
import com.example.data.domain.TasteRankEngine
import com.example.data.model.CLINK_LAUNCH_CITIES
import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CommunityTastePost
import com.example.data.model.FoodSpotRank
import com.example.data.model.TasteComment
import com.example.data.model.TasteSentimentTier
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import kotlinx.coroutines.flow.Flow

@Composable
fun MealPhotoBanner(
    photoBase64: String,
    contentDescription: String,
    height: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photoBase64) { TastePhotoHelper.decodeBase64Bitmap(photoBase64) }
    if (bitmap != null && !bitmap.isRecycled) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodieProfileDialog(
    targetUid: String,
    targetName: String,
    currentUserId: String,
    isFollowing: Boolean,
    myBeenSpots: List<FoodSpotRank>,
    allFeedPosts: List<CommunityTastePost>,
    currency: String,
    onToggleFollow: (String, String) -> Unit,
    onBookmarkPost: (CommunityTastePost) -> Unit,
    onToggleClink: (CommunityTastePost) -> Unit,
    onBlockUser: ((String, String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    val authorPosts = remember(allFeedPosts, targetUid) {
        allFeedPosts.filter { it.userId == targetUid }
    }
    val palateMatch = remember(myBeenSpots, authorPosts) {
        TasteRankEngine.computePalateMatch(myBeenSpots, authorPosts)
    }
    val categoryMatches = remember(myBeenSpots, authorPosts) {
        TasteRankEngine.computeCategoryPalateMatches(myBeenSpots, authorPosts)
    }
    val avgScore = remember(authorPosts) {
        if (authorPosts.isEmpty()) 0.0 else authorPosts.map { it.rankScore }.average()
    }
    val cities = remember(authorPosts) {
        authorPosts.map { it.city }.filter { it.isNotBlank() }.distinct()
    }
    val isSelf = targetUid == currentUserId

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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(tc.accentPrimary)
                        ) {
                            Text(
                                text = targetName.firstOrNull()?.uppercase() ?: "F",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = targetName.ifBlank { "Saveyo Foodie" },
                                style = MaterialTheme.typography.titleLarge,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${authorPosts.size} unfiltered takes · ${cities.size} ${if (cities.size == 1) "city" else "cities"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close foodie profile", tint = tc.inkMuted)
                    }
                }

                // Palate Match % Card
                if (!isSelf) {
                    Surface(
                        color = tc.accentSoft,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("foodie_palate_match_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = "${palateMatch.matchPercent}% PALATE MATCH",
                                    backgroundColor = tc.lemon,
                                    contentColor = tc.lemonInk
                                )
                                Surface(
                                    color = if (isFollowing) tc.accentPrimary else tc.surface,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, tc.accentPrimary),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onToggleFollow(targetUid, targetName) }
                                        .testTag("foodie_profile_follow_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (!isFollowing) {
                                            Icon(
                                                Icons.Filled.PersonAdd,
                                                contentDescription = null,
                                                tint = tc.accentPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isFollowing) MaterialTheme.colorScheme.onPrimary else tc.accentPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = palateMatch.verdict,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkPrimary
                            )
                            if (categoryMatches.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    categoryMatches.forEach { cm ->
                                        StatusPill(
                                            text = "${cm.category} ${cm.matchPercent}%",
                                            backgroundColor = tc.surface,
                                            contentColor = tc.accentPrimary
                                        )
                                    }
                                }
                            } else if (palateMatch.sharedCuisines.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    palateMatch.sharedCuisines.forEach { c ->
                                        StatusPill(
                                            text = "Both love $c",
                                            backgroundColor = tc.surface,
                                            contentColor = tc.accentPrimary
                                        )
                                    }
                                }
                            }
                            if (onBlockUser != null) {
                                TextButton(
                                    onClick = {
                                        onBlockUser(targetUid, targetName)
                                        onDismiss()
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text("Block user", color = tc.alert, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Quick Stats Row (zero star scores)
                val lovedCount = authorPosts.count { it.sentimentTier == TasteSentimentTier.LOVED.key }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMiniStat("Loved", "$lovedCount", Modifier.weight(1f))
                    ProfileMiniStat("Total Clinks", "${authorPosts.sumOf { it.clinkCount }}", Modifier.weight(1f))
                    ProfileMiniStat("Shared Takes", "${authorPosts.size}", Modifier.weight(1f))
                }

                Text(
                    text = "Ranked Spots by $targetName",
                    style = MaterialTheme.typography.titleSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )

                authorPosts.sortedByDescending { it.rankScore }.forEach { post ->
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tc.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (post.photoBase64.isNotBlank()) {
                                MealPhotoBanner(
                                    photoBase64 = post.photoBase64,
                                    contentDescription = "Dish photo at ${post.restaurantName}",
                                    height = 124.dp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = post.restaurantName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${post.cuisine} · ${normalizeClinkCity(post.city)}${if (post.topDish.isNotBlank()) " · Ordered: ${post.topDish}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tc.inkMuted
                                    )
                                }
                                StatusPill(
                                    text = TasteSentimentTier.fromKey(post.sentimentTier).emojiLabel,
                                    backgroundColor = tc.lemon,
                                    contentColor = tc.lemonInk
                                )
                            }
                            if (post.unfilteredNote.isNotBlank()) {
                                Text(
                                    text = "\"${post.unfilteredNote}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = tc.inkPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { onToggleClink(post) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.Celebration, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clink (${post.clinkCount})", color = tc.accentPrimary)
                                }
                                if (!isSelf) {
                                    TextButton(
                                        onClick = { onBookmarkPost(post) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Filled.BookmarkBorder, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Want to Try", color = tc.inkPrimary)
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
private fun ProfileMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary, fontWeight = FontWeight.ExtraBold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = tc.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TasteCommentsDialog(
    post: CommunityTastePost,
    currentUserId: String,
    authorDisplayName: String,
    commentsFlow: Flow<List<TasteComment>>,
    onAddComment: (postId: String, authorName: String, text: String) -> Unit,
    onDeleteComment: (postId: String, commentId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var draftText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replies · ${post.restaurantName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "By ${post.authorName} · ${comments.size} ${if (comments.size == 1) "reply" else "replies"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close comments", tint = tc.inkMuted)
                    }
                }

                HorizontalDivider(color = tc.border)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp, max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                text = "No replies yet. Ask about wait times, spice level, or recommend another dish!",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                color = tc.card,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tc.accentPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tc.inkPrimary
                                        )
                                    }
                                    if (comment.userId == currentUserId) {
                                        IconButton(
                                            onClick = { onDeleteComment(post.id, comment.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete comment",
                                                tint = tc.alert,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 240) draftText = it },
                        placeholder = { Text("Drop a dish tip or reply...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tc.accentPrimary,
                            unfocusedBorderColor = tc.border,
                            focusedTextColor = tc.inkPrimary,
                            unfocusedTextColor = tc.inkPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("taste_comment_input")
                    )
                    IconButton(
                        enabled = draftText.isNotBlank(),
                        onClick = {
                            onAddComment(post.id, authorDisplayName, draftText.trim())
                            draftText = ""
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (draftText.isNotBlank()) tc.accentPrimary else tc.card)
                            .testTag("taste_comment_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Post reply",
                            tint = if (draftText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else tc.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityLeaderboardList(
    communityPosts: List<CommunityTastePost>,
    myBeenSpots: List<FoodSpotRank>,
    currency: String,
    onBookmarkEntry: (CityLeaderboardEntry) -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val cities = remember(communityPosts, myBeenSpots) {
        val set = (communityPosts.map { it.city } + myBeenSpots.map { it.city })
            .map { normalizeClinkCity(it) }
            .filter { it.isNotBlank() }
        listOf("All Cities") + (CLINK_LAUNCH_CITIES + set).distinct()
    }
    var selectedCity by remember { mutableStateOf("All Cities") }
    val leaderboard = remember(communityPosts, myBeenSpots, selectedCity) {
        TasteRankEngine.buildCityLeaderboard(communityPosts, myBeenSpots, selectedCity)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (cities.size > 2) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cities) { city ->
                    val active = city == selectedCity
                    Surface(
                        color = if (active) tc.lemonSoft else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedCity = city }
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (leaderboard.isEmpty()) {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(30.dp))
                    Text(
                        text = "City Leaderboard builds automatically",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rank spots and share takes to see the highest-scoring restaurants and most-Clinked dishes in your city.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                }
            }
        } else {
            leaderboard.forEachIndexed { idx, entry ->
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    if (entry.samplePhotoBase64.isNotBlank()) {
                        MealPhotoBanner(
                            photoBase64 = entry.samplePhotoBase64,
                            contentDescription = "Top dish photo at ${entry.restaurantName}",
                            height = 132.dp
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (idx < 3) tc.lemon else tc.accentSoft)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (idx < 3) tc.lemonInk else tc.accentPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = entry.restaurantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.cuisine} · ${entry.city} · ${entry.reviewsCount} ${if (entry.reviewsCount == 1) "rank" else "ranks"} · ${entry.totalClinks} Clinks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.inkMuted
                                )
                            }
                        }
                        StatusPill(
                            text = if (idx == 0) "Top Pick" else "${entry.reviewsCount} ${if (entry.reviewsCount == 1) "take" else "takes"}",
                            backgroundColor = tc.accentPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    if (entry.topDishes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            entry.topDishes.forEach { dish ->
                                StatusPill(text = dish, backgroundColor = tc.card, contentColor = tc.inkPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (entry.averageCostForTwo > 0.0) {
                            Text(
                                text = "Avg ${FinancialEngine.formatCurrency(entry.averageCostForTwo, currency)} for 2",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        Row {
                            TextButton(
                                onClick = { openGoogleMapsSearch(context, "${entry.restaurantName} ${entry.city}") },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = "Open Maps", tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps", color = tc.accentPrimary)
                            }
                            TextButton(
                                onClick = { onBookmarkEntry(entry) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.BookmarkBorder, contentDescription = "Save to Want to Try", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Want to Try", color = tc.inkPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
