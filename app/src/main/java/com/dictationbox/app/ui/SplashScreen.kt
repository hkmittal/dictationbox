package com.dictationbox.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dictationbox.app.ui.theme.OnHero
import com.dictationbox.app.ui.theme.OnHeroMuted
import com.dictationbox.app.ui.theme.SplashBg

/** Olive launch screen: tracked serif wordmark, tagline, thin loading bar. Calls [onDone] after about a second. */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 1100, easing = LinearEasing),
        label = "splash_progress"
    )
    LaunchedEffect(Unit) {
        started = true
        kotlinx.coroutines.delay(1250)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 40.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = "DICTATIONBOX",
                style = MaterialTheme.typography.headlineMedium,
                color = OnHero,
                fontSize = 30.sp,
                letterSpacing = 9.sp
            )
            Text(
                text = "VOICE  ·  TEXT",
                style = MaterialTheme.typography.labelSmall,
                color = OnHeroMuted,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = "SPEAK FREELY.",
                style = MaterialTheme.typography.labelSmall,
                color = OnHeroMuted
            )
            Text(
                text = "WRITE EFFORTLESSLY.",
                style = MaterialTheme.typography.labelSmall,
                color = OnHeroMuted
            )
            Box(
                modifier = Modifier
                    .padding(top = 22.dp)
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(OnHero.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(OnHero)
                )
            }
        }
    }
}
