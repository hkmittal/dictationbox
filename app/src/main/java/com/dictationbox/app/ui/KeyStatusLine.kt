package com.dictationbox.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dictationbox.app.cloud.KeyCheck
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.StatusError
import com.dictationbox.app.ui.theme.StatusSuccess
import com.dictationbox.app.ui.theme.TextSecondary

/** Under a saved key: "Saved: AQ.…x7Kp · 53 chars", the last check's result, and a Test key button. */
@Composable
fun KeyStatusLine(status: KeyStatus, provider: String, onTest: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            status.masked?.let {
                Text("Saved: $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            val (text, color) = when {
                status.checking -> "Checking with $provider…" to TextSecondary
                status.check == KeyCheck.VALID -> "Key works ✓" to StatusSuccess
                status.check == KeyCheck.REJECTED -> "$provider rejected this key. Copy it again and paste the whole key." to StatusError
                status.check == KeyCheck.UNREACHABLE -> "Couldn't reach $provider to check. Try again when online." to TextSecondary
                else -> null to TextSecondary
            }
            text?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(top = 2.dp)) }
        }
        TextButton(onClick = onTest, enabled = !status.checking) { Text("Test key", color = AccentPrimary) }
    }
}
