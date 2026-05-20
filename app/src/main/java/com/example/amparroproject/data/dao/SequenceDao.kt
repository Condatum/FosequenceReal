package com.example.amparroproject.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceStatus
import com.example.amparroproject.data.model.SequenceTask
import com.example.amparroproject.data.model.SeqTaskStatus

/**
 * Data Access Object for [Sequence] and [SequenceTask] entities.
 *
 * All DB interactions for the Batch Sequence feature go through here.
 * Uses @Transaction for operations that span both tables.
 */
@Dao
interface SequenceDao {

    // ── Sequence CRUD ───────────────────────────────────────────────────────────

    /** Inserts a new sequence. Returns the row ID. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSequence(sequence: Sequence): Long

    /** Inserts all tasks for a sequence in one shot. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<SequenceTask>)

    /** Observe the currently active sequence (there can be at most one). */
    @Query("SELECT * FROM sequences WHERE status = 'ACTIVE' LIMIT 1")
    fun observeActiveSequence(): LiveData<Sequence?>

    /** One-shot fetch of the active sequence. */
    @Query("SELECT * FROM sequences WHERE status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveSequence(): Sequence?

    /** Fetch a sequence by ID. */
    @Query("SELECT * FROM sequences WHERE id = :sequenceId LIMIT 1")
    suspend fun getSequenceById(sequenceId: Long): Sequence?

    /** Update sequence status. */
    @Query("UPDATE sequences SET status = :status, completedAtEpoch = :completedAt WHERE id = :sequenceId")
    suspend fun updateSequenceStatus(sequenceId: Long, status: SequenceStatus, completedAt: Long? = null)

    /** Advance the current task index. */
    @Query("UPDATE sequences SET currentTaskIndex = :index WHERE id = :sequenceId")
    suspend fun updateCurrentTaskIndex(sequenceId: Long, index: Int)

    /** Set the started epoch on a sequence. */
    @Query("UPDATE sequences SET startedAtEpoch = :startedAt WHERE id = :sequenceId")
    suspend fun setSequenceStarted(sequenceId: Long, startedAt: Long)

    // ── SequenceTask CRUD ───────────────────────────────────────────────────────

    /** Get all tasks for a sequence, ordered by position. */
    @Query("SELECT * FROM sequence_tasks WHERE sequenceId = :sequenceId ORDER BY orderIndex ASC")
    suspend fun getTasksForSequence(sequenceId: Long): List<SequenceTask>

    /** Observe all tasks for a sequence (live updates for the active screen). */
    @Query("SELECT * FROM sequence_tasks WHERE sequenceId = :sequenceId ORDER BY orderIndex ASC")
    fun observeTasksForSequence(sequenceId: Long): LiveData<List<SequenceTask>>

    /** Update a single task's status. */
    @Query("UPDATE sequence_tasks SET status = :status WHERE id = :taskId")
    suspend fun updateTaskStatus(taskId: Long, status: SeqTaskStatus)

    /** Mark a task as started. */
    @Query("UPDATE sequence_tasks SET status = 'ACTIVE', startedAtEpoch = :startedAt WHERE id = :taskId")
    suspend fun startTask(taskId: Long, startedAt: Long)

    /** Mark a task as cleared. */
    @Query("UPDATE sequence_tasks SET status = 'CLEARED', completedAtEpoch = :completedAt WHERE id = :taskId")
    suspend fun clearTask(taskId: Long, completedAt: Long)

    /** Mark a task as failed. */
    @Query("UPDATE sequence_tasks SET status = 'FAILED', completedAtEpoch = :completedAt WHERE id = :taskId")
    suspend fun failTask(taskId: Long, completedAt: Long)

    /** Get the current active task for a sequence. */
    @Query("SELECT * FROM sequence_tasks WHERE sequenceId = :sequenceId AND status = 'ACTIVE' LIMIT 1")
    suspend fun getActiveTask(sequenceId: Long): SequenceTask?

    // ── Compound Operations ─────────────────────────────────────────────────────

    /**
     * Creates a full sequence with all its tasks in a single transaction.
     * Returns the sequence ID.
     */
    @Transaction
    suspend fun createSequenceWithTasks(sequence: Sequence, tasks: List<SequenceTask>): Long {
        val seqId = insertSequence(sequence)
        val tasksWithSeqId = tasks.map { it.copy(sequenceId = seqId) }
        insertTasks(tasksWithSeqId)
        return seqId
    }
}
