package com.example.data.repository

import android.util.Log
import com.example.data.domain.FinancialEngine
import com.example.data.model.FoodSpotRank
import com.example.data.model.GroundedMapPlace
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchResult
import com.example.data.model.GroundedWebSource
import com.example.data.model.SavedContentItem
import com.example.data.model.UserCardVariant
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val GROUNDED_TAG = "TroveGroundedAI"
private const val GROUNDED_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val GROUNDED_FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val GROUNDED_PRIMARY_TIMEOUT_MS = 28_000L
private const val GROUNDED_FALLBACK_TIMEOUT_MS = 32_000L

private val GROUNDED_TRANSIENT_HTTP = Regex("\\b(?:429|503|504)\\b")
private val GROUNDED_NON_TRANSIENT_HTTP = Regex("\\b(?:400|401|403)\\b")
private val GROUNDED_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GroundedAiService {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || GROUNDED_NON_TRANSIENT_HTTP.containsMatchIn(msg)) {
                return false
            }
            return GROUNDED_TRANSIENT_HTTP.containsMatchIn(msg) ||
                GROUNDED_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun buildGroundedModel(
        modelName: String,
        level: ThinkingLevel,
        mode: GroundedResearchMode
    ): GenerativeModel {
        val tools = when (mode) {
            GroundedResearchMode.GOOGLE_SEARCH -> listOf(Tool.googleSearch())
            GroundedResearchMode.GOOGLE_MAPS -> listOf(Tool.googleMaps())
            GroundedResearchMode.DEEP_RESEARCH -> listOf(Tool.googleSearch(), Tool.googleMaps())
        }

        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = tools
        )
    }

    suspend fun runGroundedResearch(
        query: String,
        mode: GroundedResearchMode,
        currency: String,
        safeToSpend: Double,
        savedItems: List<SavedContentItem>,
        cards: List<UserCardVariant>,
        rankedSpots: List<FoodSpotRank> = emptyList(),
        userLatitude: Double? = null,
        userLongitude: Double? = null,
        onProgress: (stepLabel: String, streamedText: String) -> Unit = { _, _ -> }
    ): Result<GroundedResearchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a question or place to research."))
        }

        val prompt = buildResearchPrompt(
            query = cleanQuery,
            mode = mode,
            currency = currency,
            safeToSpend = safeToSpend,
            savedItems = savedItems,
            cards = cards,
            rankedSpots = rankedSpots,
            userLatitude = userLatitude,
            userLongitude = userLongitude
        )

        val step1Label = when (mode) {
            GroundedResearchMode.GOOGLE_SEARCH -> "Searching live Google web results..."
            GroundedResearchMode.GOOGLE_MAPS -> "Looking up verified Google Maps places..."
            GroundedResearchMode.DEEP_RESEARCH -> "Step 1/2: Grounding with Google Search & Google Maps..."
        }
        onProgress(step1Label, "")

        val primaryFactory = lazy {
            buildGroundedModel(
                modelName = GROUNDED_PRIMARY_MODEL,
                level = ThinkingLevel.LOW,
                mode = mode
            )
        }
        val fallbackFactory = lazy {
            buildGroundedModel(
                modelName = GROUNDED_FALLBACK_MODEL,
                level = ThinkingLevel.MINIMAL,
                mode = mode
            )
        }

        return try {
            val result = try {
                withTimeout(GROUNDED_PRIMARY_TIMEOUT_MS) {
                    executeStreamingGroundedQuery(
                        model = primaryFactory.value,
                        query = cleanQuery,
                        mode = mode,
                        prompt = prompt,
                        onProgress = onProgress
                    )
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(GROUNDED_TAG, "Primary grounded model timed out; failing over to $GROUNDED_FALLBACK_MODEL", e)
                onProgress("Switching to fast grounded fallback...", "")
                withTimeout(GROUNDED_FALLBACK_TIMEOUT_MS) {
                    executeStreamingGroundedQuery(
                        model = fallbackFactory.value,
                        query = cleanQuery,
                        mode = mode,
                        prompt = prompt,
                        onProgress = onProgress
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw e
                Log.w(GROUNDED_TAG, "Primary grounded model hit transient error; failing over", e)
                onProgress("Retrying with fast grounded model...", "")
                withTimeout(GROUNDED_FALLBACK_TIMEOUT_MS) {
                    executeStreamingGroundedQuery(
                        model = fallbackFactory.value,
                        query = cleanQuery,
                        mode = mode,
                        prompt = prompt,
                        onProgress = onProgress
                    )
                }
            }

            if (result.answerText.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty grounded response. Please try again."))
            } else {
                Result.success(result)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(GROUNDED_TAG, "Grounded research timed out after fallback", e)
            Result.failure(IllegalStateException("Live research timed out. Please try a shorter query."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(GROUNDED_TAG, "Grounded research failed", e)
            Result.failure(e)
        }
    }

    private suspend fun executeStreamingGroundedQuery(
        model: GenerativeModel,
        query: String,
        mode: GroundedResearchMode,
        prompt: String,
        onProgress: (stepLabel: String, streamedText: String) -> Unit
    ): GroundedResearchResult {
        val textBuffer = StringBuilder()
        val webSources = linkedMapOf<String, GroundedWebSource>()
        val mapPlaces = linkedMapOf<String, GroundedMapPlace>()
        val searchQueries = linkedSetOf<String>()
        var searchEntryPointHtml: String? = null
        var receivedAnyText = false

        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                receivedAnyText = true
                textBuffer.append(delta)
                val step = when (mode) {
                    GroundedResearchMode.DEEP_RESEARCH -> "Step 2/2: Synthesizing cited findings..."
                    GroundedResearchMode.GOOGLE_MAPS -> "Formatting verified Google Maps picks..."
                    GroundedResearchMode.GOOGLE_SEARCH -> "Compiling live web findings..."
                }
                onProgress(step, textBuffer.toString())
            }

            chunk.candidates.forEach { candidate ->
                extractGroundingMetadata(
                    metadata = candidate.groundingMetadata,
                    webSources = webSources,
                    mapPlaces = mapPlaces,
                    searchQueries = searchQueries,
                    onEntryPointHtml = { html ->
                        if (!html.isNullOrBlank()) {
                            searchEntryPointHtml = html
                        }
                    }
                )
            }
        }

        if (!receivedAnyText) {
            return GroundedResearchResult(
                query = query,
                mode = mode,
                answerText = ""
            )
        }

        return GroundedResearchResult(
            query = query,
            mode = mode,
            answerText = textBuffer.toString().trim(),
            webSources = webSources.values.toList(),
            mapPlaces = mapPlaces.values.toList(),
            searchQueries = searchQueries.toList(),
            searchEntryPointHtml = searchEntryPointHtml
        )
    }

    private fun extractGroundingMetadata(
        metadata: GroundingMetadata?,
        webSources: MutableMap<String, GroundedWebSource>,
        mapPlaces: MutableMap<String, GroundedMapPlace>,
        searchQueries: MutableSet<String>,
        onEntryPointHtml: (String?) -> Unit
    ) {
        if (metadata == null) return

        metadata.webSearchQueries.forEach { q ->
            if (q.isNotBlank()) searchQueries.add(q.trim())
        }

        val entryHtml = metadata.searchEntryPoint?.renderedContent
        if (!entryHtml.isNullOrBlank()) {
            onEntryPointHtml(entryHtml)
        }

        metadata.groundingChunks.forEach { chunk ->
            chunk.web?.let { web ->
                val uri = web.uri?.trim().orEmpty()
                if (uri.startsWith("https://") || uri.startsWith("http://")) {
                    val title = web.title?.trim().orEmpty().ifBlank {
                        uri.removePrefix("https://").removePrefix("http://").substringBefore("/")
                    }
                    webSources.putIfAbsent(uri, GroundedWebSource(title = title, uri = uri))
                }
            }
            chunk.maps?.let { maps ->
                val uri = maps.uri?.trim().orEmpty()
                val title = maps.title?.trim().orEmpty()
                if (title.isNotBlank() && (uri.startsWith("https://") || uri.startsWith("http://"))) {
                    val key = maps.placeId?.takeIf { it.isNotBlank() } ?: uri
                    mapPlaces.putIfAbsent(
                        key,
                        GroundedMapPlace(
                            title = title,
                            uri = uri,
                            placeId = maps.placeId.orEmpty()
                        )
                    )
                }
            }
        }
    }

    private fun buildResearchPrompt(
        query: String,
        mode: GroundedResearchMode,
        currency: String,
        safeToSpend: Double,
        savedItems: List<SavedContentItem>,
        cards: List<UserCardVariant>,
        rankedSpots: List<FoodSpotRank>,
        userLatitude: Double?,
        userLongitude: Double?
    ): String {
        val savedSummary = savedItems.take(12).joinToString("; ") { item ->
            "${item.title} (${item.primaryCategory}, est ${FinancialEngine.formatCurrency(item.estimatedCost, currency)}, loc=${item.locationName.ifBlank { "n/a" }})"
        }.ifBlank { "none yet" }

        val cardSummary = cards.take(6).joinToString(", ") { "${it.bankName} ${it.cardVariant}" }
            .ifBlank { "none saved" }

        val spotSummary = rankedSpots.take(8).joinToString("; ") { spot ->
            "${spot.restaurantName} (${spot.city}, ${spot.cuisine}, ${spot.rankScore}/10)"
        }.ifBlank { "none yet" }

        val gpsContext = if (userLatitude != null && userLongitude != null) {
            "User current GPS coordinates: ${"%.4f".format(userLatitude)}, ${"%.4f".format(userLongitude)}."
        } else {
            "User GPS not provided; infer area from the query or saved spots."
        }

        val modeDirective = when (mode) {
            GroundedResearchMode.GOOGLE_SEARCH ->
                "Use Google Search grounding to retrieve up-to-date facts, current prices, reviews, or bank/card deals. Keep answers crisp with clear bullet points and realistic cost estimates in $currency."

            GroundedResearchMode.GOOGLE_MAPS ->
                "Use Google Maps grounding to find verified real-world places, neighborhoods, opening hours, and practical tips. $gpsContext Recommend specific places with estimated spend in $currency."

            GroundedResearchMode.DEEP_RESEARCH ->
                "Perform comprehensive multi-angle research using both Google Search and Google Maps grounding. $gpsContext Structure your report into: 1) Key Findings, 2) Verified Places / Options with estimated $currency costs vs Safe-to-Spend, 3) Best Card or Savings Angle, and 4) Next Actionable Steps."
        }

        return """
            You are Trove's Live Grounded Research Assistant.
            User Safe-to-Spend budget this month: ${FinancialEngine.formatCurrency(safeToSpend, currency)} ($currency).
            User saved bank cards: $cardSummary.
            User recent saved items: $savedSummary.
            User Taste Club favorites: $spotSummary.

            Instructions:
            $modeDirective
            Do not fabricate URLs or unverified discounts. Keep formatting clean and scannable for mobile reading.

            User Query:
            $query
        """.trimIndent()
    }
}
