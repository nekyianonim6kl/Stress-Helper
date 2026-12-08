package com.example.ui

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CrisisSafetyDetector
import com.example.ai.GeminiCompanionService
import com.example.ai.StreamEvent
import com.example.audio.AmbientSoundEngine
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MoodEntryEntity
import com.example.data.model.AmbientSoundType
import com.example.data.model.BotExpression
import com.example.data.model.BotPersona
import com.example.data.model.DailyMotivationContent
import com.example.data.model.FacialExpressionCue
import com.example.data.model.MoodType
import com.example.data.model.SmartRecommendation
import com.example.data.model.UserPreferences
import com.example.data.repository.FeelBetterRepository
import com.example.notifications.ReminderScheduler
import com.example.voice.VoiceAssistantManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object Loading : ChatStreamState
    data class Streaming(val text: String) : ChatStreamState
    data class Error(val message: String, val lastPrompt: String) : ChatStreamState
}

sealed interface DailyMotivationState {
    data object Loading : DailyMotivationState
    data class Success(val content: DailyMotivationContent) : DailyMotivationState
    data class Error(val message: String) : DailyMotivationState
}

sealed interface RecommendationUiState {
    data object Idle : RecommendationUiState
    data object Loading : RecommendationUiState
    data class Success(val recommendation: SmartRecommendation) : RecommendationUiState
    data class Error(val message: String) : RecommendationUiState
}

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = FeelBetterRepository(application)
    private val geminiService = GeminiCompanionService()
    val soundEngine = AmbientSoundEngine()
    val voiceManager = VoiceAssistantManager(application)

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val moodEntries: StateFlow<List<MoodEntryEntity>> = repository.moodEntriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // In-memory mirror when saveChatHistory is turned off
    private val _transientChat = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val transientChat: StateFlow<List<ChatMessageEntity>> = _transientChat.asStateFlow()

    private val _chatState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val chatState: StateFlow<ChatStreamState> = _chatState.asStateFlow()

    private val _crisisBannerVisible = MutableStateFlow(false)
    val crisisBannerVisible: StateFlow<Boolean> = _crisisBannerVisible.asStateFlow()

    private val _dailyMotivation = MutableStateFlow<DailyMotivationState>(DailyMotivationState.Loading)
    val dailyMotivation: StateFlow<DailyMotivationState> = _dailyMotivation.asStateFlow()

    private val _smartRec = MutableStateFlow<RecommendationUiState>(RecommendationUiState.Idle)
    val smartRec: StateFlow<RecommendationUiState> = _smartRec.asStateFlow()

    private val _botExpression = MutableStateFlow(BotExpression.CALM)
    val botExpression: StateFlow<BotExpression> = _botExpression.asStateFlow()

    private val _cloudUserEmail = MutableStateFlow(repository.cloudSync.currentUser?.email)
    val cloudUserEmail: StateFlow<String?> = _cloudUserEmail.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _facePromptLoading = MutableStateFlow(false)
    val facePromptLoading: StateFlow<Boolean> = _facePromptLoading.asStateFlow()

    init {
        viewModelScope.launch {
            repository.cloudSync.attemptSilentAutoSignIn().onSuccess { user ->
                if (user != null) {
                    _cloudUserEmail.value = user.email
                    repository.syncWithCloudAfterSignIn()
                }
            }
        }
        refreshDailyMotivation()
    }

    fun setBotExpression(expr: BotExpression) {
        _botExpression.value = expr
    }

    fun dismissCrisisBanner() {
        _crisisBannerVisible.value = false
    }

    fun sendMessage(rawText: String, autoSpeak: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            val prefs = repository.preferencesFlow.first()
            val lang = prefs.activeLanguage
            val persona = prefs.botPersona
            val isCrisis = CrisisSafetyDetector.containsCrisisSignal(text)

            if (isCrisis) {
                _crisisBannerVisible.value = true
                _botExpression.value = BotExpression.SUPPORTIVE
            } else {
                _botExpression.value = BotExpression.ATTENTIVE
            }

            val userEntity = ChatMessageEntity(
                sender = "user",
                text = text,
                languageCode = lang.code,
                botPersona = persona.id,
                crisisFlag = isCrisis
            )
            if (prefs.saveChatHistory) {
                repository.saveChatMessage("user", text, lang.code, persona, isCrisis)
            } else {
                _transientChat.value = _transientChat.value + userEntity
            }

            val historySnapshot = if (prefs.saveChatHistory) {
                chatMessages.value.dropLast(1)
            } else {
                _transientChat.value.dropLast(1)
            }

            _chatState.value = ChatStreamState.Loading
            try {
                var finalReply = ""
                geminiService.streamChatReply(
                    userMessage = text,
                    history = historySnapshot,
                    persona = persona,
                    language = lang,
                    nickname = prefs.nickname
                ).collect { event ->
                    when (event) {
                        is StreamEvent.Delta -> {
                            _chatState.value = ChatStreamState.Streaming(event.accumulatedText)
                        }
                        is StreamEvent.Completed -> {
                            finalReply = event.fullText
                        }
                    }
                }

                if (finalReply.isNotBlank()) {
                    val botEntity = ChatMessageEntity(
                        sender = "model",
                        text = finalReply,
                        languageCode = lang.code,
                        botPersona = persona.id,
                        crisisFlag = isCrisis
                    )
                    if (prefs.saveChatHistory) {
                        repository.saveChatMessage("model", finalReply, lang.code, persona, isCrisis)
                    } else {
                        _transientChat.value = _transientChat.value + botEntity
                    }
                    _chatState.value = ChatStreamState.Idle
                    _botExpression.value = if (isCrisis) BotExpression.SUPPORTIVE else BotExpression.JOYFUL

                    if (autoSpeak) {
                        voiceManager.speak(
                            text = finalReply,
                            language = lang,
                            persona = persona,
                            rate = prefs.voiceRate,
                            preferredVoiceName = prefs.voiceProfile
                        )
                    }
                } else {
                    _chatState.value = ChatStreamState.Error("Empty AI response.", text)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out", e)
                _chatState.value = ChatStreamState.Error("Request timed out. Please check your connection and try again.", text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                _chatState.value = ChatStreamState.Error(e.localizedMessage ?: "Could not reach Gemini AI.", text)
            }
        }
    }

    fun startChatWithFacialCue(cue: FacialExpressionCue, onReady: () -> Unit) {
        viewModelScope.launch {
            _facePromptLoading.value = true
            val prefs = repository.preferencesFlow.first()
            val lang = prefs.activeLanguage
            val persona = prefs.botPersona
            _botExpression.value = when (cue) {
                FacialExpressionCue.SMILE -> BotExpression.JOYFUL
                FacialExpressionCue.POSSIBLE_SADNESS,
                FacialExpressionCue.POSSIBLE_CRYING,
                FacialExpressionCue.POSSIBLE_TENSION -> BotExpression.SUPPORTIVE
                else -> BotExpression.ATTENTIVE
            }
            try {
                val greeting = geminiService.generateFaceGreeting(
                    cue = cue,
                    persona = persona,
                    language = lang,
                    nickname = prefs.nickname
                )
                if (greeting.isNotBlank()) {
                    if (prefs.saveChatHistory) {
                        repository.saveChatMessage("model", greeting, lang.code, persona, false)
                    } else {
                        _transientChat.value = _transientChat.value + ChatMessageEntity(
                            sender = "model",
                            text = greeting,
                            languageCode = lang.code,
                            botPersona = persona.id
                        )
                    }
                }
                onReady()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Face cue greeting failed", e)
                _chatState.value = ChatStreamState.Error(e.localizedMessage ?: "Failed to generate check-in prompt.", "")
                onReady()
            } finally {
                _facePromptLoading.value = false
            }
        }
    }

    fun logMood(mood: MoodType, note: String, cue: FacialExpressionCue? = null) {
        viewModelScope.launch {
            repository.logMood(mood, note, cue)
            _botExpression.value = if (mood.isPositive) BotExpression.JOYFUL else BotExpression.SUPPORTIVE
            refreshSmartRecommendation()
        }
    }

    fun refreshDailyMotivation() {
        viewModelScope.launch {
            _dailyMotivation.value = DailyMotivationState.Loading
            try {
                val prefs = repository.preferencesFlow.first()
                val recentMoods = repository.getRecentMoods(7)
                val content = geminiService.generateDailyMotivation(
                    dayKey = repository.todayKey(),
                    language = prefs.activeLanguage,
                    persona = prefs.botPersona,
                    recentMoods = recentMoods,
                    relaxedMinutes = prefs.relaxedMinutesTotal
                )
                _dailyMotivation.value = DailyMotivationState.Success(content)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily motivation timed out", e)
                _dailyMotivation.value = DailyMotivationState.Error("Daily motivation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily motivation failed", e)
                _dailyMotivation.value = DailyMotivationState.Error(e.localizedMessage ?: "Could not load AI daily motivation.")
            }
        }
    }

    fun refreshSmartRecommendation() {
        viewModelScope.launch {
            _smartRec.value = RecommendationUiState.Loading
            try {
                val prefs = repository.preferencesFlow.first()
                val recentMoods = repository.getRecentMoods(7)
                val recentChat = chatMessages.value.takeLast(8)
                val rec = geminiService.generateSmartRecommendation(
                    language = prefs.activeLanguage,
                    persona = prefs.botPersona,
                    recentMoods = recentMoods,
                    recentMessages = recentChat,
                    relaxedMinutes = prefs.relaxedMinutesTotal
                )
                _smartRec.value = RecommendationUiState.Success(rec)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart recommendation timed out", e)
                _smartRec.value = RecommendationUiState.Error("AI suggestion timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart recommendation failed", e)
                _smartRec.value = RecommendationUiState.Error(e.localizedMessage ?: "Could not load AI suggestion.")
            }
        }
    }

    fun setBotPersona(persona: BotPersona) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(botPersona = persona) }
            refreshDailyMotivation()
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(languageSetting = code) }
            refreshDailyMotivation()
        }
    }

    fun setNickname(nickname: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(nickname = nickname.take(40)) }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(darkTheme = enabled) }
        }
    }

    fun setVoiceRate(rate: Float) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(voiceRate = rate) }
        }
    }

    fun setVoiceProfile(profile: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(voiceProfile = profile) }
        }
    }

    fun setCameraEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(cameraEnabled = enabled) }
        }
    }

    fun setMicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(micEnabled = enabled) }
        }
    }

    fun setSaveChatHistory(enabled: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(saveChatHistory = enabled) }
        }
    }

    fun updateNotifications(morning: Boolean, afternoon: Boolean, evening: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences {
                it.copy(
                    notifyMorning = morning,
                    notifyAfternoon = afternoon,
                    notifyEvening = evening
                )
            }
            ReminderScheduler.syncReminders(getApplication(), morning, afternoon, evening)
        }
    }

    fun addRelaxedMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(relaxedMinutesTotal = it.relaxedMinutesTotal + minutes) }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            _transientChat.value = emptyList()
            repository.clearChatHistory()
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            _transientChat.value = emptyList()
            _crisisBannerVisible.value = false
            repository.deleteAllUserData()
            ReminderScheduler.syncReminders(getApplication(), false, false, false)
        }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            val res = repository.signInWithGoogle(activity)
            res.onSuccess { user ->
                _cloudUserEmail.value = user.email
            }.onFailure { err ->
                _authError.value = err.localizedMessage ?: "Google Sign-In failed."
            }
            _authBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _authBusy.value = true
            repository.signOut()
            _cloudUserEmail.value = null
            _authBusy.value = false
        }
    }

    fun toggleAmbientSound(sound: AmbientSoundType) {
        soundEngine.toggle(sound)
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
        voiceManager.release()
    }
}
