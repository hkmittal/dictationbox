package com.dictationbox.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dictation_history")
data class DictationHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val rawText: String,
    val formattedText: String?,
    val localLatencyMs: Long,
    val cloudLatencyMs: Long?,
    val timestamp: Long = System.currentTimeMillis()
)
