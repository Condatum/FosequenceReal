package com.example.amparroproject.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * How often a preset should be repeated.
 * - NONE:   One-time use, no auto-repeat
 * - DAILY:  Available to re-use every day
 * - WEEKLY: Available to re-use every week
 * - CUSTOM: Reserved for future custom intervals
 */
enum class RepeatSchedule {
    NONE,
    DAILY,
    WEEKLY,
    CUSTOM
}

/** Room TypeConverter for [RepeatSchedule] enum. */
class RepeatScheduleConverter {
    @TypeConverter
    fun fromSchedule(schedule: RepeatSchedule): String = schedule.name

    @TypeConverter
    fun toSchedule(name: String): RepeatSchedule = RepeatSchedule.valueOf(name)
}

/**
 * Room entity representing a saved task preset (template).
 *
 * Presets store a reusable chain of tasks that can be loaded into
 * the Sequence Constructor to reduce friction. Users can save their
 * morning routine, gym session, etc., and load them with one tap.
 *
 * @param id              Auto-generated primary key
 * @param name            User-defined name (e.g. "Morning Routine", "Gym Session")
 * @param tasksJson       JSON array of task objects [{description, timeLimitMinutes}, ...]
 * @param repeatSchedule  How often this preset should be surfaced
 * @param createdAtEpoch  When the preset was created (ms)
 */
@Entity(tableName = "task_presets")
@TypeConverters(RepeatScheduleConverter::class)
data class TaskPreset(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val tasksJson: String,
    val repeatSchedule: RepeatSchedule = RepeatSchedule.NONE,
    val createdAtEpoch: Long
) {
    /**
     * Parse the tasksJson into a list of (description, timeLimitMinutes) pairs.
     */
    fun getTaskList(): List<Pair<String, Int>> {
        if (tasksJson.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(tasksJson)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Pair(
                    obj.getString("description"),
                    obj.getInt("timeLimitMinutes")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        /**
         * Serialize a list of task pairs to JSON string for storage.
         */
        fun tasksToJson(tasks: List<Pair<String, Int>>): String {
            val array = org.json.JSONArray()
            tasks.forEach { (desc, minutes) ->
                val obj = org.json.JSONObject()
                obj.put("description", desc)
                obj.put("timeLimitMinutes", minutes)
                array.put(obj)
            }
            return array.toString()
        }
    }
}
