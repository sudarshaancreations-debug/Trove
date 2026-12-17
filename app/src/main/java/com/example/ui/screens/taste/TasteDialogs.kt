package com.example.ui.screens.taste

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.TastePhotoHelper
import com.example.core.TasteShareTarget
import com.example.data.domain.FinancialEngine
import com.example.data.domain.TasteRankEngine
import com.example.data.model.CLINK_LAUNCH_CITIES
import com.example.data.model.CuratedFoodList
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.POPULAR_FOOD_CUISINES
import com.example.data.model.TasteSentimentTier
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogFoodSpotDialog(
    initialSpot: FoodSpotRank? = null,
    forceBeenMode: Boolean = false,
    existingBeenSpots: List<FoodSpotRank>,
    defaultCity: String,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (FoodSpotRank, Boolean) -> Unit
) {
    val tc = LocalTroveColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var restaurantName by remember { mutableStateOf(initialSpot?.restaurantName.orEmpty()) }
    var city by remember { mutableStateOf(initialSpot?.city?.ifBlank { defaultCity } ?: defaultCity) }
    var neighborhood by remember { mutableStateOf(initialSpot?.neighborhood.orEmpty()) }
    var cuisine by remember { mutableStateOf(initialSpot?.cuisine?.ifBlank { POPULAR_FOOD_CUISINES.first() } ?: POPULAR_FOOD_CUISINES.first()) }
    var visitStatus by remember {
        mutableStateOf(
            if (forceBeenMode) FoodVisitStatus.BEEN
            else FoodVisitStatus.fromKey(initialSpot?.visitStatus ?: FoodVisitStatus.BEEN.key)
        )
    }
    var sentimentTier by remember {
        mutableStateOf(TasteSentimentTier.fromKey(initialSpot?.sentimentTier ?: TasteSentimentTier.LOVED.key))
    }
    var dishInput by remember { mutableStateOf("") }
    val dishes = remember {
        mutableStateListOf<String>().apply {
            addAll(initialSpot?.signatureDishes.orEmpty())
        }
    }
    var costText by remember {
        mutableStateOf(
            if ((initialSpot?.estimatedCostForTwo ?: 0.0) > 0.0) {
                initialSpot!!.estimatedCostForTwo.toInt().toString()
            } else ""
        )
    }
    var unfilteredNote by remember { mutableStateOf(initialSpot?.unfilteredNote.orEmpty()) }
    var shareToFeed by remember { mutableStateOf(initialSpot?.sharedToFeed ?: false) }
    var photoBase64 by remember { mutableStateOf(initialSpot?.photoBase64.orEmpty()) }
    var isEncodingPhoto by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingPhoto = true
                val encoded = TastePhotoHelper.encodeUriToCompactBase64(context, uri)
                if (!encoded.isNullOrBlank()) {
                    photoBase64 = encoded
                }
                isEncodingPhoto = false
            }
        }
    }

    // Inline "This or That" binary search ranking state
    var inRankStep by remember { mutableStateOf(false) }
    var lowIdx by remember { mutableIntStateOf(0) }
    var highIdx by remember { mutableIntStateOf(0) }
    var comparisonSteps by remember { mutableIntStateOf(0) }
    var tierPeers by remember { mutableStateOf<List<FoodSpotRank>>(emptyList()) }

    fun buildSpot(finalScore: Double, comparisonsDone: Int): FoodSpotRank {
        val parsedCost = costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val finalDishes = (dishes.toList() + dishInput.trim())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(15)
        return FoodSpotRank(
            id = initialSpot?.id.orEmpty(),
            userId = initialSpot?.userId.orEmpty(),
            restaurantName = restaurantName.trim(),
            city = city.trim().ifBlank { "Bengaluru" },
            neighborhood = neighborhood.trim(),
            cuisine = cuisine,
            visitStatus = visitStatus.key,
            sentimentTier = sentimentTier.key,
            rankScore = if (visitStatus == FoodVisitStatus.WANT_TO_TRY) 0.0 else finalScore,
            comparisonsCount = (initialSpot?.comparisonsCount ?: 0) + comparisonsDone,
            signatureDishes = finalDishes,
            unfilteredNote = unfilteredNote.trim(),
            estimatedCostForTwo = parsedCost,
            sharedToFeed = visitStatus == FoodVisitStatus.BEEN && shareToFeed,
            latitude = initialSpot?.latitude ?: 0.0,
            longitude = initialSpot?.longitude ?: 0.0,
            photoBase64 = photoBase64
        )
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
                .heightIn(max = 680.dp)
        ) {
            if (inRankStep && lowIdx < highIdx && tierPeers.isNotEmpty()) {
                val midIdx = (lowIdx + highIdx) / 2
                val opponent = tierPeers[midIdx]
                val candidateName = restaurantName.trim().ifBlank { "New Spot" }
                val candidateDish = dishes.firstOrNull() ?: dishInput.trim()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This or That",
                                style = MaterialTheme.typography.headlineSmall,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Step ${comparisonSteps + 1} · Pick the spot you'd crave again first",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                        StatusPill(
                            text = sentimentTier.label,
                            backgroundColor = tc.accentSoft,
                            contentColor = tc.accentPrimary
                        )
                    }

                    BattleChoiceCard(
                        badge = "NEW SPOT",
                        name = candidateName,
                        subtitle = "$cuisine · ${normalizeClinkCity(city.ifBlank { "Bangalore" })}",
                        dish = candidateDish,
                        rankBadgeText = null,
                        onClick = {
                            val nextHigh = midIdx
                            val steps = comparisonSteps + 1
                            if (lowIdx >= nextHigh) {
                                val score = TasteRankEngine.computeInsertionScore(sentimentTier, tierPeers, lowIdx)
                                onSave(buildSpot(score, steps), shareToFeed)
                            } else {
                                highIdx = nextHigh
                                comparisonSteps = steps
                            }
                        },
                        modifier = Modifier.testTag("rank_pick_new_spot")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = tc.lemon,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.lemonInk,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val opponentGlobalRank = existingBeenSpots.indexOfFirst { it.id == opponent.id }.takeIf { it >= 0 }?.plus(1)
                    BattleChoiceCard(
                        badge = "YOUR RANKED SPOT",
                        name = opponent.restaurantName,
                        subtitle = "${opponent.cuisine} · ${normalizeClinkCity(opponent.city)}",
                        dish = opponent.signatureDishes.firstOrNull().orEmpty(),
                        rankBadgeText = opponentGlobalRank?.let { "#$it" } ?: TasteSentimentTier.fromKey(opponent.sentimentTier).emojiLabel,
                        onClick = {
                            val nextLow = midIdx + 1
                            val steps = comparisonSteps + 1
                            if (nextLow >= highIdx) {
                                val score = TasteRankEngine.computeInsertionScore(sentimentTier, tierPeers, nextLow)
                                onSave(buildSpot(score, steps), shareToFeed)
                            } else {
                                lowIdx = nextLow
                                comparisonSteps = steps
                            }
                        },
                        modifier = Modifier.testTag("rank_pick_existing_spot")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { inRankStep = false }) {
                            Text("Back to Details", color = tc.inkMuted)
                        }
                        TextButton(
                            onClick = {
                                val fallback = TasteRankEngine.computeInsertionScore(sentimentTier, tierPeers, midIdx)
                                onSave(buildSpot(fallback, comparisonSteps), shareToFeed)
                            }
                        ) {
                            Text("Skip & Place in Tier", color = tc.accentPrimary)
                        }
                    }
                }
            } else {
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
                            text = when {
                                forceBeenMode -> "Mark Been & Rank"
                                initialSpot != null -> "Edit Food Spot"
                                else -> "Log a Food Spot"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = tc.inkMuted)
                        }
                    }

                    // Visit Status Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FoodVisitStatus.entries.forEach { status ->
                            val selected = visitStatus == status
                            Surface(
                                color = if (selected) tc.accentPrimary else tc.card,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (selected) tc.accentPrimary else tc.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { visitStatus = status }
                                    .testTag("spot_status_${status.key.lowercase()}")
                            ) {
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = restaurantName,
                        onValueChange = { restaurantName = it },
                        label = { Text("Restaurant or Stall Name") },
                        placeholder = { Text("e.g., CTR Shri Sagar, Bawarchi, Third Wave") },
                        singleLine = true,
                        colors = tasteFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spot_name_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CLINK_LAUNCH_CITIES.forEach { presetCity ->
                            val selected = normalizeClinkCity(city).equals(presetCity, ignoreCase = true)
                            Surface(
                                color = if (selected) tc.accentSoft else tc.card,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (selected) tc.accentPrimary else tc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { city = presetCity }
                                    .testTag("spot_city_chip_${presetCity.lowercase()}")
                            ) {
                                Text(
                                    text = presetCity,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) tc.accentPrimary else tc.inkPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            placeholder = { Text("Bangalore or Hyderabad") },
                            singleLine = true,
                            colors = tasteFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = neighborhood,
                            onValueChange = { neighborhood = it },
                            label = { Text("Area / Locality") },
                            placeholder = { Text("Indiranagar / Jubilee Hills") },
                            singleLine = true,
                            colors = tasteFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Cuisine",
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.inkMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(POPULAR_FOOD_CUISINES) { item ->
                            val selected = cuisine == item
                            Surface(
                                color = if (selected) tc.accentSoft else tc.card,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (selected) tc.accentPrimary else tc.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { cuisine = item }
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) tc.accentPrimary else tc.inkPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (visitStatus == FoodVisitStatus.BEEN) {
                        Text(
                            text = "How did the meal feel? (No stars, no numbers)",
                            style = MaterialTheme.typography.labelMedium,
                            color = tc.inkMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TasteSentimentTier.entries.forEach { tier ->
                                val selected = sentimentTier == tier
                                val tintBg = when (tier) {
                                    TasteSentimentTier.LOVED -> if (selected) tc.success else tc.successSoft
                                    TasteSentimentTier.FINE -> if (selected) tc.warning else tc.warningSoft
                                    TasteSentimentTier.SKIP -> if (selected) tc.alert else tc.alertSoft
                                }
                                val tintFg = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    tier == TasteSentimentTier.LOVED -> tc.success
                                    tier == TasteSentimentTier.FINE -> tc.warning
                                    else -> tc.alert
                                }
                                Surface(
                                    color = tintBg,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { sentimentTier = tier }
                                        .testTag("spot_tier_${tier.key.lowercase()}")
                                ) {
                                    Text(
                                        text = tier.emojiLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tintFg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Dish-level logger
                    Text(
                        text = "Dishes Tried / Must-Order",
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.inkMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dishInput,
                            onValueChange = { dishInput = it },
                            placeholder = { Text("e.g., Benne Masala Dosa") },
                            singleLine = true,
                            colors = tasteFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("spot_dish_input")
                        )
                        IconButton(
                            onClick = {
                                val trimmed = dishInput.trim()
                                if (trimmed.isNotBlank() && trimmed !in dishes && dishes.size < 15) {
                                    dishes.add(trimmed)
                                    dishInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tc.accentSoft)
                                .testTag("spot_add_dish_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add dish", tint = tc.accentPrimary)
                        }
                    }
                    if (dishes.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dishes.forEach { dish ->
                                Surface(
                                    color = tc.lemonSoft,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, tc.border)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = dish,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tc.inkPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $dish",
                                            tint = tc.inkMuted,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { dishes.remove(dish) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = costText,
                        onValueChange = { raw -> costText = raw.filter { it.isDigit() || it == '.' } },
                        label = { Text("Estimated Cost for Two ($currency)") },
                        placeholder = { Text("650") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = tasteFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = unfilteredNote,
                        onValueChange = { unfilteredNote = it },
                        label = { Text("Unfiltered Take (Zero Hype)") },
                        placeholder = { Text("Crisp edges, skip the wait after 9 AM, worth every rupee...") },
                        minLines = 2,
                        maxLines = 4,
                        colors = tasteFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Meal Photo Picker (zero storage permission Android Photo Picker)
                    if (photoBase64.isNotBlank()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            MealPhotoBanner(
                                photoBase64 = photoBase64,
                                contentDescription = "Selected meal photo",
                                height = 140.dp
                            )
                            IconButton(
                                onClick = { photoBase64 = "" },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tc.surface.copy(alpha = 0.9f))
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = tc.inkPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isEncodingPhoto,
                            border = BorderStroke(1.dp, tc.border),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spot_pick_photo_button")
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEncodingPhoto) "Optimizing meal photo..." else "Add Dish Photo (Optional)",
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (visitStatus == FoodVisitStatus.BEEN) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tc.card)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Share to Taste Feed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary
                                )
                                Text(
                                    text = "Post where you went, what you ordered & how it felt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                            }
                            Switch(
                                checked = shareToFeed,
                                onCheckedChange = { shareToFeed = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = tc.accentPrimary),
                                modifier = Modifier.testTag("spot_share_feed_toggle")
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    val peersInTier = remember(existingBeenSpots, sentimentTier, initialSpot?.id) {
                        existingBeenSpots
                            .filter { it.id != initialSpot?.id && it.sentimentTier == sentimentTier.key }
                            .sortedByDescending { it.rankScore }
                    }
                    val willCompare = visitStatus == FoodVisitStatus.BEEN && peersInTier.isNotEmpty()

                    ElectricLemonButton(
                        text = when {
                            visitStatus == FoodVisitStatus.WANT_TO_TRY -> "Save to Want to Try"
                            willCompare -> "Next: Rank This or That"
                            else -> "Save Ranked Spot"
                        },
                        icon = if (willCompare) Icons.Filled.CompareArrows else Icons.Filled.Check,
                        enabled = restaurantName.isNotBlank(),
                        onClick = {
                            if (willCompare) {
                                tierPeers = peersInTier
                                lowIdx = 0
                                highIdx = peersInTier.size
                                comparisonSteps = 0
                                inRankStep = true
                            } else {
                                val score = if (initialSpot != null && initialSpot.visitStatus == FoodVisitStatus.BEEN.key && !forceBeenMode) {
                                    initialSpot.rankScore.coerceIn(sentimentTier.minScore, sentimentTier.maxScore)
                                } else {
                                    sentimentTier.defaultScore
                                }
                                onSave(buildSpot(score, 0), shareToFeed)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spot_save_button")
                    )
                }
            }
        }
    }
}

@Composable
fun HeadToHeadBattleDialog(
    beenSpots: List<FoodSpotRank>,
    currency: String,
    onPickWinner: (winner: FoodSpotRank, loser: FoodSpotRank) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    var shuffleSeed by remember { mutableIntStateOf(0) }
    val pair = remember(beenSpots, shuffleSeed) {
        if (shuffleSeed == 0) {
            TasteRankEngine.pickNextBattlePair(beenSpots)
        } else {
            val shuffled = beenSpots.shuffled()
            if (shuffled.size >= 2) shuffled[0] to shuffled[1] else null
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
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "This or That · No Stars, No Numbers",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the meal you'd crave again tonight to move it up your rank",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close battle", tint = tc.inkMuted)
                    }
                }

                if (pair == null) {
                    Text(
                        text = "Log at least 2 visited spots to start this-or-that ranking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tc.inkMuted
                    )
                } else {
                    val (left, right) = pair
                    val leftRank = beenSpots.indexOfFirst { it.id == left.id }.takeIf { it >= 0 }?.plus(1)
                    val rightRank = beenSpots.indexOfFirst { it.id == right.id }.takeIf { it >= 0 }?.plus(1)
                    BattleChoiceCard(
                        badge = TasteSentimentTier.fromKey(left.sentimentTier).label.uppercase(),
                        name = left.restaurantName,
                        subtitle = buildString {
                            append("${left.cuisine} · ${normalizeClinkCity(left.city)}")
                            if (left.estimatedCostForTwo > 0) {
                                append(" · ${FinancialEngine.formatCurrency(left.estimatedCostForTwo, currency)}")
                            }
                        },
                        dish = left.signatureDishes.firstOrNull().orEmpty(),
                        rankBadgeText = leftRank?.let { "#$it" } ?: "—",
                        onClick = {
                            onPickWinner(left, right)
                            shuffleSeed += 1
                        },
                        modifier = Modifier.testTag("battle_pick_left")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(color = tc.lemon, shape = CircleShape) {
                            Text(
                                text = "VS",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.lemonInk,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    BattleChoiceCard(
                        badge = TasteSentimentTier.fromKey(right.sentimentTier).label.uppercase(),
                        name = right.restaurantName,
                        subtitle = buildString {
                            append("${right.cuisine} · ${normalizeClinkCity(right.city)}")
                            if (right.estimatedCostForTwo > 0) {
                                append(" · ${FinancialEngine.formatCurrency(right.estimatedCostForTwo, currency)}")
                            }
                        },
                        dish = right.signatureDishes.firstOrNull().orEmpty(),
                        rankBadgeText = rightRank?.let { "#$it" } ?: "—",
                        onClick = {
                            onPickWinner(right, left)
                            shuffleSeed += 1
                        },
                        modifier = Modifier.testTag("battle_pick_right")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { shuffleSeed += 1 },
                            border = BorderStroke(1.dp, tc.border)
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Different Pair", color = tc.inkPrimary)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Done", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleChoiceCard(
    badge: String,
    name: String,
    subtitle: String,
    dish: String,
    rankBadgeText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, tc.accentPrimary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (dish.isNotBlank()) {
                    Text(
                        text = "Ordered: $dish",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (rankBadgeText != null) {
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(tc.accentSoft)
                ) {
                    Text(
                        text = rankBadgeText,
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(tc.lemonSoft)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = tc.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CreateFoodListDialog(
    allSpots: List<FoodSpotRank>,
    defaultCity: String,
    onDismiss: () -> Unit,
    onCreate: (title: String, city: String, description: String, spotIds: List<String>) -> Unit
) {
    val tc = LocalTroveColors.current
    var title by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(defaultCity) }
    var description by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "New Curated Food List",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("List Title") },
                    placeholder = { Text("e.g., Best Biryani in Hyderabad") },
                    singleLine = true,
                    colors = tasteFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("list_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CLINK_LAUNCH_CITIES.forEach { preset ->
                        val selected = normalizeClinkCity(city).equals(preset, ignoreCase = true)
                        Surface(
                            color = if (selected) tc.accentSoft else tc.card,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (selected) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { city = preset }
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) tc.accentPrimary else tc.inkPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City or Vibe") },
                    placeholder = { Text("Bangalore / Hyderabad / Late-Night Eats") },
                    singleLine = true,
                    colors = tasteFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Note") },
                    placeholder = { Text("Zero hype, tested personally...") },
                    maxLines = 2,
                    colors = tasteFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (allSpots.isNotEmpty()) {
                    Text(
                        text = "Include Spots (${selectedIds.size} selected)",
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.inkMuted
                    )
                    allSpots.take(25).forEach { spot ->
                        val checked = spot.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (checked) selectedIds.remove(spot.id) else selectedIds.add(spot.id)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selectedIds.add(spot.id) else selectedIds.remove(spot.id)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = tc.accentPrimary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spot.restaurantName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary
                                )
                                Text(
                                    text = "${spot.cuisine} · ${spot.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = tc.inkMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = { onCreate(title.trim(), city.trim(), description.trim(), selectedIds.toList()) },
                        colors = ButtonDefaults.buttonColors(containerColor = tc.accentPrimary),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("list_save_button")
                    ) {
                        Text("Create List")
                    }
                }
            }
        }
    }
}

@Composable
fun ManageListSpotsDialog(
    list: CuratedFoodList,
    allSpots: List<FoodSpotRank>,
    onToggleSpot: (CuratedFoodList, String) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Spots in \"${list.title}\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (allSpots.isEmpty()) {
                    Text(
                        text = "Log a few food spots first to add them to this curated list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                } else {
                    allSpots.forEach { spot ->
                        val included = spot.id in list.spotIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleSpot(list, spot.id) }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = included,
                                onCheckedChange = { onToggleSpot(list, spot.id) },
                                colors = CheckboxDefaults.colors(checkedColor = tc.accentPrimary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spot.restaurantName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary
                                )
                                Text(
                                    text = "${spot.cuisine} · ${normalizeClinkCity(spot.city)} · ${TasteSentimentTier.fromKey(spot.sentimentTier).label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.inkMuted
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Done", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShareTasteTargetDialog(
    title: String,
    subtitle: String,
    onSelectTarget: (TasteShareTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close share sheet", tint = tc.inkMuted)
                    }
                }

                ShareTargetRow(
                    label = "Share to WhatsApp",
                    description = "Send editorial rank card + dish caption directly to a chat or group",
                    badge = "WHATSAPP",
                    highlight = true,
                    onClick = { onSelectTarget(TasteShareTarget.WHATSAPP) },
                    modifier = Modifier.testTag("share_target_whatsapp")
                )
                ShareTargetRow(
                    label = "Share to Instagram Stories",
                    description = "Full-bleed 9:16 zero-star story card ready to post",
                    badge = "STORIES",
                    highlight = false,
                    onClick = { onSelectTarget(TasteShareTarget.INSTAGRAM_STORIES) },
                    modifier = Modifier.testTag("share_target_instagram")
                )
                ShareTargetRow(
                    label = "More Apps",
                    description = "Save image or share via any messaging or social app",
                    badge = "SYSTEM",
                    highlight = false,
                    onClick = { onSelectTarget(TasteShareTarget.SYSTEM) },
                    modifier = Modifier.testTag("share_target_system")
                )
            }
        }
    }
}

@Composable
private fun ShareTargetRow(
    label: String,
    description: String,
    badge: String,
    highlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    Surface(
        color = if (highlight) tc.lemonSoft else tc.card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (highlight) tc.accentPrimary else tc.border),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = badge,
                backgroundColor = if (highlight) tc.lemon else tc.accentSoft,
                contentColor = if (highlight) tc.lemonInk else tc.accentPrimary
            )
        }
    }
}

@Composable
private fun tasteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalTroveColors.current.accentPrimary,
    unfocusedBorderColor = LocalTroveColors.current.border,
    focusedTextColor = LocalTroveColors.current.inkPrimary,
    unfocusedTextColor = LocalTroveColors.current.inkPrimary,
    focusedLabelColor = LocalTroveColors.current.accentPrimary,
    unfocusedLabelColor = LocalTroveColors.current.inkMuted
)

