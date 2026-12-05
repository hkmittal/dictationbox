package com.dictationbox.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dictationbox.app.model.CloudModelCatalog
import com.dictationbox.app.model.FormattingProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dictationbox_settings")

class UserPreferencesRepository(private val context: Context) {

    companion object {

        // Output & Audio Preferences
        val KEY_COPY_TO_CLIPBOARD = booleanPreferencesKey("copy_to_clipboard")
        val KEY_PREFER_BLUETOOTH_MIC = booleanPreferencesKey("prefer_bluetooth_mic")
        val KEY_ENABLE_FORMATTING = booleanPreferencesKey("enable_formatting")
        val KEY_FORMATTING_PROVIDER = stringPreferencesKey("formatting_provider")

        val KEY_GEMINI_MODEL = stringPreferencesKey("gemini_model")

        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_ENABLE_PERSISTENT_NOTIFICATION = booleanPreferencesKey("enable_persistent_notification")
        val KEY_ENABLE_FLOATING_BUBBLE = booleanPreferencesKey("enable_floating_bubble")

        val KEY_APP_THEME = stringPreferencesKey("app_theme") // "signature" | "light" | "dark"
        val KEY_SKIPPED_SIGN_IN = booleanPreferencesKey("skipped_sign_in")
        val KEY_AUTO_PASTE = booleanPreferencesKey("auto_paste")
        val KEY_DOUBLE_TAP_SCREENSHOT = booleanPreferencesKey("double_tap_screenshot")

    }

    /** True once the user chose "Continue without signing in"; the sign-in screen isn't shown again. */
    val skippedSignIn: Flow<Boolean> = context.dataStore.data.map { it[KEY_SKIPPED_SIGN_IN] ?: false }

    suspend fun setSkippedSignIn(skipped: Boolean) {
        context.dataStore.edit { it[KEY_SKIPPED_SIGN_IN] = skipped }
    }

    /** github flavor: type into the focused text box (needs the accessibility service). On by default. */
    val autoPaste: Flow<Boolean> = context.dataStore.data.map { it[KEY_AUTO_PASTE] ?: true }

    suspend fun setAutoPaste(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_PASTE] = enabled }
    }

    /** github flavor: double-tap the bubble to take a screenshot (needs the accessibility service). Off by default. */
    val doubleTapScreenshot: Flow<Boolean> = context.dataStore.data.map { it[KEY_DOUBLE_TAP_SCREENSHOT] ?: false }

    suspend fun setDoubleTapScreenshot(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DOUBLE_TAP_SCREENSHOT] = enabled }
    }

    /** Selected edition; Signature (green) unless the user picks another. */
    val appTheme: Flow<String> = context.dataStore.data.map { it[KEY_APP_THEME] ?: "signature" }

    suspend fun setAppTheme(id: String) {
        com.dictationbox.app.ui.theme.ThemeCache.set(context, id)
        context.dataStore.edit { it[KEY_APP_THEME] = id }
    }

    val copyToClipboard: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_COPY_TO_CLIPBOARD] ?: true
    }

    val preferBluetoothMic: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_PREFER_BLUETOOTH_MIC] ?: true
    }

    val enableFormatting: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ENABLE_FORMATTING] ?: false
    }

    val formattingProvider: Flow<FormattingProvider> = context.dataStore.data.map {
        FormattingProvider.NONE
    }

    val geminiModel: Flow<String> = context.dataStore.data.map { preferences ->
        val saved = preferences[KEY_GEMINI_MODEL]
        if (saved.isNullOrBlank() || saved == "gemini-3.8-flash" || !CloudModelCatalog.GEMINI_MODELS.contains(saved)) {
            CloudModelCatalog.DEFAULT_GEMINI_MODEL
        } else {
            saved
        }
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    val enablePersistentNotification: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ENABLE_PERSISTENT_NOTIFICATION] ?: true
    }

    val enableFloatingBubble: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ENABLE_FLOATING_BUBBLE] ?: true
    }

    suspend fun setCopyToClipboard(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_COPY_TO_CLIPBOARD] = enabled
        }
    }

    suspend fun setPreferBluetoothMic(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_PREFER_BLUETOOTH_MIC] = enabled
        }
    }

    suspend fun setEnableFormatting(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ENABLE_FORMATTING] = enabled
        }
    }

    suspend fun setFormattingProvider(provider: FormattingProvider) {
        context.dataStore.edit { preferences ->
            preferences[KEY_FORMATTING_PROVIDER] = FormattingProvider.NONE.id
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_GEMINI_MODEL] = model
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setEnablePersistentNotification(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ENABLE_PERSISTENT_NOTIFICATION] = enabled
        }
    }

    suspend fun setEnableFloatingBubble(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ENABLE_FLOATING_BUBBLE] = enabled
        }
    }
}
