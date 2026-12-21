package com.varunaditya27.dapple.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.varunaditya27.dapple.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val displayName: String = "",
    val biometricLock: Boolean = false,
    val lockTimeoutSeconds: Int = 60,
    val whisperModel: String = DEFAULT_MODEL,
) {
    companion object {
        const val DEFAULT_MODEL = "tiny.en"
        val MODELS = listOf("tiny.en", "base.en", "large-v3-turbo-q5_0")
    }
}

class SettingsStore(private val context: Context) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            theme = p[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            displayName = p[NAME].orEmpty(),
            biometricLock = p[LOCK] ?: false,
            lockTimeoutSeconds = p[TIMEOUT] ?: 60,
            whisperModel = p[MODEL]?.takeIf { it in AppSettings.MODELS } ?: AppSettings.DEFAULT_MODEL,
        )
    }

    suspend fun setTheme(mode: ThemeMode) = edit { it[THEME] = mode.name }
    suspend fun setDisplayName(name: String) = edit { it[NAME] = name.trim() }
    suspend fun setBiometricLock(enabled: Boolean) = edit { it[LOCK] = enabled }
    suspend fun setLockTimeout(seconds: Int) = edit { it[TIMEOUT] = seconds }
    suspend fun setWhisperModel(model: String) = edit { it[MODEL] = model }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val NAME = stringPreferencesKey("display_name")
        val LOCK = booleanPreferencesKey("biometric_lock")
        val TIMEOUT = intPreferencesKey("lock_timeout_seconds")
        val MODEL = stringPreferencesKey("whisper_model")
    }
}
