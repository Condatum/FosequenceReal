package com.example.amparroproject.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * Represents the status lifecycle of a Wager.
 * - ACTIVE: countdown is running
 * - COMPLETED: user marked as done before deadline
 * - EXECUTED: timer expired — consequence was triggered
 */
enum class WagerStatus {
    ACTIVE,
    COMPLETED,
    EXECUTED
}

/** Room TypeConverter for [WagerStatus] enum. */
class WagerStatusConverter {
    @TypeConverter
    fun fromStatus(status: WagerStatus): String = status.name

    @TypeConverter
    fun toStatus(name: String): WagerStatus = WagerStatus.valueOf(name)
}

/**
 * Room entity representing a user's committed wager.
 *
 * @param id            Auto-generated primary key
 * @param target        The task the user must complete
 * @param timeLimitMinutes  Duration in minutes (from the slider)
 * @param consequence   What the user will lose if they fail
 * @param createdAtEpoch  Timestamp when the wager was created (ms)
 * @param deadlineEpoch   Timestamp when the wager expires (ms)
 * @param status        Current lifecycle state
 */
@Entity(tableName = "wagers")
@TypeConverters(WagerStatusConverter::class, ConsequenceTypeConverter::class)
data class Wager(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val target: String,
    val timeLimitMinutes: Int,
    val consequence: String,
    val consequenceType: ConsequenceType = ConsequenceType.TEXT,
    val consequenceConfig: String = "",  // JSON-serialized ConsequenceConfig
    val createdAtEpoch: Long,
    val deadlineEpoch: Long,
    val status: WagerStatus = WagerStatus.ACTIVE
) {
    /** Remaining milliseconds until deadline. Can be negative if already expired. */
    fun remainingMs(): Long = deadlineEpoch - System.currentTimeMillis()

    /** True if the deadline has already passed. */
    fun isExpired(): Boolean = remainingMs() <= 0L
}
