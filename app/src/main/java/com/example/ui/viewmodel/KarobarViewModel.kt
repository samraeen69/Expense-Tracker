package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategoryBudgetEntity
import com.example.data.KarobarDataSource
import com.example.data.RecurringItemEntity
import com.example.data.ReminderCategory
import com.example.data.ReminderEntity
import com.example.data.ReminderRepeat
import com.example.data.SavingsGoalEntity
import com.example.data.SplitBillShare
import com.example.data.TransactionCategory
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UdharoDirection
import com.example.data.UdharoEntity
import com.example.data.UserAccountEntity
import com.example.data.UserPreferencesState
import com.example.util.BikramSambatCalendar
import com.example.util.BsMonthYear
import com.example.util.NepaliCurrencyFormatter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class MainTab {
    HOME,
    LEDGER,
    GOALS,
    PROFILE,
}

data class CategoryBreakdown(
    val category: TransactionCategory,
    val amount: Double,
    val share: Float,
)

data class CategoryBudgetStatus(
    val budget: CategoryBudgetEntity,
    val spent: Double,
    val ratio: Float,
)

data class FinancialAlert(
    val title: String,
    val message: String,
    val isWarning: Boolean,
)

data class KarobarUiState(
    val isPrefsLoaded: Boolean = false,
    val isSyncing: Boolean = true,
    val activeUser: UserAccountEntity? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val goals: List<SavingsGoalEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val udharoEntries: List<UdharoEntity> = emptyList(),
    val recurringItems: List<RecurringItemEntity> = emptyList(),
    val categoryBudgets: List<CategoryBudgetEntity> = emptyList(),
    val categoryBudgetStatuses: List<CategoryBudgetStatus> = emptyList(),
    val currentMonthLabel: String = "",
    val currentMonthKey: String = "",
    val dueRecurringCount: Int = 0,
    val isDarkTheme: Boolean = false,
    val isBalanceHidden: Boolean = false,
    val useNepaliNumbering: Boolean = true,
    val isNepaliMode: Boolean = false,
    val useBsCalendar: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val biometricPromptDismissed: Boolean = false,
    val totalBalance: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val monthlyExpenseByCategory: List<CategoryBreakdown> = emptyList(),
    val expenseByCategory: List<CategoryBreakdown> = emptyList(),
    val alerts: List<FinancialAlert> = emptyList(),
    val statusMessage: String? = null,
)

class KarobarViewModel(
    private val repository: KarobarDataSource,
    private val currentUserId: String,
    initialDisplayName: String?,
    initialEmail: String?,
    initialPhotoUrl: String?,
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isBootstrapping = MutableStateFlow(true)

    private val fallbackUser = UserAccountEntity(
        id = currentUserId,
        userId = currentUserId,
        fullName = initialDisplayName?.takeIf { it.isNotBlank() }
            ?: initialEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Karobar User",
        email = initialEmail.orEmpty(),
        photoUrl = initialPhotoUrl,
        monthlyBudget = 45000.0,
    )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfileAndSeedIfNew(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
            )
            result.onFailure { err ->
                Log.w(TAG, "Profile bootstrap failed", err)
                _statusMessage.value = err.localizedMessage ?: "Could not sync account profile."
            }
            _isBootstrapping.value = false
        }
    }

    private val activeUserFlow = repository.observeUser(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to sync profile."
            emit(fallbackUser)
        }

    private val transactionsFlow = repository.observeTransactions(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing transactions", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load transactions."
            emit(emptyList())
        }

    private val goalsFlow = repository.observeGoals(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing goals", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load Bachat goals."
            emit(emptyList())
        }

    private val remindersFlow = repository.observeReminders(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reminders", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load reminders."
            emit(emptyList())
        }

    private val udharoFlow = repository.observeUdharo(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing udharo", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load Udharo records."
            emit(emptyList())
        }

    private val recurringFlow = repository.observeRecurringItems(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing recurring items", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load recurring items."
            emit(emptyList())
        }

    private val categoryBudgetsFlow = repository.observeCategoryBudgets(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing category budgets", rootError)
            _statusMessage.value = rootError.localizedMessage ?: "Failed to load category budgets."
            emit(emptyList())
        }

    private val baseDataFlow = combine(
        repository.preferencesFlow,
        activeUserFlow,
        transactionsFlow,
        goalsFlow,
        remindersFlow,
    ) { prefs, activeUser, txs, goals, reminders ->
        BaseDataBundle(prefs, activeUser ?: fallbackUser, txs, goals, reminders)
    }

    private val secondaryDataFlow = combine(
        udharoFlow,
        recurringFlow,
        categoryBudgetsFlow,
    ) { udharoEntries, recurringItems, categoryBudgets ->
        SecondaryDataBundle(udharoEntries, recurringItems, categoryBudgets)
    }

    val uiState: StateFlow<KarobarUiState> = combine(
        baseDataFlow,
        secondaryDataFlow,
        _isBootstrapping,
        _statusMessage,
    ) { bundle, secondary, isBootstrapping, statusMessage ->
        val income = bundle.transactions
            .filter { it.transactionType == TransactionType.INCOME }
            .sumOf { it.amount }
        val expense = bundle.transactions
            .filter { it.transactionType == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val balance = income - expense

        val window = currentMonthWindow(
            useBsCalendar = bundle.prefs.useBsCalendar,
            isNepaliMode = bundle.prefs.isNepaliMode,
        )
        val monthlyTx = bundle.transactions.filter {
            it.timestamp >= window.startMillis && it.timestamp < window.endMillis
        }
        val monthlyInc = monthlyTx
            .filter { it.transactionType == TransactionType.INCOME }
            .sumOf { it.amount }
        val monthlyExp = monthlyTx
            .filter { it.transactionType == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val monthlyGroupedMap = monthlyTx
            .filter { it.transactionType == TransactionType.EXPENSE }
            .groupBy { it.transactionCategory }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val monthlyGroupedList = monthlyGroupedMap.entries.sortedByDescending { it.value }
        val monthlyExpForShare = monthlyGroupedList.sumOf { it.value }.coerceAtLeast(1.0)
        val monthlyBreakdown = monthlyGroupedList.map { (cat, sum) ->
            CategoryBreakdown(
                category = cat,
                amount = sum,
                share = (sum / monthlyExpForShare).toFloat(),
            )
        }

        val groupedExpenses = bundle.transactions
            .filter { it.transactionType == TransactionType.EXPENSE }
            .groupBy { it.transactionCategory }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
        val totalExpForShare = groupedExpenses.sumOf { it.value }.coerceAtLeast(1.0)
        val breakdown = groupedExpenses.map { (cat, sum) ->
            CategoryBreakdown(
                category = cat,
                amount = sum,
                share = (sum / totalExpForShare).toFloat(),
            )
        }

        val budgetStatuses = secondary.categoryBudgets
            .map { budget ->
                val spent = monthlyGroupedMap[budget.transactionCategory] ?: 0.0
                val ratio = if (budget.limitAmount > 0.0) (spent / budget.limitAmount).toFloat() else 0f
                CategoryBudgetStatus(budget = budget, spent = spent, ratio = ratio)
            }
            .sortedByDescending { it.ratio }

        val dueRecurringCount = secondary.recurringItems.count {
            it.active && it.lastLoggedMonthKey != window.monthKey
        }

        val alerts = buildAlerts(
            user = bundle.activeUser,
            monthlyExpense = monthlyExp,
            monthlyIncome = monthlyInc,
            goals = bundle.goals,
            topCategory = monthlyBreakdown.firstOrNull() ?: breakdown.firstOrNull(),
            categoryBudgetStatuses = budgetStatuses,
            isNepaliMode = bundle.prefs.isNepaliMode,
        )

        KarobarUiState(
            isPrefsLoaded = true,
            isSyncing = isBootstrapping,
            activeUser = bundle.activeUser,
            transactions = bundle.transactions,
            goals = bundle.goals,
            reminders = bundle.reminders,
            udharoEntries = secondary.udharoEntries,
            recurringItems = secondary.recurringItems,
            categoryBudgets = secondary.categoryBudgets,
            categoryBudgetStatuses = budgetStatuses,
            currentMonthLabel = window.label,
            currentMonthKey = window.monthKey,
            dueRecurringCount = dueRecurringCount,
            isDarkTheme = bundle.prefs.isDarkTheme,
            isBalanceHidden = bundle.prefs.isBalanceHidden,
            useNepaliNumbering = bundle.prefs.useNepaliNumbering,
            isNepaliMode = bundle.prefs.isNepaliMode,
            useBsCalendar = bundle.prefs.useBsCalendar,
            isBiometricEnabled = bundle.prefs.isBiometricEnabled &&
                bundle.prefs.biometricAccountId == currentUserId,
            biometricPromptDismissed = bundle.prefs.biometricPromptDismissed,
            totalBalance = balance,
            totalIncome = income,
            totalExpense = expense,
            monthlyExpense = monthlyExp,
            monthlyIncome = monthlyInc,
            monthlyExpenseByCategory = monthlyBreakdown,
            expenseByCategory = breakdown,
            alerts = alerts,
            statusMessage = statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = KarobarUiState(activeUser = fallbackUser),
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleDarkTheme() {
        val next = !uiState.value.isDarkTheme
        viewModelScope.launch { repository.setDarkTheme(next) }
    }

    fun toggleBalanceHidden() {
        val next = !uiState.value.isBalanceHidden
        viewModelScope.launch { repository.setBalanceHidden(next) }
    }

    fun toggleNepaliNumbering() {
        val next = !uiState.value.useNepaliNumbering
        viewModelScope.launch { repository.setUseNepaliNumbering(next) }
    }

    fun toggleNepaliMode() {
        val next = !uiState.value.isNepaliMode
        viewModelScope.launch { repository.setNepaliMode(next) }
    }

    fun toggleBsCalendar() {
        val next = !uiState.value.useBsCalendar
        viewModelScope.launch { repository.setUseBsCalendar(next) }
    }

    fun enableBiometricLogin(accountType: String) {
        val state = uiState.value
        val user = state.activeUser ?: fallbackUser
        val isNepali = state.isNepaliMode
        viewModelScope.launch {
            repository.setBiometricConfig(
                enabled = true,
                accountType = accountType,
                accountId = currentUserId,
                accountName = user.fullName,
                accountEmail = user.email,
            )
            _statusMessage.value = if (isNepali) {
                "फिंगरप्रिन्ट लगइन सक्षम गरियो"
            } else {
                "Fingerprint login enabled"
            }
        }
    }

    fun disableBiometricLogin() {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            repository.setBiometricConfig(enabled = false)
            _statusMessage.value = if (isNepali) {
                "फिंगरप्रिन्ट लगइन बन्द गरियो"
            } else {
                "Fingerprint login turned off"
            }
        }
    }

    fun dismissBiometricPrompt() {
        viewModelScope.launch {
            repository.setBiometricPromptDismissed(true)
        }
    }

    fun showStatusMessage(message: String) {
        _statusMessage.value = message
    }

    fun saveTransaction(
        existingId: String? = null,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onComplete: () -> Unit,
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.saveTransaction(
                userId = currentUserId,
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                category = category,
                note = note,
                timestamp = timestamp,
            )
            result.onSuccess {
                _statusMessage.value = if (existingId.isNullOrBlank()) {
                    if (type == TransactionType.INCOME) {
                        if (isNepali) "आम्दानी सुरक्षित गरियो" else "Income recorded"
                    } else {
                        if (isNepali) "खर्च सुरक्षित गरियो" else "Expense recorded"
                    }
                } else {
                    if (isNepali) "कारोबार अद्यावधिक गरियो" else "Transaction updated"
                }
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "सुरक्षित गर्न सकिएन।" else "Could not save transaction."
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteTransaction(currentUserId, transactionId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "कारोबार हटाइयो" else "Transaction deleted"
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "हटाउन सकिएन।" else "Could not delete transaction."
            }
        }
    }

    fun addGoal(
        title: String,
        targetAmount: Double,
        initialSaved: Double,
        iconName: String,
        deadlineLabel: String,
        onComplete: () -> Unit,
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.addGoal(
                userId = currentUserId,
                title = title,
                targetAmount = targetAmount,
                initialSaved = initialSaved,
                iconName = iconName,
                deadlineLabel = deadlineLabel,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) "नयाँ बचत लक्ष्य बन्यो" else "Savings goal created"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "लक्ष्य बनाउन सकिएन।" else "Could not create goal."
            }
        }
    }

    fun updateGoal(
        goalId: String,
        title: String,
        targetAmount: Double,
        savedAmount: Double,
        iconName: String,
        deadlineLabel: String,
        onComplete: () -> Unit,
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.updateGoal(
                userId = currentUserId,
                goalId = goalId,
                title = title,
                targetAmount = targetAmount,
                savedAmount = savedAmount,
                iconName = iconName,
                deadlineLabel = deadlineLabel,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) "बचत लक्ष्य अद्यावधिक भयो" else "Savings goal updated"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "लक्ष्य अद्यावधिक गर्न सकिएन।" else "Could not update goal."
            }
        }
    }

    fun depositToGoal(
        goalId: String,
        amount: Double,
        recordAsExpense: Boolean,
        onComplete: () -> Unit,
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.depositToGoal(
                userId = currentUserId,
                goalId = goalId,
                depositAmount = amount,
                recordAsExpense = recordAsExpense,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) "बचत लक्ष्यमा जम्मा भयो!" else "Added to your Bachat goal!"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "जम्मा गर्न सकिएन।" else "Could not add deposit."
            }
        }
    }

    fun deleteGoal(goalId: String) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteGoal(currentUserId, goalId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "लक्ष्य हटाइयो" else "Goal removed"
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "लक्ष्य हटाउन सकिएन।" else "Could not remove goal."
            }
        }
    }

    fun updateProfile(fullName: String, monthlyBudget: Double, onComplete: () -> Unit) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.updateProfile(currentUserId, fullName, monthlyBudget)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "प्रोफाइल र बजेट अद्यावधिक भयो" else "Profile & budget updated"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "अद्यावधिक गर्न सकिएन।" else "Update failed."
            }
        }
    }

    fun addReminder(
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        onCreated: (ReminderEntity) -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.addReminder(
                userId = currentUserId,
                title = title,
                note = note,
                amount = amount,
                triggerAtMillis = triggerAtMillis,
                repeat = repeat,
                category = category,
            )
            result.onSuccess { created ->
                _statusMessage.value = if (isNepali) "रिमाइन्डर सेट गरियो" else "Reminder scheduled"
                onCreated(created)
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "रिमाइन्डर सुरक्षित गर्न सकिएन।" else "Could not save reminder."
            }
        }
    }

    fun updateReminder(
        reminderId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        active: Boolean,
        onUpdated: (ReminderEntity) -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.updateReminder(
                userId = currentUserId,
                reminderId = reminderId,
                title = title,
                note = note,
                amount = amount,
                triggerAtMillis = triggerAtMillis,
                repeat = repeat,
                category = category,
                active = active,
            )
            result.onSuccess { updated ->
                _statusMessage.value = if (isNepali) "रिमाइन्डर अद्यावधिक भयो" else "Reminder updated"
                onUpdated(updated)
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "रिमाइन्डर अद्यावधिक गर्न सकिएन।" else "Could not update reminder."
            }
        }
    }

    fun toggleReminder(
        reminder: ReminderEntity,
        active: Boolean,
        onUpdated: (ReminderEntity) -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.toggleReminder(currentUserId, reminder.id, active)
            result.onSuccess {
                onUpdated(reminder.copy(active = active))
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "रिमाइन्डर अद्यावधिक गर्न सकिएन।" else "Could not update reminder."
            }
        }
    }

    fun deleteReminder(
        reminderId: String,
        onDeleted: (String) -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteReminder(currentUserId, reminderId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "रिमाइन्डर हटाइयो" else "Reminder removed"
                onDeleted(reminderId)
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "रिमाइन्डर हटाउन सकिएन।" else "Could not remove reminder."
            }
        }
    }

    fun addUdharo(
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onComplete: () -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.addUdharo(
                userId = currentUserId,
                personName = personName,
                amount = amount,
                direction = direction,
                note = note,
                timestamp = timestamp,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) "उधारो हिसाब सुरक्षित भयो" else "Udharo entry saved"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "उधारो सुरक्षित गर्न सकिएन।" else "Could not save Udharo."
            }
        }
    }

    fun updateUdharo(
        udharoId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
        paidAmount: Double,
        settled: Boolean,
        loggedToLedger: Boolean,
        onComplete: () -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.updateUdharo(
                userId = currentUserId,
                udharoId = udharoId,
                personName = personName,
                amount = amount,
                direction = direction,
                note = note,
                timestamp = timestamp,
                paidAmount = paidAmount,
                settled = settled,
                loggedToLedger = loggedToLedger,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) "उधारो अद्यावधिक भयो" else "Udharo entry updated"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "उधारो अद्यावधिक गर्न सकिएन।" else "Could not update Udharo."
            }
        }
    }

    fun recordUdharoPartialPayment(
        udharo: UdharoEntity,
        paymentAmount: Double,
        recordInLedger: Boolean,
        onComplete: () -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.recordUdharoPartialPayment(
                userId = currentUserId,
                udharo = udharo,
                paymentAmount = paymentAmount,
                recordInLedger = recordInLedger,
            )
            result.onSuccess {
                val fullyPaid = (udharo.effectivePaidAmount + paymentAmount) >= udharo.amount - 0.005
                _statusMessage.value = when {
                    fullyPaid -> if (isNepali) "बाँकी रकम भुक्तानी गरी हिसाब फर्स्योट भयो" else "Final payment recorded — Udharo settled"
                    recordInLedger -> if (isNepali) "आंशिक भुक्तानी सुरक्षित गरी खातामा थपियो" else "Partial payment recorded in ledger"
                    else -> if (isNepali) "आंशिक भुक्तानी सुरक्षित गरियो" else "Partial payment recorded"
                }
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "भुक्तानी सुरक्षित गर्न सकिएन।" else "Could not record payment."
            }
        }
    }

    fun settleUdharo(
        udharo: UdharoEntity,
        settled: Boolean,
        recordInLedger: Boolean,
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.settleUdharo(
                userId = currentUserId,
                udharo = udharo,
                settled = settled,
                recordInLedger = recordInLedger,
            )
            result.onSuccess {
                _statusMessage.value = when {
                    settled && recordInLedger -> if (isNepali) "हिसाब फर्स्योट गरी खातामा थपियो" else "Settled and recorded in ledger"
                    settled -> if (isNepali) "उधारो फर्स्योट भयो" else "Marked as settled"
                    else -> if (isNepali) "उधारो पुनः सक्रिय गरियो" else "Marked as pending"
                }
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "अद्यावधिक गर्न सकिएन।" else "Could not update Udharo."
            }
        }
    }

    fun deleteUdharo(udharoId: String) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteUdharo(currentUserId, udharoId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "उधारो हटाइयो" else "Udharo removed"
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "उधारो हटाउन सकिएन।" else "Could not remove Udharo."
            }
        }
    }

    fun addSplitBillToUdharo(
        billTitle: String,
        totalBillAmount: Double,
        category: TransactionCategory,
        shares: List<SplitBillShare>,
        logExpenseInLedger: Boolean,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.addSplitBillToUdharo(
                userId = currentUserId,
                billTitle = billTitle,
                totalBillAmount = totalBillAmount,
                category = category,
                shares = shares,
                logExpenseInLedger = logExpenseInLedger,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) {
                    "बिल बाँडफाँड उधारोमा सुरक्षित गरियो"
                } else {
                    "Split bill saved to Udharo (${shares.size} entries)"
                }
                onComplete()
            }.onFailure { err ->
                val message = err.message
                    ?: if (isNepali) "बिल बाँडफाँड सुरक्षित गर्न सकिएन।" else "Could not split bill."
                _statusMessage.value = message
                onError(message)
            }
        }
    }

    fun saveRecurringItem(
        existingId: String? = null,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        dayOfMonth: Int,
        note: String,
        active: Boolean = true,
        lastLoggedMonthKey: String = "",
        onComplete: () -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.saveRecurringItem(
                userId = currentUserId,
                existingId = existingId,
                title = title,
                amount = amount,
                type = type,
                category = category,
                dayOfMonth = dayOfMonth,
                note = note,
                active = active,
                lastLoggedMonthKey = lastLoggedMonthKey,
            )
            result.onSuccess {
                _statusMessage.value = if (existingId.isNullOrBlank()) {
                    if (isNepali) "मासिक नियमित बिल/आम्दानी थपियो" else "Recurring item added"
                } else {
                    if (isNepali) "नियमित विवरण अद्यावधिक भयो" else "Recurring item updated"
                }
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "सुरक्षित गर्न सकिएन।" else "Could not save recurring item."
            }
        }
    }

    fun toggleRecurringItem(recurringId: String, active: Boolean) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.toggleRecurringItem(currentUserId, recurringId, active)
            result.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "अद्यावधिक गर्न सकिएन।" else "Could not update recurring item."
            }
        }
    }

    fun deleteRecurringItem(recurringId: String) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteRecurringItem(currentUserId, recurringId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "नियमित विवरण हटाइयो" else "Recurring item removed"
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "हटाउन सकिएन।" else "Could not remove recurring item."
            }
        }
    }

    fun logRecurringItemForCurrentMonth(item: RecurringItemEntity) {
        val state = uiState.value
        val isNepali = state.isNepaliMode
        val monthKey = state.currentMonthKey
        viewModelScope.launch {
            val result = repository.logRecurringItemForMonth(
                userId = currentUserId,
                item = item,
                monthKey = monthKey,
            )
            result.onSuccess {
                _statusMessage.value = if (isNepali) {
                    "${item.title} यो महिनाको खातामा दर्ता भयो"
                } else {
                    "Logged ${item.title} to this month's ledger"
                }
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "दर्ता गर्न सकिएन।" else "Could not log recurring item."
            }
        }
    }

    fun logAllDueRecurringItems() {
        val state = uiState.value
        val isNepali = state.isNepaliMode
        val monthKey = state.currentMonthKey
        val dueItems = state.recurringItems.filter { it.active && it.lastLoggedMonthKey != monthKey }
        if (dueItems.isEmpty()) return
        viewModelScope.launch {
            var successCount = 0
            dueItems.forEach { item ->
                val res = repository.logRecurringItemForMonth(
                    userId = currentUserId,
                    item = item,
                    monthKey = monthKey,
                )
                if (res.isSuccess) successCount++
            }
            _statusMessage.value = if (successCount > 0) {
                if (isNepali) {
                    "${NepaliCurrencyFormatter.toDevanagariDigits(successCount.toString(), true)} नियमित कारोबार खातामा दर्ता भयो"
                } else {
                    "Logged $successCount recurring items to ledger"
                }
            } else {
                if (isNepali) "नियमित कारोबार दर्ता गर्न सकिएन।" else "Could not log due items."
            }
        }
    }

    fun saveCategoryBudget(
        category: TransactionCategory,
        limitAmount: Double,
        onComplete: () -> Unit = {},
    ) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.saveCategoryBudget(currentUserId, category, limitAmount)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "वर्ग बजेट सुरक्षित भयो" else "Category budget saved"
                onComplete()
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "बजेट सुरक्षित गर्न सकिएन।" else "Could not save category budget."
            }
        }
    }

    fun deleteCategoryBudget(budgetId: String) {
        val isNepali = uiState.value.isNepaliMode
        viewModelScope.launch {
            val result = repository.deleteCategoryBudget(currentUserId, budgetId)
            result.onSuccess {
                _statusMessage.value = if (isNepali) "वर्ग बजेट हटाइयो" else "Category budget removed"
            }.onFailure { err ->
                _statusMessage.value = err.message
                    ?: if (isNepali) "बजेट हटाउन सकिएन।" else "Could not remove category budget."
            }
        }
    }

    private fun currentMonthWindow(useBsCalendar: Boolean, isNepaliMode: Boolean): MonthWindow {
        val now = System.currentTimeMillis()
        if (useBsCalendar) {
            val bsToday = BikramSambatCalendar.fromMillis(now)
            if (bsToday != null) {
                val bounds = BikramSambatCalendar.bsMonthBoundsMillis(bsToday.year, bsToday.month)
                if (bounds != null) {
                    return MonthWindow(
                        startMillis = bounds.first,
                        endMillis = bounds.second,
                        label = BikramSambatCalendar.formatBsMonthHeader(
                            BsMonthYear(bsToday.year, bsToday.month),
                            isNepaliMode,
                        ),
                        monthKey = "BS-${bsToday.year}-${bsToday.month.toString().padStart(2, '0')}",
                    )
                }
            }
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val year = cal.get(Calendar.YEAR)
        val monthIdx = cal.get(Calendar.MONTH)
        val end = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        val label = if (isNepaliMode) {
            val nepaliAdMonths = arrayOf(
                "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
                "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर",
            )
            "${nepaliAdMonths[monthIdx]} ${NepaliCurrencyFormatter.toDevanagariDigits(year.toString(), true)}"
        } else {
            SimpleDateFormat("MMMM yyyy", Locale.US).format(Date(start))
        }
        return MonthWindow(
            startMillis = start,
            endMillis = end,
            label = label,
            monthKey = "AD-$year-${(monthIdx + 1).toString().padStart(2, '0')}",
        )
    }

    suspend fun deleteAllAccountData(): Result<Unit> = repository.deleteAccountData(currentUserId)

    private fun buildAlerts(
        user: UserAccountEntity?,
        monthlyExpense: Double,
        monthlyIncome: Double,
        goals: List<SavingsGoalEntity>,
        topCategory: CategoryBreakdown?,
        categoryBudgetStatuses: List<CategoryBudgetStatus>,
        isNepaliMode: Boolean,
    ): List<FinancialAlert> {
        val list = mutableListOf<FinancialAlert>()
        val budget = user?.monthlyBudget ?: 45000.0
        val ratio = if (budget > 0.0) monthlyExpense / budget else 0.0
        val pctText = NepaliCurrencyFormatter.formatPercent((ratio * 100).toInt(), isNepaliMode)

        when {
            ratio >= 1.0 -> list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "मासिक बजेट नाघ्यो" else "Monthly Budget Exceeded",
                    message = if (isNepaliMode) {
                        "तपाईंले आफ्नो मासिक बजेटको $pctText प्रयोग गरिसक्नुभयो।"
                    } else {
                        "You have used $pctText of your monthly budget target."
                    },
                    isWarning = true,
                ),
            )
            ratio >= 0.75 -> list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "मासिक सीमा नजिक" else "Approaching Monthly Limit",
                    message = if (isNepaliMode) {
                        "तपाईंको मासिक खर्च योजनाको $pctText प्रयोग भइसकेको छ।"
                    } else {
                        "$pctText of your monthly spending plan is used so far."
                    },
                    isWarning = true,
                ),
            )
            else -> list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "बजेट सन्तुलित छ" else "Budget On Track",
                    message = if (isNepaliMode) {
                        "मासिक बजेटको $pctText मात्र प्रयोग भएको छ। उत्कृष्ट बानी!"
                    } else {
                        "You have used $pctText of your monthly budget. Great discipline!"
                    },
                    isWarning = false,
                ),
            )
        }

        val exceededCat = categoryBudgetStatuses.firstOrNull { it.ratio >= 0.85f }
        if (exceededCat != null) {
            val catName = com.example.util.KarobarStrings.categoryLabel(exceededCat.budget.transactionCategory, isNepaliMode)
            val catPct = NepaliCurrencyFormatter.formatPercent((exceededCat.ratio * 100).toInt(), isNepaliMode)
            val isOver = exceededCat.ratio >= 1.0f
            list.add(
                FinancialAlert(
                    title = if (isOver) {
                        if (isNepaliMode) "$catName बजेट नाघ्यो ($catPct)" else "$catName Budget Exceeded ($catPct)"
                    } else {
                        if (isNepaliMode) "$catName सीमा नजिक ($catPct)" else "$catName Near Limit ($catPct)"
                    },
                    message = if (isNepaliMode) {
                        "यो महिनाको $catName वर्गको सीमाको $catPct प्रयोग भइसकेको छ।"
                    } else {
                        "You have used $catPct of your monthly $catName category limit."
                    },
                    isWarning = true,
                ),
            )
        }

        if (monthlyIncome > 0.0) {
            val savingsRate = (((monthlyIncome - monthlyExpense) / monthlyIncome) * 100.0).toInt()
            val ratePct = NepaliCurrencyFormatter.formatPercent(savingsRate.coerceAtLeast(0), isNepaliMode)
            list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "बचत दर: $ratePct" else "Savings Rate: $ratePct",
                    message = if (isNepaliMode) {
                        if (savingsRate >= 25) "यो महिनाको बचत बानी निकै राम्रो छ — २५% भन्दा बढी बचत।"
                        else "मासिक आम्दानीको कम्तीमा २०–२५% बचत गर्ने लक्ष्य राख्नुहोस्।"
                    } else {
                        if (savingsRate >= 25) "Strong Bachat habit this month — keeping above 25% of income."
                        else "Aim to set aside at least 20–25% of monthly income toward your goals."
                    },
                    isWarning = savingsRate < 15,
                ),
            )
        }

        if (topCategory != null) {
            val catName = com.example.util.KarobarStrings.categoryLabel(topCategory.category, isNepaliMode)
            val sharePct = NepaliCurrencyFormatter.formatPercent((topCategory.share * 100).toInt(), isNepaliMode)
            list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "मुख्य खर्च: $catName" else "Top Expense: $catName",
                    message = if (isNepaliMode) {
                        "तपाईंको मासिक खर्चको $sharePct यस वर्गमा परेको छ।"
                    } else {
                        "Accounts for $sharePct of your spending in this period."
                    },
                    isWarning = false,
                ),
            )
        }

        val nearestGoal = goals.filter { it.progress < 1f }.maxByOrNull { it.progress }
        if (nearestGoal != null) {
            val goalPct = NepaliCurrencyFormatter.formatPercent((nearestGoal.progress * 100).toInt(), isNepaliMode)
            val goalTitle = com.example.util.KarobarStrings.displayTitle(nearestGoal.title, isNepaliMode)
            list.add(
                FinancialAlert(
                    title = if (isNepaliMode) "$goalTitle $goalPct पूरा" else "$goalTitle is $goalPct Funded",
                    message = if (isNepaliMode) {
                        "लक्ष्य पूरा गर्न नियमित सानो बचत जम्मा गर्दै जानुहोस्।"
                    } else {
                        "Keep adding small deposits to hit your ${nearestGoal.deadlineLabel} milestone."
                    },
                    isWarning = false,
                ),
            )
        }

        return list
    }

    private data class MonthWindow(
        val startMillis: Long,
        val endMillis: Long,
        val label: String,
        val monthKey: String,
    )

    private data class BaseDataBundle(
        val prefs: UserPreferencesState,
        val activeUser: UserAccountEntity,
        val transactions: List<TransactionEntity>,
        val goals: List<SavingsGoalEntity>,
        val reminders: List<ReminderEntity>,
    )

    private data class SecondaryDataBundle(
        val udharoEntries: List<UdharoEntity>,
        val recurringItems: List<RecurringItemEntity>,
        val categoryBudgets: List<CategoryBudgetEntity>,
    )

    private companion object {
        const val TAG = "KarobarVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
