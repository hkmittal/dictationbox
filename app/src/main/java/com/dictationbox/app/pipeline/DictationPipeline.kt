package com.dictationbox.app.pipeline

import android.content.Context
import android.util.Log
import com.dictationbox.app.cloud.CloudFailure
import com.dictationbox.app.cloud.CloudInferenceManager
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.data.local.AppDatabase
import com.dictationbox.app.data.local.DictationHistory
import com.dictationbox.app.data.local.FailedRecording
import com.dictationbox.app.security.SecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

sealed class DictationResult {
    data class Success(val text: String, val latencyMs: Long) : DictationResult()
    object NoSpeech : DictationResult()
    data class Failed(val message: String, val shortLabel: String = "Failed") : DictationResult()
}

/**
 * The one dictation pipeline, shared by the floating pill and the in-app mic:
 * transcribe → save to history. Audio is deleted once transcribed; failed recordings are kept for retry.
 */
class DictationPipeline(private val context: Context) {

    companion object {
        private const val TAG = "DictationPipeline"
        const val MSG_MISSING_GEMINI = "Add your Google Gemini API key in Settings to dictate."
        const val MSG_FAILED = "Couldn't transcribe. Check your connection or API key."
        const val MSG_SAVED_SUFFIX = " Your recording is saved. Retry it from History."
        private const val RECORDING_PREFIX = "dictation_"

        /** Removes recordings left behind by a crash or an older app version (including old .wav files). */
        fun deleteLeftoverRecordings(context: Context) {
            context.cacheDir.listFiles { f -> f.name.startsWith(RECORDING_PREFIX) && (f.extension == "m4a" || f.extension == "wav") }
                ?.forEach { it.delete() }
        }
    }

    private val prefs = UserPreferencesRepository(context.applicationContext)
    private val security = SecurityManager(context.applicationContext)
    private val cloud = CloudInferenceManager(context.applicationContext)

    private val failedStore = FailedRecordingStore(context)

    /**
     * Transcribes a fresh recording. On success or silence the audio is deleted; on any failure
     * (no network, bad key, cancelled) it is kept in [FailedRecordingStore] so it can be retried.
     */
    suspend fun transcribe(audio: File): DictationResult {
        var result: DictationResult = DictationResult.Failed(MSG_FAILED)
        try {
            result = attempt(audio)
            return if (result is DictationResult.Failed) {
                result.copy(
                    message = result.message + MSG_SAVED_SUFFIX,
                    shortLabel = if (result.shortLabel == "Failed") "Saved" else result.shortLabel
                )
            } else result
        } finally {
            // Also runs on cancellation, so a recording is never lost mid-transcription.
            withContext(NonCancellable) {
                if (result is DictationResult.Failed) {
                    failedStore.save(audio, (result as DictationResult.Failed).message)
                } else if (audio.exists() && !audio.delete()) {
                    Log.w(TAG, "Could not delete recording")
                }
            }
        }
    }

    /** Retries a saved recording. It is removed only once it transcribes (or has no speech). */
    suspend fun retry(recording: FailedRecording): DictationResult {
        val file = failedStore.fileFor(recording)
        if (!file.exists()) {
            failedStore.remove(recording)
            return DictationResult.Failed("That recording is no longer available.")
        }
        val result = attempt(file)
        withContext(NonCancellable) {
            if (result is DictationResult.Failed) failedStore.recordAttemptFailure(recording.id, result.message)
            else failedStore.remove(recording)
        }
        return result
    }

    private suspend fun attempt(audio: File): DictationResult = withContext(Dispatchers.IO) {
        try {
            if (!security.hasGoogleApiKey()) return@withContext DictationResult.Failed(MSG_MISSING_GEMINI, "Add key")

            val start = System.currentTimeMillis()
            val text = cloud.transcribeWithGemini(audio, prefs.geminiModel.first())
            val latency = System.currentTimeMillis() - start

            when {
                text == null -> failureFor(cloud.lastFailure)
                text.isBlank() || text.trim() == "[Silence]" -> DictationResult.NoSpeech
                else -> {
                    val clean = text.trim()
                    saveToHistory(clean, latency)
                    Log.i(TAG, "Transcribed ${clean.length} chars in ${latency}ms")
                    DictationResult.Success(clean, latency)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Dictation pipeline failed: ${e.javaClass.simpleName}")
            DictationResult.Failed(MSG_FAILED)
        }
    }

    private fun failureFor(failure: CloudFailure?): DictationResult.Failed = when (failure) {
        CloudFailure.KEY_REJECTED -> DictationResult.Failed(
            "Your Gemini API key was rejected. Check it in Settings → API configuration.", "Bad key"
        )
        CloudFailure.QUOTA -> DictationResult.Failed(
            "Gemini usage limit reached. Wait a bit, or check your plan.", "Limit hit"
        )
        CloudFailure.NETWORK -> DictationResult.Failed("No connection to Gemini. Check your internet.", "Offline")
        else -> DictationResult.Failed(MSG_FAILED)
    }

    private suspend fun saveToHistory(text: String, latencyMs: Long) {
        try {
            AppDatabase.getDatabase(context.applicationContext).dictationHistoryDao().insertResult(
                DictationHistory(
                    rawText = text,
                    formattedText = null,
                    localLatencyMs = 0L,
                    cloudLatencyMs = latencyMs,
                    timestamp = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving history entry: ${e.javaClass.simpleName}")
        }
    }
}
