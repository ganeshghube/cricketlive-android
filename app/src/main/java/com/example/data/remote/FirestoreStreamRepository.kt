package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.model.SavedMatchSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreStreamRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    fun observeUserProfile(userId: String): Flow<UserChannelProfile?> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserChannelProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    fun observeSchedules(userId: String): Flow<List<StreamSchedule>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val colRef = db.collection("users").document(userId).collection("streamSchedules")
        return colRef.orderBy("scheduledAtMillis", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StreamSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                }
                throw error
            }
    }

    fun observeSavedMatches(userId: String): Flow<List<CloudMatchRecord>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val colRef = db.collection("users").document(userId).collection("savedMatches")
        return colRef.orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CloudMatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                }
                throw error
            }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            val safeName = (user.displayName ?: "Streamer").trim().take(120).ifBlank { "Streamer" }
            val safeEmail = (user.email ?: "").trim().take(180)
            val safePhoto = user.photoUrl?.toString()?.take(600)?.takeIf { it.isNotBlank() }

            if (!existing.exists()) {
                val defaultYtTitle = "$safeName Channel".take(120)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "youtubeChannelTitle" to defaultYtTitle,
                    "youtubeStreamKey" to "",
                    "facebookPageName" to "",
                    "facebookConnected" to false,
                    "facebookStreamKey" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) payload["photoUrl"] = safePhoto
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) updates["photoUrl"] = safePhoto
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateChannelLinks(
        youtubeChannelTitle: String,
        youtubeStreamKey: String,
        facebookPageName: String,
        facebookConnected: Boolean,
        facebookStreamKey: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val cleanYtTitle = youtubeChannelTitle.trim().take(120)
            val cleanYtKey = youtubeStreamKey.trim().take(200)
            val cleanFbName = facebookPageName.trim().take(120)
            val cleanFbKey = facebookStreamKey.trim().take(200)

            if (!existing.exists()) {
                val user = auth.currentUser
                val safeName = (user?.displayName ?: "Streamer").trim().take(120).ifBlank { "Streamer" }
                val safeEmail = (user?.email ?: "").trim().take(180)
                val safePhoto = user?.photoUrl?.toString()?.take(600)?.takeIf { it.isNotBlank() }
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "youtubeChannelTitle" to cleanYtTitle,
                    "youtubeStreamKey" to cleanYtKey,
                    "facebookPageName" to cleanFbName,
                    "facebookConnected" to facebookConnected,
                    "facebookStreamKey" to cleanFbKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) payload["photoUrl"] = safePhoto
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "youtubeChannelTitle" to cleanYtTitle,
                        "youtubeStreamKey" to cleanYtKey,
                        "facebookPageName" to cleanFbName,
                        "facebookConnected" to facebookConnected,
                        "facebookStreamKey" to cleanFbKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSchedule(
        title: String,
        teamA: String,
        teamB: String,
        scheduledAtMillis: Long,
        dateLabel: String,
        timeLabel: String,
        platform: StreamPlatform,
        privacy: StreamPrivacy,
        channelName: String,
        overlayEnabled: Boolean
    ): Result<String> {
        var docPath = "users/unauthenticated/streamSchedules"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Event title cannot be empty" }
            require(scheduledAtMillis > 0L) { "Scheduled date & time must be valid" }

            val docRef = db.collection("users").document(uid).collection("streamSchedules").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "teamA" to teamA.trim().take(60),
                "teamB" to teamB.trim().take(60),
                "scheduledAtMillis" to scheduledAtMillis,
                "scheduledDateLabel" to dateLabel.trim().take(40).ifBlank { "Today" },
                "scheduledTimeLabel" to timeLabel.trim().take(20).ifBlank { "Now" },
                "platform" to platform.name,
                "privacy" to privacy.name,
                "channelName" to channelName.trim().take(120),
                "status" to StreamStatus.SCHEDULED.name,
                "overlayEnabled" to overlayEnabled,
                "startedAtMillis" to 0L,
                "endedAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun startBroadcast(scheduleId: String): Result<Long> {
        var docPath = "users/unauthenticated/streamSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "Schedule ID missing" }
            val docRef = db.collection("users").document(uid).collection("streamSchedules").document(scheduleId)
            docPath = docRef.path
            val startedAt = System.currentTimeMillis().coerceAtLeast(1L)
            docRef.update(
                mapOf(
                    "status" to StreamStatus.LIVE.name,
                    "startedAtMillis" to startedAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(startedAt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endBroadcast(scheduleId: String, endedAtMillis: Long = System.currentTimeMillis()): Result<Unit> {
        var docPath = "users/unauthenticated/streamSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "Schedule ID missing" }
            val docRef = db.collection("users").document(uid).collection("streamSchedules").document(scheduleId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to StreamStatus.ENDED.name,
                    "endedAtMillis" to endedAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(scheduleId: String): Result<Unit> {
        var docPath = "users/unauthenticated/streamSchedules/$scheduleId"
        return try {
            val uid = requireUserId()
            require(scheduleId.isNotBlank()) { "Schedule ID missing" }
            val docRef = db.collection("users").document(uid).collection("streamSchedules").document(scheduleId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncSavedMatch(summary: SavedMatchSummary): Result<Unit> {
        var docPath = "users/unauthenticated/savedMatches/${summary.id}"
        return try {
            val uid = requireUserId()
            val safeId = summary.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "match_sync" }
            val docRef = db.collection("users").document(uid).collection("savedMatches").document(safeId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val title = summary.title.trim().take(140).ifBlank { "Cricket Match" }
            val venue = summary.venue.trim().take(160)
            val dateLabel = summary.dateLabel.trim().take(40).ifBlank { "Today" }
            val bat = summary.batTeam.trim().take(80).ifBlank { "Team A" }
            val bowl = summary.bowlTeam.trim().take(80).ifBlank { "Team B" }
            val score = summary.score.trim().take(30).ifBlank { "0/0" }
            val overs = summary.overs.trim().take(20).ifBlank { "0.0" }
            val resultText = summary.fullState.resultSummary.trim().take(160)

            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title,
                        "venue" to venue,
                        "dateLabel" to dateLabel,
                        "batTeam" to bat,
                        "bowlTeam" to bowl,
                        "score" to score,
                        "overs" to overs,
                        "maxOvers" to summary.maxOvers.coerceIn(1, 200).toLong(),
                        "innings" to summary.innings.coerceIn(1, 2).toLong(),
                        "target" to summary.target.coerceAtLeast(0).toLong(),
                        "resultSummary" to resultText,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title,
                        "venue" to venue,
                        "dateLabel" to dateLabel,
                        "batTeam" to bat,
                        "bowlTeam" to bowl,
                        "score" to score,
                        "overs" to overs,
                        "maxOvers" to summary.maxOvers.coerceIn(1, 200).toLong(),
                        "innings" to summary.innings.coerceIn(1, 2).toLong(),
                        "target" to summary.target.coerceAtLeast(0).toLong(),
                        "resultSummary" to resultText,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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
