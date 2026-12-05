package com.dictationbox.app.cloud

import android.content.Context
import android.util.Base64
import android.util.Log
import com.dictationbox.app.model.CloudModelCatalog
import com.dictationbox.app.model.GeminiSystemPrompts
import com.dictationbox.app.security.SecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class CloudInferenceManager(private val context: Context) {

    companion object {
        private const val TAG = "CloudInferenceManager"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val GEMINI_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models"
    }

    private val securityManager by lazy { SecurityManager(context) }

    /** Why the most recent transcription returned null; read by the pipeline to pick a message. */
    @Volatile
    var lastFailure: CloudFailure? = null
        private set

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    // ─────────────────────────────────────────────────────────
    // AUDIO TRANSCRIPTION — Gemini
    // ─────────────────────────────────────────────────────────

    /**
     * Transcribes a WAV audio file using the Gemini audio API.
     * Handles English, Hindi and mixed speech; Hindi comes out in Roman script.
     * Uses the fallback model chain from [CloudModelCatalog.GEMINI_FALLBACK_CHAIN].
     *
     * @param wavFile  WAV file to transcribe
     * @param model    Starting Gemini model (falls back automatically on failure)
     * @return Transcribed text, or null if all models fail
     */
    suspend fun transcribeWithGemini(
        wavFile: File,
        model: String = CloudModelCatalog.DEFAULT_GEMINI_MODEL
    ): String? = withContext(Dispatchers.IO) {
        lastFailure = null
        val apiKey = securityManager.getGoogleApiKey()
        if (apiKey.isNullOrBlank()) {
            Log.w(TAG, "Google API Key missing — cannot transcribe with Gemini.")
            return@withContext null
        }

        val audioBytes = try {
            wavFile.readBytes()
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read WAV file", e)
            return@withContext null
        }

        if (audioBytes.size < 100) {
            Log.i(TAG, "Audio file too small (${audioBytes.size} bytes) — likely silence.")
            return@withContext "[Silence]"
        }

        val mimeType = when (wavFile.extension.lowercase()) {
            "m4a", "mp4" -> "audio/mp4"
            "aac" -> "audio/aac"
            "ogg" -> "audio/ogg"
            "mp3" -> "audio/mp3"
            else -> "audio/wav"
        }

        val durationMs = try {
            val mmr = android.media.MediaMetadataRetriever()
            mmr.setDataSource(wavFile.absolutePath)
            val durStr = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            mmr.release()
            durStr?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        }

        val estimatedSeconds = if (wavFile.extension.equals("wav", ignoreCase = true)) {
            maxOf(1, (audioBytes.size / 32000))
        } else {
            maxOf(1, (audioBytes.size / 4000))
        }
        val durationSeconds = if (durationMs > 0) maxOf(1, (durationMs / 1000).toInt()) else estimatedSeconds
        val dynamicMaxTokens = (durationSeconds * 8 + 40).coerceIn(48, 1024)

        val systemPrompt = GeminiSystemPrompts.TRANSCRIBE
        val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

        val chain = mutableListOf(model)
        CloudModelCatalog.GEMINI_FALLBACK_CHAIN.forEach { if (it !in chain) chain.add(it) }

        var lastError: Exception? = null

        for (currentModel in chain) {
            Log.i(TAG, "Attempting Gemini transcription with model: $currentModel (size=${audioBytes.size}B, dur=${durationSeconds}s, maxTokens=$dynamicMaxTokens, mime=$mimeType)")
            try {
                val payload = JSONObject().apply {
                    put("system_instruction", JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", systemPrompt) })
                        })
                    })
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("inline_data", JSONObject().apply {
                                        put("mime_type", mimeType)
                                        put("data", base64Audio)
                                    })
                                })
                                put(JSONObject().apply { put("text", "Transcribe the audio.") })
                            })
                        })
                    })
                    put("generationConfig", JSONObject().apply {
                        put("temperature", 0.2)
                        put("maxOutputTokens", dynamicMaxTokens)
                        // Disable thinking budget on standard Flash models to eliminate 2-4s reasoning lag
                        if (!currentModel.contains("lite")) {
                            put("thinkingConfig", JSONObject().apply {
                                put("thinkingBudget", 0)
                            })
                        }
                    })
                }

                // Key goes only in the header, never the URL (URLs end up in logs and proxies).
                val url = "$GEMINI_BASE_URL/$currentModel:generateContent"
                val request = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", apiKey)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val result = client.newCall(request).execute().use { response ->
                    val code = response.code
                    if (!response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        Log.w(TAG, "Gemini $currentModel returned HTTP $code: $body")
                        when (CloudErrors.classifyGemini(code, body)) {
                            CloudFailure.QUOTA -> throw QuotaExhaustedException("Gemini quota exhausted on $currentModel")
                            // Same key for every model, so there's no point trying the next one.
                            CloudFailure.KEY_REJECTED -> throw KeyRejectedException()
                            else -> lastFailure = CloudFailure.OTHER
                        }
                        return@use null
                    }
                    extractGeminiText(response.body?.string())
                }

                if (!result.isNullOrBlank()) {
                    Log.i(TAG, "Gemini $currentModel transcription OK (${result.length} chars)")
                    return@withContext result
                } else {
                    Log.w(TAG, "Gemini $currentModel returned empty text, trying next model.")
                }

            } catch (qe: QuotaExhaustedException) {
                Log.e(TAG, "Gemini quota exhausted: ${qe.message}")
                lastFailure = CloudFailure.QUOTA
                return@withContext null
            } catch (ke: KeyRejectedException) {
                Log.e(TAG, "Gemini rejected the API key.")
                lastFailure = CloudFailure.KEY_REJECTED
                return@withContext null
            } catch (e: IOException) {
                Log.e(TAG, "Gemini $currentModel network error: ${e.javaClass.simpleName}")
                lastFailure = CloudFailure.NETWORK
                lastError = e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini $currentModel transcription exception: ${e.javaClass.simpleName}")
                lastFailure = CloudFailure.OTHER
                lastError = e
            }
        }

        Log.e(TAG, "All Gemini models failed for transcription.", lastError)
        null
    }

    // ─────────────────────────────────────────────────────────
    // KEY CHECK — a tiny request right after a key is saved
    // ─────────────────────────────────────────────────────────

    /** Lists one Gemini model with [key]: 200 means the key works. No audio is sent. */
    suspend fun checkGeminiKey(key: String): KeyCheck = checkKey(
        Request.Builder()
            .url("$GEMINI_BASE_URL?pageSize=1")
            .header("x-goog-api-key", key)
            .get()
            .build()
    ) { code, body -> CloudErrors.classifyGemini(code, body) == CloudFailure.KEY_REJECTED || code == 400 }

    private suspend fun checkKey(request: Request, isRejected: (Int, String) -> Boolean): KeyCheck =
        withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful -> KeyCheck.VALID
                        isRejected(response.code, response.body?.string() ?: "") -> KeyCheck.REJECTED
                        else -> KeyCheck.UNREACHABLE
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Key check couldn't reach the provider: ${e.javaClass.simpleName}")
                KeyCheck.UNREACHABLE
            }
        }

    // ─────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────

    private fun extractGeminiText(responseBody: String?): String? {
        if (responseBody.isNullOrBlank()) return null
        return try {
            val json = JSONObject(responseBody)
            val candidates = json.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            val texts = (0 until parts.length()).mapNotNull { i ->
                val part = parts.getJSONObject(i)
                if (part.optBoolean("thought", false)) null
                else part.optString("text", "").takeIf { it.isNotBlank() }
            }
            texts.joinToString(" ").trim().takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract Gemini text from response", e)
            null
        }
    }

    private class QuotaExhaustedException(message: String) : Exception(message)
    private class KeyRejectedException : Exception()
}
