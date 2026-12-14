package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.preferences.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.repository.signOut
import com.example.ui.state.UiState
import com.example.ui.viewmodel.SocialSessionViewModel

private enum class MainTab(
    val routeTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    DISCOVER("discover", Icons.Filled.People, Icons.Outlined.People),
    PROFILE("profile", Icons.Filled.Person, Icons.Outlined.Person),
    SETTINGS("settings", Icons.Filled.Settings, Icons.Outlined.Settings),
}

@Composable
fun MainAppScaffold(
    strings: AppStrings,
    currentLanguage: AppLanguage,
    themeMode: ThemeMode,
    sessionViewModel: SocialSessionViewModel,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val ownProfileState by sessionViewModel.ownProfileState.collectAsStateWithLifecycle()
    val ownPrivateInfoState by sessionViewModel.ownPrivateInfoState.collectAsStateWithLifecycle()
    val publicProfilesState by sessionViewModel.publicProfilesState.collectAsStateWithLifecycle()
    val followingIds by sessionViewModel.followingIdsState.collectAsStateWithLifecycle()
    val followerIds by sessionViewModel.followerIdsState.collectAsStateWithLifecycle()
    val searchQuery by sessionViewModel.searchQuery.collectAsStateWithLifecycle()
    val usernameAvailability by sessionViewModel.usernameAvailability.collectAsStateWithLifecycle()
    val isSaving by sessionViewModel.isSaving.collectAsStateWithLifecycle()
    val actionError by sessionViewModel.actionError.collectAsStateWithLifecycle()
    val actionSuccess by sessionViewModel.actionSuccess.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var isEditingProfile by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(actionError, actionSuccess) {
        val msg = actionError ?: actionSuccess
        if (msg != null) {
            snackbarHostState.showSnackbar(
                if (msg == "USERNAME_TAKEN") strings.usernameTaken else msg
            )
            sessionViewModel.clearMessages()
        }
    }

    when (val profileState = ownProfileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = profileState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(
                        onClick = { signOut(credentialManager, scope) },
                        modifier = Modifier.testTag("error_sign_out_button"),
                    ) {
                        Text(strings.signOut)
                    }
                }
            }
        }
        is UiState.Success -> {
            val ownProfile = profileState.data
            val privateInfo = (ownPrivateInfoState as? UiState.Success)?.data

            if (ownProfile == null || !ownProfile.onboardingCompleted) {
                OnboardingScreen(
                    strings = strings,
                    defaultName = sessionViewModel.authDisplayName,
                    defaultEmail = sessionViewModel.authEmail,
                    currentLanguage = currentLanguage,
                    usernameAvailability = usernameAvailability,
                    isSaving = isSaving,
                    errorMessage = actionError,
                    onLanguageSelected = onLanguageSelected,
                    onCheckUsername = { sessionViewModel.checkUsernameAvailability(it, ownProfile?.username) },
                    onCompleteOnboarding = { fullName, username, bio, country, language, privacy, gender, dob ->
                        onLanguageSelected(language)
                        sessionViewModel.saveProfile(
                            existingProfile = ownProfile,
                            existingPrivateInfo = privateInfo,
                            fullName = fullName,
                            username = username,
                            bio = bio,
                            country = country,
                            language = language,
                            privacy = privacy,
                            gender = gender,
                            dateOfBirth = dob,
                            successMessage = strings.profileSavedToast,
                        )
                    },
                )
            } else if (isEditingProfile) {
                EditProfileScreen(
                    strings = strings,
                    existingProfile = ownProfile,
                    existingPrivateInfo = privateInfo,
                    usernameAvailability = usernameAvailability,
                    isSaving = isSaving,
                    errorMessage = actionError,
                    onBack = {
                        sessionViewModel.resetUsernameAvailability()
                        isEditingProfile = false
                    },
                    onCheckUsername = { sessionViewModel.checkUsernameAvailability(it, ownProfile.username) },
                    onSave = { fullName, username, bio, country, language, privacy, gender, dob ->
                        onLanguageSelected(language)
                        sessionViewModel.saveProfile(
                            existingProfile = ownProfile,
                            existingPrivateInfo = privateInfo,
                            fullName = fullName,
                            username = username,
                            bio = bio,
                            country = country,
                            language = language,
                            privacy = privacy,
                            gender = gender,
                            dateOfBirth = dob,
                            successMessage = strings.profileSavedToast,
                            onComplete = {
                                sessionViewModel.resetUsernameAvailability()
                                isEditingProfile = false
                            },
                        )
                    },
                )
            } else if (selectedMember != null) {
                val memberLatest = (publicProfilesState as? UiState.Success)?.data
                    ?.firstOrNull { it.userId == selectedMember?.userId }
                    ?: selectedMember!!
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        ProfileScreen(
                            strings = strings,
                            profile = memberLatest,
                            privateInfo = null,
                            isOwnProfile = memberLatest.userId == ownProfile.userId,
                            isFollowing = followingIds.contains(memberLatest.userId),
                            allPublicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty(),
                            followerIds = emptySet(),
                            followingIds = emptySet(),
                            onBack = { selectedMember = null },
                            onEditProfile = {
                                selectedMember = null
                                isEditingProfile = true
                            },
                            onFollowToggle = { sessionViewModel.toggleFollow(memberLatest) },
                            onSelectMember = { selectedMember = it },
                        )
                    }
                }
            } else {
                val tabLabel: (MainTab) -> String = { tab ->
                    when (tab) {
                        MainTab.HOME -> strings.navHome
                        MainTab.DISCOVER -> strings.navDiscover
                        MainTab.PROFILE -> strings.navProfile
                        MainTab.SETTINGS -> strings.navSettings
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = if (useNavRail) WindowInsets.safeDrawing else WindowInsets.navigationBars,
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel(tab),
                                                )
                                            },
                                            label = { Text(tabLabel(tab)) },
                                            modifier = Modifier.testTag("nav_tab_${tab.routeTag}"),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useNavRail) {
                                NavigationRail(
                                    modifier = Modifier.fillMaxHeight(),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { activeTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel(tab),
                                                )
                                            },
                                            label = { Text(tabLabel(tab)) },
                                            modifier = Modifier.testTag("rail_tab_${tab.routeTag}"),
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (activeTab) {
                                    MainTab.HOME -> HomeScreen(
                                        strings = strings,
                                        currentLanguage = currentLanguage,
                                        currentProfile = ownProfile,
                                        publicProfilesState = publicProfilesState,
                                        followingIds = followingIds,
                                        onLanguageSelected = { lang ->
                                            onLanguageSelected(lang)
                                            sessionViewModel.syncLanguageToProfile(lang)
                                        },
                                        onOpenOwnProfile = { activeTab = MainTab.PROFILE },
                                        onSelectMember = { member ->
                                            if (member.userId == ownProfile.userId) {
                                                activeTab = MainTab.PROFILE
                                            } else {
                                                selectedMember = member
                                            }
                                        },
                                        onToggleFollow = { sessionViewModel.toggleFollow(it) },
                                    )
                                    MainTab.DISCOVER -> DiscoverScreen(
                                        strings = strings,
                                        currentUserId = ownProfile.userId,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = sessionViewModel::updateSearchQuery,
                                        publicProfilesState = publicProfilesState,
                                        followingIds = followingIds,
                                        onSelectMember = { member ->
                                            if (member.userId == ownProfile.userId) {
                                                activeTab = MainTab.PROFILE
                                            } else {
                                                selectedMember = member
                                            }
                                        },
                                        onToggleFollow = { sessionViewModel.toggleFollow(it) },
                                    )
                                    MainTab.PROFILE -> ProfileScreen(
                                        strings = strings,
                                        profile = ownProfile,
                                        privateInfo = privateInfo,
                                        isOwnProfile = true,
                                        isFollowing = false,
                                        allPublicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty(),
                                        followerIds = followerIds,
                                        followingIds = followingIds,
                                        onEditProfile = { isEditingProfile = true },
                                        onFollowToggle = {},
                                        onSelectMember = { member -> selectedMember = member },
                                    )
                                    MainTab.SETTINGS -> SettingsScreen(
                                        strings = strings,
                                        currentLanguage = currentLanguage,
                                        themeMode = themeMode,
                                        profile = ownProfile,
                                        privateInfo = privateInfo,
                                        isSaving = isSaving,
                                        onLanguageSelected = { lang ->
                                            onLanguageSelected(lang)
                                            sessionViewModel.syncLanguageToProfile(lang)
                                        },
                                        onThemeModeSelected = onThemeModeSelected,
                                        onPrivacyChange = { sessionViewModel.updatePrivacy(it) },
                                        onSignOut = { signOut(credentialManager, scope) },
                                        onDeleteAccount = {
                                            sessionViewModel.deleteAccount {
                                                signOut(credentialManager, scope)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
