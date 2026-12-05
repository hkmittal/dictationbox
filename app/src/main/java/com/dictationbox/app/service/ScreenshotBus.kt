package com.dictationbox.app.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * In-process channel from [FloatingWindowService] to the accessibility service (github flavor),
 * which takes the screenshot with Android's own screenshot action. Dropped if the service is off.
 */
object ScreenshotBus {
    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = _requests.asSharedFlow()

    fun request(): Boolean = _requests.tryEmit(Unit)
}
