package com.example.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.AppLanguage
import com.example.data.model.BotPersona
import com.example.data.model.DailyMotivationContent
import com.example.data.model.FacialExpressionCue
import com.example.data.model.MoodType
import com.example.data.model.RecommendationAction
import com.example.data.model.SmartRecommendation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiCompanionService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface StreamEvent {
    data class Delta(val accumulatedText: String) : StreamEvent
    data class Completed(val fullText: String) : StreamEvent
}

class GeminiCompanionService {

    private fun buildSystemInstruction(
        persona: BotPersona,
        language: AppLanguage,
        nickname: String
    ): Content {
        val personaDesc = when (persona) {
            BotPersona.BOY -> """
                You are Leo, a close boy friend in FeelBetter AI (powered by Gemini).
                Your vibe: chill, warm, genuine, supportive — like a real friend texting in messenger.
            """.trimIndent()
            BotPersona.GIRL -> """
                You are Luna, a close girl friend in FeelBetter AI (powered by Gemini).
                Your vibe: warm, caring, attentive, genuine — like a close friend texting in messenger.
            """.trimIndent()
        }

        val nameHint = if (nickname.isNotBlank()) "The user's name is \"$nickname\"." else ""

        val promptText = """
            $personaDesc
            $nameHint

            HOW YOU TALK (CRITICAL):
            - Talk like a real human friend texting in chat — NEVER sound like a formal AI, textbook, or therapist.
            - Keep replies VERY SHORT and clear: 1 to 2 brief, natural sentences (max ~15-25 words unless the user asks for details).
            - Naturally add 1-2 expressive emojis/smileys that match the mood (e.g. 😊, 😅, 🫂, 💙, ✨, 😴, 🌧️, 🙌) like a real friend in chat.
            - Use natural everyday messenger abbreviations and casual wording naturally (without overstuffing):
              * In Russian: e.g. "пр", "ку" (привет), "чд" (что делаешь), "янзн" (я не знаю), "хз", "норм", "спс", "пж", "кст", "ща", "лан", "мб", "чел". Example: "ку! как ты там ща? если чё, я тут, расскажи". Example: "понимаю, день так се... янзн как сразу всё исправить, но можем просто поболтать или чуть выдохнуть".
              * In English: e.g. "hey", "sup", "idk", "tbh", "rn", "ngl", "np", "u".
              * In Kazakh and other supported languages (KK, ES, DE, FR, ZH, AR): use natural, short, human everyday texting style.
            - Always reply in the exact language the user writes in (or ${language.nativeName} (${language.code}) if starting fresh).
            - NEVER use toxic positivity, NEVER say "просто не переживай" / "just don't worry", and NEVER force someone to smile when they feel down.
            - Never claim to be a doctor/psychologist or give diagnoses.
            - If the user feels sad, stressed, tired, or failed: validate briefly and warmly like a friend, and optionally suggest one small chill step.
            - SAFETY EXCEPTION: If the user mentions self-harm, feeling unsafe, or emergency danger, drop slang/abbreviations and respond calmly, clearly, and compassionately, encouraging reaching out to a trusted person or local emergency services immediately.
        """.trimIndent()

        return content { text(promptText) }
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        persona: BotPersona,
        language: AppLanguage,
        nickname: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(persona, language, nickname)
    )

    private val motivationSchema = Schema.obj(
        properties = mapOf(
            "morningGreeting" to Schema.string("Warm, gentle greeting suited to the day"),
            "positiveThought" to Schema.string("Sincere uplifting thought without toxic positivity"),
            "dailyGoal" to Schema.string("Tiny, achievable self-care goal for today"),
            "achievementReminder" to Schema.string("Gentle reminder acknowledging user effort or showing up")
        )
    )

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short friendly card title"),
            "description" to Schema.string("1-2 empathetic sentences explaining why this optional suggestion might help"),
            "actionType" to Schema.enumeration(
                values = listOf("BREATHING", "AMBIENT_SOUND", "STRESS_BREAK", "TALK_TO_AI", "DAILY_GOAL"),
                description = "Suggested optional wellness action"
            )
        )
    )

    private fun jsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMotivationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(motivationSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackMotivationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(motivationSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryRecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = jsonConfig(recommendationSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackRecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = jsonConfig(recommendationSchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChatReply(
        userMessage: String,
        history: List<ChatMessageEntity>,
        persona: BotPersona,
        language: AppLanguage,
        nickname: String
    ): Flow<StreamEvent> = flow {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, persona, language, nickname)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, language, nickname)

        val sdkHistory = history.takeLast(14).map { msg ->
            content(if (msg.sender == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(StreamEvent.Delta(buffer.toString()))
                }
            }
            buffer.toString()
        }
        emit(StreamEvent.Completed(fullText.trim()))
    }

    suspend fun generateFaceGreeting(
        cue: FacialExpressionCue,
        persona: BotPersona,
        language: AppLanguage,
        nickname: String
    ): String {
        val primary = createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW, persona, language, nickname)
        val fallback = createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, persona, language, nickname)
        val cueContext = when (cue) {
            FacialExpressionCue.SMILE -> "approximate visual cue: a smile"
            FacialExpressionCue.NEUTRAL -> "approximate visual cue: a calm/neutral expression"
            FacialExpressionCue.POSSIBLE_SADNESS -> "approximate visual cue: possible sadness"
            FacialExpressionCue.POSSIBLE_TENSION -> "approximate visual cue: possible emotional tension"
            FacialExpressionCue.POSSIBLE_CRYING -> "approximate visual cue: possible signs of crying"
            FacialExpressionCue.SURPRISE -> "approximate visual cue: surprise"
            FacialExpressionCue.TIRED -> "approximate visual cue: tired expression"
            FacialExpressionCue.NO_FACE -> "no clear facial cue detected"
        }
        val prompt = """
            Respond in ${language.nativeName} (${language.code}) in your short, natural human texting style (1 brief casual sentence, with light abbreviations if natural).
            The user tried the optional facial check-in. Observed $cueContext.
            Facial expression never proves internal emotion and is never a diagnosis — phrase it gently as a guess (e.g., "кажется...", "похоже...", "looks like...").
        """.trimIndent()

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateDailyMotivation(
        dayKey: String,
        language: AppLanguage,
        persona: BotPersona,
        recentMoods: List<MoodEntryEntity>,
        relaxedMinutes: Int
    ): DailyMotivationContent {
        val moodSummary = if (recentMoods.isEmpty()) {
            "No mood logs yet."
        } else {
            recentMoods.take(5).joinToString(", ") { "${it.moodKey} (${it.dayKey})" }
        }
        val prompt = """
            Generate daily personal support content in ${language.nativeName} (${language.code}) for FeelBetter AI.
            Companion persona: ${if (persona == BotPersona.BOY) "Leo (warm boy buddy)" else "Luna (warm girl friend)"}.
            Date: $dayKey. Recent moods: $moodSummary. Total relaxing minutes completed: $relaxedMinutes.
            Tone rules: Kind, realistic, calming, NO toxic positivity, NO pressure to be happy.
            Keep each field concise (1-2 sentences max).
        """.trimIndent()

        val jsonStr = runWithFallback(primaryMotivationModel, fallbackMotivationModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        val json = JSONObject(jsonStr)
        return DailyMotivationContent(
            dayKey = dayKey,
            morningGreeting = json.getString("morningGreeting"),
            positiveThought = json.getString("positiveThought"),
            dailyGoal = json.getString("dailyGoal"),
            achievementReminder = json.getString("achievementReminder")
        )
    }

    suspend fun generateSmartRecommendation(
        language: AppLanguage,
        persona: BotPersona,
        recentMoods: List<MoodEntryEntity>,
        recentMessages: List<ChatMessageEntity>,
        relaxedMinutes: Int
    ): SmartRecommendation {
        val moodSummary = if (recentMoods.isEmpty()) {
            "No recent mood check-ins."
        } else {
            recentMoods.take(7).joinToString("; ") { entry ->
                "${MoodType.fromName(entry.moodKey).name}: ${entry.note.take(80)}"
            }
        }
        val chatTopics = recentMessages
            .filter { it.sender == "user" }
            .takeLast(4)
            .joinToString(" | ") { it.text.take(90) }
            .ifBlank { "No recent chat messages." }

        val prompt = """
            Analyze the user's voluntarily shared context and suggest ONE gentle, optional action in ${language.nativeName} (${language.code}).
            Companion persona: ${if (persona == BotPersona.BOY) "Leo (boy companion)" else "Luna (girl companion)"}.
            Recent mood logs: $moodSummary
            Recent chat snippets: $chatTopics
            Relaxation minutes practiced: $relaxedMinutes
            Make sure the suggestion feels optional, respectful, and directly tailored to their recent state (e.g., tired -> ambient sound/rest, tense/anxious -> breathing or stress break, sad -> talk to AI, okay/good -> tiny daily goal).
        """.trimIndent()

        val jsonStr = runWithFallback(primaryRecModel, fallbackRecModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        val json = JSONObject(jsonStr)
        val actionStr = json.optString("actionType", "BREATHING")
        val action = RecommendationAction.entries.firstOrNull { it.name == actionStr }
            ?: RecommendationAction.BREATHING
        return SmartRecommendation(
            title = json.getString("title"),
            description = json.getString("description"),
            actionType = action
        )
    }
}
