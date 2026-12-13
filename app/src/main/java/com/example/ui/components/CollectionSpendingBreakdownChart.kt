package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.CollectionAllocationSlice
import com.example.data.model.CoreCategory
import com.example.data.model.ExpenseCategory
import com.example.ui.theme.LocalTroveColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private enum class BreakdownChartMode(val key: String, val label: String) {
    RING("ring", "Share Ring"),
    BARS("bars", "Budget vs Spend")
}

private enum class BreakdownMetricLens(val key: String, val label: String) {
    BUDGET("budget", "Budget Cap"),
    SPEND("spend", "Actual + Planned"),
    WISHLIST("wishlist", "Saved Wishlist")
}

private enum class LifestyleBreakdownFilter(
    val key: String,
    val label: String,
    val icon: ImageVector
) {
    ALL("all", "All", Icons.Filled.Apps),
    TRAVEL("travel", "Travel", Icons.Filled.Flight),
    SHOPPING("shopping", "Shopping", Icons.Filled.ShoppingBag),
    DINING("dining", "Dining", Icons.Filled.Restaurant),
    WELLNESS("wellness", "Wellness", Icons.Filled.Spa);

    fun matches(slice: CollectionAllocationSlice): Boolean {
        if (this == ALL) return true
        val nameLower = slice.collectionName.lowercase()
        val catKey = slice.categoryKey.uppercase()
        val expCat = slice.expenseCategoryKey.uppercase()
        return when (this) {
            ALL -> true
            TRAVEL -> catKey == CoreCategory.TRAVEL.key ||
                expCat == ExpenseCategory.TRAVEL.key ||
                listOf("travel", "trip", "flight", "hotel", "stay", "vacation", "getaway", "tour").any { it in nameLower }
            SHOPPING -> catKey == CoreCategory.FASHION_SHOPPING.key ||
                expCat == ExpenseCategory.SHOPPING.key ||
                listOf("shop", "fashion", "outfit", "apparel", "style", "wardrobe", "gear", "gadget").any { it in nameLower }
            DINING -> catKey == CoreCategory.FOOD_RECIPES.key ||
                catKey == CoreCategory.STREET_FOOD.key ||
                expCat == ExpenseCategory.FOOD.key ||
                expCat == ExpenseCategory.STREET_FOOD.key ||
                listOf("food", "dining", "recipe", "cafe", "coffee", "restaurant", "brunch", "eat", "snack", "bakery").any { it in nameLower }
            WELLNESS -> catKey == CoreCategory.WELLNESS.key ||
                expCat == ExpenseCategory.WELLNESS.key ||
                listOf("wellness", "health", "fitness", "gym", "yoga", "spa", "self-care", "self care", "mindful", "skincare", "beauty", "meditation", "workout", "routine").any { it in nameLower }
        }
    }
}

@Composable
fun CollectionSpendingBreakdownCard(
    slices: List<CollectionAllocationSlice>,
    currency: String,
    onEditCategoryBudget: (ExpenseCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    var selectedFilter by remember { mutableStateOf(LifestyleBreakdownFilter.ALL) }
    var chartMode by remember { mutableStateOf(BreakdownChartMode.RING) }
    var activeLens by remember { mutableStateOf(BreakdownMetricLens.BUDGET) }
    var selectedCollectionId by remember { mutableStateOf<String?>(null) }

    // Distinct accessible palette harmonized with Trove semantic colors
    val slicePalette = remember(tc.isDark) {
        listOf(
            tc.accentPrimary,
            tc.lemon,
            tc.success,
            tc.warning,
            tc.alert,
            if (tc.isDark) Color(0xFF9FB8FF) else Color(0xFF4A6FA5),
            if (tc.isDark) Color(0xFFF0A6CA) else Color(0xFFB85D8E)
        )
    }

    // Keep stable colors per collection regardless of active filter
    val colorByCollectionId = remember(slices, slicePalette) {
        slices.mapIndexed { idx, slice ->
            slice.collectionId to slicePalette[idx % slicePalette.size]
        }.toMap()
    }

    val filteredSlices = remember(slices, selectedFilter) {
        slices.filter { selectedFilter.matches(it) }
    }

    val coloredSlices = remember(filteredSlices, colorByCollectionId, slicePalette) {
        filteredSlices.mapIndexed { idx, slice ->
            slice to (colorByCollectionId[slice.collectionId] ?: slicePalette[idx % slicePalette.size])
        }
    }

    // Clear selection if filtered out
    LaunchedEffect(selectedFilter, filteredSlices) {
        if (selectedCollectionId != null && filteredSlices.none { it.collectionId == selectedCollectionId }) {
            selectedCollectionId = null
        }
    }

    // Automatically select a sensible default lens if budgets are all 0 but spending/wishlist exists
    LaunchedEffect(filteredSlices) {
        val totalBudget = filteredSlices.sumOf { it.allocatedBudget }
        val totalSpend = filteredSlices.sumOf { it.totalTrackedSpend }
        val totalWishlist = filteredSlices.sumOf { it.savedWishlistEstimate }
        if (activeLens == BreakdownMetricLens.BUDGET && totalBudget <= 0.0) {
            when {
                totalSpend > 0.0 -> activeLens = BreakdownMetricLens.SPEND
                totalWishlist > 0.0 -> activeLens = BreakdownMetricLens.WISHLIST
            }
        }
    }

    val lensValueFor: (CollectionAllocationSlice) -> Double = { s ->
        when (activeLens) {
            BreakdownMetricLens.BUDGET -> s.allocatedBudget
            BreakdownMetricLens.SPEND -> s.totalTrackedSpend
            BreakdownMetricLens.WISHLIST -> s.savedWishlistEstimate
        }
    }

    val selectedEntry = remember(coloredSlices, selectedCollectionId) {
        coloredSlices.firstOrNull { it.first.collectionId == selectedCollectionId }
    }

    val totalAllocated = remember(filteredSlices) { filteredSlices.sumOf { it.allocatedBudget } }
    val totalActual = remember(filteredSlices) { filteredSlices.sumOf { it.actualSpent } }
    val totalPlanned = remember(filteredSlices) { filteredSlices.sumOf { it.plannedSpent } }
    val totalWishlist = remember(filteredSlices) { filteredSlices.sumOf { it.savedWishlistEstimate } }

    PorcelainCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("collection_chart_card")
    ) {
        // Card Header + Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Collection Budget Breakdown",
                    style = MaterialTheme.typography.titleLarge,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Compare allocations, spend & saved inspiration across collections",
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Lifestyle Collection Filter Chips: All | Travel | Shopping | Dining | Wellness
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("collection_chart_filter_row")
        ) {
            items(LifestyleBreakdownFilter.entries) { filter ->
                val isSelected = selectedFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = filter },
                    leadingIcon = {
                        Icon(
                            imageVector = filter.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tc.accentPrimary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = tc.card,
                        labelColor = tc.inkPrimary,
                        iconColor = tc.inkMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = tc.border,
                        selectedBorderColor = tc.accentPrimary
                    ),
                    modifier = Modifier.testTag("chart_filter_${filter.key}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Chart Mode Pill Switcher: Share Ring vs Budget vs Spend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BreakdownChartMode.entries.forEach { mode ->
                val active = chartMode == mode
                Surface(
                    color = if (active) tc.accentPrimary else tc.card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { chartMode = mode }
                        .testTag("chart_mode_${mode.key}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (mode == BreakdownChartMode.RING) Icons.Filled.DonutLarge else Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Metric Lens Pills (when in Ring Mode)
        if (chartMode == BreakdownChartMode.RING) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BreakdownMetricLens.entries.forEach { lens ->
                    val active = activeLens == lens
                    Surface(
                        color = if (active) tc.lemonSoft else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { activeLens = lens }
                            .testTag("chart_lens_${lens.key}")
                    ) {
                        Text(
                            text = lens.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.inkPrimary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Main Canvas Visualization Area
        val hasAnyValues = totalAllocated > 0.0 || totalActual > 0.0 || totalPlanned > 0.0 || totalWishlist > 0.0

        if (filteredSlices.isEmpty() || !hasAnyValues) {
            // Friendly Empty State (respects active lifestyle filter chip)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tc.card)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (selectedFilter == LifestyleBreakdownFilter.ALL) Icons.Filled.PieChart else selectedFilter.icon,
                    contentDescription = "Empty collection allocation chart",
                    tint = tc.accentPrimary,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = if (selectedFilter == LifestyleBreakdownFilter.ALL) {
                        "No collection budgets or expenses yet"
                    } else if (filteredSlices.isEmpty()) {
                        "No ${selectedFilter.label} collections yet"
                    } else {
                        "No ${selectedFilter.label} budgets or spend yet"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (selectedFilter == LifestyleBreakdownFilter.ALL) {
                        "Set category budget caps below or save lifestyle items with estimated costs to visualize allocations across your collections."
                    } else if (filteredSlices.isEmpty()) {
                        "Create a ${selectedFilter.label} collection in the Collections tab to track its dedicated budget and saved items here."
                    } else {
                        "Set a budget cap or log expenses under ${selectedFilter.label} to view its breakdown."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted,
                    textAlign = TextAlign.Center
                )
                if (selectedFilter != LifestyleBreakdownFilter.ALL) {
                    TextButton(
                        onClick = { selectedFilter = LifestyleBreakdownFilter.ALL },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Show All Collections",
                            color = tc.accentPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else if (chartMode == BreakdownChartMode.RING) {
            CollectionDonutCanvas(
                coloredSlices = coloredSlices,
                valueSelector = lensValueFor,
                lensLabel = activeLens.label,
                selectedCollectionId = selectedCollectionId,
                currency = currency,
                onSelectCollection = { tappedId ->
                    selectedCollectionId = if (selectedCollectionId == tappedId) null else tappedId
                }
            )
        } else {
            CollectionBudgetBarsCanvas(
                coloredSlices = coloredSlices,
                selectedCollectionId = selectedCollectionId,
                currency = currency,
                onSelectCollection = { tappedId ->
                    selectedCollectionId = if (selectedCollectionId == tappedId) null else tappedId
                }
            )
        }

        // Selected Collection Inspector Panel
        AnimatedVisibility(visible = selectedEntry != null) {
            selectedEntry?.let { (slice, color) ->
                Spacer(Modifier.height(12.dp))
                CollectionSliceInspector(
                    slice = slice,
                    accentColor = color,
                    currency = currency,
                    onEditCap = { onEditCategoryBudget(ExpenseCategory.fromKey(slice.expenseCategoryKey)) }
                )
            }
        }

        // Interactive Legend / Breakdown Rows
        if (coloredSlices.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            val lensTotal = coloredSlices.sumOf { lensValueFor(it.first) }.coerceAtLeast(1.0)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                coloredSlices.forEach { (slice, color) ->
                    val isSelected = slice.collectionId == selectedCollectionId
                    val metricAmount = lensValueFor(slice)
                    val sharePct = if (coloredSlices.sumOf { lensValueFor(it.first) } > 0.0) {
                        ((metricAmount / lensTotal) * 100.0).roundToInt()
                    } else 0

                    Surface(
                        color = if (isSelected) tc.accentSoft else tc.card,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tc.accentPrimary else tc.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedCollectionId = if (isSelected) null else slice.collectionId
                            }
                            .testTag("collection_slice_row_${slice.collectionId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = slice.collectionName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitle = buildString {
                                        append("${slice.savedItemsCount} saved")
                                        if (slice.allocatedBudget > 0.0) {
                                            val pct = (slice.utilizationRatio * 100f).roundToInt()
                                            append(" · $pct% cap used")
                                        } else if (slice.savedWishlistEstimate > 0.0) {
                                            append(" · Est. ${FinancialEngine.formatCurrency(slice.savedWishlistEstimate, currency)}")
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tc.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FinancialEngine.formatCurrency(
                                        if (chartMode == BreakdownChartMode.RING) metricAmount else slice.totalTrackedSpend,
                                        currency
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (chartMode == BreakdownChartMode.RING) {
                                        "$sharePct% share"
                                    } else if (slice.allocatedBudget > 0.0) {
                                        "of ${FinancialEngine.formatCurrency(slice.allocatedBudget, currency)}"
                                    } else {
                                        "No cap"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slice.allocatedBudget > 0.0 && slice.utilizationRatio >= 1f) tc.alert else tc.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionDonutCanvas(
    coloredSlices: List<Pair<CollectionAllocationSlice, Color>>,
    valueSelector: (CollectionAllocationSlice) -> Double,
    lensLabel: String,
    selectedCollectionId: String?,
    currency: String,
    onSelectCollection: (String) -> Unit
) {
    val tc = LocalTroveColors.current
    val activeSlices = remember(coloredSlices, valueSelector) {
        coloredSlices.filter { valueSelector(it.first) > 0.0 }
    }
    val totalValue = remember(activeSlices, valueSelector) {
        activeSlices.sumOf { valueSelector(it.first) }
    }

    val sweepProgress by animateFloatAsState(
        targetValue = if (totalValue > 0.0) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "donut_sweep_animation"
    )

    val selectedPair = remember(activeSlices, selectedCollectionId) {
        activeSlices.firstOrNull { it.first.collectionId == selectedCollectionId }
    }

    if (totalValue <= 0.0) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tc.card)
                .padding(16.dp)
        ) {
            Text(
                text = "No values under \"$lensLabel\" yet. Switch the lens above or set a budget cap below.",
                style = MaterialTheme.typography.bodySmall,
                color = tc.inkMuted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    // Precompute angle ranges for accurate hit-testing on tap
    val angleRanges = remember(activeSlices, totalValue) {
        var cursor = -90f
        activeSlices.map { (slice, color) ->
            val sweep = ((valueSelector(slice) / totalValue) * 360.0).toFloat().coerceAtLeast(4f)
            val start = cursor
            cursor += sweep
            Triple(slice, color, start to sweep)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .testTag("collection_breakdown_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .size(216.dp)
                .pointerInput(angleRanges) {
                    detectTapGestures { tapOffset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tapOffset.x - cx
                        val dy = tapOffset.y - cy
                        val dist = hypot(dx, dy)
                        val maxR = size.width / 2f
                        val minR = maxR * 0.42f
                        if (dist in minR..maxR) {
                            var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                            if (deg < -90f) deg += 360f
                            val hit = angleRanges.firstOrNull { (_, _, range) ->
                                deg >= range.first && deg <= (range.first + range.second)
                            }
                            if (hit != null) {
                                onSelectCollection(hit.first.collectionId)
                            }
                        }
                    }
                }
        ) {
            val baseStroke = 28.dp.toPx()
            val activeStroke = 35.dp.toPx()
            val outerRingInset = 4.dp.toPx()
            val gapDegrees = if (angleRanges.size > 1) 2.5f else 0f

            // Subtle architectural guide halo
            drawArc(
                color = tc.border.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerRingInset, outerRingInset),
                size = Size(size.width - outerRingInset * 2f, size.height - outerRingInset * 2f),
                style = Stroke(width = 1.5.dp.toPx())
            )

            angleRanges.forEach { (slice, color, range) ->
                val isSelected = slice.collectionId == selectedCollectionId
                val strokeW = if (isSelected) activeStroke else baseStroke
                val inset = activeStroke / 2f + 8.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val animatedSweep = ((range.second - gapDegrees).coerceAtLeast(1.5f)) * sweepProgress

                drawArc(
                    color = if (selectedCollectionId == null || isSelected) color else color.copy(alpha = 0.35f),
                    startAngle = range.first + gapDegrees / 2f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                )
            }
        }

        // Center Editorial Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(114.dp)
        ) {
            if (selectedPair != null) {
                val amt = valueSelector(selectedPair.first)
                val pct = ((amt / totalValue) * 100.0).roundToInt()
                Text(
                    text = selectedPair.first.collectionName,
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = FinancialEngine.formatCurrency(amt, currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "$pct% of total",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.accentPrimary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = lensLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = FinancialEngine.formatCurrency(totalValue, currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "Tap a slice",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.accentPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CollectionBudgetBarsCanvas(
    coloredSlices: List<Pair<CollectionAllocationSlice, Color>>,
    selectedCollectionId: String?,
    currency: String,
    onSelectCollection: (String) -> Unit
) {
    val tc = LocalTroveColors.current
    val visibleSlices = remember(coloredSlices) {
        coloredSlices.take(6)
    }
    val maxScale = remember(visibleSlices) {
        visibleSlices.maxOfOrNull { (s, _) ->
            max(s.allocatedBudget, max(s.totalTrackedSpend, s.savedWishlistEstimate))
        }?.coerceAtLeast(100.0) ?: 100.0
    }

    val barProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bars_grow_animation"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collection_breakdown_canvas")
    ) {
        // Compact Chart Key
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarKeyItem(color = tc.accentPrimary, label = "Actual")
            BarKeyItem(color = tc.accentPrimary.copy(alpha = 0.35f), label = "Planned")
            BarKeyItem(color = tc.border, label = "Budget Cap")
            BarKeyItem(color = tc.warning, label = "Wishlist")
        }

        visibleSlices.forEach { (slice, color) ->
            val isSelected = slice.collectionId == selectedCollectionId
            val overCap = slice.allocatedBudget > 0.0 && slice.actualSpent > slice.allocatedBudget

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) tc.accentSoft.copy(alpha = 0.6f) else Color.Transparent)
                    .clickable { onSelectCollection(slice.collectionId) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = slice.collectionName,
                        style = MaterialTheme.typography.labelMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (slice.allocatedBudget > 0.0) {
                            "${FinancialEngine.formatCurrency(slice.actualSpent, currency)} / ${FinancialEngine.formatCurrency(slice.allocatedBudget, currency)}"
                        } else {
                            "${FinancialEngine.formatCurrency(slice.actualSpent, currency)} spent"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (overCap) tc.alert else tc.inkMuted,
                        fontWeight = if (overCap) FontWeight.Bold else FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(5.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                ) {
                    val barHeight = size.height
                    val corner = CornerRadius(barHeight / 2f, barHeight / 2f)
                    val trackWidth = size.width

                    // Full scale faint background rail + 50% dotted reference line
                    drawRoundRect(
                        color = tc.card,
                        topLeft = Offset.Zero,
                        size = Size(trackWidth, barHeight),
                        cornerRadius = corner
                    )
                    drawLine(
                        color = tc.border.copy(alpha = 0.7f),
                        start = Offset(trackWidth * 0.5f, 0f),
                        end = Offset(trackWidth * 0.5f, barHeight),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )

                    // Allocated Budget Cap bar
                    if (slice.allocatedBudget > 0.0) {
                        val capW = ((slice.allocatedBudget / maxScale).toFloat().coerceIn(0f, 1f)) * trackWidth * barProgress
                        drawRoundRect(
                            color = tc.border.copy(alpha = 0.85f),
                            topLeft = Offset.Zero,
                            size = Size(capW.coerceAtLeast(barHeight), barHeight),
                            cornerRadius = corner
                        )
                    }

                    // Planned + Actual combined underlay
                    if (slice.plannedSpent > 0.0) {
                        val totalW = ((slice.totalTrackedSpend / maxScale).toFloat().coerceIn(0f, 1f)) * trackWidth * barProgress
                        drawRoundRect(
                            color = color.copy(alpha = 0.35f),
                            topLeft = Offset.Zero,
                            size = Size(totalW.coerceAtLeast(barHeight * 0.7f), barHeight),
                            cornerRadius = corner
                        )
                    }

                    // Actual Spent bar (solid, alert tint if over budget cap)
                    if (slice.actualSpent > 0.0) {
                        val actualW = ((slice.actualSpent / maxScale).toFloat().coerceIn(0f, 1f)) * trackWidth * barProgress
                        drawRoundRect(
                            color = if (overCap) tc.alert else color,
                            topLeft = Offset.Zero,
                            size = Size(actualW.coerceAtLeast(barHeight * 0.7f), barHeight),
                            cornerRadius = corner
                        )
                    }

                    // Saved Wishlist Estimate vertical marker tick
                    if (slice.savedWishlistEstimate > 0.0) {
                        val wishX = ((slice.savedWishlistEstimate / maxScale).toFloat().coerceIn(0.02f, 0.98f)) * trackWidth * barProgress
                        drawLine(
                            color = tc.warning,
                            start = Offset(wishX, 0f),
                            end = Offset(wishX, barHeight),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarKeyItem(color: Color, label: String) {
    val tc = LocalTroveColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tc.inkMuted)
    }
}

@Composable
private fun CollectionSliceInspector(
    slice: CollectionAllocationSlice,
    accentColor: Color,
    currency: String,
    onEditCap: () -> Unit
) {
    val tc = LocalTroveColors.current
    val healthLabel = when {
        slice.allocatedBudget <= 0.0 -> "No Cap Set"
        slice.utilizationRatio >= 1.0f -> "Over Cap"
        slice.utilizationRatio >= 0.85f -> "Near Cap"
        else -> "On Track"
    }
    val healthBg = when {
        slice.allocatedBudget <= 0.0 -> tc.card
        slice.utilizationRatio >= 1.0f -> tc.alertSoft
        slice.utilizationRatio >= 0.85f -> tc.warningSoft
        else -> tc.successSoft
    }
    val healthInk = when {
        slice.allocatedBudget <= 0.0 -> tc.inkMuted
        slice.utilizationRatio >= 1.0f -> tc.alert
        slice.utilizationRatio >= 0.85f -> tc.warning
        else -> tc.success
    }

    Surface(
        color = tc.accentSoft.copy(alpha = 0.65f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.4f)),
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = slice.collectionName,
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(text = healthLabel, backgroundColor = healthBg, contentColor = healthInk)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspectorStat("Allocated", FinancialEngine.formatCurrency(slice.allocatedBudget, currency), Modifier.weight(1f))
                InspectorStat("Actual", FinancialEngine.formatCurrency(slice.actualSpent, currency), Modifier.weight(1f))
                InspectorStat("Planned", FinancialEngine.formatCurrency(slice.plannedSpent, currency), Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${slice.savedItemsCount} saved items · Est. wishlist ${FinancialEngine.formatCurrency(slice.savedWishlistEstimate, currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onEditCap,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("collection_edit_cap_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit collection budget cap", tint = tc.accentPrimary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Cap", color = tc.accentPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InspectorStat(label: String, value: String, modifier: Modifier = Modifier) {
    val tc = LocalTroveColors.current
    Surface(
        color = tc.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tc.border),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = tc.inkPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tc.inkMuted
            )
        }
    }
}
