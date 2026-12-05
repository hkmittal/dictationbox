package com.dictationbox.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.SurfaceDark
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary

const val GEMINI_KEY_URL = "https://aistudio.google.com/apikey"

/** Shown until a Gemini key is saved: how to get a free key in about a minute. */
@Composable
fun GeminiKeyGuide(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .padding(14.dp)
    ) {
        Text("No key yet? It's free.", fontWeight = FontWeight.Bold, color = TextPrimary)
        listOf(
            "1. Open Google AI Studio and sign in with your Google account.",
            "2. Tap \"Create API key\" and copy it.",
            "3. Paste it below and tap Save."
        ).forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.padding(top = 4.dp))
        }
        Text(
            "The free tier is enough for everyday dictation. The key stays encrypted on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(top = 6.dp)
        )
        Button(
            onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GEMINI_KEY_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.padding(top = 10.dp)
        ) { Text("Get a free key") }
    }
}
