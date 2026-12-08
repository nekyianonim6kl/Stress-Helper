package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.BotPersona
import com.example.data.model.UserPreferences
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Keep
@IgnoreExtraProperties
data class CloudMoodEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moodKey: String = "OKAY",
    val note: String = "",
    val facialCue: String? = null,
    val dayKey: String = "",
    val localCreatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "user",
    val text: String = "",
    val languageCode: String = "en",
    val botPersona: String = "girl",
    val crisisFlag: Boolean = false,
    val localCreatedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val languageCode: String = "auto",
    val botPersona: String = "girl",
    val darkTheme: Boolean = false,
    val voiceRate: Double = 1.0,
    val voiceProfile: String = "default",
    val cameraEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSyncRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    private val auth = Firebase.auth
    private val credentialManager by lazy { CredentialManager.create(context.applicationContext) }

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before cloud sync.")
    }

    suspend fun attemptSilentAutoSignIn(): Result<FirebaseUser?> {
        if (auth.currentUser != null) return Result.success(auth.currentUser)
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                Result.success(auth.currentUser)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(null)
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            return Result.failure(IllegalStateException("Missing default_web_client_id", e))
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        return try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                val user = auth.currentUser
                    ?: return Result.failure(IllegalStateException("Google authentication succeeded without user."))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type"))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    suspend fun uploadMoodEntry(entry: MoodEntryEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeId = entry.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docRef = db.collection("users").document(uid)
            .collection("moodEntries").document(safeId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "moodKey" to entry.moodKey,
                "note" to entry.note.take(1000),
                "facialCue" to entry.facialCue?.take(64),
                "dayKey" to entry.dayKey.take(16),
                "localCreatedMillis" to entry.createdMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun uploadChatMessage(msg: ChatMessageEntity): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val safeId = msg.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docRef = db.collection("users").document(uid)
            .collection("chatMessages").document(safeId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "sender" to if (msg.sender == "model") "model" else "user",
                "text" to msg.text.take(6000).ifBlank { "..." },
                "languageCode" to msg.languageCode.take(12).ifBlank { "en" },
                "botPersona" to BotPersona.fromId(msg.botPersona).id,
                "crisisFlag" to msg.crisisFlag,
                "localCreatedMillis" to msg.createdMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun uploadPreferences(prefs: UserPreferences): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docRef = db.collection("users").document(uid)
            .collection("preferences").document("settings")
        return try {
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "nickname" to prefs.nickname.take(40),
                        "languageCode" to prefs.languageSetting.take(12).ifBlank { "auto" },
                        "botPersona" to prefs.botPersona.id,
                        "darkTheme" to prefs.darkTheme,
                        "voiceRate" to prefs.voiceRate.toDouble().coerceIn(0.5, 2.0),
                        "voiceProfile" to prefs.voiceProfile.take(64).ifBlank { "default" },
                        "cameraEnabled" to prefs.cameraEnabled,
                        "micEnabled" to prefs.micEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "nickname" to prefs.nickname.take(40),
                        "languageCode" to prefs.languageSetting.take(12).ifBlank { "auto" },
                        "botPersona" to prefs.botPersona.id,
                        "darkTheme" to prefs.darkTheme,
                        "voiceRate" to prefs.voiceRate.toDouble().coerceIn(0.5, 2.0),
                        "voiceProfile" to prefs.voiceProfile.take(64).ifBlank { "default" },
                        "cameraEnabled" to prefs.cameraEnabled,
                        "micEnabled" to prefs.micEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllCloudMoods(): Result<List<MoodEntryEntity>> {
        return try {
            val uid = requireUserId()
            val path = "users/$uid/moodEntries"
            val snap = db.collection("users").document(uid)
                .collection("moodEntries").get().await()
            val items = snap.documents.mapNotNull { doc ->
                val obj = doc.toObject(
                    CloudMoodEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                MoodEntryEntity(
                    id = obj.id.ifBlank { doc.id },
                    moodKey = obj.moodKey,
                    note = obj.note,
                    facialCue = obj.facialCue,
                    dayKey = obj.dayKey,
                    createdMillis = obj.localCreatedMillis
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/${auth.currentUser?.uid}/moodEntries")
            Result.failure(e)
        }
    }

    suspend fun fetchAllCloudMessages(): Result<List<ChatMessageEntity>> {
        return try {
            val uid = requireUserId()
            val snap = db.collection("users").document(uid)
                .collection("chatMessages").get().await()
            val items = snap.documents.mapNotNull { doc ->
                val obj = doc.toObject(
                    CloudChatMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: return@mapNotNull null
                ChatMessageEntity(
                    id = obj.id.ifBlank { doc.id },
                    sender = obj.sender,
                    text = obj.text,
                    languageCode = obj.languageCode,
                    botPersona = obj.botPersona,
                    crisisFlag = obj.crisisFlag,
                    createdMillis = obj.localCreatedMillis
                )
            }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/${auth.currentUser?.uid}/chatMessages")
            Result.failure(e)
        }
    }

    suspend fun clearCloudChatHistory(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val col = db.collection("users").document(uid).collection("chatMessages")
            val docs = col.get().await()
            for (doc in docs.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/chatMessages")
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudUserData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val userDoc = db.collection("users").document(uid)
            for (sub in listOf("moodEntries", "chatMessages", "preferences")) {
                val snap = userDoc.collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
