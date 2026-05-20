package com.example.amparroproject.consequence

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Helper for managing audio files used in AUDIO consequences.
 *
 * Handles:
 * - Copying selected audio files to internal app storage
 * - Retrieving stored audio file paths
 * - Cleaning up orphaned audio files
 */
object AudioConsequenceHelper {

    private const val TAG = "AudioConsequenceHelper"
    private const val AUDIO_DIR = "consequence_audio"

    /**
     * Copy an audio file from the given [Uri] to internal storage.
     *
     * @param context Application context
     * @param sourceUri URI from the file picker (content:// or file://)
     * @param displayName Original filename for display purposes
     * @return Pair of (internalFilePath, displayName) or null on failure
     */
    fun copyAudioToInternal(
        context: Context,
        sourceUri: Uri,
        displayName: String
    ): Pair<String, String>? {
        return try {
            val audioDir = File(context.filesDir, AUDIO_DIR)
            if (!audioDir.exists()) audioDir.mkdirs()

            // Generate unique filename to avoid collisions
            val extension = displayName.substringAfterLast(".", "mp3")
            val uniqueName = "${UUID.randomUUID()}.$extension"
            val destFile = File(audioDir, uniqueName)

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                Log.e(TAG, "Failed to open input stream for: $sourceUri")
                return null
            }

            Log.d(TAG, "Audio copied to: ${destFile.absolutePath}")
            Pair(destFile.absolutePath, displayName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy audio file", e)
            null
        }
    }

    /**
     * Delete an audio file from internal storage.
     *
     * @param filePath The absolute path to the file
     * @return true if deleted successfully
     */
    fun deleteAudio(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            } else {
                true // Already gone
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete audio: $filePath", e)
            false
        }
    }

    /**
     * Check if an audio file exists at the given path.
     */
    fun audioExists(filePath: String): Boolean {
        return filePath.isNotBlank() && File(filePath).exists()
    }
}
