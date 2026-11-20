package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CheckInCategory
import com.example.data.model.CommunityCategory
import com.example.data.model.CommunityPost
import com.example.data.model.DailyCheckIn
import com.example.data.model.HouseholdProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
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

class ClearAirRepository(private val db: FirebaseFirestore) {

    // CRITICAL: Always initialize with the provisioned named database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeHouseholdProfile(): Flow<HouseholdProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            HouseholdProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveHouseholdProfile(
        profile: HouseholdProfile,
        alreadyExists: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanCity = profile.cityName.trim().take(80).ifBlank { "Salt Lake City" }
            val cleanNotes = profile.accessibilityNotes.trim().take(200)
            val cleanSensitivities = profile.sensitivityGroups.distinct().take(6)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existsNow = alreadyExists || docRef.get().await().exists()
            if (existsNow) {
                val updatePayload = mutableMapOf<String, Any>(
                    "cityName" to cleanCity,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "housingType" to profile.housingType,
                    "filtrationAccess" to profile.filtrationAccess,
                    "mobilityMode" to profile.mobilityMode,
                    "budgetTier" to profile.budgetTier,
                    "sensitivityGroups" to cleanSensitivities,
                    "accessibilityNotes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "cityName" to cleanCity,
                    "latitude" to profile.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to profile.longitude.coerceIn(-180.0, 180.0),
                    "housingType" to profile.housingType,
                    "filtrationAccess" to profile.filtrationAccess,
                    "mobilityMode" to profile.mobilityMode,
                    "budgetTier" to profile.budgetTier,
                    "sensitivityGroups" to cleanSensitivities,
                    "accessibilityNotes" to cleanNotes,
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

    fun observeCheckIns(): Flow<List<DailyCheckIn>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/checkIns"
        emitAll(
            db.collection("users").document(uid).collection("checkIns")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyCheckIn::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCheckIn(
        dateLabel: String,
        cityName: String,
        aqiAtCheckIn: Int,
        aqiAvailable: Boolean,
        title: String,
        category: CheckInCategory,
        exposureBenefit: String,
        emissionsBenefit: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checkIns"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotBlank()) { "Action title cannot be blank." }

            val docRef = db.collection("users").document(uid).collection("checkIns").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "dateLabel" to dateLabel.trim().take(30).ifBlank { "Today" },
                "cityName" to cityName.trim().take(80).ifBlank { "Local Area" },
                "aqiAtCheckIn" to aqiAtCheckIn.coerceIn(-1, 1000),
                "aqiAvailable" to aqiAvailable,
                "title" to cleanTitle,
                "category" to category.name,
                "exposureBenefit" to exposureBenefit.trim().take(120).ifBlank { "Estimated exposure reduction" },
                "emissionsBenefit" to emissionsBenefit.trim().take(120).ifBlank { "Qualitative emissions note" },
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCheckInCompleted(checkInId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checkIns/$checkInId"
        return try {
            val uid = requireUserId()
            require(checkInId.isNotBlank()) { "Check-in ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("checkIns").document(checkInId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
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

    suspend fun deleteCheckIn(checkInId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checkIns/$checkInId"
        return try {
            val uid = requireUserId()
            require(checkInId.isNotBlank()) { "Check-in ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("checkIns").document(checkInId)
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

    fun observeCommunityPosts(): Flow<List<CommunityPost>> = flow {
        val uid = requireUserId()
        val path = "communityPosts"
        emitAll(
            // Query explicitly matches firestore.rules: resource.data.visibility == 'COMMUNITY_PUBLIC'
            db.collection("communityPosts")
                .whereEqualTo("visibility", "COMMUNITY_PUBLIC")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCommunityPost(
        cityName: String,
        category: CommunityCategory,
        title: String,
        body: String
    ): Result<Unit> {
        var docPath = "communityPosts"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanBody = body.trim().take(500)
            val cleanCity = cityName.trim().take(80).ifBlank { "Local Area" }
            require(cleanTitle.length >= 3) { "Headline must be at least 3 characters." }
            require(cleanBody.length >= 5) { "Details must be at least 5 characters." }

            // Non-PII author label: first name only or generic "Local Neighbor"
            val firstName = auth.currentUser?.displayName
                ?.trim()
                ?.substringBefore(" ")
                ?.take(30)
                .orEmpty()
            val authorLabel = if (firstName.isNotBlank()) firstName else "Local Neighbor"

            val docRef = db.collection("communityPosts").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "authorLabel" to authorLabel,
                "cityName" to cleanCity,
                "category" to category.name,
                "title" to cleanTitle,
                "body" to cleanBody,
                "helpfulCount" to 0L,
                "visibility" to "COMMUNITY_PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upvoteCommunityPost(postId: String): Result<Unit> {
        var docPath = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID cannot be blank." }
            val docRef = db.collection("communityPosts").document(postId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "helpfulCount" to FieldValue.increment(1),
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

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        var docPath = "communityPosts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID cannot be blank." }
            val docRef = db.collection("communityPosts").document(postId)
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
}
