package com.dictationbox.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A recording whose transcription failed, kept so the user can retry it later. */
@Entity(tableName = "failed_recording")
data class FailedRecording(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** File name inside the failed-recordings folder (not a full path). */
    val fileName: String,
    val language: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attempts: Int = 1,
    val lastError: String
)
