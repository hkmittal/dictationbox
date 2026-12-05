package com.dictationbox.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dictationbox.app.audio.AudioRecorder
import com.dictationbox.app.pipeline.DictationPipeline
import com.dictationbox.app.pipeline.DictationResult
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.data.local.AppDatabase
import com.dictationbox.app.data.local.DictationHistory
import com.dictationbox.app.security.SecurityManager
import com.dictationbox.app.service.FloatingWindowService
import com.dictationbox.app.ui.theme.AccentGradientEnd
import com.dictationbox.app.ui.theme.AccentGradientStart
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.GlassBackdrop
import com.dictationbox.app.ui.theme.MicActiveGlow
import com.dictationbox.app.ui.theme.StatusSuccess
import com.dictationbox.app.ui.theme.StatusWarning
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.SurfaceDark
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.TileEnglish
import com.dictationbox.app.ui.theme.HeroFill
import com.dictationbox.app.ui.theme.HeroButton
import com.dictationbox.app.ui.theme.OnHero
import com.dictationbox.app.ui.theme.OnHeroMuted
import com.dictationbox.app.ui.theme.GlassRim
import com.dictationbox.app.ui.theme.SurfaceElevated
import com.dictationbox.app.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class InAppRecordState {
    IDLE,
    RECORDING,
    TRANSCRIBING
}

@Composable
fun HomeScreen(
    onNavigateToPermissions: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val prefsRepo = remember { UserPreferencesRepository(context) }
    val geminiModel by prefsRepo.geminiModel.collectAsState(initial = com.dictationbox.app.model.CloudModelCatalog.DEFAULT_GEMINI_MODEL)
    val preferBt by prefsRepo.preferBluetoothMic.collectAsState(initial = true)
    val autoPastePref by prefsRepo.autoPaste.collectAsState(initial = true)

    val isServiceRunning by FloatingWindowService.isRunningFlow.collectAsState()

    val db = remember { AppDatabase.getDatabase(context) }
    val recentHistory by db.dictationHistoryDao().getAllHistory().collectAsState(initial = emptyList())

    val audioRecorder = remember { AudioRecorder(context) }
    val pipeline = remember { DictationPipeline(context) }

    var hasMicPermission by remember { mutableStateOf(PermissionUtils.hasAudioPermission(context)) }
    var hasOverlayPermission by remember { mutableStateOf(PermissionUtils.hasOverlayPermission(context)) }
    var isAccessibilityEnabled by remember { mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context)) }

    var inAppStatus by remember { mutableStateOf(InAppRecordState.IDLE) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var latestTranscription by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            Toast.makeText(context, "Microphone access granted!", Toast.LENGTH_SHORT).show()
        }
    }

    // Refresh permission states on lifecycle resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = PermissionUtils.hasAudioPermission(context)
                hasOverlayPermission = PermissionUtils.hasOverlayPermission(context)
                isAccessibilityEnabled = PermissionUtils.isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Recording duration counter timer
    LaunchedEffect(inAppStatus) {
        if (inAppStatus == InAppRecordState.RECORDING) {
            recordingSeconds = 0
            while (inAppStatus == InAppRecordState.RECORDING) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GlassBackdrop)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        // ── Header: tracked serif wordmark + greeting ───────────────────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "DICTATIONBOX",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                letterSpacing = 6.sp
            )
            Text(
                text = "VOICE  ·  TEXT",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(26.dp))
        val greeting = remember {
            when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                in 5..11 -> "Good morning."
                in 12..16 -> "Good afternoon."
                in 17..20 -> "Good evening."
                else -> "Hello."
            }
        }
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Text(
            text = "What will you say today?",
            fontSize = 13.sp,
            color = TextSecondary,
            modifier = Modifier.padding(top = 2.dp, bottom = 20.dp)
        )

        // ── In-App Direct Recorder Tile ──────────────────────────────────
        InAppDirectRecorderTile(
            status = inAppStatus,
            seconds = recordingSeconds,
            hasMicPermission = hasMicPermission,
            onMicClick = {
                if (!hasMicPermission) {
                    micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    return@InAppDirectRecorderTile
                }

                when (inAppStatus) {
                    InAppRecordState.IDLE -> {
                        val started = audioRecorder.startRecording(preferBluetooth = preferBt)
                        if (started) {
                            inAppStatus = InAppRecordState.RECORDING
                        } else {
                            Toast.makeText(context, "Could not start audio recorder", Toast.LENGTH_SHORT).show()
                        }
                    }
                    InAppRecordState.RECORDING -> {
                        inAppStatus = InAppRecordState.TRANSCRIBING
                        val recordedPath = audioRecorder.stopRecording()

                        if (recordedPath == null) {
                            Toast.makeText(context, "Recording was too short", Toast.LENGTH_SHORT).show()
                            inAppStatus = InAppRecordState.IDLE
                            return@InAppDirectRecorderTile
                        }

                        scope.launch {
                            // Finish the dictation (transcribe, save to history, delete audio)
                            // even if the user leaves this screen while it's running.
                            val result = withContext(NonCancellable) {
                                pipeline.transcribe(File(recordedPath))
                            }
                            inAppStatus = InAppRecordState.IDLE
                            when (result) {
                                is DictationResult.Success -> {
                                    latestTranscription = result.text
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("DictationBox", result.text))
                                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                }
                                DictationResult.NoSpeech ->
                                    Toast.makeText(context, "No speech detected", Toast.LENGTH_SHORT).show()
                                is DictationResult.Failed ->
                                    Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    InAppRecordState.TRANSCRIBING -> {
                        // Busy transcribing
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(26.dp))

        // ── No language to choose: one mode hears both ───────────────────
        Text(
            text = "ENGLISH & HINGLISH, TOGETHER",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
        Text(
            text = "No need to pick a language. Speak English, Hindi or a mix.",
            fontSize = 13.sp,
            color = TextSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // ── Latest Transcription Card ────────────────────────────────────
        if (!latestTranscription.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusSuccess)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LATEST DICTATION • COPIED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusSuccess,
                                letterSpacing = 1.sp
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("DictationBox", latestTranscription ?: ""))
                                Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy text",
                                tint = AccentGradientStart,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = latestTranscription ?: "",
                        fontSize = 15.sp,
                        color = TextPrimary,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ── Trigger Options & Convenience Card ───────────────────────────
        Text(
            text = "TRIGGER OPTIONS & OUTPUT",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        TriggerOptionsCard(
            isServiceRunning = isServiceRunning,
            hasOverlayPermission = hasOverlayPermission,
            isAccessibilityEnabled = isAccessibilityEnabled && autoPastePref,
            onToggleFloatingService = {
                if (!hasOverlayPermission) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                    Toast.makeText(context, "Grant 'Display Over Apps' to show the floating bubble", Toast.LENGTH_LONG).show()
                    return@TriggerOptionsCard
                }

                if (isServiceRunning) {
                    FloatingWindowService.stopService(context)
                } else {
                    FloatingWindowService.startService(context)
                }
            },
            onNavigateToSetup = onNavigateToPermissions
        )

        Spacer(modifier = Modifier.height(28.dp))

        // ── Recent Dictations ────────────────────────────────────────────
        if (recentHistory.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "See all",
                    fontSize = 12.sp,
                    color = TileEnglish,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onNavigateToHistory() }
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(recentHistory.take(5)) { item ->
                    RecentDictationTile(
                        text = item.formattedText ?: item.rawText,
                        timestamp = item.timestamp,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("DictationBox", item.formattedText ?: item.rawText)
                            )
                            Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ── In-App Direct Recorder Tile ───────────────────────────────────────────────

@Composable
private fun InAppDirectRecorderTile(
    status: InAppRecordState,
    seconds: Int,
    hasMicPermission: Boolean,
    onMicClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "mic_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val isRecording = status == InAppRecordState.RECORDING
    val isTranscribing = status == InAppRecordState.TRANSCRIBING

    // Hero card: olive, text on the left, cream mic disc on the right.
    val heroColor = if (isRecording) MicActiveGlow else HeroFill
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(heroColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onMicClick
            )
            .padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val topLabel = when {
                    !hasMicPermission -> "PERMISSION NEEDED"
                    isRecording -> "RECORDING · 00:${if (seconds < 10) "0$seconds" else seconds}"
                    isTranscribing -> "TRANSCRIBING"
                    else -> "TAP TO DICTATE"
                }
                val headline = when {
                    !hasMicPermission -> "Allow the microphone."
                    isRecording -> "I'm listening."
                    isTranscribing -> "One moment."
                    else -> "Speak freely."
                }
                val cta = when {
                    !hasMicPermission -> "GRANT ACCESS"
                    isRecording -> "STOP"
                    isTranscribing -> "WORKING…"
                    else -> "START NOW"
                }
                Text(
                    text = topLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnHeroMuted
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnHero,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = "English or Hinglish · copies to clipboard",
                    fontSize = 12.sp,
                    color = OnHeroMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(HeroButton)
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = cta,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnHero
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        color = OnHero.copy(alpha = if (isRecording) 0.12f + pulseAlpha * 0.18f else 0.14f),
                        shape = CircleShape
                    )
            ) {
                if (isTranscribing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(34.dp),
                        color = OnHero,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Microphone",
                        tint = OnHero,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }
    }
}

// ── Trigger Options Card ──────────────────────────────────────────────────────

@Composable
private fun TriggerOptionsCard(
    isServiceRunning: Boolean,
    hasOverlayPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    onToggleFloatingService: () -> Unit,
    onNavigateToSetup: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Row 1: Floating Bubble Trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TileEnglish.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = TileEnglish,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Floating Bubble Trigger",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (hasOverlayPermission) "Dictate over WhatsApp, Notes, Browser" else "Optional: tap to enable over other apps",
                            fontSize = 11.sp,
                            color = if (hasOverlayPermission) TextSecondary else StatusWarning,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = isServiceRunning,
                    onCheckedChange = { onToggleFloatingService() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TileEnglish,
                        uncheckedTrackColor = SurfaceCard
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 2: Text Insertion Mode (Auto-Type vs Clipboard Mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .clickable { onNavigateToSetup() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StatusSuccess.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isAccessibilityEnabled) Icons.Default.Keyboard else Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isAccessibilityEnabled) "Auto-Typing Mode (Active)" else "Clipboard Mode (Active)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isAccessibilityEnabled) "Types at your cursor and copies to clipboard" else "Auto-copies text so you just tap Paste",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StatusSuccess.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isAccessibilityEnabled) "AUTO-TYPE" else "CLIPBOARD",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusSuccess
                    )
                }
            }
        }
    }
}

// ── Recent Dictation Tile ────────────────────────────────────────────────────

@Composable
private fun RecentDictationTile(
    text: String,
    timestamp: Long,
    onCopy: () -> Unit
) {
    val timeStr = remember(timestamp) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.format(Date(timestamp))
    }

    Card(
        modifier = Modifier
            .width(200.dp)
            .clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeStr,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy text",
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
