package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.data.model.AccountPrivacy
import com.example.data.model.GenderOption
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.repository.UserRepository
import com.example.ui.state.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class UsernameAvailability {
    IDLE,
    CHECKING,
    AVAILABLE,
    TAKEN,
    INVALID,
}

class SocialSessionViewModel(
    private val userRepository: UserRepository,
    val currentUserId: String,
    val authDisplayName: String?,
    val authEmail: String?,
    val authPhotoUrl: String?,
    val authEmailVerified: Boolean,
) : ViewModel() {

    val ownProfileState: StateFlow<UiState<UserProfile?>> =
        userRepository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing own profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val ownPrivateInfoState: StateFlow<UiState<UserPrivateInfo?>> =
        userRepository.observePrivateInfo(currentUserId)
            .map<UserPrivateInfo?, UiState<UserPrivateInfo?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing private info", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load private account info"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val publicProfilesState: StateFlow<UiState<List<UserProfile>>> =
        userRepository.observePublicProfiles()
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing public profiles", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load community directory"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val followingIdsState: StateFlow<Set<String>> =
        userRepository.observeFollowingIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing following list", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet(),
            )

    val followerIdsState: StateFlow<Set<String>> =
        userRepository.observeFollowerIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing followers list", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet(),
            )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _usernameAvailability = MutableStateFlow(UsernameAvailability.IDLE)
    val usernameAvailability: StateFlow<UsernameAvailability> = _usernameAvailability.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionSuccess = MutableStateFlow<String?>(null)
    val actionSuccess: StateFlow<String?> = _actionSuccess.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearMessages() {
        _actionError.value = null
        _actionSuccess.value = null
    }

    fun resetUsernameAvailability() {
        _usernameAvailability.value = UsernameAvailability.IDLE
    }

    fun checkUsernameAvailability(rawUsername: String, existingUsername: String? = null) {
        val normalized = rawUsername.trim().lowercase()
        if (!UserRepository.USERNAME_REGEX.matches(normalized)) {
            _usernameAvailability.value = UsernameAvailability.INVALID
            return
        }
        if (existingUsername == normalized) {
            _usernameAvailability.value = UsernameAvailability.AVAILABLE
            return
        }
        _usernameAvailability.value = UsernameAvailability.CHECKING
        viewModelScope.launch {
            userRepository.isUsernameAvailable(normalized, currentUserId)
                .onSuccess { available ->
                    _usernameAvailability.value =
                        if (available) UsernameAvailability.AVAILABLE else UsernameAvailability.TAKEN
                }
                .onFailure {
                    _usernameAvailability.value = UsernameAvailability.IDLE
                }
        }
    }

    fun saveProfile(
        existingProfile: UserProfile?,
        existingPrivateInfo: UserPrivateInfo?,
        fullName: String,
        username: String,
        bio: String,
        country: String,
        language: AppLanguage,
        privacy: AccountPrivacy,
        gender: GenderOption?,
        dateOfBirth: String?,
        successMessage: String,
        onComplete: () -> Unit = {},
    ) {
        if (_isSaving.value) return
        _isSaving.value = true
        _actionError.value = null

        viewModelScope.launch {
            val result = userRepository.saveProfileAndPrivateInfo(
                existingProfile = existingProfile,
                existingPrivateInfo = existingPrivateInfo,
                fullName = fullName,
                rawUsername = username,
                bio = bio,
                country = country,
                photoUrl = existingProfile?.photoUrl ?: authPhotoUrl,
                coverUrl = existingProfile?.coverUrl,
                language = language,
                privacy = privacy,
                email = authEmail,
                emailVerified = authEmailVerified,
                gender = gender,
                dateOfBirth = dateOfBirth,
            )
            _isSaving.value = false
            result.onSuccess {
                _actionSuccess.value = successMessage
                onComplete()
            }.onFailure { err ->
                _actionError.value = err.message ?: "Failed to save profile"
            }
        }
    }

    fun syncLanguageToProfile(language: AppLanguage) {
        val currentProfile = (ownProfileState.value as? UiState.Success)?.data ?: return
        if (currentProfile.language == language.code) return
        viewModelScope.launch {
            userRepository.updateLanguage(currentUserId, language)
        }
    }

    fun updatePrivacy(privacy: AccountPrivacy) {
        viewModelScope.launch {
            userRepository.updateAccountPrivacy(currentUserId, privacy)
                .onFailure { err -> _actionError.value = err.message }
        }
    }

    fun toggleFollow(targetUser: UserProfile) {
        val currentProfile = (ownProfileState.value as? UiState.Success)?.data ?: return
        val isFollowing = followingIdsState.value.contains(targetUser.userId)
        viewModelScope.launch {
            userRepository.toggleFollow(
                currentProfile = currentProfile,
                targetUser = targetUser,
                isCurrentlyFollowing = isFollowing,
            ).onFailure { err ->
                _actionError.value = err.message ?: "Failed to update follow status"
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        if (_isSaving.value) return
        val currentProfile = (ownProfileState.value as? UiState.Success)?.data
        _isSaving.value = true
        _actionError.value = null
        viewModelScope.launch {
            val result = userRepository.deleteAccountAndData(currentProfile?.username)
            _isSaving.value = false
            result.onSuccess {
                onDeleted()
            }.onFailure { err ->
                _actionError.value = err.localizedMessage
                    ?: "Re-authenticate with Google before deleting your account."
            }
        }
    }

    private companion object {
        const val TAG = "SocialSessionVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
