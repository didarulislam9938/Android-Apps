package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

private val Context.socialConnectDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "socialconnect_preferences"
)

class UserPreferencesRepository(private val context: Context) {
    private val languageKey = stringPreferencesKey("app_language")
    private val themeModeKey = stringPreferencesKey("theme_mode")

    val languageFlow: Flow<AppLanguage> = context.socialConnectDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    val themeModeFlow: Flow<ThemeMode> = context.socialConnectDataStore.data.map { prefs ->
        ThemeMode.fromKey(prefs[themeModeKey])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.socialConnectDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.socialConnectDataStore.edit { prefs ->
            prefs[themeModeKey] = themeMode.key
        }
    }
}
