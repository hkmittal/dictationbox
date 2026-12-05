package com.dictationbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dictationbox.app.data.local.FailedRecording
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.StatusWarning
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.glassBorder
import java.text.DateFormat
import java.util.Date

/** "Needs retry" list shown at the top of History: recordings whose transcription failed. */
@Composable
fun FailedRecordingsSection(
    items: List<FailedRecording>,
    retryingIds: Set<Long>,
    onRetry: (FailedRecording) -> Unit,
    onRetryAll: () -> Unit,
    onDelete: (FailedRecording) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "NEEDS RETRY · ${items.size}",
                style = MaterialTheme.typography.labelLarge,
                color = StatusWarning
            )
            if (items.size > 1) {
                Button(
                    onClick = onRetryAll,
                    enabled = retryingIds.isEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    shape = RoundedCornerShape(50)
                ) { Text("Retry all", fontSize = 12.sp) }
            }
        }
        Text(
            text = "These recordings couldn't be transcribed. They stay on this phone until retried, deleted, or 14 days pass.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
        )
        items.forEach { rec ->
            val busy = rec.id in retryingIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceCard)
                    .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(rec.timestamp)),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Tried ${rec.attempts}×",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = rec.lastError.removeSuffix(com.dictationbox.app.pipeline.DictationPipeline.MSG_SAVED_SUFFIX),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(22.dp), strokeWidth = 2.dp, color = AccentPrimary)
                } else {
                    IconButton(onClick = { onRetry(rec) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = AccentPrimary)
                    }
                    IconButton(onClick = { onDelete(rec) }) {
                        Icon(Icons.Default.Close, contentDescription = "Delete recording", tint = TextSecondary)
                    }
                }
            }
        }
        Spacer(Modifier.width(0.dp))
    }
}
