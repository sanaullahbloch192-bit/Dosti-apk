package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.DostiAccent
import com.example.ui.theme.DostiThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dostiDataStore by preferencesDataStore(name = "dosti_preferences")

data class AppPrefsState(
    val language: String = "en",
    val themeMode: DostiThemeMode = DostiThemeMode.SYSTEM,
    val accent: DostiAccent = DostiAccent.TEAL,
    val chatLockPinHash: String = "",
)

class DostiPreferences(context: Context) {
    private val dataStore = context.applicationContext.dostiDataStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val CHAT_LOCK_PIN_HASH = stringPreferencesKey("chat_lock_pin_hash")
    }

    val state: Flow<AppPrefsState> = dataStore.data.map { prefs ->
        AppPrefsState(
            language = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = DostiThemeMode.fromKey(prefs[Keys.THEME_MODE] ?: "system"),
            accent = DostiAccent.fromKey(prefs[Keys.ACCENT] ?: "teal"),
            chatLockPinHash = prefs[Keys.CHAT_LOCK_PIN_HASH] ?: "",
        )
    }

    suspend fun setLanguage(lang: String) {
        dataStore.edit { it[Keys.LANGUAGE] = if (lang == "ur") "ur" else "en" }
    }

    suspend fun setThemeMode(mode: DostiThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAccent(accent: DostiAccent) {
        dataStore.edit { it[Keys.ACCENT] = accent.key }
    }

    suspend fun setChatLockPinHash(hash: String) {
        dataStore.edit { it[Keys.CHAT_LOCK_PIN_HASH] = hash }
    }
}
