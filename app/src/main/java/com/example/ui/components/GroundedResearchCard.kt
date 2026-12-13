package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.ui.theme.LocalTroveColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroundedResearchCard(
    researchState: GroundedResearchState,
    defaultMode: GroundedResearchMode = GroundedResearchMode.DEEP_RESEARCH,
    onRunResearch: (query: String, mode: GroundedResearchMode, lat: Double?, lng: Double?) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var selectedMode by rememberSaveable { mutableStateOf(defaultMode) }
    var queryText by rememberSaveable { mutableStateOf("") }

    val quickPrompts = remember(selectedMode) {
        when (selectedMode) {
            GroundedResearchMode.DEEP_RESEARCH -> listOf(
                "Plan a weekend food & café crawl under my budget",
                "Compare current dining & travel offers for my cards",
                "Best wellness & spa day options with live prices"
            )

            GroundedResearchMode.GOOGLE_SEARCH -> listOf(
                "Current credit card dining & movie discounts",
                "Trending OTT releases & reviews this week",
                "Best budget travel deals next month"
            )

            GroundedResearchMode.GOOGLE_MAPS -> listOf(
                "Top rated restaurants near me open now",
                "Best specialty coffee shops nearby",
                "Must-try local street food spots nearby"
            )
        }
    }

    val launchResearch: (String) -> Unit = { prompt ->
        val trimmed = prompt.trim()
        if (trimmed.isNotBlank()) {
            val coords = resolveCachedGpsIfPermitted(context)
            onRunResearch(trimmed, selectedMode, coords?.first, coords?.second)
        }
    }

    PorcelainCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("grounded_research_card"),
        containerColor = tc.surface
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
                Icon(
                    imageVector = Icons.Filled.TravelExplore,
                    contentDescription = "Live Web and Maps Research",
                    tint = tc.accentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Live Web & Maps Research",
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedMode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkMuted
                    )
                }
            }
            if (researchState !is GroundedResearchState.Idle) {
                IconButton(
                    onClick = {
                        queryText = ""
                        onClear()
                    },
                    modifier = Modifier.testTag("grounded_research_clear")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear research",
                        tint = tc.inkMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Grounding Mode Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GroundedResearchMode.entries) { mode ->
                val isSelected = selectedMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedMode = mode },
                    label = {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (mode) {
                                GroundedResearchMode.DEEP_RESEARCH -> Icons.Filled.TravelExplore
                                GroundedResearchMode.GOOGLE_SEARCH -> Icons.Filled.Public
                                GroundedResearchMode.GOOGLE_MAPS -> Icons.Filled.LocationOn
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tc.accentSoft,
                        selectedLabelColor = tc.accentPrimary,
                        selectedLeadingIconColor = tc.accentPrimary,
                        containerColor = tc.card,
                        labelColor = tc.inkPrimary
                    ),
                    modifier = Modifier.testTag("grounded_mode_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = queryText,
            onValueChange = { queryText = it },
            placeholder = {
                Text(
                    text = when (selectedMode) {
                        GroundedResearchMode.GOOGLE_MAPS -> "Ask Google Maps: best cafés, hours, places..."
                        GroundedResearchMode.GOOGLE_SEARCH -> "Ask Google Search: live deals, prices, news..."
                        GroundedResearchMode.DEEP_RESEARCH -> "Research a trip, restaurant, or purchase..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tc.card,
                unfocusedContainerColor = tc.card,
                focusedBorderColor = tc.accentPrimary,
                unfocusedBorderColor = tc.border,
                focusedTextColor = tc.inkPrimary,
                unfocusedTextColor = tc.inkPrimary
            ),
            trailingIcon = {
                TextButton(
                    onClick = { launchResearch(queryText) },
                    enabled = queryText.isNotBlank() && researchState !is GroundedResearchState.InProgress,
                    modifier = Modifier.testTag("grounded_research_submit")
                ) {
                    Text(
                        text = "Run",
                        fontWeight = FontWeight.Bold,
                        color = if (queryText.isNotBlank()) tc.accentPrimary else tc.inkMuted
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { launchResearch(queryText) }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grounded_research_input")
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { prompt ->
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = researchState !is GroundedResearchState.InProgress) {
                            queryText = prompt
                            launchResearch(prompt)
                        }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Live progress / result section
        when (researchState) {
            is GroundedResearchState.Idle -> Unit

            is GroundedResearchState.InProgress -> {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = tc.accentSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grounded_research_loading")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = tc.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = researchState.stepLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (researchState.streamedText.isNotBlank()) {
                            Text(
                                text = researchState.streamedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkPrimary
                            )
                        }
                    }
                }
            }

            is GroundedResearchState.Error -> {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = tc.alertSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tc.alert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = researchState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.alert,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            is GroundedResearchState.Success -> {
                val res = researchState.result
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grounded_research_result")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = res.mode.label,
                                backgroundColor = tc.accentSoft,
                                contentColor = tc.accentPrimary
                            )
                            val citationCount = res.webSources.size + res.mapPlaces.size
                            if (citationCount > 0) {
                                Text(
                                    text = "$citationCount verified source${if (citationCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.success,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = res.answerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkPrimary
                        )

                        // Verified Google Maps Places (Google Maps Grounding Attribution)
                        if (res.mapPlaces.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Google Maps Sources",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.mapPlaces.take(8).forEach { place ->
                                        Surface(
                                            color = tc.successSoft,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, tc.success.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { openSafeExternalUrl(context, place.uri) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = "Open in Google Maps",
                                                    tint = tc.success,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = place.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tc.inkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.OpenInNew,
                                                    contentDescription = null,
                                                    tint = tc.inkMuted,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Verified Google Search Web Sources
                        if (res.webSources.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Web Sources",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.webSources.take(8).forEach { source ->
                                        Surface(
                                            color = tc.surface,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, tc.border),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { openSafeExternalUrl(context, source.uri) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Language,
                                                    contentDescription = "Open web source",
                                                    tint = tc.accentPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = source.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tc.inkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Required Google Search Suggestions Entry Point (sandboxed WebView)
                        val entryHtml = res.searchEntryPointHtml
                        if (!entryHtml.isNullOrBlank()) {
                            GoogleSearchSuggestionsBar(
                                renderedHtml = entryHtml,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp, max = 92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleSearchSuggestionsBar(
    renderedHtml: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString().orEmpty()
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            openSafeExternalUrl(context, url)
                        }
                        return true
                    }
                }
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(
                "https://www.google.com/",
                renderedHtml,
                "text/html",
                "UTF-8",
                null
            )
        },
        modifier = modifier.testTag("google_search_suggestions_webview")
    )
}

private fun openSafeExternalUrl(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
        context.startActivity(intent)
    }
}

@SuppressLint("MissingPermission")
private fun resolveCachedGpsIfPermitted(context: Context): Pair<Double, Double>? {
    val hasFine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) return null

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    var best: Location? = null
    for (provider in providers) {
        val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
        if (best == null || loc.accuracy < best.accuracy) {
            best = loc
        }
    }
    return best?.let { it.latitude to it.longitude }
}
