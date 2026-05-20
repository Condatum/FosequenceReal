package com.example.amparroproject.execution

import com.example.amparroproject.data.model.Wager

/**
 * MVP Contract for the Execution (Failure) screen feature.
 */
interface ExecutionContract {

    interface View {
        /** Display the consequence text that was just triggered. */
        fun showConsequence(consequence: String)

        /** Display the target task that was failed. */
        fun showFailedTarget(target: String)

        /** Show loading state while fetching wager data. */
        fun showLoading()

        /** Hide loading state. */
        fun hideLoading()

        /** Navigate back to the Dashboard (after user acknowledges). */
        fun returnToDashboard()

        /** Show an error if the wager could not be retrieved. */
        fun showError(message: String)
    }

    interface Presenter {
        /**
         * Load the failed wager by ID, update its status to EXECUTED in the DB,
         * then drive the View to display the consequence.
         */
        fun loadFailedWager(wagerId: Long)

        /** Called when the user taps "ACKNOWLEDGE YOUR FAILURE". */
        fun onAcknowledgeClicked()

        /** Release View reference. */
        fun detach()
    }
}
