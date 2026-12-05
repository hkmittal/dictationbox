package com.dictationbox.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dictationbox.app.ui.theme.AccentGradientStart
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.glassBorder

/** Plain-language summary of where the user's voice and text go. Mirrors PRIVACY.md. */
@Composable
fun PrivacyCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = glassBorder
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = AccentGradientStart, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Your privacy", fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            Spacer(Modifier.padding(top = 8.dp))
            listOf(
                "Your recording is sent to Google Gemini, using your own API key, only to turn it into text.",
                "DictationBox has no servers of its own. We never see your audio or your text.",
                "The recording is deleted from your phone as soon as it's transcribed. If transcription fails, it's kept on this phone so you can retry from History, then deleted after a successful retry, when you delete it, or after 14 days.",
                "Your dictation history stays on this phone. You can clear it from the History tab."
            ).plus(
                if (com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE) listOf(
                    "Auto-paste (optional) uses Android Accessibility only to type your dictation where your cursor is. It reads the focused text box to place the text and doesn't store any screen content."
                ) else emptyList()
            ).forEach { line ->
                Text(
                    "•  $line",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
