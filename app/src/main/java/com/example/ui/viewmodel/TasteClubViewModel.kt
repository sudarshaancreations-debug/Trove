package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.FoodSpotGeocoder
import com.example.data.domain.TasteRankEngine
import com.example.data.model.AiPalateSuggestion
import com.example.data.model.AiQuotaBucket
import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CommunityTastePost
import com.example.data.model.CuratedFoodList
import com.example.data.model.DietaryPreference
import com.example.data.model.FollowedFoodie
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.ImportedFoodSpotDraft
import com.example.data.model.QuotaCheckResult
import com.example.data.model.TasteComment
import com.example.data.model.TastePersonalityProfile
import com.example.data.model.TasteSentimentTier
import com.example.data.repository.GeminiAiService
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.TasteRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TASTE_VM_TAG = "TasteClubViewModel"
private const val TASTE_STOP_TIMEOUT_MS = 5_000L

data class TasteClubUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val beenSpots: List<FoodSpotRank> = emptyList(),
    val wantToTrySpots: List<FoodSpotRank> = emptyList(),
    val allSpots: List<FoodSpotRank> = emptyList(),
    val curatedLists: List<CuratedFoodList> = emptyList(),
    val communityFeed: List<CommunityTastePost> = emptyList(),
    val followedUids: Set<String> = emptySet(),
    val personality: TastePersonalityProfile = TasteRankEngine.analyzeFoodPersonality(emptyList(), emptyList())
)

class TasteClubViewModel(
    private val tasteRepository: TasteRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val aiService: GeminiAiService,
    private val appContext: Context,
    val currentUserId: String
) : ViewModel() {

    private val _streamError = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _quotaLimitBanner = MutableStateFlow<String?>(null)
    val quotaLimitBanner: StateFlow<String?> = _quotaLimitBanner.asStateFlow()

    private val _palateAiState = MutableStateFlow<AiTaskState<List<AiPalateSuggestion>>>(AiTaskState.Idle)
    val palateAiState: StateFlow<AiTaskState<List<AiPalateSuggestion>>> = _palateAiState.asStateFlow()

    private val _foodImportAiState = MutableStateFlow<AiTaskState<List<ImportedFoodSpotDraft>>>(AiTaskState.Idle)
    val foodImportAiState: StateFlow<AiTaskState<List<ImportedFoodSpotDraft>>> = _foodImportAiState.asStateFlow()

    private fun <T> Flow<T>.safeTasteStream(defaultValue: T, label: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TASTE_VM_TAG, "Error observing $label", rootError)
            _streamError.value = rootError.localizedMessage ?: "Failed to load $label"
            emit(defaultValue)
        }

    val uiState: StateFlow<TasteClubUiState> = combine(
        tasteRepository.observeFoodSpots(currentUserId).safeTasteStream(emptyList(), "food spots"),
        tasteRepository.observeFoodLists(currentUserId).safeTasteStream(emptyList(), "food lists"),
        tasteRepository.observeFollowedFoodies(currentUserId).safeTasteStream(emptyList(), "following"),
        tasteRepository.observeCommunityTasteFeed(currentUserId).safeTasteStream(emptyList(), "taste feed"),
        _streamError
    ) { spots, lists, followed, feed, err ->
        val been = spots
            .filter { it.visitStatus == FoodVisitStatus.BEEN.key }
            .sortedWith(compareByDescending<FoodSpotRank> { it.rankScore }.thenByDescending { it.comparisonsCount })
        val wantToTry = spots
            .filter { it.visitStatus == FoodVisitStatus.WANT_TO_TRY.key }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        val sortedLists = lists.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        val personality = TasteRankEngine.analyzeFoodPersonality(spots, sortedLists)

        TasteClubUiState(
            isLoading = false,
            errorMessage = err,
            beenSpots = been,
            wantToTrySpots = wantToTry,
            allSpots = spots,
            curatedLists = sortedLists,
            communityFeed = feed,
            followedUids = followed.map { it.targetUid }.toSet(),
            personality = personality
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(TASTE_STOP_TIMEOUT_MS),
        initialValue = TasteClubUiState(isLoading = true)
    )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearStreamError() {
        _streamError.value = null
    }

    fun clearQuotaLimitBanner() {
        _quotaLimitBanner.value = null
    }

    fun saveFoodSpot(
        spot: FoodSpotRank,
        authorDisplayName: String,
        alsoPublishToFeed: Boolean
    ) {
        viewModelScope.launch {
            val (resolvedLat, resolvedLng) = if (spot.hasValidCoordinates()) {
                spot.latitude to spot.longitude
            } else {
                FoodSpotGeocoder.resolveCoordinates(
                    context = appContext,
                    restaurantName = spot.restaurantName,
                    neighborhood = spot.neighborhood,
                    city = spot.city
                )
            }
            val spotToSave = spot.copy(
                sharedToFeed = alsoPublishToFeed,
                latitude = resolvedLat,
                longitude = resolvedLng
            )
            val result = if (spot.id.isBlank()) {
                tasteRepository.addFoodSpot(spotToSave).map { Unit }
            } else {
                tasteRepository.updateFoodSpot(spot.id, spotToSave)
            }
            result.fold(
                onSuccess = {
                    if (alsoPublishToFeed && spot.visitStatus == FoodVisitStatus.BEEN.key) {
                        val feedPost = CommunityTastePost(
                            userId = currentUserId,
                            authorName = authorDisplayName.ifBlank { "Saveyo Foodie" },
                            restaurantName = spotToSave.restaurantName,
                            city = spotToSave.city,
                            cuisine = spotToSave.cuisine,
                            topDish = spotToSave.signatureDishes.firstOrNull().orEmpty(),
                            sentimentTier = spotToSave.sentimentTier,
                            rankScore = spotToSave.rankScore,
                            unfilteredNote = spotToSave.unfilteredNote,
                            estimatedCostForTwo = spotToSave.estimatedCostForTwo,
                            latitude = resolvedLat,
                            longitude = resolvedLng,
                            photoBase64 = spotToSave.photoBase64
                        )
                        tasteRepository.publishCommunityTastePost(feedPost).fold(
                            onSuccess = {
                                _snackbarMessage.value = "Ranked ${spot.restaurantName} & shared to Taste Feed!"
                            },
                            onFailure = {
                                _snackbarMessage.value = "Saved ${spot.restaurantName}, but Taste Feed share failed."
                            }
                        )
                    } else {
                        val verb = if (spot.visitStatus == FoodVisitStatus.BEEN.key) "Ranked" else "Saved to Want-to-Try:"
                        _snackbarMessage.value = "$verb ${spot.restaurantName}"
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save spot."
                }
            )
        }
    }

    fun recordHeadToHeadWin(winner: FoodSpotRank, loser: FoodSpotRank) {
        viewModelScope.launch {
            val (newWinnerScore, newLoserScore) = TasteRankEngine.applyHeadToHeadMatchup(winner, loser)
            tasteRepository.applyHeadToHeadResult(
                winnerId = winner.id,
                winnerNewScore = newWinnerScore,
                winnerComparisons = winner.comparisonsCount + 1,
                loserId = loser.id,
                loserNewScore = newLoserScore,
                loserComparisons = loser.comparisonsCount + 1
            ).fold(
                onSuccess = {
                    _snackbarMessage.value = "${winner.restaurantName} moved up your rank!"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update ranking."
                }
            )
        }
    }

    fun deleteFoodSpot(spotId: String) {
        viewModelScope.launch {
            tasteRepository.deleteFoodSpot(spotId).fold(
                onSuccess = { _snackbarMessage.value = "Spot removed from Taste Club." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun createFoodList(title: String, city: String, description: String, spotIds: List<String>) {
        viewModelScope.launch {
            val list = CuratedFoodList(
                title = title,
                city = city,
                description = description,
                spotIds = spotIds
            )
            tasteRepository.createFoodList(list).fold(
                onSuccess = { _snackbarMessage.value = "Created list \"$title\"." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not create list." }
            )
        }
    }

    fun toggleSpotInList(list: CuratedFoodList, spotId: String) {
        viewModelScope.launch {
            val updated = if (spotId in list.spotIds) {
                list.spotIds.filter { it != spotId }
            } else {
                list.spotIds + spotId
            }
            tasteRepository.updateFoodListSpots(list.id, updated).fold(
                onSuccess = { _snackbarMessage.value = "Updated \"${list.title}\"." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun deleteFoodList(listId: String) {
        viewModelScope.launch {
            tasteRepository.deleteFoodList(listId).fold(
                onSuccess = { _snackbarMessage.value = "List deleted." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun toggleClink(post: CommunityTastePost) {
        viewModelScope.launch {
            tasteRepository.toggleClinkOnPost(post).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not Clink post."
            }
        }
    }

    fun toggleFollowAuthor(targetUid: String, targetName: String) {
        val isFollowing = targetUid in uiState.value.followedUids
        viewModelScope.launch {
            tasteRepository.toggleFollowFoodie(targetUid, targetName, isFollowing).fold(
                onSuccess = {
                    _snackbarMessage.value = if (isFollowing) "Unfollowed $targetName" else "Following $targetName"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update follow state."
                }
            )
        }
    }

    fun bookmarkFeedPostToWantToTry(post: CommunityTastePost) {
        viewModelScope.launch {
            val (lat, lng) = if (post.hasValidCoordinates()) {
                post.latitude to post.longitude
            } else {
                FoodSpotGeocoder.resolveCoordinates(appContext, post.restaurantName, "", post.city)
            }
            val spot = FoodSpotRank(
                restaurantName = post.restaurantName,
                city = post.city,
                neighborhood = "",
                cuisine = post.cuisine,
                visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                sentimentTier = post.sentimentTier,
                rankScore = 0.0,
                comparisonsCount = 0,
                signatureDishes = listOfNotNull(post.topDish.takeIf { it.isNotBlank() }),
                unfilteredNote = "Discovered via ${post.authorName}: ${post.unfilteredNote}".take(400),
                estimatedCostForTwo = post.estimatedCostForTwo,
                sharedToFeed = false,
                latitude = lat,
                longitude = lng,
                photoBase64 = post.photoBase64
            )
            tasteRepository.addFoodSpot(spot).fold(
                onSuccess = { _snackbarMessage.value = "Saved ${post.restaurantName} to Want to Try!" },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Save failed." }
            )
        }
    }

    fun bookmarkLeaderboardEntry(entry: CityLeaderboardEntry) {
        viewModelScope.launch {
            val (lat, lng) = FoodSpotGeocoder.resolveCoordinates(appContext, entry.restaurantName, "", entry.city)
            val spot = FoodSpotRank(
                restaurantName = entry.restaurantName,
                city = entry.city,
                cuisine = entry.cuisine,
                visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                rankScore = 0.0,
                signatureDishes = entry.topDishes,
                unfilteredNote = "Top-ranked in ${entry.city} across ${entry.reviewsCount} unfiltered takes.",
                estimatedCostForTwo = entry.averageCostForTwo,
                latitude = lat,
                longitude = lng,
                photoBase64 = entry.samplePhotoBase64
            )
            tasteRepository.addFoodSpot(spot).fold(
                onSuccess = { _snackbarMessage.value = "Saved ${entry.restaurantName} to Want to Try!" },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Save failed." }
            )
        }
    }

    fun observeCommentsForPost(postId: String): Flow<List<TasteComment>> =
        tasteRepository.observePostComments(postId, currentUserId)
            .safeTasteStream(emptyList(), "post comments")

    fun addComment(postId: String, authorName: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            tasteRepository.addCommentToPost(postId, authorName, text).fold(
                onSuccess = { _snackbarMessage.value = "Reply posted." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not post reply." }
            )
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            tasteRepository.deleteCommentFromPost(postId, commentId).fold(
                onSuccess = { _snackbarMessage.value = "Comment deleted." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun deleteOwnCommunityPost(postId: String) {
        viewModelScope.launch {
            tasteRepository.deleteCommunityPost(postId).fold(
                onSuccess = { _snackbarMessage.value = "Removed post from Taste Feed." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun repositionFoodSpot(spotId: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            tasteRepository.updateSpotCoordinates(spotId, latitude, longitude).fold(
                onSuccess = { _snackbarMessage.value = "Updated map pin location." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not move pin." }
            )
        }
    }

    fun generateAiPalateMatches(
        safeToSpend: Double,
        currency: String,
        dietaryPreference: DietaryPreference = DietaryPreference.NOTHING_OFF_LIMITS
    ) {
        val ranked = uiState.value.beenSpots
        viewModelScope.launch {
            val quotaCheck = subscriptionRepository.checkAndConsumeQuota(AiQuotaBucket.QUERY)
            val blockedReason = (quotaCheck.getOrNull() as? QuotaCheckResult.Blocked)?.reason
            if (blockedReason != null) {
                _quotaLimitBanner.value = blockedReason
                return@launch
            }
            _palateAiState.value = AiTaskState.Loading
            aiService.generatePalateSuggestions(
                rankedSpots = ranked,
                safeToSpend = safeToSpend,
                currency = currency,
                dietaryPreference = dietaryPreference
            ).fold(
                onSuccess = { _palateAiState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _palateAiState.value = AiTaskState.Error(
                        err.localizedMessage ?: "Could not generate palate matches."
                    )
                }
            )
        }
    }

    fun parseImportedFoodSpots(
        rawInput: String,
        sourcePlatform: String,
        defaultCity: String,
        currency: String,
        bitmap: Bitmap? = null
    ) {
        viewModelScope.launch {
            val quotaCheck = subscriptionRepository.checkAndConsumeQuota(AiQuotaBucket.IMPORT)
            val blockedReason = (quotaCheck.getOrNull() as? QuotaCheckResult.Blocked)?.reason
            if (blockedReason != null) {
                _quotaLimitBanner.value = blockedReason
                return@launch
            }
            _foodImportAiState.value = AiTaskState.Loading
            aiService.parseImportedFoodSpots(
                rawInput = rawInput,
                sourcePlatform = sourcePlatform,
                defaultCity = defaultCity,
                currency = currency,
                bitmap = bitmap
            ).fold(
                onSuccess = { _foodImportAiState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _foodImportAiState.value = AiTaskState.Error(
                        err.localizedMessage ?: "Could not extract places."
                    )
                }
            )
        }
    }

    fun clearFoodImportState() {
        _foodImportAiState.value = AiTaskState.Idle
    }

    fun saveImportedDrafts(
        drafts: List<ImportedFoodSpotDraft>,
        asBeen: Boolean,
        targetListTitle: String? = null
    ) {
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            val savedIds = mutableListOf<String>()
            drafts.forEach { draft ->
                val (lat, lng) = FoodSpotGeocoder.resolveCoordinates(
                    context = appContext,
                    restaurantName = draft.restaurantName,
                    neighborhood = draft.neighborhood,
                    city = draft.city
                )
                val spot = FoodSpotRank(
                    restaurantName = draft.restaurantName,
                    city = draft.city,
                    neighborhood = draft.neighborhood,
                    cuisine = draft.cuisine,
                    visitStatus = if (asBeen) FoodVisitStatus.BEEN.key else FoodVisitStatus.WANT_TO_TRY.key,
                    sentimentTier = TasteSentimentTier.LOVED.key,
                    rankScore = if (asBeen) TasteSentimentTier.LOVED.defaultScore else 0.0,
                    signatureDishes = draft.signatureDishes,
                    unfilteredNote = draft.note,
                    estimatedCostForTwo = draft.estimatedCostForTwo,
                    latitude = lat,
                    longitude = lng
                )
                tasteRepository.addFoodSpot(spot).onSuccess { newId ->
                    if (newId.isNotBlank()) savedIds.add(newId)
                }
            }
            if (!targetListTitle.isNullOrBlank() && savedIds.isNotEmpty()) {
                tasteRepository.createFoodList(
                    CuratedFoodList(
                        title = targetListTitle,
                        city = drafts.first().city,
                        description = "Imported from ${drafts.first().sourcePlatform}",
                        spotIds = savedIds
                    )
                )
            }
            _snackbarMessage.value = "Imported ${savedIds.size} ${if (savedIds.size == 1) "place" else "places"}!"
            _foodImportAiState.value = AiTaskState.Idle
        }
    }
}
