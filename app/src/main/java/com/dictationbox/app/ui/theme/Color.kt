package com.dictationbox.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Three editions share one layout and differ only in colour:
 *  - Signature: olive green on warm cream — the default
 *  - Pink Signature: blush with deep raspberry
 *  - Light: warm stone with brass
 *  - Dark: Liquid Glass Night
 * Token names are kept from earlier versions, so screens recolour themselves when the palette changes.
 */
class AppPalette(
    val id: String,
    val label: String,
    val isDark: Boolean,
    // Backdrop / surfaces
    val backdropTop: Color,
    val backdropBottom: Color,
    val surface: Color,        // nav bar, sheets
    val card: Color,
    val elevated: Color,
    val rim: Color,
    // Text
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    // Accent
    val accent: Color,         // filled buttons, toggles, selected chips
    val accentStart: Color,    // icons / labels on the backdrop
    val accentEnd: Color,
    // Hero card (Home) and splash
    val heroFill: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroButton: Color,
    val splashBg: Color,
    // Floating pill
    val pillTop: Color,
    val pillBottom: Color,
    val pillRim: Color,
    val pillRimEnd: Color,
    val chipIdle: Color,
    val chipGlyph: Color,
    val pillText: Color,
    val pillSubtext: Color,
    // Language circles / tiles
    val tileEnglish: Color,
    val tileHinglish: Color,
    val tileHindi: Color,
    // Status
    val micActive: Color,
    val micProcessing: Color,
    val success: Color,
    val warning: Color,
    val error: Color
) {
    /** System bar icons are dark on light backdrops. */
    val lightBars: Boolean get() = !isDark
}

/** Signature edition: olive on cream. */
val SignaturePalette = AppPalette(
    id = "signature", label = "Signature", isDark = false,
    backdropTop = Color(0xFFF3ECE0), backdropBottom = Color(0xFFEBE1CF),
    surface = Color(0xFFF3ECE0), card = Color(0xFFE8DFCE), elevated = Color(0xFFE0D5C0),
    rim = Color(0x1F3E4A2F),
    textPrimary = Color(0xFF2E3326), textSecondary = Color(0xFF6F705F), textDisabled = Color(0xFFA9A593),
    accent = Color(0xFF4E5B3B), accentStart = Color(0xFF5F6D49), accentEnd = Color(0xFF3E4A2F),
    heroFill = Color(0xFF4E5B3B), onHero = Color(0xFFF1E9DC), onHeroMuted = Color(0xFFC9C7B1),
    heroButton = Color(0xFF3E4A2F), splashBg = Color(0xFF4E5B3B),
    pillTop = Color(0xFF5A6845), pillBottom = Color(0xFF4E5B3B),
    pillRim = Color(0x66F1E9DC), pillRimEnd = Color(0x1AF1E9DC),
    chipIdle = Color(0xFF3E4A2F), chipGlyph = Color(0xFFF1E9DC),
    pillText = Color(0xFFF1E9DC), pillSubtext = Color(0xFFC9C7B1),
    tileEnglish = Color(0xFF5F6D49), tileHinglish = Color(0xFF8A7A4F), tileHindi = Color(0xFFA2593F),
    micActive = Color(0xFFA8483F), micProcessing = Color(0xFFB8892E),
    success = Color(0xFF5F7F4F), warning = Color(0xFFB8892E), error = Color(0xFFA8483F)
)

/** Signature Pink: blush backgrounds, pale pink cards, deep raspberry hero. */
val PinkPalette = AppPalette(
    id = "pink", label = "Pink Signature", isDark = false,
    backdropTop = Color(0xFFFADCE6), backdropBottom = Color(0xFFF6C8D7),
    surface = Color(0xFFFADCE6), card = Color(0xFFFCEAF0), elevated = Color(0xFFFFF4F7),
    rim = Color(0x2EA8305F),
    textPrimary = Color(0xFF5E1A38), textSecondary = Color(0xFF9A5470), textDisabled = Color(0xFFCDA0B2),
    accent = Color(0xFFB03A6B), accentStart = Color(0xFFA8305F), accentEnd = Color(0xFF8E2552),
    heroFill = Color(0xFFB23A6F), onHero = Color(0xFFFFF1F5), onHeroMuted = Color(0xFFF2BFD2),
    heroButton = Color(0xFF8E2552), splashBg = Color(0xFFB23A6F),
    pillTop = Color(0xFFC24A7C), pillBottom = Color(0xFFA8305F),
    pillRim = Color(0x66FFE4EE), pillRimEnd = Color(0x1AFFE4EE),
    chipIdle = Color(0xFF8E2552), chipGlyph = Color(0xFFFFF1F5),
    pillText = Color(0xFFFFF1F5), pillSubtext = Color(0xFFF2BFD2),
    tileEnglish = Color(0xFFA8305F), tileHinglish = Color(0xFFD9628F), tileHindi = Color(0xFFB8506F),
    micActive = Color(0xFFD6453D), micProcessing = Color(0xFFE0A030),
    success = Color(0xFF5F8F5F), warning = Color(0xFFE0A030), error = Color(0xFFC0392B)
)

/** Light: warm stone with brass. */
val LightPalette = AppPalette(
    id = "light", label = "Light", isDark = false,
    backdropTop = Color(0xFFF6F2EC), backdropBottom = Color(0xFFE9E2D8),
    surface = Color(0xFFF6F2EC), card = Color(0x99FFFFFF), elevated = Color(0xCCFFFFFF),
    rim = Color(0xB3FFFFFF),
    textPrimary = Color(0xFF211C16), textSecondary = Color(0xFF6E665A), textDisabled = Color(0xFFB4AB9C),
    accent = Color(0xFF8F6B3A), accentStart = Color(0xFF8F6B3A), accentEnd = Color(0xFF6E4F27),
    heroFill = Color(0xFF8F6B3A), onHero = Color(0xFFFFF8EC), onHeroMuted = Color(0xFFE6D5B8),
    heroButton = Color(0xFF6E4F27), splashBg = Color(0xFF8F6B3A),
    pillTop = Color(0xF2FFFFFF), pillBottom = Color(0xE6F2EDE6),
    pillRim = Color(0xFFFFFFFF), pillRimEnd = Color(0x99FFFFFF),
    chipIdle = Color(0xFFEAE2D6), chipGlyph = Color(0xFF211C16),
    pillText = Color(0xFF211C16), pillSubtext = Color(0xFF6E665A),
    tileEnglish = Color(0xFF7D6B55), tileHinglish = Color(0xFF8F6B3A), tileHindi = Color(0xFFA2593F),
    micActive = Color(0xFFC4574B), micProcessing = Color(0xFFC89B3C),
    success = Color(0xFF6B8F71), warning = Color(0xFFC08A2E), error = Color(0xFFB5483F)
)

/** Dark: Liquid Glass Night — ink gradient, translucent glass cards, pearl-lavender accent. */
val DarkPalette = AppPalette(
    id = "dark", label = "Dark", isDark = true,
    backdropTop = Color(0xFF1A1D2B), backdropBottom = Color(0xFF07080C),
    surface = Color(0xFF14161F), card = Color(0x1AFFFFFF), elevated = Color(0x29FFFFFF),
    rim = Color(0x40FFFFFF),
    textPrimary = Color(0xFFF4F4F8), textSecondary = Color(0xFFA7A9B8), textDisabled = Color(0xFF5B5D6B),
    accent = Color(0xFF8C7BD9), accentStart = Color(0xFFE6DFFF), accentEnd = Color(0xFF7A69C7),
    heroFill = Color(0xFF34374E), onHero = Color(0xFFF4F4F8), onHeroMuted = Color(0xFFA7A9B8),
    heroButton = Color(0xFF212337), splashBg = Color(0xFF1A1D2B),
    pillTop = Color(0xCC3A3D4F), pillBottom = Color(0xCC1E2030),
    pillRim = Color(0x99FFFFFF), pillRimEnd = Color(0x26FFFFFF),
    chipIdle = Color(0xFF4A4E66), chipGlyph = Color(0xFFF4F4F8),
    pillText = Color(0xFFF4F4F8), pillSubtext = Color(0xFFA7A9B8),
    tileEnglish = Color(0xFFE6DFFF), tileHinglish = Color(0xFFCFE8FF), tileHindi = Color(0xFFFFD9CC),
    micActive = Color(0xFFF2584A), micProcessing = Color(0xFFFFB020),
    success = Color(0xFF94F0CB), warning = Color(0xFFFFB020), error = Color(0xFFF0604F)
)

val AllPalettes = listOf(SignaturePalette, PinkPalette, LightPalette, DarkPalette)

fun paletteFor(id: String?): AppPalette = AllPalettes.firstOrNull { it.id == id } ?: SignaturePalette

/** Active palette; set by [DictationBoxTheme]. Snapshot state, so reads recompose. */
var activeGlassPalette by mutableStateOf(SignaturePalette)

// ── Backdrop / surfaces ──────────────────────────────────
val DarkBackground: Color get() = activeGlassPalette.backdropBottom
val GlassBackdrop: Brush
    get() = Brush.verticalGradient(listOf(activeGlassPalette.backdropTop, activeGlassPalette.backdropBottom))
val SurfaceDark: Color get() = activeGlassPalette.surface
val SurfaceCard: Color get() = activeGlassPalette.card
val SurfaceElevated: Color get() = activeGlassPalette.elevated
val GlassRim: Color get() = activeGlassPalette.rim

// ── Accent ───────────────────────────────────────────────
val AccentPrimary: Color get() = activeGlassPalette.accent
val AccentGradientStart: Color get() = activeGlassPalette.accentStart
val AccentGradientEnd: Color get() = activeGlassPalette.accentEnd

// ── Hero card / splash ───────────────────────────────────
val HeroFill: Color get() = activeGlassPalette.heroFill
val OnHero: Color get() = activeGlassPalette.onHero
val OnHeroMuted: Color get() = activeGlassPalette.onHeroMuted
val HeroButton: Color get() = activeGlassPalette.heroButton
val SplashBg: Color get() = activeGlassPalette.splashBg

// ── Mode tile accents ────────────────────────────────────
val TileEnglish: Color get() = activeGlassPalette.tileEnglish
val TileHinglish: Color get() = activeGlassPalette.tileHinglish
val TileHindi: Color get() = activeGlassPalette.tileHindi

// ── Status colors ────────────────────────────────────────
val MicActiveGlow: Color get() = activeGlassPalette.micActive
val MicProcessingGlow: Color get() = activeGlassPalette.micProcessing
val StatusSuccess: Color get() = activeGlassPalette.success
val StatusWarning: Color get() = activeGlassPalette.warning
val StatusError: Color get() = activeGlassPalette.error

// ── Text ─────────────────────────────────────────────────
val TextPrimary: Color get() = activeGlassPalette.textPrimary
val TextSecondary: Color get() = activeGlassPalette.textSecondary
val TextDisabled: Color get() = activeGlassPalette.textDisabled
