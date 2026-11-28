package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.SplitBillShare
import com.example.data.TransactionCategory
import com.example.data.TransactionType
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import kotlin.math.roundToLong

private data class FriendShareRowState(
    val id: Int,
    val name: String,
    val customAmount: String = "",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SplitBillSheet(
    initialTitle: String = "",
    initialAmount: String = "",
    initialCategory: TransactionCategory = TransactionCategory.FOOD,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    onSaveSplitBill: (
        billTitle: String,
        totalBillAmount: Double,
        category: TransactionCategory,
        shares: List<SplitBillShare>,
        logExpenseInLedger: Boolean,
        onError: (String) -> Unit,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val expenseCategories = remember { TransactionCategory.forType(TransactionType.EXPENSE) }

    var billTitle by remember(initialTitle) { mutableStateOf(initialTitle) }
    var totalAmountText by remember(initialAmount) { mutableStateOf(initialAmount) }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var isEqualSplit by remember { mutableStateOf(true) }
    var includeMyself by remember { mutableStateOf(true) }
    var logExpenseInLedger by remember { mutableStateOf(true) }
    var nextRowId by remember { mutableStateOf(2) }
    val friendRows = remember {
        mutableStateListOf(
            FriendShareRowState(id = 0, name = ""),
            FriendShareRowState(id = 1, name = ""),
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val totalAmount = totalAmountText.toDoubleOrNull() ?: 0.0
    val namedFriendsCount = friendRows.count { it.name.trim().isNotEmpty() }.coerceAtLeast(1)
    val equalDivisor = namedFriendsCount + if (includeMyself) 1 else 0
    val perPersonEqual = if (totalAmount > 0.0 && equalDivisor > 0) {
        ((totalAmount / equalDivisor) * 100.0).roundToLong() / 100.0
    } else 0.0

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
                .testTag("split_bill_sheet"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = KarobarStrings.text("Split Bill to Udharo", "बिल बाँडेर उधारोमा राख्नुहोस्", isNepaliMode),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = KarobarStrings.text(
                            "Create To-Receive Udharo entries for each friend in one tap",
                            "साथीहरूको भाग सिधै उधारो (लिनुपर्ने) मा एकैपटक राख्नुहोस्",
                            isNepaliMode,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = billTitle,
                onValueChange = {
                    billTitle = it
                    errorText = null
                },
                label = { Text(KarobarStrings.text("Bill Title", "बिलको शीर्षक", isNepaliMode)) },
                placeholder = { Text("e.g., Thamel Dinner, Pokhara Bus") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_bill_title_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = totalAmountText,
                onValueChange = {
                    totalAmountText = NepaliCurrencyFormatter.sanitizeDecimalInput(it)
                    errorText = null
                },
                label = { Text(KarobarStrings.text("Total Bill Amount (Rs.)", "कुल बिल रकम (रु)", isNepaliMode)) },
                placeholder = { Text("e.g., 2400") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_bill_amount_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isEqualSplit,
                    onClick = { isEqualSplit = true },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) {
                    Text(KarobarStrings.text("Equal Split", "बराबर भाग", isNepaliMode))
                }
                SegmentedButton(
                    selected = !isEqualSplit,
                    onClick = { isEqualSplit = false },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) {
                    Text(KarobarStrings.text("Custom Shares", "आफ्नै भाग", isNepaliMode))
                }
            }

            if (isEqualSplit) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = KarobarStrings.text("Include my own share", "मेरो आफ्नै भाग समावेश गर्नुहोस्", isNepaliMode),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            )
                            if (perPersonEqual > 0.0) {
                                Text(
                                    text = "${KarobarStrings.text("Each friend owes", "प्रति साथी भाग", isNepaliMode)}: ${
                                        NepaliCurrencyFormatter.formatRs(
                                            amount = perPersonEqual,
                                            useNepaliGrouping = useNepaliNumbering,
                                            isNepaliMode = isNepaliMode,
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = karobarColors.incomeGreen,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Switch(checked = includeMyself, onCheckedChange = { includeMyself = it })
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = KarobarStrings.text("Friends to Receive From", "रकम लिनुपर्ने साथीहरू", isNepaliMode),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        friendRows.add(FriendShareRowState(id = nextRowId++, name = ""))
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(KarobarStrings.text("Add Friend", "साथी थप्नुहोस्", isNepaliMode), fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                friendRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = row.name,
                            onValueChange = { updated ->
                                friendRows[idx] = row.copy(name = updated)
                                errorText = null
                            },
                            label = {
                                Text(
                                    KarobarStrings.text(
                                        "Friend ${idx + 1}",
                                        "साथी ${NepaliCurrencyFormatter.toDevanagariDigits((idx + 1).toString(), true)}",
                                        isNepaliMode,
                                    ),
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("split_friend_name_$idx"),
                        )
                        if (!isEqualSplit) {
                            OutlinedTextField(
                                value = row.customAmount,
                                onValueChange = { updated ->
                                    friendRows[idx] = row.copy(
                                        customAmount = NepaliCurrencyFormatter.sanitizeDecimalInput(updated),
                                    )
                                    errorText = null
                                },
                                label = { Text(KarobarStrings.text("Share", "भाग", isNepaliMode)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        if (friendRows.size > 1) {
                            IconButton(
                                onClick = { friendRows.removeAt(idx) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = KarobarStrings.text("Remove friend", "हटाउनुहोस्", isNepaliMode),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = logExpenseInLedger,
                    onCheckedChange = { logExpenseInLedger = it },
                )
                Text(
                    text = KarobarStrings.text(
                        "Also record full bill as Expense in Ledger",
                        "पूरा बिल रकम खर्चको रूपमा खातामा पनि दर्ता गर्नुहोस्",
                        isNepaliMode,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                )
            }

            if (logExpenseInLedger) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    expenseCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = KarobarStrings.categoryLabel(cat, isNepaliMode),
                                    fontSize = 12.sp,
                                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = {
                    val cleanTitle = billTitle.trim()
                    if (cleanTitle.isEmpty()) {
                        errorText = KarobarStrings.text("Please enter a bill title.", "कृपया बिलको शीर्षक लेख्नुहोस्।", isNepaliMode)
                        return@Button
                    }
                    if (totalAmount <= 0.0) {
                        errorText = KarobarStrings.text("Enter a total bill amount greater than Rs. 0.", "रु ० भन्दा बढी रकम लेख्नुहोस्।", isNepaliMode)
                        return@Button
                    }
                    val activeRows = friendRows.filter { it.name.trim().isNotEmpty() }
                    if (activeRows.isEmpty()) {
                        errorText = KarobarStrings.text("Enter at least one friend's name.", "कम्तीमा एक साथीको नाम लेख्नुहोस्।", isNepaliMode)
                        return@Button
                    }
                    val shares = if (isEqualSplit) {
                        val div = activeRows.size + if (includeMyself) 1 else 0
                        val shareAmt = ((totalAmount / div) * 100.0).roundToLong() / 100.0
                        activeRows.map { SplitBillShare(it.name.trim(), shareAmt) }
                    } else {
                        val mapped = activeRows.mapNotNull { row ->
                            val amt = row.customAmount.toDoubleOrNull()
                            if (amt != null && amt > 0.0) SplitBillShare(row.name.trim(), amt) else null
                        }
                        if (mapped.size != activeRows.size) {
                            errorText = KarobarStrings.text(
                                "Enter a valid share amount for every named friend.",
                                "प्रत्येक साथीको सही भाग रकम लेख्नुहोस्।",
                                isNepaliMode,
                            )
                            return@Button
                        }
                        mapped
                    }
                    isSaving = true
                    errorText = null
                    onSaveSplitBill(cleanTitle, totalAmount, selectedCategory, shares, logExpenseInLedger) { errMsg ->
                        isSaving = false
                        errorText = errMsg
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("split_bill_save_button"),
            ) {
                Text(
                    text = if (isSaving) {
                        KarobarStrings.text("Saving...", "सुरक्षित हुँदैछ...", isNepaliMode)
                    } else {
                        KarobarStrings.text("Create Udharo Entries", "उधारो हिसाब बनाउनुहोस्", isNepaliMode)
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
