package com.example.data.repository

import android.app.Activity
import android.content.Context
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FeelBetterDatabase
import com.example.data.local.MoodEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.model.BotPersona
import com.example.data.model.FacialExpressionCue
import com.example.data.model.MoodType
import com.example.data.model.UserPreferences
import com.example.data.remote.CloudSyncRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FeelBetterRepository(context: Context) {

    private val db = FeelBetterDatabase.getInstance(context)
    private val moodDao = db.moodEntryDao()
    private val chatDao = db.chatMessageDao()
    val preferencesRepo = PreferencesRepository(context)
    val cloudSync = CloudSyncRepository(context)

    val preferencesFlow: Flow<UserPreferences> = preferencesRepo.preferencesFlow
    val moodEntriesFlow: Flow<List<MoodEntryEntity>> = moodDao.observeAllMoods()
    val chatMessagesFlow: Flow<List<ChatMessageEntity>> = chatDao.observeMessages()

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun logMood(
        mood: MoodType,
        note: String,
        facialCue: FacialExpressionCue? = null
    ): MoodEntryEntity {
        val entry = MoodEntryEntity(
            id = UUID.randomUUID().toString(),
            moodKey = mood.name,
            note = note.trim(),
            facialCue = facialCue?.name,
            dayKey = todayKey(),
            createdMillis = System.currentTimeMillis()
        )
        moodDao.upsert(entry)
        cloudSync.uploadMoodEntry(entry)
        return entry
    }

    suspend fun getRecentMoods(limit: Int = 14): List<MoodEntryEntity> =
        moodDao.getRecentMoods(limit)

    suspend fun saveChatMessage(
        sender: String,
        text: String,
        languageCode: String,
        botPersona: BotPersona,
        crisisFlag: Boolean = false
    ): ChatMessageEntity? {
        val prefs = preferencesFlow.first()
        val entity = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            sender = sender,
            text = text,
            languageCode = languageCode,
            botPersona = botPersona.id,
            crisisFlag = crisisFlag,
            createdMillis = System.currentTimeMillis()
        )
        if (prefs.saveChatHistory) {
            chatDao.insert(entity)
            cloudSync.uploadChatMessage(entity)
        }
        return entity
    }

    suspend fun clearChatHistory(): Result<Unit> {
        chatDao.deleteAll()
        return cloudSync.clearCloudChatHistory()
    }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        preferencesRepo.updatePreferences(transform)
        val updated = preferencesFlow.first()
        cloudSync.uploadPreferences(updated)
    }

    suspend fun syncWithCloudAfterSignIn(): Result<Unit> {
        val localMoods = moodDao.getRecentMoods(200)
        val localMsgs = chatDao.getRecentMessages(200)

        val remoteMoodsRes = cloudSync.fetchAllCloudMoods()
        if (remoteMoodsRes.isFailure) return Result.failure(remoteMoodsRes.exceptionOrNull()!!)
        val remoteMsgsRes = cloudSync.fetchAllCloudMessages()
        if (remoteMsgsRes.isFailure) return Result.failure(remoteMsgsRes.exceptionOrNull()!!)

        val remoteMoods = remoteMoodsRes.getOrDefault(emptyList())
        val remoteMsgs = remoteMsgsRes.getOrDefault(emptyList())

        if (remoteMoods.isNotEmpty()) moodDao.upsertAll(remoteMoods)
        if (remoteMsgs.isNotEmpty()) chatDao.upsertAll(remoteMsgs)

        val remoteMoodIds = remoteMoods.map { it.id }.toSet()
        localMoods.filter { it.id !in remoteMoodIds }.forEach { cloudSync.uploadMoodEntry(it) }

        val remoteMsgIds = remoteMsgs.map { it.id }.toSet()
        localMsgs.filter { it.id !in remoteMsgIds }.forEach { cloudSync.uploadChatMessage(it) }

        val prefs = preferencesFlow.first()
        cloudSync.uploadPreferences(prefs)
        return Result.success(Unit)
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val res = cloudSync.signInWithGoogle(activity)
        if (res.isSuccess) {
            syncWithCloudAfterSignIn()
        }
        return res
    }

    suspend fun signOut() {
        cloudSync.signOut()
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val cloudResult = cloudSync.deleteAllCloudUserData()
        moodDao.deleteAll()
        chatDao.deleteAll()
        preferencesRepo.clearAll()
        return cloudResult
    }
}
