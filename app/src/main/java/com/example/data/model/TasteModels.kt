package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FoodVisitStatus(val key: String, val label: String) {
    BEEN("BEEN", "Been"),
    WANT_TO_TRY("WANT_TO_TRY", "Want to Try");

    companion object {
        fun fromKey(raw: String?): FoodVisitStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BEEN
    }
}

enum class TasteSentimentTier(
    val key: String,
    val label: String,
    val emojiLabel: String,
    val minScore: Double,
    val maxScore: Double,
    val defaultScore: Double
) {
    LOVED("LOVED", "Loved It", "Loved", 7.2, 9.9, 8.6),
    FINE("FINE", "It Was Fine", "Fine", 4.2, 7.1, 5.8),
    SKIP("SKIP", "Not For Me", "Skip", 1.0, 4.1, 2.8);

    companion object {
        fun fromKey(raw: String?): TasteSentimentTier =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: LOVED
    }
}

val POPULAR_FOOD_CUISINES = listOf(
    "Biryani",
    "South Indian",
    "Cafe & Coffee",
    "Street Food",
    "North Indian",
    "Pan-Asian",
    "Italian & Pizza",
    "Bakery & Desserts",
    "Burgers & Fast Casual",
    "Coastal & Seafood",
    "Other"
)

@Keep
@IgnoreExtraProperties
data class FoodSpotRank(
    @DocumentId val id: String = "",
    val userId: String = "",
    val restaurantName: String = "",
    val city: String = "Bengaluru",
    val neighborhood: String = "",
    val cuisine: String = "South Indian",
    val visitStatus: String = FoodVisitStatus.BEEN.key,
    val sentimentTier: String = TasteSentimentTier.LOVED.key,
    val rankScore: Double = 8.5,
    val comparisonsCount: Int = 0,
    val signatureDishes: List<String> = emptyList(),
    val unfilteredNote: String = "",
    val estimatedCostForTwo: Double = 0.0,
    val sharedToFeed: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasValidCoordinates(): Boolean =
        kotlin.math.abs(latitude) > 0.0001 || kotlin.math.abs(longitude) > 0.0001

    fun toCreateMap(uid: String): Map<String, Any> {
        val status = FoodVisitStatus.fromKey(visitStatus)
        val tier = TasteSentimentTier.fromKey(sentimentTier)
        val safeScore = if (status == FoodVisitStatus.WANT_TO_TRY) {
            0.0
        } else {
            rankScore.coerceIn(0.0, 10.0)
        }
        return mapOf(
            "userId" to uid,
            "restaurantName" to restaurantName.trim().ifBlank { "Unnamed Spot" }.take(100),
            "city" to city.trim().ifBlank { "Bengaluru" }.take(60),
            "neighborhood" to neighborhood.trim().take(80),
            "cuisine" to cuisine.trim().ifBlank { "Other" }.take(40),
            "visitStatus" to status.key,
            "sentimentTier" to tier.key,
            "rankScore" to safeScore,
            "comparisonsCount" to comparisonsCount.coerceIn(0, 10000),
            "signatureDishes" to signatureDishes
                .map { it.trim().take(120) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(15),
            "unfilteredNote" to unfilteredNote.trim().take(400),
            "estimatedCostForTwo" to estimatedCostForTwo.coerceIn(0.0, 10000000.0),
            "sharedToFeed" to sharedToFeed,
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "photoBase64" to photoBase64.take(175000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CuratedFoodList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val city: String = "",
    val description: String = "",
    val spotIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "My Food List" }.take(80),
        "city" to city.trim().take(60),
        "description" to description.trim().take(240),
        "spotIds" to spotIds.map { it.trim().take(128) }.filter { it.isNotBlank() }.distinct().take(50),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FollowedFoodie(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "targetUid" to targetUid.trim().take(128),
        "targetName" to targetName.trim().ifBlank { "Foodie" }.take(80),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CommunityTastePost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val restaurantName: String = "",
    val city: String = "",
    val cuisine: String = "",
    val topDish: String = "",
    val sentimentTier: String = TasteSentimentTier.LOVED.key,
    val rankScore: Double = 8.5,
    val unfilteredNote: String = "",
    val estimatedCostForTwo: Double = 0.0,
    val clinkedByUids: List<String> = emptyList(),
    val clinkCount: Int = 0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasValidCoordinates(): Boolean =
        kotlin.math.abs(latitude) > 0.0001 || kotlin.math.abs(longitude) > 0.0001

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "authorName" to authorName.trim().ifBlank { "Trove Foodie" }.take(80),
        "restaurantName" to restaurantName.trim().ifBlank { "Food Spot" }.take(100),
        "city" to city.trim().ifBlank { "Bengaluru" }.take(60),
        "cuisine" to cuisine.trim().ifBlank { "Other" }.take(40),
        "topDish" to topDish.trim().take(100),
        "sentimentTier" to TasteSentimentTier.fromKey(sentimentTier).key,
        "rankScore" to rankScore.coerceIn(0.0, 10.0),
        "unfilteredNote" to unfilteredNote.trim().take(320),
        "estimatedCostForTwo" to estimatedCostForTwo.coerceIn(0.0, 10000000.0),
        "clinkedByUids" to emptyList<String>(),
        "clinkCount" to 0,
        "latitude" to latitude.coerceIn(-90.0, 90.0),
        "longitude" to longitude.coerceIn(-180.0, 180.0),
        "photoBase64" to photoBase64.take(175000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class TasteComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "authorName" to authorName.trim().ifBlank { "Trove Foodie" }.take(80),
        "text" to text.trim().take(240),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

data class PalateMatchSummary(
    val matchPercent: Int,
    val sharedCuisines: List<String>,
    val sharedSpots: List<String>,
    val verdict: String
)

data class CityLeaderboardEntry(
    val restaurantName: String,
    val city: String,
    val cuisine: String,
    val averageScore: Double,
    val reviewsCount: Int,
    val totalClinks: Int,
    val topDishes: List<String>,
    val averageCostForTwo: Double,
    val samplePhotoBase64: String
)

data class TasteBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class CuisineTasteStat(
    val cuisine: String,
    val count: Int,
    val averageScore: Double,
    val shareRatio: Float
)

data class TastePersonalityProfile(
    val archetypeTitle: String,
    val archetypeSummary: String,
    val totalBeen: Int,
    val totalWantToTry: Int,
    val totalDishesLogged: Int,
    val citiesExplored: List<String>,
    val averageCostForTwo: Double,
    val topCuisines: List<CuisineTasteStat>,
    val badges: List<TasteBadge>
)

data class AiPalateSuggestion(
    val dishIdea: String,
    val cuisine: String,
    val whyItFitsYourPalate: String,
    val estimatedCostForTwo: Double,
    val cityTip: String
)
