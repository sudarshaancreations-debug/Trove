package com.example.ui.screens.taste

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.domain.TasteRankEngine
import com.example.data.model.CLINK_LAUNCH_CITIES
import com.example.data.model.CLINK_NEIGHBORHOOD_ANCHORS
import com.example.data.model.DietaryPreference
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.NeighborhoodAnchorOption
import com.example.data.model.POPULAR_CITY_SPOTS_CATALOG
import com.example.data.model.PopularSpotCatalogItem
import com.example.data.model.matchesCityFilter
import com.example.data.model.matchesDietaryPreference
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors

/**
 * Clink-style quick search & "Popular around you" modal triggered by the primary `+` button.
 * Every row gives 1-tap Bookmark (Want to Try) and 1-tap `+` (Log & Rank).
 */
@Composable
fun QuickLogPopularDialog(
    selectedCity: String,
    selectedNeighborhood: String,
    anchorLat: Double,
    anchorLng: Double,
    dietaryPreference: DietaryPreference,
    existingSpots: List<FoodSpotRank>,
    onOpenChangeLocation: () -> Unit,
    onBookmarkPopular: (PopularSpotCatalogItem) -> Unit,
    onQuickRankPopular: (PopularSpotCatalogItem) -> Unit,
    onLogCustomSpot: (prefillName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    var searchQuery by remember { mutableStateOf("") }
    val savedNameSet = remember(existingSpots) {
        existingSpots.map { it.restaurantName.trim().lowercase() }.toSet()
    }

    val filteredPopular = remember(selectedCity, searchQuery, dietaryPreference, anchorLat, anchorLng) {
        POPULAR_CITY_SPOTS_CATALOG
            .filter { item ->
                val cityOk = matchesCityFilter(item.city, selectedCity)
                val dietOk = matchesDietaryPreference(
                    pref = dietaryPreference,
                    cuisine = item.cuisine,
                    dishes = listOf(item.iconicDish),
                    restaurantName = item.restaurantName,
                    isPureVegHint = item.isPureVeg,
                    halalHint = item.halalFriendly,
                    veganHint = item.veganFriendly,
                    jainHint = item.jainFriendly
                )
                val queryOk = searchQuery.isBlank() ||
                    item.restaurantName.contains(searchQuery, ignoreCase = true) ||
                    item.neighborhood.contains(searchQuery, ignoreCase = true) ||
                    item.iconicDish.contains(searchQuery, ignoreCase = true) ||
                    item.cuisine.contains(searchQuery, ignoreCase = true)
                cityOk && dietOk && queryOk
            }
            .sortedBy { item ->
                val d = TasteRankEngine.computeDistanceKm(anchorLat, anchorLng, item.latitude, item.longitude)
                if (d < 0.0) 999.0 else d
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
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 690.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Quick Log & Discover",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bookmark to Want-to-Try or tap + to rank right away",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("quick_log_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close quick log", tint = tc.inkMuted)
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search for places, dishes, or areas...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = tc.inkMuted)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_log_search_input")
                )

                // Current location + Change button
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenChangeLocation)
                        .testTag("quick_log_change_location_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = tc.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "$selectedNeighborhood · ${if (selectedCity == "All Cities") "Bangalore & Hyderabad" else selectedCity}",
                                style = MaterialTheme.typography.labelLarge,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change location",
                                tint = tc.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Header + Dietary indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Popular around you",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (dietaryPreference != DietaryPreference.NOTHING_OFF_LIMITS) {
                        StatusPill(
                            text = dietaryPreference.label,
                            backgroundColor = tc.lemonSoft,
                            contentColor = tc.inkPrimary
                        )
                    }
                }

                // Custom spot quick button when typing or always available
                Surface(
                    color = tc.accentSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onLogCustomSpot(searchQuery.trim()) }
                        .testTag("quick_log_custom_spot_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (searchQuery.isNotBlank()) "Log \"${searchQuery.trim()}\"" else "Log any custom restaurant or stall",
                                style = MaterialTheme.typography.labelLarge,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add dishes, photo & rank head-to-head",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        }
                        Icon(Icons.Filled.Add, contentDescription = null, tint = tc.accentPrimary)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredPopular, key = { it.id }) { item ->
                        val isSaved = item.restaurantName.trim().lowercase() in savedNameSet
                        val distKm = TasteRankEngine.computeDistanceKm(anchorLat, anchorLng, item.latitude, item.longitude)
                        val distLabel = TasteRankEngine.formatDistanceKm(distKm)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tc.card)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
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
                                        append("${item.neighborhood}, ${item.city}")
                                        if (distLabel.isNotBlank()) append(" · $distLabel")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Known for: ${item.iconicDish}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.accentPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onBookmarkPopular(item) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isSaved) tc.lemonSoft else tc.surface)
                                        .testTag("popular_bookmark_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Save ${item.restaurantName} to Want to Try",
                                        tint = if (isSaved) tc.accentPrimary else tc.inkPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onQuickRankPopular(item) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(tc.accentPrimary)
                                        .testTag("popular_rank_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Log and rank ${item.restaurantName}",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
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

/**
 * Clink-style "Change location" modal with live GPS detection (runtime permission safe)
 * and Bangalore / Hyderabad neighborhood selection with saved place counts.
 */
@Composable
fun ChangeLocationDialog(
    currentCity: String,
    currentNeighborhood: String,
    allSpots: List<FoodSpotRank>,
    onSelectLocation: (city: String, neighborhood: String, lat: Double, lng: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var query by remember { mutableStateOf("") }
    var cityTab by remember { mutableStateOf(if (currentCity == "Hyderabad") "Hyderabad" else "Bangalore") }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    fun tryDetectGps() {
        val detected = detectNearestNeighborhoodFromGps(context)
        if (detected != null) {
            gpsStatus = "Detected near ${detected.name}, ${detected.city}"
            onSelectLocation(detected.city, detected.name, detected.latitude, detected.longitude)
            onDismiss()
        } else {
            gpsStatus = "GPS unavailable right now — pick a neighborhood below."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            tryDetectGps()
        } else {
            gpsStatus = "Location permission denied — pick your neighborhood below."
        }
    }

    val savedCountsByArea = remember(allSpots) {
        allSpots
            .filter { it.neighborhood.isNotBlank() }
            .groupingBy { it.neighborhood.trim().lowercase() }
            .eachCount()
    }

    val filteredAreas = remember(query, cityTab) {
        CLINK_NEIGHBORHOOD_ANCHORS.filter { anchor ->
            val matchesCity = query.isNotBlank() || anchor.city.equals(cityTab, ignoreCase = true)
            val matchesSearch = query.isBlank() ||
                anchor.name.contains(query, ignoreCase = true) ||
                anchor.city.contains(query, ignoreCase = true)
            matchesCity && matchesSearch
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
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Change location",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close location picker", tint = tc.inkMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city or area (e.g. Jayanagar, Jubilee Hills)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = tc.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.accentPrimary,
                        unfocusedBorderColor = tc.border,
                        focusedTextColor = tc.inkPrimary,
                        unfocusedTextColor = tc.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_location_search_input")
                )

                // Use my current location (GPS)
                Surface(
                    color = tc.accentSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                tryDetectGps()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                        .testTag("use_current_location_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tc.surface)
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Use my current location",
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = gpsStatus ?: "Detected via GPS",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                }

                // Launch cities chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CLINK_LAUNCH_CITIES) { city ->
                        val active = cityTab == city
                        Surface(
                            color = if (active) tc.accentPrimary else tc.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { cityTab = city }
                        ) {
                            Text(
                                text = city,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "NEIGHBORHOODS & SAVED PLACES",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    fontWeight = FontWeight.Bold
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredAreas, key = { "${it.city}_${it.name}" }) { area ->
                        val savedCount = savedCountsByArea[area.name.lowercase()] ?: 0
                        val isSelected = area.name.equals(currentNeighborhood, ignoreCase = true) &&
                            normalizeClinkCity(currentCity).equals(area.city, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) tc.lemonSoft else tc.card)
                                .clickable {
                                    onSelectLocation(area.city, area.name, area.latitude, area.longitude)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("location_area_${area.name.lowercase().replace(" ", "_")}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (savedCount > 0) Icons.Filled.Bookmark else Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = if (isSelected) tc.accentPrimary else tc.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = area.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (savedCount > 0) {
                                            "${area.city} · $savedCount saved ${if (savedCount == 1) "place" else "places"}"
                                        } else {
                                            area.city
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tc.inkMuted
                                    )
                                }
                            }
                            if (isSelected) {
                                StatusPill(text = "Active", backgroundColor = tc.accentPrimary, contentColor = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                        HorizontalDivider(color = tc.border.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun detectNearestNeighborhoodFromGps(context: Context): NeighborhoodAnchorOption? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    val bestLoc = providers
        .mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }
        .maxByOrNull { it.time } ?: return null

    val nearest = CLINK_NEIGHBORHOOD_ANCHORS.minByOrNull { anchor ->
        TasteRankEngine.computeDistanceKm(bestLoc.latitude, bestLoc.longitude, anchor.latitude, anchor.longitude)
    } ?: return null

    val dist = TasteRankEngine.computeDistanceKm(bestLoc.latitude, bestLoc.longitude, nearest.latitude, nearest.longitude)
    return if (dist in 0.0..60.0) {
        nearest.copy(latitude = bestLoc.latitude, longitude = bestLoc.longitude)
    } else {
        NeighborhoodAnchorOption(
            name = "Current Area",
            city = nearest.city,
            latitude = bestLoc.latitude,
            longitude = bestLoc.longitude
        )
    }
}
