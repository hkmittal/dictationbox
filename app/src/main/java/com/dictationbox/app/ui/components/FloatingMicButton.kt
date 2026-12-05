package com.dictationbox.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dictationbox.app.ui.theme.MicActiveGlow
import com.dictationbox.app.ui.theme.MicProcessingGlow
import com.dictationbox.app.ui.theme.StatusError
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.activeGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

/**
 * Vertical glass pill: a translucent capsule with a bright rim and a soft top highlight. Idle it is a short
 * capsule holding just the mic, to stay out of the way; while it is busy it gets longer, and the label under
 * the round chip shows what it is doing. Width and mic size never change. Colour appears only as a
 * muted state tint on the chip (rose = recording, amber = processing).
 *
 * Note: an overlay window can't blur the apps behind it, so the glass is translucency, not backdrop blur.
 */
/** The floating pill is drawn at 70% of its original design size. */
const val PILL_SCALE = 0.7f

/** Transparent margin around the pill (room for its shadow); it is also the gap to the screen edge. */
const val PILL_EDGE_GAP_DP = 5 * PILL_SCALE

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FloatingMicButton(
    state: FloatingBubbleState,
    pipelineBadgeText: String,
    onTap: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit = {},
    /** When set, a double tap calls this (single taps then wait a moment to tell the two apart). */
    onDoubleTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Gentle breathing of the chip while recording / processing. Idle runs no animation at all:
    // an endless transition, even from 1f to 1f, redraws every frame and kept ~6% of a CPU core busy.
    val animating = state is FloatingBubbleState.Recording || state is FloatingBubbleState.Processing
    val breath = if (animating) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = if (state is FloatingBubbleState.Recording) 0.55f else 0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (state is FloatingBubbleState.Recording) 700 else 900,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath"
        ).value
    } else 1f

    // Stopwatch for the Processing and Recording states
    var elapsedSeconds by remember { mutableFloatStateOf(0.0f) }
    LaunchedEffect(state) {
        if (state is FloatingBubbleState.Recording || state is FloatingBubbleState.Processing) {
            elapsedSeconds = 0.0f
            val startTime = System.currentTimeMillis()
            while (isActive) {
                delay(100L)
                elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000f
            }
        } else {
            elapsedSeconds = 0.0f
        }
    }

    val chipColor by animateColorAsState(
        targetValue = when (state) {
            is FloatingBubbleState.Recording -> MicActiveGlow
            is FloatingBubbleState.Processing -> MicProcessingGlow
            is FloatingBubbleState.Idle -> activeGlassPalette.chipIdle
            is FloatingBubbleState.Notice -> if (state.isError) StatusError else MicProcessingGlow
        },
        animationSpec = tween(300),
        label = "chipColor"
    )
    val iconTint = if (state is FloatingBubbleState.Idle) activeGlassPalette.chipGlyph else Color.White

    val pillShape = RoundedCornerShape(percent = 50)
    val glassFill = Brush.verticalGradient(
        listOf(activeGlassPalette.pillTop, activeGlassPalette.pillBottom)
    )
    val rim = Brush.verticalGradient(
        listOf(activeGlassPalette.pillRim, activeGlassPalette.pillRimEnd)
    )

    val label = when (state) {
        is FloatingBubbleState.Idle -> "Dictate"
        is FloatingBubbleState.Recording -> String.format(Locale.US, "%.0fs", elapsedSeconds)
        is FloatingBubbleState.Processing -> String.format(Locale.US, "%.1fs", elapsedSeconds)
        is FloatingBubbleState.Notice -> state.label
    }
    val calm = state is FloatingBubbleState.Idle || state is FloatingBubbleState.Notice

    val expanded = state !is FloatingBubbleState.Idle

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.x, dragAmount.y)
                    }
                )
            }
            .padding(PILL_EDGE_GAP_DP.dp) // room for the shadow inside the overlay window
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .animateContentSize() // first, so the glass and rim grow with the content
                .widthIn(min = (60 * PILL_SCALE).dp)
                .shadow(PILL_EDGE_GAP_DP.dp, pillShape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(pillShape)
                .background(glassFill)
                .border(BorderStroke(1.dp, rim), pillShape)
                .then(
                    if (onDoubleTap != null) Modifier.combinedClickable(
                        enabled = state !is FloatingBubbleState.Processing,
                        onClick = onTap,
                        onDoubleClick = onDoubleTap
                    ) else Modifier.clickable(enabled = state !is FloatingBubbleState.Processing) { onTap() }
                )
                .padding(
                    start = (6 * PILL_SCALE).dp,
                    end = (6 * PILL_SCALE).dp,
                    top = ((if (expanded) 6 else 15) * PILL_SCALE).dp,
                    bottom = ((if (expanded) 12 else 15) * PILL_SCALE).dp
                )
        ) {
            Box(
                modifier = Modifier
                    .size((40 * PILL_SCALE).dp)
                    .clip(CircleShape)
                    .background(chipColor.copy(alpha = if (calm) 1f else 0.9f))
                    .alpha(if (calm) 1f else breath.coerceIn(0.55f, 1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        state is FloatingBubbleState.Recording -> Icons.Default.Stop
                        state is FloatingBubbleState.Notice && state.isError -> Icons.Default.ErrorOutline
                        state is FloatingBubbleState.Notice -> Icons.Default.MicOff
                        else -> Icons.Default.Mic
                    },
                    contentDescription = if (state is FloatingBubbleState.Recording) "Stop Recording" else "Start Recording",
                    tint = iconTint,
                    modifier = Modifier.size((22 * PILL_SCALE).dp)
                )
            }
            if (expanded) {
                Spacer(modifier = Modifier.height((8 * PILL_SCALE).dp))
                Text(
                    text = label.uppercase(),
                    fontFamily = if (calm) FontFamily.Default else FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = (11 * PILL_SCALE).sp,
                    letterSpacing = (1 * PILL_SCALE).sp,
                    color = activeGlassPalette.pillText
                )
                if (pipelineBadgeText.isNotBlank()) {
                    Spacer(modifier = Modifier.height((2 * PILL_SCALE).dp))
                    Text(text = pipelineBadgeText, fontSize = (9 * PILL_SCALE).sp, color = activeGlassPalette.pillSubtext)
                }
            }
        }
    }
}
