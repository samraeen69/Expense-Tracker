package com.example.data

import android.content.Context
import com.example.util.SecureLocalCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val LOCAL_STORE_FILE = "karobar_local_accounts.json"
private const val LOCAL_MAX_AMOUNT = 1_000_000_000.0
private const val PBKDF2_PREFIX = "pbkdf2$"
private const val PBKDF2_ITERATIONS = 100_000
private const val PBKDF2_KEY_BITS = 256

private data class LocalAccountRecord(
    val user: UserAccountEntity,
    val passwordHash: String,
    val passwordSalt: String,
    val transactions: List<TransactionEntity>,
    val goals: List<SavingsGoalEntity>,
    val reminders: List<ReminderEntity> = emptyList(),
    val udharo: List<UdharoEntity> = emptyList(),
    val recurringItems: List<RecurringItemEntity> = emptyList(),
    val categoryBudgets: List<CategoryBudgetEntity> = emptyList(),
)

/**
 * Private on-device account store for users who register via the Name, Phone, Gmail & Password form.
 * Kept completely isolated from Firebase Firestore so unauthenticated Firestore calls never occur.
 */
class LocalKarobarRepository private constructor(
    private val appContext: Context,
    private val preferences: KarobarPreferences,
) : KarobarDataSource {

    private val mutex = Mutex()
    private val storeFile: File = File(appContext.filesDir, LOCAL_STORE_FILE)
    private val accountsState = MutableStateFlow<Map<String, LocalAccountRecord>>(readFromDiskSync())

    override val preferencesFlow: Flow<UserPreferencesState> = preferences.preferencesFlow

    override fun observeUser(userId: String): Flow<UserAccountEntity?> =
        accountsState.map { map -> map[userId]?.user }

    override fun observeTransactions(userId: String): Flow<List<TransactionEntity>> =
        accountsState.map { map ->
            map[userId]?.transactions?.sortedByDescending { it.timestamp }.orEmpty()
        }

    override fun observeGoals(userId: String): Flow<List<SavingsGoalEntity>> =
        accountsState.map { map -> map[userId]?.goals.orEmpty() }

    override fun observeReminders(userId: String): Flow<List<ReminderEntity>> =
        accountsState.map { map ->
            map[userId]?.reminders?.sortedBy { it.triggerAtMillis }.orEmpty()
        }

    override fun observeUdharo(userId: String): Flow<List<UdharoEntity>> =
        accountsState.map { map ->
            map[userId]?.udharo?.sortedByDescending { it.timestamp }.orEmpty()
        }

    override fun observeRecurringItems(userId: String): Flow<List<RecurringItemEntity>> =
        accountsState.map { map ->
            map[userId]?.recurringItems?.sortedBy { it.dayOfMonth }.orEmpty()
        }

    override fun observeCategoryBudgets(userId: String): Flow<List<CategoryBudgetEntity>> =
        accountsState.map { map ->
            map[userId]?.categoryBudgets.orEmpty()
        }

    override suspend fun ensureUserProfileAndSeedIfNew(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?,
    ): Result<Unit> = Result.success(Unit)

    suspend fun registerAccount(
        fullName: String,
        phoneNumber: String,
        gmail: String,
        password: String,
    ): Result<UserAccountEntity> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim().take(80)
        val cleanPhone = phoneNumber.trim().take(24)
        val cleanGmail = gmail.trim().lowercase().take(160)
        val digitsOnly = cleanPhone.filter { it.isDigit() }

        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (digitsOnly.length < 7) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid phone number."))
        }
        if (!cleanGmail.contains("@") || !cleanGmail.substringAfter("@").contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid Gmail address."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            if (current.values.any { it.user.email.equals(cleanGmail, ignoreCase = true) }) {
                return@withLock Result.failure(
                    IllegalArgumentException("An account with this Gmail is already registered on this device."),
                )
            }

            val uid = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val salt = generateSalt()
            val hash = hashPassword(password, salt)
            val user = UserAccountEntity(
                id = uid,
                userId = uid,
                fullName = cleanName,
                email = cleanGmail,
                phoneNumber = cleanPhone,
                monthlyBudget = 45000.0,
                seededStarterData = true,
            )

            val record = LocalAccountRecord(
                user = user,
                passwordHash = hash,
                passwordSalt = salt,
                transactions = createStarterTransactions(uid),
                goals = createStarterGoals(uid),
            )
            current[uid] = record
            persistLocked(current)
            preferences.setLocalUserId(uid)
            Result.success(user)
        }
    }

    suspend fun signInLocal(gmail: String, password: String): Result<UserAccountEntity> =
        withContext(Dispatchers.IO) {
            val cleanGmail = gmail.trim().lowercase()
            if (cleanGmail.isBlank() || password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your Gmail and password."))
            }
            mutex.withLock {
                val match = accountsState.value.values.firstOrNull {
                    it.user.email.equals(cleanGmail, ignoreCase = true)
                } ?: return@withLock Result.failure(
                    IllegalArgumentException("No registered account found for this Gmail."),
                )
                if (!verifyPassword(password, match.passwordSalt, match.passwordHash)) {
                    return@withLock Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
                }
                // Transparently upgrade legacy SHA-256 hashes to PBKDF2 on successful login
                if (!match.passwordHash.startsWith(PBKDF2_PREFIX)) {
                    val upgraded = accountsState.value.toMutableMap()
                    upgraded[match.user.id] = match.copy(
                        passwordHash = hashPassword(password, match.passwordSalt),
                    )
                    persistLocked(upgraded)
                }
                preferences.setLocalUserId(match.user.id)
                Result.success(match.user)
            }
        }

    suspend fun signInLocalByBiometric(userId: String): Result<UserAccountEntity> =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("No linked local account found."))
            }
            mutex.withLock {
                val match = accountsState.value[userId]
                    ?: return@withLock Result.failure(
                        IllegalArgumentException("Registered account not found on this device."),
                    )
                preferences.setLocalUserId(match.user.id)
                Result.success(match.user)
            }
        }

    suspend fun signOutLocal() {
        preferences.setLocalUserId(null)
    }

    override suspend fun deleteAccountData(userId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                mutex.withLock {
                    val current = accountsState.value.toMutableMap()
                    current.remove(userId)
                    persistLocked(current)
                }
                preferences.setLocalUserId(null)
                preferences.setBiometricConfig(
                    enabled = false,
                    accountType = null,
                    accountId = null,
                    accountName = null,
                    accountEmail = null,
                )
                Result.success(Unit)
            } catch (e: Exception) {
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

    override suspend fun updateProfile(
        userId: String,
        fullName: String,
        monthlyBudget: Double,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim().take(80)
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val updated = record.copy(
                user = record.user.copy(
                    fullName = cleanName,
                    monthlyBudget = monthlyBudget.coerceIn(1000.0, LOCAL_MAX_AMOUNT),
                ),
            )
            current[userId] = updated
            persistLocked(current)
            Result.success(Unit)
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a title."))
        }
        if (amount <= 0.0 || amount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val updatedList = record.transactions.toMutableList()
            if (!existingId.isNullOrBlank()) {
                val idx = updatedList.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    val existing = updatedList[idx]
                    updatedList[idx] = existing.copy(
                        title = cleanTitle,
                        amount = amount,
                        type = type.name,
                        category = category.name,
                        note = note.trim().take(500),
                        timestamp = timestamp.coerceAtLeast(0L),
                    )
                }
            } else {
                updatedList.add(
                    0,
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = cleanTitle,
                        amount = amount,
                        type = type.name,
                        category = category.name,
                        note = note.trim().take(500),
                        timestamp = timestamp.coerceAtLeast(0L),
                    ),
                )
            }
            current[userId] = record.copy(transactions = updatedList)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(
                    transactions = record.transactions.filterNot { it.id == transactionId },
                )
                persistLocked(current)
                Result.success(Unit)
            }
        }

    override suspend fun addGoal(
        userId: String,
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconName: String,
        deadlineLabel: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a goal title."))
        }
        if (targetAmount <= 0.0 || targetAmount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Target amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val newGoal = SavingsGoalEntity(
                id = "goal_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                userId = userId,
                title = cleanTitle,
                targetAmount = targetAmount,
                savedAmount = initialSaved.coerceIn(0.0, LOCAL_MAX_AMOUNT),
                iconName = iconName.trim().take(30).ifBlank { "mountain" },
                deadlineLabel = deadlineLabel.trim().take(60).ifBlank { "Flexible" },
            )
            current[userId] = record.copy(goals = listOf(newGoal) + record.goals)
            persistLocked(current)
            Result.success(Unit)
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a goal title."))
        }
        if (targetAmount <= 0.0 || targetAmount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Target amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val updatedGoals = record.goals.map { g ->
                if (g.id == goalId) {
                    g.copy(
                        title = cleanTitle,
                        targetAmount = targetAmount,
                        savedAmount = savedAmount.coerceIn(0.0, LOCAL_MAX_AMOUNT),
                        iconName = iconName.trim().take(30).ifBlank { "mountain" },
                        deadlineLabel = deadlineLabel.trim().take(60).ifBlank { "Flexible" },
                    )
                } else {
                    g
                }
            }
            current[userId] = record.copy(goals = updatedGoals)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun depositToGoal(
        userId: String,
        goalId: String,
        depositAmount: Double,
        recordAsExpense: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (depositAmount <= 0.0 || depositAmount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Deposit must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val targetGoal = record.goals.firstOrNull { it.id == goalId }
                ?: return@withLock Result.failure(IllegalArgumentException("Savings goal not found."))

            val updatedGoals = record.goals.map { g ->
                if (g.id == goalId) {
                    g.copy(savedAmount = (g.savedAmount + depositAmount).coerceAtMost(LOCAL_MAX_AMOUNT))
                } else {
                    g
                }
            }
            val updatedTxs = if (recordAsExpense) {
                listOf(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = "${targetGoal.title} Deposit".take(120),
                        amount = depositAmount,
                        type = TransactionType.EXPENSE.name,
                        category = TransactionCategory.SAVINGS_TRANSFER.name,
                        note = "Saved toward ${targetGoal.title}".take(500),
                        timestamp = System.currentTimeMillis(),
                    ),
                ) + record.transactions
            } else {
                record.transactions
            }

            current[userId] = record.copy(goals = updatedGoals, transactions = updatedTxs)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteGoal(userId: String, goalId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(goals = record.goals.filterNot { it.id == goalId })
                persistLocked(current)
                Result.success(Unit)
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
    ): Result<ReminderEntity> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a reminder title."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val newReminder = ReminderEntity(
                id = "rem_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                userId = userId,
                title = cleanTitle,
                note = note.trim().take(300),
                amount = amount.coerceIn(0.0, LOCAL_MAX_AMOUNT),
                triggerAtMillis = triggerAtMillis.coerceAtLeast(0L),
                repeatInterval = repeat.name,
                category = category.name,
                active = true,
            )
            current[userId] = record.copy(reminders = record.reminders + newReminder)
            persistLocked(current)
            Result.success(newReminder)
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
    ): Result<ReminderEntity> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a reminder title."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val updatedReminder = ReminderEntity(
                id = reminderId,
                userId = userId,
                title = cleanTitle,
                note = note.trim().take(300),
                amount = amount.coerceIn(0.0, LOCAL_MAX_AMOUNT),
                triggerAtMillis = triggerAtMillis.coerceAtLeast(0L),
                repeatInterval = repeat.name,
                category = category.name,
                active = active,
            )
            current[userId] = record.copy(
                reminders = record.reminders.map { if (it.id == reminderId) updatedReminder else it },
            )
            persistLocked(current)
            Result.success(updatedReminder)
        }
    }

    override suspend fun toggleReminder(
        userId: String,
        reminderId: String,
        active: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            current[userId] = record.copy(
                reminders = record.reminders.map { r ->
                    if (r.id == reminderId) r.copy(active = active) else r
                },
            )
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(
                    reminders = record.reminders.filterNot { it.id == reminderId },
                )
                persistLocked(current)
                Result.success(Unit)
            }
        }

    override suspend fun addUdharo(
        userId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanPerson = personName.trim().take(80)
        if (cleanPerson.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a person's name."))
        }
        if (amount <= 0.0 || amount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val newItem = UdharoEntity(
                id = "udh_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                userId = userId,
                personName = cleanPerson,
                amount = amount,
                direction = direction.name,
                note = note.trim().take(300),
                timestamp = timestamp.coerceAtLeast(0L),
                settled = false,
                paidAmount = 0.0,
                loggedToLedger = false,
            )
            current[userId] = record.copy(udharo = listOf(newItem) + record.udharo)
            persistLocked(current)
            Result.success(Unit)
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanPerson = personName.trim().take(80)
        if (cleanPerson.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a person's name."))
        }
        if (amount <= 0.0 || amount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val safePaid = if (settled) amount else paidAmount.coerceIn(0.0, amount)
            val effectiveSettled = settled || (safePaid >= amount - 0.005)
            val updatedUdharo = record.udharo.map { item ->
                if (item.id == udharoId) {
                    item.copy(
                        personName = cleanPerson,
                        amount = amount,
                        direction = direction.name,
                        note = note.trim().take(300),
                        timestamp = timestamp.coerceAtLeast(0L),
                        paidAmount = if (effectiveSettled) amount else safePaid,
                        settled = effectiveSettled,
                        loggedToLedger = loggedToLedger,
                    )
                } else item
            }
            current[userId] = record.copy(udharo = updatedUdharo)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun recordUdharoPartialPayment(
        userId: String,
        udharo: UdharoEntity,
        paymentAmount: Double,
        recordInLedger: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val remaining = udharo.remainingAmount
        if (paymentAmount <= 0.0 || paymentAmount > remaining + 0.01) {
            return@withContext Result.failure(IllegalArgumentException("Payment must be between Rs. 1 and remaining balance."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val applied = paymentAmount.coerceAtMost(remaining)
            val newPaid = (udharo.effectivePaidAmount + applied).coerceAtMost(udharo.amount)
            val nowSettled = newPaid >= udharo.amount - 0.005
            val updatedUdharo = record.udharo.map { item ->
                if (item.id == udharo.id) {
                    item.copy(
                        paidAmount = if (nowSettled) item.amount else newPaid,
                        settled = nowSettled,
                        loggedToLedger = item.loggedToLedger || recordInLedger,
                    )
                } else item
            }
            val updatedTxs = if (recordInLedger && applied > 0.0) {
                val isReceivingBack = udharo.udharoDirection == UdharoDirection.LENT
                val txTitle = if (isReceivingBack) {
                    "Udharo Part Received (${udharo.personName})"
                } else {
                    "Udharo Part Repaid (${udharo.personName})"
                }.take(120)
                val txNote = udharo.note.ifBlank {
                    if (isReceivingBack) "Partial repayment from ${udharo.personName}"
                    else "Partial repayment to ${udharo.personName}"
                }.take(500)
                listOf(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = txTitle,
                        amount = applied,
                        type = if (isReceivingBack) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                        category = if (isReceivingBack) TransactionCategory.GIFT.name else TransactionCategory.OTHER_EXPENSE.name,
                        note = txNote,
                        timestamp = System.currentTimeMillis(),
                    ),
                ) + record.transactions
            } else record.transactions
            current[userId] = record.copy(udharo = updatedUdharo, transactions = updatedTxs)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun settleUdharo(
        userId: String,
        udharo: UdharoEntity,
        settled: Boolean,
        recordInLedger: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val amountToLog = udharo.remainingAmount.takeIf { it > 0.0 } ?: udharo.amount
            val nextPaidAmount = if (settled) udharo.amount else 0.0
            val nextLoggedFlag = if (settled) (udharo.loggedToLedger || recordInLedger) else udharo.loggedToLedger
            val updatedUdharo = record.udharo.map { item ->
                if (item.id == udharo.id) {
                    item.copy(
                        settled = settled,
                        paidAmount = nextPaidAmount,
                        loggedToLedger = nextLoggedFlag,
                    )
                } else item
            }
            val updatedTxs = if (settled && recordInLedger && amountToLog > 0.0) {
                val isReceivingBack = udharo.udharoDirection == UdharoDirection.LENT
                val txTitle = if (isReceivingBack) {
                    "Udharo Received (${udharo.personName})"
                } else {
                    "Udharo Repaid (${udharo.personName})"
                }.take(120)
                val txNote = udharo.note.ifBlank {
                    if (isReceivingBack) "Settled lent money from ${udharo.personName}"
                    else "Settled borrowed money to ${udharo.personName}"
                }.take(500)
                listOf(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = txTitle,
                        amount = amountToLog,
                        type = if (isReceivingBack) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                        category = if (isReceivingBack) TransactionCategory.GIFT.name else TransactionCategory.OTHER_EXPENSE.name,
                        note = txNote,
                        timestamp = System.currentTimeMillis(),
                    ),
                ) + record.transactions
            } else {
                record.transactions
            }
            current[userId] = record.copy(udharo = updatedUdharo, transactions = updatedTxs)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteUdharo(userId: String, udharoId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(
                    udharo = record.udharo.filterNot { it.id == udharoId },
                )
                persistLocked(current)
                Result.success(Unit)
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = billTitle.trim().take(120)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a bill title."))
        }
        if (totalBillAmount <= 0.0 || totalBillAmount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Total bill must be greater than Rs. 0."))
        }
        val validShares = shares.mapNotNull { s ->
            val name = s.personName.trim().take(80)
            if (name.isNotEmpty() && s.shareAmount > 0.0 && s.shareAmount <= LOCAL_MAX_AMOUNT) {
                SplitBillShare(name, s.shareAmount)
            } else null
        }
        if (validShares.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Add at least one friend with a valid share."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val safeTime = timestamp.coerceAtLeast(0L)
            val newUdharoItems = validShares.map { s ->
                UdharoEntity(
                    id = "udh_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                    userId = userId,
                    personName = s.personName,
                    amount = s.shareAmount,
                    direction = UdharoDirection.LENT.name,
                    note = "Split bill: $cleanTitle".take(300),
                    timestamp = safeTime,
                    settled = false,
                    paidAmount = 0.0,
                    loggedToLedger = false,
                )
            }
            val updatedTxs = if (logExpenseInLedger) {
                listOf(
                    TransactionEntity(
                        id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = cleanTitle,
                        amount = totalBillAmount,
                        type = TransactionType.EXPENSE.name,
                        category = category.name,
                        note = "Split bill with ${validShares.joinToString(", ") { it.personName }}".take(500),
                        timestamp = safeTime,
                    ),
                ) + record.transactions
            } else record.transactions
            current[userId] = record.copy(
                udharo = newUdharoItems + record.udharo,
                transactions = updatedTxs,
            )
            persistLocked(current)
            Result.success(Unit)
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a recurring item title."))
        }
        if (amount <= 0.0 || amount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Amount must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val safeDay = dayOfMonth.coerceIn(1, 31)
            val cleanNote = note.trim().take(300)
            val cleanMonthKey = lastLoggedMonthKey.trim().take(24)
            val updatedList = record.recurringItems.toMutableList()
            if (!existingId.isNullOrBlank()) {
                val idx = updatedList.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    updatedList[idx] = updatedList[idx].copy(
                        title = cleanTitle,
                        amount = amount,
                        type = type.name,
                        category = category.name,
                        dayOfMonth = safeDay,
                        note = cleanNote,
                        active = active,
                        lastLoggedMonthKey = cleanMonthKey,
                    )
                }
            } else {
                updatedList.add(
                    RecurringItemEntity(
                        id = "rec_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        userId = userId,
                        title = cleanTitle,
                        amount = amount,
                        type = type.name,
                        category = category.name,
                        dayOfMonth = safeDay,
                        note = cleanNote,
                        active = active,
                        lastLoggedMonthKey = cleanMonthKey,
                    ),
                )
            }
            current[userId] = record.copy(recurringItems = updatedList)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun toggleRecurringItem(
        userId: String,
        recurringId: String,
        active: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            current[userId] = record.copy(
                recurringItems = record.recurringItems.map {
                    if (it.id == recurringId) it.copy(active = active) else it
                },
            )
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteRecurringItem(userId: String, recurringId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(
                    recurringItems = record.recurringItems.filterNot { it.id == recurringId },
                )
                persistLocked(current)
                Result.success(Unit)
            }
        }

    override suspend fun logRecurringItemForMonth(
        userId: String,
        item: RecurringItemEntity,
        monthKey: String,
        timestamp: Long,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val newTx = TransactionEntity(
                id = "tx_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                userId = userId,
                title = item.title.trim().take(120),
                amount = item.amount,
                type = item.transactionType.name,
                category = item.transactionCategory.name,
                note = item.note.ifBlank { "Recurring monthly entry" }.take(500),
                timestamp = timestamp.coerceAtLeast(0L),
            )
            val updatedRec = record.recurringItems.map {
                if (it.id == item.id) it.copy(lastLoggedMonthKey = monthKey.trim().take(24)) else it
            }
            current[userId] = record.copy(
                transactions = listOf(newTx) + record.transactions,
                recurringItems = updatedRec,
            )
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun saveCategoryBudget(
        userId: String,
        category: TransactionCategory,
        limitAmount: Double,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (limitAmount <= 0.0 || limitAmount > LOCAL_MAX_AMOUNT) {
            return@withContext Result.failure(IllegalArgumentException("Budget limit must be greater than Rs. 0."))
        }
        mutex.withLock {
            val current = accountsState.value.toMutableMap()
            val record = current[userId]
                ?: return@withLock Result.failure(IllegalStateException("Account not found."))
            val budgetId = category.name
            val entry = CategoryBudgetEntity(
                id = budgetId,
                userId = userId,
                category = category.name,
                limitAmount = limitAmount,
            )
            val updated = record.categoryBudgets.filterNot { it.id == budgetId } + entry
            current[userId] = record.copy(categoryBudgets = updated)
            persistLocked(current)
            Result.success(Unit)
        }
    }

    override suspend fun deleteCategoryBudget(userId: String, budgetId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val current = accountsState.value.toMutableMap()
                val record = current[userId]
                    ?: return@withLock Result.failure(IllegalStateException("Account not found."))
                current[userId] = record.copy(
                    categoryBudgets = record.categoryBudgets.filterNot { it.id == budgetId },
                )
                persistLocked(current)
                Result.success(Unit)
            }
        }

    private fun persistLocked(map: Map<String, LocalAccountRecord>) {
        val root = JSONArray()
        map.values.forEach { rec ->
            val obj = JSONObject().apply {
                put("id", rec.user.id)
                put("fullName", rec.user.fullName)
                put("email", rec.user.email)
                put("phoneNumber", rec.user.phoneNumber)
                put("monthlyBudget", rec.user.monthlyBudget)
                put("passwordHash", rec.passwordHash)
                put("passwordSalt", rec.passwordSalt)
                put(
                    "transactions",
                    JSONArray().apply {
                        rec.transactions.forEach { tx ->
                            put(
                                JSONObject().apply {
                                    put("id", tx.id)
                                    put("title", tx.title)
                                    put("amount", tx.amount)
                                    put("type", tx.type)
                                    put("category", tx.category)
                                    put("note", tx.note)
                                    put("timestamp", tx.timestamp)
                                },
                            )
                        }
                    },
                )
                put(
                    "goals",
                    JSONArray().apply {
                        rec.goals.forEach { g ->
                            put(
                                JSONObject().apply {
                                    put("id", g.id)
                                    put("title", g.title)
                                    put("targetAmount", g.targetAmount)
                                    put("savedAmount", g.savedAmount)
                                    put("iconName", g.iconName)
                                    put("deadlineLabel", g.deadlineLabel)
                                },
                            )
                        }
                    },
                )
                put(
                    "reminders",
                    JSONArray().apply {
                        rec.reminders.forEach { r ->
                            put(
                                JSONObject().apply {
                                    put("id", r.id)
                                    put("title", r.title)
                                    put("note", r.note)
                                    put("amount", r.amount)
                                    put("triggerAtMillis", r.triggerAtMillis)
                                    put("repeatInterval", r.repeatInterval)
                                    put("category", r.category)
                                    put("active", r.active)
                                },
                            )
                        }
                    },
                )
                put(
                    "udharo",
                    JSONArray().apply {
                        rec.udharo.forEach { u ->
                            put(
                                JSONObject().apply {
                                    put("id", u.id)
                                    put("personName", u.personName)
                                    put("amount", u.amount)
                                    put("direction", u.direction)
                                    put("note", u.note)
                                    put("timestamp", u.timestamp)
                                    put("settled", u.settled)
                                    put("paidAmount", u.paidAmount)
                                    put("loggedToLedger", u.loggedToLedger)
                                },
                            )
                        }
                    },
                )
                put(
                    "recurringItems",
                    JSONArray().apply {
                        rec.recurringItems.forEach { item ->
                            put(
                                JSONObject().apply {
                                    put("id", item.id)
                                    put("title", item.title)
                                    put("amount", item.amount)
                                    put("type", item.type)
                                    put("category", item.category)
                                    put("dayOfMonth", item.dayOfMonth)
                                    put("note", item.note)
                                    put("active", item.active)
                                    put("lastLoggedMonthKey", item.lastLoggedMonthKey)
                                },
                            )
                        }
                    },
                )
                put(
                    "categoryBudgets",
                    JSONArray().apply {
                        rec.categoryBudgets.forEach { b ->
                            put(
                                JSONObject().apply {
                                    put("id", b.id)
                                    put("category", b.category)
                                    put("limitAmount", b.limitAmount)
                                },
                            )
                        }
                    },
                )
            }
            root.put(obj)
        }
        val encryptedPayload = SecureLocalCrypto.encrypt(root.toString())
        val tempFile = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tempFile.writeText(encryptedPayload, Charsets.UTF_8)
        if (!tempFile.renameTo(storeFile)) {
            storeFile.writeText(encryptedPayload, Charsets.UTF_8)
            tempFile.delete()
        }
        accountsState.value = map.toMap()
    }

    private fun readFromDiskSync(): Map<String, LocalAccountRecord> {
        if (!storeFile.exists()) return emptyMap()
        return runCatching {
            val raw = SecureLocalCrypto.decryptIfEncrypted(storeFile.readText(Charsets.UTF_8))
            val arr = JSONArray(raw)
            val result = LinkedHashMap<String, LocalAccountRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val uid = obj.getString("id")
                val user = UserAccountEntity(
                    id = uid,
                    userId = uid,
                    fullName = obj.optString("fullName", "Karobar User"),
                    email = obj.optString("email", ""),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    monthlyBudget = obj.optDouble("monthlyBudget", 45000.0),
                    seededStarterData = true,
                )
                val txArr = obj.optJSONArray("transactions") ?: JSONArray()
                val txs = buildList {
                    for (t in 0 until txArr.length()) {
                        val tObj = txArr.getJSONObject(t)
                        add(
                            TransactionEntity(
                                id = tObj.getString("id"),
                                userId = uid,
                                title = tObj.optString("title", ""),
                                amount = tObj.optDouble("amount", 0.0),
                                type = tObj.optString("type", TransactionType.EXPENSE.name),
                                category = tObj.optString("category", TransactionCategory.OTHER_EXPENSE.name),
                                note = tObj.optString("note", ""),
                                timestamp = tObj.optLong("timestamp", 0L),
                            ),
                        )
                    }
                }
                val goalArr = obj.optJSONArray("goals") ?: JSONArray()
                val goals = buildList {
                    for (g in 0 until goalArr.length()) {
                        val gObj = goalArr.getJSONObject(g)
                        add(
                            SavingsGoalEntity(
                                id = gObj.getString("id"),
                                userId = uid,
                                title = gObj.optString("title", ""),
                                targetAmount = gObj.optDouble("targetAmount", 0.0),
                                savedAmount = gObj.optDouble("savedAmount", 0.0),
                                iconName = gObj.optString("iconName", "mountain"),
                                deadlineLabel = gObj.optString("deadlineLabel", "Flexible"),
                            ),
                        )
                    }
                }
                val reminderArr = obj.optJSONArray("reminders") ?: JSONArray()
                val reminders = buildList {
                    for (r in 0 until reminderArr.length()) {
                        val rObj = reminderArr.getJSONObject(r)
                        add(
                            ReminderEntity(
                                id = rObj.getString("id"),
                                userId = uid,
                                title = rObj.optString("title", ""),
                                note = rObj.optString("note", ""),
                                amount = rObj.optDouble("amount", 0.0),
                                triggerAtMillis = rObj.optLong("triggerAtMillis", 0L),
                                repeatInterval = rObj.optString("repeatInterval", ReminderRepeat.ONCE.name),
                                category = rObj.optString("category", ReminderCategory.SAVINGS.name),
                                active = rObj.optBoolean("active", true),
                            ),
                        )
                    }
                }
                val udharoArr = obj.optJSONArray("udharo") ?: JSONArray()
                val udharoList = buildList {
                    for (u in 0 until udharoArr.length()) {
                        val uObj = udharoArr.getJSONObject(u)
                        add(
                            UdharoEntity(
                                id = uObj.getString("id"),
                                userId = uid,
                                personName = uObj.optString("personName", ""),
                                amount = uObj.optDouble("amount", 0.0),
                                direction = uObj.optString("direction", UdharoDirection.LENT.name),
                                note = uObj.optString("note", ""),
                                timestamp = uObj.optLong("timestamp", 0L),
                                settled = uObj.optBoolean("settled", false),
                                paidAmount = uObj.optDouble("paidAmount", 0.0),
                                loggedToLedger = uObj.optBoolean("loggedToLedger", false),
                            ),
                        )
                    }
                }
                val recurringArr = obj.optJSONArray("recurringItems") ?: JSONArray()
                val recurringList = buildList {
                    for (rc in 0 until recurringArr.length()) {
                        val rcObj = recurringArr.getJSONObject(rc)
                        add(
                            RecurringItemEntity(
                                id = rcObj.getString("id"),
                                userId = uid,
                                title = rcObj.optString("title", ""),
                                amount = rcObj.optDouble("amount", 0.0),
                                type = rcObj.optString("type", TransactionType.EXPENSE.name),
                                category = rcObj.optString("category", TransactionCategory.RENT.name),
                                dayOfMonth = rcObj.optInt("dayOfMonth", 1),
                                note = rcObj.optString("note", ""),
                                active = rcObj.optBoolean("active", true),
                                lastLoggedMonthKey = rcObj.optString("lastLoggedMonthKey", ""),
                            ),
                        )
                    }
                }
                val budgetArr = obj.optJSONArray("categoryBudgets") ?: JSONArray()
                val budgetList = buildList {
                    for (cb in 0 until budgetArr.length()) {
                        val cbObj = budgetArr.getJSONObject(cb)
                        add(
                            CategoryBudgetEntity(
                                id = cbObj.getString("id"),
                                userId = uid,
                                category = cbObj.optString("category", TransactionCategory.FOOD.name),
                                limitAmount = cbObj.optDouble("limitAmount", 0.0),
                            ),
                        )
                    }
                }
                result[uid] = LocalAccountRecord(
                    user = user,
                    passwordHash = obj.optString("passwordHash", ""),
                    passwordSalt = obj.optString("passwordSalt", ""),
                    transactions = txs,
                    goals = goals,
                    reminders = reminders,
                    udharo = udharoList,
                    recurringItems = recurringList,
                    categoryBudgets = budgetList,
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun createStarterTransactions(uid: String): List<TransactionEntity> {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L
        return listOf(
            TransactionEntity("tx_${uid}_1", uid, "Himalayan Java & Chiya", 2850.0, TransactionType.EXPENSE.name, TransactionCategory.FOOD.name, "Coffee & momo with friends in Patan", now - 3 * hour),
            TransactionEntity("tx_${uid}_2", uid, "Pathao & InDrive Rides", 3450.0, TransactionType.EXPENSE.name, TransactionCategory.TRANSPORT.name, "Weekly Kathmandu commute", now - 1 * day),
            TransactionEntity("tx_${uid}_3", uid, "UI Design Freelance", 18500.0, TransactionType.INCOME.name, TransactionCategory.FREELANCE.name, "Mobile app screens milestone", now - 2 * day),
            TransactionEntity("tx_${uid}_4", uid, "Bhatbhateni Groceries", 9200.0, TransactionType.EXPENSE.name, TransactionCategory.GROCERIES.name, "Monthly kitchen supplies & vegetables", now - 3 * day),
            TransactionEntity("tx_${uid}_5", uid, "NEA & WorldLink Fiber", 4000.0, TransactionType.EXPENSE.name, TransactionCategory.RENT.name, "Electricity & internet bill", now - 5 * day),
            TransactionEntity("tx_${uid}_6", uid, "Emergency Fund Deposit", 6000.0, TransactionType.EXPENSE.name, TransactionCategory.SAVINGS_TRANSFER.name, "Monthly Bachat auto-save", now - 6 * day),
            TransactionEntity("tx_${uid}_7", uid, "Room Rent (Lalitpur)", 18000.0, TransactionType.EXPENSE.name, TransactionCategory.RENT.name, "Monthly flat rent", now - 8 * day),
            TransactionEntity("tx_${uid}_8", uid, "Monthly Salary", 125000.0, TransactionType.INCOME.name, TransactionCategory.SALARY.name, "Nabil Bank payroll deposit", now - 10 * day),
        )
    }

    private fun createStarterGoals(uid: String): List<SavingsGoalEntity> = listOf(
        SavingsGoalEntity("goal_${uid}_1", uid, "Emergency Fund", 200000.0, 135000.0, "shield", "6 months reserve"),
        SavingsGoalEntity("goal_${uid}_2", uid, "Annapurna Base Camp Trek", 45000.0, 28500.0, "mountain", "Autumn Season"),
        SavingsGoalEntity("goal_${uid}_3", uid, "Dashain & Tihar Fund", 60000.0, 19000.0, "temple", "Festival Season"),
    )

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.toByteArray(Charsets.UTF_8),
            PBKDF2_ITERATIONS,
            PBKDF2_KEY_BITS,
        )
        val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        spec.clearPassword()
        val hex = derived.joinToString("") { "%02x".format(it) }
        return "$PBKDF2_PREFIX$PBKDF2_ITERATIONS\$$hex"
    }

    private fun verifyPassword(password: String, salt: String, storedHash: String): Boolean {
        val candidate = if (storedHash.startsWith(PBKDF2_PREFIX)) {
            val parts = storedHash.split("$")
            val iterations = parts.getOrNull(1)?.toIntOrNull() ?: PBKDF2_ITERATIONS
            val spec = PBEKeySpec(
                password.toCharArray(),
                salt.toByteArray(Charsets.UTF_8),
                iterations,
                PBKDF2_KEY_BITS,
            )
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            spec.clearPassword()
            "$PBKDF2_PREFIX$iterations\$${derived.joinToString("") { "%02x".format(it) }}"
        } else {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8),
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: LocalKarobarRepository? = null

        fun getInstance(context: Context): LocalKarobarRepository {
            return INSTANCE ?: synchronized(this) {
                val appCtx = context.applicationContext
                INSTANCE ?: LocalKarobarRepository(
                    appContext = appCtx,
                    preferences = KarobarPreferences(appCtx),
                ).also { INSTANCE = it }
            }
        }
    }
}
