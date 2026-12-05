package com.dictationbox.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.StatusSuccess
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.glassBorder
import com.dictationbox.app.utils.PermissionUtils
import kotlinx.coroutines.launch

/**
 * github flavor only: the "Auto-paste into text box" switch. Typing needs the DictationBox
 * accessibility service; with the switch off (or the service off) text goes to the clipboard.
 */
@Composable
fun AutoPasteCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { UserPreferencesRepository(context) }
    val autoPaste by prefs.autoPaste.collectAsState(initial = true)
    var serviceOn by remember { mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) serviceOn = PermissionUtils.isAccessibilityServiceEnabled(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = glassBorder
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-paste into text box", fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = "Types your dictation where your cursor is. It's always copied to the clipboard too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = autoPaste,
                    onCheckedChange = { scope.launch { prefs.setAutoPaste(it) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentPrimary, uncheckedTrackColor = SurfaceCard)
                )
            }
            if (autoPaste) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (serviceOn) "Accessibility service is on." else "Needs the DictationBox accessibility service.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (serviceOn) StatusSuccess else TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (!serviceOn) {
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }) { Text("Turn on", color = AccentPrimary) }
                    }
                }
            }
        }
    }
}

/** github flavor only: "Double-tap bubble for screenshot" (off by default). */
@Composable
fun ScreenshotGestureCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { UserPreferencesRepository(context) }
    val enabled by prefs.doubleTapScreenshot.collectAsState(initial = false)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = glassBorder
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Double-tap bubble for screenshot", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = "Double-tap the floating bubble to take a screenshot (the bubble hides itself first). Single tap still dictates, a moment later. Uses the accessibility service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = { scope.launch { prefs.setDoubleTapScreenshot(it) } },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentPrimary, uncheckedTrackColor = SurfaceCard)
            )
        }
    }
}
