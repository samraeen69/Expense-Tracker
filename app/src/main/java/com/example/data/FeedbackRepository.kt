package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_FEEDBACK_EMAIL = "samraeen69@gmail.com"

private val ALLOWED_HELPFULNESS = setOf(
    "NOT_HELPFUL",
    "SLIGHTLY_HELPFUL",
    "SOMEWHAT_HELPFUL",
    "HELPFUL",
    "VERY_HELPFUL",
)

private val ALLOWED_FEEDBACK_CATEGORIES = setOf("BUG", "IDEA", "DESIGN", "OTHER")

/**
 * Zero-trust Firestore repository for the top-level /feedback/{feedbackId} collection.
 * - Any signed-in Firebase user can submit validated feedback.
 * - Only the verified app admin (samraeen69@gmail.com) can list and manage all submissions.
 * - Always connects to the named Firestore database ID (R.string.firestore_database_id).
 */
class FeedbackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    fun isFirebaseAuthenticated(): Boolean = auth.currentUser != null

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email.equals(ADMIN_FEEDBACK_EMAIL, ignoreCase = true)
    }

    suspend fun submitFeedback(
        userName: String,
        rating: Int,
        helpfulness: String,
        category: String,
        message: String,
        email: String,
    ): Result<Unit> {
        var docPath = "feedback"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Sign in with Google to sync feedback to Firebase."))
            val uid = user.uid
            if (uid.isBlank()) {
                return Result.failure(IllegalStateException("Missing authenticated user ID."))
            }
            val safeRating = rating.coerceIn(1, 5)
            val safeHelpfulness = if (helpfulness in ALLOWED_HELPFULNESS) helpfulness else "HELPFUL"
            val safeCategory = if (category in ALLOWED_FEEDBACK_CATEGORIES) category else "IDEA"
            val cleanName = userName.trim().ifBlank {
                user.displayName?.trim().orEmpty().ifBlank { "Karobar User" }
            }.take(80)
            val cleanMessage = message.trim().take(500)
            val cleanEmail = email.trim().take(160)
            val appVersion = BuildConfig.VERSION_NAME.trim().ifBlank { "1.0" }.take(30)

            val docRef = db.collection("feedback").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to cleanName,
                    "rating" to safeRating,
                    "helpfulness" to safeHelpfulness,
                    "category" to safeCategory,
                    "message" to cleanMessage,
                    "email" to cleanEmail,
                    "appVersion" to appVersion,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllFeedbackForAdmin(): Flow<List<FeedbackEntity>> = flow {
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "feedback"
        emitAll(
            db.collection("feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeedbackEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && isCurrentUserAdmin()) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun deleteFeedback(feedbackId: String): Result<Unit> {
        val docPath = "feedback/$feedbackId"
        return try {
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the verified app owner can delete feedback."))
            }
            require(feedbackId.isNotBlank()) { "Feedback ID must not be blank" }
            db.collection("feedback")
                .document(feedbackId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
