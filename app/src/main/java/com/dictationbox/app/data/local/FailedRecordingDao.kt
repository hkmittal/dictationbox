package com.dictationbox.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FailedRecordingDao {

    @Query("SELECT * FROM failed_recording ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<FailedRecording>>

    @Query("SELECT * FROM failed_recording")
    suspend fun getAll(): List<FailedRecording>

    @Query("SELECT * FROM failed_recording WHERE id = :id")
    suspend fun getById(id: Long): FailedRecording?

    @Insert
    suspend fun insert(recording: FailedRecording): Long

    @Query("UPDATE failed_recording SET attempts = attempts + 1, lastError = :error WHERE id = :id")
    suspend fun recordAttemptFailure(id: Long, error: String)

    @Query("DELETE FROM failed_recording WHERE id = :id")
    suspend fun deleteById(id: Long)
}
