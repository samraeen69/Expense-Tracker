package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType {
    INCOME,
    EXPENSE,
}

enum class TransactionCategory(
    val displayName: String,
    val defaultType: TransactionType,
) {
    FOOD("Food & Chiya", TransactionType.EXPENSE),
    GROCERIES("Groceries", TransactionType.EXPENSE),
    TRANSPORT("Transport", TransactionType.EXPENSE),
    RENT("Rent & Bills", TransactionType.EXPENSE),
    SHOPPING("Shopping", TransactionType.EXPENSE),
    HEALTH("Health", TransactionType.EXPENSE),
    EDUCATION("Education", TransactionType.EXPENSE),
    ENTERTAINMENT("Leisure", TransactionType.EXPENSE),
    SAVINGS_TRANSFER("Goal Deposit", TransactionType.EXPENSE),
    OTHER_EXPENSE("Other", TransactionType.EXPENSE),

    SALARY("Salary", TransactionType.INCOME),
    FREELANCE("Freelance", TransactionType.INCOME),
    BUSINESS("Business", TransactionType.INCOME),
    REMITTANCE("Remittance", TransactionType.INCOME),
    INVESTMENT("Returns", TransactionType.INCOME),
    GIFT("Gift / Bonus", TransactionType.INCOME),
    OPENING_BALANCE("Opening Balance", TransactionType.INCOME);

    companion object {
        fun fromName(raw: String, fallbackType: TransactionType = TransactionType.EXPENSE): TransactionCategory {
            return entries.firstOrNull { it.name == raw }
                ?: if (fallbackType == TransactionType.INCOME) SALARY else OTHER_EXPENSE
        }

        fun forType(type: TransactionType): List<TransactionCategory> {
            return entries.filter { it.defaultType == type && it != OPENING_BALANCE }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccountEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val photoUrl: String? = null,
    val monthlyBudget: Double = 45000.0,
    val seededStarterData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TransactionEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = TransactionCategory.OTHER_EXPENSE.name,
    val note: String = "",
    val timestamp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val transactionType: TransactionType
        get() = TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE

    @get:Exclude
    val transactionCategory: TransactionCategory
        get() = TransactionCategory.fromName(category, transactionType)
}

@Keep
@IgnoreExtraProperties
data class SavingsGoalEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val iconName: String = "mountain",
    val deadlineLabel: String = "This Year",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val progress: Float
        get() = if (targetAmount <= 0.0) 0f else (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
}

enum class ReminderRepeat(val enLabel: String, val neLabel: String) {
    ONCE("Once", "एक पटक"),
    DAILY("Daily", "दैनिक"),
    WEEKLY("Weekly", "साप्ताहिक"),
    MONTHLY("Monthly", "मासिक");

    companion object {
        fun fromName(raw: String): ReminderRepeat =
            entries.firstOrNull { it.name == raw } ?: ONCE
    }
}

enum class ReminderCategory(val enLabel: String, val neLabel: String) {
    SAVINGS("Savings", "बचत"),
    BILL("Bill / Rent", "बिल / भाडा"),
    BUDGET("Budget Check", "बजेट जाँच"),
    GENERAL("Task", "काम");

    companion object {
        fun fromName(raw: String): ReminderCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class ReminderEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String = "",
    val amount: Double = 0.0,
    val triggerAtMillis: Long = 0L,
    val repeatInterval: String = ReminderRepeat.ONCE.name,
    val category: String = ReminderCategory.SAVINGS.name,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val repeat: ReminderRepeat
        get() = ReminderRepeat.fromName(repeatInterval)

    @get:Exclude
    val reminderCategory: ReminderCategory
        get() = ReminderCategory.fromName(category)
}

enum class UdharoDirection(val enLabel: String, val neLabel: String) {
    LENT("To Receive", "लिनुपर्ने"),
    BORROWED("To Pay", "दिनुपर्ने");

    companion object {
        fun fromName(raw: String): UdharoDirection =
            entries.firstOrNull { it.name == raw } ?: LENT
    }
}

@Keep
@IgnoreExtraProperties
data class UdharoEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val amount: Double = 0.0,
    val direction: String = UdharoDirection.LENT.name,
    val note: String = "",
    val timestamp: Long = 0L,
    val settled: Boolean = false,
    val paidAmount: Double = 0.0,
    val loggedToLedger: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val udharoDirection: UdharoDirection
        get() = UdharoDirection.fromName(direction)

    @get:Exclude
    val effectivePaidAmount: Double
        get() = if (settled) amount else paidAmount.coerceIn(0.0, amount.coerceAtLeast(0.0))

    @get:Exclude
    val remainingAmount: Double
        get() = if (settled) 0.0 else (amount - effectivePaidAmount).coerceAtLeast(0.0)

    @get:Exclude
    val repaymentProgress: Float
        get() = if (amount <= 0.0) 0f else (effectivePaidAmount / amount).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class RecurringItemEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = TransactionType.EXPENSE.name,
    val category: String = TransactionCategory.RENT.name,
    val dayOfMonth: Int = 1,
    val note: String = "",
    val active: Boolean = true,
    val lastLoggedMonthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val transactionType: TransactionType
        get() = TransactionType.entries.firstOrNull { it.name == type } ?: TransactionType.EXPENSE

    @get:Exclude
    val transactionCategory: TransactionCategory
        get() = TransactionCategory.fromName(category, transactionType)
}

@Keep
@IgnoreExtraProperties
data class CategoryBudgetEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = TransactionCategory.FOOD.name,
    val limitAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val transactionCategory: TransactionCategory
        get() = TransactionCategory.fromName(category, TransactionType.EXPENSE)
}

data class SplitBillShare(
    val personName: String,
    val shareAmount: Double,
)

@Keep
@IgnoreExtraProperties
data class FeedbackEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val helpfulness: String = "HELPFUL",
    val category: String = "IDEA",
    val message: String = "",
    val email: String = "",
    val appVersion: String = "1.0",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

