package com.dictationbox.app.audio

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

class BluetoothAudioHelper(private val context: Context) {

    companion object {
        private const val TAG = "BluetoothAudioHelper"
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /**
     * Checks if runtime Bluetooth permission is granted on Android 12+ (API 31+).
     */
    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Checks if a Bluetooth microphone or headset device is available for communication.
     */
    fun isBluetoothHeadsetConnected(): Boolean {
        val am = audioManager ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.availableCommunicationDevices.any { device ->
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
            } else {
                @Suppress("DEPRECATION")
                if (am.isBluetoothScoAvailableOffCall) {
                    val devices = am.getDevices(AudioManager.GET_DEVICES_INPUTS)
                    devices.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Bluetooth headset connection", e)
            false
        }
    }

    /**
     * Returns a human-friendly name or status of the connected Bluetooth audio input device.
     */
    fun getConnectedBluetoothDeviceName(): String? {
        val am = audioManager ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val device = am.availableCommunicationDevices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
                device?.productName?.toString()?.takeIf { it.isNotBlank() } ?: if (device != null) "Bluetooth Headset" else null
            } else {
                if (isBluetoothHeadsetConnected()) "Bluetooth Headset" else null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Starts routing microphone audio to Bluetooth SCO or communication device.
     */
    @SuppressLint("MissingPermission")
    fun startBluetoothAudioRouting(): Boolean {
        val am = audioManager ?: return false
        if (!hasBluetoothPermission()) {
            Log.w(TAG, "Cannot start Bluetooth routing: BLUETOOTH_CONNECT not granted.")
            return false
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val btDevice = devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
                if (btDevice != null) {
                    val success = am.setCommunicationDevice(btDevice)
                    Log.i(TAG, "setCommunicationDevice(${btDevice.productName}) result: $success")
                    return success
                } else {
                    Log.w(TAG, "No Bluetooth communication device found in availableCommunicationDevices.")
                    return false
                }
            } else {
                @Suppress("DEPRECATION")
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                @Suppress("DEPRECATION")
                am.startBluetoothSco()
                @Suppress("DEPRECATION")
                am.isBluetoothScoOn = true
                Log.i(TAG, "Started legacy Bluetooth SCO audio routing.")
                return true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Bluetooth audio routing", e)
            return false
        }
    }

    /**
     * Stops routing microphone audio to Bluetooth and restores normal device input.
     */
    fun stopBluetoothAudioRouting() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
                Log.i(TAG, "Cleared communication device.")
            } else {
                @Suppress("DEPRECATION")
                am.stopBluetoothSco()
                @Suppress("DEPRECATION")
                am.isBluetoothScoOn = false
                @Suppress("DEPRECATION")
                am.mode = AudioManager.MODE_NORMAL
                Log.i(TAG, "Stopped legacy Bluetooth SCO audio routing.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping Bluetooth audio routing", e)
        }
    }
}
