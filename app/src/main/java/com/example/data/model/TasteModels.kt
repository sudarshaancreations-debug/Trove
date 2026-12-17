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
    "Dosa & South Indian",
    "Pizza & Italian",
    "Cafe & Coffee",
    "Street Food & Chaat",
    "Kebabs & North Indian",
    "Pan-Asian & Ramen",
    "Bakery & Desserts",
    "Burgers & Fast Casual",
    "Coastal & Seafood",
    "Other"
)

val CLINK_LAUNCH_CITIES = listOf("Bangalore", "Hyderabad")

data class DishCategoryOption(
    val key: String,
    val label: String,
    val tagline: String,
    val keywords: List<String>
)

val FOLLOWABLE_DISH_CATEGORIES = listOf(
    DishCategoryOption(
        key = "Biryani",
        label = "Biryani",
        tagline = "Dum, Donne, Hyderabadi & late-night handis",
        keywords = listOf("biryani", "donne", "dum", "pulao", "mandi", "haleem")
    ),
    DishCategoryOption(
        key = "Dosa",
        label = "Dosa",
        tagline = "Benne masala, thatte idli & crispy podi roasts",
        keywords = listOf("dosa", "benne", "idli", "vada", "south indian", "uttapam", "pongal")
    ),
    DishCategoryOption(
        key = "Pizza",
        label = "Pizza",
        tagline = "Wood-fired sourdough, Neapolitan & crispy slices",
        keywords = listOf("pizza", "sourdough", "neapolitan", "italian", "pasta", "margherita")
    ),
    DishCategoryOption(
        key = "Filter Coffee",
        label = "Filter Coffee",
        tagline = "Darshini brass tumblers & third-wave pour-overs",
        keywords = listOf("coffee", "cafe", "espresso", "latte", "mocha", "brew", "roasters", "chai")
    ),
    DishCategoryOption(
        key = "Chaat",
        label = "Chaat",
        tagline = "Street food trails, pani puri & VV Puram classics",
        keywords = listOf("chaat", "street", "pani puri", "sev", "pav", "vada pav", "momos", "roll")
    ),
    DishCategoryOption(
        key = "Kebabs",
        label = "Kebabs",
        tagline = "Charcoal tikkas, pathar ka gosht & shawarma",
        keywords = listOf("kebab", "tikka", "tandoor", "shawarma", "north indian", "butter chicken", "naan")
    ),
    DishCategoryOption(
        key = "Burgers",
        label = "Burgers",
        tagline = "Smashed patties, brioche buns & loaded fries",
        keywords = listOf("burger", "smash", "fries", "sandwich", "wings", "fast casual")
    ),
    DishCategoryOption(
        key = "Ramen & Asian",
        label = "Ramen & Asian",
        tagline = "Hand-pulled noodles, dim sum, sushi & bowls",
        keywords = listOf("ramen", "asian", "sushi", "dim sum", "noodle", "bao", "korean", "thai")
    ),
    DishCategoryOption(
        key = "Desserts",
        label = "Desserts",
        tagline = "Croissants, tiramisu, gelato & old-city sweets",
        keywords = listOf("dessert", "bakery", "cake", "tiramisu", "croissant", "gelato", "ice cream", "sweet", "meetha")
    )
)

fun normalizeClinkCity(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.equals("Bengaluru", ignoreCase = true) || trimmed.equals("Bangalore", ignoreCase = true) -> "Bangalore"
        trimmed.equals("Hyderabad", ignoreCase = true) || trimmed.equals("Hyd", ignoreCase = true) -> "Hyderabad"
        else -> trimmed
    }
}

fun matchesCityFilter(rawCity: String, selectedCity: String): Boolean {
    if (selectedCity == "All Cities" || selectedCity.isBlank()) return true
    return normalizeClinkCity(rawCity).equals(normalizeClinkCity(selectedCity), ignoreCase = true)
}

fun matchesDishCategory(
    categoryKey: String,
    cuisine: String,
    dishes: List<String>,
    restaurantName: String = "",
    note: String = ""
): Boolean {
    val opt = FOLLOWABLE_DISH_CATEGORIES.firstOrNull { it.key.equals(categoryKey, ignoreCase = true) }
        ?: return cuisine.contains(categoryKey, ignoreCase = true)
    val haystack = buildString {
        append(cuisine).append(' ')
        append(restaurantName).append(' ')
        append(dishes.joinToString(" ")).append(' ')
        append(note)
    }.lowercase()
    return opt.keywords.any { haystack.contains(it) }
}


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
        "authorName" to authorName.trim().ifBlank { "Saveyo Foodie" }.take(80),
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
        "authorName" to authorName.trim().ifBlank { "Saveyo Foodie" }.take(80),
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

enum class DietaryPreference(val key: String, val label: String, val shortLabel: String) {
    NOTHING_OFF_LIMITS("NOTHING_OFF_LIMITS", "Nothing's off limits", "All food"),
    ONLY_VEG("ONLY_VEG", "Only veg", "Veg"),
    PREFERS_NON_VEG("PREFERS_NON_VEG", "Prefers non veg", "Non-veg"),
    ONLY_HALAL("ONLY_HALAL", "Only halal", "Halal"),
    VEGAN("VEGAN", "Vegan", "Vegan"),
    ONLY_JAIN("ONLY_JAIN", "Only jain", "Jain");

    companion object {
        fun fromKey(raw: String?): DietaryPreference =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: NOTHING_OFF_LIMITS
    }
}

enum class DeliveryImportPlatform(
    val key: String,
    val label: String,
    val packageName: String,
    val fallbackUrl: String,
    val pasteHint: String
) {
    SWIGGY(
        key = "SWIGGY",
        label = "Swiggy",
        packageName = "in.swiggy.android",
        fallbackUrl = "https://www.swiggy.com/my-account/orders",
        pasteHint = "Paste your Swiggy order summary, invoice email, or upload an order history screenshot"
    ),
    ZOMATO(
        key = "ZOMATO",
        label = "Zomato",
        packageName = "com.application.zomato",
        fallbackUrl = "https://www.zomato.com/",
        pasteHint = "Paste your Zomato order history, email receipt, or upload an order screenshot"
    ),
    TOING(
        key = "TOING",
        label = "Toing",
        packageName = "in.swiggy.toing",
        fallbackUrl = "https://play.google.com/store/search?q=toing+food+delivery&c=apps",
        pasteHint = "Paste your Toing order confirmation text or upload a Toing order screenshot"
    ),
    OWNLY(
        key = "OWNLY",
        label = "Ownly",
        packageName = "com.rapido.ownly",
        fallbackUrl = "https://play.google.com/store/search?q=ownly+food+delivery&c=apps",
        pasteHint = "Paste your Ownly order receipt text or upload an Ownly order screenshot"
    )
}

enum class SavedImportChannel(val key: String, val label: String, val subtitle: String) {
    INSTAGRAM("INSTAGRAM", "Instagram", "Share a Reel or paste caption / screenshot"),
    GOOGLE_MAPS("GOOGLE_MAPS", "Google Maps", "Paste a saved list link or copied places"),
    PASTE_LIST("PASTE_LIST", "Copy / Paste List", "WhatsApp recs, notes, or blog lists"),
    SWIGGY("SWIGGY", "Swiggy", "Import past orders or receipt screenshots"),
    ZOMATO("ZOMATO", "Zomato", "Import past orders or receipt screenshots"),
    TOING("TOING", "Toing", "Import Toing food orders or screenshots"),
    OWNLY("OWNLY", "Ownly", "Import Ownly food orders or screenshots")
}

data class ImportedFoodSpotDraft(
    val restaurantName: String,
    val city: String,
    val neighborhood: String,
    val cuisine: String,
    val signatureDishes: List<String>,
    val estimatedCostForTwo: Double,
    val sourcePlatform: String,
    val note: String,
    val visitStatus: String = FoodVisitStatus.WANT_TO_TRY.key
)

data class NeighborhoodAnchorOption(
    val name: String,
    val city: String,
    val latitude: Double,
    val longitude: Double
)

val CLINK_NEIGHBORHOOD_ANCHORS = listOf(
    // Bangalore
    NeighborhoodAnchorOption("Jayanagar", "Bangalore", 12.9299, 77.5824),
    NeighborhoodAnchorOption("Indiranagar", "Bangalore", 12.9784, 77.6408),
    NeighborhoodAnchorOption("Koramangala", "Bangalore", 12.9352, 77.6245),
    NeighborhoodAnchorOption("Basavanagudi", "Bangalore", 12.9406, 77.5738),
    NeighborhoodAnchorOption("Malleshwaram", "Bangalore", 13.0031, 77.5643),
    NeighborhoodAnchorOption("HSR Layout", "Bangalore", 12.9121, 77.6446),
    NeighborhoodAnchorOption("Church Street", "Bangalore", 12.9756, 77.6066),
    NeighborhoodAnchorOption("Whitefield", "Bangalore", 12.9698, 77.7500),
    NeighborhoodAnchorOption("JP Nagar", "Bangalore", 12.9063, 77.5857),
    // Hyderabad
    NeighborhoodAnchorOption("Jubilee Hills", "Hyderabad", 17.4326, 78.4071),
    NeighborhoodAnchorOption("Banjara Hills", "Hyderabad", 17.4126, 78.4392),
    NeighborhoodAnchorOption("Charminar", "Hyderabad", 17.3616, 78.4747),
    NeighborhoodAnchorOption("Madhapur", "Hyderabad", 17.4483, 78.3915),
    NeighborhoodAnchorOption("Gachibowli", "Hyderabad", 17.4401, 78.3489),
    NeighborhoodAnchorOption("Secunderabad", "Hyderabad", 17.4399, 78.4983),
    NeighborhoodAnchorOption("Kondapur", "Hyderabad", 17.4622, 78.3568)
)

data class PopularSpotCatalogItem(
    val id: String,
    val restaurantName: String,
    val neighborhood: String,
    val city: String,
    val cuisine: String,
    val iconicDish: String,
    val estimatedCostForTwo: Double,
    val latitude: Double,
    val longitude: Double,
    val isPureVeg: Boolean,
    val vegFriendly: Boolean = true,
    val halalFriendly: Boolean = false,
    val veganFriendly: Boolean = false,
    val jainFriendly: Boolean = false,
    val savedByCount: Int = 5,
    val starterGroup: String = "Popular"
)

val POPULAR_CITY_SPOTS_CATALOG = listOf(
    // Bangalore Icons
    PopularSpotCatalogItem(
        id = "pop_toit",
        restaurantName = "Toit",
        neighborhood = "Indiranagar",
        city = "Bangalore",
        cuisine = "Burgers & Fast Casual",
        iconicDish = "Wood-fired Pizza & Brews",
        estimatedCostForTwo = 1800.0,
        latitude = 12.9794,
        longitude = 77.6407,
        isPureVeg = false,
        vegFriendly = true,
        veganFriendly = true,
        savedByCount = 14,
        starterGroup = "Popular bars of Bangalore"
    ),
    PopularSpotCatalogItem(
        id = "pop_vb",
        restaurantName = "Vidyarthi Bhavan",
        neighborhood = "Basavanagudi",
        city = "Bangalore",
        cuisine = "Dosa & South Indian",
        iconicDish = "Sagu Masala Dosa & Filter Coffee",
        estimatedCostForTwo = 260.0,
        latitude = 12.9450,
        longitude = 77.5714,
        isPureVeg = true,
        vegFriendly = true,
        veganFriendly = true,
        jainFriendly = true,
        savedByCount = 19,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_truffles",
        restaurantName = "Truffles",
        neighborhood = "Koramangala",
        city = "Bangalore",
        cuisine = "Burgers & Fast Casual",
        iconicDish = "All American Cheese Burger",
        estimatedCostForTwo = 900.0,
        latitude = 12.9336,
        longitude = 77.6143,
        isPureVeg = false,
        vegFriendly = true,
        halalFriendly = true,
        savedByCount = 12,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_byg",
        restaurantName = "Byg Brewski Brewing Company",
        neighborhood = "Sarjapur Road",
        city = "Bangalore",
        cuisine = "Pizza & Italian",
        iconicDish = "Smoked Chicken Pizza & Craft Ale",
        estimatedCostForTwo = 2000.0,
        latitude = 12.9056,
        longitude = 77.6844,
        isPureVeg = false,
        vegFriendly = true,
        savedByCount = 9,
        starterGroup = "Popular bars of Bangalore"
    ),
    PopularSpotCatalogItem(
        id = "pop_mtr",
        restaurantName = "MTR",
        neighborhood = "Lalbagh",
        city = "Bangalore",
        cuisine = "Dosa & South Indian",
        iconicDish = "Rava Idli, Khara Bath & Chandrahara",
        estimatedCostForTwo = 350.0,
        latitude = 12.9552,
        longitude = 77.5855,
        isPureVeg = true,
        vegFriendly = true,
        veganFriendly = true,
        jainFriendly = true,
        savedByCount = 16,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_ctr",
        restaurantName = "CTR Shri Sagar",
        neighborhood = "Malleshwaram",
        city = "Bangalore",
        cuisine = "Dosa & South Indian",
        iconicDish = "Benne Masala Dosa & Maddur Vada",
        estimatedCostForTwo = 240.0,
        latitude = 12.9982,
        longitude = 77.5695,
        isPureVeg = true,
        vegFriendly = true,
        jainFriendly = true,
        savedByCount = 17,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_meghana",
        restaurantName = "Meghana Foods",
        neighborhood = "Jayanagar",
        city = "Bangalore",
        cuisine = "Biryani",
        iconicDish = "Boneless Chicken Biryani",
        estimatedCostForTwo = 750.0,
        latitude = 12.9279,
        longitude = 77.5831,
        isPureVeg = false,
        vegFriendly = true,
        halalFriendly = true,
        savedByCount = 15,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_bobs",
        restaurantName = "Bob's Bar",
        neighborhood = "Indiranagar",
        city = "Bangalore",
        cuisine = "Kebabs & North Indian",
        iconicDish = "Ghee Roast & Natti Chilli Chicken",
        estimatedCostForTwo = 1200.0,
        latitude = 12.9718,
        longitude = 77.6412,
        isPureVeg = false,
        vegFriendly = true,
        savedByCount = 11,
        starterGroup = "Popular bars of Bangalore"
    ),
    PopularSpotCatalogItem(
        id = "pop_a2b",
        restaurantName = "Adyar Ananda Bhavan - A2B",
        neighborhood = "Jayanagar",
        city = "Bangalore",
        cuisine = "Dosa & South Indian",
        iconicDish = "Ghee Pongal & Mini Tiffin",
        estimatedCostForTwo = 400.0,
        latitude = 12.9255,
        longitude = 77.5840,
        isPureVeg = true,
        vegFriendly = true,
        veganFriendly = true,
        jainFriendly = true,
        savedByCount = 8,
        starterGroup = "Bangalore Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_ironhill",
        restaurantName = "Ironhill",
        neighborhood = "Marathahalli",
        city = "Bangalore",
        cuisine = "Pizza & Italian",
        iconicDish = "Sourdough Flatbread & Taproom Picks",
        estimatedCostForTwo = 1900.0,
        latitude = 12.9569,
        longitude = 77.7011,
        isPureVeg = false,
        vegFriendly = true,
        savedByCount = 7,
        starterGroup = "Popular bars of Bangalore"
    ),
    PopularSpotCatalogItem(
        id = "pop_thirdwave",
        restaurantName = "Third Wave Coffee",
        neighborhood = "Indiranagar",
        city = "Bangalore",
        cuisine = "Cafe & Coffee",
        iconicDish = "La Vie En Rose Latte & Almond Croissant",
        estimatedCostForTwo = 650.0,
        latitude = 12.9708,
        longitude = 77.6409,
        isPureVeg = true,
        vegFriendly = true,
        veganFriendly = true,
        savedByCount = 13,
        starterGroup = "Cafes"
    ),
    // Hyderabad Icons
    PopularSpotCatalogItem(
        id = "pop_shadab",
        restaurantName = "Hotel Shadab",
        neighborhood = "Charminar",
        city = "Hyderabad",
        cuisine = "Biryani",
        iconicDish = "Hyderabadi Mutton Dum Biryani",
        estimatedCostForTwo = 800.0,
        latitude = 17.3688,
        longitude = 78.4754,
        isPureVeg = false,
        vegFriendly = false,
        halalFriendly = true,
        savedByCount = 18,
        starterGroup = "Hyderabad Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_bawarchi",
        restaurantName = "Bawarchi RTC X Roads",
        neighborhood = "Secunderabad",
        city = "Hyderabad",
        cuisine = "Biryani",
        iconicDish = "Special Chicken Dum Biryani",
        estimatedCostForTwo = 750.0,
        latitude = 17.4062,
        longitude = 78.4975,
        isPureVeg = false,
        vegFriendly = true,
        halalFriendly = true,
        savedByCount = 16,
        starterGroup = "Hyderabad Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_niloufer",
        restaurantName = "Cafe Niloufer",
        neighborhood = "Banjara Hills",
        city = "Hyderabad",
        cuisine = "Cafe & Coffee",
        iconicDish = "Irani Chai & Bun Maska",
        estimatedCostForTwo = 320.0,
        latitude = 17.4165,
        longitude = 78.4422,
        isPureVeg = true,
        vegFriendly = true,
        jainFriendly = true,
        savedByCount = 15,
        starterGroup = "Hyderabad Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_roastery",
        restaurantName = "Roastery Coffee House",
        neighborhood = "Banjara Hills",
        city = "Hyderabad",
        cuisine = "Cafe & Coffee",
        iconicDish = "Cranberry Coffee Tonic & Cranberry Brownie",
        estimatedCostForTwo = 900.0,
        latitude = 17.4192,
        longitude = 78.4384,
        isPureVeg = false,
        vegFriendly = true,
        veganFriendly = true,
        savedByCount = 12,
        starterGroup = "Cafes"
    ),
    PopularSpotCatalogItem(
        id = "pop_chutneys",
        restaurantName = "Chutneys",
        neighborhood = "Jubilee Hills",
        city = "Hyderabad",
        cuisine = "Dosa & South Indian",
        iconicDish = "Guntur Idli & Steam Dosa with 6 Chutneys",
        estimatedCostForTwo = 600.0,
        latitude = 17.4318,
        longitude = 78.4112,
        isPureVeg = true,
        vegFriendly = true,
        veganFriendly = true,
        jainFriendly = true,
        savedByCount = 14,
        starterGroup = "Hyderabad Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_shahghouse",
        restaurantName = "Shah Ghouse",
        neighborhood = "Gachibowli",
        city = "Hyderabad",
        cuisine = "Biryani",
        iconicDish = "Mutton Biryani & Haleem",
        estimatedCostForTwo = 850.0,
        latitude = 17.4418,
        longitude = 78.3562,
        isPureVeg = false,
        vegFriendly = false,
        halalFriendly = true,
        savedByCount = 13,
        starterGroup = "Hyderabad Classics"
    ),
    PopularSpotCatalogItem(
        id = "pop_concu",
        restaurantName = "Conçu",
        neighborhood = "Jubilee Hills",
        city = "Hyderabad",
        cuisine = "Bakery & Desserts",
        iconicDish = "Tiramisu & Pistachio Tart",
        estimatedCostForTwo = 950.0,
        latitude = 17.4337,
        longitude = 78.4046,
        isPureVeg = true,
        vegFriendly = true,
        savedByCount = 10,
        starterGroup = "Cafes"
    )
)

fun matchesDietaryPreference(
    pref: DietaryPreference,
    cuisine: String,
    dishes: List<String>,
    restaurantName: String = "",
    note: String = "",
    isPureVegHint: Boolean? = null,
    halalHint: Boolean? = null,
    veganHint: Boolean? = null,
    jainHint: Boolean? = null
): Boolean {
    if (pref == DietaryPreference.NOTHING_OFF_LIMITS) return true
    val text = buildString {
        append(cuisine).append(' ')
        append(restaurantName).append(' ')
        append(dishes.joinToString(" ")).append(' ')
        append(note)
    }.lowercase()
    val hasMeatWords = listOf(
        "chicken", "mutton", "lamb", "beef", "pork", "fish", "prawn", "crab",
        "keema", "gosht", "haleem", "shawarma", "kebab", "egg", "bacon", "seafood"
    ).any { text.contains(it) }

    return when (pref) {
        DietaryPreference.NOTHING_OFF_LIMITS -> true
        DietaryPreference.ONLY_VEG -> isPureVegHint ?: !hasMeatWords
        DietaryPreference.PREFERS_NON_VEG -> hasMeatWords || isPureVegHint == false || cuisine.contains("Biryani", true) || cuisine.contains("Kebab", true) || cuisine.contains("Burger", true)
        DietaryPreference.ONLY_HALAL -> halalHint ?: (!text.contains("pork") && !text.contains("bacon") && !text.contains("bar") && !text.contains("brew"))
        DietaryPreference.VEGAN -> veganHint ?: (!hasMeatWords && !text.contains("ghee") && !text.contains("butter") && !text.contains("cheese") && !text.contains("paneer") && !text.contains("milk"))
        DietaryPreference.ONLY_JAIN -> jainHint ?: (!hasMeatWords && !text.contains("garlic") && !text.contains("onion") && !text.contains("potato"))
    }
}

data class TasteUserProfilePrefs(
    val handle: String = "",
    val bio: String = "",
    val instagramHandle: String = "",
    val favGoToPlace: String = "",
    val favGoToDish: String = "",
    val dietaryPreference: DietaryPreference = DietaryPreference.NOTHING_OFF_LIMITS,
    val isPrivateAccount: Boolean = false,
    val blockedUsers: Map<String, String> = emptyMap(),
    val selectedNeighborhood: String = "Jayanagar",
    val selectedCity: String = "Bangalore",
    val invitesSentCount: Int = 0
)

data class CategoryTasteMatch(
    val category: String,
    val matchPercent: Int,
    val sharedSignals: Int
)

data class TasteTwinSummary(
    val userId: String,
    val authorName: String,
    val handle: String,
    val city: String,
    val overallMatchPercent: Int,
    val categoryMatches: List<CategoryTasteMatch>,
    val topRankedSpots: List<CommunityTastePost>,
    val sharedCuisines: List<String>
)

data class WeeklyCityDigest(
    val issueNumber: Int,
    val city: String,
    val neighborhood: String,
    val moodWord: String,
    val placesRankedNearYou: Int,
    val firstReviewsCount: Int,
    val newFacesCount: Int,
    val topTrendingDish: String,
    val spotlightSpots: List<String>
)

data class TasteNotificationItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val targetUid: String? = null,
    val targetName: String? = null
)

data class TasteUnlockProgress(
    val rankedSpotsCount: Int,
    val totalDishesCount: Int,
    val invitesSentCount: Int,
    val rankScoreUnlocked: Boolean,
    val rankScoreTarget: Int,
    val tasteTwinsUnlocked: Boolean,
    val tasteTwinsTargetSpots: Int
)

