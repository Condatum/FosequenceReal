package com.example.amparroproject.data.repository

import androidx.lifecycle.LiveData
import com.example.amparroproject.data.dao.SequenceDao
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceStatus
import com.example.amparroproject.data.model.SequenceTask
import com.example.amparroproject.data.model.SequenceType
import com.example.amparroproject.data.model.SeqTaskStatus

/**
 * Repository that abstracts the data source (Room DAO) for the
 * Batch Sequence feature. Presenters depend on this, not on
 * [SequenceDao] directly.
 */
class SequenceRepository(private val sequenceDao: SequenceDao) {

    /** LiveData stream of the currently active sequence (or null). */
    val activeSequence: LiveData<Sequence?> = sequenceDao.observeActiveSequence()

    /**
     * Creates a new sequence with all its tasks in a single transaction.
     * Sets the first task to ACTIVE and records start time.
     *
     * @return The ID of the newly created sequence.
     */
    suspend fun createAndStartSequence(
        title: String,
        type: SequenceType,
        masterConsequence: String,
        consequenceConfig: ConsequenceConfig = ConsequenceConfig(),
        penaltyMode: PenaltyMode,
        distributedPenalties: List<String>,
        taskDescriptions: List<Pair<String, Int>> // (description, timeLimitMinutes)
    ): Long {
        val now = System.currentTimeMillis()

        val sequence = Sequence(
            title = title.trim(),
            type = type,
            masterConsequence = masterConsequence.trim(),
            consequenceType = consequenceConfig.type,
            consequenceConfig = consequenceConfig.toJson(),
            penaltyMode = penaltyMode,
            distributedPenalties = distributedPenalties.joinToString("|||"),
            status = SequenceStatus.ACTIVE,
            currentTaskIndex = 0,
            totalTasks = taskDescriptions.size,
            createdAtEpoch = now,
            startedAtEpoch = now
        )

        val tasks = taskDescriptions.mapIndexed { index, (desc, minutes) ->
            SequenceTask(
                sequenceId = 0L, // will be replaced in @Transaction
                orderIndex = index,
                description = desc.trim(),
                timeLimitMinutes = minutes,
                status = if (index == 0) SeqTaskStatus.ACTIVE else SeqTaskStatus.PENDING,
                startedAtEpoch = if (index == 0) now else null
            )
        }

        return sequenceDao.createSequenceWithTasks(sequence, tasks)
    }

    /** Fetch all tasks for a given sequence. */
    suspend fun getTasksForSequence(sequenceId: Long): List<SequenceTask> {
        return sequenceDao.getTasksForSequence(sequenceId)
    }

    /** Observe tasks for a sequence (live updates). */
    fun observeTasksForSequence(sequenceId: Long): LiveData<List<SequenceTask>> {
        return sequenceDao.observeTasksForSequence(sequenceId)
    }

    /** Get the currently active sequence (one-shot). */
    suspend fun getActiveSequence(): Sequence? {
        return sequenceDao.getActiveSequence()
    }

    /** Get a sequence by ID. */
    suspend fun getSequenceById(sequenceId: Long): Sequence? {
        return sequenceDao.getSequenceById(sequenceId)
    }

    /** Get the current active task within a sequence. */
    suspend fun getActiveTask(sequenceId: Long): SequenceTask? {
        return sequenceDao.getActiveTask(sequenceId)
    }

    /**
     * Mark the current task as CLEARED and advance to the next task.
     * If there are no more tasks, marks the sequence as COMPLETED.
     *
     * @return true if the sequence is now complete, false if there are more tasks.
     */
    suspend fun completeCurrentTask(sequenceId: Long): Boolean {
        val now = System.currentTimeMillis()
        val sequence = sequenceDao.getSequenceById(sequenceId) ?: return false
        val tasks = sequenceDao.getTasksForSequence(sequenceId)
        val currentTask = tasks.getOrNull(sequence.currentTaskIndex) ?: return false

        // Mark current task as cleared
        sequenceDao.clearTask(currentTask.id, now)

        val nextIndex = sequence.currentTaskIndex + 1
        return if (nextIndex >= sequence.totalTasks) {
            // All tasks done — sequence complete!
            sequenceDao.updateSequenceStatus(sequenceId, SequenceStatus.COMPLETED, now)
            true
        } else {
            // Advance to next task
            sequenceDao.updateCurrentTaskIndex(sequenceId, nextIndex)
            val nextTask = tasks[nextIndex]
            sequenceDao.startTask(nextTask.id, now)
            false
        }
    }

    /**
     * Fail the current task and the entire sequence.
     * Called when a task timer expires.
     */
    suspend fun failSequence(sequenceId: Long) {
        val now = System.currentTimeMillis()
        val sequence = sequenceDao.getSequenceById(sequenceId) ?: return
        val tasks = sequenceDao.getTasksForSequence(sequenceId)
        val currentTask = tasks.getOrNull(sequence.currentTaskIndex)

        // Fail the current task
        currentTask?.let { sequenceDao.failTask(it.id, now) }

        // Fail the entire sequence
        sequenceDao.updateSequenceStatus(sequenceId, SequenceStatus.FAILED, now)
    }

    /**
     * Abort the sequence (user quit early).
     * Identical outcome to failure — consequence triggered.
     */
    suspend fun abortSequence(sequenceId: Long) {
        val now = System.currentTimeMillis()
        sequenceDao.updateSequenceStatus(sequenceId, SequenceStatus.ABORTED, now)
    }
}
