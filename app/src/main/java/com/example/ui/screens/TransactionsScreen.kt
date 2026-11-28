package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TransactionCategory
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BanknoteActionCrimson
import com.example.ui.theme.BanknoteDeepMaroon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.GoldBrass
import com.example.ui.theme.IncomeForest
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.viewmodel.CategoryBreakdown
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.BikramSambatCalendar
import com.example.util.BsMonthYear
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class LedgerFilter(val enLabel: String, val neLabel: String) {
    ALL("All", "सबै"),
    EXPENSE("Expenses", "खर्च"),
    INCOME("Income", "आम्दानी"),
}

private val ChartPalette = listOf(
    BanknoteActionCrimson,
    GoldBrass,
    IncomeForest,
    Color(0xFF455A64),
    Color(0xFFB55D3C),
    Color(0xFF7B4B94),
)

private val DarkLedgerExpenseRose = Color(0xFFFF9A94)
private val DarkLedgerIncomeGreen = Color(0xFF7FD6A0)

private data class MonthWindow(
    val label: String,
    val prevLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val prevStartMillis: Long,
    val prevEndMillis: Long,
)

@Composable
fun TransactionsScreen(
    uiState: KarobarUiState,
    onAddTransaction: () -> Unit,
    onDownloadStatement: () -> Unit,
    onToggleBsCalendar: () -> Unit,
    onOpenUdharo: () -> Unit,
    onOpenCategoryBudgets: () -> Unit,
    onOpenRecurringBills: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    val useBs = uiState.useBsCalendar
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LedgerFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<TransactionCategory?>(null) }
    var isAllTimeMode by remember { mutableStateOf(false) }
    var monthOffset by remember { mutableIntStateOf(0) } // 0 = current month, -1 = previous month, etc.

    val monthWindow = remember(monthOffset, useBs, isNepali) {
        computeMonthWindow(monthOffset = monthOffset, useBsCalendar = useBs, isNepali = isNepali)
    }

    val periodTransactions = remember(uiState.transactions, isAllTimeMode, monthWindow) {
        if (isAllTimeMode) {
            uiState.transactions
        } else {
            uiState.transactions.filter { tx ->
                tx.timestamp >= monthWindow.startMillis && tx.timestamp < monthWindow.endMillis
            }
        }
    }

    val prevMonthTransactions = remember(uiState.transactions, isAllTimeMode, monthWindow) {
        if (isAllTimeMode) {
            emptyList()
        } else {
            uiState.transactions.filter { tx ->
                tx.timestamp >= monthWindow.prevStartMillis && tx.timestamp < monthWindow.prevEndMillis
            }
        }
    }

    val periodIncome = remember(periodTransactions) {
        periodTransactions.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
    }
    val periodExpense = remember(periodTransactions) {
        periodTransactions.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val prevMonthExpense = remember(prevMonthTransactions) {
        prevMonthTransactions.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
    }

    val periodBreakdown = remember(periodTransactions) {
        val grouped = periodTransactions
            .filter { it.transactionType == TransactionType.EXPENSE }
            .groupBy { it.transactionCategory }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
        val total = grouped.sumOf { it.value }.coerceAtLeast(1.0)
        grouped.map { (cat, sum) ->
            CategoryBreakdown(
                category = cat,
                amount = sum,
                share = (sum / total).toFloat(),
            )
        }
    }

    val availableCategories = remember(selectedFilter) {
        when (selectedFilter) {
            LedgerFilter.ALL -> TransactionCategory.entries
            LedgerFilter.EXPENSE -> TransactionCategory.forType(TransactionType.EXPENSE)
            LedgerFilter.INCOME -> TransactionCategory.forType(TransactionType.INCOME)
        }
    }

    val filtered = remember(periodTransactions, searchQuery, selectedFilter, selectedCategory, isNepali) {
        periodTransactions.filter { tx ->
            val matchesType = when (selectedFilter) {
                LedgerFilter.ALL -> true
                LedgerFilter.EXPENSE -> tx.transactionType == TransactionType.EXPENSE
                LedgerFilter.INCOME -> tx.transactionType == TransactionType.INCOME
            }
            val matchesCategory = selectedCategory == null || tx.transactionCategory == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                KarobarStrings.displayTitle(tx.title, true).lowercase().contains(q) ||
                tx.transactionCategory.displayName.lowercase().contains(q) ||
                KarobarStrings.categoryLabel(tx.transactionCategory, true).lowercase().contains(q) ||
                tx.note.lowercase().contains(q)
            matchesType && matchesCategory && matchesQuery
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("ledger_screen"),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        // Maroon Header Banner with softly blended Nepali Pagoda watermark
        item(key = "ledger_header") {
            val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
            val pagodaTint = remember {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.299f * 0.55f, 0.587f * 0.55f, 0.114f * 0.55f, 0f, 128f,
                            0.299f * 0.48f, 0.587f * 0.48f, 0.114f * 0.48f, 0f, 108f,
                            0.299f * 0.44f, 0.587f * 0.44f, 0.114f * 0.44f, 0f, 96f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
            val pagodaFeatherBrush = remember {
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.28f to Color.Black.copy(alpha = 0.45f),
                        0.72f to Color.Black.copy(alpha = 0.92f),
                        1.0f to Color.Black,
                    ),
                )
            }
            val headerVeilBrush = remember(karobarColors.headerMaroon) {
                Brush.horizontalGradient(
                    0.0f to karobarColors.headerMaroon.copy(alpha = 0.78f),
                    0.55f to karobarColors.headerMaroon.copy(alpha = 0.42f),
                    0.85f to karobarColors.headerMaroon.copy(alpha = 0.14f),
                    1.0f to karobarColors.headerMaroon.copy(alpha = 0.08f),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(
                        color = karobarColors.headerMaroon,
                        shape = headerShape,
                    ),
            ) {
                // Strictly clipped inside the rounded maroon header — never overflows below
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(headerShape),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_card_pagoda),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomEnd,
                        colorFilter = pagodaTint,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .fillMaxHeight()
                            .offset(x = 12.dp, y = 4.dp)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = pagodaFeatherBrush,
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            .alpha(if (uiState.isDarkTheme) 0.17f else 0.21f),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(headerVeilBrush),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = KarobarStrings.text("Hisab-Kitab", "हिसाब-किताब", isNepali),
                                color = Color.White.copy(alpha = 0.8f),
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                            )
                            Text(
                                text = KarobarStrings.text("Ledger and Analytics", "कारोबार र विश्लेषण", isNepali),
                                color = Color.White,
                                fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                                fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 28.sp,
                                lineHeight = 32.sp,
                                letterSpacing = 0.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onDownloadStatement,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ledger_download_statement_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = KarobarStrings.text(
                                            "Download statement",
                                            "विवरण डाउनलोड",
                                            isNepali,
                                        ),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onAddTransaction,
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("ledger_add_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = KarobarStrings.text("Add transaction", "कारोबार थप्नुहोस्", isNepali),
                                        tint = BanknoteDeepMaroon,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        textStyle = TextStyle(
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = Color.White,
                        ),
                        placeholder = {
                            Text(
                                text = KarobarStrings.text("Search chiya, rent, salary...", "चिया, भाडा, तलब खोज्नुहोस्...", isNepali),
                                color = Color.White.copy(alpha = 0.65f),
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = KarobarStrings.text("Clear search", "खोजी मेटाउनुहोस्", isNepali),
                                        tint = Color.White,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.7f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            cursorColor = Color.White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.16f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.12f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_search_input"),
                    )
                }
            }
        }

        // Month-by-Month Browsing, Comparison & Bikram Sambat (BS/AD) Calendar Switcher
        item(key = "month_browser_card") {
            MonthComparisonCard(
                isAllTime = isAllTimeMode,
                monthLabel = monthWindow.label,
                prevMonthLabel = monthWindow.prevLabel,
                canGoNext = monthOffset < 0,
                periodIncome = periodIncome,
                periodExpense = periodExpense,
                prevMonthExpense = prevMonthExpense,
                isHidden = uiState.isBalanceHidden,
                useNepaliNumbering = uiState.useNepaliNumbering,
                isNepaliMode = isNepali,
                useBsCalendar = useBs,
                onToggleBsCalendar = onToggleBsCalendar,
                onSelectAllTime = { isAllTimeMode = !isAllTimeMode },
                onPrevMonth = {
                    isAllTimeMode = false
                    monthOffset -= 1
                },
                onNextMonth = {
                    if (monthOffset < 0) {
                        isAllTimeMode = false
                        monthOffset += 1
                    }
                },
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
            )
        }

        // Category Spending Donut Analytics Card (reflects selected month or All Time)
        if (periodBreakdown.isNotEmpty()) {
            item(key = "analytics_card") {
                CategoryAnalyticsCard(
                    breakdown = periodBreakdown,
                    totalExpense = periodExpense,
                    isHidden = uiState.isBalanceHidden,
                    useNepaliNumbering = uiState.useNepaliNumbering,
                    isNepaliMode = isNepali,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }

        // Udharo / Len-Den Quick Strip (replaces Reminders in Hisab-Kitab)
        item(key = "ledger_udharo_strip") {
            UdharoStripCard(
                entries = uiState.udharoEntries,
                isHidden = uiState.isBalanceHidden,
                isNepaliMode = isNepali,
                useNepaliNumbering = uiState.useNepaliNumbering,
                onClick = onOpenUdharo,
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (periodBreakdown.isEmpty()) 8.dp else 4.dp,
                    bottom = 6.dp,
                ),
            )
        }

        // Compact Shortcut Pills for Category Budgets & Recurring Bills
        item(key = "ledger_budget_recurring_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onOpenCategoryBudgets,
                    shape = RoundedCornerShape(14.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_category_budgets_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PieChartOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = KarobarStrings.text("Category Budgets", "वर्ग बजेट", isNepali),
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onOpenRecurringBills,
                    shape = RoundedCornerShape(14.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.dueRecurringCount > 0) karobarColors.brassGold.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ledger_recurring_bills_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            tint = karobarColors.brassGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.dueRecurringCount > 0) {
                                val n = NepaliCurrencyFormatter.toDevanagariDigits(uiState.dueRecurringCount.toString(), isNepali)
                                if (isNepali) "नियमित ($n बाँकी)" else "Recurring ($n due)"
                            } else {
                                KarobarStrings.text("Recurring Bills", "नियमित बिल", isNepali)
                            },
                            fontFamily = bodyFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Type Filter Chips
        item(key = "filter_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LedgerFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedFilter = filter
                            if (selectedCategory != null) {
                                val stillValid = when (filter) {
                                    LedgerFilter.ALL -> true
                                    LedgerFilter.EXPENSE -> selectedCategory!!.defaultType == TransactionType.EXPENSE
                                    LedgerFilter.INCOME -> selectedCategory!!.defaultType == TransactionType.INCOME
                                }
                                if (!stillValid) selectedCategory = null
                            }
                        },
                        label = {
                            Text(
                                text = if (isNepali) filter.neLabel else filter.enLabel,
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                    )
                }
            }
        }

        // Category Filter Chips
        item(key = "category_filter_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "cat_all") {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = {
                            Text(
                                text = KarobarStrings.text("All Categories", "सबै वर्ग", isNepali),
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("ledger_category_filter_all"),
                    )
                }
                items(availableCategories, key = { it.name }) { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategory = if (isSelected) null else cat
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        label = {
                            Text(
                                text = KarobarStrings.categoryLabel(cat, isNepali),
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("ledger_category_filter_${cat.name.lowercase()}"),
                    )
                }
            }
        }

        // Filtered Transactions List
        if (filtered.isEmpty()) {
            item(key = "no_matches") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = karobarColors.banknoteCard,
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = KarobarStrings.text("No matching entries", "मिल्ने कारोबार भेटिएन", isNepali),
                            fontFamily = bodyFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Try switching months, adjusting your filter, or adding a new transaction.",
                                "अर्को महिना हेर्नुहोस्, फिल्टर परिवर्तन गर्नुहोस् वा नयाँ कारोबार थप्नुहोस्।",
                                isNepali,
                            ),
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                LedgerTransactionRowCard(
                    transaction = tx,
                    isHidden = uiState.isBalanceHidden,
                    useNepaliNumbering = uiState.useNepaliNumbering,
                    isNepaliMode = isNepali,
                    useBsCalendar = useBs,
                    isDarkTheme = uiState.isDarkTheme,
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun MonthComparisonCard(
    isAllTime: Boolean,
    monthLabel: String,
    prevMonthLabel: String,
    canGoNext: Boolean,
    periodIncome: Double,
    periodExpense: Double,
    prevMonthExpense: Double,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    useBsCalendar: Boolean,
    onToggleBsCalendar: () -> Unit,
    onSelectAllTime: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val netAmount = periodIncome - periodExpense

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("month_comparison_card"),
        shape = RoundedCornerShape(20.dp),
        color = karobarColors.banknoteCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            // Top bar: Month Stepper + All Time + BS/AD toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("month_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = KarobarStrings.text("Previous month", "अघिल्लो महिना", isNepaliMode),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Text(
                        text = if (isAllTime) {
                            KarobarStrings.text("All Time", "सम्पूर्ण समय", isNepaliMode)
                        } else {
                            monthLabel
                        },
                        fontFamily = bodyFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .weight(1f, fill = false),
                    )

                    IconButton(
                        onClick = onNextMonth,
                        enabled = canGoNext && !isAllTime,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("month_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = KarobarStrings.text("Next month", "अर्को महिना", isNepaliMode),
                            tint = if (canGoNext && !isAllTime) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // All Time / Monthly Pill
                    Surface(
                        onClick = onSelectAllTime,
                        shape = CircleShape,
                        color = if (isAllTime) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.testTag("ledger_all_time_toggle"),
                    ) {
                        Text(
                            text = KarobarStrings.text("All", "सबै", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAllTime) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }

                    // Bikram Sambat (BS) / Gregorian (AD) Toggle Pill
                    Surface(
                        onClick = onToggleBsCalendar,
                        shape = CircleShape,
                        color = if (useBsCalendar) {
                            karobarColors.brassGoldSoft
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (useBsCalendar) {
                            BorderStroke(1.dp, karobarColors.brassGold.copy(alpha = 0.65f))
                        } else {
                            null
                        },
                        modifier = Modifier.testTag("ledger_bs_calendar_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = KarobarStrings.text("Toggle Bikram Sambat calendar", "बिक्रम संवत् मिति बदल्नुहोस्", isNepaliMode),
                                tint = if (useBsCalendar) karobarColors.brassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (useBsCalendar) {
                                    if (isNepaliMode) "बि.सं." else "BS"
                                } else {
                                    if (isNepaliMode) "ई.सं." else "AD"
                                },
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (useBsCalendar) karobarColors.brassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Mini KPI Columns: Income, Expense, Net
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PeriodMetricPill(
                    label = KarobarStrings.text("Income", "आम्दानी", isNepaliMode),
                    value = if (isHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(periodIncome, useNepaliNumbering, isNepaliMode = isNepaliMode)
                    },
                    accent = karobarColors.incomeGreen,
                    bg = karobarColors.incomeGreenSoft,
                    bodyFont = bodyFont,
                    modifier = Modifier.weight(1f),
                )
                PeriodMetricPill(
                    label = KarobarStrings.text("Expense", "खर्च", isNepaliMode),
                    value = if (isHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(periodExpense, useNepaliNumbering, isNepaliMode = isNepaliMode)
                    },
                    accent = karobarColors.expenseRed,
                    bg = karobarColors.expenseRedSoft,
                    bodyFont = bodyFont,
                    modifier = Modifier.weight(1f),
                )
                PeriodMetricPill(
                    label = KarobarStrings.text("Net", "बचत", isNepaliMode),
                    value = if (isHidden) {
                        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
                    } else {
                        NepaliCurrencyFormatter.formatRs(netAmount, useNepaliNumbering, showSign = true, isNepaliMode = isNepaliMode)
                    },
                    accent = if (netAmount >= 0.0) karobarColors.incomeGreen else karobarColors.expenseRed,
                    bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    bodyFont = bodyFont,
                    modifier = Modifier.weight(1f),
                )
            }

            // Month-over-Month Comparison Delta Banner
            if (!isAllTime) {
                Spacer(modifier = Modifier.height(10.dp))
                val comparisonText: String
                val isPositiveTrend: Boolean
                when {
                    prevMonthExpense <= 0.0 && periodExpense <= 0.0 -> {
                        comparisonText = KarobarStrings.text(
                            "No spending recorded in $monthLabel or $prevMonthLabel",
                            "$monthLabel र $prevMonthLabel मा खर्च दर्ता भएको छैन",
                            isNepaliMode,
                        )
                        isPositiveTrend = true
                    }
                    prevMonthExpense <= 0.0 -> {
                        comparisonText = KarobarStrings.text(
                            "No expenses in $prevMonthLabel to compare",
                            "$prevMonthLabel मा तुलना गर्न खर्च छैन",
                            isNepaliMode,
                        )
                        isPositiveTrend = true
                    }
                    else -> {
                        val delta = periodExpense - prevMonthExpense
                        val pct = ((abs(delta) / prevMonthExpense) * 100.0).roundToInt()
                        val pctLabel = NepaliCurrencyFormatter.formatPercent(pct, isNepaliMode)
                        isPositiveTrend = delta <= 0.0
                        comparisonText = if (delta <= 0.0) {
                            if (isNepaliMode) "$prevMonthLabel भन्दा $pctLabel कम खर्च"
                            else "$pctLabel less spent than $prevMonthLabel"
                        } else {
                            if (isNepaliMode) "$prevMonthLabel भन्दा $pctLabel बढी खर्च"
                            else "$pctLabel more spent than $prevMonthLabel"
                        }
                    }
                }

                val trendColor = if (isPositiveTrend) karobarColors.incomeGreen else karobarColors.expenseRed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(trendColor.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isPositiveTrend) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = trendColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = comparisonText,
                        fontFamily = bodyFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = trendColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodMetricPill(
    label: String,
    value: String,
    accent: Color,
    bg: Color,
    bodyFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontFamily = bodyFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = accent.copy(alpha = 0.88f),
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = bodyFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun computeMonthWindow(
    monthOffset: Int,
    useBsCalendar: Boolean,
    isNepali: Boolean,
): MonthWindow {
    if (useBsCalendar) {
        val nowBs = BikramSambatCalendar.fromMillis(System.currentTimeMillis())
        if (nowBs != null) {
            val selected = BikramSambatCalendar.shiftBsMonth(BsMonthYear(nowBs.year, nowBs.month), monthOffset)
            val prev = BikramSambatCalendar.shiftBsMonth(selected, -1)
            val curBounds = BikramSambatCalendar.bsMonthBoundsMillis(selected.year, selected.month)
            val prevBounds = BikramSambatCalendar.bsMonthBoundsMillis(prev.year, prev.month)
            if (curBounds != null && prevBounds != null) {
                return MonthWindow(
                    label = BikramSambatCalendar.formatBsMonthHeader(selected, isNepali),
                    prevLabel = BikramSambatCalendar.monthName(prev.month, isNepali),
                    startMillis = curBounds.first,
                    endMillis = curBounds.second,
                    prevStartMillis = prevBounds.first,
                    prevEndMillis = prevBounds.second,
                )
            }
        }
    }

    val startCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.MONTH, monthOffset)
    }
    val endCal = (startCal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
    val prevCal = (startCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }

    val label = if (isNepali) {
        val neMonths = arrayOf(
            "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
            "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर",
        )
        val yr = NepaliCurrencyFormatter.toDevanagariDigits(startCal.get(Calendar.YEAR).toString(), true)
        "${neMonths[startCal.get(Calendar.MONTH)]} $yr"
    } else {
        SimpleDateFormat("MMM yyyy", Locale.US).format(Date(startCal.timeInMillis))
    }

    val prevLabel = if (isNepali) {
        val neMonths = arrayOf(
            "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
            "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर",
        )
        neMonths[prevCal.get(Calendar.MONTH)]
    } else {
        SimpleDateFormat("MMM", Locale.US).format(Date(prevCal.timeInMillis))
    }

    return MonthWindow(
        label = label,
        prevLabel = prevLabel,
        startMillis = startCal.timeInMillis,
        endMillis = endCal.timeInMillis,
        prevStartMillis = prevCal.timeInMillis,
        prevEndMillis = startCal.timeInMillis,
    )
}

@Composable
private fun LedgerTransactionRowCard(
    transaction: TransactionEntity,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    useBsCalendar: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val isIncome = transaction.transactionType == TransactionType.INCOME
    val iconAccent = if (isIncome) karobarColors.incomeGreen else karobarColors.expenseRed
    val badgeBg = if (isIncome) karobarColors.incomeGreenSoft else karobarColors.expenseRedSoft
    val amountColor = if (isDarkTheme) {
        if (isIncome) DarkLedgerIncomeGreen else DarkLedgerExpenseRose
    } else {
        iconAccent
    }
    val formattedAmount = if (isHidden) {
        val sign = if (isIncome) "+" else "\u2212"
        "$sign${NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)}"
    } else {
        val raw = NepaliCurrencyFormatter.formatRs(
            amount = transaction.amount,
            useNepaliGrouping = useNepaliNumbering,
            showSign = false,
            isNepaliMode = isNepaliMode,
        )
        val sign = if (isIncome) "+" else "\u2212"
        "$sign$raw"
    }
    val categoryName = KarobarStrings.categoryLabel(transaction.transactionCategory, isNepaliMode)
    val displayTitle = KarobarStrings.displayTitle(transaction.title, isNepaliMode)
    val relativeDate = remember(transaction.id, transaction.timestamp, isNepaliMode, useBsCalendar) {
        NepaliCurrencyFormatter.formatRelativeDate(
            timestampMillis = transaction.timestamp,
            isNepaliMode = isNepaliMode,
            useBsCalendar = useBsCalendar,
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("transaction_card_${transaction.id}"),
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.banknoteCard,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = categoryIcon(transaction.transactionCategory),
                    contentDescription = categoryName,
                    tint = iconAccent,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    fontFamily = bodyFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = categoryName,
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = relativeDate,
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = formattedAmount,
                style = TextStyle(
                    fontFamily = bodyFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CategoryAnalyticsCard(
    breakdown: List<CategoryBreakdown>,
    totalExpense: Double,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val topSlices = remember(breakdown) { breakdown.take(5) }
    val sweepFraction = remember { Animatable(0f) }

    LaunchedEffect(topSlices) {
        sweepFraction.snapTo(0.15f)
        sweepFraction.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = karobarColors.banknoteCard,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = KarobarStrings.text("Spending Breakdown", "खर्चको विवरण", isNepaliMode),
                fontFamily = bodyFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Smoothly animated Donut Chart drawn cleanly with Compose Canvas
                Box(
                    modifier = Modifier.size(122.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 18.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val progress = sweepFraction.value
                        var startAngle = -90f
                        topSlices.forEachIndexed { idx, item ->
                            val fullSweep = (item.share * 360f).coerceAtLeast(6f)
                            val drawnSweep = (fullSweep * progress - 3f).coerceAtLeast(1.5f)
                            drawArc(
                                color = ChartPalette[idx % ChartPalette.size],
                                startAngle = startAngle,
                                sweepAngle = drawnSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                            )
                            startAngle += fullSweep * progress
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = KarobarStrings.text("Spent", "खर्च", isNepaliMode),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (isHidden) {
                                "••••"
                            } else {
                                NepaliCurrencyFormatter.formatCompactNumber(
                                    amount = totalExpense,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                            },
                            style = TextStyle(
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Legend Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    topSlices.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ChartPalette[idx % ChartPalette.size]),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = KarobarStrings.categoryLabel(item.category, isNepaliMode),
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = NepaliCurrencyFormatter.formatPercent((item.share * 100).toInt(), isNepaliMode),
                                style = TextStyle(
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
