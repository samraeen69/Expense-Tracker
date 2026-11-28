package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RecurringItemEntity
import com.example.data.TransactionCategory
import com.example.data.TransactionType
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import java.util.Locale

private data class NepaliRecurringPreset(
    val titleEn: String,
    val titleNe: String,
    val defaultAmount: String,
    val type: TransactionType,
    val category: TransactionCategory,
    val dayOfMonth: Int,
)

private val nepaliRecurringPresets = listOf(
    NepaliRecurringPreset("Room Rent", "कोठा भाडा", "15000", TransactionType.EXPENSE, TransactionCategory.RENT, 1),
    NepaliRecurringPreset("WorldLink Fiber", "वर्ल्डलिंक इन्टरनेट", "1650", TransactionType.EXPENSE, TransactionCategory.RENT, 5),
    NepaliRecurringPreset("NEA Electricity", "बिजुली बिल (NEA)", "1200", TransactionType.EXPENSE, TransactionCategory.RENT, 10),
    NepaliRecurringPreset("Monthly Salary", "मासिक तलब", "50000", TransactionType.INCOME, TransactionCategory.SALARY, 1),
    NepaliRecurringPreset("Drinking Water", "खानेपानी / जार", "800", TransactionType.EXPENSE, TransactionCategory.GROCERIES, 15),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecurringBillsSheet(
    uiState: KarobarUiState,
    onSaveRecurring: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        dayOfMonth: Int,
        note: String,
        active: Boolean,
        lastLoggedMonthKey: String,
    ) -> Unit,
    onToggleRecurring: (recurringId: String, active: Boolean) -> Unit,
    onDeleteRecurring: (recurringId: String) -> Unit,
    onLogRecurringItem: (RecurringItemEntity) -> Unit,
    onLogAllDue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode

    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RecurringItemEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.RENT) }
    var dayText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var itemPendingDelete by remember { mutableStateOf<RecurringItemEntity?>(null) }

    val availableCategories = remember(selectedType) { TransactionCategory.forType(selectedType) }
    val dueItems = remember(uiState.recurringItems, uiState.currentMonthKey) {
        uiState.recurringItems.filter { it.active && it.lastLoggedMonthKey != uiState.currentMonthKey }
    }

    fun startNew() {
        editingItem = null
        title = ""
        amountText = ""
        selectedType = TransactionType.EXPENSE
        selectedCategory = TransactionCategory.RENT
        dayText = "1"
        note = ""
        errorText = null
        showEditor = true
    }

    fun startEdit(item: RecurringItemEntity) {
        editingItem = item
        title = item.title
        amountText = if (item.amount % 1.0 == 0.0) item.amount.toLong().toString()
        else String.format(Locale.US, "%.2f", item.amount)
        selectedType = item.transactionType
        selectedCategory = item.transactionCategory
        dayText = item.dayOfMonth.toString()
        note = item.note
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
                .testTag("recurring_bills_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = KarobarStrings.text("Recurring Bills and Income", "मासिक नियमित बिल र आम्दानी", isNepali),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = uiState.currentMonthLabel.ifBlank {
                            KarobarStrings.text("Log monthly bills in one tap", "मासिक बिल एकै क्लिकमा दर्ता गर्नुहोस्", isNepali)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!showEditor) {
                    Button(
                        onClick = ::startNew,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("recurring_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(KarobarStrings.text("Add", "थप्नुहोस्", isNepali), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (dueItems.isNotEmpty() && !showEditor) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val dueCountStr = NepaliCurrencyFormatter.toDevanagariDigits(dueItems.size.toString(), isNepali)
                        Text(
                            text = KarobarStrings.text(
                                "$dueCountStr item(s) due this month",
                                "यो महिना $dueCountStr नियमित कारोबार बाँकी छ",
                                isNepali,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onLogAllDue,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("recurring_log_all_due_button"),
                        ) {
                            Text(
                                text = KarobarStrings.text("Log All Due", "सबै दर्ता", isNepali),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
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
                            text = if (editingItem == null) {
                                KarobarStrings.text("New Recurring Template", "नयाँ मासिक नियमित विवरण", isNepali)
                            } else {
                                KarobarStrings.text("Edit Recurring Template", "नियमित विवरण सम्पादन", isNepali)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        )

                        if (editingItem == null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = KarobarStrings.text("Nepali Quick Presets", "छिटो टेम्प्लेट", isNepali),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                nepaliRecurringPresets.forEach { preset ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            title = if (isNepali) preset.titleNe else preset.titleEn
                                            amountText = preset.defaultAmount
                                            selectedType = preset.type
                                            selectedCategory = preset.category
                                            dayText = preset.dayOfMonth.toString()
                                            errorText = null
                                        },
                                        label = {
                                            Text(
                                                text = if (isNepali) preset.titleNe else preset.titleEn,
                                                fontSize = 12.sp,
                                                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedType == TransactionType.EXPENSE,
                                onClick = {
                                    selectedType = TransactionType.EXPENSE
                                    if (selectedCategory.defaultType != TransactionType.EXPENSE) {
                                        selectedCategory = TransactionCategory.RENT
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                            ) {
                                Text(KarobarStrings.text("Monthly Bill", "मासिक बिल", isNepali))
                            }
                            SegmentedButton(
                                selected = selectedType == TransactionType.INCOME,
                                onClick = {
                                    selectedType = TransactionType.INCOME
                                    if (selectedCategory.defaultType != TransactionType.INCOME) {
                                        selectedCategory = TransactionCategory.SALARY
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                            ) {
                                Text(KarobarStrings.text("Regular Income", "नियमित आम्दानी", isNepali))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                errorText = null
                            },
                            label = { Text(KarobarStrings.text("Title", "शीर्षक", isNepali)) },
                            placeholder = { Text("e.g., Room Rent, WorldLink Fiber") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recurring_title_input"),
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = {
                                    amountText = NepaliCurrencyFormatter.sanitizeDecimalInput(it)
                                    errorText = null
                                },
                                label = { Text(KarobarStrings.text("Amount (Rs.)", "रकम (रु)", isNepali)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("recurring_amount_input"),
                            )
                            OutlinedTextField(
                                value = dayText,
                                onValueChange = { raw ->
                                    dayText = raw.filter { it.isDigit() }.take(2)
                                    errorText = null
                                },
                                label = { Text(KarobarStrings.text("Day (1-31)", "गते/दिन", isNepali)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = KarobarStrings.text("Category", "वर्ग", isNepali),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            availableCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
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

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(KarobarStrings.text("Note (optional)", "नोट (ऐच्छिक)", isNepali)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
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
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    val cleanTitle = title.trim()
                                    val amt = amountText.toDoubleOrNull()
                                    val day = (dayText.toIntOrNull() ?: 1).coerceIn(1, 31)
                                    when {
                                        cleanTitle.isEmpty() -> {
                                            errorText = KarobarStrings.text("Enter a title.", "शीर्षक लेख्नुहोस्।", isNepali)
                                        }
                                        amt == null || amt <= 0.0 -> {
                                            errorText = KarobarStrings.text("Enter a valid amount.", "सही रकम लेख्नुहोस्।", isNepali)
                                        }
                                        else -> {
                                            onSaveRecurring(
                                                editingItem?.id,
                                                cleanTitle,
                                                amt,
                                                selectedType,
                                                selectedCategory,
                                                day,
                                                note.trim(),
                                                editingItem?.active ?: true,
                                                editingItem?.lastLoggedMonthKey.orEmpty(),
                                            )
                                            showEditor = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("recurring_save_button"),
                            ) {
                                Text(KarobarStrings.text("Save", "सुरक्षित", isNepali), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.recurringItems.isEmpty()) {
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
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text("No recurring bills or income", "कुनै मासिक नियमित विवरण छैन", isNepali),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Save Room Rent, WorldLink, NEA Electricity, or Monthly Salary once and log them every month with one tap.",
                                "कोठा भाडा, इन्टरनेट, बिजुली वा तलब एकपटक राख्नुहोस् र हरेक महिना एकै क्लिकमा खातामा दर्ता गर्नुहोस्।",
                                isNepali,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.recurringItems.forEach { item ->
                        val isLoggedThisMonth = item.lastLoggedMonthKey == uiState.currentMonthKey
                        RecurringItemCard(
                            item = item,
                            isLoggedThisMonth = isLoggedThisMonth,
                            isNepali = isNepali,
                            isBalanceHidden = uiState.isBalanceHidden,
                            useNepaliNumbering = uiState.useNepaliNumbering,
                            onToggle = { active -> onToggleRecurring(item.id, active) },
                            onLogNow = { onLogRecurringItem(item) },
                            onEdit = { startEdit(item) },
                            onDelete = { itemPendingDelete = item },
                        )
                    }
                }
            }
        }
    }

    val pendingDelete = itemPendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = {
                Text(
                    KarobarStrings.text("Delete recurring item?", "नियमित विवरण हटाउने?", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                )
            },
            text = {
                Text(
                    KarobarStrings.text(
                        "Remove \"${pendingDelete.title}\"? Previously logged transactions remain in your ledger.",
                        "\"${pendingDelete.title}\" हटाउने? पहिले दर्ता भएका कारोबार सुरक्षित रहनेछन्।",
                        isNepali,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecurring(pendingDelete.id)
                        itemPendingDelete = null
                    },
                ) {
                    Text(
                        KarobarStrings.text("Delete", "हटाउनुहोस्", isNepali),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(KarobarStrings.text("Cancel", "रद्द", isNepali))
                }
            },
        )
    }
}

@Composable
private fun RecurringItemCard(
    item: RecurringItemEntity,
    isLoggedThisMonth: Boolean,
    isNepali: Boolean,
    isBalanceHidden: Boolean,
    useNepaliNumbering: Boolean,
    onToggle: (Boolean) -> Unit,
    onLogNow: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val cat = item.transactionCategory
    val catColor = categoryColor(cat)
    val isIncome = item.transactionType == TransactionType.INCOME
    val amountColor = if (isIncome) karobarColors.incomeGreen else karobarColors.expenseRed
    val dayStr = NepaliCurrencyFormatter.toDevanagariDigits(item.dayOfMonth.toString(), isNepali)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.banknoteCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                    modifier = Modifier.size(42.dp),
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
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${KarobarStrings.categoryLabel(cat, isNepali)}  •  ${
                            KarobarStrings.text("Day $dayStr", "$dayStr गते/दिन", isNepali)
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = if (isBalanceHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                    } else {
                        val prefix = if (isIncome) "+" else "-"
                        "$prefix${NepaliCurrencyFormatter.formatRs(item.amount, useNepaliNumbering, isNepaliMode = isNepali)}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLoggedThisMonth) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = karobarColors.incomeGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = KarobarStrings.text("Logged this month", "यो महिना दर्ता भयो", isNepali),
                            style = MaterialTheme.typography.labelMedium,
                            color = karobarColors.incomeGreen,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    Button(
                        onClick = onLogNow,
                        enabled = item.active,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = KarobarStrings.text("Log This Month", "यो महिना दर्ता", isNepali),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = item.active, onCheckedChange = onToggle)
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = KarobarStrings.text("Edit recurring item", "सम्पादन", isNepali),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = KarobarStrings.text("Delete recurring item", "हटाउनुहोस्", isNepali),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
