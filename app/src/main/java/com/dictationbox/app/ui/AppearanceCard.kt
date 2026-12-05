package com.dictationbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.AllPalettes
import com.dictationbox.app.ui.theme.AppPalette
import com.dictationbox.app.ui.theme.GlassRim
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.SurfaceElevated
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.glassBorder
import kotlinx.coroutines.launch

/** Pick the app's edition. Signature (green) is the default; all editions share the same layout. */
@Composable
fun AppearanceCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val repo = remember { UserPreferencesRepository(context) }
    val current by repo.appTheme.collectAsState(initial = com.dictationbox.app.ui.theme.ThemeCache.get(context))
    val scope = rememberCoroutineScope()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = glassBorder
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("THEME", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                "Signature is the default edition.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )
            // 2 x 2 grid: "Pink Signature" is too wide for four tiles in a row.
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AllPalettes.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { palette ->
                            ThemeOption(
                                palette = palette,
                                selected = palette.id == current,
                                onClick = { scope.launch { repo.setAppTheme(palette.id) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(palette: AppPalette, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) SurfaceElevated else SurfaceCard)
            .border(1.dp, if (selected) AccentPrimary else GlassRim, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
        // Mini preview: backdrop with a hero-coloured disc
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.backdropTop)
                .border(1.dp, GlassRim, CircleShape)
        ) {
            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.heroFill))
        }
        Text(
            palette.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}
