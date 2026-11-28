package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryBudgetEntity
import com.example.data.TransactionCategory
import com.example.data.TransactionType
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.viewmodel.CategoryBudgetStatus
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryBudgetsSheet(
    uiState: KarobarUiState,
    onSaveBudget: (category: TransactionCategory, limitAmount: Double) -> Unit,
    onDeleteBudget: (budgetId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    val expenseCategories = remember { TransactionCategory.forType(TransactionType.EXPENSE) }

    var showEditor by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.FOOD) }
    var limitText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var budgetPendingDelete by remember { mutableStateOf<CategoryBudgetEntity?>(null) }

    fun openEditorFor(cat: TransactionCategory, existingLimit: Double?) {
        selectedCategory = cat
        limitText = if (existingLimit != null && existingLimit > 0.0) {
            if (existingLimit % 1.0 == 0.0) existingLimit.toLong().toString()
            else String.format(Locale.US, "%.2f", existingLimit)
        } else {
            ""
        }
        errorText = null
        showEditor = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("category_budgets_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = KarobarStrings.text("Category Budgets", "वर्ग अनुसार बजेट", isNepali),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = uiState.currentMonthLabel.ifBlank {
                            KarobarStrings.text("Monthly spending caps", "मासिक खर्च सीमा", isNepali)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!showEditor) {
                    Button(
                        onClick = {
                            val budgetedCats = uiState.categoryBudgets.map { it.transactionCategory }.toSet()
                            val nextCat = expenseCategories.firstOrNull { it !in budgetedCats } ?: TransactionCategory.FOOD
                            val existing = uiState.categoryBudgets.firstOrNull { it.transactionCategory == nextCat }
                            openEditorFor(nextCat, existing?.limitAmount)
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("category_budget_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = KarobarStrings.text("Set Limit", "सीमा सेट", isNepali),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (showEditor) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = KarobarStrings.text("Choose Expense Category", "खर्च वर्ग छान्नुहोस्", isNepali),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            expenseCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = cat
                                        val existing = uiState.categoryBudgets.firstOrNull { it.transactionCategory == cat }
                                        if (existing != null) {
                                            limitText = if (existing.limitAmount % 1.0 == 0.0) {
                                                existing.limitAmount.toLong().toString()
                                            } else {
                                                String.format(Locale.US, "%.2f", existing.limitAmount)
                                            }
                                        }
                                        errorText = null
                                    },
                                    label = {
                                        Text(
                                            text = KarobarStrings.categoryLabel(cat, isNepali),
                                            fontSize = 12.sp,
                                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = limitText,
                            onValueChange = {
                                limitText = NepaliCurrencyFormatter.sanitizeDecimalInput(it)
                                errorText = null
                            },
                            label = {
                                Text(
                                    KarobarStrings.text(
                                        "Monthly Limit (Rs.)",
                                        "मासिक सीमा (रु)",
                                        isNepali,
                                    ),
                                )
                            },
                            placeholder = { Text("e.g., 12000") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("category_budget_amount_input"),
                        )

                        if (!errorText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorText.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showEditor = false },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text(KarobarStrings.text("Cancel", "रद्द", isNepali))
                            }
                            Button(
                                onClick = {
                                    val parsed = limitText.toDoubleOrNull()
                                    if (parsed == null || parsed <= 0.0) {
                                        errorText = KarobarStrings.text(
                                            "Enter a valid monthly limit greater than Rs. 0.",
                                            "कृपया रु ० भन्दा बढीको सीमा राख्नुहोस्।",
                                            isNepali,
                                        )
                                    } else {
                                        onSaveBudget(selectedCategory, parsed)
                                        showEditor = false
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("category_budget_save_button"),
                            ) {
                                Text(
                                    KarobarStrings.text("Save Cap", "सीमा सुरक्षित", isNepali),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (uiState.categoryBudgetStatuses.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = karobarColors.banknoteCard,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PieChartOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text(
                                "No category budgets yet",
                                "अहिलेसम्म कुनै वर्ग बजेट छैन",
                                isNepali,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Set monthly caps for Food, Transport, Rent, or Shopping to get automatic alerts.",
                                "खाना, यातायात, भाडा वा किनमेलको मासिक सीमा तोक्नुहोस् र तुरुन्तै सूचना पाउनुहोस्।",
                                isNepali,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.categoryBudgetStatuses.forEach { status ->
                        CategoryBudgetRow(
                            status = status,
                            isNepali = isNepali,
                            isBalanceHidden = uiState.isBalanceHidden,
                            useNepaliNumbering = uiState.useNepaliNumbering,
                            onEdit = { openEditorFor(status.budget.transactionCategory, status.budget.limitAmount) },
                            onDelete = { budgetPendingDelete = status.budget },
                        )
                    }
                }
            }
        }
    }

    val pendingDelete = budgetPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { budgetPendingDelete = null },
            title = {
                Text(
                    KarobarStrings.text("Remove category budget?", "वर्ग बजेट हटाउने?", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                )
            },
            text = {
                val catName = KarobarStrings.categoryLabel(pendingDelete.transactionCategory, isNepali)
                Text(
                    KarobarStrings.text(
                        "Remove the monthly cap for $catName? Your transactions will not be affected.",
                        "$catName को मासिक बजेट सीमा हटाउने? तपाईंका कारोबार सुरक्षित रहनेछन्।",
                        isNepali,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(pendingDelete.id)
                        budgetPendingDelete = null
                    },
                ) {
                    Text(
                        KarobarStrings.text("Remove", "हटाउनुहोस्", isNepali),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { budgetPendingDelete = null }) {
                    Text(KarobarStrings.text("Cancel", "रद्द", isNepali))
                }
            },
        )
    }
}

@Composable
private fun CategoryBudgetRow(
    status: CategoryBudgetStatus,
    isNepali: Boolean,
    isBalanceHidden: Boolean,
    useNepaliNumbering: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val cat = status.budget.transactionCategory
    val catColor = categoryColor(cat)
    val progressColor = when {
        status.ratio >= 1.0f -> karobarColors.expenseRed
        status.ratio >= 0.8f -> karobarColors.brassGold
        else -> karobarColors.incomeGreen
    }
    val pctText = NepaliCurrencyFormatter.formatPercent((status.ratio * 100).toInt(), isNepali)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.banknoteCard,
        border = BorderStroke(
            1.dp,
            if (status.ratio >= 1.0f) karobarColors.expenseRed.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = catColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon(cat),
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = KarobarStrings.categoryLabel(cat, isNepali),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                    )
                    val spentStr = if (isBalanceHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(status.spent, useNepaliNumbering, isNepaliMode = isNepali)
                    }
                    val limitStr = if (isBalanceHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(status.budget.limitAmount, useNepaliNumbering, isNepaliMode = isNepali)
                    }
                    Text(
                        text = "$spentStr / $limitStr ($pctText)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        color = progressColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = KarobarStrings.text("Edit category budget", "वर्ग बजेट सम्पादन", isNepali),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = KarobarStrings.text("Remove category budget", "वर्ग बजेट हटाउनुहोस्", isNepali),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { status.ratio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}
