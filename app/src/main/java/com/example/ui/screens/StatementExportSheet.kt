package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionType
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.BikramSambatCalendar
import com.example.util.BsMonthYear
import com.example.util.GeneratedStatement
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import com.example.util.StatementCsvGenerator
import com.example.util.StatementPdfGenerator
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DateRangePreset(val enLabel: String, val neLabel: String) {
    THIS_MONTH("This month", "यो महिना"),
    LAST_MONTH("Last month", "गत महिना"),
    CUSTOM("Custom", "आफूखुसी"),
}

private enum class StatementTypeFilter(val enLabel: String, val neLabel: String) {
    ALL("All", "सबै"),
    EXPENSES("Expenses", "खर्च"),
    INCOME("Income", "आम्दानी"),
}

private enum class ActiveDatePickerTarget {
    NONE,
    FROM,
    TO,
}

private enum class StatementExportFormat(
    val enLabel: String,
    val neLabel: String,
    val mimeType: String,
) {
    PDF("PDF Statement", "PDF विवरण", "application/pdf"),
    CSV("CSV Spreadsheet", "CSV स्प्रेडसिट", "text/csv"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementExportSheet(
    uiState: KarobarUiState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    val useBs = uiState.useBsCalendar
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily

    val initialRange = remember(useBs) { computeThisMonthRange(useBs) }
    var selectedFormat by remember { mutableStateOf(StatementExportFormat.PDF) }
    var selectedPreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var fromMillis by remember(useBs) { mutableLongStateOf(initialRange.first) }
    var toMillis by remember(useBs) { mutableLongStateOf(initialRange.second) }
    var selectedFilter by remember { mutableStateOf(StatementTypeFilter.ALL) }
    var pickerTarget by remember { mutableStateOf(ActiveDatePickerTarget.NONE) }

    var isGenerating by remember { mutableStateOf(false) }
    var generatedStatement by remember { mutableStateOf<GeneratedStatement?>(null) }
    var generatedFormat by remember { mutableStateOf(StatementExportFormat.PDF) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var emptyRangePrompted by remember { mutableStateOf(false) }

    // Matching transactions for the selected range & filter
    val matchingTransactions = remember(uiState.transactions, fromMillis, toMillis, selectedFilter) {
        val start = startOfLocalDay(fromMillis)
        val end = endOfLocalDay(toMillis)
        uiState.transactions.filter { tx ->
            val inRange = tx.timestamp in start..end
            val matchesFilter = when (selectedFilter) {
                StatementTypeFilter.ALL -> true
                StatementTypeFilter.EXPENSES -> tx.transactionType == TransactionType.EXPENSE
                StatementTypeFilter.INCOME -> tx.transactionType == TransactionType.INCOME
            }
            inRange && matchesFilter
        }
    }

    // SAF fallback launchers for API 24-28 (or if user explicitly picks location)
    val createPdfDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val statement = generatedStatement ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    StatementPdfGenerator.copyPdfToUri(context, statement.file, uri)
                }
                feedbackIsError = result.isFailure
                feedbackMessage = if (result.isSuccess) {
                    KarobarStrings.text(
                        "Statement downloaded successfully.",
                        "विवरण सफलतापूर्वक डाउनलोड भयो।",
                        isNepali,
                    )
                } else {
                    KarobarStrings.text(
                        "Could not save file. Please try again.",
                        "फाइल सुरक्षित गर्न सकिएन। कृपया फेरि प्रयास गर्नुहोस्।",
                        isNepali,
                    )
                }
            }
        }
    }

    val createCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        val statement = generatedStatement ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    StatementPdfGenerator.copyPdfToUri(context, statement.file, uri)
                }
                feedbackIsError = result.isFailure
                feedbackMessage = if (result.isSuccess) {
                    KarobarStrings.text(
                        "CSV exported successfully.",
                        "CSV सफलतापूर्वक डाउनलोड भयो।",
                        isNepali,
                    )
                } else {
                    KarobarStrings.text(
                        "Could not save CSV. Please try again.",
                        "CSV सुरक्षित गर्न सकिएन। कृपया फेरि प्रयास गर्नुहोस्।",
                        isNepali,
                    )
                }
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("statement_export_sheet"),
        ) {
            Text(
                text = KarobarStrings.text("Download Statement", "विवरण डाउनलोड", isNepali),
                fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                fontSize = 26.sp,
                fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = KarobarStrings.text(
                    "Export a formatted PDF statement or Excel-ready CSV for any date range.",
                    "कुनै पनि अवधिको कारोबार विवरण PDF वा Excel CSV मा निकाल्नुहोस्।",
                    isNepali,
                ),
                fontFamily = bodyFont,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Format selector: PDF / CSV
            Text(
                text = KarobarStrings.text("Export Format", "फाइल ढाँचा", isNepali),
                fontFamily = bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatementExportFormat.entries.forEach { format ->
                    FilterChip(
                        selected = selectedFormat == format,
                        onClick = {
                            selectedFormat = format
                            generatedStatement = null
                            feedbackMessage = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (format == StatementExportFormat.PDF) {
                                    Icons.Rounded.Description
                                } else {
                                    Icons.Rounded.TableChart
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = if (isNepali) format.neLabel else format.enLabel,
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("statement_format_${format.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick date range chips: This month / Last month / Custom
            Text(
                text = KarobarStrings.text("Date Range", "अवधि छान्नुहोस्", isNepali),
                fontFamily = bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateRangePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            generatedStatement = null
                            feedbackMessage = null
                            emptyRangePrompted = false
                            when (preset) {
                                DateRangePreset.THIS_MONTH -> {
                                    val (from, to) = computeThisMonthRange(useBs)
                                    fromMillis = from
                                    toMillis = to
                                }
                                DateRangePreset.LAST_MONTH -> {
                                    val (from, to) = computeLastMonthRange(useBs)
                                    fromMillis = from
                                    toMillis = to
                                }
                                DateRangePreset.CUSTOM -> {
                                    pickerTarget = ActiveDatePickerTarget.FROM
                                }
                            }
                        },
                        label = {
                            Text(
                                text = if (isNepali) preset.neLabel else preset.enLabel,
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("statement_preset_${preset.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // From & To date picker fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatementDateField(
                    label = KarobarStrings.text("From Date", "सुरु मिति", isNepali),
                    value = StatementPdfGenerator.formatStatementDate(fromMillis, isNepali, useBs),
                    isNepali = isNepali,
                    onClick = { pickerTarget = ActiveDatePickerTarget.FROM },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("statement_from_date"),
                )
                StatementDateField(
                    label = KarobarStrings.text("To Date", "अन्तिम मिति", isNepali),
                    value = StatementPdfGenerator.formatStatementDate(toMillis, isNepali, useBs),
                    isNepali = isNepali,
                    onClick = { pickerTarget = ActiveDatePickerTarget.TO },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("statement_to_date"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Transaction Filter: All / Expenses / Income
            Text(
                text = KarobarStrings.text("Include Transactions", "कारोबार प्रकार", isNepali),
                fontFamily = bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatementTypeFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                            generatedStatement = null
                            feedbackMessage = null
                            emptyRangePrompted = false
                        },
                        label = {
                            Text(
                                text = if (isNepali) filter.neLabel else filter.enLabel,
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("statement_filter_${filter.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Friendly notice when no transactions fall in the selected date range
            if (matchingTransactions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("statement_empty_notice"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = KarobarStrings.text(
                                    "No transactions in this range",
                                    "यो अवधिमा कुनै कारोबार भेटिएन",
                                    isNepali,
                                ),
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = KarobarStrings.text(
                                    "Try picking a wider From/To date range or switching the filter to All.",
                                    "अर्को मिति अवधि छान्नुहोस् वा फिल्टर 'सबै' मा परिवर्तन गर्नुहोस्।",
                                    isNepali,
                                ),
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                val countDisplay = NepaliCurrencyFormatter.toDevanagariDigits(
                    matchingTransactions.size.toString(),
                    isNepali,
                )
                Text(
                    text = if (isNepali) {
                        val fmt = if (selectedFormat == StatementExportFormat.PDF) "PDF" else "CSV"
                        "$countDisplay वटा कारोबार $fmt मा समावेश गरिनेछ"
                    } else {
                        val fmt = if (selectedFormat == StatementExportFormat.PDF) "PDF" else "CSV"
                        "$countDisplay transaction${if (matchingTransactions.size == 1) "" else "s"} ready for $fmt export"
                    },
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Generate PDF / CSV Primary Action
            Button(
                onClick = {
                    if (matchingTransactions.isEmpty()) {
                        emptyRangePrompted = true
                        return@Button
                    }
                    isGenerating = true
                    feedbackMessage = null
                    feedbackIsError = false
                    val targetFormat = selectedFormat
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                if (targetFormat == StatementExportFormat.PDF) {
                                    StatementPdfGenerator.generate(
                                        context = context,
                                        accountHolderName = uiState.activeUser?.fullName ?: "Samim",
                                        transactions = matchingTransactions,
                                        fromDateMillis = fromMillis,
                                        toDateMillis = toMillis,
                                        filterLabel = if (isNepali) selectedFilter.neLabel else selectedFilter.enLabel,
                                        useNepaliNumbering = uiState.useNepaliNumbering,
                                        isNepaliMode = isNepali,
                                        useBsCalendar = useBs,
                                    )
                                } else {
                                    StatementCsvGenerator.generate(
                                        context = context,
                                        transactions = matchingTransactions,
                                        fromDateMillis = fromMillis,
                                        toDateMillis = toMillis,
                                        isNepaliMode = isNepali,
                                        useBsCalendar = useBs,
                                    )
                                }
                            }
                        }
                        isGenerating = false
                        result.onSuccess { statement ->
                            generatedStatement = statement
                            generatedFormat = targetFormat
                            feedbackIsError = false
                        }.onFailure {
                            feedbackIsError = true
                            feedbackMessage = KarobarStrings.text(
                                "Could not generate file. Please try again.",
                                "फाइल तयार गर्न सकिएन। कृपया फेरि प्रयास गर्नुहोस्।",
                                isNepali,
                            )
                        }
                    }
                },
                enabled = !isGenerating && matchingTransactions.isNotEmpty(),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_pdf_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (selectedFormat == StatementExportFormat.PDF) {
                            KarobarStrings.text("Generating PDF...", "PDF बन्दैछ...", isNepali)
                        } else {
                            KarobarStrings.text("Generating CSV...", "CSV बन्दैछ...", isNepali)
                        },
                        fontFamily = bodyFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Icon(
                        imageVector = if (selectedFormat == StatementExportFormat.PDF) {
                            Icons.Rounded.Description
                        } else {
                            Icons.Rounded.TableChart
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedFormat == StatementExportFormat.PDF) {
                            KarobarStrings.text("Generate PDF", "PDF तयार गर्नुहोस्", isNepali)
                        } else {
                            KarobarStrings.text("Generate CSV", "CSV तयार गर्नुहोस्", isNepali)
                        },
                        fontFamily = bodyFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Generated Statement Card: Share + Download
            generatedStatement?.let { statement ->
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("statement_ready_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = karobarColors.incomeGreen,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (generatedFormat == StatementExportFormat.PDF) {
                                        KarobarStrings.text("Statement PDF Ready", "PDF विवरण तयार भयो", isNepali)
                                    } else {
                                        KarobarStrings.text("CSV Spreadsheet Ready", "CSV फाइल तयार भयो", isNepali)
                                    },
                                    fontFamily = bodyFont,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = statement.fileName,
                                    fontFamily = bodyFont,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    StatementPdfGenerator.shareStatementFile(
                                        context = context,
                                        file = statement.file,
                                        mimeType = generatedFormat.mimeType,
                                        isNepaliMode = isNepali,
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_statement_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = KarobarStrings.text("Share", "सेयर", isNepali),
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            Button(
                                onClick = {
                                    fun launchSaf() {
                                        if (generatedFormat == StatementExportFormat.PDF) {
                                            createPdfDocumentLauncher.launch(statement.fileName)
                                        } else {
                                            createCsvDocumentLauncher.launch(statement.fileName)
                                        }
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                StatementPdfGenerator.saveToPublicDownloadsApi29Plus(
                                                    context = context,
                                                    sourceFile = statement.file,
                                                    fileName = statement.fileName,
                                                    mimeType = generatedFormat.mimeType,
                                                )
                                            }
                                            feedbackIsError = false
                                            feedbackMessage = if (result.isSuccess) {
                                                KarobarStrings.text(
                                                    "Saved to Downloads: ${statement.fileName}",
                                                    "Downloads मा सुरक्षित भयो: ${statement.fileName}",
                                                    isNepali,
                                                )
                                            } else {
                                                launchSaf()
                                                null
                                            }
                                        }
                                    } else {
                                        launchSaf()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_statement_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = KarobarStrings.text("Download", "डाउनलोड", isNepali),
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = feedbackMessage.orEmpty(),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (feedbackIsError) MaterialTheme.colorScheme.error else karobarColors.incomeGreen,
                )
            }

            if (emptyRangePrompted && matchingTransactions.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    // Native Material 3 DatePickerDialog for From / To selection
    if (pickerTarget != ActiveDatePickerTarget.NONE) {
        val initialUtcMillis = localMillisToUtcDatePickerMillis(
            if (pickerTarget == ActiveDatePickerTarget.FROM) fromMillis else toMillis,
        )
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { pickerTarget = ActiveDatePickerTarget.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedUtc = datePickerState.selectedDateMillis
                        if (pickedUtc != null) {
                            val pickedLocal = utcDatePickerMillisToLocalMillis(pickedUtc)
                            if (pickerTarget == ActiveDatePickerTarget.FROM) {
                                fromMillis = startOfLocalDay(pickedLocal)
                                if (fromMillis > toMillis) {
                                    toMillis = endOfLocalDay(fromMillis)
                                }
                            } else {
                                toMillis = endOfLocalDay(pickedLocal)
                                if (toMillis < fromMillis) {
                                    fromMillis = startOfLocalDay(toMillis)
                                }
                            }
                            selectedPreset = DateRangePreset.CUSTOM
                            generatedStatement = null
                            feedbackMessage = null
                            emptyRangePrompted = false
                        }
                        pickerTarget = ActiveDatePickerTarget.NONE
                    },
                ) {
                    Text(KarobarStrings.text("OK", "ठीक छ", isNepali))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickerTarget = ActiveDatePickerTarget.NONE }) {
                    Text(KarobarStrings.text("Cancel", "रद्द गर्नुहोस्", isNepali))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun StatementDateField(
    label: String,
    value: String,
    isNepali: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    fontFamily = bodyFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

private fun computeThisMonthRange(useBsCalendar: Boolean): Pair<Long, Long> {
    val nowMillis = System.currentTimeMillis()
    if (useBsCalendar) {
        val bsNow = BikramSambatCalendar.fromMillis(nowMillis)
        if (bsNow != null) {
            val bounds = BikramSambatCalendar.bsMonthBoundsMillis(bsNow.year, bsNow.month)
            if (bounds != null) {
                return bounds.first to endOfLocalDay(nowMillis)
            }
        }
    }
    val start = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return start.timeInMillis to endOfLocalDay(nowMillis)
}

private fun computeLastMonthRange(useBsCalendar: Boolean): Pair<Long, Long> {
    if (useBsCalendar) {
        val bsNow = BikramSambatCalendar.fromMillis(System.currentTimeMillis())
        if (bsNow != null) {
            val prev = BikramSambatCalendar.shiftBsMonth(BsMonthYear(bsNow.year, bsNow.month), -1)
            val bounds = BikramSambatCalendar.bsMonthBoundsMillis(prev.year, prev.month)
            if (bounds != null) {
                return bounds.first to (bounds.second - 1L)
            }
        }
    }
    val start = Calendar.getInstance().apply {
        add(Calendar.MONTH, -1)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val end = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.DAY_OF_MONTH, -1)
    }
    return start.timeInMillis to endOfLocalDay(end.timeInMillis)
}

private fun startOfLocalDay(millis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun endOfLocalDay(millis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

private fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
        )
    }
    return utcCal.timeInMillis
}

private fun utcDatePickerMillisToLocalMillis(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
        )
    }
    return localCal.timeInMillis
}
