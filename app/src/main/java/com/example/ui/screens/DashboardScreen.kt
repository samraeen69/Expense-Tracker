package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BanknoteActionCrimson
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter

/**
 * Screen 3 — Nepali Rs. 1,000 Note Inspired Home Dashboard:
 * - Deep maroon header with Namaste greeting, circular Bell alerts button & Theme pill toggle
 * - Banknote Total Balance card with Pagoda & Everest watermarks, Rs. / रु formatting & Eye toggle
 * - 4 floating Quick Action tiles overlapping the curved blush-parchment body
 * - Monthly Spending Plan summary + Nepali Language Pill Slider (Rs. <-> रु / नेपाली) right below it
 * - Recent Transactions list
 */
@Composable
fun DashboardScreen(
    uiState: KarobarUiState,
    onToggleTheme: () -> Unit,
    onToggleNepaliMode: () -> Unit,
    onToggleBalanceHidden: () -> Unit,
    onOpenAlerts: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenCategoryBudgets: () -> Unit,
    onOpenRecurringBills: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    val firstName = uiState.activeUser?.fullName?.trim()?.substringBefore(" ")?.ifBlank { "Friend" } ?: "Samim"
    val recentTransactions = remember(uiState.transactions) { uiState.transactions.take(6) }
    val hasWarningAlert = remember(uiState.alerts) { uiState.alerts.any { it.isWarning } }
    val monthlyBudget = uiState.activeUser?.monthlyBudget ?: 45000.0
    val budgetRatio = (uiState.monthlyExpense / monthlyBudget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
    val animatedBudgetRatio by animateFloatAsState(
        targetValue = budgetRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "dashboardBudgetProgress",
    )
    val usedPercentText = NepaliCurrencyFormatter.formatPercent((budgetRatio * 100).toInt(), isNepali)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        // Maroon Curved Header + Total Balance Card + 4 Overlapping Quick Action Tiles
        item(key = "hero_header") {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Deep Maroon Backdrop extending behind balance card and halfway behind action tiles
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(328.dp)
                        .background(karobarColors.headerMaroon),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_splash_border),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .alpha(0.10f),
                    )
                }

                // Rounded Blush-Parchment Body Sheet rising behind the bottom half of the 4 action tiles
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 278.dp)
                        .height(78.dp),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.background,
                ) {}

                // Foreground Header + Banknote Balance Card + 4 Quick Action Tiles
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp)
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter),
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Top Greeting Row: Namaste, Samim + Stacked Bell & Theme Pill Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = KarobarStrings.text("Namaste,", "नमस्ते,", isNepali),
                                color = Color.White.copy(alpha = 0.92f),
                                fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                                fontSize = 19.sp,
                                lineHeight = 24.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = firstName,
                                color = Color.White,
                                fontFamily = PlayfairDisplayFamily,
                                fontSize = 35.sp,
                                lineHeight = 40.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Circular Notification Bell matching Screen 3
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                    .background(Color.Black.copy(alpha = 0.14f))
                                    .clickable(role = Role.Button, onClick = onOpenAlerts)
                                    .testTag("notifications_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp),
                                )
                                if (hasWarningAlert) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(karobarColors.brassGold),
                                    )
                                }
                            }

                            // Pill Dark/Light Theme Switch matching Screen 3's capsule below bell
                            ThemePillToggle(
                                isDarkTheme = uiState.isDarkTheme,
                                onToggle = onToggleTheme,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Banknote Total Balance Card
                    TotalBalanceBanknoteCard(
                        balance = uiState.totalBalance,
                        monthlyIncome = uiState.monthlyIncome,
                        monthlyExpense = uiState.monthlyExpense,
                        isHidden = uiState.isBalanceHidden,
                        useNepaliNumbering = uiState.useNepaliNumbering,
                        isNepaliMode = isNepali,
                        isDarkTheme = uiState.isDarkTheme,
                        onToggleHidden = onToggleBalanceHidden,
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // 4 Overlapping Quick Action Cards matching Screen 3
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        QuickActionCard(
                            label = KarobarStrings.text("Add expense", "खर्च थप्नुहोस्", isNepali),
                            isNepali = isNepali,
                            isDarkTheme = uiState.isDarkTheme,
                            testTag = "quick_add_expense",
                            onClick = onAddExpense,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (uiState.isDarkTheme) MaterialTheme.colorScheme.onSurface
                                        else InkCharcoal,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = null,
                                    tint = if (uiState.isDarkTheme) MaterialTheme.colorScheme.background else Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        QuickActionCard(
                            label = KarobarStrings.text("Add Income", "आम्दानी थप्नु", isNepali),
                            isNepali = isNepali,
                            isDarkTheme = uiState.isDarkTheme,
                            testTag = "quick_add_income",
                            onClick = onAddIncome,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(BanknoteActionCrimson),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        QuickActionCard(
                            label = KarobarStrings.text("Analytics", "विश्लेषण", isNepali),
                            isNepali = isNepali,
                            isDarkTheme = uiState.isDarkTheme,
                            testTag = "quick_analytics",
                            onClick = onOpenAnalytics,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PieChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        QuickActionCard(
                            label = KarobarStrings.text("Goals", "बचत लक्ष्य", isNepali),
                            isNepali = isNepali,
                            isDarkTheme = uiState.isDarkTheme,
                            testTag = "quick_goals",
                            onClick = onOpenGoals,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ConcentricTargetEmblem(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly Spending Plan Summary Card
        item(key = "budget_pulse") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 8.dp),
                shape = RoundedCornerShape(18.dp),
                color = karobarColors.banknoteCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = KarobarStrings.text("Monthly Spending Plan", "मासिक खर्च योजना", isNepali),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (uiState.currentMonthLabel.isNotBlank()) {
                                Text(
                                    text = uiState.currentMonthLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = if (isNepali) "$usedPercentText प्रयोग" else "$usedPercentText used",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = if (budgetRatio >= 0.85f) karobarColors.expenseRed else karobarColors.incomeGreen,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animatedBudgetRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (budgetRatio >= 0.85f) karobarColors.expenseRed else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        strokeCap = StrokeCap.Round,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${KarobarStrings.text("Spent", "खर्च", isNepali)}: ${
                                if (uiState.isBalanceHidden) NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                                else NepaliCurrencyFormatter.formatRs(
                                    amount = uiState.monthlyExpense,
                                    useNepaliGrouping = uiState.useNepaliNumbering,
                                    isNepaliMode = isNepali,
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${KarobarStrings.text("Limit", "सीमा", isNepali)}: ${
                                if (uiState.isBalanceHidden) NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                                else NepaliCurrencyFormatter.formatRs(
                                    amount = monthlyBudget,
                                    useNepaliGrouping = uiState.useNepaliNumbering,
                                    isNepaliMode = isNepali,
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Nepali / English Pill Slider directly below the Summary Card
        item(key = "nepali_language_slider") {
            NepaliLanguageSliderCard(
                isNepaliMode = isNepali,
                onToggle = onToggleNepaliMode,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 8.dp),
            )
        }

        // Quick Management Row: Category Budgets & Recurring Bills / Income
        item(key = "home_smart_tools_row") {
            val activeRecurringCount = remember(uiState.recurringItems) {
                uiState.recurringItems.count { it.active }
            }
            val overBudgetCount = remember(uiState.categoryBudgetStatuses) {
                uiState.categoryBudgetStatuses.count { it.ratio >= 1.0f }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onOpenCategoryBudgets,
                    shape = RoundedCornerShape(18.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(
                        1.dp,
                        if (overBudgetCount > 0) karobarColors.expenseRed.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_category_budgets_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PieChartOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (overBudgetCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(karobarColors.expenseRedSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (isNepali) "${NepaliCurrencyFormatter.toDevanagariDigits(overBudgetCount.toString(), true)} नाघ्यो" else "$overBudgetCount over",
                                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = karobarColors.expenseRed,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text("Category Budgets", "वर्ग बजेट", isNepali),
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.categoryBudgetStatuses.isEmpty()) {
                                KarobarStrings.text("Set monthly caps", "मासिक सीमा तोक्नुहोस्", isNepali)
                            } else {
                                val c = NepaliCurrencyFormatter.toDevanagariDigits(
                                    uiState.categoryBudgetStatuses.size.toString(),
                                    isNepali,
                                )
                                if (isNepali) "$c वर्गमा सीमा सक्रिय" else "$c categories tracked"
                            },
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    onClick = onOpenRecurringBills,
                    shape = RoundedCornerShape(18.dp),
                    color = karobarColors.banknoteCard,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.dueRecurringCount > 0) karobarColors.brassGold.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_recurring_bills_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(karobarColors.brassGoldSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventRepeat,
                                    contentDescription = null,
                                    tint = karobarColors.brassGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            if (uiState.dueRecurringCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(karobarColors.brassGoldSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (isNepali) "${NepaliCurrencyFormatter.toDevanagariDigits(uiState.dueRecurringCount.toString(), true)} बाँकी" else "${uiState.dueRecurringCount} due",
                                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = karobarColors.brassGold,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text("Recurring Bills", "नियमित बिल", isNepali),
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (activeRecurringCount == 0) {
                                KarobarStrings.text("Rent, internet, salary", "भाडा, नेट, तलब", isNepali)
                            } else {
                                val c = NepaliCurrencyFormatter.toDevanagariDigits(
                                    activeRecurringCount.toString(),
                                    isNepali,
                                )
                                if (isNepali) "$c मासिक नियमित" else "$c active monthly"
                            },
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Recent Transactions Header Row matching Screen 3
        item(key = "recent_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = KarobarStrings.text("Recent Transactions", "हालका कारोबार", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onViewAllTransactions)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("view_all_transactions"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = KarobarStrings.text("View all", "सबै हेर्नुहोस्", isNepali),
                        fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (recentTransactions.isEmpty()) {
            item(key = "empty_transactions") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = karobarColors.banknoteCard,
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text("No transactions yet", "अहिलेसम्म कुनै कारोबार छैन", isNepali),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Tap Add expense or Add Income above to record your first Nepali Rupee entry.",
                                "आफ्नो पहिलो हिसाब राख्न माथिको खर्च वा आम्दानी बटन थिच्नुहोस्।",
                                isNepali,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(recentTransactions, key = { it.id }) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    isHidden = uiState.isBalanceHidden,
                    useNepaliNumbering = uiState.useNepaliNumbering,
                    isNepaliMode = isNepali,
                    useBsCalendar = uiState.useBsCalendar,
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Tactile pill slider right below the Home summary card allowing instant toggle between
 * English (Rs. 1,00,000) and Nepali Devanagari (रु १,००,००० + all Nepali labels).
 */
@Composable
private fun NepaliLanguageSliderCard(
    isNepaliMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val trackColor by animateColorAsState(
        targetValue = if (isNepaliMode) BanknoteActionCrimson else InkCharcoal,
        label = "nepaliTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isNepaliMode) 44.dp else 3.dp,
        animationSpec = spring(),
        label = "nepaliThumb",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Switch, onClick = onToggle)
            .testTag("home_nepali_slider"),
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.banknoteCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isNepaliMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isNepaliMode) "नेपाली भाषा (रु)" else "Nepali Mode (रु)",
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isNepaliMode) "सबै अंक र विवरण नेपालीमा" else "Switch Rs. & numbers to रु नेपाली",
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Capsule Slider matching the theme pill toggle style: Rs. <-> रु
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                // Background labels
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Rs",
                        color = Color.White.copy(alpha = if (isNepaliMode) 0.75f else 0.0f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "रु",
                        color = Color.White.copy(alpha = if (isNepaliMode) 0.0f else 0.85f),
                        fontFamily = DevanagariFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }

                // Sliding thumb badge
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(39.dp)
                        .height(28.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isNepaliMode) "रु" else "Rs.",
                        color = if (isNepaliMode) BanknoteActionCrimson else InkCharcoal,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isNepaliMode) 14.sp else 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalBalanceBanknoteCard(
    balance: Double,
    monthlyIncome: Double,
    monthlyExpense: Double,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    isDarkTheme: Boolean,
    onToggleHidden: () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val cardShape = RoundedCornerShape(24.dp)

    // Memoize ColorFilter and gradient brushes so scrolling never reallocates them.
    // Dark mode lifts the Himalayan ridges into luminous warm champagne-ivory moonlight;
    // Light mode preserves the natural sepia/ink mountain shading with crisp contrast.
    val watermarkColorFilter = remember(isDarkTheme) {
        if (isDarkTheme) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.299f * 0.58f, 0.587f * 0.58f, 0.114f * 0.58f, 0f, 118f,
                        0.299f * 0.50f, 0.587f * 0.50f, 0.114f * 0.50f, 0f, 96f,
                        0.299f * 0.48f, 0.587f * 0.48f, 0.114f * 0.48f, 0f, 90f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        } else {
            null
        }
    }

    val darkCardBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF2E2023),
                Color(0xFF211619),
                Color(0xFF2A1D20),
            ),
        )
    }

    val watermarkMaskBrush = remember {
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.18f to Color.Black.copy(alpha = 0.28f),
                0.48f to Color.Black.copy(alpha = 0.85f),
                0.78f to Color.Black,
                1.0f to Color.Black,
            ),
        )
    }

    val leftTextScrimBrush = remember(isDarkTheme, karobarColors.banknoteCard) {
        val base = if (isDarkTheme) Color(0xFF25191C) else karobarColors.banknoteCard
        Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to base.copy(alpha = 0.55f),
                0.42f to base.copy(alpha = 0.20f),
                0.68f to Color.Transparent,
                1.0f to Color.Transparent,
            ),
        )
    }

    // Solid dark-mode pill palette used in BOTH themes (WCAG AA >= 6.5:1 contrast)
    val solidInflowBg = Color(0xFF143524)
    val solidInflowText = Color(0xFF74E6A4)
    val solidOutflowBg = Color(0xFF421A1F)
    val solidOutflowText = Color(0xFFFF8E95)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("total_balance_card"),
        shape = cardShape,
        color = karobarColors.banknoteCard,
        border = if (isDarkTheme) {
            BorderStroke(1.dp, Color(0x38F5DEC8))
        } else {
            null
        },
        shadowElevation = if (isDarkTheme) 10.dp else 6.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(
                    if (isDarkTheme) Modifier.background(darkCardBrush)
                    else Modifier
                ),
        ) {
            // Himalayan mountain artwork spanning cleanly into the card's rounded 24.dp corners,
            // with tasteful low opacity and soft left feathering for crisp readability in Light & Dark modes.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(cardShape),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_card_mountain_range),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(1f, -0.35f),
                    colorFilter = watermarkColorFilter,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(cardShape)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = watermarkMaskBrush,
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .alpha(if (isDarkTheme) 0.34f else 0.36f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(leftTextScrimBrush),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = KarobarStrings.text("Total Balance", "कुल मौज्दात", isNepaliMode),
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isHidden) {
                                NepaliCurrencyFormatter.maskedAmount(isNepaliMode)
                            } else {
                                NepaliCurrencyFormatter.formatRs(
                                    amount = balance,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                            },
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 31.sp,
                            letterSpacing = (-0.5).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("total_balance_value"),
                        )
                    }

                    IconButton(
                        onClick = onToggleHidden,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_balance_visibility"),
                    ) {
                        Icon(
                            imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_balance),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BalanceMiniPill(
                        label = KarobarStrings.text("Inflow", "आम्दानी", isNepaliMode),
                        value = if (isHidden) "••••" else NepaliCurrencyFormatter.formatRs(
                            amount = monthlyIncome,
                            useNepaliGrouping = useNepaliNumbering,
                            isNepaliMode = isNepaliMode,
                        ),
                        accentColor = solidInflowText,
                        containerColor = solidInflowBg,
                        isNepaliMode = isNepaliMode,
                        modifier = Modifier.weight(1f),
                    )
                    BalanceMiniPill(
                        label = KarobarStrings.text("Outflow", "खर्च", isNepaliMode),
                        value = if (isHidden) "••••" else NepaliCurrencyFormatter.formatRs(
                            amount = monthlyExpense,
                            useNepaliGrouping = useNepaliNumbering,
                            isNepaliMode = isNepaliMode,
                        ),
                        accentColor = solidOutflowText,
                        containerColor = solidOutflowBg,
                        isNepaliMode = isNepaliMode,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceMiniPill(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    isNepaliMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.30f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
            color = accentColor.copy(alpha = 0.95f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickActionCard(
    label: String,
    isNepali: Boolean,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    Surface(
        modifier = modifier
            .height(98.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = karobarColors.actionTile,
        border = if (isDarkTheme) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        } else {
            null
        },
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            iconContent()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConcentricTargetEmblem(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.6.dp.toPx()
        val maxRadius = size.minDimension / 2f - strokeWidth
        drawCircle(color = color, radius = maxRadius, style = Stroke(width = strokeWidth))
        drawCircle(color = color, radius = maxRadius * 0.62f, style = Stroke(width = strokeWidth))
        drawCircle(color = color, radius = maxRadius * 0.25f)
    }
}

@Composable
private fun ThemePillToggle(
    isDarkTheme: Boolean,
    onToggle: () -> Unit,
) {
    val trackColor by animateColorAsState(
        targetValue = if (isDarkTheme) Color(0xFF3A1A1E) else InkCharcoal,
        label = "themeTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isDarkTheme) 22.dp else 2.dp,
        animationSpec = spring(),
        label = "themeThumb",
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Switch, onClick = onToggle)
            .testTag("theme_toggle_pill"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    tint = InkCharcoal,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    transaction: TransactionEntity,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useBsCalendar: Boolean = false,
) {
    val karobarColors = LocalKarobarColors.current
    val isIncome = transaction.transactionType == TransactionType.INCOME
    val accent = if (isIncome) karobarColors.incomeGreen else karobarColors.expenseRed
    val badgeBg = if (isIncome) karobarColors.incomeGreenSoft else karobarColors.expenseRedSoft
    val formattedAmount = if (isHidden) {
        NepaliCurrencyFormatter.maskedAmount(isNepaliMode, short = true)
    } else {
        val signed = if (isIncome) transaction.amount else -transaction.amount
        NepaliCurrencyFormatter.formatRs(
            amount = signed,
            useNepaliGrouping = useNepaliNumbering,
            showSign = true,
            isNepaliMode = isNepaliMode,
        )
    }
    val categoryName = KarobarStrings.categoryLabel(transaction.transactionCategory, isNepaliMode)
    val displayTitle = KarobarStrings.displayTitle(transaction.title, isNepaliMode)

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
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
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
                    val relativeDate = remember(transaction.id, transaction.timestamp, isNepaliMode, useBsCalendar) {
                        NepaliCurrencyFormatter.formatRelativeDate(
                            timestampMillis = transaction.timestamp,
                            isNepaliMode = isNepaliMode,
                            useBsCalendar = useBsCalendar,
                        )
                    }
                    Text(
                        text = relativeDate,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}
