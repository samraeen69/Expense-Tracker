package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ReminderCategory
import com.example.data.ReminderEntity
import com.example.data.ReminderRepeat
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import com.example.util.ReminderScheduler
import java.util.Calendar

private data class ReminderPreset(
    val enTitle: String,
    val neTitle: String,
    val category: ReminderCategory,
    val repeat: ReminderRepeat,
    val amount: String,
    val enNote: String,
    val neNote: String,
)

private val QuickPresets = listOf(
    ReminderPreset(
        enTitle = "Monthly Bachat Deposit",
        neTitle = "मासिक बचत जम्मा",
        category = ReminderCategory.SAVINGS,
        repeat = ReminderRepeat.MONTHLY,
        amount = "5000",
        enNote = "Set aside savings into your Bachat goal",
        neNote = "आफ्नो बचत लक्ष्यमा रकम जम्मा गर्नुहोस्",
    ),
    ReminderPreset(
        enTitle = "Rent & Utility Bills",
        neTitle = "कोठा भाडा र बिल",
        category = ReminderCategory.BILL,
        repeat = ReminderRepeat.MONTHLY,
        amount = "18000",
        enNote = "Pay rent, electricity & internet on time",
        neNote = "समयमै भाडा, बिजुली र इन्टरनेट बिल तिर्नुहोस्",
    ),
    ReminderPreset(
        enTitle = "Daily Expense Check-in",
        neTitle = "दैनिक खर्च टिपोट",
        category = ReminderCategory.BUDGET,
        repeat = ReminderRepeat.DAILY,
        amount = "",
        enNote = "Log today's chiya, rides & spending in KARO",
        neNote = "आजको चिया, यातायात र खर्च टिपोट गर्नुहोस्",
    ),
    ReminderPreset(
        enTitle = "Review Monthly Budget",
        neTitle = "मासिक बजेट समीक्षा",
        category = ReminderCategory.GENERAL,
        repeat = ReminderRepeat.WEEKLY,
        amount = "",
        enNote = "Check savings rate & category limits",
        neNote = "बचत दर र खर्च सीमा जाँच गर्नुहोस्",
    ),
)

@Composable
fun RemindersStripCard(
    reminders: List<ReminderEntity>,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    useBsCalendar: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val activeRemindersWithNext = remember(reminders) {
        val now = System.currentTimeMillis()
        reminders
            .filter { it.active }
            .map { r ->
                val effectiveNext = ReminderScheduler.computeNextTriggerMillis(
                    triggerAtMillis = r.triggerAtMillis,
                    repeat = r.repeat,
                    nowMillis = now,
                ) ?: r.triggerAtMillis
                r to effectiveNext
            }
            .sortedBy { it.second }
    }
    val nextPair = activeRemindersWithNext.firstOrNull()
    val nextReminder = nextPair?.first
    val nextTriggerMillis = nextPair?.second

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("reminders_strip_card"),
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
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = KarobarStrings.text("Reminders", "रिमाइन्डर", isNepaliMode),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (nextReminder != null) {
                        nextReminder.title
                    } else {
                        KarobarStrings.text("Reminders and Alerts", "रिमाइन्डर सेट गर्नुहोस्", isNepaliMode)
                    },
                    fontFamily = bodyFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                val subtitle = if (nextReminder != null && nextTriggerMillis != null) {
                    val timeLabel = NepaliCurrencyFormatter.formatReminderDateTime(
                        timestampMillis = nextTriggerMillis,
                        isNepaliMode = isNepaliMode,
                        useBsCalendar = useBsCalendar,
                    )
                    val repeatLabel = if (isNepaliMode) nextReminder.repeat.neLabel else nextReminder.repeat.enLabel
                    val extraCount = activeRemindersWithNext.size - 1
                    val amountPart = if (nextReminder.amount > 0.0) {
                        "${NepaliCurrencyFormatter.formatRs(nextReminder.amount, useNepaliNumbering, isNepaliMode = isNepaliMode)}  •  "
                    } else {
                        ""
                    }
                    val suffix = if (extraCount > 0) {
                        if (isNepaliMode) " (+${NepaliCurrencyFormatter.toDevanagariDigits(extraCount.toString(), true)})"
                        else " (+$extraCount more)"
                    } else {
                        ""
                    }
                    "$amountPart$timeLabel  •  $repeatLabel$suffix"
                } else {
                    KarobarStrings.text(
                        "Set a reminder for Bachat deposits, bills, or tasks",
                        "बचत जम्मा, बिल वा कामको लागि रिमाइन्डर राख्नुहोस्",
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RemindersSheet(
    reminders: List<ReminderEntity>,
    defaultCategory: ReminderCategory,
    isNepaliMode: Boolean,
    useNepaliNumbering: Boolean,
    useBsCalendar: Boolean = false,
    onDismiss: () -> Unit,
    onAddReminder: (
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
    ) -> Unit,
    onUpdateReminder: (
        reminderId: String,
        title: String,
        note: String,
        amount: Double,
        triggerAtMillis: Long,
        repeat: ReminderRepeat,
        category: ReminderCategory,
        active: Boolean,
    ) -> Unit,
    onToggleReminder: (reminder: ReminderEntity, active: Boolean) -> Unit,
    onDeleteReminder: (reminderId: String) -> Unit,
) {
    val context = LocalContext.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val karobarColors = LocalKarobarColors.current
    val scrollState = rememberScrollState()

    var showCreateForm by remember(reminders.isEmpty()) { mutableStateOf(reminders.isEmpty()) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategory by remember(defaultCategory) { mutableStateOf(defaultCategory) }
    var selectedRepeat by remember { mutableStateOf(ReminderRepeat.MONTHLY) }
    var triggerAtMillis by remember {
        mutableLongStateOf(defaultNextReminderMillis())
    }
    var formError by remember { mutableStateOf<String?>(null) }
    var permissionDeniedNotice by remember { mutableStateOf(false) }
    var pendingDeleteReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    fun resetForm() {
        editingReminder = null
        title = ""
        note = ""
        amountText = ""
        selectedCategory = defaultCategory
        selectedRepeat = ReminderRepeat.MONTHLY
        triggerAtMillis = defaultNextReminderMillis()
        formError = null
    }

    fun startEditing(reminder: ReminderEntity) {
        editingReminder = reminder
        title = reminder.title
        note = reminder.note
        amountText = if (reminder.amount > 0.0) {
            if (reminder.amount % 1.0 == 0.0) reminder.amount.toLong().toString()
            else reminder.amount.toString()
        } else {
            ""
        }
        selectedCategory = reminder.reminderCategory
        selectedRepeat = reminder.repeat
        val now = System.currentTimeMillis()
        triggerAtMillis = ReminderScheduler.computeNextTriggerMillis(
            triggerAtMillis = reminder.triggerAtMillis,
            repeat = reminder.repeat,
            nowMillis = now,
        ) ?: reminder.triggerAtMillis
        formError = null
        showCreateForm = true
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionDeniedNotice = !granted
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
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
                .testTag("reminders_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = KarobarStrings.text("Reminders", "रिमाइन्डरहरू", isNepaliMode),
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                        fontWeight = if (isNepaliMode) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = KarobarStrings.text(
                            "Never miss a Bachat deposit, bill, or task",
                            "बचत जम्मा, बिल वा दैनिक काम कहिल्यै नबिर्सनुहोस्",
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
                        modifier = Modifier.testTag("open_add_reminder_form_button"),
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

            if (permissionDeniedNotice) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = KarobarStrings.text(
                            "Reminder saved, but system notifications are off. Enable notifications in Android Settings to receive alerts.",
                            "रिमाइन्डर सुरक्षित भयो, तर नोटिफिकेसन अनुमति बन्द छ। सूचना पाउन सेटिङबाट अनुमति दिनुहोस्।",
                            isNepaliMode,
                        ),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (showCreateForm) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = KarobarStrings.text("Quick Presets", "छिटो टेम्प्लेट", isNepaliMode),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(QuickPresets) { preset ->
                        FilterChip(
                            selected = title == (if (isNepaliMode) preset.neTitle else preset.enTitle),
                            onClick = {
                                title = if (isNepaliMode) preset.neTitle else preset.enTitle
                                note = if (isNepaliMode) preset.neNote else preset.enNote
                                amountText = preset.amount
                                selectedCategory = preset.category
                                selectedRepeat = preset.repeat
                                formError = null
                            },
                            label = {
                                Text(
                                    text = if (isNepaliMode) preset.neTitle else preset.enTitle,
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(100)
                        formError = null
                    },
                    label = {
                        Text(
                            KarobarStrings.text(
                                "Reminder Title (e.g., Save Rs. 5,000, Pay Rent)",
                                "रिमाइन्डर शीर्षक (जस्तै: रु ५,००० बचत, भाडा तिर्ने)",
                                isNepaliMode,
                            ),
                            fontFamily = bodyFont,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_title_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw -> amountText = NepaliCurrencyFormatter.sanitizeDecimalInput(raw) },
                        label = {
                            Text(
                                KarobarStrings.text("Amount (Optional)", "रकम (ऐच्छिक)", isNepaliMode),
                                fontFamily = bodyFont,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_amount_input"),
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(200) },
                        label = {
                            Text(
                                KarobarStrings.text("Note (Optional)", "नोट (ऐच्छिक)", isNepaliMode),
                                fontFamily = bodyFont,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("reminder_note_input"),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = KarobarStrings.text("Category", "वर्ग", isNepaliMode),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReminderCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = if (isNepaliMode) cat.neLabel else cat.enLabel,
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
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

                Text(
                    text = KarobarStrings.text("When and Repeat", "समय र दोहोरिने", isNepaliMode),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val cal = remember(triggerAtMillis) {
                        Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
                    }
                    val dateLabel = remember(triggerAtMillis, isNepaliMode, useBsCalendar) {
                        NepaliCurrencyFormatter.formatDateLabel(
                            timestampMillis = triggerAtMillis,
                            isNepaliMode = isNepaliMode,
                            useBsCalendar = useBsCalendar,
                        )
                    }
                    val timeLabel = remember(triggerAtMillis, isNepaliMode) {
                        NepaliCurrencyFormatter.formatTimeLabel(triggerAtMillis, isNepaliMode)
                    }

                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val updated = Calendar.getInstance().apply {
                                        timeInMillis = triggerAtMillis
                                        set(Calendar.YEAR, y)
                                        set(Calendar.MONTH, m)
                                        set(Calendar.DAY_OF_MONTH, d)
                                    }
                                    triggerAtMillis = updated.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH),
                            ).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reminder_date_picker_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(dateLabel, fontFamily = bodyFont, fontSize = 13.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val updated = Calendar.getInstance().apply {
                                        timeInMillis = triggerAtMillis
                                        set(Calendar.HOUR_OF_DAY, hour)
                                        set(Calendar.MINUTE, minute)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }
                                    triggerAtMillis = updated.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false,
                            ).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("reminder_time_picker_button"),
                    ) {
                        Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(timeLabel, fontFamily = bodyFont, fontSize = 13.sp, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReminderRepeat.entries.forEach { rep ->
                        FilterChip(
                            selected = selectedRepeat == rep,
                            onClick = { selectedRepeat = rep },
                            label = {
                                Text(
                                    text = if (isNepaliMode) rep.neLabel else rep.enLabel,
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }

                if (formError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formError.orEmpty(),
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
                    if (reminders.isNotEmpty() || editingReminder != null) {
                        OutlinedButton(
                            onClick = {
                                resetForm()
                                showCreateForm = false
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(0.42f)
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
                            val trimmed = title.trim()
                            if (trimmed.isEmpty()) {
                                formError = KarobarStrings.text(
                                    "Please enter what you'd like to be reminded about.",
                                    "कृपया रिमाइन्डरको शीर्षक लेख्नुहोस्।",
                                    isNepaliMode,
                                )
                                return@Button
                            }
                            requestNotificationPermissionIfNeeded()
                            val parsedAmount = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val targetEdit = editingReminder
                            if (targetEdit != null) {
                                onUpdateReminder(
                                    targetEdit.id,
                                    trimmed,
                                    note.trim(),
                                    parsedAmount,
                                    triggerAtMillis,
                                    selectedRepeat,
                                    selectedCategory,
                                    targetEdit.active,
                                )
                            } else {
                                onAddReminder(
                                    trimmed,
                                    note.trim(),
                                    parsedAmount,
                                    triggerAtMillis,
                                    selectedRepeat,
                                    selectedCategory,
                                )
                            }
                            resetForm()
                            showCreateForm = false
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_reminder_button"),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (editingReminder != null) {
                                KarobarStrings.text("Update Reminder", "रिमाइन्डर अद्यावधिक", isNepaliMode)
                            } else {
                                KarobarStrings.text("Set Reminder", "रिमाइन्डर राख्नुहोस्", isNepaliMode)
                            },
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (reminders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = KarobarStrings.text(
                        "Scheduled Reminders (${reminders.size})",
                        "तोकिएका रिमाइन्डरहरू (${NepaliCurrencyFormatter.toDevanagariDigits(reminders.size.toString(), true)})",
                        isNepaliMode,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reminders.forEach { reminder ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = karobarColors.banknoteCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_row_${reminder.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (reminder.active) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = reminderCategoryIcon(reminder.reminderCategory),
                                        contentDescription = null,
                                        tint = if (reminder.active) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reminder.title,
                                        fontFamily = bodyFont,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (reminder.active) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    val effectiveMillis = remember(reminder.id, reminder.triggerAtMillis, reminder.repeat, reminder.active) {
                                        if (reminder.active) {
                                            ReminderScheduler.computeNextTriggerMillis(
                                                triggerAtMillis = reminder.triggerAtMillis,
                                                repeat = reminder.repeat,
                                                nowMillis = System.currentTimeMillis(),
                                            ) ?: reminder.triggerAtMillis
                                        } else {
                                            reminder.triggerAtMillis
                                        }
                                    }
                                    val timeStr = remember(effectiveMillis, isNepaliMode, useBsCalendar) {
                                        NepaliCurrencyFormatter.formatReminderDateTime(
                                            timestampMillis = effectiveMillis,
                                            isNepaliMode = isNepaliMode,
                                            useBsCalendar = useBsCalendar,
                                        )
                                    }
                                    val repStr = if (isNepaliMode) reminder.repeat.neLabel else reminder.repeat.enLabel
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = timeStr,
                                            fontFamily = bodyFont,
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Repeat,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = repStr,
                                            fontFamily = bodyFont,
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (reminder.amount > 0.0 || reminder.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        val detail = buildString {
                                            if (reminder.amount > 0.0) {
                                                append(
                                                    NepaliCurrencyFormatter.formatRs(
                                                        reminder.amount,
                                                        useNepaliNumbering,
                                                        isNepaliMode = isNepaliMode,
                                                    ),
                                                )
                                            }
                                            if (reminder.note.isNotBlank()) {
                                                if (isNotEmpty()) append("  •  ")
                                                append(reminder.note)
                                            }
                                        }
                                        Text(
                                            text = detail,
                                            fontFamily = bodyFont,
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Switch(
                                    checked = reminder.active,
                                    onCheckedChange = { nextActive ->
                                        if (nextActive) requestNotificationPermissionIfNeeded()
                                        onToggleReminder(reminder, nextActive)
                                    },
                                )

                                IconButton(
                                    onClick = { startEditing(reminder) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_reminder_${reminder.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = KarobarStrings.text("Edit reminder", "रिमाइन्डर सम्पादन", isNepaliMode),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                IconButton(
                                    onClick = { pendingDeleteReminder = reminder },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_reminder_${reminder.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = KarobarStrings.text("Delete reminder", "रिमाइन्डर हटाउनुहोस्", isNepaliMode),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteReminder?.let { reminder ->
        AlertDialog(
            onDismissRequest = { pendingDeleteReminder = null },
            title = {
                Text(
                    text = KarobarStrings.text("Delete Reminder?", "रिमाइन्डर हटाउने?", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Remove \"${reminder.title}\"? You will no longer receive alerts for it.",
                        "\"${reminder.title}\" हटाउने? अब यसको सूचना आउने छैन।",
                        isNepaliMode,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReminder(reminder.id)
                        pendingDeleteReminder = null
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
                TextButton(onClick = { pendingDeleteReminder = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepaliMode),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }
}

private fun reminderCategoryIcon(category: ReminderCategory): ImageVector = when (category) {
    ReminderCategory.SAVINGS -> Icons.Rounded.Savings
    ReminderCategory.BILL -> Icons.AutoMirrored.Rounded.ReceiptLong
    ReminderCategory.BUDGET -> Icons.Rounded.Wallet
    ReminderCategory.GENERAL -> Icons.Rounded.TaskAlt
}

private fun defaultNextReminderMillis(): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    cal.set(Calendar.HOUR_OF_DAY, 9)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
