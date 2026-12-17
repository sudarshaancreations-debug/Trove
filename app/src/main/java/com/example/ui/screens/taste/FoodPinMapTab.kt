package com.example.ui.screens.taste

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.core.content.ContextCompat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.FoodSpotGeocoder
import com.example.data.domain.FinancialEngine
import com.example.data.model.CommunityTastePost
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.TasteSentimentTier
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.theme.LocalTroveColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

private const val TILE_PX = 256.0
private const val MIN_ZOOM = 10.0
private const val MAX_ZOOM = 17.5

private fun latLngToWorld(lat: Double, lng: Double, zoom: Double): Pair<Double, Double> {
    val clampedLat = lat.coerceIn(-85.0511, 85.0511)
    val scale = TILE_PX * 2.0.pow(zoom)
    val x = (lng + 180.0) / 360.0 * scale
    val latRad = clampedLat * PI / 180.0
    val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
    return x to y
}

private fun worldToLatLng(x: Double, y: Double, zoom: Double): Pair<Double, Double> {
    val scale = TILE_PX * 2.0.pow(zoom)
    val lng = ((x / scale) * 360.0 - 180.0).coerceIn(-180.0, 180.0)
    val n = PI - 2.0 * PI * (y / scale)
    val lat = (180.0 / PI * atan(sinh(n))).coerceIn(-85.0511, 85.0511)
    return lat to lng
}

private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = (lat2 - lat1) * PI / 180.0
    val dLng = (lng2 - lng1) * PI / 180.0
    val a = sin(dLat / 2.0).pow(2) +
        cos(lat1 * PI / 180.0) * cos(lat2 * PI / 180.0) * sin(dLng / 2.0).pow(2)
    return 2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))
}

private fun formatDistanceLabel(km: Double): String = when {
    km < 1.0 -> "${(km * 1000.0).roundToInt()} m away"
    km < 100.0 -> String.format(Locale.US, "%.1f km away", km)
    else -> "${km.roundToInt()} km away"
}

private fun hasLocationPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
}

@SuppressLint("MissingPermission")
private fun fetchBestLastKnownLocation(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    var best: Location? = null
    for (provider in providers) {
        val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (best == null || loc.accuracy < best.accuracy || loc.time > best.time + 120_000L) {
            best = loc
        }
    }
    return best?.let { it.latitude to it.longitude }
}

@Composable
fun FoodPinMapTab(
    allSpots: List<FoodSpotRank>,
    communityFeed: List<CommunityTastePost>,
    followedUids: Set<String>,
    currentUserId: String,
    cities: List<String>,
    selectedCity: String,
    onSelectCity: (String) -> Unit,
    currency: String,
    onAddSpot: () -> Unit,
    onMarkBeenAndRank: (FoodSpotRank) -> Unit,
    onRepositionSpot: (spotId: String, lat: Double, lng: Double) -> Unit,
    onOpenFoodieProfile: (uid: String, name: String) -> Unit,
    onBookmarkFeedPost: (CommunityTastePost) -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val density = LocalDensity.current

    var mapLayer by remember { mutableStateOf("MY") } // MY, FRIENDS, COMMUNITY
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, BEEN, WANT_TO_TRY
    var selectedSpotId by remember { mutableStateOf<String?>(null) }
    var selectedFeedPostId by remember { mutableStateOf<String?>(null) }
    var repositioningSpotId by remember { mutableStateOf<String?>(null) }
    var userLocation by remember { mutableStateOf(fetchBestLastKnownLocation(context)) }
    var locationNotice by remember { mutableStateOf<String?>(null) }

    val filteredSpots = remember(allSpots, selectedCity, statusFilter, mapLayer) {
        if (mapLayer != "MY") emptyList()
        else allSpots.filter { spot ->
            val cityMatch = com.example.data.model.matchesCityFilter(spot.city, selectedCity)
            val statusMatch = statusFilter == "ALL" || spot.visitStatus == statusFilter
            cityMatch && statusMatch
        }
    }

    val filteredCommunityPosts = remember(communityFeed, followedUids, currentUserId, selectedCity, mapLayer) {
        if (mapLayer == "MY") emptyList()
        else communityFeed.filter { post ->
            val layerMatch = when (mapLayer) {
                "FRIENDS" -> post.userId in followedUids
                else -> post.userId != currentUserId
            }
            val cityMatch = com.example.data.model.matchesCityFilter(post.city, selectedCity)
            layerMatch && cityMatch
        }
    }

    val spotCoords = remember(filteredSpots) {
        filteredSpots.associate { it.id to FoodSpotGeocoder.resolveForDisplay(it) }
    }

    val postCoords = remember(filteredCommunityPosts) {
        filteredCommunityPosts.associate { post ->
            val coords = if (post.hasValidCoordinates()) {
                post.latitude to post.longitude
            } else {
                FoodSpotGeocoder.resolveForDisplay(
                    FoodSpotRank(
                        id = post.id,
                        restaurantName = post.restaurantName,
                        city = post.city
                    )
                )
            }
            post.id to coords
        }
    }

    val activePoints = remember(mapLayer, filteredSpots, spotCoords, filteredCommunityPosts, postCoords) {
        if (mapLayer == "MY") filteredSpots.mapNotNull { spotCoords[it.id] }
        else filteredCommunityPosts.mapNotNull { postCoords[it.id] }
    }

    val initialCenter = remember(activePoints, selectedCity) {
        if (activePoints.isNotEmpty()) {
            activePoints.map { it.first }.average() to activePoints.map { it.second }.average()
        } else if (selectedCity != "All Cities") {
            FoodSpotGeocoder.cityCenterFor(selectedCity)
        } else {
            12.9716 to 77.5946
        }
    }

    var centerLat by remember { mutableDoubleStateOf(initialCenter.first) }
    var centerLng by remember { mutableDoubleStateOf(initialCenter.second) }
    var zoom by remember { mutableDoubleStateOf(12.6) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            val loc = fetchBestLastKnownLocation(context)
            if (loc != null) {
                userLocation = loc
                centerLat = loc.first
                centerLng = loc.second
                zoom = 14.0
                locationNotice = null
            } else {
                locationNotice = "Turn on device GPS to show your blue dot."
            }
        } else {
            locationNotice = "Location permission denied — pins still work by city."
        }
    }

    LaunchedEffect(selectedCity, mapLayer) {
        selectedSpotId = null
        selectedFeedPostId = null
        repositioningSpotId = null
        if (activePoints.isNotEmpty()) {
            centerLat = activePoints.map { it.first }.average()
            centerLng = activePoints.map { it.second }.average()
            zoom = if (activePoints.size == 1) 14.2 else 12.4
        } else if (selectedCity != "All Cities") {
            val c = FoodSpotGeocoder.cityCenterFor(selectedCity)
            centerLat = c.first
            centerLng = c.second
            zoom = 12.0
        }
    }

    val selectedSpot = remember(filteredSpots, selectedSpotId) {
        filteredSpots.firstOrNull { it.id == selectedSpotId }
    }
    val selectedFeedPost = remember(filteredCommunityPosts, selectedFeedPostId) {
        filteredCommunityPosts.firstOrNull { it.id == selectedFeedPostId }
    }

    val friendsPinCount = remember(communityFeed, followedUids) {
        communityFeed.count { it.userId in followedUids }
    }
    val communityPinCount = remember(communityFeed, currentUserId) {
        communityFeed.count { it.userId != currentUserId }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Layer Switcher: My Pins | Friends | Community
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val layerOptions = listOf(
                Triple("MY", "My Pins (${allSpots.size})", Icons.Filled.Person),
                Triple("FRIENDS", "Friends ($friendsPinCount)", Icons.Filled.Group),
                Triple("COMMUNITY", "Club ($communityPinCount)", Icons.Filled.Public)
            )
            layerOptions.forEach { (key, label, icon) ->
                val active = mapLayer == key
                Surface(
                    color = if (active) tc.accentPrimary else tc.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { mapLayer = key }
                        .testTag("map_layer_${key.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Filter strip: Status (for My Pins) + Cities
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (mapLayer == "MY") {
                val statusChips = listOf(
                    "ALL" to "All (${allSpots.size})",
                    FoodVisitStatus.BEEN.key to "Been",
                    FoodVisitStatus.WANT_TO_TRY.key to "Want to Try"
                )
                items(statusChips) { (key, label) ->
                    val active = statusFilter == key
                    Surface(
                        color = if (active) tc.lemonSoft else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { statusFilter = key }
                            .testTag("map_filter_${key.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (cities.size > 2) {
                items(cities) { city ->
                    val active = city == selectedCity
                    Surface(
                        color = if (active) tc.accentSoft else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectCity(city) }
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) tc.accentPrimary else tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (repositioningSpotId != null) {
            Surface(
                color = tc.lemon,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap anywhere on the map to drop the pin",
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.lemonInk,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { repositioningSpotId = null },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Cancel", color = tc.lemonInk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive Embedded Slippy Tile Pin Map
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (tc.isDark) Color(0xFF1A1624) else Color(0xFFEBE7DF))
                .testTag("taste_embedded_pin_map")
        ) {
            val mapWidthPx = with(density) { maxWidth.toPx().toDouble() }.coerceAtLeast(1.0)
            val mapHeightPx = with(density) { maxHeight.toPx().toDouble() }.coerceAtLeast(1.0)

            val tileZoom = floor(zoom).toInt().coerceIn(10, 17)
            val zoomScale = 2.0.pow(zoom - tileZoom)
            val renderedTilePx = TILE_PX * zoomScale
            val (centerWorldX, centerWorldY) = latLngToWorld(centerLat, centerLng, zoom)
            val topLeftWorldX = centerWorldX - mapWidthPx / 2.0
            val topLeftWorldY = centerWorldY - mapHeightPx / 2.0

            val minTileX = floor(topLeftWorldX / renderedTilePx).toInt()
            val maxTileX = ceil((topLeftWorldX + mapWidthPx) / renderedTilePx).toInt()
            val minTileY = floor(topLeftWorldY / renderedTilePx).toInt()
            val maxTileY = ceil((topLeftWorldY + mapHeightPx) / renderedTilePx).toInt()
            val maxTileIndex = (1 shl tileZoom) - 1

            val tileStyle = if (tc.isDark) "dark_all" else "rastertiles/voyager"

            // Subtle architectural map grid fallback behind tiles
            val gridLineColor = if (tc.isDark) Color(0xFF2D253D) else Color(0xFFDAD3C6)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 64.dp.toPx()
                var gx = 0f
                while (gx < size.width) {
                    drawLine(gridLineColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(gridLineColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }
            }

            // Interactive gesture layer + OSM/CARTO raster tiles
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(repositioningSpotId) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom + ln(gestureZoom.toDouble()) / ln(2.0))
                                .coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val (wx, wy) = latLngToWorld(centerLat, centerLng, zoom)
                            val (newLat, newLng) = worldToLatLng(wx - pan.x, wy - pan.y, zoom)
                            centerLat = newLat
                            centerLng = newLng
                            zoom = nextZoom
                        }
                    }
                    .pointerInput(repositioningSpotId, centerLat, centerLng, zoom) {
                        detectTapGestures { offset ->
                            val movingId = repositioningSpotId
                            if (movingId != null) {
                                val (cwx, cwy) = latLngToWorld(centerLat, centerLng, zoom)
                                val tappedWorldX = cwx - mapWidthPx / 2.0 + offset.x
                                val tappedWorldY = cwy - mapHeightPx / 2.0 + offset.y
                                val (newLat, newLng) = worldToLatLng(tappedWorldX, tappedWorldY, zoom)
                                onRepositionSpot(movingId, newLat, newLng)
                                repositioningSpotId = null
                            } else {
                                selectedSpotId = null
                                selectedFeedPostId = null
                            }
                        }
                    }
            ) {
                for (tx in minTileX..maxTileX) {
                    for (ty in minTileY..maxTileY) {
                        if (ty < 0 || ty > maxTileIndex) continue
                        val wrappedTx = ((tx % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
                        val screenX = (tx * renderedTilePx - topLeftWorldX).roundToInt()
                        val screenY = (ty * renderedTilePx - topLeftWorldY).roundToInt()
                        val tileSizeDp = with(density) { (renderedTilePx + 1.5).toFloat().toDp() }
                        val tileUrl = "https://basemaps.cartocdn.com/$tileStyle/$tileZoom/$wrappedTx/$ty@2x.png"

                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(tileUrl)
                                .addHeader("User-Agent", "SaveyoAndroidApp/1.0")
                                .crossfade(false)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .offset { IntOffset(screenX, screenY) }
                                .size(tileSizeDp)
                        )
                    }
                }

                // Plotted Personal Food Spot Pins
                filteredSpots.forEach { spot ->
                    val (lat, lng) = spotCoords[spot.id] ?: return@forEach
                    val (wx, wy) = latLngToWorld(lat, lng, zoom)
                    val px = wx - topLeftWorldX
                    val py = wy - topLeftWorldY

                    if (px in -120.0..(mapWidthPx + 120.0) && py in -120.0..(mapHeightPx + 120.0)) {
                        val isSelected = spot.id == selectedSpotId
                        val isBeen = spot.visitStatus == FoodVisitStatus.BEEN.key
                        val pinHalfWidthPx = with(density) { 46.dp.toPx() }
                        val pinHeightPx = with(density) { 44.dp.toPx() }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (px - pinHalfWidthPx).roundToInt(),
                                        (py - pinHeightPx).roundToInt()
                                    )
                                }
                                .clickable {
                                    selectedFeedPostId = null
                                    selectedSpotId = spot.id
                                    centerLat = lat
                                    centerLng = lng
                                }
                                .testTag("map_pin_${spot.id}")
                        ) {
                            Surface(
                                color = when {
                                    isSelected -> tc.inkPrimary
                                    isBeen -> tc.lemon
                                    else -> tc.accentPrimary
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.5.dp,
                                    color = if (isSelected) tc.lemon else Color.White
                                ),
                                shadowElevation = if (isSelected) 8.dp else 4.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    if (isBeen) {
                                        val rankNum = allSpots
                                            .filter { it.visitStatus == FoodVisitStatus.BEEN.key }
                                            .sortedByDescending { it.rankScore }
                                            .indexOfFirst { it.id == spot.id }
                                            .takeIf { it >= 0 }
                                            ?.plus(1)
                                        Text(
                                            text = rankNum?.let { "#$it" } ?: TasteSentimentTier.fromKey(spot.sentimentTier).emojiLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) tc.lemon else tc.lemonInk,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = "Want to Try pin",
                                            tint = if (isSelected) tc.lemon else Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = spot.restaurantName.take(12),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isSelected -> Color.White
                                            isBeen -> tc.lemonInk
                                            else -> Color.White
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .shadow(2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(if (isBeen) tc.inkPrimary else tc.accentPrimary)
                            )
                        }
                    }
                }

                // Plotted Friends & Community Pins
                filteredCommunityPosts.forEach { post ->
                    val (lat, lng) = postCoords[post.id] ?: return@forEach
                    val (wx, wy) = latLngToWorld(lat, lng, zoom)
                    val px = wx - topLeftWorldX
                    val py = wy - topLeftWorldY

                    if (px in -120.0..(mapWidthPx + 120.0) && py in -120.0..(mapHeightPx + 120.0)) {
                        val isSelected = post.id == selectedFeedPostId
                        val pinHalfWidthPx = with(density) { 50.dp.toPx() }
                        val pinHeightPx = with(density) { 44.dp.toPx() }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (px - pinHalfWidthPx).roundToInt(),
                                        (py - pinHeightPx).roundToInt()
                                    )
                                }
                                .clickable {
                                    selectedSpotId = null
                                    selectedFeedPostId = post.id
                                    centerLat = lat
                                    centerLng = lng
                                }
                                .testTag("map_social_pin_${post.id}")
                        ) {
                            Surface(
                                color = if (isSelected) tc.inkPrimary else tc.accentPrimary,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.5.dp,
                                    color = if (isSelected) tc.lemon else Color.White
                                ),
                                shadowElevation = if (isSelected) 8.dp else 4.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = TasteSentimentTier.fromKey(post.sentimentTier).emojiLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc.lemon,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = post.restaurantName.take(12),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .shadow(2.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(tc.accentPrimary)
                            )
                        }
                    }
                }
                // Live User GPS Blue Dot (when foreground location is granted)
                userLocation?.let { (uLat, uLng) ->
                    val (uwx, uwy) = latLngToWorld(uLat, uLng, zoom)
                    val upx = uwx - topLeftWorldX
                    val upy = uwy - topLeftWorldY
                    if (upx in -60.0..(mapWidthPx + 60.0) && upy in -60.0..(mapHeightPx + 60.0)) {
                        val halfDotPx = with(density) { 14.dp.toPx() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (upx - halfDotPx).roundToInt(),
                                        (upy - halfDotPx).roundToInt()
                                    )
                                }
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2563EB).copy(alpha = 0.24f))
                                .testTag("map_user_gps_dot")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2563EB))
                            )
                        }
                    }
                }
            }

            // Zoom, Near Me GPS & Fit Controls (top-right overlay)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                MapControlButton(
                    icon = Icons.Filled.GpsFixed,
                    contentDescription = "Center on my GPS location",
                    testTag = "map_near_me_gps",
                    onClick = {
                        if (hasLocationPermission(context)) {
                            val loc = fetchBestLastKnownLocation(context)
                            if (loc != null) {
                                userLocation = loc
                                centerLat = loc.first
                                centerLng = loc.second
                                zoom = 14.0
                                locationNotice = null
                            } else {
                                locationNotice = "GPS fix unavailable right now."
                            }
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )
                MapControlButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Zoom in",
                    testTag = "map_zoom_in",
                    onClick = { zoom = (zoom + 1.0).coerceAtMost(MAX_ZOOM) }
                )
                MapControlButton(
                    icon = Icons.Filled.Remove,
                    contentDescription = "Zoom out",
                    testTag = "map_zoom_out",
                    onClick = { zoom = (zoom - 1.0).coerceAtLeast(MIN_ZOOM) }
                )
                MapControlButton(
                    icon = Icons.Filled.MyLocation,
                    contentDescription = "Fit all food pins",
                    testTag = "map_recenter",
                    onClick = {
                        if (activePoints.isNotEmpty()) {
                            centerLat = activePoints.map { it.first }.average()
                            centerLng = activePoints.map { it.second }.average()
                            zoom = if (activePoints.size == 1) 14.5 else 12.4
                        }
                    }
                )
            }

            // Attribution + optional GPS status pill (top-left)
            val pinCount = if (mapLayer == "MY") filteredSpots.size else filteredCommunityPosts.size
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Surface(
                    color = tc.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$pinCount pins · © OSM · CARTO",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                locationNotice?.let { msg ->
                    Surface(
                        color = tc.accentSoft.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { locationNotice = null }
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.accentPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Empty-state overlay if current layer has no pins
            if (pinCount == 0) {
                PorcelainCard(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = when (mapLayer) {
                            "FRIENDS" -> "No Friends' pins on the map yet"
                            "COMMUNITY" -> "No Club pins in this area yet"
                            else -> "Pin your favorite food spots on this map"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (mapLayer) {
                            "FRIENDS" -> "Follow foodies in the Taste Feed to see their ranked restaurants appear on your map."
                            "COMMUNITY" -> "When members share takes to the Taste Feed, their top spots pop up here."
                            else -> "Every restaurant you log is auto-geocoded and plotted here with its Clink score."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                    if (mapLayer == "MY") {
                        Spacer(Modifier.height(10.dp))
                        ElectricLemonButton(
                            text = "Log & Pin First Spot",
                            icon = Icons.Filled.Add,
                            onClick = onAddSpot,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Selected Personal Pin Floating Preview Card
            if (selectedSpot != null) {
                val isBeen = selectedSpot.visitStatus == FoodVisitStatus.BEEN.key
                val tier = TasteSentimentTier.fromKey(selectedSpot.sentimentTier)
                PorcelainCard(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .testTag("map_selected_spot_card")
                ) {
                    if (selectedSpot.photoBase64.isNotBlank()) {
                        MealPhotoBanner(
                            photoBase64 = selectedSpot.photoBase64,
                            contentDescription = "Dish photo at ${selectedSpot.restaurantName}",
                            height = 104.dp
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSpot.restaurantName,
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            val spotCoord = spotCoords[selectedSpot.id]
                            val distanceText = if (userLocation != null && spotCoord != null) {
                                formatDistanceLabel(
                                    haversineKm(userLocation!!.first, userLocation!!.second, spotCoord.first, spotCoord.second)
                                )
                            } else null
                            val loc = listOfNotNull(
                                selectedSpot.cuisine.takeIf { it.isNotBlank() },
                                selectedSpot.neighborhood.takeIf { it.isNotBlank() },
                                selectedSpot.city.takeIf { it.isNotBlank() },
                                distanceText
                            ).joinToString(" · ")
                            Text(
                                text = loc,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isBeen) {
                                StatusPill(
                                    text = tier.label,
                                    backgroundColor = tc.lemon,
                                    contentColor = tc.lemonInk
                                )
                            } else {
                                StatusPill(
                                    text = "Want to Try",
                                    backgroundColor = tc.accentSoft,
                                    contentColor = tc.accentPrimary
                                )
                            }
                            IconButton(
                                onClick = { selectedSpotId = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close pin card", tint = tc.inkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    val topDish = selectedSpot.signatureDishes.firstOrNull()
                    if (!topDish.isNullOrBlank() || selectedSpot.estimatedCostForTwo > 0.0) {
                        Spacer(Modifier.height(6.dp))
                        val detail = listOfNotNull(
                            topDish?.let { "Try: $it" },
                            selectedSpot.estimatedCostForTwo.takeIf { it > 0.0 }?.let {
                                "${FinancialEngine.formatCurrency(it, currency)} for 2"
                            }
                        ).joinToString(" · ")
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                openGoogleMapsDirections(
                                    context,
                                    "${selectedSpot.restaurantName}, ${selectedSpot.neighborhood}, ${selectedSpot.city}"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = "Directions", tint = tc.accentPrimary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Directions", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                        }

                        TextButton(
                            onClick = { repositioningSpotId = selectedSpot.id },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = "Adjust Pin", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Move Pin", color = tc.inkPrimary)
                        }

                        if (!isBeen) {
                            TextButton(
                                onClick = { onMarkBeenAndRank(selectedSpot) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.BookmarkAdded, contentDescription = "Mark Been", tint = tc.success, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rank", color = tc.success, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Selected Friend / Community Pin Floating Preview Card
            if (selectedFeedPost != null) {
                val tier = TasteSentimentTier.fromKey(selectedFeedPost.sentimentTier)
                PorcelainCard(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp)
                        .testTag("map_selected_social_card")
                ) {
                    if (selectedFeedPost.photoBase64.isNotBlank()) {
                        MealPhotoBanner(
                            photoBase64 = selectedFeedPost.photoBase64,
                            contentDescription = "Dish photo at ${selectedFeedPost.restaurantName}",
                            height = 104.dp
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedFeedPost.restaurantName,
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "By ${selectedFeedPost.authorName} · View Palate Match",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
                                        onOpenFoodieProfile(selectedFeedPost.userId, selectedFeedPost.authorName)
                                    }
                                    .padding(vertical = 2.dp)
                            )
                            val feedCoord = postCoords[selectedFeedPost.id]
                            val feedDist = if (userLocation != null && feedCoord != null) {
                                formatDistanceLabel(
                                    haversineKm(userLocation!!.first, userLocation!!.second, feedCoord.first, feedCoord.second)
                                )
                            } else null
                            Text(
                                text = listOfNotNull(
                                    selectedFeedPost.cuisine.takeIf { it.isNotBlank() },
                                    selectedFeedPost.city.takeIf { it.isNotBlank() },
                                    feedDist
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(
                                text = tier.label,
                                backgroundColor = tc.lemon,
                                contentColor = tc.lemonInk
                            )
                            IconButton(
                                onClick = { selectedFeedPostId = null },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close pin card", tint = tc.inkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (selectedFeedPost.topDish.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Try: ${selectedFeedPost.topDish}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (selectedFeedPost.unfilteredNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"${selectedFeedPost.unfilteredNote}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = tc.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                openGoogleMapsDirections(
                                    context,
                                    "${selectedFeedPost.restaurantName}, ${selectedFeedPost.city}"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = "Directions", tint = tc.accentPrimary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Directions", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                        }

                        TextButton(
                            onClick = { onBookmarkFeedPost(selectedFeedPost) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.BookmarkBorder, contentDescription = "Save to Want to Try", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Want to Try", color = tc.inkPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        shape = CircleShape,
        border = BorderStroke(1.dp, tc.border),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tc.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
