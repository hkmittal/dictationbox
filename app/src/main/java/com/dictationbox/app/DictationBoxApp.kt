package com.dictationbox.app

import android.app.Application
import android.util.Log
import kotlinx.coroutines.launch

class DictationBoxApp : Application() {

    companion object {
        private const val TAG = "DictationBoxApp"
    }

    override fun onCreate() {
        super.onCreate()

        // Voice recordings are deleted after each transcription; this clears any left by a crash.
        com.dictationbox.app.pipeline.DictationPipeline.deleteLeftoverRecordings(this)
        // Saved failed recordings expire after 14 days.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            runCatching { com.dictationbox.app.pipeline.FailedRecordingStore(this@DictationBoxApp).prune() }
        }

        // Google sign-in and purchases (play flavor only; a no-op in the github flavor).
        com.dictationbox.app.flavor.FlavorServices.onAppCreate(this)
    }
}
