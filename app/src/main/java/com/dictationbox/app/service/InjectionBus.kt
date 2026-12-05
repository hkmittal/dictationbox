package com.dictationbox.app.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** A finished transcription to type at the cursor of the focused field. */
data class InjectionRequest(val text: String)

/**
 * In-process channel from [FloatingWindowService] to [DictationAccessibilityService].
 *
 * Replaces the old system broadcast: both services run in the app's own process, so nothing
 * outside the app can send text to be typed or listen in on transcripts.
 * If the accessibility service isn't running, requests are dropped (the text is still on the clipboard).
 */
object InjectionBus {
    private val _requests = MutableSharedFlow<InjectionRequest>(extraBufferCapacity = 8)
    val requests: SharedFlow<InjectionRequest> = _requests.asSharedFlow()

    fun send(request: InjectionRequest): Boolean = _requests.tryEmit(request)
}
