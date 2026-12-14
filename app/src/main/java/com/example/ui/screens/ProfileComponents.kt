package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.AccountPrivacy
import com.example.data.model.GenderOption
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.UsernameAvailability

@Composable
fun MemberRowCard(
    profile: UserProfile,
    isCurrentUser: Boolean,
    isFollowing: Boolean,
    strings: AppStrings,
    onCardClick: () -> Unit,
    onFollowToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("member_card_${profile.userId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            UserAvatar(
                fullName = profile.fullName,
                photoUrl = profile.photoUrl,
                size = 52.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (profile.verificationEnum == VerificationStatus.VERIFIED) {
                        VerifiedBadgeIcon(contentDescription = strings.verifiedBadgeLabel, size = 16.dp)
                    }
                }

                Text(
                    text = "@${profile.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val bioText = profile.bio?.takeIf { it.isNotBlank() }
                    ?: profile.country?.takeIf { it.isNotBlank() }
                if (bioText != null) {
                    Text(
                        text = bioText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isCurrentUser) {
                if (isFollowing) {
                    OutlinedButton(
                        onClick = onFollowToggle,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("unfollow_btn_${profile.userId}"),
                    ) {
                        Text(strings.following, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onFollowToggle,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("follow_btn_${profile.userId}"),
                    ) {
                        Text(strings.follow, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileHeaderBanner(
    profile: UserProfile,
    strings: AppStrings,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    onEditProfile: () -> Unit,
    onFollowToggle: () -> Unit,
    onFollowersClick: () -> Unit,
    onFollowingClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!profile.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = profile.coverUrl,
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_cover_banner_1797217884012),
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                )
            }

            UserAvatar(
                fullName = profile.fullName,
                photoUrl = profile.photoUrl,
                size = 96.dp,
                borderWidth = 4.dp,
                borderColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp)
                    .offset(y = 44.dp),
            )
        }

        Spacer(modifier = Modifier.height(52.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = profile.fullName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (profile.verificationEnum == VerificationStatus.VERIFIED) {
                            VerifiedBadgeIcon(contentDescription = strings.verifiedBadgeLabel, size = 22.dp)
                        }
                    }
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (isOwnProfile) {
                    Button(
                        onClick = onEditProfile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("edit_profile_button"),
                    ) {
                        Text(strings.editProfile)
                    }
                } else {
                    if (isFollowing) {
                        OutlinedButton(
                            onClick = onFollowToggle,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("detail_unfollow_button"),
                        ) {
                            Text(strings.following)
                        }
                    } else {
                        Button(
                            onClick = onFollowToggle,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("detail_follow_button"),
                        ) {
                            Text(strings.follow)
                        }
                    }
                }
            }

            // Bio & Metadata
            Text(
                text = profile.bio?.takeIf { it.isNotBlank() } ?: strings.noBioYet,
                style = MaterialTheme.typography.bodyMedium,
                color = if (profile.bio.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!profile.country.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = strings.countryLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = profile.country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (profile.privacyEnum == AccountPrivacy.PRIVATE) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = strings.privacyLabel,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (profile.privacyEnum == AccountPrivacy.PRIVATE) strings.privateAccountBadge else strings.publicAccountBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Stats Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatChip(
                    count = profile.followersCount,
                    label = strings.followers,
                    onClick = onFollowersClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("followers_stat_chip"),
                )
                StatChip(
                    count = profile.followingCount,
                    label = strings.following,
                    onClick = onFollowingClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("following_stat_chip"),
                )
                StatChip(
                    count = profile.postsCount,
                    label = strings.posts,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatChip(
    count: Long,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ProfileFormFields(
    strings: AppStrings,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    usernameAvailability: UsernameAvailability,
    onCheckUsername: () -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    country: String,
    onCountryChange: (String) -> Unit,
    gender: GenderOption?,
    onGenderChange: (GenderOption?) -> Unit,
    dateOfBirth: String,
    onDateOfBirthChange: (String) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    privacy: AccountPrivacy,
    onPrivacyChange: (AccountPrivacy) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedTextField(
            value = fullName,
            onValueChange = { if (it.length <= 60) onFullNameChange(it) },
            label = { Text(strings.fullNameLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_fullname_input"),
        )

        OutlinedTextField(
            value = username,
            onValueChange = { raw ->
                val sanitized = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }
                if (sanitized.length <= 30) onUsernameChange(sanitized)
            },
            label = { Text(strings.usernameLabel) },
            placeholder = { Text(strings.usernameHint) },
            prefix = { Text("@") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            trailingIcon = {
                when (usernameAvailability) {
                    UsernameAvailability.CHECKING -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    UsernameAvailability.AVAILABLE -> Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = strings.usernameAvailable,
                        tint = SuccessGreen,
                    )
                    UsernameAvailability.TAKEN, UsernameAvailability.INVALID -> Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = strings.usernameTaken,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    UsernameAvailability.IDLE -> TextButton(onClick = onCheckUsername) {
                        Text(strings.checkAvailability)
                    }
                }
            },
            supportingText = {
                val msg = when (usernameAvailability) {
                    UsernameAvailability.AVAILABLE -> strings.usernameAvailable
                    UsernameAvailability.TAKEN -> strings.usernameTaken
                    UsernameAvailability.INVALID -> strings.usernameInvalid
                    else -> null
                }
                if (msg != null) {
                    Text(
                        text = msg,
                        color = when (usernameAvailability) {
                            UsernameAvailability.AVAILABLE -> SuccessGreen
                            else -> MaterialTheme.colorScheme.error
                        },
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_username_input"),
        )

        OutlinedTextField(
            value = bio,
            onValueChange = { if (it.length <= 300) onBioChange(it) },
            label = { Text(strings.bioLabel) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_bio_input"),
        )

        OutlinedTextField(
            value = country,
            onValueChange = { if (it.length <= 60) onCountryChange(it) },
            label = { Text(strings.countryLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_country_input"),
        )

        // Optional Gender chips
        Text(
            text = strings.genderLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val options = listOf(
                GenderOption.MALE to strings.genderMale,
                GenderOption.FEMALE to strings.genderFemale,
                GenderOption.OTHER to strings.genderOther,
            )
            options.forEach { (opt, label) ->
                FilterChip(
                    selected = gender == opt,
                    onClick = { onGenderChange(if (gender == opt) null else opt) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("gender_chip_${opt.value}"),
                )
            }
        }

        OutlinedTextField(
            value = dateOfBirth,
            onValueChange = { if (it.length <= 20) onDateOfBirthChange(it) },
            label = { Text(strings.dobLabel) },
            placeholder = { Text(strings.dobHint) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_dob_input"),
        )

        // Language Selection
        Text(
            text = strings.languageLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = language == lang,
                    onClick = { onLanguageChange(lang) },
                    label = { Text(lang.nativeLabel) },
                    modifier = Modifier.testTag("form_lang_${lang.code}"),
                )
            }
        }

        // Account Privacy Radio Cards
        Text(
            text = strings.privacyLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        AccountPrivacy.entries.forEach { option ->
            val selected = privacy == option
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPrivacyChange(option) }
                    .testTag("privacy_option_${option.value}"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = { onPrivacyChange(option) })
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (option == AccountPrivacy.PUBLIC) strings.privacyPublic else strings.privacyPrivate,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (option == AccountPrivacy.PUBLIC) strings.privacyPublicDesc else strings.privacyPrivateDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
