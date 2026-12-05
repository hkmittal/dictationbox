package com.dictationbox.app.pipeline

import android.content.Context
import android.util.Log
import com.dictationbox.app.data.local.AppDatabase
import com.dictationbox.app.data.local.FailedRecording
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Which failed recordings to drop: older than [MAX_AGE_MS], then oldest beyond [MAX_COUNT]. Pure, for tests. */
object FailedRecordingRetention {
    const val MAX_AGE_MS = 14L * 24 * 60 * 60 * 1000
    const val MAX_COUNT = 25

    fun idsToDrop(items: List<FailedRecording>, now: Long): List<Long> {
        val (fresh, stale) = items.partition { now - it.timestamp <= MAX_AGE_MS }
        val overflow = fresh.sortedByDescending { it.timestamp }.drop(MAX_COUNT)
        return (stale + overflow).map { it.id }
    }
}

/**
 * Keeps recordings whose transcription failed so they can be retried later. Files live in
 * noBackupFilesDir so they are never copied to cloud backups, and are removed after a
 * successful retry, when the user deletes them, or after 14 days.
 */
class FailedRecordingStore(context: Context) {

    private val appContext = context.applicationContext
    private val dao = AppDatabase.getDatabase(appContext).failedRecordingDao()
    private val dir = File(appContext.noBackupFilesDir, "failed_recordings")

    fun observeAll() = dao.observeAll()

    fun fileFor(recording: FailedRecording) = File(dir, recording.fileName)

    /** Moves [audio] into the store and records why it failed. */
    suspend fun save(audio: File, error: String) = withContext(Dispatchers.IO) {
        if (!audio.exists()) return@withContext
        dir.mkdirs()
        val target = File(dir, audio.name)
        if (!audio.renameTo(target)) {
            audio.copyTo(target, overwrite = true)
            audio.delete()
        }
        dao.insert(FailedRecording(fileName = target.name, language = "", lastError = error))
        prune()
    }

    suspend fun recordAttemptFailure(id: Long, error: String) = withContext(Dispatchers.IO) {
        dao.recordAttemptFailure(id, error)
    }

    suspend fun remove(recording: FailedRecording) = withContext(Dispatchers.IO) {
        dao.deleteById(recording.id)
        val file = fileFor(recording)
        if (file.exists() && !file.delete()) Log.w(TAG, "Could not delete saved recording")
    }

    suspend fun get(id: Long): FailedRecording? = withContext(Dispatchers.IO) { dao.getById(id) }

    suspend fun prune() = withContext(Dispatchers.IO) {
        val all = dao.getAll()
        val drop = FailedRecordingRetention.idsToDrop(all, System.currentTimeMillis()).toSet()
        all.filter { it.id in drop }.forEach { remove(it) }
        // Files with no row (e.g. a crash between move and insert) are removed too.
        val known = all.map { it.fileName }.toSet()
        dir.listFiles()?.filter { it.name !in known }?.forEach { it.delete() }
    }

    private companion object {
        const val TAG = "FailedRecordingStore"
    }
}
