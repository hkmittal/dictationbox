package com.dictationbox.app.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * High-performance compressed audio recorder capturing mono AAC in an MPEG_4 (.m4a) container.
 * Produces ~4 KB/sec audio files (8–10x smaller than raw PCM WAV), dramatically reducing
 * network upload times to Gemini.
 */
class AudioRecorder(private val context: Context) {

    companion object {
        private const val TAG = "AudioRecorder"
        const val SAMPLE_RATE = 16000
        const val BIT_RATE = 32000 // 32 kbps mono AAC — pristine voice quality at ~4 KB/s
        const val AUDIO_CHANNELS = 1
    }

    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private val bluetoothHelper = BluetoothAudioHelper(context)
    private var isBluetoothRouted = false

    var isRecording: Boolean = false
        private set

    val recordingActive: Boolean
        get() = isRecording

    /**
     * Starts recording audio from microphone into an .m4a file in internal cache directory.
     * Optionally routes audio to Bluetooth headset if preferBluetooth is true and device is connected.
     */
    @SuppressLint("MissingPermission")
    fun startRecording(preferBluetooth: Boolean = false): Boolean {
        if (isRecording) {
            Log.w(TAG, "Already recording audio.")
            return false
        }

        // Configure Bluetooth routing if requested and headset is connected
        isBluetoothRouted = false
        val audioSource = if (preferBluetooth && bluetoothHelper.hasBluetoothPermission() && bluetoothHelper.isBluetoothHeadsetConnected()) {
            val routed = bluetoothHelper.startBluetoothAudioRouting()
            if (routed) {
                isBluetoothRouted = true
                Log.i(TAG, "Bluetooth microphone routing engaged for compressed AAC recording.")
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.MIC
            }
        } else {
            MediaRecorder.AudioSource.MIC
        }

        try {
            val cacheDir = context.cacheDir
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val audioFile = File(cacheDir, "dictation_${timestamp}.m4a")
            currentOutputFile = audioFile

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(audioSource)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(BIT_RATE)
                setAudioSamplingRate(SAMPLE_RATE)
                setAudioChannels(AUDIO_CHANNELS)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            isRecording = true
            Log.i(TAG, "Started AAC recording (.m4a) to: ${audioFile.absolutePath} (btRouted=$isBluetoothRouted)")
            return true
        } catch (e: IOException) {
            Log.e(TAG, "prepare() failed for MediaRecorder", e)
            cleanup()
            return false
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting MediaRecorder", e)
            cleanup()
            return false
        }
    }

    /**
     * Stops audio recording and returns the File path of the recorded .m4a file, or null if failed.
     */
    fun stopRecording(): String? {
        if (!isRecording) {
            Log.w(TAG, "stopRecording called when not recording.")
            return null
        }

        val recordedFile = currentOutputFile
        try {
            mediaRecorder?.apply {
                stop()
                reset()
                release()
            }
        } catch (e: RuntimeException) {
            // Note: stop() can throw RuntimeException if called immediately after start() before audio frames arrived
            Log.w(TAG, "MediaRecorder stop failed (possibly too short recording): ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping MediaRecorder", e)
        } finally {
            mediaRecorder = null
            isRecording = false
            cleanupBluetooth()
        }

        if (recordedFile != null && recordedFile.exists() && recordedFile.length() > 100) {
            Log.i(TAG, "Recording finished successfully: ${recordedFile.absolutePath} (${recordedFile.length()} bytes)")
            return recordedFile.absolutePath
        } else {
            Log.w(TAG, "Recording stopped but file was empty or missing: ${recordedFile?.absolutePath}")
            return null
        }
    }

    private fun cleanupBluetooth() {
        if (isBluetoothRouted) {
            bluetoothHelper.stopBluetoothAudioRouting()
            isBluetoothRouted = false
        }
    }

    private fun cleanup() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error during recorder cleanup", e)
        }
        mediaRecorder = null
        isRecording = false
        cleanupBluetooth()
    }
}
