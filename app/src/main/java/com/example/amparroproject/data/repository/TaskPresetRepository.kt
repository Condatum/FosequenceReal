package com.example.amparroproject.data.repository

import androidx.lifecycle.LiveData
import com.example.amparroproject.data.dao.TaskPresetDao
import com.example.amparroproject.data.model.RepeatSchedule
import com.example.amparroproject.data.model.TaskPreset

/**
 * Repository that abstracts the data source for Task Presets.
 * Presenters depend on this, not on [TaskPresetDao] directly.
 */
class TaskPresetRepository(private val dao: TaskPresetDao) {

    /** Observe all presets (live updates). */
    val allPresets: LiveData<List<TaskPreset>> = dao.observeAll()

    /** Get all presets (one-shot). */
    suspend fun getAll(): List<TaskPreset> = dao.getAll()

    /** Get a single preset by ID. */
    suspend fun getById(id: Long): TaskPreset? = dao.getById(id)

    /**
     * Save a new preset.
     *
     * @param name           Human-readable name
     * @param tasksJson      Serialized JSON array of tasks
     * @param repeatSchedule How often this preset repeats
     * @return The ID of the newly created preset
     */
    suspend fun savePreset(
        name: String,
        tasksJson: String,
        repeatSchedule: RepeatSchedule = RepeatSchedule.NONE
    ): Long {
        val preset = TaskPreset(
            name = name.trim(),
            tasksJson = tasksJson,
            repeatSchedule = repeatSchedule,
            createdAtEpoch = System.currentTimeMillis()
        )
        return dao.insert(preset)
    }

    /** Delete a preset by its ID. */
    suspend fun deletePreset(id: Long) {
        dao.deleteById(id)
    }
}
