package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.components.SocialConnectLogo
import com.example.ui.viewmodel.UsernameAvailability

@Composable
fun OnboardingScreen(
    strings: AppStrings,
    defaultName: String?,
    defaultEmail: String?,
    currentLanguage: AppLanguage,
    usernameAvailability: UsernameAvailability,
    isSaving: Boolean,
    errorMessage: String?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onCheckUsername: (String) -> Unit,
    onCompleteOnboarding: (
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
    val suggestedUsername = remember(defaultEmail, defaultName) {
        val base = (defaultEmail?.substringBefore("@") ?: defaultName ?: "user")
            .lowercase()
            .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
            .take(20)
        if (base.length >= 3) base else "user_${(100..999).random()}"
    }

    var fullName by remember { mutableStateOf(defaultName.orEmpty()) }
    var username by remember { mutableStateOf(suggestedUsername) }
    var bio by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Bangladesh") }
    var gender by remember { mutableStateOf<GenderOption?>(null) }
    var dateOfBirth by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf(AccountPrivacy.PUBLIC) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(username) {
        if (username.length >= 3) {
            onCheckUsername(username)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SocialConnectLogo(appName = strings.appName, iconSize = 32.dp)

            Text(
                text = strings.onboardingTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = strings.onboardingSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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
                language = currentLanguage,
                onLanguageChange = onLanguageSelected,
                privacy = privacy,
                onPrivacyChange = { privacy = it },
            )

            Button(
                onClick = {
                    val trimmedName = fullName.trim()
                    val trimmedUsername = username.trim().lowercase()
                    if (trimmedName.length !in 2..60) {
                        validationError = strings.errorFullNameRequired
                        return@Button
                    }
                    if (!Regex("^[a-z0-9_.]{3,30}$").matches(trimmedUsername)) {
                        validationError = strings.usernameInvalid
                        return@Button
                    }
                    if (usernameAvailability == UsernameAvailability.TAKEN) {
                        validationError = strings.usernameTaken
                        return@Button
                    }
                    onCompleteOnboarding(
                        trimmedName,
                        trimmedUsername,
                        bio.trim(),
                        country.trim(),
                        currentLanguage,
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
                    .testTag("complete_onboarding_button"),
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
                        text = strings.completeSetupButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
