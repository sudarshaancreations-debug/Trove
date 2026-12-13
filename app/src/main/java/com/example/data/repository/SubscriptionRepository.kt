package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AiQuotaBucket
import com.example.data.model.QuotaCheckResult
import com.example.data.model.SubscriptionPolicy
import com.example.data.model.SubscriptionQuota
import com.example.data.model.TrovePlanTier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val SUBSCRIPTION_DOC_ID = "current"

class SubscriptionRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing subscription data.")

    private fun quotaDoc(uid: String) =
        db.collection("users").document(uid).collection("subscription").document(SUBSCRIPTION_DOC_ID)

    fun observeSubscriptionQuota(uid: String): Flow<SubscriptionQuota> = flow {
        val path = "users/$uid/subscription/$SUBSCRIPTION_DOC_ID"
        emitAll(
            quotaDoc(uid).snapshots()
                .map { snap ->
                    val parsed = if (snap.exists()) {
                        snap.toObject(SubscriptionQuota::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                    (parsed ?: SubscriptionQuota(userId = uid)).normalizedForNow()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureQuotaInitialized(uid: String): Result<Unit> {
        val path = "users/$uid/subscription/$SUBSCRIPTION_DOC_ID"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid)
            val snap = quotaDoc(uid).get().await()
            if (!snap.exists()) {
                quotaDoc(uid).set(SubscriptionQuota(userId = uid).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkAndConsumeQuota(bucket: AiQuotaBucket): Result<QuotaCheckResult> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscription/$SUBSCRIPTION_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = quotaDoc(uid)
            path = docRef.path

            val snap = docRef.get().await()
            val existing = if (snap.exists()) {
                snap.toObject(SubscriptionQuota::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: SubscriptionQuota(userId = uid)
            } else {
                SubscriptionQuota(userId = uid)
            }
            val normalized = existing.normalizedForNow()
            val verdict = SubscriptionPolicy.checkQuota(normalized, bucket)
            if (verdict is QuotaCheckResult.Blocked) {
                return Result.success(verdict)
            }

            val nextImports = normalized.aiImportsUsedThisMonth + if (bucket == AiQuotaBucket.IMPORT) 1 else 0
            val nextQueries = normalized.aiQueriesUsedThisMonth + if (bucket == AiQuotaBucket.QUERY) 1 else 0
            val nextDaily = normalized.aiCallsUsedToday + 1

            if (!snap.exists()) {
                val initial = normalized.copy(
                    userId = uid,
                    aiImportsUsedThisMonth = nextImports,
                    aiQueriesUsedThisMonth = nextQueries,
                    aiCallsUsedToday = nextDaily
                )
                docRef.set(initial.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "billingPeriodKey" to normalized.billingPeriodKey,
                        "dailyDateKey" to normalized.dailyDateKey,
                        "aiImportsUsedThisMonth" to nextImports.coerceIn(0, 10000),
                        "aiQueriesUsedThisMonth" to nextQueries.coerceIn(0, 10000),
                        "aiCallsUsedToday" to nextDaily.coerceIn(0, 1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(QuotaCheckResult.Allowed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlanTier(tier: TrovePlanTier): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subscription/$SUBSCRIPTION_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = quotaDoc(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val created = SubscriptionQuota(userId = uid, planTier = tier.key)
                docRef.set(created.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "planTier" to tier.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
