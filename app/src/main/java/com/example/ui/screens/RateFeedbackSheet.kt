package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FeedbackEntity
import com.example.data.FeedbackRepository
import com.example.ui.theme.DevanagariFamily
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LocalKarobarColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.util.KarobarStrings
import com.example.util.NepaliCurrencyFormatter
import com.example.util.StatementPdfGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val FEEDBACK_RECIPIENT_EMAIL = "samraeen69@gmail.com"
private const val FEEDBACK_PREFS_NAME = "karobar_feedback_store"
private const val FEEDBACK_LIST_KEY = "submitted_feedback_json"
private const val MAX_FEEDBACK_CHARS = 500

private enum class FeedbackSheetTab {
    SUBMIT,
    ADMIN_INBOX,
}

private enum class HelpfulnessOption(val enLabel: String, val neLabel: String) {
    NOT_HELPFUL("Not helpful", "उपयोगी छैन"),
    SLIGHTLY_HELPFUL("Slightly helpful", "थोरै उपयोगी"),
    SOMEWHAT_HELPFUL("Somewhat helpful", "ठिकै उपयोगी"),
    HELPFUL("Helpful", "उपयोगी"),
    VERY_HELPFUL("Very helpful", "धेरै उपयोगी");

    companion object {
        fun fromName(raw: String): HelpfulnessOption =
            entries.firstOrNull { it.name == raw } ?: HELPFUL
    }
}

private enum class FeedbackCategory(val enLabel: String, val neLabel: String) {
    BUG("Bug", "बग / समस्या"),
    IDEA("Idea", "सुझाव / विचार"),
    DESIGN("Design", "डिजाइन"),
    OTHER("Other", "अन्य");

    companion object {
        fun fromName(raw: String): FeedbackCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

private data class FeedbackRecord(
    val rating: Int,
    val helpfulness: HelpfulnessOption,
    val category: FeedbackCategory,
    val message: String,
    val email: String,
    val submittedAtMillis: Long,
    val syncedToCloud: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RateFeedbackSheet(
    defaultUserName: String = "",
    defaultEmail: String,
    isNepaliMode: Boolean,
    useBsCalendar: Boolean = false,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily

    val feedbackRepo = remember(context) { FeedbackRepository(context) }
    val isFirebaseSignedIn = remember(feedbackRepo) { feedbackRepo.isFirebaseAuthenticated() }
    val isAdmin = remember(feedbackRepo) { feedbackRepo.isCurrentUserAdmin() }

    var activeTab by remember { mutableStateOf(FeedbackSheetTab.SUBMIT) }
    var starRating by remember { mutableIntStateOf(0) }
    var helpfulness by remember { mutableStateOf(HelpfulnessOption.HELPFUL) }
    var category by remember { mutableStateOf(FeedbackCategory.IDEA) }
    var message by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(defaultEmail) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var submittedRecord by remember { mutableStateOf<FeedbackRecord?>(null) }
    var emailLaunchNotice by remember { mutableStateOf<String?>(null) }

    // Admin Inbox live Firestore feed (only attached when signed in as verified app owner)
    var inboxItems by remember { mutableStateOf<List<FeedbackEntity>>(emptyList()) }
    var isInboxLoading by remember { mutableStateOf(isAdmin) }
    var inboxError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<FeedbackEntity?>(null) }

    LaunchedEffect(isAdmin) {
        if (!isAdmin) return@LaunchedEffect
        isInboxLoading = true
        inboxError = null
        feedbackRepo.observeAllFeedbackForAdmin()
            .catch { error ->
                if (error is CancellationException) throw error
                isInboxLoading = false
                inboxError = KarobarStrings.text(
                    "Could not load feedback inbox. Check your connection.",
                    "सुझाव इनबक्स लोड गर्न सकिएन। इन्टरनेट जाँच गर्नुहोस्।",
                    isNepaliMode,
                )
            }
            .collect { list ->
                inboxItems = list
                isInboxLoading = false
                inboxError = null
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("rate_feedback_sheet"),
        ) {
            Text(
                text = KarobarStrings.text("Rate & Feedback", "रेटिङ र सुझाव", isNepaliMode),
                fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                fontSize = 26.sp,
                fontWeight = if (isNepaliMode) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = KarobarStrings.text(
                    "Help us make KARO better for your daily spending.",
                    "तपाईंको दैनिक हिसाबकिताब अझ सहज बनाउन सुझाव दिनुहोस्।",
                    isNepaliMode,
                ),
                fontFamily = bodyFont,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Admin-only tab switcher to inspect all Firestore feedback submissions live inside the app
            if (isAdmin) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = activeTab == FeedbackSheetTab.SUBMIT,
                        onClick = { activeTab = FeedbackSheetTab.SUBMIT },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.RateReview,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = KarobarStrings.text("Submit", "पठाउनुहोस्", isNepaliMode),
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
                        modifier = Modifier.testTag("feedback_tab_submit"),
                    )
                    FilterChip(
                        selected = activeTab == FeedbackSheetTab.ADMIN_INBOX,
                        onClick = { activeTab = FeedbackSheetTab.ADMIN_INBOX },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Inbox,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            val countText = NepaliCurrencyFormatter.toDevanagariDigits(
                                inboxItems.size.toString(),
                                isNepaliMode,
                            )
                            Text(
                                text = KarobarStrings.text(
                                    "Inbox ($countText)",
                                    "इनबक्स ($countText)",
                                    isNepaliMode,
                                ),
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
                        modifier = Modifier.testTag("feedback_tab_inbox"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isAdmin && activeTab == FeedbackSheetTab.ADMIN_INBOX) {
                AdminFeedbackInboxSection(
                    items = inboxItems,
                    isLoading = isInboxLoading,
                    errorText = inboxError,
                    isNepaliMode = isNepaliMode,
                    useBsCalendar = useBsCalendar,
                    onDeleteRequest = { pendingDeleteItem = it },
                )
            } else {
                val completed = submittedRecord
                if (completed != null) {
                    // Thank-You State
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("feedback_thank_you_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = if (completed.syncedToCloud) Icons.Rounded.CloudDone else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = karobarColors.incomeGreen,
                            modifier = Modifier.size(54.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = KarobarStrings.text("Thank you for your feedback!", "तपाईंको सुझावको लागि धन्यवाद!", isNepaliMode),
                            fontFamily = if (isNepaliMode) DevanagariFamily else PlayfairDisplayFamily,
                            fontSize = 24.sp,
                            fontWeight = if (isNepaliMode) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (completed.syncedToCloud) {
                                KarobarStrings.text(
                                    "Your rating and feedback have been securely saved to Firebase.",
                                    "तपाईंको रेटिङ र सुझाव सुरक्षित रूपमा Firebase मा सुरक्षित गरियो।",
                                    isNepaliMode,
                                )
                            } else {
                                KarobarStrings.text(
                                    "Saved locally on this device. You can also send it via email below.",
                                    "तपाईंको सुझाव डिभाइसमा सुरक्षित छ। तलको बटनबाट इमेल पनि पठाउन सक्नुहुन्छ।",
                                    isNepaliMode,
                                )
                            },
                            fontFamily = bodyFont,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = karobarColors.banknoteCard,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    repeat(5) { idx ->
                                        Icon(
                                            imageVector = if (idx < completed.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = null,
                                            tint = if (idx < completed.rating) karobarColors.brassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${if (isNepaliMode) completed.category.neLabel else completed.category.enLabel} • ${
                                            if (isNepaliMode) completed.helpfulness.neLabel else completed.helpfulness.enLabel
                                        }",
                                        fontFamily = bodyFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (completed.message.isNotBlank()) {
                                    Text(
                                        text = completed.message,
                                        fontFamily = bodyFont,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        if (!emailLaunchNotice.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = emailLaunchNotice.orEmpty(),
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val launched = launchFeedbackMailto(context, completed)
                                    emailLaunchNotice = if (launched) null else KarobarStrings.text(
                                        "No email app found. Your feedback is already saved.",
                                        "इमेल एप भेटिएन। तपाईंको सुझाव पहिले नै सुरक्षित छ।",
                                        isNepaliMode,
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("feedback_open_email_button"),
                            ) {
                                Icon(Icons.Rounded.MailOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = KarobarStrings.text("Email Copy", "इमेल पठाउनुहोस्", isNepaliMode),
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("feedback_done_button"),
                            ) {
                                Text(
                                    text = KarobarStrings.text("Done", "समाप्त", isNepaliMode),
                                    fontFamily = bodyFont,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                } else {
                    // Feedback Form
                    Text(
                        text = KarobarStrings.text("Your Rating", "तपाईंको रेटिङ", isNepaliMode),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        (1..5).forEach { star ->
                            val selected = star <= starRating
                            IconButton(
                                onClick = {
                                    starRating = star
                                    submitError = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("feedback_star_$star"),
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = KarobarStrings.text(
                                        "$star out of 5 stars",
                                        "५ मध्ये $star तारा",
                                        isNepaliMode,
                                    ),
                                    tint = if (selected) karobarColors.brassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        if (starRating > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            val starNum = NepaliCurrencyFormatter.toDevanagariDigits(starRating.toString(), isNepaliMode)
                            val fiveNum = NepaliCurrencyFormatter.toDevanagariDigits("5", isNepaliMode)
                            Text(
                                text = "$starNum/$fiveNum",
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = KarobarStrings.text(
                            "How helpful is KARO to you?",
                            "KARO तपाईंको लागि कत्तिको उपयोगी छ?",
                            isNepaliMode,
                        ),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        HelpfulnessOption.entries.forEach { option ->
                            FilterChip(
                                selected = helpfulness == option,
                                onClick = { helpfulness = option },
                                label = {
                                    Text(
                                        text = if (isNepaliMode) option.neLabel else option.enLabel,
                                        fontFamily = bodyFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("feedback_helpful_${option.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = KarobarStrings.text("Category", "वर्ग", isNepaliMode),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FeedbackCategory.entries.forEach { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = item },
                                label = {
                                    Text(
                                        text = if (isNepaliMode) item.neLabel else item.enLabel,
                                        fontFamily = bodyFont,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("feedback_category_${item.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = message,
                        onValueChange = { updated ->
                            message = if (updated.length <= MAX_FEEDBACK_CHARS) {
                                updated
                            } else {
                                updated.take(MAX_FEEDBACK_CHARS)
                            }
                            submitError = null
                        },
                        label = {
                            Text(
                                text = KarobarStrings.text("Tell us more", "आफ्नो अनुभव वा सुझाव लेख्नुहोस्", isNepaliMode),
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                            )
                        },
                        placeholder = {
                            Text(
                                text = KarobarStrings.text(
                                    "Share a bug, feature idea, or design thought...",
                                    "समस्या, नयाँ सुविधाको विचार वा डिजाइन सुझाव लेख्नुहोस्...",
                                    isNepaliMode,
                                ),
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        supportingText = {
                            val currentCount = NepaliCurrencyFormatter.toDevanagariDigits(message.length.toString(), isNepaliMode)
                            val maxCount = NepaliCurrencyFormatter.toDevanagariDigits(MAX_FEEDBACK_CHARS.toString(), isNepaliMode)
                            Text(
                                text = "$currentCount / $maxCount",
                                fontFamily = bodyFont,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feedback_char_counter"),
                                textAlign = TextAlign.End,
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_message_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = {
                            Text(
                                text = KarobarStrings.text("Email (optional)", "इमेल (ऐच्छिक)", isNepaliMode),
                                fontFamily = bodyFont,
                                fontSize = 13.sp,
                            )
                        },
                        placeholder = {
                            Text(
                                text = "you@example.com",
                                fontFamily = bodyFont,
                                fontSize = 14.sp,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_email_input"),
                    )

                    if (!submitError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = submitError.orEmpty(),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (isSubmitting) return@Button
                            isSubmitting = true
                            submitError = null
                            val trimmedMessage = message.trim()
                            val trimmedEmail = email.trim()
                            val now = System.currentTimeMillis()
                            scope.launch {
                                val cloudSynced = if (isFirebaseSignedIn) {
                                    feedbackRepo.submitFeedback(
                                        userName = defaultUserName,
                                        rating = starRating,
                                        helpfulness = helpfulness.name,
                                        category = category.name,
                                        message = trimmedMessage,
                                        email = trimmedEmail,
                                    ).isSuccess
                                } else {
                                    false
                                }

                                val record = FeedbackRecord(
                                    rating = starRating,
                                    helpfulness = helpfulness,
                                    category = category,
                                    message = trimmedMessage,
                                    email = trimmedEmail,
                                    submittedAtMillis = now,
                                    syncedToCloud = cloudSynced,
                                )
                                saveFeedbackLocally(context, record)
                                isSubmitting = false
                                submittedRecord = record
                            }
                        },
                        enabled = starRating in 1..5 && !isSubmitting,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("feedback_submit_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = KarobarStrings.text("Submitting...", "पठाउँदैछ...", isNepaliMode),
                                fontFamily = bodyFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = KarobarStrings.text("Submit Feedback", "सुझाव पठाउनुहोस्", isNepaliMode),
                                fontFamily = bodyFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = {
                Text(
                    text = KarobarStrings.text("Delete Feedback?", "सुझाव हटाउने?", isNepaliMode),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = KarobarStrings.text(
                        "Permanently remove this feedback from Firebase?",
                        "यो सुझाव Firebase बाट स्थायी रूपमा हटाउने?",
                        isNepaliMode,
                    ),
                    fontFamily = bodyFont,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idToDelete = target.id
                        pendingDeleteItem = null
                        scope.launch {
                            feedbackRepo.deleteFeedback(idToDelete)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(KarobarStrings.text("Delete", "हटाउनुहोस्", isNepaliMode), fontFamily = bodyFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(KarobarStrings.text("Cancel", "रद्द", isNepaliMode), fontFamily = bodyFont)
                }
            },
        )
    }
}

@Composable
private fun AdminFeedbackInboxSection(
    items: List<FeedbackEntity>,
    isLoading: Boolean,
    errorText: String?,
    isNepaliMode: Boolean,
    useBsCalendar: Boolean,
    onDeleteRequest: (FeedbackEntity) -> Unit,
) {
    val karobarColors = LocalKarobarColors.current
    val bodyFont = if (isNepaliMode) DevanagariFamily else InterFamily

    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        !errorText.isNullOrBlank() -> {
            Text(
                text = errorText,
                fontFamily = bodyFont,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        items.isEmpty() -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = karobarColors.banknoteCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inbox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = KarobarStrings.text("No feedback submitted yet", "अहिलेसम्म कुनै सुझाव आएको छैन", isNepaliMode),
                        fontFamily = bodyFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = KarobarStrings.text(
                            "Submissions from Google-signed-in users appear here and in Firebase Console under the 'feedback' collection.",
                            "प्रयोगकर्ताले पठाएका सुझावहरू यहाँ र Firebase Console को 'feedback' मा देखिनेछन्।",
                            isNepaliMode,
                        ),
                        fontFamily = bodyFont,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        else -> {
            val avgRating = items.map { it.rating }.average()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = KarobarStrings.text(
                            "${items.size} submission${if (items.size == 1) "" else "s"} in Firebase",
                            "Firebase मा ${NepaliCurrencyFormatter.toDevanagariDigits(items.size.toString(), true)} सुझाव",
                            isNepaliMode,
                        ),
                        fontFamily = bodyFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = karobarColors.brassGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f / 5", avgRating),
                            fontFamily = bodyFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    val cat = FeedbackCategory.fromName(item.category)
                    val help = HelpfulnessOption.fromName(item.helpfulness)
                    val dateLabel = item.createdAt?.toDate()?.time?.let { millis ->
                        StatementPdfGenerator.formatStatementDate(millis, isNepaliMode, useBsCalendar)
                    }.orEmpty()

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = karobarColors.banknoteCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_inbox_item_${item.id}"),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.userName.ifBlank { "Karobar User" },
                                        fontFamily = bodyFont,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subLine = buildString {
                                        if (item.email.isNotBlank()) append(item.email)
                                        if (dateLabel.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(dateLabel)
                                        }
                                    }
                                    if (subLine.isNotBlank()) {
                                        Text(
                                            text = subLine,
                                            fontFamily = bodyFont,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteRequest(item) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = KarobarStrings.text("Delete feedback", "सुझाव हटाउनुहोस्", isNepaliMode),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                repeat(5) { idx ->
                                    Icon(
                                        imageVector = if (idx < item.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (idx < item.rating) karobarColors.brassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${if (isNepaliMode) cat.neLabel else cat.enLabel} • ${
                                        if (isNepaliMode) help.neLabel else help.enLabel
                                    } • v${item.appVersion}",
                                    fontFamily = bodyFont,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (item.message.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.message,
                                    fontFamily = bodyFont,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun saveFeedbackLocally(context: Context, record: FeedbackRecord) {
    val prefs = context.getSharedPreferences(FEEDBACK_PREFS_NAME, Context.MODE_PRIVATE)
    val existingRaw = prefs.getString(FEEDBACK_LIST_KEY, "[]") ?: "[]"
    val array = runCatching { JSONArray(existingRaw) }.getOrElse { JSONArray() }
    val obj = JSONObject().apply {
        put("rating", record.rating)
        put("helpfulness", record.helpfulness.enLabel)
        put("category", record.category.enLabel)
        put("message", record.message)
        put("email", record.email)
        put("submittedAt", record.submittedAtMillis)
        put("syncedToCloud", record.syncedToCloud)
    }
    array.put(obj)
    prefs.edit().putString(FEEDBACK_LIST_KEY, array.toString()).apply()
}

private fun launchFeedbackMailto(context: Context, record: FeedbackRecord): Boolean {
    val subject = "KARO Feedback (${record.category.enLabel}) - ${record.rating}/5 Stars"
    val body = buildString {
        appendLine("Rating: ${record.rating} / 5 stars")
        appendLine("How helpful is KARO: ${record.helpfulness.enLabel}")
        appendLine("Category: ${record.category.enLabel}")
        if (record.email.isNotBlank()) {
            appendLine("Reply-to Email: ${record.email}")
        }
        appendLine()
        appendLine("Feedback:")
        appendLine(record.message.ifBlank { "(No additional message)" })
    }
    val mailtoUri = Uri.parse(
        "mailto:$FEEDBACK_RECIPIENT_EMAIL" +
            "?subject=${Uri.encode(subject)}" +
            "&body=${Uri.encode(body)}",
    )
    val mailtoIntent = Intent(Intent.ACTION_SENDTO, mailtoUri)
    return runCatching {
        context.startActivity(mailtoIntent)
        true
    }.getOrElse { false }
}
