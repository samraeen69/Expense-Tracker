package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.BiometricAuthManager
import com.example.auth.BiometricAvailability
import com.example.auth.authStateFlow
import com.example.auth.deleteGoogleAccountWithReauth
import com.example.auth.findFragmentActivity
import com.example.auth.signOutFromGoogle
import com.example.data.KarobarPreferences
import com.example.data.KarobarRepository
import com.example.data.LocalKarobarRepository
import com.example.data.ReminderCategory
import com.example.data.TransactionCategory
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserPreferencesState
import com.example.ui.components.KarobarFloatingBottomBar
import com.example.ui.components.KarobarNavigationRail
import com.example.ui.screens.AlertsInsightsSheet
import com.example.ui.screens.BiometricEnrollmentDialog
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.BiometricNotEnrolledDialog
import com.example.ui.screens.CategoryBudgetsSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuickAnalyticsSheet
import com.example.ui.screens.RecurringBillsSheet
import com.example.ui.screens.RemindersSheet
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.screens.SplitBillSheet
import com.example.ui.screens.StatementExportSheet
import com.example.ui.screens.TransactionEditorSheet
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UdharoSheet
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.KarobarTheme
import com.example.ui.viewmodel.KarobarViewModel
import com.example.ui.viewmodel.MainTab
import com.example.util.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val BIOMETRIC_RELOCK_GRACE_MS = 30_000L

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        setContent {
            KarobarApp()
        }
    }
}

@Composable
fun KarobarApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localRepo = remember(context) { LocalKarobarRepository.getInstance(context) }
    val preferences = remember(context) { KarobarPreferences(context.applicationContext) }
    val prefState by preferences.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = UserPreferencesState(),
    )

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val localUserId = prefState.localUserId
    var showSplash by remember { mutableStateOf(true) }
    var isBiometricUnlocked by remember { mutableStateOf(false) }
    var backgroundedAtMillis by remember { mutableLongStateOf(0L) }

    val activeAccountId = currentUser?.uid ?: localUserId
    val biometricMatchesActiveAccount = prefState.isBiometricEnabled &&
        !activeAccountId.isNullOrBlank() &&
        prefState.biometricAccountId == activeAccountId
    val biometricHardwareReady = remember(context, biometricMatchesActiveAccount) {
        biometricMatchesActiveAccount &&
            BiometricAuthManager.checkAvailability(context) == BiometricAvailability.AVAILABLE
    }

    // Re-lock app automatically if backgrounded for longer than the grace period
    DisposableEffect(lifecycleOwner, biometricHardwareReady) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAtMillis = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val awayMs = System.currentTimeMillis() - backgroundedAtMillis
                    if (biometricHardwareReady && backgroundedAtMillis > 0L && awayMs >= BIOMETRIC_RELOCK_GRACE_MS) {
                        isBiometricUnlocked = false
                    }
                    backgroundedAtMillis = 0L
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val requiresBiometricGate = !showSplash &&
        biometricHardwareReady &&
        !isBiometricUnlocked

    val screenKey = when {
        showSplash -> "splash"
        requiresBiometricGate -> "biometric_lock_$activeAccountId"
        currentUser != null -> "google_${currentUser!!.uid}"
        localUserId != null -> "local_$localUserId"
        else -> "auth"
    }

    val hasLightStatusBarBackground = when {
        screenKey == "auth" -> true
        screenKey.startsWith("biometric_lock_") -> !prefState.isDarkTheme
        else -> false
    }

    val shouldProtectScreen = requiresBiometricGate || prefState.isBalanceHidden
    val activity = remember(context) { context.findFragmentActivity() }
    SideEffect {
        activity?.let { act ->
            if (shouldProtectScreen) {
                act.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                act.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            act.enableEdgeToEdge(
                statusBarStyle = if (hasLightStatusBarBackground) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                },
                navigationBarStyle = if (prefState.isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                },
            )
        }
    }

    KarobarTheme(darkTheme = prefState.isDarkTheme) {
        AnimatedContent(
            targetState = screenKey,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 480)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 420))
            },
            label = "karobarRootTransition",
        ) { target ->
            when {
                target == "splash" -> {
                    SplashIntroScreen(
                        onFinished = { showSplash = false },
                    )
                }

                target.startsWith("biometric_lock_") -> {
                    val lockDisplayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
                        ?: prefState.biometricAccountName?.takeIf { it.isNotBlank() }
                        ?: currentUser?.email?.substringBefore("@")
                        ?: "Karobar User"
                    val lockEmail = currentUser?.email ?: prefState.biometricAccountEmail
                    val lockPhotoUrl = currentUser?.photoUrl?.toString()

                    BiometricLockScreen(
                        displayName = lockDisplayName,
                        email = lockEmail,
                        photoUrl = lockPhotoUrl,
                        isDarkTheme = prefState.isDarkTheme,
                        isNepaliMode = prefState.isNepaliMode,
                        onUnlocked = { isBiometricUnlocked = true },
                        onSwitchAccount = {
                            // Keep biometric gate locked until sign-out clears the active session
                            // so the authenticated Dashboard never flashes before returning to Welcome.
                            isBiometricUnlocked = false
                            if (currentUser != null) {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                )
                            } else {
                                scope.launch { localRepo.signOutLocal() }
                            }
                        },
                    )
                }

                currentUser != null -> {
                    val user = currentUser!!
                    // Key composition and Firestore ViewModel by Firebase UID so signing out
                    // or switching Google accounts tears down Firestore listeners cleanly.
                    key("google_${user.uid}") {
                        AuthenticatedKarobarShell(
                            firebaseUser = user,
                            onReplayIntro = { showSplash = true },
                            onLockAppNow = { isBiometricUnlocked = false },
                            onMarkBiometricUnlocked = { isBiometricUnlocked = true },
                            onAccountDeleted = { isBiometricUnlocked = false },
                        )
                    }
                }

                localUserId != null -> {
                    // On-device registered session: strictly isolated from Firestore.
                    key("local_$localUserId") {
                        LocalKarobarShell(
                            localUserId = localUserId,
                            onReplayIntro = { showSplash = true },
                            onLockAppNow = { isBiometricUnlocked = false },
                            onMarkBiometricUnlocked = { isBiometricUnlocked = true },
                            onAccountDeleted = { isBiometricUnlocked = false },
                        )
                    }
                }

                else -> {
                    WelcomeAuthScreen(
                        prefState = prefState,
                        onAuthSuccess = {
                            // User just actively authenticated (Google, Register, or Fingerprint)
                            isBiometricUnlocked = true
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedKarobarShell(
    firebaseUser: FirebaseUser,
    onReplayIntro: () -> Unit,
    onLockAppNow: () -> Unit,
    onMarkBiometricUnlocked: () -> Unit,
    onAccountDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val uid = firebaseUser.uid
    val viewModel: KarobarViewModel = viewModel(
        key = "google_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = KarobarRepository(
                    db = db,
                    preferences = KarobarPreferences(app),
                )
                KarobarViewModel(
                    repository = repository,
                    currentUserId = uid,
                    initialDisplayName = firebaseUser.displayName,
                    initialEmail = firebaseUser.email,
                    initialPhotoUrl = firebaseUser.photoUrl?.toString(),
                )
            }
        },
    )

    KarobarMainShell(
        viewModel = viewModel,
        accountType = "GOOGLE",
        onReplayIntro = onReplayIntro,
        onLockAppNow = onLockAppNow,
        onMarkBiometricUnlocked = onMarkBiometricUnlocked,
        onSignOut = {
            signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
            )
        },
        onDeleteAccount = { onComplete ->
            scope.launch {
                val currentReminders = viewModel.uiState.value.reminders
                val result = deleteGoogleAccountWithReauth(
                    context = context,
                    credentialManager = credentialManager,
                    onDeleteCloudData = { viewModel.deleteAllAccountData() },
                )
                if (result.isSuccess) {
                    currentReminders.forEach { ReminderScheduler.cancel(context, it.id) }
                    onAccountDeleted()
                }
                onComplete(result)
            }
        },
    )
}

@Composable
private fun LocalKarobarShell(
    localUserId: String,
    onReplayIntro: () -> Unit,
    onLockAppNow: () -> Unit,
    onMarkBiometricUnlocked: () -> Unit,
    onAccountDeleted: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localRepo = remember(context) { LocalKarobarRepository.getInstance(context) }

    val viewModel: KarobarViewModel = viewModel(
        key = "local_$localUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                KarobarViewModel(
                    repository = LocalKarobarRepository.getInstance(app),
                    currentUserId = localUserId,
                    initialDisplayName = null,
                    initialEmail = null,
                    initialPhotoUrl = null,
                )
            }
        },
    )

    KarobarMainShell(
        viewModel = viewModel,
        accountType = "LOCAL",
        onReplayIntro = onReplayIntro,
        onLockAppNow = onLockAppNow,
        onMarkBiometricUnlocked = onMarkBiometricUnlocked,
        onSignOut = {
            scope.launch {
                localRepo.signOutLocal()
            }
        },
        onDeleteAccount = { onComplete ->
            scope.launch {
                val currentReminders = viewModel.uiState.value.reminders
                val result = viewModel.deleteAllAccountData()
                if (result.isSuccess) {
                    currentReminders.forEach { ReminderScheduler.cancel(context, it.id) }
                    onAccountDeleted()
                }
                onComplete(result)
            }
        },
    )
}

@Composable
private fun KarobarMainShell(
    viewModel: KarobarViewModel,
    accountType: String,
    onReplayIntro: () -> Unit,
    onLockAppNow: () -> Unit,
    onMarkBiometricUnlocked: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (onComplete: (Result<Unit>) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var showNotEnrolledDialog by remember { mutableStateOf(false) }

    val requestEnableBiometric: () -> Unit = {
        val isNepali = uiState.isNepaliMode
        when (BiometricAuthManager.checkAvailability(context)) {
            BiometricAvailability.AVAILABLE -> {
                val activity = context.findFragmentActivity()
                if (activity != null) {
                    BiometricAuthManager.authenticate(
                        activity = activity,
                        title = if (isNepali) "फिंगरप्रिन्ट लगइन खोल्नुहोस्" else "Enable Fingerprint Login",
                        subtitle = if (isNepali) {
                            "आफ्नो खातामा फिंगरप्रिन्ट जोड्न सेन्सरमा छुनुहोस्"
                        } else {
                            "Touch the fingerprint sensor to link your account"
                        },
                        negativeButtonText = if (isNepali) "रद्द गर्नुहोस्" else "Cancel",
                        onSuccess = {
                            onMarkBiometricUnlocked()
                            viewModel.enableBiometricLogin(accountType)
                        },
                        onError = { msg ->
                            viewModel.showStatusMessage(msg)
                        },
                    )
                }
            }

            BiometricAvailability.NONE_ENROLLED -> {
                showNotEnrolledDialog = true
            }

            BiometricAvailability.NO_HARDWARE,
            BiometricAvailability.UNAVAILABLE -> {
                viewModel.showStatusMessage(
                    if (isNepali) {
                        "यो फोनमा फिंगरप्रिन्ट सेन्सर उपलब्ध छैन।"
                    } else {
                        "Fingerprint sensor is not available on this device."
                    },
                )
            }
        }
    }

    val shouldOfferBiometricPrompt = uiState.isPrefsLoaded &&
        !uiState.isBiometricEnabled &&
        !uiState.biometricPromptDismissed &&
        remember(context) {
            BiometricAuthManager.checkAvailability(context) == BiometricAvailability.AVAILABLE
        }

    var showTxSheet by remember { mutableStateOf(false) }
    var txSheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var showStatementSheet by remember { mutableStateOf(false) }
    var showRemindersSheet by remember { mutableStateOf(false) }
    var showUdharoSheet by remember { mutableStateOf(false) }
    var showCategoryBudgetsSheet by remember { mutableStateOf(false) }
    var showRecurringSheet by remember { mutableStateOf(false) }
    var showSplitBillSheet by remember { mutableStateOf(false) }
    var splitBillPrefill by remember {
        mutableStateOf<Triple<String, String, TransactionCategory>?>(null)
    }
    var remindersDefaultCategory by remember { mutableStateOf(ReminderCategory.SAVINGS) }

    // Hoisted per-tab scroll states so switching tabs preserves scroll position
    val homeListState = rememberLazyListState()
    val ledgerListState = rememberLazyListState()
    val goalsListState = rememberLazyListState()
    val profileListState = rememberLazyListState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.reminders, uiState.isNepaliMode, uiState.useNepaliNumbering) {
        ReminderScheduler.syncAll(
            context = context,
            reminders = uiState.reminders,
            isNepaliMode = uiState.isNepaliMode,
            useNepaliNumbering = uiState.useNepaliNumbering,
        )
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    // Handle back navigation gracefully inside non-Home tabs
    BackHandler(enabled = selectedTab != MainTab.HOME) {
        selectedTab = MainTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useNavigationRail) 16.dp else 88.dp),
                )
            },
        ) { _ ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    KarobarNavigationRail(
                        selectedTab = selectedTab,
                        isNepaliMode = uiState.isNepaliMode,
                        onSelectTab = { selectedTab = it },
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                        },
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            MainTab.HOME -> DashboardScreen(
                                uiState = uiState,
                                listState = homeListState,
                                onToggleTheme = viewModel::toggleDarkTheme,
                                onToggleNepaliMode = viewModel::toggleNepaliMode,
                                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                                onOpenAlerts = { showAlertsSheet = true },
                                onAddExpense = {
                                    editingTransaction = null
                                    txSheetInitialType = TransactionType.EXPENSE
                                    showTxSheet = true
                                },
                                onAddIncome = {
                                    editingTransaction = null
                                    txSheetInitialType = TransactionType.INCOME
                                    showTxSheet = true
                                },
                                onOpenAnalytics = { showAnalyticsSheet = true },
                                onOpenGoals = { selectedTab = MainTab.GOALS },
                                onOpenCategoryBudgets = { showCategoryBudgetsSheet = true },
                                onOpenRecurringBills = { showRecurringSheet = true },
                                onViewAllTransactions = { selectedTab = MainTab.LEDGER },
                                onTransactionClick = { tx ->
                                    editingTransaction = tx
                                    txSheetInitialType = tx.transactionType
                                    showTxSheet = true
                                },
                            )

                            MainTab.LEDGER -> TransactionsScreen(
                                uiState = uiState,
                                listState = ledgerListState,
                                onAddTransaction = {
                                    editingTransaction = null
                                    txSheetInitialType = TransactionType.EXPENSE
                                    showTxSheet = true
                                },
                                onDownloadStatement = { showStatementSheet = true },
                                onToggleBsCalendar = viewModel::toggleBsCalendar,
                                onOpenUdharo = { showUdharoSheet = true },
                                onOpenCategoryBudgets = { showCategoryBudgetsSheet = true },
                                onOpenRecurringBills = { showRecurringSheet = true },
                                onTransactionClick = { tx ->
                                    editingTransaction = tx
                                    txSheetInitialType = tx.transactionType
                                    showTxSheet = true
                                },
                            )

                            MainTab.GOALS -> GoalsScreen(
                                uiState = uiState,
                                listState = goalsListState,
                                onAddGoal = { title, target, initial, icon, deadline ->
                                    viewModel.addGoal(title, target, initial, icon, deadline) {}
                                },
                                onUpdateGoal = { goalId, title, target, saved, icon, deadline ->
                                    viewModel.updateGoal(goalId, title, target, saved, icon, deadline) {}
                                },
                                onDepositToGoal = { goalId, amount, recordTx ->
                                    viewModel.depositToGoal(goalId, amount, recordTx) {}
                                },
                                onDeleteGoal = viewModel::deleteGoal,
                                onOpenReminders = {
                                    remindersDefaultCategory = ReminderCategory.SAVINGS
                                    showRemindersSheet = true
                                },
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                uiState = uiState,
                                listState = profileListState,
                                onToggleTheme = viewModel::toggleDarkTheme,
                                onToggleNepaliMode = viewModel::toggleNepaliMode,
                                onToggleBalanceHidden = viewModel::toggleBalanceHidden,
                                onToggleNepaliNumbering = viewModel::toggleNepaliNumbering,
                                onToggleBsCalendar = viewModel::toggleBsCalendar,
                                onToggleBiometric = { enable ->
                                    if (enable) {
                                        requestEnableBiometric()
                                    } else {
                                        viewModel.disableBiometricLogin()
                                    }
                                },
                                onLockAppNow = onLockAppNow,
                                onUpdateProfile = { name, budget ->
                                    viewModel.updateProfile(name, budget) {}
                                },
                                onDownloadStatement = { showStatementSheet = true },
                                onReplayIntro = onReplayIntro,
                                onSignOut = onSignOut,
                                onDeleteAccount = onDeleteAccount,
                            )
                        }
                    }

                    if (!useNavigationRail) {
                        KarobarFloatingBottomBar(
                            selectedTab = selectedTab,
                            isNepaliMode = uiState.isNepaliMode,
                            onSelectTab = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }

    if (showTxSheet) {
        TransactionEditorSheet(
            initialType = txSheetInitialType,
            existingTransaction = editingTransaction,
            isNepaliMode = uiState.isNepaliMode,
            useNepaliNumbering = uiState.useNepaliNumbering,
            useBsCalendar = uiState.useBsCalendar,
            onDismiss = {
                showTxSheet = false
                editingTransaction = null
            },
            onSave = { existingId, title, amount, type, category, note, timestamp ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    note = note,
                    timestamp = timestamp,
                ) {
                    showTxSheet = false
                    editingTransaction = null
                }
            },
            onDelete = { id ->
                viewModel.deleteTransaction(id)
                showTxSheet = false
                editingTransaction = null
            },
            onSplitBillClick = { prefillTitle, prefillAmount, prefillCategory ->
                showTxSheet = false
                editingTransaction = null
                splitBillPrefill = Triple(prefillTitle, prefillAmount, prefillCategory)
                showSplitBillSheet = true
            },
        )
    }

    if (showAlertsSheet) {
        AlertsInsightsSheet(
            alerts = uiState.alerts,
            isNepaliMode = uiState.isNepaliMode,
            onDismiss = { showAlertsSheet = false },
        )
    }

    if (showAnalyticsSheet) {
        QuickAnalyticsSheet(
            uiState = uiState,
            onDismiss = { showAnalyticsSheet = false },
            onOpenFullLedger = {
                showAnalyticsSheet = false
                selectedTab = MainTab.LEDGER
            },
        )
    }

    if (showStatementSheet) {
        StatementExportSheet(
            uiState = uiState,
            onDismiss = { showStatementSheet = false },
        )
    }

    if (showRemindersSheet) {
        RemindersSheet(
            reminders = uiState.reminders,
            defaultCategory = remindersDefaultCategory,
            isNepaliMode = uiState.isNepaliMode,
            useNepaliNumbering = uiState.useNepaliNumbering,
            useBsCalendar = uiState.useBsCalendar,
            onDismiss = { showRemindersSheet = false },
            onAddReminder = { title, note, amount, triggerAt, repeat, category ->
                viewModel.addReminder(
                    title = title,
                    note = note,
                    amount = amount,
                    triggerAtMillis = triggerAt,
                    repeat = repeat,
                    category = category,
                    onCreated = { created ->
                        ReminderScheduler.schedule(context, created)
                    },
                )
            },
            onUpdateReminder = { reminderId, title, note, amount, triggerAt, repeat, category, active ->
                viewModel.updateReminder(
                    reminderId = reminderId,
                    title = title,
                    note = note,
                    amount = amount,
                    triggerAtMillis = triggerAt,
                    repeat = repeat,
                    category = category,
                    active = active,
                    onUpdated = { updated ->
                        if (updated.active) {
                            ReminderScheduler.schedule(context, updated)
                        } else {
                            ReminderScheduler.cancel(context, updated.id)
                        }
                    },
                )
            },
            onToggleReminder = { reminder, active ->
                viewModel.toggleReminder(
                    reminder = reminder,
                    active = active,
                    onUpdated = { updated ->
                        if (updated.active) {
                            ReminderScheduler.schedule(context, updated)
                        } else {
                            ReminderScheduler.cancel(context, updated.id)
                        }
                    },
                )
            },
            onDeleteReminder = { reminderId ->
                viewModel.deleteReminder(
                    reminderId = reminderId,
                    onDeleted = { id ->
                        ReminderScheduler.cancel(context, id)
                    },
                )
            },
        )
    }

    if (showUdharoSheet) {
        UdharoSheet(
            entries = uiState.udharoEntries,
            isHidden = uiState.isBalanceHidden,
            isNepaliMode = uiState.isNepaliMode,
            useNepaliNumbering = uiState.useNepaliNumbering,
            useBsCalendar = uiState.useBsCalendar,
            onDismiss = { showUdharoSheet = false },
            onAddUdharo = { personName, amount, direction, note, timestamp ->
                viewModel.addUdharo(
                    personName = personName,
                    amount = amount,
                    direction = direction,
                    note = note,
                    timestamp = timestamp,
                )
            },
            onUpdateUdharo = { udharoId, personName, amount, direction, note, timestamp, paidAmount, settled, loggedToLedger ->
                viewModel.updateUdharo(
                    udharoId = udharoId,
                    personName = personName,
                    amount = amount,
                    direction = direction,
                    note = note,
                    timestamp = timestamp,
                    paidAmount = paidAmount,
                    settled = settled,
                    loggedToLedger = loggedToLedger,
                )
            },
            onRecordPartialPayment = { udharo, paymentAmount, recordInLedger ->
                viewModel.recordUdharoPartialPayment(
                    udharo = udharo,
                    paymentAmount = paymentAmount,
                    recordInLedger = recordInLedger,
                )
            },
            onSettleUdharo = { udharo, settled, recordInLedger ->
                viewModel.settleUdharo(
                    udharo = udharo,
                    settled = settled,
                    recordInLedger = recordInLedger,
                )
            },
            onDeleteUdharo = { udharoId ->
                viewModel.deleteUdharo(udharoId)
            },
            onOpenSplitBill = {
                showUdharoSheet = false
                splitBillPrefill = null
                showSplitBillSheet = true
            },
        )
    }

    if (showCategoryBudgetsSheet) {
        CategoryBudgetsSheet(
            uiState = uiState,
            onSaveBudget = { category, limitAmount ->
                viewModel.saveCategoryBudget(category, limitAmount)
            },
            onDeleteBudget = { budgetId ->
                viewModel.deleteCategoryBudget(budgetId)
            },
            onDismiss = { showCategoryBudgetsSheet = false },
        )
    }

    if (showRecurringSheet) {
        RecurringBillsSheet(
            uiState = uiState,
            onSaveRecurring = { existingId, title, amount, type, category, dayOfMonth, note, active, lastLoggedMonthKey ->
                viewModel.saveRecurringItem(
                    existingId = existingId,
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    dayOfMonth = dayOfMonth,
                    note = note,
                    active = active,
                    lastLoggedMonthKey = lastLoggedMonthKey,
                )
            },
            onToggleRecurring = { recurringId, active ->
                viewModel.toggleRecurringItem(recurringId, active)
            },
            onDeleteRecurring = { recurringId ->
                viewModel.deleteRecurringItem(recurringId)
            },
            onLogRecurringItem = { item ->
                viewModel.logRecurringItemForCurrentMonth(item)
            },
            onLogAllDue = {
                viewModel.logAllDueRecurringItems()
            },
            onDismiss = { showRecurringSheet = false },
        )
    }

    if (showSplitBillSheet) {
        val prefill = splitBillPrefill
        SplitBillSheet(
            initialTitle = prefill?.first.orEmpty(),
            initialAmount = prefill?.second.orEmpty(),
            initialCategory = prefill?.third ?: TransactionCategory.FOOD,
            isNepaliMode = uiState.isNepaliMode,
            useNepaliNumbering = uiState.useNepaliNumbering,
            onSaveSplitBill = { billTitle, totalBillAmount, category, shares, logExpenseInLedger, onError ->
                viewModel.addSplitBillToUdharo(
                    billTitle = billTitle,
                    totalBillAmount = totalBillAmount,
                    category = category,
                    shares = shares,
                    logExpenseInLedger = logExpenseInLedger,
                    onComplete = {
                        showSplitBillSheet = false
                        splitBillPrefill = null
                    },
                    onError = onError,
                )
            },
            onDismiss = {
                showSplitBillSheet = false
                splitBillPrefill = null
            },
        )
    }

    if (shouldOfferBiometricPrompt) {
        BiometricEnrollmentDialog(
            isNepaliMode = uiState.isNepaliMode,
            onEnableClick = {
                requestEnableBiometric()
            },
            onDismiss = {
                viewModel.dismissBiometricPrompt()
            },
        )
    }

    if (showNotEnrolledDialog) {
        BiometricNotEnrolledDialog(
            isNepaliMode = uiState.isNepaliMode,
            onOpenSettings = {
                showNotEnrolledDialog = false
                BiometricAuthManager.openBiometricEnrollSettings(context)
            },
            onDismiss = {
                showNotEnrolledDialog = false
            },
        )
    }
}
