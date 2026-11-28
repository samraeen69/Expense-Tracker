package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UdharoDirection
import com.example.data.UdharoEntity
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import java.util.Calendar

@Composable
fun UdharoStripCard(
    entries: List<UdharoEntity>,
    isHidden: Boolean,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily

    val pendingLent = remember(entries) {
        entries.filter { !it.settled && it.udharoDirection == UdharoDirection.LENT }.sumOf { it.remainingAmount }
    }
    val pendingBorrowed = remember(entries) {
        entries.filter { !it.settled && it.udharoDirection == UdharoDirection.BORROWED }.sumOf { it.remainingAmount }
    }
    val pendingCount = remember(entries) { entries.count { !it.settled } }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("udharo_strip_card"),
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.banknoteCard,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(karobarColors.brassGoldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Handshake,
                    contentDescription = KarobarStrings.text("Udharo and Len-Den", "उधारो र लेनदेन", isNepaliMode),
                    tint = karobarColors.brassGold,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = KarobarStrings.text("Udharo and Len-Den", "उधारो र लेनदेन", isNepaliMode),
                    fontFamily = bodyFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                val subtitle = if (pendingCount > 0) {
                    val getStr = if (isHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(pendingLent, useNepaliNumbering, isNepaliMode = isNepaliMode)
                    }
                    val payStr = if (isHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(pendingBorrowed, useNepaliNumbering, isNepaliMode = isNepaliMode)
                    }
                    if (isNepaliMode) "लिनु: $getStr  •  दिनु: $payStr" else "Get: $getStr  •  Pay: $payStr"
                } else {
                    KarobarStrings.text(
                        "Track money lent to or borrowed from friends",
                        "साथीभाइसँगको उधारो लिनुपर्ने र दिनुपर्ने हिसाब राख्नुहोस्",
                        isNepaliMode,
                    )
                }
                Text(
                    text = subtitle,
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private data class UdharoPersonSummary(
    val displayName: String,
    val netBalance: Double, // positive = they owe you, negative = you owe them
    val pendingCount: Int,
    val totalCount: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UdharoSheet(
    entries: List<UdharoEntity>,
    isHidden: Boolean,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    useBsCalendar: Boolean,
    onDismiss: () -> Unit,
    onAddUdharo: (
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
    ) -> Unit,
    onUpdateUdharo: (
        udharoId: String,
        personName: String,
        amount: Double,
        direction: UdharoDirection,
        note: String,
        timestamp: Long,
        paidAmount: Double,
        settled: Boolean,
        loggedToLedger: Boolean,
    ) -> Unit,
    onRecordPartialPayment: (udharo: UdharoEntity, paymentAmount: Double, recordInLedger: Boolean) -> Unit,
    onSettleUdharo: (udharo: UdharoEntity, settled: Boolean, recordInLedger: Boolean) -> Unit,
    onDeleteUdharo: (udharoId: String) -> Unit,
    onOpenSplitBill: () -> Unit,
) {
    val context = LocalContext.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val karobarColors = LocalKarobarColors.current
    val scrollState = rememberScrollState()

    var showCreateForm by remember(entries.isEmpty()) { mutableStateOf(entries.isEmpty()) }
    var editingEntry by remember { mutableStateOf<UdharoEntity?>(null) }
    var direction by remember { mutableStateOf(UdharoDirection.LENT) }
    var personName by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var formError by remember { mutableStateOf<String?>(null) }

    var groupByPerson by remember { mutableStateOf(false) }
    var selectedPersonFilter by remember { mutableStateOf<String?>(null) }

    var pendingSettleEntry by remember { mutableStateOf<UdharoEntity?>(null) }
    var recordSettlementInLedger by remember { mutableStateOf(true) }
    var pendingReopenEntry by remember { mutableStateOf<UdharoEntity?>(null) }
    var pendingPartialEntry by remember { mutableStateOf<UdharoEntity?>(null) }
    var partialAmountText by remember { mutableStateOf("") }
    var partialRecordInLedger by remember { mutableStateOf(true) }
    var partialError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<UdharoEntity?>(null) }

    fun resetForm() {
        editingEntry = null
        direction = UdharoDirection.LENT
        personName = ""
        amountText = ""
        note = ""
        selectedTimestamp = System.currentTimeMillis()
        formError = null
    }

    fun startEditing(item: UdharoEntity) {
        editingEntry = item
        direction = item.udharoDirection
        personName = item.personName
        amountText = if (item.amount % 1.0 == 0.0) item.amount.toLong().toString() else item.amount.toString()
        note = item.note
        selectedTimestamp = item.timestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
        formError = null
        showCreateForm = true
    }

    val totalToReceive = remember(entries) {
        entries.filter { !it.settled && it.udharoDirection == UdharoDirection.LENT }.sumOf { it.remainingAmount }
    }
    val totalToPay = remember(entries) {
        entries.filter { !it.settled && it.udharoDirection == UdharoDirection.BORROWED }.sumOf { it.remainingAmount }
    }

    val personSummaries = remember(entries) {
        entries
            .groupBy { it.personName.trim().lowercase() }
            .values
            .map { group ->
                val display = group.first().personName.trim()
                val lentRemaining = group
                    .filter { !it.settled && it.udharoDirection == UdharoDirection.LENT }
                    .sumOf { it.remainingAmount }
                val borrowedRemaining = group
                    .filter { !it.settled && it.udharoDirection == UdharoDirection.BORROWED }
                    .sumOf { it.remainingAmount }
                UdharoPersonSummary(
                    displayName = display,
                    netBalance = lentRemaining - borrowedRemaining,
                    pendingCount = group.count { !it.settled },
                    totalCount = group.size,
                )
            }
            .sortedByDescending { kotlin.math.abs(it.netBalance) }
    }

    val displayedEntries = remember(entries, selectedPersonFilter) {
        val filter = selectedPersonFilter?.trim()?.lowercase()
        if (filter.isNullOrEmpty()) entries
        else entries.filter { it.personName.trim().lowercase() == filter }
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
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
                .testTag("udharo_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = KarobarStrings.text("Udharo and Len-Den", "उधारो र लेनदेन", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                        fontWeight = if (isNepaliMode) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 25.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = KarobarStrings.text(
                            "Keep track of who owes you and whom you owe",
                            "कसबाट कति लिनु छ र कसलाई कति दिनु छ सजिलै राख्नुहोस्",
                            isNepaliMode,
                        ),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!showCreateForm) {
                    Button(
                        onClick = {
                            resetForm()
                            showCreateForm = true
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("open_add_udharo_form_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = KarobarStrings.text("New", "नयाँ", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Split Bill to Udharo shortcut
            OutlinedButton(
                onClick = onOpenSplitBill,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("udharo_split_bill_button"),
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = KarobarStrings.text("Split a Group Bill to Udharo", "समूहको बिल बाँडेर उधारोमा राख्नुहोस्", isNepaliMode),
                    fontFamily = bodyFont,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Summary Pills: To Receive & To Pay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = karobarColors.incomeGreenSoft,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = KarobarStrings.text("To Receive", "लिनुपर्ने", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = karobarColors.incomeGreen,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = totalToReceive,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                            },
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = karobarColors.incomeGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                            text = KarobarStrings.text("To Pay", "दिनुपर्ने", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = karobarColors.expenseRed,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = totalToPay,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                            },
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = karobarColors.expenseRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (showCreateForm) {
                Spacer(modifier = Modifier.height(16.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = direction == UdharoDirection.LENT,
                        onClick = { direction = UdharoDirection.LENT },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text(
                            text = KarobarStrings.text("Lent (To Get)", "दिएको (लिनु)", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                        )
                    }
                    SegmentedButton(
                        selected = direction == UdharoDirection.BORROWED,
                        onClick = { direction = UdharoDirection.BORROWED },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) {
                        Text(
                            text = KarobarStrings.text("Borrowed (To Pay)", "लिएको (दिनु)", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it.take(80)
                        formError = null
                    },
                    label = {
                        Text(
                            KarobarStrings.text("Person's Name", "व्यक्तिको नाम", isNepaliMode),
                            fontFamily = bodyFont,
                        )
                    },
                    placeholder = {
                        Text(
                            KarobarStrings.text("e.g., Aarav, Sita, Roommate", "जस्तै: आरव, सीता, साथी", isNepaliMode),
                            fontFamily = bodyFont,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udharo_person_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            amountText = NepaliCurrencyFormatter.sanitizeDecimalInput(raw)
                            formError = null
                        },
                        label = {
                            Text(
                                KarobarStrings.text("Amount (Rs.)", "रकम (रु)", isNepaliMode),
                                fontFamily = bodyFont,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("udharo_amount_input"),
                    )

                    val dateLabel = remember(selectedTimestamp, isNepaliMode, useBsCalendar) {
                        NepaliCurrencyFormatter.formatDateLabel(
                            timestampMillis = selectedTimestamp,
                            isNepaliMode = isNepaliMode,
                            useBsCalendar = useBsCalendar,
                        )
                    }
                    OutlinedButton(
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .padding(top = 6.dp)
                            .testTag("udharo_date_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = dateLabel,
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(250) },
                    label = {
                        Text(
                            KarobarStrings.text("Reason / Note (Optional)", "कारण / नोट (ऐच्छिक)", isNepaliMode),
                            fontFamily = bodyFont,
                        )
                    },
                    placeholder = {
                        Text(
                            KarobarStrings.text("e.g., Dinner split, Trek ticket", "जस्तै: खानाको बिल, टिकट", isNepaliMode),
                            fontFamily = bodyFont,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udharo_note_input"),
                )

                if (!formError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formError!!,
                        color = MaterialTheme.colorScheme.error,
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (entries.isNotEmpty() || editingEntry != null) {
                        OutlinedButton(
                            onClick = {
                                resetForm()
                                showCreateForm = false
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(0.4f)
                                .height(50.dp),
                        ) {
                            Text(
                                text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                                fontFamily = bodyFont,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanName = personName.trim()
                            val parsedAmt = amountText.toDoubleOrNull() ?: 0.0
                            val targetEdit = editingEntry
                            when {
                                cleanName.isEmpty() -> {
                                    formError = KarobarStrings.text(
                                        "Please enter the person's name.",
                                        "कृपया व्यक्तिको नाम लेख्नुहोस्।",
                                        isNepaliMode,
                                    )
                                }
                                parsedAmt <= 0.0 -> {
                                    formError = KarobarStrings.text(
                                        "Please enter an amount greater than Rs. 0.",
                                        "कृपया रु ० भन्दा बढी रकम प्रविष्ट गर्नुहोस्।",
                                        isNepaliMode,
                                    )
                                }
                                targetEdit != null -> {
                                    val clampedPaid = targetEdit.effectivePaidAmount.coerceAtMost(parsedAmt)
                                    val nowSettled = if (targetEdit.settled) true else clampedPaid >= parsedAmt - 0.005
                                    onUpdateUdharo(
                                        targetEdit.id,
                                        cleanName,
                                        parsedAmt,
                                        direction,
                                        note.trim(),
                                        selectedTimestamp,
                                        if (nowSettled) parsedAmt else clampedPaid,
                                        nowSettled,
                                        targetEdit.loggedToLedger,
                                    )
                                    resetForm()
                                    showCreateForm = false
                                }
                                else -> {
                                    onAddUdharo(cleanName, parsedAmt, direction, note.trim(), selectedTimestamp)
                                    resetForm()
                                    showCreateForm = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("udharo_save_button"),
                    ) {
                        Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (editingEntry != null) {
                                KarobarStrings.text("Update Udharo", "उधारो अद्यावधिक", isNepaliMode)
                            } else {
                                KarobarStrings.text("Save Udharo", "उधारो सुरक्षित गर्नुहोस्", isNepaliMode)
                            },
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (entries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                // View toggle: All Entries / By Person
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("udharo_view_toggle"),
                ) {
                    SegmentedButton(
                        selected = !groupByPerson,
                        onClick = {
                            groupByPerson = false
                            selectedPersonFilter = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text(
                            text = KarobarStrings.text("All Entries", "सबै विवरण", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                        )
                    }
                    SegmentedButton(
                        selected = groupByPerson,
                        onClick = { groupByPerson = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) {
                        Text(
                            text = KarobarStrings.text("By Person", "व्यक्ति अनुसार", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (groupByPerson && selectedPersonFilter == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        personSummaries.forEach { summary ->
                            val isPositive = summary.netBalance >= 0.0
                            val accent = when {
                                kotlin.math.abs(summary.netBalance) < 0.01 -> MaterialTheme.colorScheme.onSurfaceVariant
                                isPositive -> karobarColors.incomeGreen
                                else -> karobarColors.expenseRed
                            }
                            Surface(
                                onClick = { selectedPersonFilter = summary.displayName },
                                shape = RoundedCornerShape(16.dp),
                                color = karobarColors.banknoteCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("udharo_person_card_${summary.displayName}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = summary.displayName,
                                            fontFamily = bodyFont,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val countLabel = if (isNepaliMode) {
                                            "${NepaliCurrencyFormatter.toDevanagariDigits(summary.pendingCount.toString(), true)} बाँकी • जम्मा ${NepaliCurrencyFormatter.toDevanagariDigits(summary.totalCount.toString(), true)}"
                                        } else {
                                            "${summary.pendingCount} pending • ${summary.totalCount} total"
                                        }
                                        Text(
                                            text = countLabel,
                                            fontFamily = bodyFont,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val statusLabel = when {
                                            kotlin.math.abs(summary.netBalance) < 0.01 -> KarobarStrings.text("Settled", "फर्स्योट", isNepaliMode)
                                            isPositive -> KarobarStrings.text("To Get", "लिनुपर्ने", isNepaliMode)
                                            else -> KarobarStrings.text("To Pay", "दिनुपर्ने", isNepaliMode)
                                        }
                                        Text(
                                            text = statusLabel,
                                            fontFamily = bodyFont,
                                            fontSize = 11.5.sp,
                                            color = accent,
                                        )
                                        Text(
                                            text = if (isHidden) {
                                                NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                                            } else {
                                                NepaliCurrencyFormatter.formatRs(
                                                    amount = kotlin.math.abs(summary.netBalance),
                                                    useNepaliGrouping = useNepaliNumbering,
                                                    isNepaliMode = isNepaliMode,
                                                )
                                            },
                                            style = TextStyle(
                                                fontFamily = bodyFont,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = accent,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (selectedPersonFilter != null) {
                                "${selectedPersonFilter!!} (${NepaliCurrencyFormatter.toDevanagariDigits(displayedEntries.size.toString(), isNepaliMode)})"
                            } else {
                                KarobarStrings.text(
                                    "Udharo Records (${displayedEntries.size})",
                                    "उधारो विवरणहरू (${NepaliCurrencyFormatter.toDevanagariDigits(displayedEntries.size.toString(), true)})",
                                    isNepaliMode,
                                )
                            },
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (selectedPersonFilter != null) {
                            TextButton(onClick = { selectedPersonFilter = null }) {
                                Text(
                                    text = KarobarStrings.text("All People", "सबै व्यक्ति", isNepaliMode),
                                    fontFamily = bodyFont,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        displayedEntries.forEach { item ->
                            val isLent = item.udharoDirection == UdharoDirection.LENT
                            val accent = if (isLent) karobarColors.incomeGreen else karobarColors.expenseRed
                            val softBg = if (isLent) karobarColors.incomeGreenSoft else karobarColors.expenseRedSoft
                            val hasPartial = !item.settled && item.effectivePaidAmount > 0.005
                            val formattedAmt = if (isHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = if (hasPartial) item.remainingAmount else item.amount,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                            }
                            val formattedDate = remember(item.id, item.timestamp, isNepaliMode, useBsCalendar) {
                                NepaliCurrencyFormatter.formatRelativeDate(
                                    timestampMillis = item.timestamp,
                                    isNepaliMode = isNepaliMode,
                                    useBsCalendar = useBsCalendar,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = karobarColors.banknoteCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("udharo_row_${item.id}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (item.settled) MaterialTheme.colorScheme.surfaceVariant else softBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (item.settled) {
                                                    Icons.Rounded.CheckCircle
                                                } else if (isLent) {
                                                    Icons.Rounded.SouthWest
                                                } else {
                                                    Icons.Rounded.NorthEast
                                                },
                                                contentDescription = null,
                                                tint = if (item.settled) karobarColors.incomeGreen else accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.personName,
                                                fontFamily = bodyFont,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (item.settled) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (item.settled) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${if (isNepaliMode) item.udharoDirection.neLabel else item.udharoDirection.enLabel} • $formattedDate",
                                                fontFamily = bodyFont,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (item.note.isNotBlank()) {
                                                Text(
                                                    text = item.note,
                                                    fontFamily = bodyFont,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (hasPartial) {
                                                    if (isNepaliMode) "$formattedAmt बाँकी" else "$formattedAmt left"
                                                } else {
                                                    formattedAmt
                                                },
                                                style = TextStyle(
                                                    fontFamily = bodyFont,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = if (item.settled) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                                            )
                                        }

                                        IconButton(
                                            onClick = { startEditing(item) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("udharo_edit_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = KarobarStrings.text("Edit Udharo", "उधारो सम्पादन", isNepaliMode),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }

                                        IconButton(
                                            onClick = { pendingDeleteEntry = item },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("udharo_delete_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = KarobarStrings.text("Delete Udharo", "उधारो हटाउनुहोस्", isNepaliMode),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }

                                    // Repayment progress bar when partially paid
                                    if (hasPartial) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { item.repaymentProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                            color = accent,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            strokeCap = StrokeCap.Round,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val paidText = if (isHidden) {
                                            NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                                        } else {
                                            NepaliCurrencyFormatter.formatRs(
                                                amount = item.effectivePaidAmount,
                                                useNepaliGrouping = useNepaliNumbering,
                                                isNepaliMode = isNepaliMode,
                                            )
                                        }
                                        val totalText = if (isHidden) {
                                            NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                                        } else {
                                            NepaliCurrencyFormatter.formatRs(
                                                amount = item.amount,
                                                useNepaliGrouping = useNepaliNumbering,
                                                isNepaliMode = isNepaliMode,
                                            )
                                        }
                                        Text(
                                            text = if (isNepaliMode) {
                                                "$paidText भुक्तानी / जम्मा $totalText"
                                            } else {
                                                "Paid $paidText of $totalText"
                                            },
                                            fontFamily = bodyFont,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    // Action Row: Pay Part + Settle OR Reopen
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (!item.settled) {
                                            Surface(
                                                onClick = {
                                                    partialAmountText = ""
                                                    partialRecordInLedger = !item.loggedToLedger
                                                    partialError = null
                                                    pendingPartialEntry = item
                                                },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.testTag("udharo_partial_${item.id}"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Payments,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = KarobarStrings.text("Pay Part", "आंशिक भुक्तानी", isNepaliMode),
                                                        fontFamily = bodyFont,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                onClick = {
                                                    // Prevent accidental double ledger logging if already logged before
                                                    recordSettlementInLedger = !item.loggedToLedger
                                                    pendingSettleEntry = item
                                                },
                                                shape = CircleShape,
                                                color = accent.copy(alpha = 0.14f),
                                                modifier = Modifier.testTag("udharo_settle_${item.id}"),
                                            ) {
                                                Text(
                                                    text = KarobarStrings.text("Settle", "फर्स्योट", isNepaliMode),
                                                    fontFamily = bodyFont,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                )
                                            }
                                        } else {
                                            TextButton(
                                                onClick = { pendingReopenEntry = item },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("udharo_reopen_${item.id}"),
                                            ) {
                                                Text(
                                                    text = KarobarStrings.text("Reopen", "पुनः खोल्नुहोस्", isNepaliMode),
                                                    fontFamily = bodyFont,
                                                    fontSize = 12.5.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Partial Payment Dialog
    pendingPartialEntry?.let { item ->
        val isLent = item.udharoDirection == UdharoDirection.LENT
        val remainingStr = NepaliCurrencyFormatter.formatRs(
            amount = item.remainingAmount,
            useNepaliGrouping = useNepaliNumbering,
            isNepaliMode = isNepaliMode,
        )
        AlertDialog(
            onDismissRequest = { pendingPartialEntry = null },
            title = {
                Text(
                    text = KarobarStrings.text("Record Partial Payment", "आंशिक भुक्तानी दर्ता", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        text = if (isNepaliMode) {
                            "${item.personName} • बाँकी रकम: $remainingStr"
                        } else {
                            "${item.personName} • Remaining: $remainingStr"
                        },
                        fontFamily = bodyFont,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = partialAmountText,
                        onValueChange = { raw ->
                            partialAmountText = NepaliCurrencyFormatter.sanitizeDecimalInput(raw)
                            partialError = null
                        },
                        label = {
                            Text(
                                KarobarStrings.text("Payment Amount (Rs.)", "भुक्तानी रकम (रु)", isNepaliMode),
                                fontFamily = bodyFont,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("udharo_partial_amount_input"),
                    )
                    if (!partialError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = partialError!!,
                            color = MaterialTheme.colorScheme.error,
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { partialRecordInLedger = !partialRecordInLedger },
                    ) {
                        Checkbox(
                            checked = partialRecordInLedger,
                            onCheckedChange = { partialRecordInLedger = it },
                        )
                        Text(
                            text = if (isLent) {
                                KarobarStrings.text("Also record as Income in Ledger", "हिसाबमा आम्दानीको रूपमा पनि थप्नुहोस्", isNepaliMode)
                            } else {
                                KarobarStrings.text("Also record as Expense in Ledger", "हिसाबमा खर्चको रूपमा पनि थप्नुहोस्", isNepaliMode)
                            },
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = partialAmountText.toDoubleOrNull() ?: 0.0
                        when {
                            amt <= 0.0 -> {
                                partialError = KarobarStrings.text(
                                    "Enter an amount greater than Rs. 0.",
                                    "कृपया रु ० भन्दा बढी रकम राख्नुहोस्।",
                                    isNepaliMode,
                                )
                            }
                            amt > item.remainingAmount + 0.01 -> {
                                partialError = KarobarStrings.text(
                                    "Amount cannot exceed remaining balance ($remainingStr).",
                                    "रकम बाँकी रकम ($remainingStr) भन्दा बढी हुन सक्दैन।",
                                    isNepaliMode,
                                )
                            }
                            else -> {
                                onRecordPartialPayment(item, amt, partialRecordInLedger)
                                pendingPartialEntry = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("udharo_partial_confirm_button"),
                ) {
                    Text(
                        text = KarobarStrings.text("Save Payment", "भुक्तानी सुरक्षित", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPartialEntry = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }

    // Settle Dialog (uses remainingAmount & double-entry warning if loggedToLedger is already true)
    pendingSettleEntry?.let { item ->
        val isLent = item.udharoDirection == UdharoDirection.LENT
        val settleAmt = item.remainingAmount
        AlertDialog(
            onDismissRequest = { pendingSettleEntry = null },
            title = {
                Text(
                    text = KarobarStrings.text("Settle Udharo?", "उधारो फर्स्योट गर्ने?", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        text = if (isLent) {
                            KarobarStrings.text(
                                "Mark ${item.personName}'s remaining balance of ${NepaliCurrencyFormatter.formatRs(settleAmt, useNepaliNumbering)} as received?",
                                "${item.personName} बाट लिनुपर्ने बाँकी ${NepaliCurrencyFormatter.formatRs(settleAmt, useNepaliNumbering, isNepaliMode = true)} प्राप्त भएको चिन्ह लगाउने?",
                                isNepaliMode,
                            )
                        } else {
                            KarobarStrings.text(
                                "Mark your remaining borrowed balance of ${NepaliCurrencyFormatter.formatRs(settleAmt, useNepaliNumbering)} to ${item.personName} as repaid?",
                                "${item.personName} लाई दिनुपर्ने बाँकी ${NepaliCurrencyFormatter.formatRs(settleAmt, useNepaliNumbering, isNepaliMode = true)} तिरिसकेको चिन्ह लगाउने?",
                                isNepaliMode,
                            )
                        },
                        fontFamily = bodyFont,
                        fontSize = 14.sp,
                    )
                    if (item.loggedToLedger) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Note: A previous settlement was already recorded in your Ledger. Keep the box unchecked to avoid duplicate entries.",
                                "नोट: यसअघि नै यो उधारो हिसाबमा दर्ता भइसकेको छ। दोहोरो दर्ता हुन नदिन बक्समा टिक नलगाउनुहोस्।",
                                isNepaliMode,
                            ),
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { recordSettlementInLedger = !recordSettlementInLedger },
                    ) {
                        Checkbox(
                            checked = recordSettlementInLedger,
                            onCheckedChange = { recordSettlementInLedger = it },
                        )
                        Text(
                            text = if (isLent) {
                                KarobarStrings.text("Also record as Income in Ledger", "हिसाबमा आम्दानीको रूपमा पनि थप्नुहोस्", isNepaliMode)
                            } else {
                                KarobarStrings.text("Also record as Expense in Ledger", "हिसाबमा खर्चको रूपमा पनि थप्नुहोस्", isNepaliMode)
                            },
                            fontFamily = bodyFont,
                            fontSize = 13.5.sp,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettleUdharo(item, true, recordSettlementInLedger)
                        pendingSettleEntry = null
                    },
                ) {
                    Text(
                        text = KarobarStrings.text("Mark Settled", "फर्स्योट गर्नुहोस्", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSettleEntry = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }

    // Reopen Confirmation Dialog (prevents accidental double-click & clarifies ledger history)
    pendingReopenEntry?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingReopenEntry = null },
            title = {
                Text(
                    text = KarobarStrings.text("Reopen Settled Udharo?", "फर्स्योट भएको उधारो पुनः खोल्ने?", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Mark ${item.personName}'s entry as pending again? Any settlement transaction previously recorded in your Ledger will remain untouched so you won't lose history.",
                        "${item.personName} को विवरण पुनः बाँकीमा राख्ने? हिसाबमा पहिले नै दर्ता भएको कारोबार सुरक्षित नै रहनेछ।",
                        isNepaliMode,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettleUdharo(item, false, false)
                        pendingReopenEntry = null
                    },
                ) {
                    Text(
                        text = KarobarStrings.text("Reopen", "पुनः खोल्नुहोस्", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReopenEntry = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }

    pendingDeleteEntry?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            title = {
                Text(
                    text = KarobarStrings.text("Delete Udharo Entry?", "उधारो विवरण हटाउने?", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Remove the Udharo record with ${item.personName}? This cannot be undone.",
                        "${item.personName} सँगको उधारो विवरण हटाउने? यो कार्य पूर्ववत गर्न सकिँदैन।",
                        isNepaliMode,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUdharo(item.id)
                        pendingDeleteEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(
                        text = KarobarStrings.text("Delete", "हटाउनुहोस्", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }
}
