package com.example.amparroproject.data.repository

import androidx.lifecycle.LiveData
import com.example.amparroproject.data.dao.WagerDao
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.model.WagerStatus

/**
 * Repository that abstracts the data source (Room DAO) from the Presenters.
 *
 * Presenters depend on this class, not on [WagerDao] directly,
 * enabling easier unit testing via mocking.
 */
class WagerRepository(private val wagerDao: WagerDao) {

    /**
     * LiveData stream of all ACTIVE wagers. Presenters observe this
     * to reactively update the Dashboard.
     */
    val activeWagers: LiveData<List<Wager>> = wagerDao.observeActiveWagers()

    /**
     * Inserts a new wager into the database.
     * @return The row ID of the newly inserted wager.
     */
    suspend fun createWager(wager: Wager): Long = wagerDao.insertWager(wager)

    /**
     * Fetches a single wager by its ID. Returns null if not found.
     */
    suspend fun getWagerById(wagerId: Long): Wager? = wagerDao.getWagerById(wagerId)

    /**
     * Marks a wager as EXECUTED (consequence triggered due to timer expiry).
     */
    suspend fun executeWager(wagerId: Long) {
        wagerDao.updateWagerStatus(wagerId, WagerStatus.EXECUTED)
    }

    /**
     * Marks a wager as COMPLETED (user finished the task before deadline).
     */
    suspend fun completeWager(wagerId: Long) {
        wagerDao.updateWagerStatus(wagerId, WagerStatus.COMPLETED)
    }
}
