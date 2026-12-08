package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "mood_entries")
data class MoodEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val moodKey: String,
    val note: String,
    val facialCue: String? = null,
    val dayKey: String,
    val createdMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sender: String, // "user" or "model"
    val text: String,
    val languageCode: String,
    val botPersona: String,
    val crisisFlag: Boolean = false,
    val createdMillis: Long = System.currentTimeMillis()
)

@Dao
interface MoodEntryDao {
    @Query("SELECT * FROM mood_entries ORDER BY createdMillis DESC")
    fun observeAllMoods(): Flow<List<MoodEntryEntity>>

    @Query("SELECT * FROM mood_entries ORDER BY createdMillis DESC LIMIT :limit")
    suspend fun getRecentMoods(limit: Int): List<MoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MoodEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MoodEntryEntity>)

    @Query("DELETE FROM mood_entries")
    suspend fun deleteAll()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdMillis ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdMillis DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<ChatMessageEntity>)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}

@Database(
    entities = [MoodEntryEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FeelBetterDatabase : RoomDatabase() {
    abstract fun moodEntryDao(): MoodEntryDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var instance: FeelBetterDatabase? = null

        fun getInstance(context: Context): FeelBetterDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FeelBetterDatabase::class.java,
                    "feelbetter_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
