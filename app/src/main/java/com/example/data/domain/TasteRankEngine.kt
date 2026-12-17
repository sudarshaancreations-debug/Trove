package com.example.data.domain

import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CommunityTastePost
import com.example.data.model.CuisineTasteStat
import com.example.data.model.CuratedFoodList
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.PalateMatchSummary
import com.example.data.model.TasteBadge
import com.example.data.model.TastePersonalityProfile
import com.example.data.model.TasteSentimentTier
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Pure domain engine for Clink-style "Rank, Don't Rate" head-to-head comparisons
 * and dynamic Food Personality + Badges calculation.
 */
object TasteRankEngine {

    private fun round1(value: Double): Double = round(value * 10.0) / 10.0

    /**
     * Given a list of existing ranked spots in the same sentiment tier (sorted descending by rankScore)
     * and the insertion index determined via binary-search "This or That" comparisons,
     * returns the new spot's score AND any neighbor score adjustments needed to keep ordering crisp.
     */
    fun computeInsertionScore(
        tier: TasteSentimentTier,
        existingInTierDescending: List<FoodSpotRank>,
        insertIndex: Int
    ): Double {
        if (existingInTierDescending.isEmpty()) return tier.defaultScore

        val clampedIdx = insertIndex.coerceIn(0, existingInTierDescending.size)
        val rawScore = when {
            clampedIdx == 0 -> {
                val top = existingInTierDescending.first().rankScore
                (top + 0.3).coerceAtMost(tier.maxScore)
            }
            clampedIdx >= existingInTierDescending.size -> {
                val bottom = existingInTierDescending.last().rankScore
                (bottom - 0.3).coerceAtLeast(tier.minScore)
            }
            else -> {
                val above = existingInTierDescending[clampedIdx - 1].rankScore
                val below = existingInTierDescending[clampedIdx].rankScore
                (above + below) / 2.0
            }
        }
        return round1(rawScore.coerceIn(tier.minScore, tier.maxScore))
    }

    /**
     * Applies a head-to-head "This or That" matchup between two already-ranked spots
     * using bounded Elo-style score updates that always preserve 0.0..10.0 bounds.
     * Returns updated (winnerScore, loserScore).
     */
    fun applyHeadToHeadMatchup(
        winner: FoodSpotRank,
        loser: FoodSpotRank
    ): Pair<Double, Double> {
        val diff = winner.rankScore - loser.rankScore
        // Bigger boost if the lower-ranked spot upset the higher-ranked one
        val delta = when {
            diff < -1.0 -> 0.5
            diff < 0.0 -> 0.4
            diff < 0.8 -> 0.2
            else -> 0.1
        }
        val winnerTier = TasteSentimentTier.fromKey(winner.sentimentTier)
        val loserTier = TasteSentimentTier.fromKey(loser.sentimentTier)

        val newWinner = round1((winner.rankScore + delta).coerceIn(winnerTier.minScore, 9.9))
        val newLoser = round1((loser.rankScore - delta).coerceIn(1.0, loserTier.maxScore))

        // Ensure winner ends strictly at or above loser when in same tier
        val adjustedWinner = if (winner.sentimentTier == loser.sentimentTier && newWinner <= newLoser) {
            round1((newLoser + 0.2).coerceAtMost(9.9))
        } else {
            newWinner
        }
        return adjustedWinner to newLoser
    }

    /**
     * Picks the most informative pair of visited spots for a quick "This or That" Battle:
     * prioritizes spots with fewer comparisons and close scores.
     */
    fun pickNextBattlePair(beenSpots: List<FoodSpotRank>): Pair<FoodSpotRank, FoodSpotRank>? {
        if (beenSpots.size < 2) return null
        val sortedByNeed = beenSpots.sortedWith(
            compareBy<FoodSpotRank> { it.comparisonsCount }.thenByDescending { it.rankScore }
        )
        val first = sortedByNeed.first()
        val opponent = beenSpots
            .filter { it.id != first.id }
            .minByOrNull { candidate ->
                val sameTierBonus = if (candidate.sentimentTier == first.sentimentTier) 0.0 else 3.0
                sameTierBonus + abs(candidate.rankScore - first.rankScore)
            } ?: return null
        return first to opponent
    }

    /**
     * Dynamically builds the user's Food Personality, cuisine breakdown, and unlockable badges
     * strictly from their real logged food spots and curated lists.
     */
    fun analyzeFoodPersonality(
        spots: List<FoodSpotRank>,
        lists: List<CuratedFoodList>
    ): TastePersonalityProfile {
        val been = spots.filter { it.visitStatus == FoodVisitStatus.BEEN.key }
        val wantToTry = spots.filter { it.visitStatus == FoodVisitStatus.WANT_TO_TRY.key }
        val totalDishes = spots.sumOf { it.signatureDishes.size }
        val cities = spots.map { it.city.trim() }.filter { it.isNotBlank() }.distinct()
        val totalComparisons = been.sumOf { it.comparisonsCount }
        val sharedCount = been.count { it.sharedToFeed }

        val pricedSpots = been.filter { it.estimatedCostForTwo > 0.0 }
        val avgCost = if (pricedSpots.isEmpty()) 0.0 else pricedSpots.map { it.estimatedCostForTwo }.average()

        val cuisineGroups = been.groupBy { it.cuisine.ifBlank { "Other" } }
        val totalBeenSafe = been.size.coerceAtLeast(1)
        val topCuisines = cuisineGroups.entries
            .map { (cuisine, group) ->
                CuisineTasteStat(
                    cuisine = cuisine,
                    count = group.size,
                    averageScore = round1(group.map { it.rankScore }.average()),
                    shareRatio = (group.size.toFloat() / totalBeenSafe.toFloat()).coerceIn(0f, 1f)
                )
            }
            .sortedWith(compareByDescending<CuisineTasteStat> { it.count }.thenByDescending { it.averageScore })
            .take(5)

        val topCuisine = topCuisines.firstOrNull()?.cuisine.orEmpty()
        val (archetypeTitle, archetypeSummary) = when {
            been.isEmpty() -> "Fresh Palate Starter" to
                "Log your first restaurant and signature dish to start shaping your personal taste identity."
            topCuisine.contains("Biryani", ignoreCase = true) || topCuisine.contains("Street", ignoreCase = true) ->
                "Flavor & Spice Trailblazer" to
                    "You chase bold local icons—from standout $topCuisine spots to unforgettable street-side finds across ${cities.size} ${if (cities.size == 1) "city" else "cities"}."
            topCuisine.contains("Cafe", ignoreCase = true) || topCuisine.contains("Bakery", ignoreCase = true) ->
                "Third-Wave Cafe Curator" to
                    "Your palate leans toward artisanal brews, slow mornings, and standout bakes with $totalDishes dishes cataloged."
            topCuisine.contains("South Indian", ignoreCase = true) ->
                "Filter-Coffee & Dosa Purist" to
                    "Crisp textures, classic comfort, and zero-hype local gems define your #1 ranked spots."
            cities.size >= 3 -> "Multi-City Taste Nomad" to
                "You've already mapped dishes across ${cities.size} cities with $totalComparisons head-to-head taste calls."
            been.size >= 5 -> "Discerning Dish Ranker" to
                "You skip star ratings and trust head-to-head matchups—$totalDishes dishes logged across ${been.size} visited spots."
            else -> "Rising Local Foodie" to
                "Your personal food map is taking shape around $topCuisine and ${been.size} ranked ${if (been.size == 1) "spot" else "spots"}."
        }

        val badges = listOf(
            TasteBadge(
                id = "first_clink",
                title = "First Clink",
                description = "Rank your first visited spot",
                unlocked = been.isNotEmpty(),
                progressLabel = "${been.size.coerceAtMost(1)}/1"
            ),
            TasteBadge(
                id = "dish_detective",
                title = "Dish Detective",
                description = "Log 5 specific signature dishes",
                unlocked = totalDishes >= 5,
                progressLabel = "${totalDishes.coerceAtMost(5)}/5"
            ),
            TasteBadge(
                id = "taste_judge",
                title = "Head-to-Head Judge",
                description = "Complete 3 This-or-That rank battles",
                unlocked = totalComparisons >= 3,
                progressLabel = "${totalComparisons.coerceAtMost(3)}/3"
            ),
            TasteBadge(
                id = "list_curator",
                title = "List Curator",
                description = "Create a curated city food list",
                unlocked = lists.isNotEmpty(),
                progressLabel = "${lists.size.coerceAtMost(1)}/1"
            ),
            TasteBadge(
                id = "city_hopper",
                title = "City Hopper",
                description = "Log spots across 2 or more cities",
                unlocked = cities.size >= 2,
                progressLabel = "${cities.size.coerceAtMost(2)}/2"
            ),
            TasteBadge(
                id = "social_clinker",
                title = "Unfiltered Voice",
                description = "Share a real take to the Taste Feed",
                unlocked = sharedCount >= 1,
                progressLabel = "${sharedCount.coerceAtMost(1)}/1"
            )
        )

        return TastePersonalityProfile(
            archetypeTitle = archetypeTitle,
            archetypeSummary = archetypeSummary,
            totalBeen = been.size,
            totalWantToTry = wantToTry.size,
            totalDishesLogged = totalDishes,
            citiesExplored = cities,
            averageCostForTwo = avgCost,
            topCuisines = topCuisines,
            badges = badges
        )
    }

    /**
     * Calculates a real Palate Match % between the signed-in user's ranked spots
     * and another foodie's shared takes (comparing cuisines, shared restaurants, and scoring proximity).
     */
    fun computePalateMatch(
        myBeenSpots: List<FoodSpotRank>,
        otherPosts: List<CommunityTastePost>
    ): PalateMatchSummary {
        if (myBeenSpots.isEmpty() || otherPosts.isEmpty()) {
            return PalateMatchSummary(
                matchPercent = 65,
                sharedCuisines = emptyList(),
                sharedSpots = emptyList(),
                verdict = "Rank a couple more spots to sharpen your Palate Match %."
            )
        }

        val myCuisines = myBeenSpots.map { it.cuisine.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val otherCuisines = otherPosts.map { it.cuisine.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val sharedCuisinesLower = myCuisines.intersect(otherCuisines)
        val sharedCuisines = otherPosts
            .map { it.cuisine.trim() }
            .filter { it.lowercase() in sharedCuisinesLower }
            .distinct()

        val cuisineUnion = (myCuisines + otherCuisines).size.coerceAtLeast(1)
        val cuisineScore = (sharedCuisinesLower.size.toDouble() / cuisineUnion.toDouble()) * 42.0

        val myBySpot = myBeenSpots.associateBy { it.restaurantName.trim().lowercase() }
        val sharedSpots = mutableListOf<String>()
        val scoreDiffs = mutableListOf<Double>()
        otherPosts.forEach { post ->
            val key = post.restaurantName.trim().lowercase()
            val mine = myBySpot[key]
            if (mine != null) {
                sharedSpots.add(post.restaurantName)
                scoreDiffs.add(abs(mine.rankScore - post.rankScore))
            }
        }
        val agreementScore = if (scoreDiffs.isNotEmpty()) {
            val avgDiff = scoreDiffs.average()
            ((1.0 - (avgDiff / 6.0).coerceIn(0.0, 1.0)) * 30.0)
        } else {
            val myAvg = myBeenSpots.map { it.rankScore }.average()
            val otherAvg = otherPosts.map { it.rankScore }.average()
            ((1.0 - (abs(myAvg - otherAvg) / 6.0).coerceIn(0.0, 1.0)) * 18.0)
        }

        val myCities = myBeenSpots.map { it.city.trim().lowercase() }.toSet()
        val otherCities = otherPosts.map { it.city.trim().lowercase() }.toSet()
        val cityBonus = if (myCities.intersect(otherCities).isNotEmpty()) 10.0 else 3.0

        val pct = (22.0 + cuisineScore + agreementScore + cityBonus).roundToInt().coerceIn(35, 99)
        val verdict = when {
            pct >= 85 -> "Palate Soulmate — you share the exact same cravings and standards."
            pct >= 72 -> "Strong Taste Match — great person to follow for reliable picks."
            pct >= 58 -> "Good Overlap — worth checking their top-ranked gems."
            else -> "Fresh Perspective — introduces new cuisines outside your usual rotation."
        }
        return PalateMatchSummary(
            matchPercent = pct,
            sharedCuisines = sharedCuisines.take(4),
            sharedSpots = sharedSpots.distinct().take(4),
            verdict = verdict
        )
    }

    /**
     * Builds an aggregated City/Neighborhood Community Leaderboard from real community takes
     * and the user's own ranked spots.
     */
    fun buildCityLeaderboard(
        communityPosts: List<CommunityTastePost>,
        myBeenSpots: List<FoodSpotRank>,
        cityFilter: String
    ): List<CityLeaderboardEntry> {
        data class RawEntry(
            val name: String,
            val city: String,
            val cuisine: String,
            val score: Double,
            val clinks: Int,
            val dishes: List<String>,
            val cost: Double,
            val photo: String
        )

        val combined = buildList {
            communityPosts.forEach { p ->
                add(
                    RawEntry(
                        name = p.restaurantName.trim(),
                        city = p.city.trim(),
                        cuisine = p.cuisine.trim(),
                        score = p.rankScore,
                        clinks = p.clinkCount,
                        dishes = listOfNotNull(p.topDish.takeIf { it.isNotBlank() }),
                        cost = p.estimatedCostForTwo,
                        photo = p.photoBase64
                    )
                )
            }
            myBeenSpots.filter { !it.sharedToFeed }.forEach { s ->
                add(
                    RawEntry(
                        name = s.restaurantName.trim(),
                        city = s.city.trim(),
                        cuisine = s.cuisine.trim(),
                        score = s.rankScore,
                        clinks = 0,
                        dishes = s.signatureDishes,
                        cost = s.estimatedCostForTwo,
                        photo = s.photoBase64
                    )
                )
            }
        }.filter { entry ->
            entry.name.isNotBlank() &&
                com.example.data.model.matchesCityFilter(entry.city, cityFilter)
        }

        return combined
            .groupBy { "${it.name.lowercase()}|${com.example.data.model.normalizeClinkCity(it.city).lowercase()}" }
            .values
            .map { group ->
                val head = group.first()
                val priced = group.filter { it.cost > 0.0 }
                CityLeaderboardEntry(
                    restaurantName = head.name,
                    city = com.example.data.model.normalizeClinkCity(head.city),
                    cuisine = head.cuisine,
                    averageScore = round1(group.map { it.score }.average()),
                    reviewsCount = group.size,
                    totalClinks = group.sumOf { it.clinks },
                    topDishes = group.flatMap { it.dishes }.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4),
                    averageCostForTwo = if (priced.isEmpty()) 0.0 else priced.map { it.cost }.average(),
                    samplePhotoBase64 = group.firstNotNullOfOrNull { it.photo.takeIf { p -> p.isNotBlank() } }.orEmpty()
                )
            }
            .sortedWith(
                compareByDescending<CityLeaderboardEntry> { it.averageScore }
                    .thenByDescending { it.totalClinks }
                    .thenByDescending { it.reviewsCount }
            )
            .take(25)
    }

    /**
     * Haversine great-circle distance in kilometers for "1.5 km away" Saved & Popular badges.
     */
    fun computeDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        if ((abs(lat1) < 0.0001 && abs(lng1) < 0.0001) || (abs(lat2) < 0.0001 && abs(lng2) < 0.0001)) {
            return -1.0
        }
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLng / 2.0) * kotlin.math.sin(dLng / 2.0)
        val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
        return round1(earthRadiusKm * c)
    }

    fun formatDistanceKm(distanceKm: Double): String {
        if (distanceKm < 0.0) return ""
        return if (distanceKm < 1.0) "${(distanceKm * 1000).roundToInt()} m" else "${round1(distanceKm)} km"
    }

    /**
     * Progressive Clink-style unlocks:
     * - Derived 0-10 rank scores unlock after 5 ranked places.
     * - Full Taste Twins ("For You") unlocks after 6 ranked places/dishes AND 1 friend invite (or 10+ logged spots).
     */
    fun computeUnlockProgress(
        beenSpots: List<FoodSpotRank>,
        invitesSentCount: Int
    ): com.example.data.model.TasteUnlockProgress {
        val rankedCount = beenSpots.size
        val dishesCount = beenSpots.sumOf { it.signatureDishes.size }
        val rankScoreTarget = 5
        val twinsTargetSpots = 6
        val combinedActivity = rankedCount + dishesCount
        val rankScoreUnlocked = rankedCount >= rankScoreTarget
        val tasteTwinsUnlocked = (combinedActivity >= twinsTargetSpots && invitesSentCount >= 1) || rankedCount >= 8
        return com.example.data.model.TasteUnlockProgress(
            rankedSpotsCount = rankedCount,
            totalDishesCount = dishesCount,
            invitesSentCount = invitesSentCount,
            rankScoreUnlocked = rankScoreUnlocked,
            rankScoreTarget = rankScoreTarget,
            tasteTwinsUnlocked = tasteTwinsUnlocked,
            tasteTwinsTargetSpots = twinsTargetSpots
        )
    }

    /**
     * Computes category-specific Taste Match % (e.g., Dosa vs Biryani vs Filter Coffee)
     * comparing the user's ranked spots and another foodie's posts within each dish category.
     */
    fun computeCategoryPalateMatches(
        myBeenSpots: List<FoodSpotRank>,
        otherPosts: List<CommunityTastePost>
    ): List<com.example.data.model.CategoryTasteMatch> {
        val results = mutableListOf<com.example.data.model.CategoryTasteMatch>()
        com.example.data.model.FOLLOWABLE_DISH_CATEGORIES.forEach { cat ->
            val mine = myBeenSpots.filter {
                com.example.data.model.matchesDishCategory(cat.key, it.cuisine, it.signatureDishes, it.restaurantName, it.unfilteredNote)
            }
            val theirs = otherPosts.filter {
                com.example.data.model.matchesDishCategory(cat.key, it.cuisine, listOf(it.topDish), it.restaurantName, it.unfilteredNote)
            }
            if (theirs.isNotEmpty()) {
                val pct = if (mine.isEmpty()) {
                    54
                } else {
                    val myAvg = mine.map { it.rankScore }.average()
                    val theirAvg = theirs.map { it.rankScore }.average()
                    val sharedSpots = mine.map { it.restaurantName.lowercase() }.toSet()
                        .intersect(theirs.map { it.restaurantName.lowercase() }.toSet()).size
                    val proximity = (1.0 - (abs(myAvg - theirAvg) / 5.0).coerceIn(0.0, 1.0)) * 38.0
                    (52.0 + proximity + (sharedSpots * 9.0)).roundToInt().coerceIn(40, 99)
                }
                results.add(
                    com.example.data.model.CategoryTasteMatch(
                        category = cat.label,
                        matchPercent = pct,
                        sharedSignals = mine.size + theirs.size
                    )
                )
            }
        }
        return results.sortedByDescending { it.matchPercent }.take(4)
    }

    /**
     * Builds ranked Taste Twins from community posts, excluding the signed-in user and blocked users.
     */
    fun computeTasteTwins(
        myBeenSpots: List<FoodSpotRank>,
        communityPosts: List<CommunityTastePost>,
        currentUserId: String,
        blockedUserIds: Set<String>
    ): List<com.example.data.model.TasteTwinSummary> {
        return communityPosts
            .filter { it.userId != currentUserId && it.userId !in blockedUserIds }
            .groupBy { it.userId }
            .entries
            .map { (uid, authorPosts) ->
                val primary = authorPosts.first()
                val overall = computePalateMatch(myBeenSpots, authorPosts)
                val catMatches = computeCategoryPalateMatches(myBeenSpots, authorPosts)
                val handle = "@" + primary.authorName
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "foodie" }
                com.example.data.model.TasteTwinSummary(
                    userId = uid,
                    authorName = primary.authorName.ifBlank { "Saveyo Foodie" },
                    handle = handle,
                    city = com.example.data.model.normalizeClinkCity(primary.city).ifBlank { "Bangalore" },
                    overallMatchPercent = overall.matchPercent,
                    categoryMatches = catMatches,
                    topRankedSpots = authorPosts.sortedByDescending { it.rankScore }.take(3),
                    sharedCuisines = overall.sharedCuisines
                )
            }
            .sortedByDescending { it.overallMatchPercent }
    }

    /**
     * Builds the Clink-style Weekly City Digest dynamically from real city activity.
     */
    fun buildWeeklyCityDigest(
        selectedCity: String,
        selectedNeighborhood: String,
        communityPosts: List<CommunityTastePost>,
        myBeenSpots: List<FoodSpotRank>
    ): com.example.data.model.WeeklyCityDigest {
        val city = if (selectedCity == "All Cities" || selectedCity.isBlank()) {
            "Bangalore"
        } else {
            com.example.data.model.normalizeClinkCity(selectedCity)
        }
        val cityPosts = communityPosts.filter { com.example.data.model.matchesCityFilter(it.city, city) }
        val citySpots = myBeenSpots.filter { com.example.data.model.matchesCityFilter(it.city, city) }
        val uniquePlaces = (cityPosts.map { it.restaurantName.trim() } + citySpots.map { it.restaurantName.trim() })
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
        val uniqueAuthors = cityPosts.map { it.userId }.distinct()
        val firstReviewCount = cityPosts.groupBy { it.restaurantName.lowercase() }.count { it.value.size == 1 }
        val topDish = (cityPosts.map { it.topDish } + citySpots.flatMap { it.signatureDishes })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: if (city == "Hyderabad") "Mutton Dum Biryani" else "Benne Masala Dosa"
        val mood = when {
            uniquePlaces.size >= 8 -> "busy"
            uniquePlaces.size >= 4 -> "tasty"
            else -> "fresh"
        }
        val weekOfYear = java.util.Calendar.getInstance().get(java.util.Calendar.WEEK_OF_YEAR).coerceAtLeast(1)
        return com.example.data.model.WeeklyCityDigest(
            issueNumber = weekOfYear,
            city = city,
            neighborhood = selectedNeighborhood.ifBlank { if (city == "Hyderabad") "Jubilee Hills" else "Jayanagar" },
            moodWord = mood,
            placesRankedNearYou = uniquePlaces.size.coerceAtLeast(1),
            firstReviewsCount = firstReviewCount.coerceAtLeast(citySpots.size.coerceAtMost(3)),
            newFacesCount = uniqueAuthors.size.coerceAtLeast(1),
            topTrendingDish = topDish,
            spotlightSpots = uniquePlaces.take(4)
        )
    }

    /**
     * Derives activity notifications from real clinks, Taste Twins, and unlock milestones.
     */
    fun buildNotifications(
        myBeenSpots: List<FoodSpotRank>,
        communityPosts: List<CommunityTastePost>,
        currentUserId: String,
        blockedUserIds: Set<String>
    ): List<com.example.data.model.TasteNotificationItem> {
        val list = mutableListOf<com.example.data.model.TasteNotificationItem>()
        communityPosts
            .filter { it.userId == currentUserId && it.clinkCount > 0 }
            .forEach { ownPost ->
                list.add(
                    com.example.data.model.TasteNotificationItem(
                        id = "notif_clink_${ownPost.id}",
                        title = "${ownPost.clinkCount} ${if (ownPost.clinkCount == 1) "foodie" else "foodies"} clinked your take",
                        subtitle = "${ownPost.restaurantName} · ${ownPost.topDish.ifBlank { ownPost.cuisine }}",
                        badge = "CLINK"
                    )
                )
            }
        val twins = computeTasteTwins(myBeenSpots, communityPosts, currentUserId, blockedUserIds)
        twins.take(3).forEach { twin ->
            val topCat = twin.categoryMatches.firstOrNull()
            val detail = if (topCat != null) {
                "${twin.overallMatchPercent}% overall · ${topCat.matchPercent}% on ${topCat.category}"
            } else {
                "${twin.overallMatchPercent}% palate overlap in ${twin.city}"
            }
            list.add(
                com.example.data.model.TasteNotificationItem(
                    id = "notif_twin_${twin.userId}",
                    title = "Taste Match with ${twin.authorName}",
                    subtitle = detail,
                    badge = "${twin.overallMatchPercent}%",
                    targetUid = twin.userId,
                    targetName = twin.authorName
                )
            )
        }
        return list
    }
}

