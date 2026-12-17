package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CommunityTastePost
import com.example.data.model.CuratedFoodList
import com.example.data.model.FollowedFoodie
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.TasteComment
import com.example.data.model.TasteSentimentTier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TasteRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Taste Club.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- REALTIME OBSERVERS ---
    fun observeFoodSpots(uid: String): Flow<List<FoodSpotRank>> = flow {
        val path = "users/$uid/food_spots"
        emitAll(
            userDoc(uid).collection("food_spots").limit(200L).snapshots()
                .map { snap -> snap.toObjects(FoodSpotRank::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError(err, OperationType.LIST, path, uid)
                    throw err
                }
        )
    }

    fun observeFoodLists(uid: String): Flow<List<CuratedFoodList>> = flow {
        val path = "users/$uid/food_lists"
        emitAll(
            userDoc(uid).collection("food_lists").limit(100L).snapshots()
                .map { snap -> snap.toObjects(CuratedFoodList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError(err, OperationType.LIST, path, uid)
                    throw err
                }
        )
    }

    fun observeFollowedFoodies(uid: String): Flow<List<FollowedFoodie>> = flow {
        val path = "users/$uid/followed_foodies"
        emitAll(
            userDoc(uid).collection("followed_foodies").limit(200L).snapshots()
                .map { snap -> snap.toObjects(FollowedFoodie::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError(err, OperationType.LIST, path, uid)
                    throw err
                }
        )
    }

    fun observeCommunityTasteFeed(uid: String): Flow<List<CommunityTastePost>> = flow {
        val path = "taste_feed"
        emitAll(
            db.collection("taste_feed")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100L)
                .snapshots()
                .map { snap -> snap.toObjects(CommunityTastePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError(err, OperationType.LIST, path, uid)
                    throw err
                }
        )
    }

    // --- FOOD SPOT MUTATIONS ---
    suspend fun addFoodSpot(spot: FoodSpotRank): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_spots"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("food_spots").document()
            path = docRef.path
            docRef.set(spot.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFoodSpot(spotId: String, spot: FoodSpotRank): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_spots/$spotId"
        return try {
            val uid = requireUserId()
            require(spotId.isNotBlank()) { "Spot ID required for update" }
            val docRef = userDoc(uid).collection("food_spots").document(spotId)
            path = docRef.path
            val status = FoodVisitStatus.fromKey(spot.visitStatus)
            val tier = TasteSentimentTier.fromKey(spot.sentimentTier)
            val safeScore = if (status == FoodVisitStatus.WANT_TO_TRY) 0.0 else spot.rankScore.coerceIn(0.0, 10.0)
            docRef.update(
                mapOf(
                    "restaurantName" to spot.restaurantName.trim().ifBlank { "Unnamed Spot" }.take(100),
                    "city" to spot.city.trim().ifBlank { "Bengaluru" }.take(60),
                    "neighborhood" to spot.neighborhood.trim().take(80),
                    "cuisine" to spot.cuisine.trim().ifBlank { "Other" }.take(40),
                    "visitStatus" to status.key,
                    "sentimentTier" to tier.key,
                    "rankScore" to safeScore,
                    "comparisonsCount" to spot.comparisonsCount.coerceIn(0, 10000),
                    "signatureDishes" to spot.signatureDishes
                        .map { it.trim().take(120) }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .take(15),
                    "unfilteredNote" to spot.unfilteredNote.trim().take(400),
                    "estimatedCostForTwo" to spot.estimatedCostForTwo.coerceIn(0.0, 10000000.0),
                    "sharedToFeed" to spot.sharedToFeed,
                    "latitude" to spot.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to spot.longitude.coerceIn(-180.0, 180.0),
                    "photoBase64" to spot.photoBase64.take(175000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSpotCoordinates(spotId: String, latitude: Double, longitude: Double): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_spots/$spotId"
        return try {
            val uid = requireUserId()
            require(spotId.isNotBlank()) { "Spot ID required" }
            val docRef = userDoc(uid).collection("food_spots").document(spotId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyHeadToHeadResult(
        winnerId: String,
        winnerNewScore: Double,
        winnerComparisons: Int,
        loserId: String,
        loserNewScore: Double,
        loserComparisons: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_spots"
        return try {
            val uid = requireUserId()
            require(winnerId.isNotBlank() && loserId.isNotBlank() && winnerId != loserId)
            path = "users/$uid/food_spots/$winnerId"
            val batch = db.batch()
            val winnerRef = userDoc(uid).collection("food_spots").document(winnerId)
            val loserRef = userDoc(uid).collection("food_spots").document(loserId)
            batch.update(
                winnerRef,
                mapOf(
                    "rankScore" to winnerNewScore.coerceIn(0.0, 10.0),
                    "comparisonsCount" to winnerComparisons.coerceIn(0, 10000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                loserRef,
                mapOf(
                    "rankScore" to loserNewScore.coerceIn(0.0, 10.0),
                    "comparisonsCount" to loserComparisons.coerceIn(0, 10000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodSpot(spotId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_spots/$spotId"
        return try {
            val uid = requireUserId()
            require(spotId.isNotBlank())
            val docRef = userDoc(uid).collection("food_spots").document(spotId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CURATED FOOD LIST MUTATIONS ---
    suspend fun createFoodList(list: CuratedFoodList): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_lists"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("food_lists").document()
            path = docRef.path
            docRef.set(list.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFoodListSpots(listId: String, spotIds: List<String>): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_lists/$listId"
        return try {
            val uid = requireUserId()
            require(listId.isNotBlank())
            val docRef = userDoc(uid).collection("food_lists").document(listId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "spotIds" to spotIds.map { it.trim().take(128) }.filter { it.isNotBlank() }.distinct().take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodList(listId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/food_lists/$listId"
        return try {
            val uid = requireUserId()
            require(listId.isNotBlank())
            val docRef = userDoc(uid).collection("food_lists").document(listId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COMMUNITY SOCIAL FOOD FEED & FOLLOWING ---
    suspend fun publishCommunityTastePost(post: CommunityTastePost): Result<String> {
        var path = "taste_feed"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("taste_feed").document()
            path = docRef.path
            docRef.set(post.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleClinkOnPost(post: CommunityTastePost): Result<Unit> {
        val path = "taste_feed/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank())
            val alreadyClinked = uid in post.clinkedByUids
            val updatedUids = if (alreadyClinked) {
                post.clinkedByUids.filter { it != uid }
            } else {
                (post.clinkedByUids + uid).distinct().take(200)
            }
            val updatedCount = updatedUids.size.coerceIn(0, 100000)
            db.collection("taste_feed").document(post.id).update(
                mapOf(
                    "clinkedByUids" to updatedUids,
                    "clinkCount" to updatedCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "taste_feed/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank())
            db.collection("taste_feed").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowFoodie(targetUid: String, targetName: String, currentlyFollowing: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/followed_foodies/$targetUid"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != uid)
            val docRef = userDoc(uid).collection("followed_foodies").document(targetUid)
            path = docRef.path
            if (currentlyFollowing) {
                docRef.delete().await()
            } else {
                val follow = FollowedFoodie(
                    userId = uid,
                    targetUid = targetUid,
                    targetName = targetName.ifBlank { "Foodie" }
                )
                docRef.set(follow.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- TASTE FEED COMMENTS ---
    fun observePostComments(postId: String, uid: String): Flow<List<TasteComment>> = flow {
        val path = "taste_feed/$postId/comments"
        emitAll(
            db.collection("taste_feed")
                .document(postId)
                .collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(80L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TasteComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { err ->
                    logStreamError(err, OperationType.LIST, path, uid)
                    throw err
                }
        )
    }

    suspend fun addCommentToPost(postId: String, authorName: String, text: String): Result<String> {
        var path = "taste_feed/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleaned = text.trim()
            require(postId.isNotBlank() && cleaned.isNotBlank())
            val docRef = db.collection("taste_feed").document(postId).collection("comments").document()
            path = docRef.path
            val comment = TasteComment(
                userId = uid,
                authorName = authorName.ifBlank { "Saveyo Foodie" },
                text = cleaned
            )
            docRef.set(comment.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommentFromPost(postId: String, commentId: String): Result<Unit> {
        val path = "taste_feed/$postId/comments/$commentId"
        return try {
            requireUserId()
            require(postId.isNotBlank() && commentId.isNotBlank())
            db.collection("taste_feed")
                .document(postId)
                .collection("comments")
                .document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
