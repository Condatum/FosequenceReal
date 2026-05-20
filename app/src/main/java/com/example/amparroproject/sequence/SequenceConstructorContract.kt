package com.example.amparroproject.sequence

import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.SequenceType

/**
 * MVP Contract for the Sequence Constructor screen.
 *
 * Defines the strict interface boundary between the View (Activity)
 * and the Presenter (business logic). Zero business logic in the View.
 */
interface SequenceConstructorContract {

    interface View {
        /** Update the objectives header counter (e.g., "// OBJECTIVES [3/8]"). */
        fun updateObjectivesHeader(current: Int, max: Int)

        /** Show a Toast error message. */
        fun showError(message: String)

        /** Navigate to the Active Sequence screen after locking in. */
        fun navigateToActiveSequence(sequenceId: Long)

        /** Update the visual state of the protocol type toggle. */
        fun updateTypeToggle(selectedType: SequenceType)

        /** Update the visual state of the penalty mode toggle. */
        fun updatePenaltyModeToggle(selectedMode: PenaltyMode)

        /** Show or hide the distributed penalties section. */
        fun showDistributedPenaltiesSection(visible: Boolean)

        /** Enable or disable the lock-in button. */
        fun setLockButtonEnabled(enabled: Boolean)

        /** Close the screen (abort). */
        fun closeScreen()
    }

    interface Presenter {
        /** Called when SHORT_TERM type is selected. */
        fun onTypeShortTermSelected()

        /** Called when LOCKED_IN type is selected. */
        fun onTypeLockedInSelected()

        /** Called when DISTRIBUTED penalty mode is selected. */
        fun onPenaltyDistributedSelected()

        /** Called when SINGLE penalty mode is selected. */
        fun onPenaltySingleSelected()

        /** Called when user taps LOCK IN SEQUENCE. */
        fun onLockInClicked(
            title: String,
            consequenceConfig: ConsequenceConfig,
            tasks: List<Pair<String, Int>>, // (description, timeLimitMinutes)
            distributedPenalties: List<String>
        )

        /** Called when task count changes (add/remove). */
        fun onTaskCountChanged(count: Int)

        /** Returns the currently selected type. */
        fun getSelectedType(): SequenceType

        /** Returns max tasks for the currently selected type. */
        fun getMaxTasks(): Int

        /** Release View reference to avoid memory leaks. */
        fun detach()
    }
}
