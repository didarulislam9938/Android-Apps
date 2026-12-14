package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountPrivacy(val value: String) {
    PUBLIC("public"),
    PRIVATE("private");

    companion object {
        fun fromValue(raw: String?): AccountPrivacy =
            entries.firstOrNull { it.value == raw } ?: PUBLIC
    }
}

enum class VerificationStatus(val value: String) {
    NONE("none"),
    PENDING("pending"),
    VERIFIED("verified"),
    REJECTED("rejected");

    companion object {
        fun fromValue(raw: String?): VerificationStatus =
            entries.firstOrNull { it.value == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String? = null,
    val photoUrl: String? = null,
    val coverUrl: String? = null,
    val country: String? = null,
    val language: String = "en",
    val accountPrivacy: String = AccountPrivacy.PUBLIC.value,
    val verificationStatus: String = VerificationStatus.NONE.value,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val privacyEnum: AccountPrivacy
        get() = AccountPrivacy.fromValue(accountPrivacy)

    val verificationEnum: VerificationStatus
        get() = VerificationStatus.fromValue(verificationStatus)
}
