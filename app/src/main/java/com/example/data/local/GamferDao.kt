package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GamferDao {
    // --- Couple Space ---
    @Query("SELECT * FROM couple_profile WHERE id = 'gamfer_couple' LIMIT 1")
    fun observeCouple(): Flow<CoupleSpaceEntity?>

    @Query("SELECT * FROM couple_profile WHERE id = 'gamfer_couple' LIMIT 1")
    suspend fun getCoupleOnce(): CoupleSpaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCouple(couple: CoupleSpaceEntity)

    // --- Wheel Slices ---
    @Query("SELECT * FROM wheel_slices ORDER BY createdAtMillis ASC")
    fun observeWheelSlices(): Flow<List<WheelSliceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWheelSlice(slice: WheelSliceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWheelSlices(slices: List<WheelSliceEntity>)

    @Query("DELETE FROM wheel_slices WHERE id = :id")
    suspend fun deleteWheelSlice(id: String)

    @Query("DELETE FROM wheel_slices WHERE wheelMode = :mode")
    suspend fun clearWheelSlicesByMode(mode: String)

    @Query("DELETE FROM wheel_slices")
    suspend fun clearWheelSlices()

    // --- Spin History ---
    @Query("SELECT * FROM spin_history ORDER BY createdAtMillis DESC")
    fun observeSpinHistory(): Flow<List<SpinHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpinHistory(entry: SpinHistoryEntity)

    @Query("DELETE FROM spin_history WHERE id = :id")
    suspend fun deleteSpinHistory(id: String)

    @Query("DELETE FROM spin_history WHERE wheelMode = :mode")
    suspend fun clearSpinHistoryByMode(mode: String)

    @Query("DELETE FROM spin_history")
    suspend fun clearSpinHistory()

    // --- Love Notes ---
    @Query("SELECT * FROM love_notes ORDER BY pinned DESC, createdAtMillis DESC")
    fun observeNotes(): Flow<List<LoveNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: LoveNoteEntity)

    @Query("UPDATE love_notes SET heartCount = heartCount + 1 WHERE id = :id")
    suspend fun incrementNoteHeart(id: String)

    @Query("UPDATE love_notes SET pinned = :pinned WHERE id = :id")
    suspend fun setNotePinned(id: String, pinned: Boolean)

    @Query("DELETE FROM love_notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    @Query("DELETE FROM love_notes")
    suspend fun clearNotes()

    // --- Memories ---
    @Query("SELECT * FROM memories ORDER BY memoryDateMillis DESC")
    fun observeMemories(): Flow<List<CoupleMemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    suspend fun getMemoryOnce(id: String): CoupleMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: CoupleMemoryEntity)

    @Query("UPDATE memories SET favorite = :favorite WHERE id = :id")
    suspend fun setMemoryFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("DELETE FROM memories")
    suspend fun clearMemories()

    // --- Bucket List ---
    @Query("SELECT * FROM bucket_items ORDER BY completed ASC, createdAtMillis DESC")
    fun observeBucketItems(): Flow<List<BucketItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBucketItem(item: BucketItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBucketItems(items: List<BucketItemEntity>)

    @Query("UPDATE bucket_items SET completed = :completed, completedByName = :completedByName WHERE id = :id")
    suspend fun setBucketItemCompleted(id: String, completed: Boolean, completedByName: String)

    @Query("DELETE FROM bucket_items WHERE id = :id")
    suspend fun deleteBucketItem(id: String)

    @Query("DELETE FROM bucket_items")
    suspend fun clearBucketItems()

    // --- Countdowns ---
    @Query("SELECT * FROM countdowns ORDER BY targetDateMillis ASC")
    fun observeCountdowns(): Flow<List<CountdownEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCountdown(event: CountdownEventEntity)

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun deleteCountdown(id: String)

    @Query("DELETE FROM countdowns")
    suspend fun clearCountdowns()

    // --- Couple Questions ---
    @Query("SELECT * FROM couple_questions ORDER BY createdAtMillis ASC")
    fun observeQuestions(): Flow<List<CoupleQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(question: CoupleQuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<CoupleQuestionEntity>)

    @Query("DELETE FROM couple_questions WHERE id = :id")
    suspend fun deleteQuestion(id: String)

    @Query("DELETE FROM couple_questions")
    suspend fun clearQuestions()

    // --- Love Jar Notes ---
    @Query("SELECT * FROM love_jar_notes ORDER BY createdAtMillis DESC")
    fun observeJarNotes(): Flow<List<LoveJarNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJarNote(note: LoveJarNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJarNotes(notes: List<LoveJarNoteEntity>)

    @Query("UPDATE love_jar_notes SET openedCount = openedCount + 1 WHERE id = :id")
    suspend fun incrementJarNoteOpened(id: String)

    @Query("DELETE FROM love_jar_notes WHERE id = :id")
    suspend fun deleteJarNote(id: String)

    @Query("DELETE FROM love_jar_notes")
    suspend fun clearJarNotes()

    // --- Couple Chat ---
    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
    suspend fun getChatMessageOnce(id: String): ChatMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET liked = NOT liked WHERE id = :id")
    suspend fun toggleChatLiked(id: String)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteChatMessage(id: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    // --- Admin Live Location Logs ---
    @Query("SELECT * FROM location_logs ORDER BY recordedAtMillis DESC LIMIT 300")
    fun observeLocationLogs(): Flow<List<LocationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocationLog(log: LocationLogEntity)

    @Query("DELETE FROM location_logs WHERE id = :id")
    suspend fun deleteLocationLog(id: String)

    @Query("DELETE FROM location_logs")
    suspend fun clearLocationLogs()

    // --- Admin Step Counter Logs ---
    @Query("SELECT * FROM step_logs ORDER BY dateKey DESC, updatedAtMillis DESC LIMIT 120")
    fun observeStepLogs(): Flow<List<StepLogEntity>>

    @Query("SELECT * FROM step_logs WHERE id = :id LIMIT 1")
    suspend fun getStepLogOnce(id: String): StepLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepLog(log: StepLogEntity)

    @Query("DELETE FROM step_logs WHERE id = :id")
    suspend fun deleteStepLog(id: String)

    @Query("DELETE FROM step_logs")
    suspend fun clearStepLogs()

    // --- Admin Per-Minute Step Activity Logs ---
    @Query("SELECT * FROM step_minute_logs ORDER BY minuteStartMillis DESC LIMIT 500")
    fun observeStepMinuteLogs(): Flow<List<StepMinuteLogEntity>>

    @Query("SELECT * FROM step_minute_logs WHERE id = :id LIMIT 1")
    suspend fun getStepMinuteLogOnce(id: String): StepMinuteLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStepMinuteLog(log: StepMinuteLogEntity)

    @Query("DELETE FROM step_minute_logs WHERE id = :id")
    suspend fun deleteStepMinuteLog(id: String)

    @Query("DELETE FROM step_minute_logs")
    suspend fun clearStepMinuteLogs()
}
