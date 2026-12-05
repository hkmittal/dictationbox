package com.dictationbox.app.cloud

/** Why a cloud transcription failed, so the user gets a message they can act on. */
enum class CloudFailure { KEY_REJECTED, QUOTA, NETWORK, OTHER }

/** Result of checking a key with a tiny request right after it's saved. */
enum class KeyCheck { VALID, REJECTED, UNREACHABLE }

/** Classifies provider error responses. Kept free of Android so it can be unit-tested. */
object CloudErrors {

    /** Gemini: a bad key is HTTP 400 API_KEY_INVALID, or 401/403 for a missing or blocked key. */
    fun classifyGemini(httpCode: Int, body: String): CloudFailure = when {
        httpCode == 429 -> CloudFailure.QUOTA
        httpCode == 401 || httpCode == 403 -> CloudFailure.KEY_REJECTED
        httpCode == 400 && ("API_KEY_INVALID" in body || "API key not valid" in body) -> CloudFailure.KEY_REJECTED
        else -> CloudFailure.OTHER
    }
}
