package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BotPersona
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.feelBetterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "feelbetter_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val NICKNAME = stringPreferencesKey("nickname")
        val LANGUAGE = stringPreferencesKey("language_setting")
        val BOT_PERSONA = stringPreferencesKey("bot_persona")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val VOICE_PROFILE = stringPreferencesKey("voice_profile")
        val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
        val MIC_ENABLED = booleanPreferencesKey("mic_enabled")
        val NOTIFY_MORNING = booleanPreferencesKey("notify_morning")
        val NOTIFY_AFTERNOON = booleanPreferencesKey("notify_afternoon")
        val NOTIFY_EVENING = booleanPreferencesKey("notify_evening")
        val SAVE_CHAT_HISTORY = booleanPreferencesKey("save_chat_history")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
        val RELAXED_MINUTES = intPreferencesKey("relaxed_minutes_total")
    }

    val preferencesFlow: Flow<UserPreferences> = context.feelBetterDataStore.data.map { prefs ->
        UserPreferences(
            nickname = prefs[Keys.NICKNAME] ?: "",
            languageSetting = prefs[Keys.LANGUAGE] ?: "auto",
            botPersona = BotPersona.fromId(prefs[Keys.BOT_PERSONA] ?: BotPersona.GIRL.id),
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            voiceRate = prefs[Keys.VOICE_RATE] ?: 1.0f,
            voiceProfile = prefs[Keys.VOICE_PROFILE] ?: "default",
            cameraEnabled = prefs[Keys.CAMERA_ENABLED] ?: true,
            micEnabled = prefs[Keys.MIC_ENABLED] ?: true,
            notifyMorning = prefs[Keys.NOTIFY_MORNING] ?: false,
            notifyAfternoon = prefs[Keys.NOTIFY_AFTERNOON] ?: false,
            notifyEvening = prefs[Keys.NOTIFY_EVENING] ?: false,
            saveChatHistory = prefs[Keys.SAVE_CHAT_HISTORY] ?: true,
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            relaxedMinutesTotal = prefs[Keys.RELAXED_MINUTES] ?: 0
        )
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        context.feelBetterDataStore.edit { prefs ->
            val current = UserPreferences(
                nickname = prefs[Keys.NICKNAME] ?: "",
                languageSetting = prefs[Keys.LANGUAGE] ?: "auto",
                botPersona = BotPersona.fromId(prefs[Keys.BOT_PERSONA] ?: BotPersona.GIRL.id),
                darkTheme = prefs[Keys.DARK_THEME] ?: false,
                voiceRate = prefs[Keys.VOICE_RATE] ?: 1.0f,
                voiceProfile = prefs[Keys.VOICE_PROFILE] ?: "default",
                cameraEnabled = prefs[Keys.CAMERA_ENABLED] ?: true,
                micEnabled = prefs[Keys.MIC_ENABLED] ?: true,
                notifyMorning = prefs[Keys.NOTIFY_MORNING] ?: false,
                notifyAfternoon = prefs[Keys.NOTIFY_AFTERNOON] ?: false,
                notifyEvening = prefs[Keys.NOTIFY_EVENING] ?: false,
                saveChatHistory = prefs[Keys.SAVE_CHAT_HISTORY] ?: true,
                onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
                relaxedMinutesTotal = prefs[Keys.RELAXED_MINUTES] ?: 0
            )
            val updated = transform(current)
            prefs[Keys.NICKNAME] = updated.nickname
            prefs[Keys.LANGUAGE] = updated.languageSetting
            prefs[Keys.BOT_PERSONA] = updated.botPersona.id
            prefs[Keys.DARK_THEME] = updated.darkTheme
            prefs[Keys.VOICE_RATE] = updated.voiceRate
            prefs[Keys.VOICE_PROFILE] = updated.voiceProfile
            prefs[Keys.CAMERA_ENABLED] = updated.cameraEnabled
            prefs[Keys.MIC_ENABLED] = updated.micEnabled
            prefs[Keys.NOTIFY_MORNING] = updated.notifyMorning
            prefs[Keys.NOTIFY_AFTERNOON] = updated.notifyAfternoon
            prefs[Keys.NOTIFY_EVENING] = updated.notifyEvening
            prefs[Keys.SAVE_CHAT_HISTORY] = updated.saveChatHistory
            prefs[Keys.ONBOARDING_DISMISSED] = updated.onboardingDismissed
            prefs[Keys.RELAXED_MINUTES] = updated.relaxedMinutesTotal
        }
    }

    suspend fun clearAll() {
        context.feelBetterDataStore.edit { it.clear() }
    }
}
