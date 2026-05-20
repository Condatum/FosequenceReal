package com.example.amparroproject.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * The type of batch sequence — determines time bounds and task limits.
 * - SHORT_TERM: 1–5 hours total, max 8 tasks
 * - LOCKED_IN:  1–7 days total, max 15 tasks
 */
enum class SequenceType {
    SHORT_TERM,
    LOCKED_IN
}

/**
 * How penalties are applied on failure/abort.
 * - DISTRIBUTED: multiple smaller penalties triggered
 * - SINGLE: one master consequence triggered
 */
enum class PenaltyMode {
    DISTRIBUTED,
    SINGLE
}

/**
 * Lifecycle status of a Sequence.
 * - ACTIVE:    sequence is in progress, tasks being worked through
 * - COMPLETED: all tasks cleared successfully
 * - FAILED:    a task timer expired — consequence triggered
 * - ABORTED:   user quit early — consequence triggered
 */
enum class SequenceStatus {
    ACTIVE,
    COMPLETED,
    FAILED,
    ABORTED
}

/** Room TypeConverter for [SequenceType] enum. */
class SequenceTypeConverter {
    @TypeConverter
    fun fromType(type: SequenceType): String = type.name

    @TypeConverter
    fun toType(name: String): SequenceType = SequenceType.valueOf(name)
}

/** Room TypeConverter for [PenaltyMode] enum. */
class PenaltyModeConverter {
    @TypeConverter
    fun fromMode(mode: PenaltyMode): String = mode.name

    @TypeConverter
    fun toMode(name: String): PenaltyMode = PenaltyMode.valueOf(name)
}

/** Room TypeConverter for [SequenceStatus] enum. */
class SequenceStatusConverter {
    @TypeConverter
    fun fromStatus(status: SequenceStatus): String = status.name

    @TypeConverter
    fun toStatus(name: String): SequenceStatus = SequenceStatus.valueOf(name)
}

/**
 * Room entity representing a batch sequence of chained tasks.
 *
 * A Sequence groups multiple [SequenceTask] rows under a shared
 * consequence. Tasks are executed in order — no skipping.
 *
 * @param id                     Auto-generated primary key
 * @param title                  User-defined name for the sequence
 * @param type                   SHORT_TERM or LOCKED_IN
 * @param masterConsequence      The big punishment if chain breaks
 * @param penaltyMode            DISTRIBUTED or SINGLE
 * @param distributedPenalties   Comma-separated list of smaller penalties (used when DISTRIBUTED)
 * @param status                 Current lifecycle state
 * @param currentTaskIndex       Which task is currently active (0-based)
 * @param totalTasks             Total number of tasks in the sequence
 * @param createdAtEpoch         When the sequence was created (ms)
 * @param startedAtEpoch         When the sequence was locked in and started (ms)
 * @param completedAtEpoch       When the sequence was completed/failed/aborted (ms)
 */
@Entity(tableName = "sequences")
@TypeConverters(
    SequenceTypeConverter::class,
    PenaltyModeConverter::class,
    SequenceStatusConverter::class,
    ConsequenceTypeConverter::class
)
data class Sequence(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val type: SequenceType,
    val masterConsequence: String,
    val consequenceType: ConsequenceType = ConsequenceType.TEXT,
    val consequenceConfig: String = "",  // JSON-serialized ConsequenceConfig
    val penaltyMode: PenaltyMode,
    val distributedPenalties: String = "", // comma-separated
    val status: SequenceStatus = SequenceStatus.ACTIVE,
    val currentTaskIndex: Int = 0,
    val totalTasks: Int = 0,
    val createdAtEpoch: Long,
    val startedAtEpoch: Long? = null,
    val completedAtEpoch: Long? = null
) {
    /** Parse the comma-separated distributed penalties into a list. */
    fun getPenaltyList(): List<String> {
        return if (distributedPenalties.isBlank()) emptyList()
        else distributedPenalties.split("|||").map { it.trim() }.filter { it.isNotBlank() }
    }
}
