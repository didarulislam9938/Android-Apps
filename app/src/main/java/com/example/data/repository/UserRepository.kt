package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AccountPrivacy
import com.example.data.model.FollowRecord
import com.example.data.model.GenderOption
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid != null) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observePrivateInfo(userId: String): Flow<UserPrivateInfo?> {
        val path = "users/$userId/private/info"
        return db.collection("users").document(userId)
            .collection("private").document("info")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    UserPrivateInfo::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observePublicProfiles(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection("users")
            .whereEqualTo("accountPrivacy", AccountPrivacy.PUBLIC.value)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.followersCount }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid != null) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeFollowingIds(userId: String): Flow<Set<String>> {
        val path = "follows"
        return db.collection("follows")
            .whereEqualTo("followerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FollowRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).mapNotNull { record ->
                    record.followingId.takeIf { it.isNotBlank() }
                }.toSet()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeFollowerIds(userId: String): Flow<Set<String>> {
        val path = "follows"
        return db.collection("follows")
            .whereEqualTo("followingId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FollowRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).mapNotNull { record ->
                    record.followerId.takeIf { it.isNotBlank() }
                }.toSet()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun isUsernameAvailable(rawUsername: String, currentUserId: String): Result<Boolean> {
        val normalized = rawUsername.trim().lowercase()
        val path = "usernames/$normalized"
        return try {
            requireUserId()
            if (!USERNAME_REGEX.matches(normalized)) {
                return Result.success(false)
            }
            val doc = db.collection("usernames").document(normalized).get().await()
            if (!doc.exists()) {
                Result.success(true)
            } else {
                val ownerUid = doc.getString("userId")
                Result.success(ownerUid == currentUserId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfileAndPrivateInfo(
        existingProfile: UserProfile?,
        existingPrivateInfo: UserPrivateInfo?,
        fullName: String,
        rawUsername: String,
        bio: String,
        country: String,
        photoUrl: String?,
        coverUrl: String?,
        language: AppLanguage,
        privacy: AccountPrivacy,
        email: String?,
        emailVerified: Boolean,
        gender: GenderOption?,
        dateOfBirth: String?,
    ): Result<Unit> {
        val cleanName = fullName.trim()
        val cleanUsername = rawUsername.trim().lowercase()
        val cleanBio = bio.trim()
        val cleanCountry = country.trim()
        val cleanPhoto = photoUrl?.trim()?.takeIf { it.isNotEmpty() && it.length <= 500 }
        val cleanCover = coverUrl?.trim()?.takeIf { it.isNotEmpty() && it.length <= 500 }
        val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() && it.length <= 120 }
        val cleanDob = dateOfBirth?.trim()?.takeIf { it.isNotEmpty() && it.length <= 20 }

        var logPath = "users"
        return try {
            val uid = requireUserId()
            require(cleanName.length in 2..60) { "Full name must be 2 to 60 characters" }
            require(USERNAME_REGEX.matches(cleanUsername)) {
                "Username must be 3-30 lowercase letters, numbers, _ or ."
            }
            require(cleanBio.length <= 300) { "Bio must be 300 characters or fewer" }
            require(cleanCountry.length <= 60) { "Country must be 60 characters or fewer" }

            // Check username reservation if new or changed
            val previousUsername = existingProfile?.username?.takeIf { it.isNotBlank() }
            if (previousUsername != cleanUsername) {
                logPath = "usernames/$cleanUsername"
                val existingReservation = db.collection("usernames").document(cleanUsername).get().await()
                if (existingReservation.exists() && existingReservation.getString("userId") != uid) {
                    return Result.failure(IllegalStateException("USERNAME_TAKEN"))
                }
            }

            val batch = db.batch()
            val userDocRef = db.collection("users").document(uid)
            logPath = userDocRef.path

            if (existingProfile == null) {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio.takeIf { it.isNotEmpty() },
                    "photoUrl" to cleanPhoto,
                    "coverUrl" to cleanCover,
                    "country" to cleanCountry.takeIf { it.isNotEmpty() },
                    "language" to language.code,
                    "accountPrivacy" to privacy.value,
                    "verificationStatus" to VerificationStatus.NONE.value,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "postsCount" to 0L,
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                batch.set(userDocRef, createPayload)
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "fullName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "country" to cleanCountry,
                    "language" to language.code,
                    "accountPrivacy" to privacy.value,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (cleanPhoto != null) updatePayload["photoUrl"] = cleanPhoto
                if (cleanCover != null) updatePayload["coverUrl"] = cleanCover
                batch.update(userDocRef, updatePayload.filterValues { it != null } as Map<String, Any>)
            }

            // Username reservation update
            if (previousUsername != cleanUsername) {
                if (previousUsername != null) {
                    batch.delete(db.collection("usernames").document(previousUsername))
                }
                val usernamePayload = mapOf(
                    "userId" to uid,
                    "username" to cleanUsername,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                batch.set(db.collection("usernames").document(cleanUsername), usernamePayload)
            }

            // Owner-only private PII subcollection (/users/{uid}/private/info)
            val privateRef = userDocRef.collection("private").document("info")
            if (existingPrivateInfo == null) {
                val privatePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "email" to cleanEmail,
                    "gender" to gender?.value,
                    "dateOfBirth" to cleanDob,
                    "emailVerified" to emailVerified,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                batch.set(privateRef, privatePayload)
            } else {
                val privateUpdate = mutableMapOf<String, Any?>(
                    "email" to cleanEmail,
                    "gender" to gender?.value,
                    "dateOfBirth" to cleanDob,
                    "emailVerified" to emailVerified,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                batch.update(privateRef, privateUpdate)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(userId: String, language: AppLanguage): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update" }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "language" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountPrivacy(userId: String, privacy: AccountPrivacy): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update" }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "accountPrivacy" to privacy.value,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        currentProfile: UserProfile,
        targetUser: UserProfile,
        isCurrentlyFollowing: Boolean,
    ): Result<Unit> {
        val followId = "${currentProfile.userId}_${targetUser.userId}"
        val path = "follows/$followId"
        return try {
            val uid = requireUserId()
            check(uid == currentProfile.userId) { "Signed-in user mismatch" }
            require(targetUser.userId.isNotBlank() && targetUser.userId != uid) {
                "Invalid follow target"
            }

            val batch = db.batch()
            val followRef = db.collection("follows").document(followId)
            val currentUserRef = db.collection("users").document(uid)
            val targetUserRef = db.collection("users").document(targetUser.userId)

            if (isCurrentlyFollowing) {
                batch.delete(followRef)
                val nextFollowing = (currentProfile.followingCount - 1L).coerceAtLeast(0L)
                val nextFollowers = (targetUser.followersCount - 1L).coerceAtLeast(0L)
                batch.update(
                    currentUserRef,
                    mapOf(
                        "followingCount" to nextFollowing,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    targetUserRef,
                    mapOf(
                        "followersCount" to nextFollowers,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    followRef,
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetUser.userId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    currentUserRef,
                    mapOf(
                        "followingCount" to (currentProfile.followingCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    targetUserRef,
                    mapOf(
                        "followersCount" to (targetUser.followersCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndData(username: String?): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            path = userRef.path

            val batch = db.batch()
            batch.delete(userRef.collection("private").document("info"))
            if (!username.isNullOrBlank()) {
                batch.delete(db.collection("usernames").document(username))
            }
            batch.delete(userRef)
            batch.commit().await()

            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,30}$")
    }
}
