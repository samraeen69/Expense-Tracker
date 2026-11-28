package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionCategory
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.categoryIcon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.viewmodel.FinancialAlert
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialType: TransactionType,
    existingTransaction: TransactionEntity?,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    useBsCalendar: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        note: String,
        timestamp: Long,
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onSplitBillClick: ((title: String, amountText: String, category: TransactionCategory) -> Unit)? = null,
) {
    val context = LocalContext.current
    var selectedType by remember(existingTransaction, initialType) {
        mutableStateOf(existingTransaction?.transactionType ?: initialType)
    }
    var selectedCategory by remember(existingTransaction, selectedType) {
        val initial = existingTransaction?.transactionCategory
        val defaultForType = TransactionCategory.forType(selectedType).first()
        mutableStateOf(
            if (initial != null && initial.defaultType == selectedType) initial else defaultForType,
        )
    }
    var title by remember(existingTransaction) { mutableStateOf(existingTransaction?.title ?: "") }
    var amountText by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "",
        )
    }
    var note by remember(existingTransaction) { mutableStateOf(existingTransaction?.note ?: "") }
    var selectedTimestamp by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickAmounts = if (selectedType == TransactionType.EXPENSE) {
        listOf(150, 500, 1000, 2500, 5000)
    } else {
        listOf(5000, 15000, 25000, 50000)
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
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = if (existingTransaction == null) {
                    if (selectedType == TransactionType.EXPENSE) {
                        KarobarStrings.text("Add Expense", "खर्च थप्नुहोस्", isNepaliMode)
                    } else {
                        KarobarStrings.text("Add Income", "आम्दानी थप्नुहोस्", isNepaliMode)
                    }
                } else {
                    KarobarStrings.text("Edit Transaction", "कारोबार सम्पादन", isNepaliMode)
                },
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
            )

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedType == TransactionType.EXPENSE,
                    onClick = {
                        selectedType = TransactionType.EXPENSE
                        selectedCategory = TransactionCategory.forType(TransactionType.EXPENSE).first()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text(
                        text = KarobarStrings.text("Expense", "खर्च", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
                SegmentedButton(
                    selected = selectedType == TransactionType.INCOME,
                    onClick = {
                        selectedType = TransactionType.INCOME
                        selectedCategory = TransactionCategory.forType(TransactionType.INCOME).first()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text(
                        text = KarobarStrings.text("Income", "आम्दानी", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { value ->
                    amountText = NepaliCurrencyFormatter.sanitizeDecimalInput(value)
                    validationError = null
                },
                label = { Text(KarobarStrings.text("Amount (Rs.)", "रकम (रु)", isNepaliMode)) },
                placeholder = { Text(if (isNepaliMode) "१०००" else "1000") },
                prefix = {
                    Text(
                        text = if (isNepaliMode) "रु " else "Rs. ",
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Banknote Denomination Chips (Rs. 150 / रु १५०, etc.)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                quickAmounts.forEach { preset ->
                    FilterChip(
                        selected = amountText == preset.toString(),
                        onClick = {
                            amountText = preset.toString()
                            validationError = null
                        },
                        label = {
                            Text(
                                text = NepaliCurrencyFormatter.formatRs(
                                    amount = preset.toDouble(),
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                ),
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                fontSize = 12.sp,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text(KarobarStrings.text("Title", "शीर्षक", isNepaliMode)) },
                placeholder = {
                    Text(
                        if (selectedType == TransactionType.EXPENSE) {
                            KarobarStrings.text("e.g., Chiya & Momo, Pathao", "जस्तै: चिया र म:म, पठाओ", isNepaliMode)
                        } else {
                            KarobarStrings.text("e.g., Monthly Salary, Freelance", "जस्तै: मासिक तलब, फ्रिलान्स", isNepaliMode)
                        },
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = KarobarStrings.text("Category", "वर्ग", isNepaliMode),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TransactionCategory.forType(selectedType).forEach { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = KarobarStrings.categoryLabel(category, isNepaliMode),
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                fontSize = 12.sp,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transaction Date Picker Row (Today / Yesterday / Calendar Picker with AD or BS display)
            Text(
                text = KarobarStrings.text("Date", "मिति", isNepaliMode),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            val formattedPickedDate = remember(selectedTimestamp, isNepaliMode, useBsCalendar) {
                NepaliCurrencyFormatter.formatDateLabel(
                    timestampMillis = selectedTimestamp,
                    isNepaliMode = isNepaliMode,
                    useBsCalendar = useBsCalendar,
                )
            }
            val nowCal = remember { Calendar.getInstance() }
            val pickedCal = remember(selectedTimestamp) {
                Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
            }
            val isPickedToday = nowCal.get(Calendar.YEAR) == pickedCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == pickedCal.get(Calendar.DAY_OF_YEAR)
            val yesterdayCal = remember { (Calendar.getInstance()).apply { add(Calendar.DAY_OF_YEAR, -1) } }
            val isPickedYesterday = yesterdayCal.get(Calendar.YEAR) == pickedCal.get(Calendar.YEAR) &&
                yesterdayCal.get(Calendar.DAY_OF_YEAR) == pickedCal.get(Calendar.DAY_OF_YEAR)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = isPickedToday,
                    onClick = { selectedTimestamp = System.currentTimeMillis() },
                    label = {
                        Text(
                            text = KarobarStrings.text("Today", "आज", isNepaliMode),
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            fontSize = 12.sp,
                        )
                    },
                    modifier = Modifier.testTag("tx_date_today_chip"),
                )
                FilterChip(
                    selected = isPickedYesterday,
                    onClick = {
                        selectedTimestamp = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, -1)
                        }.timeInMillis
                    },
                    label = {
                        Text(
                            text = KarobarStrings.text("Yesterday", "हिजो", isNepaliMode),
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            fontSize = 12.sp,
                        )
                    },
                    modifier = Modifier.testTag("tx_date_yesterday_chip"),
                )
                FilterChip(
                    selected = !isPickedToday && !isPickedYesterday,
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = selectedTimestamp }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val updated = Calendar.getInstance().apply {
                                    timeInMillis = selectedTimestamp
                                    set(Calendar.YEAR, y)
                                    set(Calendar.MONTH, m)
                                    set(Calendar.DAY_OF_MONTH, d)
                                }
                                selectedTimestamp = updated.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                    },
                    label = {
                        Text(
                            text = formattedPickedDate,
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            fontSize = 12.sp,
                        )
                    },
                    modifier = Modifier.testTag("tx_date_picker_chip"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(KarobarStrings.text("Note (Optional)", "टिप्पणी (ऐच्छिक)", isNepaliMode)) },
                placeholder = { Text(KarobarStrings.text("Add a short memo...", "छोटो नोट लेख्नुहोस्...", isNepaliMode)) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (!validationError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (existingTransaction == null && selectedType == TransactionType.EXPENSE && onSplitBillClick != null) {
                OutlinedButton(
                    onClick = {
                        onSplitBillClick(title.trim(), amountText.trim(), selectedCategory)
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("tx_split_bill_shortcut"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = KarobarStrings.text("Split Bill to Udharo", "बिल बाँडेर उधारोमा राख्नुहोस्", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existingTransaction != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("tx_delete_button"),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = KarobarStrings.text("Delete transaction", "कारोबार हटाउनुहोस्", isNepaliMode),
                        )
                    }
                }

                Button(
                    onClick = {
                        val parsedAmount = amountText.toDoubleOrNull()
                        val resolvedTitle = title.trim().ifBlank {
                            KarobarStrings.categoryLabel(selectedCategory, isNepaliMode)
                        }
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            validationError = KarobarStrings.text(
                                "Please enter an amount greater than Rs. 0.",
                                "कृपया रु ० भन्दा बढी रकम प्रविष्ट गर्नुहोस्।",
                                isNepaliMode,
                            )
                        } else {
                            onSave(
                                existingTransaction?.id,
                                resolvedTitle,
                                parsedAmount,
                                selectedType,
                                selectedCategory,
                                note,
                                selectedTimestamp,
                            )
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("tx_save_button"),
                ) {
                    Text(
                        text = if (existingTransaction == null) {
                            KarobarStrings.text("Save Entry", "सुरक्षित गर्नुहोस्", isNepaliMode)
                        } else {
                            KarobarStrings.text("Update Entry", "अद्यावधिक गर्नुहोस्", isNepaliMode)
                        },
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && existingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = KarobarStrings.text("Delete Transaction?", "कारोबार हटाउने?", isNepaliMode),
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Delete \"${existingTransaction.title}\"? This action cannot be undone.",
                        "\"${existingTransaction.title}\" हटाउने? यो कार्य पूर्ववत गर्न सकिँदैन।",
                        isNepaliMode,
                    ),
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingTransaction.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(
                        text = KarobarStrings.text("Delete", "हटाउनुहोस्", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsInsightsSheet(
    alerts: List<FinancialAlert>,
    isNepaliMode: Boolean,
    onDismiss: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = KarobarStrings.text("Karobar Alerts and Pulse", "कारोबार सूचना र स्थिति", isNepaliMode),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
            )
            Spacer(modifier = Modifier.height(14.dp))

            alerts.forEach { alert ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = if (alert.isWarning) karobarColors.expenseRedSoft else karobarColors.incomeGreenSoft,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (alert.isWarning) karobarColors.expenseRed.copy(alpha = 0.16f)
                                    else karobarColors.incomeGreen.copy(alpha = 0.16f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (alert.isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = if (alert.isWarning) karobarColors.expenseRed else karobarColors.incomeGreen,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = alert.message,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAnalyticsSheet(
    uiState: KarobarUiState,
    onDismiss: () -> Unit,
    onOpenFullLedger: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    var showAllTime by remember { mutableStateOf(false) }

    val displayedIncome = if (showAllTime) uiState.totalIncome else uiState.monthlyIncome
    val displayedExpense = if (showAllTime) uiState.totalExpense else uiState.monthlyExpense
    val displayedBreakdown = if (showAllTime) uiState.expenseByCategory else uiState.monthlyExpenseByCategory

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("quick_analytics_sheet"),
        ) {
            Text(
                text = KarobarStrings.text("Spending Analytics", "खर्च विश्लेषण", isNepali),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
            )
            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_period_toggle"),
            ) {
                SegmentedButton(
                    selected = !showAllTime,
                    onClick = { showAllTime = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text(
                        text = uiState.currentMonthLabel.ifBlank {
                            KarobarStrings.text("This Month", "यो महिना", isNepali)
                        },
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        maxLines = 1,
                    )
                }
                SegmentedButton(
                    selected = showAllTime,
                    onClick = { showAllTime = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text(
                        text = KarobarStrings.text("All Time", "सम्पूर्ण समय", isNepali),
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = karobarColors.incomeGreenSoft,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (showAllTime) {
                                KarobarStrings.text("Total Income", "कुल आम्दानी", isNepali)
                            } else {
                                KarobarStrings.text("Monthly Income", "मासिक आम्दानी", isNepali)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = karobarColors.incomeGreen,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.isBalanceHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = displayedIncome,
                                    useNepaliGrouping = uiState.useNepaliNumbering,
                                    isNepaliMode = isNepali,
                                )
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            color = karobarColors.incomeGreen,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = karobarColors.expenseRedSoft,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (showAllTime) {
                                KarobarStrings.text("Total Expense", "कुल खर्च", isNepali)
                            } else {
                                KarobarStrings.text("Monthly Expense", "मासिक खर्च", isNepali)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = karobarColors.expenseRed,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (uiState.isBalanceHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = displayedExpense,
                                    useNepaliGrouping = uiState.useNepaliNumbering,
                                    isNepaliMode = isNepali,
                                )
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            color = karobarColors.expenseRed,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (displayedBreakdown.isEmpty()) {
                Text(
                    text = KarobarStrings.text(
                        if (showAllTime) "Add expenses to see your category spending breakdown."
                        else "No expenses recorded in this month yet. Switch to All Time or add an expense.",
                        if (showAllTime) "वर्ग अनुसार खर्च विवरण हेर्न खर्च थप्नुहोस्।"
                        else "यो महिनामा अहिलेसम्म खर्च दर्ता भएको छैन। सम्पूर्ण समय हेर्नुहोस् वा खर्च थप्नुहोस्।",
                        isNepali,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                CategoryAnalyticsCard(
                    breakdown = displayedBreakdown,
                    totalExpense = displayedExpense,
                    isHidden = uiState.isBalanceHidden,
                    useNepaliNumbering = uiState.useNepaliNumbering,
                    isNepaliMode = isNepali,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onOpenFullLedger,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = KarobarStrings.text("Open Full Ledger", "पूर्ण हिसाब खोल्नुहोस्", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
