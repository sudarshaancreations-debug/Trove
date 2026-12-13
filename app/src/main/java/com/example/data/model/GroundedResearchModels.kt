package com.example.data.model

enum class GroundedResearchMode(
    val label: String,
    val subtitle: String
) {
    DEEP_RESEARCH(
        label = "Deep Research",
        subtitle = "Live Google Search + Google Maps synthesis"
    ),
    GOOGLE_SEARCH(
        label = "Google Search",
        subtitle = "Real-time prices, offers, reviews & web facts"
    ),
    GOOGLE_MAPS(
        label = "Google Maps",
        subtitle = "Verified places, addresses, hours & nearby picks"
    )
}

data class GroundedWebSource(
    val title: String,
    val uri: String
)

data class GroundedMapPlace(
    val title: String,
    val uri: String,
    val placeId: String = ""
)

data class GroundedResearchResult(
    val query: String,
    val mode: GroundedResearchMode,
    val answerText: String,
    val webSources: List<GroundedWebSource> = emptyList(),
    val mapPlaces: List<GroundedMapPlace> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val searchEntryPointHtml: String? = null
)

sealed interface GroundedResearchState {
    data object Idle : GroundedResearchState
    data class InProgress(
        val stepLabel: String,
        val streamedText: String = ""
    ) : GroundedResearchState

    data class Success(val result: GroundedResearchResult) : GroundedResearchState
    data class Error(val message: String) : GroundedResearchState
}
