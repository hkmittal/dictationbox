package com.dictationbox.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dictationbox.app.MainActivity
import com.dictationbox.app.R
import com.dictationbox.app.audio.AudioRecorder
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.pipeline.DictationPipeline
import com.dictationbox.app.pipeline.DictationResult
import com.dictationbox.app.ui.components.FloatingBubbleState
import com.dictationbox.app.ui.components.FloatingMicButton
import com.dictationbox.app.ui.theme.DictationBoxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class FloatingWindowService : LifecycleService(), SavedStateRegistryOwner {

    companion object {
        const val ACTION_START = "com.dictationbox.START_FLOATING_WINDOW"
        const val ACTION_STOP = "com.dictationbox.STOP_FLOATING_WINDOW"
        const val ACTION_TOGGLE_RECORDING = "com.dictationbox.TOGGLE_RECORDING"
        private const val CHANNEL_ID = "dictationbox_service_channel"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "FloatingWindowService"

        private val _isRunningFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isRunningFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _isRunningFlow

        fun isRunning(): Boolean = _isRunningFlow.value

        fun startService(context: Context) {
            val intent = Intent(context, FloatingWindowService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, FloatingWindowService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null
    private lateinit var layoutParams: WindowManager.LayoutParams

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var audioRecorder: AudioRecorder
    private lateinit var preferencesRepo: UserPreferencesRepository
    private lateinit var pipeline: DictationPipeline

    // Floating UI state machine
    private var bubbleState by mutableStateOf<FloatingBubbleState>(FloatingBubbleState.Idle)

    override fun onCreate() {
        savedStateRegistryController.performRestore(null)
        super.onCreate()
        _isRunningFlow.value = true
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        audioRecorder = AudioRecorder(applicationContext)
        preferencesRepo = UserPreferencesRepository(applicationContext)
        pipeline = DictationPipeline(applicationContext)

        createNotificationChannel()
        startAsForeground(bubbleState)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                _isRunningFlow.value = false
                stopActiveRecordingIfNeeded()
                removeOverlayView()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_TOGGLE_RECORDING -> {
                handleBubbleClick()
            }
            else -> {
                _isRunningFlow.value = true
                if (composeView == null && com.dictationbox.app.utils.PermissionUtils.hasOverlayPermission(this)) {
                    showOverlayView()
                }
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notification_channel_name)
            val descriptionText = getString(R.string.notification_channel_desc)
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setShowBadge(false)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(state: FloatingBubbleState): Notification {
        val appIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            appIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, FloatingWindowService::class.java).apply {
            action = ACTION_TOGGLE_RECORDING
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingWindowService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        when (state) {
            is FloatingBubbleState.Recording -> {
                builder.setContentTitle("DictationBox (Recording...)")
                    .setContentText("Speaking... Tap to stop & transcribe")
                    .addAction(android.R.drawable.ic_media_pause, "⏹ Stop & Transcribe", togglePendingIntent)
            }
            is FloatingBubbleState.Processing -> {
                builder.setContentTitle("DictationBox (Transcribing...)")
                    .setContentText("Converting audio to text with Gemini...")
            }
            is FloatingBubbleState.Idle, is FloatingBubbleState.Notice -> {
                builder.setContentTitle(getString(R.string.notification_title))
                    .setContentText("Tap 'Dictate' to start speaking anywhere")
                    .addAction(android.R.drawable.ic_btn_speak_now, "▶ Dictate", togglePendingIntent)
                    .addAction(android.R.drawable.ic_menu_close_clear_cancel, "✕ Stop", stopPendingIntent)
            }
        }

        return builder.build()
    }

    private fun startAsForeground(state: FloatingBubbleState) {
        val notification = buildNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(state: FloatingBubbleState) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun showOverlayView() {
        if (!com.dictationbox.app.utils.PermissionUtils.hasOverlayPermission(this)) {
            Log.i(TAG, "Overlay permission not granted — running in notification/background trigger mode.")
            return
        }
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        val currentParams = layoutParams
        val view = ComposeView(this)
        view.apply {
            setViewTreeLifecycleOwner(this@FloatingWindowService)
            setViewTreeSavedStateRegistryOwner(this@FloatingWindowService)
            setContent {
                val doubleTapScreenshot by preferencesRepo.doubleTapScreenshot.collectAsState(initial = false)

                val configuration = LocalConfiguration.current
                val density = LocalDensity.current
                val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }

                val scope = rememberCoroutineScope()
                val animX = remember { Animatable(currentParams.x.toFloat()) }
                var currentX by remember { mutableFloatStateOf(currentParams.x.toFloat()) }
                var currentY by remember { mutableFloatStateOf(currentParams.y.toFloat()) }
                // The pill changes width when it starts recording. Docked on the right, the window is
                // anchored to the right edge (Gravity.END) so it grows inwards instead of off the screen.
                var dockedRight by remember { mutableStateOf(false) }

                fun moveTo(x: Int, gravity: Int = Gravity.TOP or Gravity.START) {
                    currentParams.gravity = gravity
                    currentParams.x = x
                    currentParams.y = currentY.toInt()
                    try {
                        windowManager?.updateViewLayout(view, currentParams)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed updating overlay layout", e)
                    }
                }

                DictationBoxTheme {
                    FloatingMicButton(
                        state = bubbleState,
                        pipelineBadgeText = "Gemini API",
                        onTap = {
                            handleBubbleClick()
                        },
                        onDoubleTap = if (com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE && doubleTapScreenshot) {
                            { takeScreenshot() }
                        } else null,
                        onDragDelta = { dx, dy ->
                            if (dockedRight) {
                                dockedRight = false
                                currentX = (screenWidthPx - view.width).coerceAtLeast(0f)
                            }
                            scope.launch { animX.stop() }
                            currentX += dx
                            currentY += dy
                            moveTo(currentX.toInt())
                        },
                        onDragEnd = {
                            val maxX = (screenWidthPx - view.width).coerceAtLeast(0f)
                            val toRight = currentX + view.width / 2f >= screenWidthPx / 2f

                            scope.launch {
                                animX.snapTo(currentX)
                                animX.animateTo(
                                    targetValue = if (toRight) maxX else 0f, // snap to the nearer edge
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessLow
                                    )
                                ) {
                                    currentX = value
                                    moveTo(value.toInt())
                                }
                                if (toRight) {
                                    dockedRight = true
                                    moveTo(0, Gravity.TOP or Gravity.END)
                                }
                            }
                        }
                    )
                }
            }
        }

        // The idle pill is narrow enough to sit wholly inside the back-swipe zone at the screen edge.
        // Claim its own area, or dragging it away from the edge goes "back" in the app underneath.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            view.addOnLayoutChangeListener { v, left, top, right, bottom, _, _, _, _ ->
                v.systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, right - left, bottom - top))
            }
        }

        try {
            windowManager?.addView(view, layoutParams)
            composeView = view
            Log.d(TAG, "Floating Compose Overlay view added to WindowManager.")
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay view to WindowManager", e)
        }
    }

    /**
     * Double tap (github flavor, when switched on): hide the bubble so it isn't in the picture, ask the
     * accessibility service for a screenshot, then bring the bubble back.
     */
    private fun takeScreenshot() {
        if (bubbleState !is FloatingBubbleState.Idle && bubbleState !is FloatingBubbleState.Notice) return
        lifecycleScope.launch {
            if (!com.dictationbox.app.utils.PermissionUtils.isAccessibilityServiceEnabled(this@FloatingWindowService)) {
                showNotice("Needs service", isError = true,
                    detail = "Turn on the DictationBox accessibility service to take screenshots.")
                return@launch
            }
            composeView?.visibility = android.view.View.INVISIBLE
            kotlinx.coroutines.delay(250)
            ScreenshotBus.request()
            kotlinx.coroutines.delay(1200)
            composeView?.visibility = android.view.View.VISIBLE
        }
    }

    private fun handleBubbleClick() {
        when (bubbleState) {
            is FloatingBubbleState.Idle, is FloatingBubbleState.Notice -> {
                lifecycleScope.launch {
                    val preferBluetooth = preferencesRepo.preferBluetoothMic.first()
                    val success = audioRecorder.startRecording(preferBluetooth = preferBluetooth)
                    if (success) {
                        bubbleState = FloatingBubbleState.Recording
                        updateNotification(bubbleState)
                        Log.d(TAG, "Compressed AAC audio recording started (preferBluetooth=$preferBluetooth).")
                    } else {
                        Log.e(TAG, "Failed to start compressed audio recording.")
                    }
                }
            }
            is FloatingBubbleState.Recording -> {
                val recordedFilePath = audioRecorder.stopRecording()
                bubbleState = FloatingBubbleState.Processing
                updateNotification(bubbleState)

                if (recordedFilePath != null) {
                    Log.i(TAG, "Audio recording completed: $recordedFilePath. Beginning transcription pipeline...")
                    processAndTranscribe(recordedFilePath)
                } else {
                    Log.w(TAG, "No valid audio file recorded.")
                    bubbleState = FloatingBubbleState.Idle
                    updateNotification(bubbleState)
                }
            }
            is FloatingBubbleState.Processing -> {
                Log.d(TAG, "Ignoring tap while processing audio...")
            }
        }
    }

    private fun processAndTranscribe(audioFilePath: String) {
        lifecycleScope.launch(Dispatchers.Default) {
            try {
                when (val result = pipeline.transcribe(File(audioFilePath))) {
                    is DictationResult.Success -> deliver(result.text)
                    DictationResult.NoSpeech -> showNotice("No speech", isError = false, detail = "No speech detected")
                    is DictationResult.Failed -> showNotice(result.shortLabel, isError = true, detail = result.message)
                }
            } finally {
                withContext(Dispatchers.Main) {
                    if (bubbleState is FloatingBubbleState.Processing) {
                        bubbleState = FloatingBubbleState.Idle
                        updateNotification(bubbleState)
                    }
                }
            }
        }
    }

    /**
     * Every dictation goes to the clipboard, so it can be pasted again later. When auto-paste is on
     * (github flavor, accessibility service enabled) it is also typed at the cursor.
     */
    private suspend fun deliver(text: String) {
        val autoTypeOn = preferencesRepo.autoPaste.first() &&
            com.dictationbox.app.utils.PermissionUtils.isAccessibilityServiceEnabled(this@FloatingWindowService)
        copyToSystemClipboard(text)
        if (autoTypeOn) InjectionBus.send(InjectionRequest(text))
        else showToast("Copied to clipboard")
    }

    private fun copyToSystemClipboard(text: String) {
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null && text.isNotBlank()) {
                val clip = ClipData.newPlainText("DictationBox", text)
                clipboard.setPrimaryClip(clip)
                Log.i(TAG, "Copied transcription to clipboard.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy text to clipboard", e)
        }
    }

    /**
     * Shows a short result on the pill for a few seconds, plus the full [detail] as a toast.
     * The pill is the reliable channel: Android hides toasts from background apps whose notifications are off.
     */
    private suspend fun showNotice(label: String, isError: Boolean, detail: String) {
        val notice = FloatingBubbleState.Notice(label, isError)
        withContext(Dispatchers.Main) {
            bubbleState = notice
            updateNotification(bubbleState)
        }
        showToast(detail)
        lifecycleScope.launch(Dispatchers.Main) {
            kotlinx.coroutines.delay(2500)
            if (bubbleState == notice) {
                bubbleState = FloatingBubbleState.Idle
                updateNotification(bubbleState)
            }
        }
    }

    /** User-facing status/error message. Never typed into the user's text field. */
    private suspend fun showToast(message: String) {
        withContext(Dispatchers.Main) {
            android.widget.Toast.makeText(applicationContext, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun stopActiveRecordingIfNeeded() {
        if (bubbleState is FloatingBubbleState.Recording) {
            val path = audioRecorder.stopRecording()
            bubbleState = FloatingBubbleState.Idle
            if (path != null) {
                Log.i(TAG, "Service stopped. Final audio recording saved at: $path")
            }
        }
    }

    private fun removeOverlayView() {
        composeView?.let { view ->
            try {
                windowManager?.removeView(view)
                Log.d(TAG, "Floating Compose Overlay view removed.")
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay view", e)
            }
        }
        composeView = null
    }

    override fun onDestroy() {
        _isRunningFlow.value = false
        stopActiveRecordingIfNeeded()
        removeOverlayView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
}
