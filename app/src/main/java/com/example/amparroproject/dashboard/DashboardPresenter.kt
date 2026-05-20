package com.example.amparroproject.dashboard

import androidx.lifecycle.LiveData
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.repository.SequenceRepository
import com.example.amparroproject.data.repository.WagerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Presenter for the Active Reckoning Dashboard.
 *
 * Observes the active wager LiveData stream from the repository
 * and drives the View to render the list. When a wager's timer expires,
 * the adapter notifies this Presenter, which updates the DB status and
 * instructs the View to open the Execution screen.
 *
 * Also checks for active sequences and locks out single wager creation
 * when a sequence is in progress.
 */
class DashboardPresenter(
    private var view: DashboardContract.View?,
    private val repository: WagerRepository,
    private val sequenceRepository: SequenceRepository
) : DashboardContract.Presenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * Returns the LiveData stream for the Activity to observe.
     * The Activity passes wager list updates back to [onWagersUpdated].
     */
    fun getActiveWagersLiveData(): LiveData<List<Wager>> = repository.activeWagers

    override fun loadActiveWagers() {
        // LiveData observation is set up in the Activity.
        // This method is a hook for any one-time initialization if needed.
    }

    /**
     * Called by the Activity's LiveData observer when the wager list changes.
     */
    fun onWagersUpdated(wagers: List<Wager>) {
        if (wagers.isEmpty()) {
            view?.showEmptyState()
        } else {
            view?.hideEmptyState()
            view?.showWagers(wagers)
        }
    }

    fun openWagerCreation() {
        view?.openWagerCreation()
    }

    override fun onWagerExpired(wagerId: Long, consequence: String) {
        presenterScope.launch {
            try {
                launch(Dispatchers.IO) { repository.executeWager(wagerId) }
                view?.openExecutionScreen(wagerId, consequence)
            } catch (e: Exception) {
                view?.openExecutionScreen(wagerId, consequence)
            }
        }
    }

    fun onWagerCompleted(wagerId: Long) {
        presenterScope.launch {
            launch(Dispatchers.IO) { repository.completeWager(wagerId) }
        }
    }

    override fun checkSequenceStatus() {
        presenterScope.launch {
            val activeSeq = withContext(Dispatchers.IO) {
                sequenceRepository.getActiveSequence()
            }
            if (activeSeq != null) {
                view?.showSequenceLockout(activeSeq.id)
                view?.setWagerCreationEnabled(false)
            } else {
                view?.hideSequenceLockout()
                view?.setWagerCreationEnabled(true)
            }
        }
    }

    override fun detach() {
        presenterScope.cancel()
        view = null
    }
}

