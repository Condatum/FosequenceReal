package com.example.amparroproject.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.model.WagerStatus

/**
 * Data Access Object for [Wager] entities.
 *
 * All DB interactions for the Wager feature go through this interface.
 * Room generates the implementation at compile time.
 */
@Dao
interface WagerDao {

    /**
     * Inserts a new wager. Returns the row ID of the newly inserted entity.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWager(wager: Wager): Long

    /**
     * Observes all currently ACTIVE wagers as a LiveData stream.
     * Ordered by deadline ascending (closest deadline first — most urgent at top).
     */
    @Query("SELECT * FROM wagers WHERE status = 'ACTIVE' ORDER BY deadlineEpoch ASC")
    fun observeActiveWagers(): LiveData<List<Wager>>

    /**
     * One-shot fetch of all active wagers (for use in coroutines/suspend contexts).
     */
    @Query("SELECT * FROM wagers WHERE status = 'ACTIVE' ORDER BY deadlineEpoch ASC")
    suspend fun getActiveWagers(): List<Wager>

    /**
     * Fetches a single wager by ID. Returns null if not found.
     */
    @Query("SELECT * FROM wagers WHERE id = :wagerId LIMIT 1")
    suspend fun getWagerById(wagerId: Long): Wager?

    /**
     * Updates the status of a specific wager (e.g., ACTIVE → EXECUTED).
     */
    @Query("UPDATE wagers SET status = :status WHERE id = :wagerId")
    suspend fun updateWagerStatus(wagerId: Long, status: WagerStatus)

    /**
     * Deletes all wagers — useful for dev/testing. Not exposed in production UI.
     */
    @Query("DELETE FROM wagers")
    suspend fun nukeAll()
}
