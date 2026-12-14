package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.AccountPrivacy
import com.example.data.model.GenderOption
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.ui.viewmodel.UsernameAvailability

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    strings: AppStrings,
    existingProfile: UserProfile,
    existingPrivateInfo: UserPrivateInfo?,
    usernameAvailability: UsernameAvailability,
    isSaving: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onCheckUsername: (String) -> Unit,
    onSave: (
        fullName: String,
        username: String,
        bio: String,
        country: String,
        language: AppLanguage,
        privacy: AccountPrivacy,
        gender: GenderOption?,
        dateOfBirth: String,
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    var fullName by remember(existingProfile) { mutableStateOf(existingProfile.fullName) }
    var username by remember(existingProfile) { mutableStateOf(existingProfile.username) }
    var bio by remember(existingProfile) { mutableStateOf(existingProfile.bio.orEmpty()) }
    var country by remember(existingProfile) { mutableStateOf(existingProfile.country.orEmpty()) }
    var language by remember(existingProfile) {
        mutableStateOf(AppLanguage.fromCode(existingProfile.language))
    }
    var privacy by remember(existingProfile) { mutableStateOf(existingProfile.privacyEnum) }
    var gender by remember(existingPrivateInfo) {
        mutableStateOf(GenderOption.fromValue(existingPrivateInfo?.gender))
    }
    var dateOfBirth by remember(existingPrivateInfo) {
        mutableStateOf(existingPrivateInfo?.dateOfBirth.orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.editProfileTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("edit_profile_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val activeError = validationError ?: errorMessage
                if (activeError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (activeError == "USERNAME_TAKEN") strings.usernameTaken else activeError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                ProfileFormFields(
                    strings = strings,
                    fullName = fullName,
                    onFullNameChange = { fullName = it; validationError = null },
                    username = username,
                    onUsernameChange = { username = it; validationError = null },
                    usernameAvailability = usernameAvailability,
                    onCheckUsername = { onCheckUsername(username) },
                    bio = bio,
                    onBioChange = { bio = it },
                    country = country,
                    onCountryChange = { country = it },
                    gender = gender,
                    onGenderChange = { gender = it },
                    dateOfBirth = dateOfBirth,
                    onDateOfBirthChange = { dateOfBirth = it },
                    language = language,
                    onLanguageChange = { language = it },
                    privacy = privacy,
                    onPrivacyChange = { privacy = it },
                )

                Button(
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanUsername = username.trim().lowercase()
                        if (cleanName.length !in 2..60) {
                            validationError = strings.errorFullNameRequired
                            return@Button
                        }
                        if (!Regex("^[a-z0-9_.]{3,30}$").matches(cleanUsername)) {
                            validationError = strings.usernameInvalid
                            return@Button
                        }
                        if (usernameAvailability == UsernameAvailability.TAKEN) {
                            validationError = strings.usernameTaken
                            return@Button
                        }
                        onSave(
                            cleanName,
                            cleanUsername,
                            bio.trim(),
                            country.trim(),
                            language,
                            privacy,
                            gender,
                            dateOfBirth.trim(),
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_profile_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(strings.savingText)
                    } else {
                        Text(
                            text = strings.saveChangesButton,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
