package com.dictationbox.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dictationbox.app.audio.BluetoothAudioHelper
import com.dictationbox.app.cloud.CloudInferenceManager
import com.dictationbox.app.cloud.KeyCheck
import com.dictationbox.app.data.UserPreferencesRepository
import com.dictationbox.app.model.CloudModelCatalog
import com.dictationbox.app.security.SecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    // Section 1: Output & Device Preferences
    val copyToClipboard: Boolean = true,
    val preferBluetoothMic: Boolean = true,
    val isBluetoothConnected: Boolean = false,
    val bluetoothDeviceName: String? = null,

    // Section 2: Transcription model
    val geminiModel: String = CloudModelCatalog.DEFAULT_GEMINI_MODEL,

    // Section 3: Credentials Vault
    val hasGoogleApiKey: Boolean = false
)

/** What Settings shows under a key: the masked key and the result of the last check. */
data class KeyStatus(val masked: String? = null, val checking: Boolean = false, val check: KeyCheck? = null)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepo = UserPreferencesRepository(application)
    private val securityManager = SecurityManager(application)
    private val bluetoothHelper = BluetoothAudioHelper(application)

    private val _hasGoogleApiKey = MutableStateFlow(securityManager.hasGoogleApiKey())
    private val cloud = CloudInferenceManager(application)

    private val _googleKeyStatus = MutableStateFlow(KeyStatus(securityManager.maskedGoogleApiKey()))
    val googleKeyStatus: StateFlow<KeyStatus> = _googleKeyStatus

    private val generalPrefsFlow = combine(
        preferencesRepo.copyToClipboard,
        preferencesRepo.preferBluetoothMic
    ) { copy, preferBt -> copy to preferBt }

    val uiState: StateFlow<SettingsUiState> = combine(
        generalPrefsFlow,
        preferencesRepo.geminiModel,
        _hasGoogleApiKey
    ) { (copy, preferBt), gemini, hasGoogle ->
        SettingsUiState(
            copyToClipboard = copy,
            preferBluetoothMic = preferBt,
            isBluetoothConnected = bluetoothHelper.isBluetoothHeadsetConnected(),
            bluetoothDeviceName = bluetoothHelper.getConnectedBluetoothDeviceName(),
            geminiModel = gemini,
            hasGoogleApiKey = hasGoogle
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            isBluetoothConnected = bluetoothHelper.isBluetoothHeadsetConnected(),
            bluetoothDeviceName = bluetoothHelper.getConnectedBluetoothDeviceName()
        )
    )

    fun onCopyToClipboardChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setCopyToClipboard(enabled)
        }
    }

    fun onPreferBluetoothMicChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setPreferBluetoothMic(enabled)
        }
    }

    fun onGeminiModelSelected(model: String) {
        viewModelScope.launch {
            preferencesRepo.setGeminiModel(model)
        }
    }

    fun saveGoogleApiKey(key: String) {
        securityManager.saveGoogleApiKey(key)
        _hasGoogleApiKey.value = securityManager.hasGoogleApiKey()
        testGoogleApiKey()
    }

    fun removeGoogleApiKey() {
        securityManager.removeGoogleApiKey()
        _hasGoogleApiKey.value = securityManager.hasGoogleApiKey()
        _googleKeyStatus.value = KeyStatus()
    }

    /** Checks the saved Gemini key with a tiny request (no audio). */
    fun testGoogleApiKey() {
        val key = securityManager.getGoogleApiKey() ?: return
        _googleKeyStatus.value = KeyStatus(securityManager.maskedGoogleApiKey(), checking = true)
        viewModelScope.launch {
            val result = cloud.checkGeminiKey(key)
            _googleKeyStatus.value = KeyStatus(securityManager.maskedGoogleApiKey(), check = result)
        }
    }
}
