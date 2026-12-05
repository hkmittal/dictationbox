package com.dictationbox.app.model

enum class FormattingProvider(val id: String, val displayName: String, val subtitle: String) {
    NONE("none", "None (Direct Output)", "No formatting layer applied.");

    companion object {
        fun fromId(id: String?): FormattingProvider {
            return NONE
        }
    }
}

object CloudModelCatalog {
    /** Primary Gemini models for audio transcription (gemini-3.5-flash-lite is the ultra-fast PWA model). */
    val GEMINI_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash"
    )
    const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"

    /** Fallback chain for Gemini audio transcription (prioritizes low-latency lite). */
    val GEMINI_FALLBACK_CHAIN = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash"
    )

}

/** System prompt for Gemini transcription. One mode covers English, Hindi and mixed speech. */
object GeminiSystemPrompts {
    /** Built on the Hinglish PWA's proven system instruction. */
    const val TRANSCRIBE =
        "The speaker may use English, Hindi or a mix of both. " +
        "Transcribe this audio verbatim into natural Romanized Hinglish using ONLY the Latin/English alphabet. " +
        "Write English words as normal English. " +
        "Never output Devanagari script. Do not translate Hindi words into English; write Hindi words phonetically " +
        "in Roman script exactly as spoken (e.g., 'Yaar kal subah client call hai, presentation update kar dena'). " +
        "Fix minor stutters and add clean punctuation. If the audio is silent, return '[Silence]'."
}
