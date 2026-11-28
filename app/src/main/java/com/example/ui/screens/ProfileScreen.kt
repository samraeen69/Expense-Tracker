package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.components.KarobarBrandLockup
import com.example.ui.theme.BanknoteDeepMaroon
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.viewmodel.KarobarUiState
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    uiState: KarobarUiState,
    onToggleTheme: () -> Unit,
    onToggleNepaliMode: () -> Unit,
    onToggleBalanceHidden: () -> Unit,
    onToggleNepaliNumbering: () -> Unit,
    onToggleBsCalendar: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onLockAppNow: () -> Unit,
    onUpdateProfile: (fullName: String, monthlyBudget: Double) -> Unit,
    onDownloadStatement: () -> Unit,
    onReplayIntro: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (onComplete: (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val karobarColors = LocalKarobarColors.current
    val context = LocalContext.current
    val user = uiState.activeUser
    val isNepali = uiState.isNepaliMode
    var showEditSheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmInput by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 116.dp),
    ) {
        item(key = "profile_header") {
            val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(color = karobarColors.headerMaroon, shape = headerShape),
            ) {
                // Nepali Lali Gurans (Rhododendron) botanical artwork blooming on the right
                Image(
                    painter = painterResource(id = R.drawable.img_profile_lali_gurans),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    alpha = if (uiState.isDarkTheme) 0.52f else 0.72f,
                    modifier = Modifier.matchParentSize(),
                )
                // Soft left-to-right protective maroon veil so profile text stays crisp
                val headerVeilBrush = remember(karobarColors.headerMaroon) {
                    Brush.horizontalGradient(
                        0.0f to karobarColors.headerMaroon.copy(alpha = 0.90f),
                        0.56f to karobarColors.headerMaroon.copy(alpha = 0.68f),
                        0.85f to karobarColors.headerMaroon.copy(alpha = 0.28f),
                        1.0f to karobarColors.headerMaroon.copy(alpha = 0.16f),
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(headerVeilBrush),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            .testTag("profile_avatar"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (user?.fullName?.firstOrNull()?.uppercaseChar() ?: 'S').toString(),
                            fontFamily = PlayfairDisplayFamily,
                            fontSize = 30.sp,
                            color = Color.White,
                        )
                        val photoUrl = user?.photoUrl?.takeIf { it.isNotBlank() }
                        if (photoUrl != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(photoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = KarobarStrings.text(
                                    "Profile picture",
                                    "प्रोफाइल फोटो",
                                    isNepali,
                                ),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.fullName ?: "Samim",
                            fontFamily = PlayfairDisplayFamily,
                            fontSize = 26.sp,
                            color = Color.White,
                        )
                        Text(
                            text = user?.email?.takeIf { it.isNotBlank() }
                                ?: KarobarStrings.text("Google Account", "गुगल खाता", isNepali),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                        )
                        if (!user?.phoneNumber.isNullOrBlank()) {
                            Text(
                                text = user?.phoneNumber.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val budgetDisplay = if (uiState.isBalanceHidden) {
                            NepaliCurrencyFormatter.maskedAmount(isNepali, short = true)
                        } else {
                            NepaliCurrencyFormatter.formatRs(
                                amount = user?.monthlyBudget ?: 45000.0,
                                useNepaliGrouping = uiState.useNepaliNumbering,
                                isNepaliMode = isNepali,
                            )
                        }
                        Text(
                            text = "${KarobarStrings.text("Monthly Budget", "मासिक बजेट", isNepali)}: $budgetDisplay",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = karobarColors.brassGold,
                        )
                    }
                    Surface(
                        onClick = { showEditSheet = true },
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_profile_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = KarobarStrings.text("Edit profile and budget", "प्रोफाइल र बजेट सम्पादन", isNepali),
                                tint = BanknoteDeepMaroon,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }

        // Preferences Group Card
        item(key = "preferences_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(22.dp),
                color = karobarColors.banknoteCard,
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Translate,
                        title = KarobarStrings.text("Nepali Language & रु Mode", "नेपाली भाषा र रु मोड", isNepali),
                        subtitle = KarobarStrings.text(
                            "Convert Rs. to रु and all numbers & menus to Nepali",
                            "सबै रकम रु र मेनु नेपाली देवनागरीमा देखाउनुहोस्",
                            isNepali,
                        ),
                        checked = uiState.isNepaliMode,
                        isNepali = isNepali,
                        onCheckedChange = { onToggleNepaliMode() },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DarkMode,
                        title = KarobarStrings.text("Obsidian Dark Theme", "डार्क थिम (रात्रि मोड)", isNepali),
                        subtitle = KarobarStrings.text(
                            "Deep crimson dark palette for night viewing",
                            "रातिको समयमा सहज देखिने गाढा रङ",
                            isNepali,
                        ),
                        checked = uiState.isDarkTheme,
                        isNepali = isNepali,
                        onCheckedChange = { onToggleTheme() },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.FormatListNumbered,
                        title = KarobarStrings.text("Nepali Lakh-Crore Grouping", "नेपाली लाख-करोड ढाँचा", isNepali),
                        subtitle = KarobarStrings.text(
                            "Format Rs. 1,00,000 instead of Rs. 100,000",
                            "रु १,००,००० ढाँचामा संख्या देखाउनुहोस्",
                            isNepali,
                        ),
                        checked = uiState.useNepaliNumbering,
                        isNepali = isNepali,
                        onCheckedChange = { onToggleNepaliNumbering() },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = KarobarStrings.text("Bikram Sambat (BS) Calendar", "बिक्रम संवत् (बि.सं.) पात्रो", isNepali),
                        subtitle = KarobarStrings.text(
                            "Show Nepali BS dates (Baisakh–Chaitra) across transactions",
                            "कारोबार र महिनामा बिक्रम संवत् मिति देखाउनुहोस्",
                            isNepali,
                        ),
                        checked = uiState.useBsCalendar,
                        isNepali = isNepali,
                        onCheckedChange = { onToggleBsCalendar() },
                        modifier = Modifier.testTag("profile_bs_calendar_switch"),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = KarobarStrings.text("Mask Balances by Default", "मौज्दात गोप्य राख्नुहोस्", isNepali),
                        subtitle = KarobarStrings.text(
                            "Hide rupee amounts on dashboard & ledger",
                            "ड्यासबोर्ड र हिसाबमा रकम लुकाउनुहोस्",
                            isNepali,
                        ),
                        checked = uiState.isBalanceHidden,
                        isNepali = isNepali,
                        onCheckedChange = { onToggleBalanceHidden() },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = KarobarStrings.text("Fingerprint Login", "फिंगरप्रिन्ट लगइन", isNepali),
                        subtitle = KarobarStrings.text(
                            "Log in instantly with your fingerprint without signing in",
                            "साइन इन नगरी फिंगरप्रिन्टबाट छिटो लगइन गर्नुहोस्",
                            isNepali,
                        ),
                        checked = uiState.isBiometricEnabled,
                        isNepali = isNepali,
                        onCheckedChange = onToggleBiometric,
                        modifier = Modifier.testTag("profile_biometric_switch"),
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }

        // Utilities Card (Share Summary + Replay Intro Animation)
        item(key = "utilities_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(22.dp),
                color = karobarColors.banknoteCard,
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Download,
                        title = KarobarStrings.text("Download Statement", "विवरण डाउनलोड", isNepali),
                        subtitle = KarobarStrings.text(
                            "Export a PDF statement or CSV spreadsheet by date range",
                            "मिति अवधि र फिल्टर अनुसार PDF वा CSV विवरण तयार गर्नुहोस्",
                            isNepali,
                        ),
                        isNepali = isNepali,
                        onClick = onDownloadStatement,
                        modifier = Modifier.testTag("profile_download_statement_row"),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Share,
                        title = KarobarStrings.text("Share Karobar Summary", "कारोबार विवरण सेयर गर्नुहोस्", isNepali),
                        subtitle = KarobarStrings.text(
                            "Export balance, monthly spending & goals as text",
                            "मौज्दात, मासिक खर्च र बचत लक्ष्य पाठका रूपमा पठाउनुहोस्",
                            isNepali,
                        ),
                        isNepali = isNepali,
                        onClick = {
                            val summary = buildString {
                                if (isNepali) {
                                    appendLine("KAROबार वित्तीय विवरण (${user?.fullName ?: "प्रयोगकर्ता"})")
                                    appendLine("कुल मौज्दात: ${NepaliCurrencyFormatter.formatRs(uiState.totalBalance, uiState.useNepaliNumbering, isNepaliMode = true)}")
                                    appendLine("मासिक आम्दानी: ${NepaliCurrencyFormatter.formatRs(uiState.monthlyIncome, uiState.useNepaliNumbering, isNepaliMode = true)}")
                                    appendLine("मासिक खर्च: ${NepaliCurrencyFormatter.formatRs(uiState.monthlyExpense, uiState.useNepaliNumbering, isNepaliMode = true)}")
                                    appendLine("बचत लक्ष्यहरू: ${NepaliCurrencyFormatter.toDevanagariDigits(uiState.goals.size.toString(), true)}")
                                    appendLine("कुल कारोबारहरू: ${NepaliCurrencyFormatter.toDevanagariDigits(uiState.transactions.size.toString(), true)}")
                                } else {
                                    appendLine("KAROबार Financial Summary (${user?.fullName ?: "User"})")
                                    appendLine("Total Balance: ${NepaliCurrencyFormatter.formatRs(uiState.totalBalance, uiState.useNepaliNumbering)}")
                                    appendLine("Monthly Income: ${NepaliCurrencyFormatter.formatRs(uiState.monthlyIncome, uiState.useNepaliNumbering)}")
                                    appendLine("Monthly Expense: ${NepaliCurrencyFormatter.formatRs(uiState.monthlyExpense, uiState.useNepaliNumbering)}")
                                    appendLine("Active Goals: ${uiState.goals.size}")
                                    appendLine("Recorded Transactions: ${uiState.transactions.size}")
                                }
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Karobar Summary")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Summary"))
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.StarOutline,
                        title = KarobarStrings.text("Rate & Feedback", "रेटिङ र सुझाव", isNepali),
                        subtitle = KarobarStrings.text(
                            "Rate KARO and share bugs, ideas, or design thoughts",
                            "KARO लाई रेटिङ दिनुहोस् र आफ्ना सुझाव पठाउनुहोस्",
                            isNepali,
                        ),
                        isNepali = isNepali,
                        onClick = { showFeedbackSheet = true },
                        modifier = Modifier.testTag("profile_rate_feedback_row"),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = KarobarStrings.text("Replay Himalayan Intro", "हिमालय परिचय पुनः हेर्नुहोस्", isNepali),
                        subtitle = KarobarStrings.text(
                            "Watch the animated Rs. 1,000 note intro again",
                            "रु १,००० नोटको एनिमेटेड परिचय पुनः हेर्नुहोस्",
                            isNepali,
                        ),
                        isNepali = isNepali,
                        onClick = onReplayIntro,
                    )
                    if (uiState.isBiometricEnabled) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SettingsActionRow(
                            icon = Icons.Rounded.Lock,
                            title = KarobarStrings.text("Lock App with Fingerprint", "फिंगरप्रिन्टबाट एप लक गर्नुहोस्", isNepali),
                            subtitle = KarobarStrings.text(
                                "Lock your session now — next time unlock with fingerprint",
                                "अहिले एप लक गर्नुहोस् र फिंगरप्रिन्टबाट खोल्नुहोस्",
                                isNepali,
                            ),
                            isNepali = isNepali,
                            onClick = onLockAppNow,
                            modifier = Modifier.testTag("profile_lock_now_row"),
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }

        item(key = "sign_out_btn") {
            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(54.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = KarobarStrings.text("Sign Out / Switch Account", "साइन आउट / खाता परिवर्तन", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }

        item(key = "delete_account_btn") {
            OutlinedButton(
                onClick = {
                    deleteConfirmInput = ""
                    deleteError = null
                    showDeleteDialog = true
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
                    .testTag("delete_account_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = KarobarStrings.text("Delete Account & Data", "खाता र सबै डाटा मेटाउनुहोस्", isNepali),
                    fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        item(key = "brand_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KarobarBrandLockup(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    karoSize = 24.sp,
                    barSize = 11.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "आजको हिसाब, भोलिको बचत ।",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = DevanagariFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showEditSheet && user != null) {
        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            var nameText by remember(user.id) { mutableStateOf(user.fullName) }
            var budgetText by remember(user.id) {
                val initial = if (user.monthlyBudget % 1.0 == 0.0) {
                    user.monthlyBudget.toLong().toString()
                } else {
                    String.format(java.util.Locale.US, "%.2f", user.monthlyBudget)
                }
                mutableStateOf(initial)
            }
            var validationError by remember(user.id) { mutableStateOf<String?>(null) }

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
                    text = KarobarStrings.text("Edit Profile and Budget", "प्रोफाइल र बजेट सम्पादन", isNepali),
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        validationError = null
                    },
                    label = { Text(KarobarStrings.text("Display Name", "नाम", isNepali)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input"),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { value ->
                        budgetText = NepaliCurrencyFormatter.sanitizeDecimalInput(value)
                        validationError = null
                    },
                    label = { Text(KarobarStrings.text("Monthly Budget Limit (Rs.)", "मासिक बजेट सीमा (रु)", isNepali)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_budget_input"),
                )
                if (!validationError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        val trimmedName = nameText.trim()
                        val parsedBudget = budgetText.toDoubleOrNull()
                        when {
                            trimmedName.length < 2 -> {
                                validationError = KarobarStrings.text(
                                    "Name must be at least 2 characters.",
                                    "नाम कम्तीमा २ अक्षरको हुनुपर्छ।",
                                    isNepali,
                                )
                            }
                            parsedBudget == null || parsedBudget < 1000.0 -> {
                                validationError = KarobarStrings.text(
                                    "Monthly budget must be at least Rs. 1,000.",
                                    "मासिक बजेट कम्तीमा रु १,००० हुनुपर्छ।",
                                    isNepali,
                                )
                            }
                            else -> {
                                onUpdateProfile(trimmedName, parsedBudget)
                                showEditSheet = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("edit_profile_save_button"),
                ) {
                    Text(KarobarStrings.text("Save Changes", "परिवर्तन सुरक्षित गर्नुहोस्", isNepali), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showFeedbackSheet) {
        RateFeedbackSheet(
            defaultUserName = user?.fullName.orEmpty(),
            defaultEmail = user?.email.orEmpty(),
            isNepaliMode = isNepali,
            useBsCalendar = uiState.useBsCalendar,
            onDismiss = { showFeedbackSheet = false },
        )
    }

    if (showDeleteDialog) {
        val isConfirmed = deleteConfirmInput.trim().equals("DELETE", ignoreCase = true)
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) {
                    showDeleteDialog = false
                }
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp),
                )
            },
            title = {
                Text(
                    text = KarobarStrings.text(
                        "Delete Account Permanently?",
                        "खाता स्थायी रूपमा मेटाउने?",
                        isNepali,
                    ),
                    fontFamily = if (isNepali) DevanagariFamily else PlayfairDisplayFamily,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = KarobarStrings.text(
                            "This permanently deletes your Karobar account, transactions, Bachat goals, Udharo records, recurring bills, budgets, and reminders. This action cannot be undone.",
                            "यसले तपाईंको कारोबार खाता, सम्पूर्ण कारोबार, बचत लक्ष्य, उधारो विवरण, नियमित बिल, बजेट र रिमाइन्डर स्थायी रूपमा मेटाउनेछ। यसलाई फिर्ता गर्न सकिँदैन।",
                            isNepali,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = deleteConfirmInput,
                        onValueChange = {
                            deleteConfirmInput = it
                            deleteError = null
                        },
                        enabled = !isDeletingAccount,
                        singleLine = true,
                        label = {
                            Text(
                                text = KarobarStrings.text(
                                    "Type DELETE to confirm",
                                    "पुष्टि गर्न DELETE लेख्नुहोस्",
                                    isNepali,
                                ),
                                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input"),
                    )
                    if (!deleteError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = deleteError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        deleteError = null
                        onDeleteAccount { result ->
                            isDeletingAccount = false
                            result.onSuccess {
                                showDeleteDialog = false
                            }.onFailure { err ->
                                deleteError = err.localizedMessage
                                    ?: KarobarStrings.text(
                                        "Could not delete account. Please try again.",
                                        "खाता मेटाउन सकिएन। कृपया पुनः प्रयास गर्नुहोस्।",
                                        isNepali,
                                    )
                            }
                        }
                    },
                    enabled = isConfirmed && !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError,
                        )
                    } else {
                        Text(
                            text = KarobarStrings.text("Delete Forever", "स्थायी रूपमा मेटाउनुहोस्", isNepali),
                            fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !isDeletingAccount,
                ) {
                    Text(
                        text = KarobarStrings.text("Cancel", "रद्द गर्नुहोस्", isNepali),
                        fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    isNepali: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isNepali: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = if (isNepali) DevanagariFamily else PlusJakartaSansFamily,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
