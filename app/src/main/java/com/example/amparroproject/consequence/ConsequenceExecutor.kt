package com.example.amparroproject.consequence

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.telephony.SmsManager
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import java.io.File

/**
 * Central class for executing consequences based on type.
 *
 * - TEXT:  No-op here — handled purely by UI display in ExecutionActivity.
 * - AUDIO: Plays the stored audio file at maximum device volume.
 * - SMS:   Sends the configured message to the configured recipient number.
 *
 * All consequence execution happens immediately upon invocation.
 */
class ConsequenceExecutor(private val context: Context) {

    companion object {
        private const val TAG = "ConsequenceExecutor"
    }

    private var mediaPlayer: MediaPlayer? = null

    /**
     * Execute the consequence. Call this from the Execution screen
     * after a wager/sequence fails.
     */
    fun execute(config: ConsequenceConfig) {
        when (config.type) {
            ConsequenceType.TEXT -> {
                // Text consequences are displayed by the UI — nothing to execute here
                Log.d(TAG, "TEXT consequence: ${config.textContent}")
            }
            ConsequenceType.AUDIO -> executeAudioConsequence(config)
            ConsequenceType.SMS -> executeSmsConsequence(config)
        }
    }

    /**
     * Play the embarrassing audio at maximum volume.
     * Forces device volume to max before playback.
     */
    private fun executeAudioConsequence(config: ConsequenceConfig) {
        val file = File(config.audioFilePath)
        if (!file.exists()) {
            Log.e(TAG, "Audio file not found: ${config.audioFilePath}")
            Toast.makeText(context, "AUDIO FILE MISSING — CONSEQUENCE VOID", Toast.LENGTH_LONG).show()
            return
        }

        try {
            // Force volume to maximum
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0)

            // Play the audio file
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(config.audioFilePath)
                setAudioStreamType(AudioManager.STREAM_MUSIC)
                prepare()
                start()
                setOnCompletionListener {
                    it.release()
                    mediaPlayer = null
                }
            }

            Log.d(TAG, "AUDIO consequence playing: ${config.audioFileName}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play audio consequence", e)
            Toast.makeText(context, "AUDIO PLAYBACK FAILED", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Send the embarrassing SMS to the configured recipient.
     * Requires SEND_SMS permission — caller must ensure this is granted.
     */
    private fun executeSmsConsequence(config: ConsequenceConfig) {
        if (config.smsRecipientNumber.isBlank()) {
            Log.e(TAG, "No SMS recipient number configured")
            Toast.makeText(context, "NO RECIPIENT — SMS CONSEQUENCE VOID", Toast.LENGTH_LONG).show()
            return
        }

        if (config.smsMessage.isBlank()) {
            Log.e(TAG, "No SMS message configured")
            Toast.makeText(context, "NO MESSAGE — SMS CONSEQUENCE VOID", Toast.LENGTH_LONG).show()
            return
        }

        // Check permission
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "SEND_SMS permission not granted")
            Toast.makeText(context, "SMS PERMISSION DENIED — CONSEQUENCE BLOCKED", Toast.LENGTH_LONG).show()
            return
        }

        try {
            @Suppress("DEPRECATION")
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(
                config.smsRecipientNumber,
                config.smsSenderNumber.ifBlank { null },
                config.smsMessage,
                null,
                null
            )
            Log.d(TAG, "SMS consequence sent to: ${config.smsRecipientNumber}")
            Toast.makeText(context, "SMS SENT. CONSEQUENCE EXECUTED.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS consequence", e)
            Toast.makeText(context, "SMS SEND FAILED", Toast.LENGTH_LONG).show()
        }
    }

    /** Release resources. */
    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
