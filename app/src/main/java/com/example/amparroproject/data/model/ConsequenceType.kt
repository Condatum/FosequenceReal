package com.example.amparroproject.data.model

import androidx.room.TypeConverter
import org.json.JSONObject

/**
 * The type of consequence triggered on failure.
 * - TEXT:  Original — just a text description the user must carry out
 * - AUDIO: Play an embarrassing audio file at max volume publicly
 * - SMS:   Send an embarrassing SMS to a specified phone number
 */
enum class ConsequenceType {
    TEXT,
    AUDIO,
    SMS
}

/** Room TypeConverter for [ConsequenceType] enum. */
class ConsequenceTypeConverter {
    @TypeConverter
    fun fromType(type: ConsequenceType): String = type.name

    @TypeConverter
    fun toType(name: String): ConsequenceType = ConsequenceType.valueOf(name)
}

/**
 * Configuration data for a consequence.
 *
 * Serialized as JSON string in Room entities for flexibility.
 * Only the fields relevant to the chosen [ConsequenceType] are populated.
 *
 * @param type              Which consequence mode is active
 * @param textContent       Used by TEXT — the consequence description
 * @param audioFilePath     Used by AUDIO — internal storage path to the audio file
 * @param audioFileName     Used by AUDIO — original display name of the file
 * @param smsRecipientNumber Used by SMS — the phone number to send the message to
 * @param smsMessage        Used by SMS — the embarrassing message content
 * @param smsSenderNumber   Used by SMS — user's own number (if needed by the API)
 */
data class ConsequenceConfig(
    val type: ConsequenceType = ConsequenceType.TEXT,
    val textContent: String = "",
    val audioFilePath: String = "",
    val audioFileName: String = "",
    val smsRecipientNumber: String = "",
    val smsMessage: String = "",
    val smsSenderNumber: String = ""
) {

    /** Serialize to JSON string for Room storage. */
    fun toJson(): String {
        val json = JSONObject()
        json.put("type", type.name)
        json.put("textContent", textContent)
        json.put("audioFilePath", audioFilePath)
        json.put("audioFileName", audioFileName)
        json.put("smsRecipientNumber", smsRecipientNumber)
        json.put("smsMessage", smsMessage)
        json.put("smsSenderNumber", smsSenderNumber)
        return json.toString()
    }

    /** Human-readable summary for display in UI. */
    fun displaySummary(): String {
        return when (type) {
            ConsequenceType.TEXT -> textContent.ifBlank { "No consequence set" }
            ConsequenceType.AUDIO -> "🔊 AUDIO: ${audioFileName.ifBlank { "No file" }}"
            ConsequenceType.SMS -> "📱 SMS → ${smsRecipientNumber.ifBlank { "No number" }}"
        }
    }

    companion object {
        /** Deserialize from JSON string. Returns default TEXT config on failure. */
        fun fromJson(jsonString: String): ConsequenceConfig {
            if (jsonString.isBlank()) return ConsequenceConfig()
            return try {
                val json = JSONObject(jsonString)
                ConsequenceConfig(
                    type = ConsequenceType.valueOf(json.optString("type", "TEXT")),
                    textContent = json.optString("textContent", ""),
                    audioFilePath = json.optString("audioFilePath", ""),
                    audioFileName = json.optString("audioFileName", ""),
                    smsRecipientNumber = json.optString("smsRecipientNumber", ""),
                    smsMessage = json.optString("smsMessage", ""),
                    smsSenderNumber = json.optString("smsSenderNumber", "")
                )
            } catch (e: Exception) {
                ConsequenceConfig(type = ConsequenceType.TEXT, textContent = jsonString)
            }
        }
    }
}
