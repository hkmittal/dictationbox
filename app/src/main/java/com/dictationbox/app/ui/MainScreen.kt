package com.dictationbox.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.dictationbox.app.billing.SubscriptionManager
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.ui.theme.AccentGradientStart
import com.dictationbox.app.ui.theme.GlassBackdrop
import com.dictationbox.app.ui.theme.SurfaceDark
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.flavor.FlavorServices
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class NavItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val NAV_ITEMS = listOf(
    NavItem("Home",    Icons.Default.Home),
    NavItem("History", Icons.Default.History),
    NavItem("Settings",Icons.Default.Settings),
)

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember { UserPreferencesRepository(context) }
    val onboardingCompleted by prefsRepo.onboardingCompleted.collectAsState(initial = null)
    var showReplayWizard by rememberSaveable { mutableStateOf(false) }

    // Auth state — null = loading, false = not signed in, true = signed in
    var isSignedIn by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var authCheckDone by rememberSaveable { mutableStateOf(false) }

    // RevenueCat Pro status
    val isPro by SubscriptionManager.isPro.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsInitialSubMenu by remember { mutableStateOf(SettingsSubMenu.MAIN) }

    // Check Firebase auth state once onboarding is done
    LaunchedEffect(onboardingCompleted) {
        if (onboardingCompleted == true && !authCheckDone) {
            val signedIn = FlavorServices.isSignedIn()
            // Sign-in only unlocks Pro, so skip the screen while Pro is hidden.
            isSignedIn = signedIn || prefsRepo.skippedSignIn.first() || !com.dictationbox.app.BuildConfig.SHOW_PRO
            authCheckDone = true
            // Refresh RevenueCat subscription status
            if (signedIn) {
                SubscriptionManager.refresh()
            }
        }
    }

    // ── Loading splash ────────────────────────────────────────────────────
    if (onboardingCompleted == null) {
        Box(modifier = Modifier.fillMaxSize().background(GlassBackdrop))
        return
    }

    // ── Onboarding wizard (first install or manual replay) ────────────────
    if (onboardingCompleted == false || showReplayWizard) {
        OnboardingWizardScreen(
            onFinish = {
                scope.launch {
                    prefsRepo.setOnboardingCompleted(true)
                    showReplayWizard = false
                    // Trigger auth check after onboarding
                    authCheckDone = false
                }
            }
        )
        return
    }

    // ── Auth check loading (brief moment) ─────────────────────────────────
    if (!authCheckDone) {
        Box(modifier = Modifier.fillMaxSize().background(GlassBackdrop))
        return
    }

    // ── Auth screen (shown when not signed in) ────────────────────────────
    if (isSignedIn == false) {
        AuthScreen(
            onSignedIn = {
                isSignedIn = true
                if (FlavorServices.isSignedIn()) SubscriptionManager.refresh()
            },
            onSkip = {
                scope.launch { prefsRepo.setSkippedSignIn(true) }
                isSignedIn = true
            }
        )
        return
    }

    // ── Main app ──────────────────────────────────────────────────────────
    Scaffold(
        bottomBar = {
            // Flat cream bar with a hairline on top; small tracked capitals, olive when selected.
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.HorizontalDivider(color = com.dictationbox.app.ui.theme.GlassRim)
                NavigationBar(
                    containerColor = SurfaceDark,
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp
                ) {
                    NAV_ITEMS.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                if (index == 2) settingsInitialSubMenu = SettingsSubMenu.MAIN
                                selectedTab = index
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                            label = {
                                Text(
                                    item.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = com.dictationbox.app.ui.theme.AccentPrimary,
                                selectedTextColor = com.dictationbox.app.ui.theme.AccentPrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = androidx.compose.ui.graphics.Color.Transparent
                            )
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    onNavigateToPermissions = {
                        settingsInitialSubMenu = SettingsSubMenu.PERMISSIONS_SETUP
                        selectedTab = 2
                    },
                    onNavigateToHistory = { selectedTab = 1 }
                )
                1 -> HistoryScreen(
                    onNavigateToPermissions = {
                        settingsInitialSubMenu = SettingsSubMenu.PERMISSIONS_SETUP
                        selectedTab = 2
                    }
                )
                2 -> SettingsScreen(
                    initialSubMenu = settingsInitialSubMenu,
                    onLaunchWizard = { showReplayWizard = true },
                    isPro = isPro,
                    onUpgradeToPro = { selectedTab = 2 } // Will open paywall from settings
                )
            }
        }
    }
}

