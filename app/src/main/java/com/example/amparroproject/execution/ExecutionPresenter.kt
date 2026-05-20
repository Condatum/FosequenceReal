package com.example.amparroproject.execution

import com.example.amparroproject.data.repository.WagerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Presenter for the Execution (Failure) screen.
 *
 * Fetches the failed wager from the DB (in case it arrived via Intent extras),
 * drives the View to display the consequence, and handles the acknowledge action.
 */
class ExecutionPresenter(
    private var view: ExecutionContract.View?,
    private val repository: WagerRepository
) : ExecutionContract.Presenter {

    override fun loadFailedWager(wagerId: Long) {
        view?.showLoading()

        CoroutineScope(Dispatchers.Main + SupervisorJob()).launch {
            try {
                val wager = withContext(Dispatchers.IO) {
                    repository.getWagerById(wagerId)
                }

                view?.hideLoading()

                if (wager != null) {
                    view?.showFailedTarget(wager.target)
                    view?.showConsequence(wager.consequence)
                } else {
                    view?.showError("Wager not found.")
                }
            } catch (e: Exception) {
                view?.hideLoading()
                view?.showError("Failed to load wager details.")
            }
        }
    }

    override fun onAcknowledgeClicked() {
        view?.returnToDashboard()
    }

    override fun detach() {
        view = null
    }
}
