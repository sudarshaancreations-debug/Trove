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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.domain.TasteRankEngine
import com.example.data.model.DietaryPreference
import com.example.data.model.FoodSpotRank
import com.example.data.model.POPULAR_CITY_SPOTS_CATALOG
import com.example.data.model.PopularSpotCatalogItem
import com.example.data.model.SavedImportChannel
import com.example.data.model.TasteSentimentTier
import com.example.data.model.TasteTwinSummary
import com.example.data.model.TasteUnlockProgress
import com.example.data.model.WeeklyCityDigest
import com.example.data.model.matchesCityFilter
import com.example.data.model.matchesDietaryPreference
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors

/**
 * Dietary preference quick selector strip matching Clink's 6 options.
 */
@Composable
fun DietaryPreferenceStrip(
    selected: DietaryPreference,
    onSelect: (DietaryPreference) -> Unit
) {
    val tc = LocalTroveColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dietary Preference",
                style = MaterialTheme.typography.labelLarge,
                color = tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = selected.label,
                style = MaterialTheme.typography.labelSmall,
                color = tc.accentPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DietaryPreference.entries, key = { it.key }) { pref ->
                val active = pref == selected
                Surface(
                    color = if (active) tc.accentPrimary else tc.surface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(pref) }
                        .testTag("dietary_chip_${pref.key.lowercase()}")
                ) {
                    Text(
                        text = pref.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact onboarding & multi-channel import strip:
 * - "Saw it on Insta? Send it to Trove"
 * - "Pull history from Swiggy, Zomato, Toing or Ownly"
 * - "Import Maps / WhatsApp list"
 */
@Composable
fun QuickImportOnboardingStrip(
    onOpenImporter: (SavedImportChannel) -> Unit
) {
    val tc = LocalTroveColors.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(
                color = tc.accentSoft,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .width(248.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenImporter(SavedImportChannel.SWIGGY) }
                    .testTag("card_import_delivery_apps")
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
                        StatusPill(text = "4 APPS", backgroundColor = tc.lemon, contentColor = tc.lemonInk)
                        Icon(Icons.Filled.DeliveryDining, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Pull Swiggy, Zomato, Toing or Ownly history",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Text(
                        text = "Paste orders or upload a screenshot to auto-build your trail ->",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted,
                        maxLines = 2
                    )
                }
            }
        }
        item {
            Surface(
                color = tc.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, tc.border),
                modifier = Modifier
                    .width(230.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenImporter(SavedImportChannel.INSTAGRAM) }
                    .testTag("card_import_instagram")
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
                        StatusPill(text = "NEW", backgroundColor = tc.lemon, contentColor = tc.lemonInk)
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Saw it on Insta? Send it to Saveyo",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Text(
                        text = "Share any food Reel straight to Saved or paste a caption ->",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted,
                        maxLines = 2
                    )
                }
            }
        }
        item {
            Surface(
                color = tc.card,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, tc.border),
                modifier = Modifier
                    .width(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenImporter(SavedImportChannel.GOOGLE_MAPS) }
                    .testTag("card_import_maps_list")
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
                        StatusPill(text = "BULK IMPORT", backgroundColor = tc.accentSoft, contentColor = tc.accentPrimary)
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Import Google Maps or WhatsApp lists",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                    Text(
                        text = "Paste a Maps list link or messy notes ->",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

/**
 * Clink-style City Classics quick-start checklist ("Popular classics of Bangalore/Hyderabad, been to any?").
 */
@Composable
fun CityClassicsStarterCard(
    selectedCity: String,
    dietaryPreference: DietaryPreference,
    existingSpots: List<FoodSpotRank>,
    onQuickLogClassic: (PopularSpotCatalogItem) -> Unit
) {
    val tc = LocalTroveColors.current
    val existingNames = existingSpots.map { it.restaurantName.trim().lowercase() }.toSet()
    val cityLabel = if (selectedCity == "All Cities") "Bangalore & Hyderabad" else selectedCity
    val classics = POPULAR_CITY_SPOTS_CATALOG
        .filter { item ->
            matchesCityFilter(item.city, selectedCity) &&
                matchesDietaryPreference(
                    pref = dietaryPreference,
                    cuisine = item.cuisine,
                    dishes = listOf(item.iconicDish),
                    restaurantName = item.restaurantName,
                    isPureVegHint = item.isPureVeg,
                    halalHint = item.halalFriendly,
                    veganHint = item.veganFriendly,
                    jainHint = item.jainFriendly
                ) &&
                item.restaurantName.trim().lowercase() !in existingNames
        }
        .take(8)

    if (classics.isEmpty()) return

    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Classics of $cityLabel — been to any?",
            style = MaterialTheme.typography.titleSmall,
            color = tc.inkPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Tap any spot to rank it in seconds without manual star ratings.",
            style = MaterialTheme.typography.bodySmall,
            color = tc.inkMuted
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(classics, key = { it.id }) { spot ->
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onQuickLogClassic(spot) }
                        .testTag("classic_chip_${spot.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = spot.restaurantName,
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clink-style "Most Saved Near You" section shown inside Want-to-Try / Saved tab
 * with distance tags (1.6 km), overlapping member avatars, and 1-tap Bookmark.
 */
@Composable
fun MostSavedNearYouSection(
    selectedCity: String,
    selectedNeighborhood: String,
    anchorLat: Double,
    anchorLng: Double,
    dietaryPreference: DietaryPreference,
    existingSpots: List<FoodSpotRank>,
    onBookmarkPopular: (PopularSpotCatalogItem) -> Unit
) {
    val tc = LocalTroveColors.current
    val existingNames = existingSpots.map { it.restaurantName.trim().lowercase() }.toSet()
    val nearby = POPULAR_CITY_SPOTS_CATALOG
        .filter { item ->
            matchesCityFilter(item.city, selectedCity) &&
                matchesDietaryPreference(
                    pref = dietaryPreference,
                    cuisine = item.cuisine,
                    dishes = listOf(item.iconicDish),
                    restaurantName = item.restaurantName,
                    isPureVegHint = item.isPureVeg,
                    halalHint = item.halalFriendly,
                    veganHint = item.veganFriendly,
                    jainHint = item.jainFriendly
                )
        }
        .sortedBy { TasteRankEngine.computeDistanceKm(anchorLat, anchorLng, it.latitude, it.longitude).let { d -> if (d < 0) 999.0 else d } }
        .take(6)

    if (nearby.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Most Saved Near $selectedNeighborhood",
                style = MaterialTheme.typography.titleMedium,
                color = tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Local picks",
                style = MaterialTheme.typography.labelSmall,
                color = tc.accentPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(nearby, key = { it.id }) { item ->
                val saved = item.restaurantName.trim().lowercase() in existingNames
                val distLabel = TasteRankEngine.formatDistanceKm(
                    TasteRankEngine.computeDistanceKm(anchorLat, anchorLng, item.latitude, item.longitude)
                )
                Surface(
                    color = tc.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier.width(232.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.restaurantName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(item.neighborhood)
                                        if (distLabel.isNotBlank()) append(" · $distLabel")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.inkMuted
                                )
                            }
                            IconButton(
                                onClick = { onBookmarkPopular(item) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (saved) tc.lemonSoft else tc.card)
                            ) {
                                Icon(
                                    imageVector = if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Save ${item.restaurantName}",
                                    tint = if (saved) tc.accentPrimary else tc.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = item.iconicDish,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Overlapping mini avatars + saved count
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(42.dp).height(20.dp)) {
                                listOf("A", "R", "M").forEachIndexed { i, initial ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .offset(x = (i * 11).dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(if (i == 1) tc.lemon else tc.accentSoft)
                                    ) {
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tc.inkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "saved by ${item.savedByCount} members",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Editorial "Weekly City Digest" card in Feed ("Bangalore had a busy week.").
 */
@Composable
fun WeeklyCityDigestCard(
    digest: WeeklyCityDigest,
    onReadDigest: () -> Unit
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, tc.accentPrimary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onReadDigest)
            .testTag("weekly_city_digest_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TASTE CLUB WEEKLY · NO. ${digest.issueNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.accentPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                StatusPill(
                    text = digest.neighborhood,
                    backgroundColor = tc.lemon,
                    contentColor = tc.lemonInk
                )
            }
            Text(
                text = "${digest.city} had a ${digest.moodWord} week.",
                style = MaterialTheme.typography.titleLarge,
                color = tc.inkPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "${digest.placesRankedNearYou} places ranked near you · ${digest.firstReviewsCount} first takes · ${digest.newFacesCount} active foodies",
                style = MaterialTheme.typography.bodySmall,
                color = tc.inkMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trending: ${digest.topTrendingDish}",
                    style = MaterialTheme.typography.labelMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Read it",
                        style = MaterialTheme.typography.labelLarge,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun WeeklyDigestDetailDialog(
    digest: WeeklyCityDigest,
    onQuickLog: () -> Unit,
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
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "ISSUE #${digest.issueNumber} · ${digest.neighborhood.uppercase()}",
                        backgroundColor = tc.lemon,
                        contentColor = tc.lemonInk
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close digest", tint = tc.inkMuted)
                    }
                }
                Text(
                    text = "${digest.city} had a ${digest.moodWord} week.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DigestMetricBox("${digest.placesRankedNearYou}", "Places Ranked", Modifier.weight(1f))
                    DigestMetricBox("${digest.firstReviewsCount}", "First Takes", Modifier.weight(1f))
                    DigestMetricBox("${digest.newFacesCount}", "Active Foodies", Modifier.weight(1f))
                }
                Surface(
                    color = tc.accentSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "MOST TALKED-ABOUT DISH",
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = digest.topTrendingDish,
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (digest.spotlightSpots.isNotEmpty()) {
                    Text(
                        text = "Spots moving up in ${digest.city}",
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        digest.spotlightSpots.forEachIndexed { idx, name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tc.card)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${idx + 1}", style = MaterialTheme.typography.labelLarge, color = tc.accentPrimary, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.width(10.dp))
                                Text(name, style = MaterialTheme.typography.bodyMedium, color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                ElectricLemonButton(
                    text = "Rank a Spot in ${digest.city}",
                    icon = Icons.Filled.Add,
                    onClick = {
                        onDismiss()
                        onQuickLog()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DigestMetricBox(value: String, label: String, modifier: Modifier = Modifier) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = tc.accentPrimary, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = tc.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Clink-style "For You / Taste Twins" section showing:
 * - Progressive unlock progress (`🔒 Rank places & invite 1 friend to unlock Taste Twins`)
 * - Category-specific match % pills (e.g., Dosa 88% · Biryani 92% · Filter Coffee 74%)
 * - Derived 0-10 rank scores once unlocked!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasteTwinsForYouSection(
    twins: List<TasteTwinSummary>,
    unlockProgress: TasteUnlockProgress,
    followedUids: Set<String>,
    onToggleFollow: (String, String) -> Unit,
    onOpenFoodieProfile: (String, String) -> Unit,
    onInviteFriend: () -> Unit,
    onQuickRank: () -> Unit
) {
    val tc = LocalTroveColors.current
    val activityCount = unlockProgress.rankedSpotsCount + unlockProgress.totalDishesCount
    val progressRatio = (activityCount.toFloat() / unlockProgress.tasteTwinsTargetSpots.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Unlock status card
        PorcelainCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("taste_twins_unlock_card"),
            containerColor = if (unlockProgress.tasteTwinsUnlocked) tc.lemonSoft else tc.accentSoft
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (unlockProgress.tasteTwinsUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = tc.accentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (unlockProgress.tasteTwinsUnlocked) {
                            "Taste Twins & 0-10 Ranks Unlocked"
                        } else {
                            "Unlock Your Taste Twins"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPill(
                    text = if (unlockProgress.tasteTwinsUnlocked) "LIVE" else "$activityCount/${unlockProgress.tasteTwinsTargetSpots}",
                    backgroundColor = tc.accentPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (unlockProgress.tasteTwinsUnlocked) {
                    "Matched by category (Dosa, Biryani, Cafes) so you see who shares your exact palate."
                } else {
                    "Log ${unlockProgress.tasteTwinsTargetSpots} places/dishes & invite 1 friend (or rank 8 places) to unlock full Taste Twins and derived 0–10 rank scores."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tc.inkPrimary
            )
            if (!unlockProgress.tasteTwinsUnlocked) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressRatio.coerceAtLeast(0.08f) },
                    color = tc.accentPrimary,
                    trackColor = tc.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = tc.accentPrimary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onQuickRank)
                            .testTag("twins_quick_rank_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rank Spot", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, tc.accentPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onInviteFriend)
                            .testTag("twins_invite_friend_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (unlockProgress.invitesSentCount >= 1) "Invited ✓" else "Invite 1 Friend",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (!unlockProgress.tasteTwinsUnlocked && twins.isNotEmpty()) {
            Text(
                text = "A PEEK AT WHAT'S WAITING",
                style = MaterialTheme.typography.labelSmall,
                color = tc.inkMuted,
                fontWeight = FontWeight.Bold
            )
        }

        twins.forEach { twin ->
            val isFollowing = twin.userId in followedUids
            val cardAlpha = if (unlockProgress.tasteTwinsUnlocked) 1f else 0.78f
            PorcelainCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(cardAlpha)
                    .testTag("taste_twin_card_${twin.userId}"),
                onClick = { onOpenFoodieProfile(twin.userId, twin.authorName) }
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tc.accentSoft)
                        ) {
                            Text(
                                text = twin.authorName.firstOrNull()?.uppercase() ?: "T",
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = twin.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${twin.handle} · ${twin.city}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = "+${twin.overallMatchPercent}% match",
                            backgroundColor = tc.lemon,
                            contentColor = tc.lemonInk
                        )
                        Surface(
                            color = if (isFollowing) tc.accentSoft else tc.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (isFollowing) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onToggleFollow(twin.userId, twin.authorName) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (!isFollowing) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(13.dp))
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
                    }
                }

                // Category-specific Taste Match % chips (Dosa vs Biryani vs Coffee)
                if (twin.categoryMatches.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        twin.categoryMatches.forEach { cm ->
                            StatusPill(
                                text = "${cm.category} ${cm.matchPercent}%",
                                backgroundColor = tc.accentSoft,
                                contentColor = tc.accentPrimary
                            )
                        }
                    }
                }

                // Top ranked list preview (with derived 0-10 score badge if unlocked, 🔒 if locked)
                if (twin.topRankedSpots.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = tc.border)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        twin.topRankedSpots.forEachIndexed { idx, post ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1} ${post.restaurantName}${if (post.topDish.isNotBlank()) " · ${post.topDish}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                val badgeText = if (unlockProgress.rankScoreUnlocked) {
                                    String.format(java.util.Locale.US, "%.1f", post.rankScore)
                                } else {
                                    TasteSentimentTier.fromKey(post.sentimentTier).emojiLabel
                                }
                                StatusPill(
                                    text = badgeText,
                                    backgroundColor = tc.card,
                                    contentColor = tc.accentPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
