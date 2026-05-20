package com.example.amparroproject.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.amparroproject.data.model.TaskPreset

/**
 * Data Access Object for [TaskPreset] entity.
 *
 * Manages CRUD operations for saved task presets/templates.
 */
@Dao
interface TaskPresetDao {

    /** Insert a new preset. Returns the row ID. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: TaskPreset): Long

    /** Get all presets, ordered alphabetically. */
    @Query("SELECT * FROM task_presets ORDER BY name ASC")
    suspend fun getAll(): List<TaskPreset>

    /** Get a preset by its ID. */
    @Query("SELECT * FROM task_presets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskPreset?

    /** Delete a preset by its ID. */
    @Query("DELETE FROM task_presets WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Observe all presets (live updates for the list screen). */
    @Query("SELECT * FROM task_presets ORDER BY name ASC")
    fun observeAll(): LiveData<List<TaskPreset>>
}
