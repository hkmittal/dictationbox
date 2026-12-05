package com.dictationbox.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DictationHistoryDao {

    @Query("SELECT * FROM dictation_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<DictationHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(history: DictationHistory): Long

    @Query("DELETE FROM dictation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dictation_history")
    suspend fun clearAll()
}
