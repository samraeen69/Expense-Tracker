package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SavingsGoalEntity
import com.example.ui.theme.BanknoteDeepMaroon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.GoldBrass
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    uiState: KarobarUiState,
    onAddGoal: (title: String, target: Double, initialSaved: Double, iconName: String, deadline: String) -> Unit,
    onUpdateGoal: (goalId: String, title: String, target: Double, saved: Double, iconName: String, deadline: String) -> Unit,
    onDepositToGoal: (goalId: String, amount: Double, recordAsExpense: Boolean) -> Unit,
    onDeleteGoal: (goalId: String) -> Unit,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val karobarColors = LocalKarobarColors.current
    val isNepali = uiState.isNepaliMode
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var depositingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    val totalSaved = remember(uiState.goals) { uiState.goals.sumOf { it.savedAmount } }
    val totalTarget = remember(uiState.goals) { uiState.goals.sumOf { it.targetAmount } }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("goals_screen"),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        item(key = "goals_header") {
            val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
            val mountainTint = remember {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.299f * 0.56f, 0.587f * 0.56f, 0.114f * 0.56f, 0f, 126f,
                            0.299f * 0.48f, 0.587f * 0.48f, 0.114f * 0.48f, 0f, 106f,
                            0.299f * 0.45f, 0.587f * 0.45f, 0.114f * 0.45f, 0f, 96f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            }
            val mountainFeatherBrush = remember {
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.22f to Color.Black.copy(alpha = 0.35f),
                        0.60f to Color.Black.copy(alpha = 0.88f),
                        1.0f to Color.Black,
                    ),
                )
            }
            val headerVeilBrush = remember(karobarColors.headerMaroon) {
                Brush.horizontalGradient(
                    0.0f to karobarColors.headerMaroon.copy(alpha = 0.78f),
                    0.50f to karobarColors.headerMaroon.copy(alpha = 0.44f),
                    0.82f to karobarColors.headerMaroon.copy(alpha = 0.16f),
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
                        painter = painterResource(id = R.drawable.img_card_mountain_range),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(1f, -0.20f),
                        colorFilter = mountainTint,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(headerShape)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = mountainFeatherBrush,
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            .alpha(if (uiState.isDarkTheme) 0.19f else 0.23f),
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
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = if (isNepali) {
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(fontFamily = DevanagariFamily)) {
                                            append("भोलिको बचत")
                                        }
                                    }
                                } else {
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(fontFamily = DevanagariFamily)) {
                                            append("भोलिको बचत")
                                        }
                                        withStyle(SpanStyle(fontFamily = InterFamily)) {
                                            append(" • Future Savings")
                                        }
                                    }
                                },
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = KarobarStrings.text("Bachat Goals", "बचत लक्ष्य", isNepali),
                                color = Color.White,
                                fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                                fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 28.sp,
                                letterSpacing = 0.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val activeReminderCount = remember(uiState.reminders) {
                                uiState.reminders.count { it.active }
                            }
                            Surface(
                                onClick = onOpenReminders,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("goals_reminders_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = KarobarStrings.text("Reminders", "रिमाइन्डर", isNepali),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    if (activeReminderCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 8.dp, end = 8.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(GoldBrass),
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = { showCreateSheet = true },
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("create_goal_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = KarobarStrings.text("New savings goal", "नयाँ बचत लक्ष्य", isNepali),
                                        tint = BanknoteDeepMaroon,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = KarobarStrings.text("Total Saved", "कुल बचत", isNepali),
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.sp,
                                )
                                Text(
                                    text = if (uiState.isBalanceHidden) {
                                        NepaliCurrencyFormatter.maskedAmount(isNepali)
                                    } else {
                                        NepaliCurrencyFormatter.formatRs(
                                            amount = totalSaved,
                                            useNepaliGrouping = uiState.useNepaliNumbering,
                                            isNepaliMode = isNepali,
                                        )
                                    },
                                    color = Color.White,
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = KarobarStrings.text("Combined Target", "कुल लक्ष्य", isNepali),
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontFamily = bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.sp,
                                )
                                Text(
                                    text = if (uiState.isBalanceHidden) {
                                        NepaliCurrencyFormatter.maskedAmount(isNepali)
                                    } else {
                                        NepaliCurrencyFormatter.formatRs(
                                            amount = totalTarget,
                                            useNepaliGrouping = uiState.useNepaliNumbering,
                                            isNepaliMode = isNepali,
                                        )
                                    },
                                    color = Color.White.copy(alpha = 0.95f),
                                    style = TextStyle(
                                        fontFamily = bodyFont,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        item(key = "goals_reminders_strip") {
            RemindersStripCard(
                reminders = uiState.reminders,
                isNepaliMode = isNepali,
                useNepaliNumbering = uiState.useNepaliNumbering,
                useBsCalendar = uiState.useBsCalendar,
                onClick = onOpenReminders,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }

        if (uiState.goals.isEmpty()) {
            item(key = "empty_goals") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = karobarColors.banknoteCard,
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = KarobarStrings.text("Start your first Bachat goal", "आफ्नो पहिलो बचत लक्ष्य बनाउनुहोस्", isNepali),
                            fontFamily = bodyFont,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Save steadily for an emergency fund, Himalayan trek, Dashain, or a new bike.",
                                "आकस्मिक कोष, हिमाल यात्रा, दशैं वा सवारी साधनको लागि नियमित बचत गर्नुहोस्।",
                                isNepali,
                            ),
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = { showCreateSheet = true }, shape = RoundedCornerShape(50)) {
                            Text(
                                text = KarobarStrings.text("Create Savings Goal", "नयाँ लक्ष्य बनाउनुहोस्", isNepali),
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.sp,
                            )
                        }
                    }
                }
            }
        } else {
            items(uiState.goals, key = { it.id }) { goal ->
                GoalCard(
                    goal = goal,
                    isHidden = uiState.isBalanceHidden,
                    useNepaliNumbering = uiState.useNepaliNumbering,
                    isNepaliMode = isNepali,
                    isDarkTheme = uiState.isDarkTheme,
                    onDepositClick = { depositingGoal = goal },
                    onEditClick = { editingGoal = goal },
                    onDeleteClick = { deletingGoal = goal },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp),
                )
            }
        }
    }

    if (showCreateSheet || editingGoal != null) {
        val currentEdit = editingGoal
        ModalBottomSheet(
            onDismissRequest = {
                showCreateSheet = false
                editingGoal = null
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            GoalEditorSheetContent(
                existingGoal = currentEdit,
                isNepali = isNepali,
                onSubmit = { title, target, saved, icon, deadline ->
                    if (currentEdit == null) {
                        onAddGoal(title, target, saved, icon, deadline)
                    } else {
                        onUpdateGoal(currentEdit.id, title, target, saved, icon, deadline)
                    }
                    showCreateSheet = false
                    editingGoal = null
                },
            )
        }
    }

    depositingGoal?.let { goal ->
        ModalBottomSheet(
            onDismissRequest = { depositingGoal = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            DepositGoalSheetContent(
                goal = goal,
                useNepaliNumbering = uiState.useNepaliNumbering,
                isNepali = isNepali,
                onConfirm = { amount, recordTx ->
                    onDepositToGoal(goal.id, amount, recordTx)
                    depositingGoal = null
                },
            )
        }
    }

    deletingGoal?.let { goal ->
        val displayTitle = KarobarStrings.displayTitle(goal.title, isNepali)
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            title = {
                Text(
                    text = KarobarStrings.text("Delete Bachat Goal?", "बचत लक्ष्य हटाउने?", isNepali),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Remove \"$displayTitle\"? Your existing ledger transactions will not be affected.",
                        "\"$displayTitle\" हटाउने? तपाईंका पुराना कारोबारहरूमा असर पर्ने छैन।",
                        isNepali,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGoal(goal.id)
                        deletingGoal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(
                        text = KarobarStrings.text("Delete", "हटाउनुहोस्", isNepali),
                        fontFamily = bodyFont,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingGoal = null }) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द", isNepali),
                        fontFamily = bodyFont,
                    )
                }
            },
        )
    }
}

@Composable
private fun GoalCard(
    goal: SavingsGoalEntity,
    isHidden: Boolean,
    useNepaliNumbering: Boolean,
    isNepaliMode: Boolean,
    isDarkTheme: Boolean,
    onDepositClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily
    val pctText = NepaliCurrencyFormatter.formatPercent((goal.progress * 100).toInt(), isNepaliMode)
    val remaining = (goal.targetAmount - goal.savedAmount).coerceAtLeast(0.0)
    val displayTitle = KarobarStrings.displayTitle(goal.title, isNepaliMode)
    val displayDeadline = KarobarStrings.displayDeadline(goal.deadlineLabel, isNepaliMode)
    val animatedProgress by animateFloatAsState(
        targetValue = goal.progress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "goalProgress_${goal.id}",
    )

    val addSavingsContainer = if (isDarkTheme) Color(0xFF4C252B) else Color(0xFFF6DFDD)
    val addSavingsContent = if (isDarkTheme) Color(0xFFF8DFDA) else Color(0xFF881B22)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("goal_card_${goal.id}"),
        shape = RoundedCornerShape(22.dp),
        color = karobarColors.banknoteCard,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(karobarColors.brassGoldSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = goalIcon(goal.iconName),
                        contentDescription = null,
                        tint = karobarColors.brassGold,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        fontFamily = bodyFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isNepaliMode) "$displayDeadline • $pctText पूरा" else "$displayDeadline • $pctText funded",
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_goal_${goal.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = KarobarStrings.text("Edit goal", "लक्ष्य सम्पादन", isNepaliMode),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_goal_${goal.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = KarobarStrings.text("Delete goal", "लक्ष्य हटाउनुहोस्", isNepaliMode),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = if (goal.progress >= 1f) karobarColors.incomeGreen else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                strokeCap = StrokeCap.Round,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isHidden) {
                            NepaliCurrencyFormatter.maskedAmount(isNepaliMode)
                        } else {
                            val amt = NepaliCurrencyFormatter.formatRs(
                                amount = goal.savedAmount,
                                useNepaliGrouping = useNepaliNumbering,
                                isNepaliMode = isNepaliMode,
                            )
                            if (isNepaliMode) "$amt जम्मा" else "$amt saved"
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
                    Text(
                        text = when {
                            remaining <= 0.0 -> KarobarStrings.text("Goal reached!", "लक्ष्य पूरा भयो!", isNepaliMode)
                            isHidden -> if (isNepaliMode) "${NepaliCurrencyFormatter.maskedAmount(true, short = true)} बाँकी"
                            else "${NepaliCurrencyFormatter.maskedAmount(false, short = true)} to go"
                            else -> {
                                val rem = NepaliCurrencyFormatter.formatRs(
                                    amount = remaining,
                                    useNepaliGrouping = useNepaliNumbering,
                                    isNepaliMode = isNepaliMode,
                                )
                                if (isNepaliMode) "$rem बाँकी" else "$rem to go"
                            }
                        },
                        style = TextStyle(
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onDepositClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = addSavingsContainer,
                        contentColor = addSavingsContent,
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("deposit_goal_${goal.id}"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = KarobarStrings.text("Add Savings", "बचत थप्नुहोस्", isNepaliMode),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalEditorSheetContent(
    existingGoal: SavingsGoalEntity?,
    isNepali: Boolean,
    onSubmit: (String, Double, Double, String, String) -> Unit,
) {
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily
    val isEditing = existingGoal != null

    var title by remember(existingGoal?.id) { mutableStateOf(existingGoal?.title ?: "") }
    var targetText by remember(existingGoal?.id) {
        mutableStateOf(
            existingGoal?.targetAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "",
        )
    }
    var savedText by remember(existingGoal?.id) {
        mutableStateOf(
            existingGoal?.savedAmount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "0",
        )
    }
    var deadline by remember(existingGoal?.id) {
        mutableStateOf(existingGoal?.deadlineLabel ?: if (isNepali) "यो वर्ष" else "This Year")
    }
    var selectedIcon by remember(existingGoal?.id) { mutableStateOf(existingGoal?.iconName ?: "mountain") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf(
        "mountain" to KarobarStrings.text("Trek / Travel", "यात्रा", isNepali),
        "shield" to KarobarStrings.text("Emergency", "आकस्मिक", isNepali),
        "temple" to KarobarStrings.text("Festival", "चाडपर्व", isNepali),
        "bike" to KarobarStrings.text("Vehicle", "सवारी", isNepali),
    )

    val fieldStyle = TextStyle(
        fontFamily = bodyFont,
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
    )
    val amountFieldStyle = TextStyle(
        fontFamily = bodyFont,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum",
    )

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
            text = if (isEditing) {
                KarobarStrings.text("Edit Bachat Goal", "बचत लक्ष्य सम्पादन", isNepali)
            } else {
                KarobarStrings.text("New Bachat Goal", "नयाँ बचत लक्ष्य", isNepali)
            },
            fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
            fontSize = 24.sp,
            fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                validationError = null
            },
            textStyle = fieldStyle,
            label = {
                Text(
                    KarobarStrings.text("Goal Name", "लक्ष्यको नाम", isNepali),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                )
            },
            placeholder = {
                Text(
                    KarobarStrings.text("e.g., Mustang Trip, Emergency Fund", "जस्तै: मुस्ताङ यात्रा, आकस्मिक कोष", isNepali),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                    letterSpacing = 0.sp,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_title_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = targetText,
                onValueChange = { value ->
                    targetText = NepaliCurrencyFormatter.sanitizeDecimalInput(value)
                    validationError = null
                },
                textStyle = amountFieldStyle,
                label = {
                    Text(
                        KarobarStrings.text("Target (Rs.)", "लक्ष्य रकम (रु)", isNepali),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("goal_target_input"),
            )
            OutlinedTextField(
                value = savedText,
                onValueChange = { value ->
                    savedText = NepaliCurrencyFormatter.sanitizeDecimalInput(value)
                    validationError = null
                },
                textStyle = amountFieldStyle,
                label = {
                    Text(
                        KarobarStrings.text("Saved Already", "अहिलेको बचत", isNepali),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = deadline,
            onValueChange = { deadline = it },
            textStyle = fieldStyle,
            label = {
                Text(
                    KarobarStrings.text("Target Timeline", "लक्ष्य समयसीमा", isNepali),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                )
            },
            placeholder = {
                Text(
                    KarobarStrings.text("e.g., Dashain 2083, Dec 2026", "जस्तै: दशैं २०८३", isNepali),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                    letterSpacing = 0.sp,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            iconOptions.forEach { (key, label) ->
                FilterChip(
                    selected = selectedIcon == key,
                    onClick = { selectedIcon = key },
                    label = {
                        Text(
                            text = label,
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                        )
                    },
                )
            }
        }

        if (!validationError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = validationError!!,
                color = MaterialTheme.colorScheme.error,
                fontFamily = bodyFont,
                fontSize = 13.sp,
                modifier = Modifier.testTag("goal_validation_error"),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                val trimmedTitle = title.trim()
                val target = targetText.toDoubleOrNull() ?: 0.0
                val saved = savedText.toDoubleOrNull() ?: 0.0
                when {
                    trimmedTitle.isEmpty() -> {
                        validationError = KarobarStrings.text(
                            "Please enter a name for your savings goal.",
                            "कृपया बचत लक्ष्यको नाम लेख्नुहोस्।",
                            isNepali,
                        )
                    }
                    target <= 0.0 -> {
                        validationError = KarobarStrings.text(
                            "Please enter a target amount greater than Rs. 0.",
                            "कृपया रु ० भन्दा बढी लक्ष्य रकम प्रविष्ट गर्नुहोस्।",
                            isNepali,
                        )
                    }
                    else -> {
                        onSubmit(trimmedTitle, target, saved.coerceAtLeast(0.0), selectedIcon, deadline)
                    }
                }
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("goal_save_button"),
        ) {
            Text(
                text = if (isEditing) {
                    KarobarStrings.text("Update Goal", "लक्ष्य अद्यावधिक गर्नुहोस्", isNepali)
                } else {
                    KarobarStrings.text("Create Goal", "लक्ष्य सुरक्षित गर्नुहोस्", isNepali)
                },
                fontFamily = bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
            )
        }
    }
}

@Composable
private fun DepositGoalSheetContent(
    goal: SavingsGoalEntity,
    useNepaliNumbering: Boolean,
    isNepali: Boolean,
    onConfirm: (Double, Boolean) -> Unit,
) {
    val bodyFont = if (isNepali) DevanagariFamily else InterFamily
    var amountText by remember { mutableStateOf("5000") }
    var recordExpense by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayTitle = KarobarStrings.displayTitle(goal.title, isNepali)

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
            text = if (isNepali) "$displayTitle मा बचत थप्नुहोस्" else "Add to $displayTitle",
            fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
            fontSize = 24.sp,
            fontWeight = if (isNepali) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${KarobarStrings.text("Currently saved", "हालको बचत", isNepali)}: ${
                NepaliCurrencyFormatter.formatRs(
                    amount = goal.savedAmount,
                    useNepaliGrouping = useNepaliNumbering,
                    isNepaliMode = isNepali,
                )
            }",
            style = TextStyle(
                fontFamily = bodyFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = amountText,
            onValueChange = { value ->
                amountText = NepaliCurrencyFormatter.sanitizeDecimalInput(value)
                validationError = null
            },
            textStyle = TextStyle(
                fontFamily = bodyFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
                fontFeatureSettings = "tnum",
            ),
            label = {
                Text(
                    KarobarStrings.text("Deposit Amount (Rs.)", "जम्मा रकम (रु)", isNepali),
                    fontFamily = bodyFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("deposit_amount_input"),
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Checkbox(
                checked = recordExpense,
                onCheckedChange = { recordExpense = it },
            )
            Text(
                text = KarobarStrings.text(
                    "Deduct from Total Balance as Goal Deposit",
                    "कुल मौज्दातबाट बचत जम्माका रूपमा घटाउनुहोस्",
                    isNepali,
                ),
                fontFamily = bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (!validationError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = validationError!!,
                color = MaterialTheme.colorScheme.error,
                fontFamily = bodyFont,
                fontSize = 13.sp,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) {
                    onConfirm(amt, recordExpense)
                } else {
                    validationError = KarobarStrings.text(
                        "Please enter a deposit amount greater than Rs. 0.",
                        "कृपया रु ० भन्दा बढी जम्मा रकम प्रविष्ट गर्नुहोस्।",
                        isNepali,
                    )
                }
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("deposit_confirm_button"),
        ) {
            Text(
                text = KarobarStrings.text("Confirm Deposit", "जम्मा निश्चित गर्नुहोस्", isNepali),
                fontFamily = bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp,
            )
        }
    }
}

private fun goalIcon(name: String): ImageVector {
    return when (name) {
        "shield" -> Icons.Rounded.Shield
        "temple" -> Icons.Rounded.AccountBalance
        "bike" -> Icons.Rounded.TwoWheeler
        "mountain" -> Icons.Rounded.Landscape
        else -> Icons.Rounded.Savings
    }
}
