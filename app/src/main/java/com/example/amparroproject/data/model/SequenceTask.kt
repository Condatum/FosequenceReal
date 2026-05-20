package com.example.amparroproject.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * Status lifecycle of an individual task within a Sequence.
 * - PENDING:  not yet started
 * - ACTIVE:   currently being worked on (countdown running)
 * - CLEARED:  user completed the task
 * - FAILED:   timer expired on this task
 */
enum class SeqTaskStatus {
    PENDING,
    ACTIVE,
    CLEARED,
    FAILED
}

/** Room TypeConverter for [SeqTaskStatus] enum. */
class SeqTaskStatusConverter {
    @TypeConverter
    fun fromStatus(status: SeqTaskStatus): String = status.name

    @TypeConverter
    fun toStatus(name: String): SeqTaskStatus = SeqTaskStatus.valueOf(name)
}

/**
 * Room entity representing a single task within a [Sequence].
 *
 * Tasks are ordered by [orderIndex] and executed sequentially.
 * Each task has its own time limit and countdown.
 *
 * @param id               Auto-generated primary key
 * @param sequenceId       FK to the parent Sequence
 * @param orderIndex       Position in the chain (0-based)
 * @param description      What the user must do
 * @param timeLimitMinutes Per-task time limit
 * @param status           Current lifecycle state
 * @param startedAtEpoch   When this task became ACTIVE (ms)
 * @param completedAtEpoch When this task was CLEARED or FAILED (ms)
 */
@Entity(
    tableName = "sequence_tasks",
    foreignKeys = [
        ForeignKey(
            entity = Sequence::class,
            parentColumns = ["id"],
            childColumns = ["sequenceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sequenceId"])]
)
@TypeConverters(SeqTaskStatusConverter::class)
data class SequenceTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sequenceId: Long,
    val orderIndex: Int,
    val description: String,
    val timeLimitMinutes: Int,
    val status: SeqTaskStatus = SeqTaskStatus.PENDING,
    val startedAtEpoch: Long? = null,
    val completedAtEpoch: Long? = null
) {
    /**
     * Remaining milliseconds for this task.
     * Returns null if the task hasn't started yet.
     * Can be negative if already expired.
     */
    fun remainingMs(): Long? {
        val started = startedAtEpoch ?: return null
        val deadline = started + (timeLimitMinutes * 60 * 1000L)
        return deadline - System.currentTimeMillis()
    }

    /** True if this task's deadline has passed. */
    fun isExpired(): Boolean {
        val remaining = remainingMs() ?: return false
        return remaining <= 0L
    }
}
