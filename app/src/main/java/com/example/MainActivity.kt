package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.i18n.stringsFor
import com.example.core.preferences.ThemeMode
import com.example.core.preferences.UserPreferencesRepository
import com.example.data.repository.UserRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainAppScaffold
import com.example.ui.theme.SocialConnectTheme
import com.example.ui.viewmodel.PreferencesViewModel
import com.example.ui.viewmodel.SocialSessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SocialConnectRoot()
        }
    }
}

@Composable
fun SocialConnectRoot() {
    val preferencesViewModel: PreferencesViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                PreferencesViewModel(UserPreferencesRepository(app.applicationContext))
            }
        }
    )

    val language by preferencesViewModel.language.collectAsStateWithLifecycle()
    val themeMode by preferencesViewModel.themeMode.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    SocialConnectTheme(darkTheme = darkTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                strings = strings,
                currentLanguage = language,
                isDarkTheme = darkTheme,
                onLanguageSelected = preferencesViewModel::setLanguage,
                onToggleTheme = preferencesViewModel::setThemeMode,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            )
        } else {
            val uid = user.uid
            key(uid) {
                val sessionViewModel: SocialSessionViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            SocialSessionViewModel(
                                userRepository = UserRepository(db),
                                currentUserId = uid,
                                authDisplayName = user.displayName,
                                authEmail = user.email,
                                authPhotoUrl = user.photoUrl?.toString(),
                                authEmailVerified = user.isEmailVerified,
                            )
                        }
                    }
                )

                MainAppScaffold(
                    strings = strings,
                    currentLanguage = language,
                    themeMode = themeMode,
                    sessionViewModel = sessionViewModel,
                    onLanguageSelected = preferencesViewModel::setLanguage,
                    onThemeModeSelected = preferencesViewModel::setThemeMode,
                )
            }
        }
    }
}
