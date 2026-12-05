package com.dictationbox.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dictationbox.app.model.CloudModelCatalog
import com.dictationbox.app.ui.components.TileNavCard
import com.dictationbox.app.ui.theme.AccentGradientEnd
import com.dictationbox.app.ui.theme.AccentGradientStart
import com.dictationbox.app.ui.theme.AccentPrimary
import com.dictationbox.app.ui.theme.StatusSuccess
import com.dictationbox.app.ui.theme.StatusWarning
import com.dictationbox.app.ui.theme.SurfaceCard
import com.dictationbox.app.ui.theme.SurfaceDark
import com.dictationbox.app.ui.theme.TextPrimary
import com.dictationbox.app.ui.theme.TextSecondary
import com.dictationbox.app.ui.theme.TileEnglish
import com.dictationbox.app.ui.theme.TileHinglish

enum class SettingsSubMenu {
    MAIN,
    API_CONFIG,
    PRO_PAYWALL,
    PERMISSIONS_SETUP
}

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    initialSubMenu: SettingsSubMenu = SettingsSubMenu.MAIN,
    onLaunchWizard: () -> Unit = {},
    isPro: Boolean = false,
    onUpgradeToPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val googleKeyStatus by viewModel.googleKeyStatus.collectAsState()
    var currentSubMenu by remember(initialSubMenu) { mutableStateOf(initialSubMenu) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (currentSubMenu) {
            SettingsSubMenu.MAIN -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "YOUR VOICE ENGINE, KEYS AND PRIVACY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                    )

                    AppearanceCard()

                    Spacer(modifier = Modifier.height(20.dp))

                    // github flavor: auto-paste switch (the play build is clipboard-only)
                    if (com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE) {
                        AutoPasteCard()
                        Spacer(modifier = Modifier.height(20.dp))
                        ScreenshotGestureCard()
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Card 2: Output & Audio Preferences (Bluetooth Mic)
                    AudioAndOutputSection(
                        preferBluetoothMic = uiState.preferBluetoothMic,
                        onPreferBluetoothMicChanged = { viewModel.onPreferBluetoothMicChanged(it) },
                        isBluetoothConnected = uiState.isBluetoothConnected,
                        bluetoothDeviceName = uiState.bluetoothDeviceName
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    PrivacyCard()

                    Spacer(modifier = Modifier.height(20.dp))

                    // Card 3: Sub-menu Navigation Tiles
                    SettingsSubMenuNavSection(
                        hasGoogleKey = uiState.hasGoogleApiKey,
                        onNavigate = { currentSubMenu = it }
                    )

                    Spacer(modifier = Modifier.height(36.dp))
                }
            }

            SettingsSubMenu.API_CONFIG -> {
                SubMenuContainer(
                    title = "API Configuration",
                    subtitle = "Set up your Google Gemini key",
                    onBack = { currentSubMenu = SettingsSubMenu.MAIN }
                ) {
                    ApiConfigurationPage(
                        uiState = uiState,
                        onSaveGoogleKey = { viewModel.saveGoogleApiKey(it) },
                        onRemoveGoogleKey = { viewModel.removeGoogleApiKey() },
                        onGeminiModelSelected = { viewModel.onGeminiModelSelected(it) },
                        onNavigateToPaywall = { currentSubMenu = SettingsSubMenu.PRO_PAYWALL },
                        googleKeyStatus = googleKeyStatus,
                        onTestGoogleKey = { viewModel.testGoogleApiKey() }
                    )
                }
            }

            SettingsSubMenu.PRO_PAYWALL -> {
                SubMenuContainer(
                    title = "DictationBox Pro",
                    subtitle = "Skip API keys with hassle-free cloud subscription",
                    onBack = { currentSubMenu = SettingsSubMenu.MAIN }
                ) {
                    ProPaywallSection()
                }
            }

            SettingsSubMenu.PERMISSIONS_SETUP -> {
                SubMenuContainer(
                    title = "Permissions & Triggers",
                    subtitle = if (com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE) "Manage overlay, mic, accessibility, and bluetooth permissions" else "Manage overlay, mic, and bluetooth permissions",
                    onBack = { currentSubMenu = SettingsSubMenu.MAIN },
                    isScrollable = false
                ) {
                    PermissionScreen(
                        showHeader = false,
                        onLaunchWizard = onLaunchWizard
                    )
                }
            }
        }
    }
}

// ── Card 2: Audio & Output Preferences ──────────────────────────────────────

@Composable
fun AudioAndOutputSection(
    preferBluetoothMic: Boolean,
    onPreferBluetoothMicChanged: (Boolean) -> Unit,
    isBluetoothConnected: Boolean,
    bluetoothDeviceName: String?
) {
    val context = LocalContext.current
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPreferBluetoothMicChanged(true)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = AccentGradientStart,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Audio & Output",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Bluetooth microphone routing",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Preference 2: Switch Audio Preference to Bluetooth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isBluetoothConnected) Icons.Default.Headset else Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = if (preferBluetoothMic) AccentGradientEnd else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Prefer Bluetooth Microphone",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        val btStatusText = if (isBluetoothConnected) {
                            "Connected: ${bluetoothDeviceName ?: "Headset"} (Routes audio to Bluetooth mic)"
                        } else {
                            "Will route to Bluetooth headset or mic when connected"
                        }
                        Text(
                            text = btStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isBluetoothConnected) StatusSuccess else TextSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = preferBluetoothMic,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !com.dictationbox.app.utils.PermissionUtils.hasBluetoothPermission(context)) {
                                btPermissionLauncher.launch(android.Manifest.permission.BLUETOOTH_CONNECT)
                            } else {
                                onPreferBluetoothMicChanged(true)
                            }
                        } else {
                            onPreferBluetoothMicChanged(false)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AccentGradientEnd,
                        uncheckedTrackColor = SurfaceCard
                    )
                )
            }
        }
    }
}

// ── Card 3: Sub-menu Navigation Tiles ───────────────────────────────────────

@Composable
fun SettingsSubMenuNavSection(
    hasGoogleKey: Boolean,
    onNavigate: (SettingsSubMenu) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = AccentGradientStart,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (com.dictationbox.app.BuildConfig.SHOW_PRO) "Configuration & Pro" else "Configuration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (com.dictationbox.app.BuildConfig.SHOW_PRO) "API credentials, paywalled configuration, and permissions" else "API credentials and permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Nav Item 1: API Configuration Page
            TileNavCard(
                title = "API Configuration",
                subtitle = if (hasGoogleKey) "Google Gemini configured" else "Tap to enter your API key",
                icon = Icons.Default.VpnKey,
                accentColor = TileHinglish,
                badgeText = if (hasGoogleKey) "CONFIGURED" else "SETUP",
                onClick = { onNavigate(SettingsSubMenu.API_CONFIG) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Nav Item 2: DictationBox Pro (Paywalled Subscription) — hidden until purchases work
            if (com.dictationbox.app.BuildConfig.SHOW_PRO) {
                TileNavCard(
                    title = "DictationBox Pro",
                    subtitle = "Zero API keys needed • Unlimited Cloud • Paywalled",
                    icon = Icons.Default.Star,
                    accentColor = AccentPrimary,
                    badgeText = "PRO ✦",
                    onClick = { onNavigate(SettingsSubMenu.PRO_PAYWALL) }
                )

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Nav Item 3: Permissions & Setup
            TileNavCard(
                title = "Permissions & Triggers",
                subtitle = if (com.dictationbox.app.BuildConfig.SUPPORTS_AUTO_PASTE) "Overlay, Microphone, Accessibility, Bluetooth" else "Overlay, Microphone, Bluetooth",
                icon = Icons.Default.CheckCircle,
                accentColor = StatusSuccess,
                badgeText = "SYSTEM",
                onClick = { onNavigate(SettingsSubMenu.PERMISSIONS_SETUP) }
            )
        }
    }
}

// ── SubMenu: API Configuration Page ─────────────────────────────────────────

@Composable
fun ApiConfigurationPage(
    uiState: SettingsUiState,
    onSaveGoogleKey: (String) -> Unit,
    onRemoveGoogleKey: () -> Unit,
    onGeminiModelSelected: (String) -> Unit,
    onNavigateToPaywall: () -> Unit,
    googleKeyStatus: KeyStatus = KeyStatus(),
    onTestGoogleKey: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var googleInput by remember { mutableStateOf("") }
    var isGoogleKeyVisible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Section A: Google Gemini API Key
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = TileHinglish,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Google Gemini API Key",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "English and Hinglish, no switching",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (uiState.hasGoogleApiKey) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StatusSuccess.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "CONFIGURED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusSuccess
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!uiState.hasGoogleApiKey) {
                    GeminiKeyGuide()
                    Spacer(modifier = Modifier.height(14.dp))
                }

                OutlinedTextField(
                    value = googleInput,
                    onValueChange = { googleInput = it },
                    label = { Text(if (uiState.hasGoogleApiKey) "Replace Google API Key" else "Enter Google API Key") },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    visualTransformation = if (isGoogleKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isGoogleKeyVisible = !isGoogleKeyVisible }) {
                            Icon(
                                imageVector = if (isGoogleKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = TextSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TileHinglish,
                        unfocusedBorderColor = SurfaceDark,
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (uiState.hasGoogleApiKey) {
                        OutlinedButton(
                            onClick = {
                                onRemoveGoogleKey()
                                googleInput = ""
                                Toast.makeText(context, "Google API key removed", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Remove", color = StatusWarning)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Button(
                        onClick = {
                            if (googleInput.isNotBlank()) {
                                onSaveGoogleKey(googleInput)
                                googleInput = ""
                                focusManager.clearFocus()
                                Toast.makeText(context, "Google API key saved. Checking it…", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = googleInput.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TileHinglish)
                    ) {
                        Text(text = "Save Key", fontWeight = FontWeight.Bold)
                    }
                }

                if (uiState.hasGoogleApiKey) {
                    KeyStatusLine(status = googleKeyStatus, provider = "Gemini", onTest = onTestGoogleKey)
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Gemini Model Selector Dropdown
                Text(
                    text = "Gemini Audio Model",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                SimpleDropdownSelector(
                    currentValue = uiState.geminiModel,
                    options = CloudModelCatalog.GEMINI_MODELS,
                    onSelected = onGeminiModelSelected
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Section C: Paywalled Configuration Page (As requested)
        if (com.dictationbox.app.BuildConfig.SHOW_PRO) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AccentPrimary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Enterprise Endpoints",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Paywalled • Custom STT & Managed Cloud",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentPrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "PRO LOCKED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AccentPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Configure custom proxies (Groq, vLLM, Deepgram, Azure Speech) or use our zero-config cloud without bringing your own API keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Locked endpoint placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceDark)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "https://custom-stt.your-domain.com/v1",
                            fontSize = 13.sp,
                            color = TextSecondary.copy(alpha = 0.5f)
                        )
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onNavigateToPaywall,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unlock with DictationBox Pro",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }
        }
    }
}

// ── SubMenu: DictationBox Pro Paywall ────────────────────────────────────────

@Composable
fun ProPaywallSection() {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero badge
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(AccentGradientStart, AccentGradientEnd)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "DictationBox Pro",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = TextPrimary
        )

        Text(
            text = "Don't want the hassle of managing API keys? Enjoy seamless, unlimited cloud dictation with zero setup.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Features list
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                ProFeatureRow(
                    title = "Zero API Key Hassle",
                    description = "No need to create Google AI Studio accounts and manage credit card billing."
                )
                Spacer(modifier = Modifier.height(14.dp))
                ProFeatureRow(
                    title = "Flawless Hinglish & English",
                    description = "State-of-the-art multimodal pipeline transcribes verbatim Romanized Hinglish and English."
                )
                Spacer(modifier = Modifier.height(14.dp))
                ProFeatureRow(
                    title = "Dedicated High-Speed Servers",
                    description = "Fast turnaround with low latency audio streaming directly into apps."
                )
                Spacer(modifier = Modifier.height(14.dp))
                ProFeatureRow(
                    title = "Custom Enterprise Endpoints",
                    description = "Connect private vLLM or specialized company transcription endpoints."
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Pricing Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Plan 1: Monthly
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "Monthly", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.SemiBold)
                    Text(text = "₹199", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(text = "per month", fontSize = 10.sp, color = TextSecondary)
                }
            }

            // Plan 2: Annual
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.5.dp, AccentGradientStart, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        border = com.dictationbox.app.ui.theme.glassBorder
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Annual", fontSize = 12.sp, color = AccentGradientStart, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AccentGradientStart)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(text = "SAVE 37%", fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                    }
                    Text(text = "₹1,499", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(text = "billed yearly", fontSize = 10.sp, color = TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                Toast.makeText(
                    context,
                    "🎉 You are on the Pro Priority Waitlist! We'll notify you as soon as subscriptions launch.",
                    Toast.LENGTH_LONG
                ).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentGradientStart
            )
        ) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Join Pro Waitlist (Coming Soon)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ProFeatureRow(title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(AccentGradientStart.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AccentGradientStart,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ── Dropdown Helper ─────────────────────────────────────────────────────────

@Composable
private fun SimpleDropdownSelector(
    currentValue: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDark)
            .clickable { expanded = true }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = currentValue, color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null, tint = TextSecondary)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SurfaceDark)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            color = if (option == currentValue) AccentGradientStart else TextPrimary,
                            fontWeight = if (option == currentValue) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SubMenuContainer(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    isScrollable: Boolean = true,
    content: @Composable () -> Unit
) {
    val scrollModifier = if (isScrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .then(scrollModifier)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceDark)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Back",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        content()

        Spacer(modifier = Modifier.height(32.dp))
    }
}
