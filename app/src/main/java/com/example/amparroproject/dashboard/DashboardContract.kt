package com.example.amparroproject.dashboard

import com.example.amparroproject.data.model.Wager

/**
 * MVP Contract for the Active Reckoning Dashboard feature.
 */
interface DashboardContract {

    interface View {
        /** Render the list of active wagers. */
        fun showWagers(wagers: List<Wager>)

        /** Show the empty state when there are no active wagers. */
        fun showEmptyState()

        /** Hide the empty state. */
        fun hideEmptyState()

        /**
         * Launch the Execution (failure) screen for the given wager ID.
         * Called when a countdown timer hits zero.
         */
        fun openExecutionScreen(wagerId: Long, consequence: String)

        /** Navigate to the Wager creation screen. */
        fun openWagerCreation()

        /** Navigate to the Sequence Constructor screen. */
        fun openSequenceConstructor()

        /** Navigate to the Active Sequence screen. */
        fun openActiveSequence(sequenceId: Long)

        /** Show the sequence lockout banner and resume button. */
        fun showSequenceLockout(sequenceId: Long)

        /** Hide the sequence lockout banner and resume button. */
        fun hideSequenceLockout()

        /** Enable or disable single wager creation buttons. */
        fun setWagerCreationEnabled(enabled: Boolean)
    }

    interface Presenter {
        /** Begin observing active wagers from the repository. */
        fun loadActiveWagers()

        /**
         * Called by the adapter when a wager's countdown reaches zero.
         * Presenter will update DB status and trigger the execution screen.
         */
        fun onWagerExpired(wagerId: Long, consequence: String)

        /** Check if a sequence is currently active and lock out if so. */
        fun checkSequenceStatus()

        /** Release View reference to avoid memory leaks. */
        fun detach()
    }
}

