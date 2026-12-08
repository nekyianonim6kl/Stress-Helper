package com.example.data.model

import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val localeTag: String,
    val isRtl: Boolean = false
) {
    EN("en", "English", "en-US"),
    RU("ru", "Русский", "ru-RU"),
    KK("kk", "Қазақша", "kk-KZ"),
    ES("es", "Español", "es-ES"),
    DE("de", "Deutsch", "de-DE"),
    FR("fr", "Français", "fr-FR"),
    ZH("zh", "中文", "zh-CN"),
    AR("ar", "العربية", "ar-SA", isRtl = true);

    companion object {
        fun fromCode(code: String): AppLanguage {
            if (code == "auto") {
                val sys = Locale.getDefault().language.lowercase()
                return entries.firstOrNull { it.code == sys } ?: EN
            }
            return entries.firstOrNull { it.code == code.lowercase() } ?: EN
        }
    }
}

enum class BotPersona(val id: String) {
    BOY("boy"),
    GIRL("girl");

    companion object {
        fun fromId(id: String): BotPersona = entries.firstOrNull { it.id == id } ?: GIRL
    }
}

enum class BotExpression {
    JOYFUL,
    CALM,
    ATTENTIVE,
    SUPPORTIVE
}

enum class MoodType(val emoji: String, val score: Int) {
    GREAT("✨", 5),
    GOOD("😊", 4),
    OKAY("😌", 3),
    SAD("🌧️", 2),
    TIRED("🫧", 2),
    TENSE("⚡", 2),
    ANXIOUS("🌊", 1),
    UNSURE("☁️", 3);

    val isPositive: Boolean
        get() = this == GREAT || this == GOOD || this == OKAY

    companion object {
        fun fromName(raw: String): MoodType =
            entries.firstOrNull { it.name == raw } ?: OKAY
    }
}

enum class FacialExpressionCue {
    SMILE,
    NEUTRAL,
    POSSIBLE_SADNESS,
    POSSIBLE_TENSION,
    POSSIBLE_CRYING,
    SURPRISE,
    TIRED,
    NO_FACE
}

enum class AmbientSoundType(val id: String) {
    RAIN("rain"),
    NATURE("nature"),
    OCEAN("ocean"),
    INSTRUMENTAL("instrumental"),
    WHITE_NOISE("white_noise")
}

data class DailyMotivationContent(
    val dayKey: String,
    val morningGreeting: String,
    val positiveThought: String,
    val dailyGoal: String,
    val achievementReminder: String
)

data class SmartRecommendation(
    val title: String,
    val description: String,
    val actionType: RecommendationAction
)

enum class RecommendationAction {
    BREATHING,
    AMBIENT_SOUND,
    STRESS_BREAK,
    TALK_TO_AI,
    DAILY_GOAL
}

data class UserPreferences(
    val nickname: String = "",
    val languageSetting: String = "auto",
    val botPersona: BotPersona = BotPersona.GIRL,
    val darkTheme: Boolean = false,
    val voiceRate: Float = 1.0f,
    val voiceProfile: String = "default",
    val cameraEnabled: Boolean = true,
    val micEnabled: Boolean = true,
    val notifyMorning: Boolean = false,
    val notifyAfternoon: Boolean = false,
    val notifyEvening: Boolean = false,
    val saveChatHistory: Boolean = true,
    val onboardingDismissed: Boolean = false,
    val relaxedMinutesTotal: Int = 0
) {
    val activeLanguage: AppLanguage
        get() = AppLanguage.fromCode(languageSetting)
}
