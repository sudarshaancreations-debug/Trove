package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TrovePreferences
import com.example.data.domain.FinancialEngine
import com.example.data.model.CompanionProgressEngine
import com.example.data.model.CoreCategory
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.data.model.LifestyleRecommendation
import com.example.data.model.NaturalLanguageSearchResult
import com.example.data.model.SavedContentItem
import com.example.ui.components.CompanionWorldHeroCard
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.GroundedResearchCard
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TroveTab
import com.example.ui.components.WeeklyLeaderboardDialog
import com.example.ui.components.WeeklyProofAndShareDialog
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.adaptive.AmberEstimate
import com.example.ui.theme.adaptive.AmberSoft
import com.example.ui.theme.adaptive.DeepPlum
import com.example.ui.theme.adaptive.ElectricLemon
import com.example.ui.theme.adaptive.ElectricLemonSoft
import com.example.ui.theme.adaptive.HeatherSoft
import com.example.ui.theme.adaptive.MutedPlum
import com.example.ui.theme.adaptive.PorcelainBeige
import com.example.ui.theme.adaptive.PorcelainCard
import com.example.ui.theme.adaptive.PorcelainSurface
import com.example.ui.theme.adaptive.RoyalAmethyst
import com.example.ui.theme.adaptive.SageSoft
import com.example.ui.theme.adaptive.SageSuccess
import com.example.ui.theme.adaptive.SandBorder
import com.example.ui.theme.adaptive.TerracottaAlert
import com.example.ui.theme.adaptive.TerracottaSoft
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TroveDashboardState
import java.util.Calendar

@Composable
fun HomeScreen(
    state: TroveDashboardState,
    searchState: AiTaskState<NaturalLanguageSearchResult>,
    recommendationsState: AiTaskState<List<LifestyleRecommendation>>,
    groundedResearchState: GroundedResearchState = GroundedResearchState.Idle,
    onSearchSubmit: (String) -> Unit,
    onClearSearch: () -> Unit,
    onRunGroundedResearch: (String, GroundedResearchMode, Double?, Double?) -> Unit = { _, _, _, _ -> },
    onClearGroundedResearch: () -> Unit = {},
    onRefreshRecommendations: () -> Unit,
    onNavigateTab: (TroveTab) -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenItem: (SavedContentItem) -> Unit,
    onOpenCalendar: () -> Unit,
    rankedSpotsCount: Int = 0,
    onOpenTasteClub: () -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val currency = state.profile.currency
    var companionStreak by remember { mutableStateOf(TrovePreferences.getCompanionStreakState(context)) }
    var showLeaderboardDialog by remember { mutableStateOf(false) }
    var showWeeklyProofDialog by remember { mutableStateOf(false) }

    val tastePrefs = remember(state.profile.displayName) {
        TrovePreferences.getTasteProfilePrefs(context, state.profile.displayName)
    }
    val weeklyProof = remember(
        state.profile.displayName,
        companionStreak,
        rankedSpotsCount,
        state.savedItems.size,
        state.expenses.size,
        state.safeToSpend,
        currency
    ) {
        val effectiveBudget = (state.safeToSpend.safeToSpend + state.safeToSpend.totalActualSpent)
            .coerceAtLeast(1.0)
        CompanionProgressEngine.buildWeeklyProof(
            displayName = state.profile.displayName,
            streak = companionStreak,
            rankedSpotsCount = rankedSpotsCount,
            savedItemsCount = state.savedItems.size,
            expensesCount = state.expenses.size,
            safeToSpend = state.safeToSpend.safeToSpend,
            monthlyBudget = effectiveBudget,
            currency = currency
        )
    }
    val leaderboardEntries = remember(
        state.profile.displayName,
        tastePrefs.handle,
        tastePrefs.selectedCity,
        weeklyProof.totalXp,
        companionStreak.currentStreakDays,
        rankedSpotsCount,
        companionStreak.preset
    ) {
        CompanionProgressEngine.buildLeaderboard(
            currentUserName = state.profile.displayName,
            currentUserHandle = tastePrefs.handle,
            currentCity = tastePrefs.selectedCity,
            userXp = weeklyProof.totalXp,
            userStreak = companionStreak.currentStreakDays,
            userSpots = rankedSpotsCount,
            userPreset = companionStreak.preset
        )
    }
    val myLeaderboardRank = remember(leaderboardEntries) {
        leaderboardEntries.indexOfFirst { it.isCurrentUser }.let { if (it >= 0) it + 1 else 1 }
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Header (matches user reference)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedPlum
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = RoyalAmethyst,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = state.profile.displayName.ifBlank { "Explorer" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = DeepPlum,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onOpenTasteClub,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ElectricLemonSoft)
                            .testTag("home_taste_club_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restaurant,
                            contentDescription = "Open Taste Club food rankings",
                            tint = DeepPlum
                        )
                    }
                    IconButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PorcelainSurface)
                            .testTag("home_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Open Personal Life Calendar",
                            tint = RoyalAmethyst
                        )
                    }
                }
            }
        }

        // 1b. First-3-Seconds Interactive 3D Companion World, Streak & Weekly Proof Hero
        item {
            CompanionWorldHeroCard(
                streak = companionStreak,
                proof = weeklyProof,
                leaderboardRank = myLeaderboardRank,
                onSelectPreset = { preset ->
                    companionStreak = TrovePreferences.setCompanionPreset(context, preset)
                },
                onDailyCheckIn = {
                    companionStreak = TrovePreferences.recordDailyCompanionCheckIn(context)
                },
                onOpenLeaderboard = { showLeaderboardDialog = true },
                onOpenWeeklyProof = { showWeeklyProofDialog = true }
            )
        }

        // 2. Smart Natural-Language Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search trips, recipes, affordable movies, cards...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedPlum,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Smart AI Search",
                        tint = MutedPlum
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSearchSubmit(searchQuery) },
                                modifier = Modifier.testTag("home_search_submit")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Ask Saveyo AI",
                                    tint = RoyalAmethyst
                                )
                            }
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    onClearSearch()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = MutedPlum
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PorcelainSurface,
                    unfocusedContainerColor = PorcelainSurface,
                    focusedBorderColor = RoyalAmethyst,
                    unfocusedBorderColor = SandBorder,
                    focusedTextColor = DeepPlum,
                    unfocusedTextColor = DeepPlum
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchQuery) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
            // Quick example NL search chips
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val prompts = listOf(
                    "Within my budget",
                    "Saved travel",
                    "Recipes I saved",
                    "Best card discount"
                )
                items(prompts) { suggestion ->
                    Surface(
                        color = PorcelainSurface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                searchQuery = suggestion
                                onSearchSubmit(suggestion)
                            }
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepPlum,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 2b. Natural Language Search Results Panel
        if (searchState !is AiTaskState.Idle) {
            item {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = PorcelainSurface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = RoyalAmethyst,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Smart Retrieval",
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepPlum
                            )
                        }
                        TextButton(onClick = onClearSearch) {
                            Text("Dismiss", color = RoyalAmethyst)
                        }
                    }
                    when (searchState) {
                        is AiTaskState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = RoyalAmethyst,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Searching saved items, budgets & card deals...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        }

                        is AiTaskState.Error -> {
                            Text(
                                text = searchState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = TerracottaAlert
                            )
                        }

                        is AiTaskState.Success -> {
                            val res = searchState.data
                            Text(
                                text = res.answerSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeepPlum
                            )
                            if (res.budgetInsight.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Budget note: ${res.budgetInsight}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                            if (res.cardTip.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                StatusPill(
                                    text = res.cardTip,
                                    backgroundColor = ElectricLemonSoft,
                                    contentColor = DeepPlum
                                )
                            }
                            val matchedItems = state.savedItems.filter { it.id in res.matchedItemIds }
                            if (matchedItems.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                matchedItems.forEach { matched ->
                                    Surface(
                                        color = PorcelainCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SandBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onOpenItem(matched) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = matched.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = DeepPlum
                                                )
                                                Text(
                                                    text = "${CoreCategory.fromKey(matched.primaryCategory).displayName} · Est. ${FinancialEngine.formatCurrency(matched.estimatedCost, currency)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MutedPlum
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Open item",
                                                tint = RoyalAmethyst,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AiTaskState.Idle -> Unit
                    }
                }
            }
        }

        // 2c. Live Web & Google Maps Grounded Deep Research
        item {
            GroundedResearchCard(
                researchState = groundedResearchState,
                defaultMode = GroundedResearchMode.DEEP_RESEARCH,
                onRunResearch = onRunGroundedResearch,
                onClear = onClearGroundedResearch
            )
        }

        // 3. Botanical Editorial Hero Card ("Your Creative Space" + Electric Lemon CTA)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_botanical_hero_1795963329988),
                    contentDescription = "Saveyo lifestyle hero artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    PorcelainBeige.copy(alpha = 0.94f),
                                    PorcelainBeige.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth(0.65f)) {
                            Text(
                                text = "Your\nCurated\nSpace",
                                style = MaterialTheme.typography.headlineLarge,
                                color = DeepPlum,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Import reels, links & screenshots into budget-smart plans.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                        ElectricLemonButton(
                            text = "Import with AI",
                            onClick = { onNavigateTab(TroveTab.ADD) },
                            modifier = Modifier.testTag("home_import_ai_button")
                        )
                    }
                }
            }
        }

        // 4. Safe-to-Spend & Spending Overview Snapshot
        item {
            val safe = state.safeToSpend
            PorcelainCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNavigateTab(TroveTab.SPENDING) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Safe-to-Spend (Estimate)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedPlum
                        )
                        Text(
                            text = FinancialEngine.formatCurrency(safe.safeToSpend, currency),
                            style = MaterialTheme.typography.displayMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = "Spent ${FinancialEngine.formatCurrency(safe.totalActualSpent, currency)}",
                        backgroundColor = if (safe.budgetUsedRatio > 0.85f) TerracottaSoft else ElectricLemonSoft,
                        contentColor = if (safe.budgetUsedRatio > 0.85f) TerracottaAlert else DeepPlum
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { safe.budgetUsedRatio.coerceIn(0f, 1f) },
                    color = RoyalAmethyst,
                    trackColor = HeatherSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Planned: ${FinancialEngine.formatCurrency(safe.plannedExpensesTotal, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    Text(
                        text = "Budget: ${FinancialEngine.formatCurrency(state.profile.monthlyBudgetLimit, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalAmethyst,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 4b. Taste Club (Clink-style Rank, Don't Rate Food Discovery)
        item {
            PorcelainCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_taste_club_card"),
                containerColor = HeatherSoft,
                onClick = onOpenTasteClub
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElectricLemon)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restaurant,
                                contentDescription = null,
                                tint = LocalTroveColors.current.lemonInk,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Taste Club · Unfiltered Food Thoughts",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (rankedSpotsCount > 0) {
                                    "$rankedSpotsCount spots ranked · No stars, follow Biryani/Dosa/Pizza & live feed (BLR & HYD)"
                                } else {
                                    "Log how meals felt with quick this-or-that picks, follow dishes & share lists"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open Taste Club",
                        tint = RoyalAmethyst,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 5. Money-Saving Alerts (if any)
        if (state.moneySavingAlerts.isNotEmpty()) {
            item {
                val topAlert = state.moneySavingAlerts.first()
                val isWarn = topAlert.severity == "WARNING"
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (isWarn) AmberSoft else SageSoft,
                    onClick = { onNavigateTab(TroveTab.SPENDING) }
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (isWarn) Icons.Filled.WarningAmber else Icons.Filled.Savings,
                            contentDescription = null,
                            tint = if (isWarn) AmberEstimate else SageSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topAlert.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = topAlert.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            }
        }

        // 6. Recent Saved Content Strip
        item {
            SectionHeader(
                title = "Recent Imports",
                actionLabel = "See All",
                onAction = { onNavigateTab(TroveTab.COLLECTIONS) }
            )
            Spacer(Modifier.height(8.dp))
            if (state.savedItems.isEmpty()) {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateTab(TroveTab.ADD) }
                ) {
                    Text(
                        text = "No saved reels, recipes, or plans yet.",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepPlum
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap + Add to paste an Instagram link, caption, or screenshot — Saveyo AI will organize it automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.savedItems.take(6), key = { it.id }) { item ->
                        PorcelainCard(
                            modifier = Modifier.width(210.dp),
                            onClick = { onOpenItem(item) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(HeatherSoft)
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(item.primaryCategory),
                                        contentDescription = null,
                                        tint = RoyalAmethyst,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                StatusPill(
                                    text = if (item.estimatedCost > 0) {
                                        FinancialEngine.formatCurrency(item.estimatedCost, currency)
                                    } else "Free / Info",
                                    backgroundColor = ElectricLemonSoft,
                                    contentColor = DeepPlum
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.summary.ifBlank { CoreCategory.fromKey(item.primaryCategory).displayName },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 7. Quick Access to Collections
        item {
            SectionHeader(
                title = "Collections",
                actionLabel = "Manage",
                onAction = { onNavigateTab(TroveTab.COLLECTIONS) }
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.collections, key = { it.id }) { col ->
                    val count = state.savedItems.count { it.primaryCollectionId == col.id }
                    Surface(
                        color = PorcelainSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, SandBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenCollection(col.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(col.categoryKey),
                                contentDescription = null,
                                tint = RoyalAmethyst,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = col.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            }
        }

        // 8. AI Affordable Lifestyle Recommendations
        item {
            SectionHeader(
                title = "Affordable AI Picks",
                actionLabel = if (recommendationsState is AiTaskState.Loading) "Thinking..." else "Ask AI",
                onAction = onRefreshRecommendations
            )
            Spacer(Modifier.height(8.dp))
            when (recommendationsState) {
                is AiTaskState.Idle -> {
                    PorcelainCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRefreshRecommendations
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = RoyalAmethyst,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Get personalized ideas within ${FinancialEngine.formatCurrency(state.safeToSpend.safeToSpend, currency)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPlum
                                )
                                Text(
                                    text = "Tap to ask Gemini what saved trips, movies, recipes, or street food fit your budget right now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        }
                    }
                }

                is AiTaskState.Loading -> {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = RoyalAmethyst,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Finding budget-smart activities for you...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedPlum
                            )
                        }
                    }
                }

                is AiTaskState.Error -> {
                    PorcelainCard(modifier = Modifier.fillMaxWidth(), containerColor = TerracottaSoft) {
                        Text(
                            text = recommendationsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TerracottaAlert
                        )
                    }
                }

                is AiTaskState.Success -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recommendationsState.data.forEach { rec ->
                            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepPlum,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        text = "Est. ${FinancialEngine.formatCurrency(rec.estimatedCost, currency)}",
                                        backgroundColor = ElectricLemonSoft,
                                        contentColor = DeepPlum
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rec.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Remaining Safe-to-Spend: ${FinancialEngine.formatCurrency(rec.remainingBudgetAfter, currency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rec.remainingBudgetAfter >= 0) SageSuccess else TerracottaAlert,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (rec.locationQuery.isNotBlank()) {
                                        TextButton(
                                            onClick = { openGoogleMapsSearch(context, rec.locationQuery) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Map,
                                                contentDescription = "Open in Google Maps",
                                                tint = RoyalAmethyst,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Maps", color = RoyalAmethyst)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Upcoming Life Calendar Plans
        item {
            SectionHeader(
                title = "Personal Life Calendar",
                actionLabel = "Full Calendar",
                onAction = onOpenCalendar
            )
            Spacer(Modifier.height(8.dp))
            val upcoming = state.calendarEvents.filter { !it.completed }.take(3)
            if (upcoming.isEmpty()) {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenCalendar
                ) {
                    Text(
                        text = "No upcoming plans scheduled.",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepPlum
                    )
                    Text(
                        text = "Schedule trips, movies, or street food trails with automatic conflict & budget checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcoming.forEach { evt ->
                        val hasConflict = evt.id in state.calendarConflictIds
                        PorcelainCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onOpenCalendar
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = evt.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepPlum
                                    )
                                    Text(
                                        text = "${evt.dateIso} ${if (evt.timeSlot.isNotBlank()) "· ${evt.timeSlot}" else ""} ${if (evt.locationName.isNotBlank()) "· ${evt.locationName}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedPlum,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (hasConflict) {
                                    StatusPill(
                                        text = "Conflict",
                                        backgroundColor = TerracottaSoft,
                                        contentColor = TerracottaAlert
                                    )
                                } else if (evt.estimatedCost > 0) {
                                    StatusPill(
                                        text = FinancialEngine.formatCurrency(evt.estimatedCost, currency),
                                        backgroundColor = HeatherSoft,
                                        contentColor = RoyalAmethyst
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 10. Available Instant Card Discounts Preview
        item {
            SectionHeader(
                title = "Instant Card Discounts",
                actionLabel = "Compare Cards",
                onAction = { onNavigateTab(TroveTab.SPENDING) }
            )
            Spacer(Modifier.height(8.dp))
            if (state.activeCardOffers.isEmpty()) {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateTab(TroveTab.SPENDING) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CreditCard,
                            contentDescription = null,
                            tint = RoyalAmethyst,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Add your bank card variants",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum
                            )
                            Text(
                                text = "Only bank + variant name needed (never card numbers or CVV) to unlock direct checkout savings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.activeCardOffers.take(6)) { (card, offer) ->
                        PorcelainCard(
                            modifier = Modifier.width(220.dp),
                            onClick = { onNavigateTab(TroveTab.SPENDING) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = offer.merchant,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepPlum
                                )
                                StatusPill(
                                    text = "${offer.discountPercent.toInt()}% OFF",
                                    backgroundColor = ElectricLemon,
                                    contentColor = LocalTroveColors.current.lemonInk
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = card.displayLabel(),
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalAmethyst,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Up to ${FinancialEngine.formatCurrency(offer.maxDiscountCap, "INR")} · Min ${FinancialEngine.formatCurrency(offer.minPurchase, "INR")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showLeaderboardDialog) {
        WeeklyLeaderboardDialog(
            entries = leaderboardEntries,
            onDismiss = { showLeaderboardDialog = false }
        )
    }

    if (showWeeklyProofDialog) {
        WeeklyProofAndShareDialog(
            displayName = state.profile.displayName,
            streak = companionStreak,
            proof = weeklyProof,
            onDismiss = { showWeeklyProofDialog = false }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DeepPlum
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = RoyalAmethyst
            )
        }
    }
}

fun categoryIcon(categoryKey: String): ImageVector = when (CoreCategory.fromKey(categoryKey)) {
    CoreCategory.TRAVEL -> Icons.Filled.FlightTakeoff
    CoreCategory.FOOD_RECIPES -> Icons.Filled.Restaurant
    CoreCategory.FASHION_SHOPPING -> Icons.Filled.Checkroom
    CoreCategory.MOVIES -> Icons.Filled.Movie
    CoreCategory.STREET_FOOD -> Icons.Filled.LocalDining
    CoreCategory.WELLNESS -> Icons.Filled.Spa
    CoreCategory.CUSTOM -> Icons.Filled.FolderSpecial
}
