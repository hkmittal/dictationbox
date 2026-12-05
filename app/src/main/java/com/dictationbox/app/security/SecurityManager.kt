package com.dictationbox.app.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurityManager(context: Context) {

    companion object {
        private const val TAG = "SecurityManager"
        private const val PREFS_FILENAME = "dictationbox_secure_vault"
        const val KEY_GOOGLE_API_KEY = "google_api_key"
        private const val RETIRED_OPENAI_KEY = "openai_api_key"
    }

    private val appContext = context.applicationContext

    /**
     * The encrypted vault, or null if Android's keystore can't open it. Keys are never stored
     * unencrypted: an unreadable vault (e.g. restored onto another phone, or a keystore reset) is
     * wiped once and recreated, and if that also fails, keys simply aren't saved.
     */
    private val securePrefs: SharedPreferences? by lazy {
        (openVault() ?: run {
            Log.w(TAG, "Secure vault unreadable; resetting it. Saved API keys must be entered again.")
            appContext.deleteSharedPreferences(PREFS_FILENAME)
            openVault()
        } ?: run {
            Log.e(TAG, "Secure vault unavailable; API keys can't be saved on this device.")
            null
        })?.also { vault ->
            // OpenAI support was removed: don't keep a key an older version saved.
            if (vault.contains(RETIRED_OPENAI_KEY)) vault.edit().remove(RETIRED_OPENAI_KEY).apply()
        }
    }

    private fun openVault(): SharedPreferences? = try {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILENAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to open secure vault: ${e.javaClass.simpleName}")
        null
    }

    /** Pasted keys sometimes carry a label or newline (e.g. "Gemini\nAQ.…"); keep only the last token. */
    private fun sanitizeKey(raw: String): String = raw.trim().split(Regex("\\s+")).last()

    fun getGoogleApiKey(): String? {
        return securePrefs?.getString(KEY_GOOGLE_API_KEY, null)?.let(::sanitizeKey)?.takeIf { it.isNotBlank() }
    }

    fun saveGoogleApiKey(key: String) {
        securePrefs?.edit()?.putString(KEY_GOOGLE_API_KEY, sanitizeKey(key))?.apply()
        Log.i(TAG, "Google API key updated in secure vault.")
    }

    fun removeGoogleApiKey() {
        securePrefs?.edit()?.remove(KEY_GOOGLE_API_KEY)?.apply()
        Log.i(TAG, "Google API key removed from secure vault.")
    }

    fun hasGoogleApiKey(): Boolean = !getGoogleApiKey().isNullOrBlank()

    /** e.g. "AQ.…x7Kp · 53 chars", so the user can see a key pasted completely without revealing it. */
    fun maskedGoogleApiKey(): String? = getGoogleApiKey()?.let(KeyMask::mask)

}

/** Shows the first 3 and last 4 characters of a key plus its length. Pure, for tests. */
object KeyMask {
    fun mask(key: String): String =
        if (key.length <= 10) "•••• · ${key.length} chars"
        else "${key.take(3)}…${key.takeLast(4)} · ${key.length} chars"
}
