package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val MAX_MESSAGE_CHARS = 16000
private const val MAX_WAKE_PHRASE_CHARS = 40
private const val PREFERENCES_DOC_ID = "preferences"

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = MessageRole.USER.raw,
    val text: String = "",
    val languageCode: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val languageMode: String = LanguageMode.ENGLISH.code,
    val autoSpeak: Boolean = true,
    val speechRate: Double = 1.0,
    val speechPitch: Double = 1.0,
    val responseStyle: String = ResponseStyle.BALANCED.id,
    val wakeWordEnabled: Boolean = false,
    val wakePhrase: String = "Hey Jarvis",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class JarvisFirestoreRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { doc ->
                        ChatMessage(
                            id = doc.id,
                            role = MessageRole.fromRaw(doc.role),
                            text = doc.text,
                            timestamp = doc.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            languageCode = doc.languageCode
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSettings(uid: String): Flow<JarvisSettings> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid/settings/$PREFERENCES_DOC_ID"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("settings")
                .document(PREFERENCES_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        JarvisSettings()
                    } else {
                        val doc = snapshot.toObject(
                            UserSettingsDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        val rawRate = (snapshot.data?.get("speechRate") as? Number)?.toFloat()
                            ?: doc?.speechRate?.toFloat()
                            ?: 1.0f
                        val rawPitch = (snapshot.data?.get("speechPitch") as? Number)?.toFloat()
                            ?: doc?.speechPitch?.toFloat()
                            ?: 1.0f
                        val safeWakePhrase = doc?.wakePhrase
                            ?.trim()
                            ?.take(MAX_WAKE_PHRASE_CHARS)
                            ?.ifBlank { "Hey Jarvis" }
                            ?: "Hey Jarvis"
                        JarvisSettings(
                            languageMode = LanguageMode.fromCode(doc?.languageMode),
                            autoSpeak = doc?.autoSpeak ?: true,
                            speechRate = rawRate.coerceIn(0.6f, 1.6f),
                            speechPitch = rawPitch.coerceIn(0.7f, 1.4f),
                            responseStyle = ResponseStyle.fromId(doc?.responseStyle),
                            wakeWordEnabled = doc?.wakeWordEnabled ?: false,
                            wakePhrase = safeWakePhrase
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveMessage(
        role: MessageRole,
        text: String,
        languageCode: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val safeText = text.trim().take(MAX_MESSAGE_CHARS)
            require(safeText.isNotEmpty()) { "Message text must not be empty" }
            val safeLang = when (languageCode) {
                "en", "bn", "auto" -> languageCode
                else -> "en"
            }

            val docRef = db.collection("users")
                .document(uid)
                .collection("messages")
                .document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "role" to role.raw,
                "text" to safeText,
                "languageCode" to safeLang,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(): Result<Unit> {
        val uidOrLabel = auth.currentUser?.uid ?: "unauthenticated"
        val collectionPath = "users/$uidOrLabel/messages"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("messages")
            val snapshot = collectionRef.get().await()
            if (snapshot.isEmpty) {
                return Result.success(Unit)
            }
            snapshot.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, collectionPath)
            Result.failure(e)
        }
    }

    suspend fun saveSettings(settings: JarvisSettings): Result<Unit> {
        val uidOrLabel = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidOrLabel/settings/$PREFERENCES_DOC_ID"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("settings")
                .document(PREFERENCES_DOC_ID)
            docPath = docRef.path

            val clampedRate = settings.speechRate.coerceIn(0.6f, 1.6f).toDouble()
            val clampedPitch = settings.speechPitch.coerceIn(0.7f, 1.4f).toDouble()
            val safePhrase = settings.wakePhrase.trim().take(MAX_WAKE_PHRASE_CHARS).ifBlank { "Hey Jarvis" }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mapOf(
                    "languageMode" to settings.languageMode.code,
                    "autoSpeak" to settings.autoSpeak,
                    "speechRate" to clampedRate,
                    "speechPitch" to clampedPitch,
                    "responseStyle" to settings.responseStyle.id,
                    "wakeWordEnabled" to settings.wakeWordEnabled,
                    "wakePhrase" to safePhrase,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "languageMode" to settings.languageMode.code,
                    "autoSpeak" to settings.autoSpeak,
                    "speechRate" to clampedRate,
                    "speechPitch" to clampedPitch,
                    "responseStyle" to settings.responseStyle.id,
                    "wakeWordEnabled" to settings.wakeWordEnabled,
                    "wakePhrase" to safePhrase,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
