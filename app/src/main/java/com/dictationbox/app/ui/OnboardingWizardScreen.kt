package com.dictationbox.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.dictationbox.app.ui.theme.AccentGradientEnd
import com.dictationbox.app.ui.theme.AccentGradientStart
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.GlassBackdrop
import com.dictationbox.app.ui.theme.StatusSuccess
import com.dictationbox.app.ui.theme.StatusWarning
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.SurfaceDark
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.TileEnglish
import com.dictationbox.app.ui.theme.TileHinglish
import com.dictationbox.app.utils.PermissionUtils

private val AUTO_PASTE = com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE
private val STEP_COUNT = if (AUTO_PASTE) 3 else 2

@Composable
fun OnboardingWizardScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentStep by remember { mutableIntStateOf(1) } // 1: Mic, 2: Overlay, 3: Accessibility, 4: Summary

    var isMicGranted by remember { mutableStateOf(PermissionUtils.hasAudioPermission(context)) }
    var isOverlayGranted by remember { mutableStateOf(PermissionUtils.hasOverlayPermission(context)) }
    var isAccessibilityGranted by remember { mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context)) }
    var isNotificationGranted by remember { mutableStateOf(PermissionUtils.hasNotificationPermission(context)) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isMicGranted = granted
        if (granted && currentStep == 1) {
            currentStep = 2
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isMicGranted = PermissionUtils.hasAudioPermission(context)
                isOverlayGranted = PermissionUtils.hasOverlayPermission(context)
                isAccessibilityGranted = PermissionUtils.isAccessibilityServiceEnabled(context)
                isNotificationGranted = PermissionUtils.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GlassBackdrop)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Progress Stepper Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (step in (if (AUTO_PASTE) 1..4 else listOf(1, 2, 4))) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (step <= currentStep) AccentGradientStart else SurfaceCard
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        AnimatedContent(
            targetState = currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_step"
        ) { step ->
            when (step) {
                1 -> StepMicrophone(
                    isGranted = isMicGranted,
                    onRequestPermission = {
                        micLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    },
                    onNext = { currentStep = 2 }
                )
                2 -> StepOverlay(
                    isGranted = isOverlayGranted,
                    onRequestPermission = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    // play build has no accessibility service: go straight to the summary.
                    onSkip = { currentStep = if (AUTO_PASTE) 3 else 4 },
                    onNext = { currentStep = if (AUTO_PASTE) 3 else 4 }
                )
                3 -> StepAccessibility(
                    isGranted = isAccessibilityGranted,
                    onRequestPermission = {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        context.startActivity(intent)
                    },
                    onSkip = { currentStep = 4 },
                    onNext = { currentStep = 4 }
                )
                4 -> StepSummary(
                    isMicGranted = isMicGranted,
                    isOverlayGranted = isOverlayGranted,
                    isAccessibilityGranted = isAccessibilityGranted,
                    onFinish = onFinish
                )
            }
        }
    }
}

// ── Step 1: Microphone (Mandatory) ───────────────────────────────────────────

@Composable
private fun StepMicrophone(
    isGranted: Boolean,
    onRequestPermission: () -> Unit,
    onNext: () -> Unit
) {
    OnboardingCard(
        badgeText = "STEP 1 OF $STEP_COUNT • REQUIRED",
        badgeColor = AccentGradientStart,
        icon = Icons.Default.Mic,
        iconTint = TileHinglish,
        title = "Microphone Access",
        subtitle = "Core requirement for speech-to-text dictation.",
        description = "DictationBox turns your voice into text, in English or Romanized Hinglish, with no language to choose. Audio is strictly captured only while you tap the mic button."
    ) {
        BulletItem(
            title = "Zero background listening",
            description = "Microphone activates strictly on your tap and turns off immediately."
        )
        BulletItem(
            title = "Where your voice goes",
            description = "The recording is sent over HTTPS to Google Gemini, using your own API key, only to turn it into text."
        )
        BulletItem(
            title = "Deleted after use",
            description = "The recording is deleted once transcribed. If it fails, it's kept on this phone for retry, for up to 14 days. Your text history stays on this phone."
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (!isGranted) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
            ) {
                Icon(imageVector = Icons.Default.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Microphone Access", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Microphone Ready • Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

// ── Step 2: Display Over Apps (Optional) ─────────────────────────────────────

@Composable
private fun StepOverlay(
    isGranted: Boolean,
    onRequestPermission: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    OnboardingCard(
        badgeText = "STEP 2 OF $STEP_COUNT • OPTIONAL FEATURE",
        badgeColor = TileEnglish,
        icon = Icons.Default.Layers,
        iconTint = TileEnglish,
        title = "Floating Mic Bubble",
        subtitle = "Dictate over any app without switching screens.",
        description = "Enables a compact, draggable microphone bubble that stays on your screen over WhatsApp, Notes, Slack, or Browser."
    ) {
        BulletItem(
            title = "What this brings",
            description = "1-tap dictation inside your favorite messaging and writing apps."
        )
        BulletItem(
            title = "What it can see",
            description = "Only its own mic bubble is drawn over other apps. It doesn't read what's on your screen."
        )
        BulletItem(
            title = "If you skip this",
            description = "DictationBox remains fully functional! You can dictate directly inside the app or use the notification bar trigger."
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (!isGranted) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TileEnglish)
            ) {
                Icon(imageVector = Icons.Default.Layers, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enable Floating Bubble", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Skip for now (Use In-App & Notification)",
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        } else {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Floating Bubble Active • Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

// ── Step 3: Accessibility Service (Optional) ────────────────────────────────

@Composable
private fun StepAccessibility(
    isGranted: Boolean,
    onRequestPermission: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    OnboardingCard(
        badgeText = "STEP 3 OF 3 • OPTIONAL FEATURE",
        badgeColor = StatusSuccess,
        icon = Icons.Default.Keyboard,
        iconTint = StatusSuccess,
        title = "Instant Auto-Typing",
        subtitle = "Automatically types words right into your active cursor.",
        description = "Allows DictationBox to insert text directly into whatever text box you are currently typing in across other apps."
    ) {
        BulletItem(
            title = "What this brings",
            description = "Hands-free insertion: speak, and words appear directly in the field."
        )
        BulletItem(
            title = "If you skip this (Clipboard Mode)",
            description = "DictationBox automatically switches to Clipboard Mode: every recognized sentence is instantly copied to your clipboard so you just tap Paste."
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (!isGranted) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Enable Auto-Typing", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Use Clipboard Mode (Recommended)",
                    color = AccentGradientStart,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        } else {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Auto-Typing Active • Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

// ── Step 4: Summary ──────────────────────────────────────────────────────────

@Composable
private fun StepSummary(
    isMicGranted: Boolean,
    isOverlayGranted: Boolean,
    isAccessibilityGranted: Boolean,
    onFinish: () -> Unit
) {
    OnboardingCard(
        badgeText = "ALL SET • READY TO USE",
        badgeColor = StatusSuccess,
        icon = Icons.Default.RocketLaunch,
        iconTint = AccentGradientStart,
        title = "You're All Set!",
        subtitle = "DictationBox is tailored to your preferences.",
        description = "Here is a summary of your setup. You can adjust any of these triggers anytime in Settings."
    ) {
        SummaryStatusRow(
            title = "Microphone",
            status = if (isMicGranted) "Ready (Verbatim Dictation)" else "Requires Grant",
            isOk = isMicGranted,
            icon = Icons.Default.Mic
        )
        Spacer(modifier = Modifier.height(10.dp))
        SummaryStatusRow(
            title = "Trigger Style",
            status = if (isOverlayGranted) "Floating Bubble Active" else "In-App & Notification Trigger",
            isOk = true,
            icon = if (isOverlayGranted) Icons.Default.Layers else Icons.Default.Notifications
        )
        Spacer(modifier = Modifier.height(10.dp))
        SummaryStatusRow(
            title = "Text Output",
            status = if (isAccessibilityGranted) "Instant Auto-Typing" else "Auto-Copy to Clipboard",
            isOk = true,
            icon = if (isAccessibilityGranted) Icons.Default.Keyboard else Icons.Default.ContentCopy
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
        ) {
            Text("Start Dictating 🚀", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

// ── Shared UI Helpers ────────────────────────────────────────────────────────

@Composable
private fun OnboardingCard(
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Icon Glow
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentGradientStart,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = description,
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 20.dp)
            )

            content()
        }
    }
}

@Composable
private fun BulletItem(title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(AccentGradientStart)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun SummaryStatusRow(
    title: String,
    status: String,
    isOk: Boolean,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isOk) StatusSuccess.copy(alpha = 0.15f) else StatusWarning.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isOk) StatusSuccess else StatusWarning,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = status,
                fontSize = 12.sp,
                color = if (isOk) StatusSuccess else StatusWarning,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
