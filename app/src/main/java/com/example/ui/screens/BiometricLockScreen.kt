package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.auth.BiometricAuthManager
import com.example.auth.BiometricAvailability
import com.example.auth.findFragmentActivity
import com.example.ui.components.KarobarBrandLockup
import com.example.ui.theme.BanknoteActionCrimson
import com.example.ui.theme.BanknoteCrimson
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.ParchmentSheet
import com.example.ui.theme.ParchmentSky
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.util.KarobarStrings
import kotlinx.coroutines.delay

@Composable
fun BiometricLockScreen(
    displayName: String,
    email: String?,
    photoUrl: String?,
    isDarkTheme: Boolean,
    isNepaliMode: Boolean,
    onUnlocked: () -> Unit,
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val karobarColors = LocalKarobarColors.current
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPromptActive by remember { mutableStateOf(false) }

    val launchFingerprintPrompt: () -> Unit = {
        if (!isPromptActive) {
            val activity = context.findFragmentActivity()
            if (activity == null) {
                errorMessage = KarobarStrings.text(
                    "Unable to start fingerprint authentication on this screen.",
                    "फिंगरप्रिन्ट प्रमाणिकरण सुरु गर्न सकिएन।",
                    isNepaliMode,
                )
            } else {
                when (BiometricAuthManager.checkAvailability(context)) {
                    BiometricAvailability.AVAILABLE -> {
                        errorMessage = null
                        isPromptActive = true
                        BiometricAuthManager.authenticate(
                            activity = activity,
                            title = KarobarStrings.text(
                                "KAROबार Fingerprint Login",
                                "KAROबार फिंगरप्रिन्ट लगइन",
                                isNepaliMode,
                            ),
                            subtitle = KarobarStrings.text(
                                "Touch the fingerprint sensor to log in as $displayName",
                                "$displayName को रूपमा लगइन गर्न फिंगरप्रिन्ट छुनुहोस्",
                                isNepaliMode,
                            ),
                            negativeButtonText = KarobarStrings.text(
                                "Cancel",
                                "रद्द गर्नुहोस्",
                                isNepaliMode,
                            ),
                            onSuccess = {
                                isPromptActive = false
                                errorMessage = null
                                onUnlocked()
                            },
                            onError = { msg ->
                                isPromptActive = false
                                errorMessage = msg
                            },
                            onCancelled = {
                                isPromptActive = false
                            },
                        )
                    }

                    BiometricAvailability.NONE_ENROLLED -> {
                        errorMessage = KarobarStrings.text(
                            "No fingerprint found on your device. Add one in Settings or switch account.",
                            "यो फोनमा फिंगरप्रिन्ट दर्ता छैन। सेटिङमा थप्नुहोस् वा अर्को खाता प्रयोग गर्नुहोस्।",
                            isNepaliMode,
                        )
                    }

                    BiometricAvailability.NO_HARDWARE,
                    BiometricAvailability.UNAVAILABLE -> {
                        // Hardware removed or disabled after enrollment; unlock safely so user isn't trapped
                        onUnlocked()
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(220L)
        launchFingerprintPrompt()
    }

    val pulseScale: Float
    val pulseAlpha: Float
    if (!isPromptActive) {
        val pulseTransition = rememberInfiniteTransition(label = "fingerprintPulse")
        val animatedScale by pulseTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulseScale",
        )
        val animatedAlpha by pulseTransition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulseAlpha",
        )
        pulseScale = animatedScale
        pulseAlpha = animatedAlpha
    } else {
        pulseScale = 1.0f
        pulseAlpha = 0.14f
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val bgGradient = remember(isDarkTheme, karobarColors.headerMaroon, backgroundColor) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    karobarColors.headerMaroon,
                    backgroundColor,
                    backgroundColor,
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    ParchmentSky,
                    ParchmentSky.copy(alpha = 0.96f),
                    ParchmentSheet,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
            .testTag("biometric_lock_screen"),
    ) {
        // Subtle Himalayan backdrop
        Image(
            painter = painterResource(id = R.drawable.img_card_mountain_range),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(300.dp)
                .alpha(if (isDarkTheme) 0.06f else 0.09f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp)
                .widthIn(max = 460.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Brand Identity
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(12.dp))
                KarobarBrandLockup(
                    color = if (isDarkTheme) Color.White else BanknoteCrimson,
                    karoSize = 36.sp,
                    barSize = 16.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = KarobarStrings.text(
                        "Quick Fingerprint Login",
                        "छिटो फिंगरप्रिन्ट लगइन",
                        isNepaliMode,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Center User Card + Pulsing Fingerprint Medallion
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = karobarColors.banknoteCard,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                ),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // User Avatar
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, karobarColors.brassGold.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = (displayName.firstOrNull()?.uppercaseChar() ?: 'K').toString(),
                            fontFamily = PlayfairDisplayFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(photoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = KarobarStrings.text(
                                    "Profile picture",
                                    "प्रोफाइल फोटो",
                                    isNepaliMode,
                                ),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "${KarobarStrings.text("Namaste,", "नमस्ते,", isNepaliMode)} $displayName",
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = PlusJakartaSansFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Tactile Pulsing Fingerprint Medallion
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(116.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                    alpha = pulseAlpha
                                }
                                .clip(CircleShape)
                                .background(BanknoteActionCrimson),
                        )
                        Surface(
                            onClick = launchFingerprintPrompt,
                            shape = CircleShape,
                            color = BanknoteActionCrimson,
                            contentColor = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(86.dp)
                                .testTag("biometric_unlock_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = stringResource(R.string.cd_fingerprint_unlock),
                                    modifier = Modifier.size(46.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = KarobarStrings.text(
                            "Touch the fingerprint sensor to enter your ledger",
                            "आफ्नो खाता खोल्न फिंगरप्रिन्ट सेन्सरमा छुनुहोस्",
                            isNepaliMode,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = launchFingerprintPrompt,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BanknoteActionCrimson,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("biometric_verify_cta"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = KarobarStrings.text(
                                "Verify Fingerprint",
                                "फिंगरप्रिन्ट प्रमाणित गर्नुहोस्",
                                isNepaliMode,
                            ),
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }

            // Bottom Switch Account / Sign Out option
            TextButton(
                onClick = onSwitchAccount,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .testTag("biometric_switch_account_button"),
            ) {
                Text(
                    text = KarobarStrings.text(
                        "Sign in with another account",
                        "अर्को खाताबाट साइन इन गर्नुहोस्",
                        isNepaliMode,
                    ),
                    fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun BiometricEnrollmentDialog(
    isNepaliMode: Boolean,
    onEnableClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = KarobarStrings.text(
                    "Enable Fingerprint Login?",
                    "फिंगरप्रिन्ट लगइन खोल्ने?",
                    isNepaliMode,
                ),
                fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = KarobarStrings.text(
                    "Use your fingerprint to log in to KAROबार instantly next time — no need to sign in again, while keeping your finances private.",
                    "अर्को पटक साइन इन नगरी फिंगरप्रिन्टबाट छिटो KAROबार खोल्नुहोस् र आफ्नो हिसाब सुरक्षित राख्नुहोस्।",
                    isNepaliMode,
                ),
                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            Button(
                onClick = onEnableClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BanknoteActionCrimson,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("enable_biometric_confirm_button"),
            ) {
                Text(
                    text = KarobarStrings.text("Enable Fingerprint", "फिंगरप्रिन्ट खोल्नुहोस्", isNepaliMode),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("enable_biometric_dismiss_button"),
            ) {
                Text(
                    text = KarobarStrings.text("Not now", "अहिले होइन", isNepaliMode),
                )
            }
        },
    )
}

@Composable
fun BiometricNotEnrolledDialog(
    isNepaliMode: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = KarobarStrings.text(
                    "No Fingerprint Set Up",
                    "फिंगरप्रिन्ट दर्ता गरिएको छैन",
                    isNepaliMode,
                ),
                fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
            )
        },
        text = {
            Text(
                text = KarobarStrings.text(
                    "Add a fingerprint in your Android Security Settings first, then come back to enable Fingerprint Login in KAROबार.",
                    "पहिले आफ्नो फोनको सुरक्षा सेटिङमा फिंगरप्रिन्ट थप्नुहोस्, अनि KAROबार मा फिंगरप्रिन्ट लगइन खोल्नुहोस्।",
                    isNepaliMode,
                ),
                fontFamily = if (isNepaliMode) DevanagariFamily else PlusJakartaSansFamily,
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = KarobarStrings.text("Open Settings", "सेटिङ खोल्नुहोस्", isNepaliMode),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(KarobarStrings.text("Cancel", "रद्द गर्नुहोस्", isNepaliMode))
            }
        },
    )
}
