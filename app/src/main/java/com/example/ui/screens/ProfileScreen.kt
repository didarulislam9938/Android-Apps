package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.data.model.GenderOption
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.VerificationStatus

private enum class FollowListMode { NONE, FOLLOWERS, FOLLOWING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    strings: AppStrings,
    profile: UserProfile,
    privateInfo: UserPrivateInfo?,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    allPublicProfiles: List<UserProfile>,
    followerIds: Set<String>,
    followingIds: Set<String>,
    onBack: (() -> Unit)? = null,
    onEditProfile: () -> Unit,
    onFollowToggle: () -> Unit,
    onSelectMember: (UserProfile) -> Unit,
) {
    var followListMode by remember { mutableStateOf(FollowListMode.NONE) }

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (onBack != null) {
                TopAppBar(
                    title = { Text("@${profile.username}") },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("profile_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = strings.back,
                            )
                        }
                    },
                )
            }

            ProfileHeaderBanner(
                profile = profile,
                strings = strings,
                isOwnProfile = isOwnProfile,
                isFollowing = isFollowing,
                onEditProfile = onEditProfile,
                onFollowToggle = onFollowToggle,
                onFollowersClick = {
                    if (isOwnProfile) followListMode = FollowListMode.FOLLOWERS
                },
                onFollowingClick = {
                    if (isOwnProfile) followListMode = FollowListMode.FOLLOWING
                },
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.accountDetailsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    ProfileInfoRow(
                        icon = Icons.Outlined.VerifiedUser,
                        label = strings.verifiedBadgeLabel,
                        value = if (profile.verificationEnum == VerificationStatus.VERIFIED) {
                            strings.verifiedBadgeLabel
                        } else {
                            strings.unverifiedBadgeLabel
                        },
                    )

                    ProfileInfoRow(
                        icon = Icons.Outlined.Language,
                        label = strings.languageLabel,
                        value = AppLanguage.fromCode(profile.language).nativeLabel,
                    )

                    if (isOwnProfile && privateInfo != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (!privateInfo.email.isNullOrBlank()) {
                            ProfileInfoRow(
                                icon = Icons.Outlined.Email,
                                label = strings.emailLabel,
                                value = "${privateInfo.email} (${if (privateInfo.emailVerified) strings.emailVerified else strings.emailUnverified})",
                            )
                        }
                        if (!privateInfo.gender.isNullOrBlank()) {
                            val genderText = when (GenderOption.fromValue(privateInfo.gender)) {
                                GenderOption.MALE -> strings.genderMale
                                GenderOption.FEMALE -> strings.genderFemale
                                GenderOption.OTHER -> strings.genderOther
                                GenderOption.PREFER_NOT_TO_SAY -> strings.genderPreferNotToSay
                                null -> privateInfo.gender
                            }
                            ProfileInfoRow(
                                icon = Icons.Outlined.PersonOutline,
                                label = strings.genderLabel,
                                value = genderText,
                            )
                        }
                        if (!privateInfo.dateOfBirth.isNullOrBlank()) {
                            ProfileInfoRow(
                                icon = Icons.Outlined.Cake,
                                label = strings.dobLabel,
                                value = privateInfo.dateOfBirth,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (followListMode != FollowListMode.NONE) {
        val targetIds = if (followListMode == FollowListMode.FOLLOWERS) followerIds else followingIds
        val matchingUsers = remember(allPublicProfiles, targetIds) {
            allPublicProfiles.filter { targetIds.contains(it.userId) }
        }
        AlertDialog(
            onDismissRequest = { followListMode = FollowListMode.NONE },
            title = {
                Text(
                    if (followListMode == FollowListMode.FOLLOWERS) strings.followersListTitle
                    else strings.followingListTitle
                )
            },
            text = {
                if (matchingUsers.isEmpty()) {
                    Text(
                        text = if (followListMode == FollowListMode.FOLLOWERS) strings.emptyFollowers
                        else strings.emptyFollowing,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(240.dp),
                    ) {
                        items(matchingUsers, key = { it.userId }) { user ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                onClick = {
                                    followListMode = FollowListMode.NONE
                                    onSelectMember(user)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column {
                                        Text(
                                            text = user.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "@${user.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { followListMode = FollowListMode.NONE }) {
                    Text(strings.back)
                }
            },
        )
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
