package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.BiometricAuthManager
import com.example.auth.BiometricAvailability
import com.example.auth.attemptAutoSignIn
import com.example.auth.findFragmentActivity
import com.example.auth.onGoogleSignInClicked
import com.example.data.LocalKarobarRepository
import com.example.data.UserPreferencesState
import com.example.ui.components.KarobarBrandLockup
import com.example.ui.theme.BanknoteActionCrimson
import com.example.ui.theme.BanknoteCrimson
import com.example.ui.theme.InkCharcoal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ParchmentSheet
import com.example.ui.theme.ParchmentSky
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.launch

private enum class RegisterSheetMode {
    CLOSED,
    REGISTER,
    LOCAL_SIGN_IN,
}

/**
 * Welcome & Authentication Screen matching the user's HIMAL reference:
 * - Warm Nepali parchment sky with subtle misty Himalayan backdrop, still birds & zoomed Pagoda
 * - Editorial "Welcome to KAROबार" + "Track your spending. Build better habits."
 * - Blooming crimson Lali Gurans rhododendrons nestled along the top-left of the rounded ivory sheet
 * - Primary CTA: "Continue with Google" (Jetpack Credential Manager GetSignInWithGoogleOption + Firebase Auth)
 * - Secondary CTA: "Register" (opens standalone Name, Phone Number, Gmail & Password registration form)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeAuthScreen(
    prefState: UserPreferencesState = UserPreferencesState(),
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localRepo = remember(context) { LocalKarobarRepository.getInstance(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var sheetMode by remember { mutableStateOf(RegisterSheetMode.CLOSED) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isFormSubmitting by remember { mutableStateOf(false) }

    val canUseBiometricLogin = remember(context, prefState.isBiometricEnabled, prefState.biometricAccountId) {
        prefState.isBiometricEnabled &&
            !prefState.biometricAccountId.isNullOrBlank() &&
            !prefState.biometricAccountType.isNullOrBlank() &&
            BiometricAuthManager.checkAvailability(context) == BiometricAvailability.AVAILABLE
    }

    // Silent auto-sign-in on startup for previously authorized Google accounts
    // Uses GetGoogleIdOption in its own single-option GetCredentialRequest
    LaunchedEffect(canUseBiometricLogin) {
        if (!canUseBiometricLogin) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = { /* Stay on welcome screen */ },
                scope = scope,
            )
        }
    }

    val launchGoogleSignIn: () -> Unit = {
        if (!isLoading) {
            isLoading = true
            authError = null
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    authError = null
                    onAuthSuccess()
                },
                onAuthError = { message ->
                    isLoading = false
                    authError = message
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                },
            )
        }
    }

    val launchBiometricLogin: () -> Unit = {
        val activity = context.findFragmentActivity()
        val linkedType = prefState.biometricAccountType
        val linkedId = prefState.biometricAccountId
        val linkedName = prefState.biometricAccountName ?: "your account"

        if (activity == null || linkedType.isNullOrBlank() || linkedId.isNullOrBlank()) {
            authError = "Fingerprint login is not ready on this device."
        } else if (!isLoading) {
            authError = null
            BiometricAuthManager.authenticate(
                activity = activity,
                title = "KAROबार Fingerprint Login",
                subtitle = "Touch the fingerprint sensor to log in as $linkedName",
                negativeButtonText = "Cancel",
                onSuccess = {
                    onAuthSuccess()
                    if (linkedType == "LOCAL") {
                        isLoading = true
                        scope.launch {
                            val result = localRepo.signInLocalByBiometric(linkedId)
                            isLoading = false
                            result.onFailure { err ->
                                authError = err.message ?: "Could not log in with fingerprint."
                            }
                        }
                    } else {
                        isLoading = true
                        attemptAutoSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onUnauthenticated = {
                                isLoading = false
                                launchGoogleSignIn()
                            },
                            scope = scope,
                        )
                    }
                },
                onError = { message ->
                    authError = message
                },
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("welcome_auth_screen")
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ParchmentSky,
                        ParchmentSky.copy(alpha = 0.96f),
                        ParchmentSheet,
                    ),
                ),
            ),
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        // Zoomed, monumental temple proportions matching the HIMAL reference:
        // spans from upper-right sky all the way down behind the rounded bottom card.
        val templeHeight = screenHeight * 0.72f
        val templeWidth = templeHeight * (422f / 900f)
        val templeOffsetX = (templeWidth * 0.20f).coerceAtMost(screenWidth * 0.16f)

        // Subtle, completely still misty Himalayan range in the background sky
        Image(
            painter = painterResource(id = R.drawable.img_card_mountain_range),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(340.dp)
                .offset(y = (-60).dp)
                .alpha(0.09f),
        )

        // Right-side Traditional Nepali Pagoda Temple — zoomed large & completely still
        Image(
            painter = painterResource(id = R.drawable.img_welcome_pagoda),
            contentDescription = stringResource(R.string.cd_welcome_pagoda),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = templeOffsetX, y = screenHeight * 0.025f)
                .requiredSize(width = templeWidth, height = templeHeight),
        )

        // Still silhouette birds positioned cleanly in the upper parchment sky
        Image(
            painter = painterResource(id = R.drawable.img_welcome_birds_clean),
            contentDescription = stringResource(R.string.cd_welcome_birds),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = screenWidth * 0.34f,
                    top = screenHeight * 0.095f,
                )
                .width((screenWidth * 0.33f).coerceIn(118.dp, 164.dp)),
        )

        // Upper-left Editorial Hero Copy matching HIMAL reference
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 22.dp, top = 112.dp, end = 148.dp),
        ) {
            Text(
                text = stringResource(R.string.welcome_to),
                color = InkCharcoal,
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 30.sp,
                lineHeight = 35.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            KarobarBrandLockup(
                color = BanknoteCrimson,
                karoSize = 48.sp,
                barSize = 21.sp,
            )
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = stringResource(R.string.welcome_subtitle_line1),
                color = InkCharcoal.copy(alpha = 0.9f),
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 23.sp,
            )
            Text(
                text = stringResource(R.string.welcome_subtitle_line2),
                color = InkCharcoal.copy(alpha = 0.9f),
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 23.sp,
            )
        }

        // Bottom Auth Card + Blooming Lali Gurans Rhododendron Cluster hugging top-left curve (still)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_welcome_flowers_clean),
                contentDescription = stringResource(R.string.cd_welcome_flowers),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = (-78).dp)
                    .width(170.dp),
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp),
                color = ParchmentSheet,
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 32.dp, vertical = 32.dp)
                        .widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Primary CTA: Continue with Google -> (kept exactly as-is)
                    Button(
                        onClick = launchGoogleSignIn,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BanknoteActionCrimson,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.4.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.action_signing_in_google),
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        GoogleGMark(size = 19.dp)
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.action_continue_with_google),
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(22.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Secondary CTA: Register (opens Name, Phone Number, Gmail & Password form)
                    OutlinedButton(
                        onClick = {
                            authError = null
                            formError = null
                            sheetMode = RegisterSheetMode.REGISTER
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.5.dp, BanknoteActionCrimson),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = BanknoteActionCrimson,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("register_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_register),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                    }

                    if (canUseBiometricLogin) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            onClick = launchBiometricLogin,
                            enabled = !isLoading,
                            shape = RoundedCornerShape(50),
                            color = BanknoteCrimson.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, BanknoteCrimson.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("welcome_fingerprint_login_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = stringResource(R.string.cd_fingerprint_unlock),
                                    tint = BanknoteCrimson,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .size(26.dp),
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(R.string.action_login_with_fingerprint),
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = BanknoteCrimson,
                                    )
                                    val accountLabel = prefState.biometricAccountName
                                        ?: prefState.biometricAccountEmail
                                    if (!accountLabel.isNullOrBlank()) {
                                        Text(
                                            text = accountLabel,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 11.sp,
                                            color = InkMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = authError ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.label_google_sync_note),
                        color = InkMuted,
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSansFamily,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (sheetMode != RegisterSheetMode.CLOSED) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                if (!isFormSubmitting) {
                    formError = null
                    sheetMode = RegisterSheetMode.CLOSED
                }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            when (sheetMode) {
                RegisterSheetMode.REGISTER -> RegisterFormContent(
                    errorMessage = formError,
                    isSubmitting = isFormSubmitting,
                    onSubmit = { name, phone, gmail, password ->
                        isFormSubmitting = true
                        formError = null
                        scope.launch {
                            val result = localRepo.registerAccount(
                                fullName = name,
                                phoneNumber = phone,
                                gmail = gmail,
                                password = password,
                            )
                            isFormSubmitting = false
                            result.onSuccess {
                                sheetMode = RegisterSheetMode.CLOSED
                                onAuthSuccess()
                            }.onFailure { err ->
                                formError = err.message ?: "Could not complete registration."
                            }
                        }
                    },
                    onSwitchToSignIn = {
                        formError = null
                        sheetMode = RegisterSheetMode.LOCAL_SIGN_IN
                    },
                )

                RegisterSheetMode.LOCAL_SIGN_IN -> LocalSignInFormContent(
                    errorMessage = formError,
                    isSubmitting = isFormSubmitting,
                    onSubmit = { gmail, password ->
                        isFormSubmitting = true
                        formError = null
                        scope.launch {
                            val result = localRepo.signInLocal(gmail, password)
                            isFormSubmitting = false
                            result.onSuccess {
                                sheetMode = RegisterSheetMode.CLOSED
                                onAuthSuccess()
                            }.onFailure { err ->
                                formError = err.message ?: "Sign in failed."
                            }
                        }
                    },
                    onSwitchToRegister = {
                        formError = null
                        sheetMode = RegisterSheetMode.REGISTER
                    },
                )

                RegisterSheetMode.CLOSED -> Unit
            }
        }
    }
}

@Composable
private fun RegisterFormContent(
    errorMessage: String?,
    isSubmitting: Boolean,
    onSubmit: (name: String, phoneNumber: String, gmail: String, password: String) -> Unit,
    onSwitchToSignIn: () -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var gmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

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
            text = "Create your account",
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = PlayfairDisplayFamily,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Register with your name, phone number, Gmail, and password.",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = PlusJakartaSansFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            placeholder = { Text("e.g., Samim Shrestha") },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_name_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = phoneNumber,
            onValueChange = { value ->
                phoneNumber = value.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
            },
            label = { Text("Phone Number") },
            placeholder = { Text("+977 98XXXXXXXX") },
            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_phone_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = gmail,
            onValueChange = { gmail = it },
            label = { Text("Gmail") },
            placeholder = { Text("yourname@gmail.com") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_gmail_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            placeholder = { Text("At least 6 characters") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility",
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_password_input"),
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = PlusJakartaSansFamily,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { onSubmit(fullName, phoneNumber, gmail, password) },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = BanknoteActionCrimson,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("register_submit_button"),
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = stringResource(R.string.action_register),
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        TextButton(
            onClick = onSwitchToSignIn,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(
                text = "Already registered? Sign in",
                fontFamily = PlusJakartaSansFamily,
                color = BanknoteActionCrimson,
            )
        }
    }
}

@Composable
private fun LocalSignInFormContent(
    errorMessage: String?,
    isSubmitting: Boolean,
    onSubmit: (gmail: String, password: String) -> Unit,
    onSwitchToRegister: () -> Unit,
) {
    var gmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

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
            text = "Welcome back",
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = PlayfairDisplayFamily,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Sign in with your registered Gmail and password.",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = PlusJakartaSansFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = gmail,
            onValueChange = { gmail = it },
            label = { Text("Gmail") },
            placeholder = { Text("yourname@gmail.com") },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("local_signin_gmail_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility",
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("local_signin_password_input"),
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = PlusJakartaSansFamily,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { onSubmit(gmail, password) },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = BanknoteActionCrimson,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("local_signin_submit_button"),
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = stringResource(R.string.action_sign_in),
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        TextButton(
            onClick = onSwitchToRegister,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(
                text = "Need a new account? Register",
                fontFamily = PlusJakartaSansFamily,
                color = BanknoteActionCrimson,
            )
        }
    }
}

@Composable
private fun GoogleGMark(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeWidth = this.size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(
            width = this.size.width - strokeWidth,
            height = this.size.height - strokeWidth,
        )
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Google Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Google Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Google Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Google Blue (right arc)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -8f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        // Google Blue horizontal bar of the "G"
        val midY = center.y
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(center.x, midY),
            end = Offset(this.size.width - inset * 0.35f, midY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt,
        )
    }
}
