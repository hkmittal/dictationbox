package com.dictationbox.app.ui.theme

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.dictationbox.app.data.UserPreferencesRepository

private fun schemeFor(p: AppPalette): ColorScheme =
    if (p.isDark) darkColorScheme(
        primary = p.accent, onPrimary = p.textPrimary,
        secondary = p.accentEnd, tertiary = p.accentStart,
        background = p.backdropBottom, surface = p.surface,
        surfaceVariant = p.surface, surfaceContainer = p.surface,
        onBackground = p.textPrimary, onSurface = p.textPrimary, onSurfaceVariant = p.textSecondary,
        error = p.error
    ) else lightColorScheme(
        primary = p.accent, onPrimary = Color.White,
        secondary = p.accentEnd, tertiary = p.accentStart,
        background = p.backdropBottom, surface = p.backdropTop,
        surfaceVariant = p.card, surfaceContainer = p.card,
        onBackground = p.textPrimary, onSurface = p.textPrimary, onSurfaceVariant = p.textSecondary,
        error = p.error
    )

/** Hairline edge for cards. */
val glassBorder: BorderStroke get() = BorderStroke(1.dp, GlassRim)

/**
 * @param splashing true while the launch splash is showing: system-bar icons go light over the coloured splash.
 */
@Composable
fun DictationBoxTheme(
    splashing: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current.applicationContext
    // Start from the cached choice (synchronous) so a saved theme never flashes the default.
    val repo = remember { UserPreferencesRepository(context) }
    val themeId by repo.appTheme.collectAsState(initial = ThemeCache.get(context))
    val palette = paletteFor(themeId)
    activeGlassPalette = palette

    // Activity window: backdrop behind the system bars and matching icon contrast. Skipped for the overlay service.
    val view = LocalView.current
    val activity = view.context as? Activity
    if (activity != null) {
        SideEffect {
            val window = activity.window
            window.setBackgroundDrawable(ColorDrawable((if (splashing) palette.splashBg else palette.backdropTop).toArgb()))
            val controller = WindowCompat.getInsetsController(window, view)
            val lightIcons = !splashing && palette.lightBars
            controller.isAppearanceLightStatusBars = lightIcons
            controller.isAppearanceLightNavigationBars = lightIcons
        }
    }
    MaterialTheme(
        colorScheme = schemeFor(palette),
        typography = Typography,
        content = content
    )
}

/** Synchronous copy of the chosen theme id, so the first frame already uses it. */
object ThemeCache {
    private const val FILE = "theme_cache"
    private const val KEY = "app_theme"

    fun get(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null) ?: SignaturePalette.id

    fun set(context: Context, id: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, id).apply()
    }
}
