package com.example.ui.screens.taste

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.AiPalateSuggestion
import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CommunityTastePost
import com.example.data.model.FOLLOWABLE_DISH_CATEGORIES
import com.example.data.model.FoodSpotRank
import com.example.data.model.TastePersonalityProfile
import com.example.data.model.TasteSentimentTier
import com.example.data.model.matchesCityFilter
import com.example.data.model.matchesDishCategory
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState

import com.example.data.model.DietaryPreference
import com.example.data.model.TasteTwinSummary
import com.example.data.model.TasteUnlockProgress
import com.example.data.model.TasteUserProfilePrefs
import com.example.data.model.WeeklyCityDigest
import com.example.data.model.matchesDietaryPreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasteFeedTab(
    posts: List<CommunityTastePost>,
    myBeenSpots: List<FoodSpotRank>,
    currentUserId: String,
    followedUids: Set<String>,
    blockedUids: Set<String>,
    followedDishCategories: Set<String>,
    dietaryPreference: DietaryPreference,
    weeklyDigest: WeeklyCityDigest,
    tasteTwins: List<TasteTwinSummary>,
    unlockProgress: TasteUnlockProgress,
    cities: List<String>,
    selectedCity: String,
    onSelectCity: (String) -> Unit,
    currency: String,
    onReadWeeklyDigest: () -> Unit,
    onOpenInviteFriends: () -> Unit,
    onToggleFollowDish: (String) -> Unit,
    onDiscoverDishNearMe: (dishCategory: String, city: String) -> Unit,
    onToggleClink: (CommunityTastePost) -> Unit,
    onToggleFollow: (String, String) -> Unit,
    onBookmarkToWantToTry: (CommunityTastePost) -> Unit,
    onBookmarkLeaderboardEntry: (CityLeaderboardEntry) -> Unit,
    onOpenFoodieProfile: (String, String) -> Unit,
    onOpenComments: (CommunityTastePost) -> Unit,
    onDeleteOwnPost: (String) -> Unit,
    onOpenLogSpot: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var feedMode by remember { mutableStateOf("ALL") } // ALL, FOR_YOU, FOLLOWING, LEADERBOARD
    var selectedDishCategory by remember { mutableStateOf("All") } // All, My Dishes, or DishCategoryOption.key

    val visiblePosts = remember(posts, feedMode, followedUids, blockedUids, currentUserId, selectedCity, selectedDishCategory, followedDishCategories, dietaryPreference) {
        posts.filter { post ->
            if (post.userId in blockedUids) return@filter false
            val modeOk = when (feedMode) {
                "FOLLOWING" -> post.userId in followedUids || post.userId == currentUserId
                else -> true
            }
            val cityOk = matchesCityFilter(post.city, selectedCity)
            val dietOk = matchesDietaryPreference(
                pref = dietaryPreference,
                cuisine = post.cuisine,
                dishes = listOf(post.topDish),
                restaurantName = post.restaurantName,
                note = post.unfilteredNote
            )
            val dishOk = when (selectedDishCategory) {
                "All" -> true
                "My Dishes" -> followedDishCategories.isEmpty() || followedDishCategories.any { cat ->
                    matchesDishCategory(cat, post.cuisine, listOf(post.topDish), post.restaurantName, post.unfilteredNote)
                }
                else -> matchesDishCategory(
                    selectedDishCategory,
                    post.cuisine,
                    listOf(post.topDish),
                    post.restaurantName,
                    post.unfilteredNote
                )
            }
            modeOk && cityOk && dietOk && dishOk
        }
    }

    val activeDishMeta = remember(selectedDishCategory) {
        FOLLOWABLE_DISH_CATEGORIES.firstOrNull { it.key == selectedDishCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Weekly City Digest Card ("Bangalore had a busy week.")
        item {
            WeeklyCityDigestCard(
                digest = weeklyDigest,
                onReadDigest = onReadWeeklyDigest
            )
        }

        // Follow Dish Categories discovery bar (Biryani, Dosa, Pizza, etc.)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Follow Dish Categories",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${followedDishCategories.size} followed",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        DishCategoryFilterPill(
                            label = "All",
                            selected = selectedDishCategory == "All",
                            followed = false,
                            onClick = { selectedDishCategory = "All" }
                        )
                    }
                    item {
                        DishCategoryFilterPill(
                            label = "My Dishes (${followedDishCategories.size})",
                            selected = selectedDishCategory == "My Dishes",
                            followed = true,
                            onClick = { selectedDishCategory = "My Dishes" }
                        )
                    }
                    items(FOLLOWABLE_DISH_CATEGORIES, key = { it.key }) { cat ->
                        DishCategoryFilterPill(
                            label = cat.label,
                            selected = selectedDishCategory == cat.key,
                            followed = cat.key in followedDishCategories,
                            onClick = { selectedDishCategory = cat.key }
                        )
                    }
                }

                // Contextual Follow + Live Maps Near-Me card when a specific dish is selected
                if (activeDishMeta != null) {
                    val isFollowingDish = activeDishMeta.key in followedDishCategories
                    Surface(
                        color = tc.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dish_spotlight_card_${activeDishMeta.key.lowercase()}")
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Best ${activeDishMeta.label} · ${if (selectedCity == "All Cities") "Bangalore & Hyderabad" else selectedCity}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeDishMeta.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tc.inkMuted
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (isFollowingDish) tc.accentPrimary else tc.accentSoft,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onToggleFollowDish(activeDishMeta.key) }
                                        .testTag("dish_follow_toggle_${activeDishMeta.key.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isFollowingDish) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = if (isFollowingDish) MaterialTheme.colorScheme.onPrimary else tc.accentPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isFollowingDish) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isFollowingDish) MaterialTheme.colorScheme.onPrimary else tc.accentPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            TextButton(
                                onClick = { onDiscoverDishNearMe(activeDishMeta.label, selectedCity) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("dish_near_me_maps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TravelExplore,
                                    contentDescription = null,
                                    tint = tc.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Discover Best ${activeDishMeta.label} Near Me (Live Maps)",
                                    color = tc.accentPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // City Switcher (All Cities, Bangalore, Hyderabad)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cities) { city ->
                    val active = city == selectedCity
                    Surface(
                        color = if (active) tc.lemonSoft else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectCity(city) }
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live Feed | For You (Taste Twins) | Friends | Top Spots
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val modes = listOf(
                    "ALL" to "Feed (${visiblePosts.size})",
                    "FOR_YOU" to "For You · Twins",
                    "FOLLOWING" to "Friends (${followedUids.size})",
                    "LEADERBOARD" to "Top Spots"
                )
                items(modes, key = { it.first }) { (key, label) ->
                    val active = feedMode == key
                    Surface(
                        color = if (active) tc.accentPrimary else tc.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { feedMode = key }
                            .testTag("feed_filter_${key.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (feedMode == "FOR_YOU") {
            item {
                TasteTwinsForYouSection(
                    twins = tasteTwins,
                    unlockProgress = unlockProgress,
                    followedUids = followedUids,
                    onToggleFollow = onToggleFollow,
                    onOpenFoodieProfile = onOpenFoodieProfile,
                    onInviteFriend = onOpenInviteFriends,
                    onQuickRank = onOpenLogSpot
                )
            }
        } else if (feedMode == "LEADERBOARD") {
            item {
                CityLeaderboardList(
                    communityPosts = posts.filter { it.userId !in blockedUids },
                    myBeenSpots = myBeenSpots,
                    currency = currency,
                    onBookmarkEntry = onBookmarkLeaderboardEntry
                )
            }
        } else if (visiblePosts.isEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (feedMode == "FOLLOWING") "No posts from people you follow yet" else "Be the first to drop an unfiltered food take",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Log a visited spot and toggle \"Share to Taste Feed\" to share your honest score, photo, and must-order dish.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                        ElectricLemonButton(
                            text = "Log & Share a Spot",
                            icon = Icons.Filled.Add,
                            onClick = onOpenLogSpot
                        )
                    }
                }
            }
        } else {
            items(visiblePosts, key = { it.id }) { post ->
                val isOwn = post.userId == currentUserId
                val isFollowing = post.userId in followedUids
                val hasClinked = currentUserId in post.clinkedByUids
                val tier = TasteSentimentTier.fromKey(post.sentimentTier)

                PorcelainCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feed_post_card_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenFoodieProfile(post.userId, post.authorName) }
                                .padding(vertical = 2.dp)
                                .testTag("feed_author_${post.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(tc.accentSoft)
                            ) {
                                Text(
                                    text = post.authorName.firstOrNull()?.uppercase() ?: "T",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.accentPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = post.authorName.ifBlank { "Saveyo Foodie" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isOwn) {
                                        "${post.cuisine} · ${normalizeClinkCity(post.city)}"
                                    } else {
                                        "${post.cuisine} · ${normalizeClinkCity(post.city)} · Tap for Palate Match"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOwn) tc.inkMuted else tc.accentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!isOwn) {
                            Surface(
                                color = if (isFollowing) tc.accentSoft else tc.card,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (isFollowing) tc.accentPrimary else tc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleFollow(post.userId, post.authorName) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    if (!isFollowing) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonAdd,
                                            contentDescription = null,
                                            tint = tc.inkPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (isFollowing) "Following" else "Follow",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFollowing) tc.accentPrimary else tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            IconButton(onClick = { onDeleteOwnPost(post.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete your feed post",
                                    tint = tc.alert,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    if (post.photoBase64.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        MealPhotoBanner(
                            photoBase64 = post.photoBase64,
                            contentDescription = "Dish photo at ${post.restaurantName}",
                            height = 172.dp
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.restaurantName,
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (post.topDish.isNotBlank()) {
                                Text(
                                    text = "Ordered: ${post.topDish}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tc.accentPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        val pillBg = when (tier) {
                            TasteSentimentTier.LOVED -> tc.lemon
                            TasteSentimentTier.FINE -> tc.warningSoft
                            TasteSentimentTier.SKIP -> tc.alertSoft
                        }
                        val pillFg = when (tier) {
                            TasteSentimentTier.LOVED -> tc.lemonInk
                            TasteSentimentTier.FINE -> tc.warning
                            TasteSentimentTier.SKIP -> tc.alert
                        }
                        StatusPill(
                            text = tier.label,
                            backgroundColor = pillBg,
                            contentColor = pillFg
                        )
                    }

                    if (post.unfilteredNote.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "\"${post.unfilteredNote}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = tc.inkPrimary
                        )
                    }

                    if (post.estimatedCostForTwo > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Est. ${FinancialEngine.formatCurrency(post.estimatedCostForTwo, currency)} for two",
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.inkMuted
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (hasClinked) tc.lemonSoft else tc.card,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (hasClinked) tc.accentPrimary else tc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleClink(post) }
                                    .testTag("feed_clink_button_${post.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasClinked) Icons.Filled.Celebration else Icons.Outlined.Celebration,
                                        contentDescription = "Clink this food take",
                                        tint = if (hasClinked) tc.accentPrimary else tc.inkMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${post.clinkCount}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasClinked) tc.accentPrimary else tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                color = tc.card,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, tc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenComments(post) }
                                    .testTag("feed_comments_button_${post.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ChatBubbleOutline,
                                        contentDescription = "Open replies",
                                        tint = tc.inkMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Reply",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = { openGoogleMapsSearch(context, "${post.restaurantName} ${post.city}") },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = "Open Maps", tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Maps", color = tc.accentPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                            if (!isOwn) {
                                TextButton(
                                    onClick = { onBookmarkToWantToTry(post) },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.BookmarkBorder, contentDescription = "Save to Want to Try", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Try", color = tc.inkPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TastePersonalityTab(
    displayName: String,
    profilePrefs: TasteUserProfilePrefs,
    unlockProgress: TasteUnlockProgress,
    followersCount: Int,
    followingCount: Int,
    personality: TastePersonalityProfile,
    followedDishCategories: Set<String>,
    onEditProfile: () -> Unit,
    onShareQr: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDietary: (DietaryPreference) -> Unit,
    onToggleFollowDish: (String) -> Unit,
    onSharePersonality: () -> Unit,
    safeToSpend: Double,
    currency: String,
    palateAiState: AiTaskState<List<AiPalateSuggestion>>,
    onGeneratePalateMatches: () -> Unit,
    onSaveSuggestionToWantToTry: (AiPalateSuggestion) -> Unit
) {
    val tc = LocalTroveColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clink-style Profile Hero + Fav Go-To Dish & Place
        item {
            TasteProfileHeroCard(
                displayName = displayName,
                profilePrefs = profilePrefs,
                unlockProgress = unlockProgress,
                followersCount = followersCount,
                followingCount = followingCount,
                onEditProfile = onEditProfile,
                onShareQr = onShareQr,
                onOpenSettings = onOpenSettings
            )
        }

        // Dietary preference quick selector
        item {
            DietaryPreferenceStrip(
                selected = profilePrefs.dietaryPreference,
                onSelect = onSelectDietary
            )
        }

        // Food Personality Hero Card
        item {
            PorcelainCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = tc.accentSoft
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "YOUR FOOD PERSONALITY",
                        backgroundColor = tc.lemon,
                        contentColor = tc.lemonInk
                    )
                    TextButton(
                        onClick = onSharePersonality,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("personality_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Food Personality",
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Share Story", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = personality.archetypeTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = personality.archetypeSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkPrimary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PersonalityStatPill("Ranked", "${personality.totalBeen}")
                    PersonalityStatPill("Dishes", "${personality.totalDishesLogged}")
                    PersonalityStatPill("Cities", "${personality.citiesExplored.size}")
                    PersonalityStatPill(
                        "Avg / 2",
                        if (personality.averageCostForTwo > 0) {
                            FinancialEngine.formatCurrency(personality.averageCostForTwo, currency)
                        } else "—"
                    )
                }
            }
        }

        // Followed Dish Categories Manager
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Dish Categories You Follow",
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Follow dishes like Biryani, Dosa, or Pizza to discover the best spots near you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FOLLOWABLE_DISH_CATEGORIES.forEach { cat ->
                        val followed = cat.key in followedDishCategories
                        Surface(
                            color = if (followed) tc.accentPrimary else tc.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (followed) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleFollowDish(cat.key) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = if (followed) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = if (followed) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (followed) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Cuisines Breakdown (built from what you actually eat — zero /10 numbers)
        if (personality.topCuisines.isNotEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Built From What You Actually Eat",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        personality.topCuisines.forEachIndexed { idx, stat ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "#${idx + 1} ${stat.cuisine} (${stat.count})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${(stat.shareRatio * 100).toInt()}% of meals",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc.accentPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { stat.shareRatio.coerceIn(0.08f, 1f) },
                                    color = tc.accentPrimary,
                                    trackColor = tc.card,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unlockable Food Badges (2-column grid)
        item {
            Text(
                text = "Taste Club Badges",
                style = MaterialTheme.typography.titleMedium,
                color = tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                personality.badges.chunked(2).forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            PorcelainCard(
                                modifier = Modifier.weight(1f),
                                containerColor = if (badge.unlocked) tc.lemonSoft else tc.surface
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (badge.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) tc.success else tc.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = badge.progressLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tc.inkMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = badge.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowBadges.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Gemini AI Palate Match + Safe-to-Spend
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "AI Palate Match",
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Matched to your top dishes & ${FinancialEngine.formatCurrency(safeToSpend, currency)} Safe-to-Spend",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                when (palateAiState) {
                    is AiTaskState.Idle -> {
                        ElectricLemonButton(
                            text = "Find What to Eat Next",
                            icon = Icons.Filled.AutoAwesome,
                            onClick = onGeneratePalateMatches,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("palate_ai_match_button")
                        )
                    }

                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = tc.accentPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Analyzing your top dishes & dining budget...",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        Text(
                            text = palateAiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.alert
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onGeneratePalateMatches) {
                            Text("Retry AI Match", color = tc.accentPrimary)
                        }
                    }

                    is AiTaskState.Success -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            palateAiState.data.forEach { idea ->
                                Surface(
                                    color = tc.card,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, tc.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = idea.dishIdea,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = tc.inkPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatusPill(
                                                text = FinancialEngine.formatCurrency(idea.estimatedCostForTwo, currency),
                                                backgroundColor = tc.lemonSoft,
                                                contentColor = tc.inkPrimary
                                            )
                                        }
                                        Text(
                                            text = idea.whyItFitsYourPalate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tc.inkPrimary
                                        )
                                        if (idea.cityTip.isNotBlank()) {
                                            Text(
                                                text = idea.cityTip,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tc.inkMuted
                                            )
                                        }
                                        TextButton(
                                            onClick = { onSaveSuggestionToWantToTry(idea) },
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save to Want to Try", color = tc.accentPrimary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            TextButton(onClick = onGeneratePalateMatches) {
                                Text("Refresh Suggestions", color = tc.accentPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DishCategoryFilterPill(
    label: String,
    selected: Boolean,
    followed: Boolean,
    onClick: () -> Unit
) {
    val tc = LocalTroveColors.current
    Surface(
        color = when {
            selected -> tc.accentPrimary
            followed -> tc.accentSoft
            else -> tc.surface
        },
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            1.dp,
            when {
                selected -> tc.accentPrimary
                followed -> tc.accentPrimary.copy(alpha = 0.45f)
                else -> tc.border
            }
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                selected -> MaterialTheme.colorScheme.onPrimary
                followed -> tc.accentPrimary
                else -> tc.inkPrimary
            },
            fontWeight = if (selected || followed) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PersonalityStatPill(label: String, value: String) {
    val tc = LocalTroveColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tc.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = tc.inkPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tc.inkMuted
        )
    }
}

