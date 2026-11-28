package com.example.data

import android.content.Context
import com.example.R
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

private const val MAX_AMOUNT = 1_000_000_000.0

class KarobarRepository(
    private val db: FirebaseFirestore,
    private val preferences: KarobarPreferences,
    private val auth: FirebaseAuth = Firebase.auth,
) : KarobarDataSource {
    // CRITICAL: Always initialize Firestore with R.string.firestore_database_id
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
        preferences = KarobarPreferences(context.applicationContext),
    )

    override val preferencesFlow: Flow<UserPreferencesState> = preferences.preferencesFlow

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    override fun observeUser(userId: String): Flow<UserAccountEntity?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users")
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserAccountEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    override fun observeTransactions(userId: String): Flow<List<TransactionEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("transactions")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransactionEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeGoals(userId: String): Flow<List<SavingsGoalEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/goals"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("goals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsGoalEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeReminders(userId: String): Flow<List<ReminderEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("reminders")
                .orderBy("triggerAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ReminderEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeUdharo(userId: String): Flow<List<UdharoEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/udharo"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("udharo")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UdharoEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeRecurringItems(userId: String): Flow<List<RecurringItemEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/recurring"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("recurring")
                .orderBy("dayOfMonth", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecurringItemEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeCategoryBudgets(userId: String): Flow<List<CategoryBudgetEntity>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/categoryBudgets"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("categoryBudgets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CategoryBudgetEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    /**
     * Ensures the signed-in Google user has a Firestore profile document.
     * On very first sign-in, seeds the starter Rs. 1,00,000 Nepali ledger and 3 Bachat goals atomically.
     */
    override suspend fun ensureUserProfileAndSeedIfNew(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?,
    ): Result<Unit> {
        val userDocPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user bootstrap." }

            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            val cleanEmail = email?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanPhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            if (existing.exists()) {
                val existingPhoto = existing.getString("photoUrl")
                val existingEmail = existing.getString("email")
                val syncUpdates = mutableMapOf<String, Any>()
                if (cleanPhoto != null && existingPhoto != cleanPhoto) {
                    syncUpdates["photoUrl"] = cleanPhoto
                }
                if (cleanEmail != null && existingEmail.isNullOrBlank()) {
                    syncUpdates["email"] = cleanEmail
                }
                if (syncUpdates.isNotEmpty()) {
                    syncUpdates["updatedAt"] = FieldValue.serverTimestamp()
                    userRef.update(syncUpdates).await()
                }
                return Result.success(Unit)
            }

            val cleanName = displayName?.trim()?.take(80).takeUnless { it.isNullOrBlank() }
                ?: email?.substringBefore("@")?.trim()?.take(80).takeUnless { it.isNullOrBlank() }
                ?: "Karobar User"

            val batch = db.batch()

            val profilePayload = mapOf(
                "userId" to uid,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "photoUrl" to cleanPhoto,
                "monthlyBudget" to 45000.0,
                "seededStarterData" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            batch.set(userRef, profilePayload)

            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val day = 86_400_000L

            // Starter Nepali transactions summing cleanly to Rs. 1,00,000 net balance
            val starterTransactions = listOf(
                StarterTx("Himalayan Java & Chiya", 2850.0, TransactionType.EXPENSE, TransactionCategory.FOOD, "Coffee & momo with friends in Patan", now - 3 * hour),
                StarterTx("Pathao & InDrive Rides", 3450.0, TransactionType.EXPENSE, TransactionCategory.TRANSPORT, "Weekly Kathmandu commute", now - 1 * day),
                StarterTx("UI Design Freelance", 18500.0, TransactionType.INCOME, TransactionCategory.FREELANCE, "Mobile app screens milestone", now - 2 * day),
                StarterTx("Bhatbhateni Groceries", 9200.0, TransactionType.EXPENSE, TransactionCategory.GROCERIES, "Monthly kitchen supplies & vegetables", now - 3 * day),
                StarterTx("NEA & WorldLink Fiber", 4000.0, TransactionType.EXPENSE, TransactionCategory.RENT, "Electricity & internet bill", now - 5 * day),
                StarterTx("Emergency Fund Deposit", 6000.0, TransactionType.EXPENSE, TransactionCategory.SAVINGS_TRANSFER, "Monthly Bachat auto-save", now - 6 * day),
                StarterTx("Room Rent (Lalitpur)", 18000.0, TransactionType.EXPENSE, TransactionCategory.RENT, "Monthly flat rent", now - 8 * day),
                StarterTx("Monthly Salary", 125000.0, TransactionType.INCOME, TransactionCategory.SALARY, "Nabil Bank payroll deposit", now - 10 * day),
            )

            val txCollection = userRef.collection("transactions")
            starterTransactions.forEach { tx ->
                val txRef = txCollection.document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to tx.title,
                        "amount" to tx.amount,
                        "type" to tx.type.name,
                        "category" to tx.category.name,
                        "note" to tx.note,
                        "timestamp" to tx.timestamp,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val starterGoals = listOf(
                StarterGoal("Emergency Fund", 200000.0, 135000.0, "shield", "6 months reserve"),
                StarterGoal("Annapurna Base Camp Trek", 45000.0, 28500.0, "mountain", "Autumn Season"),
                StarterGoal("Dashain & Tihar Fund", 60000.0, 19000.0, "temple", "Festival Season"),
            )

            val goalsCollection = userRef.collection("goals")
            starterGoals.forEach { goal ->
                val goalRef = goalsCollection.document()
                batch.set(
                    goalRef,
                    mapOf(
                        "userId" to uid,
                        "title" to goal.title,
                        "targetAmount" to goal.targetAmount,
                        "savedAmount" to goal.savedAmount,
                        "iconName" to goal.iconName,
                        "deadlineLabel" to goal.deadlineLabel,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    override suspend fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    override suspend fun setBalanceHidden(hidden: Boolean) = preferences.setBalanceHidden(hidden)

    override suspend fun setUseNepaliNumbering(enabled: Boolean) = preferences.setUseNepaliNumbering(enabled)

    override suspend fun setNepaliMode(enabled: Boolean) = preferences.setNepaliMode(enabled)

    override suspend fun setUseBsCalendar(enabled: Boolean) = preferences.setUseBsCalendar(enabled)

    override suspend fun setBiometricConfig(
        enabled: Boolean,
        accountType: String?,
        accountId: String?,
        accountName: String?,
        accountEmail: String?,
    ) = preferences.setBiometricConfig(
        enabled = enabled,
        accountType = accountType,
        accountId = accountId,
        accountName = accountName,
        accountEmail = accountEmail,
    )

    override suspend fun setBiometricPromptDismissed(dismissed: Boolean) =
        preferences.setBiometricPromptDismissed(dismissed)

    override suspend fun updateProfile(userId: String, fullName: String, monthlyBudget: Double): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            val cleanName = fullName.trim().take(80)
            if (cleanName.length < 2) {
                return Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
            }
            val safeBudget = monthlyBudget.coerceIn(1000.0, MAX_AMOUNT)
            db.collection("users")
                .document(uid)
                .update(
                    mapOf(
                        "fullName" to cleanName,
                        "monthlyBudget" to safeBudget,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveTransaction(
        userId: String,
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        note: String,
        timestamp: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user transaction write." }

            val cleanTitle = title.trim().take(120)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a title."))
            }
            if (amount <= 0.0 || amount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Amount must be between Rs. 1 and Rs. 1,00,00,00,000."))
            }
            val cleanNote = note.trim().take(500)
            val collection = db.collection("users").document(uid).collection("transactions")

            if (!existingId.isNullOrBlank()) {
                val docRef = collection.document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "amount" to amount,
                        "type" to type.name,
                        "category" to category.name,
                        "note" to cleanNote,
                        "timestamp" to timestamp.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val docRef = collection.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "amount" to amount,
                        "type" to type.name,
                        "category" to category.name,
                        "note" to cleanNote,
                        "timestamp" to timestamp.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(transactionId.isNotBlank()) { "Transaction ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("transactions")
                .document(transactionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addGoal(
        userId: String,
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconName: String,
        deadlineLabel: String,
    ): Result<Unit> {
        var docPath = "users/$userId/goals"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user goal creation." }
            val cleanTitle = title.trim().take(100)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a goal title."))
            }
            if (targetAmount <= 0.0 || targetAmount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Target amount must be greater than Rs. 0."))
            }
            val safeInitial = initialSaved.coerceIn(0.0, MAX_AMOUNT)
            val safeIcon = iconName.trim().take(30).ifBlank { "mountain" }
            val safeDeadline = deadlineLabel.trim().take(60).ifBlank { "Flexible" }

            val docRef = db.collection("users").document(uid).collection("goals").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "targetAmount" to targetAmount,
                    "savedAmount" to safeInitial,
                    "iconName" to safeIcon,
                    "deadlineLabel" to safeDeadline,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateGoal(
        userId: String,
        goalId: String,
        title: String,
        targetAmount: Double,
        savedAmount: Double,
        iconName: String,
        deadlineLabel: String,
    ): Result<Unit> {
        val docPath = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user goal update." }
            require(goalId.isNotBlank()) { "Goal ID must not be blank" }
            val cleanTitle = title.trim().take(100)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a goal title."))
            }
            if (targetAmount <= 0.0 || targetAmount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Target amount must be greater than Rs. 0."))
            }
            val safeSaved = savedAmount.coerceIn(0.0, MAX_AMOUNT)
            val safeIcon = iconName.trim().take(30).ifBlank { "mountain" }
            val safeDeadline = deadlineLabel.trim().take(60).ifBlank { "Flexible" }

            db.collection("users")
                .document(uid)
                .collection("goals")
                .document(goalId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "targetAmount" to targetAmount,
                        "savedAmount" to safeSaved,
                        "iconName" to safeIcon,
                        "deadlineLabel" to safeDeadline,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun depositToGoal(
        userId: String,
        goalId: String,
        depositAmount: Double,
        recordAsExpense: Boolean,
    ): Result<Unit> {
        val goalPath = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user goal deposit." }
            require(goalId.isNotBlank()) { "Goal ID must not be blank" }
            if (depositAmount <= 0.0 || depositAmount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Deposit must be greater than Rs. 0."))
            }

            val userRef = db.collection("users").document(uid)
            val goalRef = userRef.collection("goals").document(goalId)
            val goalSnap = goalRef.get().await()
            val goal = goalSnap.toObject(
                SavingsGoalEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return Result.failure(IllegalArgumentException("Savings goal not found."))

            val updatedSaved = (goal.savedAmount + depositAmount).coerceAtMost(MAX_AMOUNT)
            val batch = db.batch()
            batch.update(
                goalRef,
                mapOf(
                    "savedAmount" to updatedSaved,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (recordAsExpense) {
                val txRef = userRef.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "${goal.title} Deposit".take(120),
                        "amount" to depositAmount,
                        "type" to TransactionType.EXPENSE.name,
                        "category" to TransactionCategory.SAVINGS_TRANSFER.name,
                        "note" to "Saved toward ${goal.title}".take(500),
                        "timestamp" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, goalPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> {
        val docPath = "users/$userId/goals/$goalId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user goal deletion." }
            require(goalId.isNotBlank()) { "Goal ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("goals")
                .document(goalId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addReminder(
        userId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
    ): Result<ReminderEntity> {
        var docPath = "users/$userId/reminders"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user reminder creation." }
            val cleanTitle = title.trim().take(100)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a reminder title."))
            }
            val cleanNote = note.trim().take(300)
            val safeAmount = amount.coerceIn(0.0, MAX_AMOUNT)
            val safeTrigger = triggerAtMillis.coerceAtLeast(0L)

            val docRef = db.collection("users").document(uid).collection("reminders").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "note" to cleanNote,
                    "amount" to safeAmount,
                    "triggerAtMillis" to safeTrigger,
                    "repeatInterval" to repeat.name,
                    "category" to category.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            Result.success(
                ReminderEntity(
                    id = docRef.id,
                    userId = uid,
                    title = cleanTitle,
                    note = cleanNote,
                    amount = safeAmount,
                    triggerAtMillis = safeTrigger,
                    repeatInterval = repeat.name,
                    category = category.name,
                    active = true,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateReminder(
        userId: String,
        reminderId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        active: Boolean,
    ): Result<ReminderEntity> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user reminder update." }
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            val cleanTitle = title.trim().take(100)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a reminder title."))
            }
            val cleanNote = note.trim().take(300)
            val safeAmount = amount.coerceIn(0.0, MAX_AMOUNT)
            val safeTrigger = triggerAtMillis.coerceAtLeast(0L)

            db.collection("users")
                .document(uid)
                .collection("reminders")
                .document(reminderId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "amount" to safeAmount,
                        "triggerAtMillis" to safeTrigger,
                        "repeatInterval" to repeat.name,
                        "category" to category.name,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()

            Result.success(
                ReminderEntity(
                    id = reminderId,
                    userId = uid,
                    title = cleanTitle,
                    note = cleanNote,
                    amount = safeAmount,
                    triggerAtMillis = safeTrigger,
                    repeatInterval = repeat.name,
                    category = category.name,
                    active = active,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleReminder(
        userId: String,
        reminderId: String,
        active: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user reminder update." }
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("reminders")
                .document(reminderId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val docPath = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user reminder deletion." }
            require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("reminders")
                .document(reminderId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addUdharo(
        userId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/udharo"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user Udharo creation." }
            val cleanPerson = personName.trim().take(80)
            if (cleanPerson.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a person's name."))
            }
            if (amount <= 0.0 || amount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
            }
            val cleanNote = note.trim().take(300)
            val docRef = db.collection("users").document(uid).collection("udharo").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "personName" to cleanPerson,
                    "amount" to amount,
                    "direction" to direction.name,
                    "note" to cleanNote,
                    "timestamp" to timestamp.coerceAtLeast(0L),
                    "settled" to false,
                    "paidAmount" to 0.0,
                    "loggedToLedger" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateUdharo(
        userId: String,
        udharoId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
        paidAmount: Double,
        settled: Boolean,
        loggedToLedger: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/udharo/$udharoId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user Udharo update." }
            require(udharoId.isNotBlank()) { "Udharo ID must not be blank" }
            val cleanPerson = personName.trim().take(80)
            if (cleanPerson.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a person's name."))
            }
            if (amount <= 0.0 || amount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
            }
            val safePaid = if (settled) amount else paidAmount.coerceIn(0.0, amount)
            val effectiveSettled = settled || (safePaid >= amount - 0.005)
            db.collection("users")
                .document(uid)
                .collection("udharo")
                .document(udharoId)
                .update(
                    mapOf(
                        "personName" to cleanPerson,
                        "amount" to amount,
                        "direction" to direction.name,
                        "note" to note.trim().take(300),
                        "timestamp" to timestamp.coerceAtLeast(0L),
                        "paidAmount" to if (effectiveSettled) amount else safePaid,
                        "settled" to effectiveSettled,
                        "loggedToLedger" to loggedToLedger,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordUdharoPartialPayment(
        userId: String,
        udharo: UdharoEntity,
        paymentAmount: Double,
        recordInLedger: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/udharo/${udharo.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user Udharo update." }
            require(udharo.id.isNotBlank()) { "Udharo ID must not be blank" }
            val remaining = udharo.remainingAmount
            if (paymentAmount <= 0.0 || paymentAmount > remaining + 0.01) {
                return Result.failure(IllegalArgumentException("Payment must be between Rs. 1 and remaining balance."))
            }
            val applied = paymentAmount.coerceAtMost(remaining)
            val newPaid = (udharo.effectivePaidAmount + applied).coerceAtMost(udharo.amount)
            val nowSettled = newPaid >= udharo.amount - 0.005

            val userRef = db.collection("users").document(uid)
            val udharoRef = userRef.collection("udharo").document(udharo.id)
            val batch = db.batch()
            batch.update(
                udharoRef,
                mapOf(
                    "paidAmount" to if (nowSettled) udharo.amount else newPaid,
                    "settled" to nowSettled,
                    "loggedToLedger" to (udharo.loggedToLedger || recordInLedger),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (recordInLedger && applied > 0.0 && applied <= MAX_AMOUNT) {
                val isReceivingBack = udharo.udharoDirection == UdharoDirection.LENT
                val txRef = userRef.collection("transactions").document()
                val txTitle = if (isReceivingBack) {
                    "Udharo Part Received (${udharo.personName})"
                } else {
                    "Udharo Part Repaid (${udharo.personName})"
                }.take(120)
                val txNote = udharo.note.ifBlank {
                    if (isReceivingBack) "Partial repayment from ${udharo.personName}"
                    else "Partial repayment to ${udharo.personName}"
                }.take(500)
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to txTitle,
                        "amount" to applied,
                        "type" to if (isReceivingBack) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                        "category" to if (isReceivingBack) TransactionCategory.GIFT.name else TransactionCategory.OTHER_EXPENSE.name,
                        "note" to txNote,
                        "timestamp" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun settleUdharo(
        userId: String,
        udharo: UdharoEntity,
        settled: Boolean,
        recordInLedger: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/udharo/${udharo.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user Udharo update." }
            require(udharo.id.isNotBlank()) { "Udharo ID must not be blank" }

            val amountToLog = udharo.remainingAmount.takeIf { it > 0.0 } ?: udharo.amount
            val nextPaidAmount = if (settled) udharo.amount else 0.0
            val nextLoggedFlag = if (settled) (udharo.loggedToLedger || recordInLedger) else udharo.loggedToLedger

            val userRef = db.collection("users").document(uid)
            val udharoRef = userRef.collection("udharo").document(udharo.id)
            val batch = db.batch()
            batch.update(
                udharoRef,
                mapOf(
                    "settled" to settled,
                    "paidAmount" to nextPaidAmount,
                    "loggedToLedger" to nextLoggedFlag,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (settled && recordInLedger && amountToLog > 0.0 && amountToLog <= MAX_AMOUNT) {
                val isReceivingBack = udharo.udharoDirection == UdharoDirection.LENT
                val txRef = userRef.collection("transactions").document()
                val txTitle = if (isReceivingBack) {
                    "Udharo Received (${udharo.personName})"
                } else {
                    "Udharo Repaid (${udharo.personName})"
                }.take(120)
                val txNote = udharo.note.ifBlank {
                    if (isReceivingBack) "Settled lent money from ${udharo.personName}"
                    else "Settled borrowed money to ${udharo.personName}"
                }.take(500)
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to txTitle,
                        "amount" to amountToLog,
                        "type" to if (isReceivingBack) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                        "category" to if (isReceivingBack) TransactionCategory.GIFT.name else TransactionCategory.OTHER_EXPENSE.name,
                        "note" to txNote,
                        "timestamp" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteUdharo(userId: String, udharoId: String): Result<Unit> {
        val docPath = "users/$userId/udharo/$udharoId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user Udharo deletion." }
            require(udharoId.isNotBlank()) { "Udharo ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("udharo")
                .document(udharoId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addSplitBillToUdharo(
        userId: String,
        billTitle: String,
        totalBillAmount: Double,
        category: TransactionCategory,
        shares: List<SplitBillShare>,
        logExpenseInLedger: Boolean,
        timestamp: Long,
    ): Result<Unit> {
        val path = "users/$userId/udharo"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user split bill write." }
            val cleanTitle = billTitle.trim().take(120)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a bill title."))
            }
            if (totalBillAmount <= 0.0 || totalBillAmount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Total bill must be greater than Rs. 0."))
            }
            val validShares = shares.mapNotNull { share ->
                val name = share.personName.trim().take(80)
                if (name.isNotEmpty() && share.shareAmount > 0.0 && share.shareAmount <= MAX_AMOUNT) {
                    SplitBillShare(name, share.shareAmount)
                } else null
            }
            if (validShares.isEmpty()) {
                return Result.failure(IllegalArgumentException("Add at least one friend with a valid share."))
            }

            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            val safeTime = timestamp.coerceAtLeast(0L)

            if (logExpenseInLedger) {
                val txRef = userRef.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "amount" to totalBillAmount,
                        "type" to TransactionType.EXPENSE.name,
                        "category" to category.name,
                        "note" to "Split bill with ${validShares.joinToString(", ") { it.personName }}".take(500),
                        "timestamp" to safeTime,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val udharoCol = userRef.collection("udharo")
            validShares.forEach { share ->
                val uRef = udharoCol.document()
                batch.set(
                    uRef,
                    mapOf(
                        "userId" to uid,
                        "personName" to share.personName,
                        "amount" to share.shareAmount,
                        "direction" to UdharoDirection.LENT.name,
                        "note" to "Split bill: $cleanTitle".take(300),
                        "timestamp" to safeTime,
                        "settled" to false,
                        "paidAmount" to 0.0,
                        "loggedToLedger" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveRecurringItem(
        userId: String,
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        dayOfMonth: Int,
        note: String,
        active: Boolean,
        lastLoggedMonthKey: String,
    ): Result<Unit> {
        var docPath = "users/$userId/recurring"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user recurring write." }
            val cleanTitle = title.trim().take(120)
            if (cleanTitle.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please enter a recurring item title."))
            }
            if (amount <= 0.0 || amount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
            }
            val safeDay = dayOfMonth.coerceIn(1, 31)
            val cleanNote = note.trim().take(300)
            val cleanMonthKey = lastLoggedMonthKey.trim().take(24)
            val col = db.collection("users").document(uid).collection("recurring")

            if (!existingId.isNullOrBlank()) {
                val docRef = col.document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "amount" to amount,
                        "type" to type.name,
                        "category" to category.name,
                        "dayOfMonth" to safeDay,
                        "note" to cleanNote,
                        "active" to active,
                        "lastLoggedMonthKey" to cleanMonthKey,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "amount" to amount,
                        "type" to type.name,
                        "category" to category.name,
                        "dayOfMonth" to safeDay,
                        "note" to cleanNote,
                        "active" to active,
                        "lastLoggedMonthKey" to cleanMonthKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleRecurringItem(
        userId: String,
        recurringId: String,
        active: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/recurring/$recurringId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user recurring update." }
            require(recurringId.isNotBlank()) { "Recurring ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("recurring")
                .document(recurringId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteRecurringItem(userId: String, recurringId: String): Result<Unit> {
        val docPath = "users/$userId/recurring/$recurringId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user recurring delete." }
            require(recurringId.isNotBlank()) { "Recurring ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("recurring")
                .document(recurringId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun logRecurringItemForMonth(
        userId: String,
        item: RecurringItemEntity,
        monthKey: String,
        timestamp: Long,
    ): Result<Unit> {
        val docPath = "users/$userId/recurring/${item.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user recurring log." }
            require(item.id.isNotBlank()) { "Recurring ID must not be blank" }
            if (item.amount <= 0.0 || item.amount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
            }

            val userRef = db.collection("users").document(uid)
            val recRef = userRef.collection("recurring").document(item.id)
            val txRef = userRef.collection("transactions").document()
            val batch = db.batch()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "title" to item.title.trim().take(120),
                    "amount" to item.amount,
                    "type" to item.transactionType.name,
                    "category" to item.transactionCategory.name,
                    "note" to item.note.ifBlank { "Recurring monthly entry" }.take(500),
                    "timestamp" to timestamp.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                recRef,
                mapOf(
                    "lastLoggedMonthKey" to monthKey.trim().take(24),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveCategoryBudget(
        userId: String,
        category: TransactionCategory,
        limitAmount: Double,
    ): Result<Unit> {
        val docId = category.name
        val docPath = "users/$userId/categoryBudgets/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user category budget write." }
            if (limitAmount <= 0.0 || limitAmount > MAX_AMOUNT) {
                return Result.failure(IllegalArgumentException("Budget limit must be greater than Rs. 0."))
            }
            val docRef = db.collection("users")
                .document(uid)
                .collection("categoryBudgets")
                .document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "category" to category.name,
                        "limitAmount" to limitAmount,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.name,
                        "limitAmount" to limitAmount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCategoryBudget(userId: String, budgetId: String): Result<Unit> {
        val docPath = "users/$userId/categoryBudgets/$budgetId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user category budget delete." }
            require(budgetId.isNotBlank()) { "Budget ID must not be blank" }
            db.collection("users")
                .document(uid)
                .collection("categoryBudgets")
                .document(budgetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAccountData(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user account deletion." }

            val userRef = db.collection("users").document(uid)
            val subcollections = listOf(
                "transactions",
                "goals",
                "reminders",
                "udharo",
                "recurring",
                "categoryBudgets",
            )

            val docRefsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            for (subcollection in subcollections) {
                val snap = userRef.collection(subcollection).get().await()
                snap.documents.forEach { doc ->
                    docRefsToDelete.add(doc.reference)
                }
            }
            docRefsToDelete.add(userRef)

            // Firestore limits WriteBatch to 500 operations; chunk safely at 450
            docRefsToDelete.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }

            preferences.setBiometricConfig(
                enabled = false,
                accountType = null,
                accountId = null,
                accountName = null,
                accountEmail = null,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private data class StarterTx(
        val title: String,
        val amount: Double,
        val type: TransactionType,
        val category: TransactionCategory,
        val note: String,
        val timestamp: Long,
    )

    private data class StarterGoal(
        val title: String,
        val targetAmount: Double,
        val savedAmount: Double,
        val iconName: String,
        val deadlineLabel: String,
    )
}
