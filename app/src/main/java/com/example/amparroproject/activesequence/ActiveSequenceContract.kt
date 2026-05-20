package com.example.amparroproject.activesequence

import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceTask

/**
 * MVP Contract for the Active Sequence execution screen.
 *
 * The user sees only the current task, a countdown timer,
 * and the chain status. No skipping, no choosing.
 */
interface ActiveSequenceContract {

    interface View {
        /** Display the sequence header info (title, type). */
        fun showSequenceInfo(sequence: Sequence)

        /** Update the progress bar and label. */
        fun updateProgress(completed: Int, total: Int)

        /** Show the current task details. */
        fun showCurrentTask(task: SequenceTask, taskNumber: Int)

        /** Update the countdown timer display. */
        fun updateCountdown(timeString: String)

        /** Show the chain status list (all tasks with their statuses). */
        fun showChainStatus(tasks: List<SequenceTask>)

        /** Show the master consequence reminder at the bottom. */
        fun showConsequenceReminder(consequence: String)

        /** Navigate to the Victory screen. */
        fun navigateToVictory(sequenceId: Long)

        /** Navigate to the Execution (failure) screen. */
        fun navigateToExecution(consequence: String, penaltyList: List<String>, consequenceConfigJson: String = "")

        /** Show a brief "CHAIN ADVANCING..." interstitial. */
        fun showChainAdvancing()

        /** Show an error message. */
        fun showError(message: String)

        /** Show the abort confirmation dialog. */
        fun showAbortDialog(completedCount: Int, totalCount: Int, consequence: String, penaltyList: List<String>)
    }

    interface Presenter {
        /** Load the sequence data and start the timer. */
        fun loadSequence(sequenceId: Long)

        /** Called when user taps "OBJECTIVE COMPLETE". */
        fun onObjectiveCompleted()

        /** Called when user taps the abort button. */
        fun onAbortRequested()

        /** Called when user confirms abort in the dialog. */
        fun onAbortConfirmed()

        /** Release View reference and cancel timers. */
        fun detach()
    }
}
