package com.dictationbox.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** github flavor: there is no sign-in, so the screen skips itself straight away. */
@Composable
fun AuthScreen(onSignedIn: () -> Unit, onSkip: () -> Unit = onSignedIn) {
    LaunchedEffect(Unit) { onSkip() }
}
