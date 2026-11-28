package com.example.data

import kotlinx.coroutines.flow.Flow

interface KarobarDataSource {
    val preferencesFlow: Flow<UserPreferencesState>

    fun observeUser(userId: String): Flow<UserAccountEntity?>

    fun observeTransactions(userId: String): Flow<List<TransactionEntity>>

    fun observeGoals(userId: String): Flow<List<SavingsGoalEntity>>

    fun observeReminders(userId: String): Flow<List<ReminderEntity>>

    fun observeUdharo(userId: String): Flow<List<UdharoEntity>>

    fun observeRecurringItems(userId: String): Flow<List<RecurringItemEntity>>

    fun observeCategoryBudgets(userId: String): Flow<List<CategoryBudgetEntity>>

    suspend fun ensureUserProfileAndSeedIfNew(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?,
    ): Result<Unit>

    suspend fun setDarkTheme(enabled: Boolean)

    suspend fun setBalanceHidden(hidden: Boolean)

    suspend fun setUseNepaliNumbering(enabled: Boolean)

    suspend fun setNepaliMode(enabled: Boolean)

    suspend fun setUseBsCalendar(enabled: Boolean)

    suspend fun setBiometricConfig(
        enabled: Boolean,
        accountType: String? = null,
        accountId: String? = null,
        accountName: String? = null,
        accountEmail: String? = null,
    )

    suspend fun setBiometricPromptDismissed(dismissed: Boolean)

    suspend fun updateProfile(userId: String, fullName: String, monthlyBudget: Double): Result<Unit>

    suspend fun saveTransaction(
        userId: String,
        existingId: String? = null,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
    ): Result<Unit>

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit>

    suspend fun addGoal(
        userId: String,
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconName: String,
        deadlineLabel: String,
    ): Result<Unit>

    suspend fun updateGoal(
        userId: String,
        goalId: String,
        title: String,
        targetAmount: Double,
        savedAmount: Double,
        iconName: String,
        deadlineLabel: String,
    ): Result<Unit>

    suspend fun depositToGoal(
        userId: String,
        goalId: String,
        depositAmount: Double,
        recordAsExpense: Boolean,
    ): Result<Unit>

    suspend fun deleteGoal(userId: String, goalId: String): Result<Unit>

    suspend fun addReminder(
        userId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
    ): Result<ReminderEntity>

    suspend fun updateReminder(
        userId: String,
        reminderId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        active: Boolean,
    ): Result<ReminderEntity>

    suspend fun toggleReminder(
        userId: String,
        reminderId: String,
        active: Boolean,
    ): Result<Unit>

    suspend fun deleteReminder(
        userId: String,
        reminderId: String,
    ): Result<Unit>

    suspend fun addUdharo(
        userId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
    ): Result<Unit>

    suspend fun updateUdharo(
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
    ): Result<Unit>

    suspend fun recordUdharoPartialPayment(
        userId: String,
        udharo: UdharoEntity,
        paymentAmount: Double,
        recordInLedger: Boolean,
    ): Result<Unit>

    suspend fun settleUdharo(
        userId: String,
        udharo: UdharoEntity,
        settled: Boolean,
        recordInLedger: Boolean,
    ): Result<Unit>

    suspend fun deleteUdharo(
        userId: String,
        udharoId: String,
    ): Result<Unit>

    suspend fun addSplitBillToUdharo(
        userId: String,
        billTitle: String,
        totalBillAmount: Double,
        category: TransactionCategory,
        shares: List<SplitBillShare>,
        logExpenseInLedger: Boolean,
        timestamp: Long = System.currentTimeMillis(),
    ): Result<Unit>

    suspend fun saveRecurringItem(
        userId: String,
        existingId: String? = null,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        dayOfMonth: Int,
        note: String,
        active: Boolean = true,
        lastLoggedMonthKey: String = "",
    ): Result<Unit>

    suspend fun toggleRecurringItem(
        userId: String,
        recurringId: String,
        active: Boolean,
    ): Result<Unit>

    suspend fun deleteRecurringItem(
        userId: String,
        recurringId: String,
    ): Result<Unit>

    suspend fun logRecurringItemForMonth(
        userId: String,
        item: RecurringItemEntity,
        monthKey: String,
        timestamp: Long = System.currentTimeMillis(),
    ): Result<Unit>

    suspend fun saveCategoryBudget(
        userId: String,
        category: TransactionCategory,
        limitAmount: Double,
    ): Result<Unit>

    suspend fun deleteCategoryBudget(
        userId: String,
        budgetId: String,
    ): Result<Unit>

    suspend fun deleteAccountData(userId: String): Result<Unit>
}
