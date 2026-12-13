package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CategoryBudget
import com.example.data.model.CoreCategory
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.RecurringBill
import com.example.data.model.SavedContentItem
import com.example.data.model.SavingsGoal
import com.example.data.model.UserCardVariant
import com.example.data.model.UserCollection
import com.example.data.model.UserProfile
import com.example.ui.screens.auth.RegistrationProfileDraft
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
import org.json.JSONArray
import org.json.JSONObject

class TroveRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- BOOTSTRAP PROFILE & CORE COLLECTIONS ---
    suspend fun ensureUserInitialized(
        uid: String,
        displayName: String,
        email: String,
        registrationDraft: RegistrationProfileDraft? = null
    ): Result<Unit> {
        val profilePath = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Signed-in user mismatch" }

            val profileSnap = userDoc(uid).get().await()
            if (!profileSnap.exists()) {
                val defaultProfile = if (registrationDraft != null) {
                    val income = registrationDraft.monthlyIncome.coerceIn(0.0, 100000000.0)
                    UserProfile(
                        userId = uid,
                        displayName = registrationDraft.displayName.ifBlank { displayName.ifBlank { "Explorer" } },
                        email = email,
                        currency = registrationDraft.currency,
                        monthlyIncome = income,
                        essentialExpensesMonthly = (income * 0.35).coerceIn(0.0, 100000000.0),
                        reservedSavingsMonthly = (income * 0.20).coerceIn(0.0, 100000000.0),
                        contingencyReserve = (income * 0.10).coerceIn(0.0, 100000000.0),
                        monthlyBudgetLimit = registrationDraft.monthlyBudgetLimit.coerceIn(0.0, 100000000.0),
                        aiTone = registrationDraft.aiTone
                    )
                } else {
                    UserProfile(
                        userId = uid,
                        displayName = displayName.ifBlank { "Explorer" },
                        email = email,
                        currency = "INR"
                    )
                }
                userDoc(uid).set(defaultProfile.toCreateMap(uid)).await()
            } else if (registrationDraft != null) {
                updateUserProfile(
                    displayName = registrationDraft.displayName,
                    currency = registrationDraft.currency,
                    monthlyIncome = registrationDraft.monthlyIncome,
                    monthlyBudgetLimit = registrationDraft.monthlyBudgetLimit,
                    aiTone = registrationDraft.aiTone
                ).getOrThrow()
            }

            // Ensure the 5 core PRD collections exist atomically in a single WriteBatch
            val existingCols = userDoc(uid).collection("collections").get().await()
            val existingIds = existingCols.documents.map { it.id }.toSet()
            val coreSeeds = listOf(
                "core_travel" to CoreCategory.TRAVEL,
                "core_food_recipes" to CoreCategory.FOOD_RECIPES,
                "core_fashion_shopping" to CoreCategory.FASHION_SHOPPING,
                "core_movies" to CoreCategory.MOVIES,
                "core_street_food" to CoreCategory.STREET_FOOD,
                "core_wellness" to CoreCategory.WELLNESS
            )
            val missingSeeds = coreSeeds.filter { (docId, _) -> docId !in existingIds }
            if (missingSeeds.isNotEmpty()) {
                val batch = db.batch()
                for ((docId, category) in missingSeeds) {
                    val col = UserCollection(
                        userId = uid,
                        name = category.displayName,
                        categoryKey = category.key,
                        description = category.defaultDescription,
                        customAiInstructions = "",
                        coreCollection = true
                    )
                    batch.set(
                        userDoc(uid).collection("collections").document(docId),
                        col.toCreateMap(uid)
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVERS ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCollections(uid: String): Flow<List<UserCollection>> =
        observeSubcollection(uid, "collections", UserCollection::class.java, maxDocs = 100L)

    fun observeSavedItems(uid: String): Flow<List<SavedContentItem>> =
        observeSubcollection(uid, "saved_items", SavedContentItem::class.java, maxDocs = 200L)

    fun observeExpenses(uid: String): Flow<List<ExpenseRecord>> =
        observeSubcollection(uid, "expenses", ExpenseRecord::class.java, maxDocs = 200L)

    fun observeBudgets(uid: String): Flow<List<CategoryBudget>> =
        observeSubcollection(uid, "budgets", CategoryBudget::class.java, maxDocs = 50L)

    fun observeSavingsGoals(uid: String): Flow<List<SavingsGoal>> =
        observeSubcollection(uid, "savings_goals", SavingsGoal::class.java, maxDocs = 50L)

    fun observeCards(uid: String): Flow<List<UserCardVariant>> =
        observeSubcollection(uid, "cards", UserCardVariant::class.java, maxDocs = 50L)

    fun observeCalendarEvents(uid: String): Flow<List<LifeCalendarEvent>> =
        observeSubcollection(uid, "calendar_events", LifeCalendarEvent::class.java, maxDocs = 200L)

    fun observeRecurringBills(uid: String): Flow<List<RecurringBill>> =
        observeSubcollection(uid, "recurring_bills", RecurringBill::class.java, maxDocs = 100L)

    private fun <T> observeSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>,
        maxDocs: Long = 200L
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection).limit(maxDocs).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- USER PROFILE MUTATIONS ---
    suspend fun updateUserProfile(
        displayName: String? = null,
        currency: String? = null,
        monthlyIncome: Double? = null,
        essentialExpensesMonthly: Double? = null,
        reservedSavingsMonthly: Double? = null,
        contingencyReserve: Double? = null,
        monthlyBudgetLimit: Double? = null,
        aiTone: String? = null,
        notificationsEnabled: Boolean? = null,
        privacyRedactSensitive: Boolean? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.trim()?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(80) }
            currency?.takeIf { it in listOf("INR", "USD", "EUR", "GBP") }?.let { updates["currency"] = it }
            monthlyIncome?.let { updates["monthlyIncome"] = it.coerceIn(0.0, 100000000.0) }
            essentialExpensesMonthly?.let { updates["essentialExpensesMonthly"] = it.coerceIn(0.0, 100000000.0) }
            reservedSavingsMonthly?.let { updates["reservedSavingsMonthly"] = it.coerceIn(0.0, 100000000.0) }
            contingencyReserve?.let { updates["contingencyReserve"] = it.coerceIn(0.0, 100000000.0) }
            monthlyBudgetLimit?.let { updates["monthlyBudgetLimit"] = it.coerceIn(0.0, 100000000.0) }
            aiTone?.takeIf { it in listOf("BALANCED", "STRICT_SAVER", "EXPLORER") }?.let { updates["aiTone"] = it }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            privacyRedactSensitive?.let { updates["privacyRedactSensitive"] = it }

            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COLLECTIONS MUTATIONS ---
    suspend fun createCustomCollection(
        name: String,
        description: String,
        customAiInstructions: String
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collections"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("collections").document()
            path = docRef.path
            val model = UserCollection(
                userId = uid,
                name = name.trim().ifBlank { "My Collection" },
                categoryKey = CoreCategory.CUSTOM.key,
                description = description.trim(),
                customAiInstructions = customAiInstructions.trim(),
                coreCollection = false
            )
            docRef.set(model.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCollection(
        collectionId: String,
        name: String,
        description: String,
        customAiInstructions: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collections/$collectionId"
        return try {
            val uid = requireUserId()
            require(collectionId.isNotBlank())
            val docRef = userDoc(uid).collection("collections").document(collectionId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "name" to name.trim().ifBlank { "Collection" }.take(60),
                    "description" to description.trim().take(200),
                    "customAiInstructions" to customAiInstructions.trim().take(500),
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

    suspend fun mergeAndDeleteCollection(
        sourceCollectionId: String,
        targetCollectionId: String,
        targetCategoryKey: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collections/$sourceCollectionId"
        return try {
            val uid = requireUserId()
            require(sourceCollectionId.isNotBlank() && targetCollectionId.isNotBlank() && sourceCollectionId != targetCollectionId)
            val itemsSnap = userDoc(uid).collection("saved_items")
                .whereEqualTo("primaryCollectionId", sourceCollectionId)
                .get()
                .await()
            for (doc in itemsSnap.documents) {
                doc.reference.update(
                    mapOf(
                        "primaryCollectionId" to targetCollectionId,
                        "primaryCategory" to CoreCategory.fromKey(targetCategoryKey).key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            userDoc(uid).collection("collections").document(sourceCollectionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCollection(collectionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/collections/$collectionId"
        return try {
            val uid = requireUserId()
            require(collectionId.isNotBlank())
            val docRef = userDoc(uid).collection("collections").document(collectionId)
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

    // --- SAVED CONTENT ITEMS MUTATIONS ---
    suspend fun addSavedItem(item: SavedContentItem): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("saved_items").document()
            path = docRef.path
            docRef.set(item.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSavedItem(itemId: String, updated: SavedContentItem): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("saved_items").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to updated.title.trim().ifBlank { "Saved Inspiration" }.take(140),
                    "summary" to updated.summary.trim().take(1500),
                    "sourceUrl" to updated.sourceUrl.trim().take(500),
                    "rawInputText" to updated.rawInputText.trim().take(3000),
                    "analysisStatus" to updated.analysisStatus.takeIf { it in listOf("ANALYZED", "LIMITED_ACCESS", "FAILED", "DRAFT") }.orEmpty().ifBlank { "ANALYZED" },
                    "accessLimitationNote" to updated.accessLimitationNote.trim().take(400),
                    "primaryCollectionId" to updated.primaryCollectionId.trim().ifBlank { "core_travel" }.take(128),
                    "primaryCategory" to CoreCategory.fromKey(updated.primaryCategory).key,
                    "secondaryCategories" to updated.secondaryCategories.take(6),
                    "tags" to updated.tags.map { it.trim().lowercase().take(40) }.filter { it.isNotBlank() }.distinct().take(12),
                    "entities" to updated.entities.take(15).map { it.toMap() },
                    "estimatedCost" to updated.estimatedCost.coerceIn(0.0, 100000000.0),
                    "costIsEstimate" to updated.costIsEstimate,
                    "locationName" to updated.locationName.trim().take(160),
                    "merchantName" to updated.merchantName.trim().take(120),
                    "ottOrChannel" to updated.ottOrChannel.trim().take(120),
                    "actionableSteps" to updated.actionableSteps.take(10),
                    "alternatives" to updated.alternatives.take(6),
                    "ingredients" to updated.ingredients.take(30),
                    "preparationSteps" to updated.preparationSteps.take(25),
                    "missingInfoNotes" to updated.missingInfoNotes.take(10),
                    "costBreakdown" to updated.costBreakdown,
                    "archived" to updated.archived,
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

    suspend fun moveSavedItem(
        itemId: String,
        targetCollectionId: String,
        targetCategoryKey: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("saved_items").document(itemId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "primaryCollectionId" to targetCollectionId,
                    "primaryCategory" to CoreCategory.fromKey(targetCategoryKey).key,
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

    suspend fun deleteSavedItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val docRef = userDoc(uid).collection("saved_items").document(itemId)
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

    // --- EXPENSES (PLANNED & ACTUAL) ---
    suspend fun addExpense(expense: ExpenseRecord): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("expenses").document()
            path = docRef.path
            docRef.set(expense.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmPlannedExpenseAsActual(expenseId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank())
            val docRef = userDoc(uid).collection("expenses").document(expenseId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "planned" to false,
                    "expenseDateMillis" to System.currentTimeMillis(),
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

    suspend fun updateExpense(expense: ExpenseRecord): Result<Unit> {
        val expenseId = expense.id
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank())
            val safeOriginal = expense.originalAmount.coerceIn(0.0, 100000000.0)
            val safeDiscount = expense.discountAmount.coerceIn(0.0, safeOriginal)
            val safeFinal = (safeOriginal - safeDiscount).coerceAtLeast(0.0)
            val docRef = userDoc(uid).collection("expenses").document(expenseId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to expense.title.trim().ifBlank { "Expense" }.take(120),
                    "category" to ExpenseCategory.fromKey(expense.category).key,
                    "originalAmount" to safeOriginal,
                    "discountAmount" to safeDiscount,
                    "finalAmount" to safeFinal,
                    "appliedCardLabel" to expense.appliedCardLabel.trim().take(100),
                    "planned" to expense.planned,
                    "merchantName" to expense.merchantName.trim().take(120),
                    "note" to expense.note.trim().take(300),
                    "expenseDateMillis" to expense.expenseDateMillis.coerceAtLeast(0L),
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

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank())
            val docRef = userDoc(uid).collection("expenses").document(expenseId)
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

    // --- RECURRING BILLS & SUBSCRIPTIONS ---
    suspend fun addRecurringBill(bill: RecurringBill): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recurring_bills"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("recurring_bills").document()
            path = docRef.path
            docRef.set(bill.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRecurringBill(
        billId: String,
        active: Boolean? = null,
        lastLoggedMonthKey: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recurring_bills/$billId"
        return try {
            val uid = requireUserId()
            require(billId.isNotBlank())
            val docRef = userDoc(uid).collection("recurring_bills").document(billId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            active?.let { updates["active"] = it }
            lastLoggedMonthKey?.let { updates["lastLoggedMonthKey"] = it.trim().take(10) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringBill(billId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recurring_bills/$billId"
        return try {
            val uid = requireUserId()
            require(billId.isNotBlank())
            val docRef = userDoc(uid).collection("recurring_bills").document(billId)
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

    // --- CATEGORY BUDGETS ---
    suspend fun upsertCategoryBudget(
        category: ExpenseCategory,
        allocatedAmount: Double,
        aiRecommendedAmount: Double
    ): Result<Unit> {
        val docId = "budget_${category.key.lowercase()}"
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/$docId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("budgets").document(docId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "allocatedAmount" to allocatedAmount.coerceIn(0.0, 100000000.0),
                        "aiRecommendedAmount" to aiRecommendedAmount.coerceIn(0.0, 100000000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val model = CategoryBudget(
                    userId = uid,
                    category = category.key,
                    allocatedAmount = allocatedAmount,
                    aiRecommendedAmount = aiRecommendedAmount
                )
                docRef.set(model.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SAVINGS GOALS ---
    suspend fun addSavingsGoal(goal: SavingsGoal): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savings_goals"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("savings_goals").document()
            path = docRef.path
            docRef.set(goal.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSavingsGoalProgress(goalId: String, newSavedAmount: Double): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savings_goals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank())
            val docRef = userDoc(uid).collection("savings_goals").document(goalId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "savedAmount" to newSavedAmount.coerceIn(0.0, 100000000.0),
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

    suspend fun deleteSavingsGoal(goalId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savings_goals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank())
            val docRef = userDoc(uid).collection("savings_goals").document(goalId)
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

    // --- SAVED BANK CARD VARIANTS (NO CARD NUMBER / CVV / PIN / OTP) ---
    suspend fun addCardVariant(card: UserCardVariant): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("cards").document()
            path = docRef.path
            docRef.set(card.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCardVariant(cardId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cards/$cardId"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank())
            val docRef = userDoc(uid).collection("cards").document(cardId)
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

    // --- PERSONAL LIFE CALENDAR ---
    suspend fun addCalendarEvent(event: LifeCalendarEvent): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calendar_events"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("calendar_events").document()
            path = docRef.path
            docRef.set(event.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCalendarEventCompleted(eventId: String, completed: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calendar_events/$eventId"
        return try {
            val uid = requireUserId()
            require(eventId.isNotBlank())
            val docRef = userDoc(uid).collection("calendar_events").document(eventId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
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

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calendar_events/$eventId"
        return try {
            val uid = requireUserId()
            require(eventId.isNotBlank())
            val docRef = userDoc(uid).collection("calendar_events").document(eventId)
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

    // --- DATA EXPORT & ACCOUNT DELETION (PRD 2.5, 13, 16) ---
    fun buildUserDataExportJson(
        profile: UserProfile?,
        collections: List<UserCollection>,
        items: List<SavedContentItem>,
        expenses: List<ExpenseRecord>,
        goals: List<SavingsGoal>,
        cards: List<UserCardVariant>,
        events: List<LifeCalendarEvent>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName.orEmpty())
            put("currency", profile?.currency ?: "INR")
            put("monthlyIncome", profile?.monthlyIncome ?: 0.0)
            put("monthlyBudgetLimit", profile?.monthlyBudgetLimit ?: 0.0)
        })
        root.put("collectionsCount", collections.size)
        root.put("savedItems", JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("title", item.title)
                    put("category", item.primaryCategory)
                    put("sourceUrl", item.sourceUrl)
                    put("estimatedCost", item.estimatedCost)
                    put("summary", item.summary)
                })
            }
        })
        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(JSONObject().apply {
                    put("title", e.title)
                    put("category", e.category)
                    put("planned", e.planned)
                    put("finalAmount", e.finalAmount)
                    put("discountAmount", e.discountAmount)
                })
            }
        })
        root.put("savingsGoalsCount", goals.size)
        root.put("savedCardVariants", JSONArray().apply {
            cards.forEach { put(it.displayLabel()) }
        })
        root.put("calendarEventsCount", events.size)
        return root.toString(2)
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val subcollections = listOf(
                "collections",
                "saved_items",
                "expenses",
                "budgets",
                "savings_goals",
                "cards",
                "calendar_events",
                "food_spots",
                "food_lists",
                "followed_foodies",
                "subscription",
                "recurring_bills"
            )
            for (sub in subcollections) {
                val snap = userDoc(uid).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
