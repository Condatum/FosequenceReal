package com.example.amparroproject.wager

import com.example.amparroproject.data.model.ConsequenceConfig

/**
 * MVP Contract for the Wager creation feature.
 *
 * Defines the strict interface boundary between the View (Activity)
 * and the Presenter (business logic). Neither side holds a direct
 * reference to the other's concrete class — only these interfaces.
 */
interface WagerContract {

    /**
     * The View is responsible for rendering UI and forwarding user events
     * to the Presenter. It holds zero business logic.
     */
    interface View {
        /** Show a validation error for a specific field. */
        fun showFieldError(field: Field, message: String)

        /** Clear all validation errors. */
        fun clearErrors()

        /** Enable or disable the COMMIT button. */
        fun setCommitButtonEnabled(enabled: Boolean)

        /** Navigate to the Dashboard screen after successful commit. */
        fun navigateToDashboard()

        /** Update the time limit display label (e.g., "45 MIN"). */
        fun updateTimeLimitDisplay(minutes: Int)

        /** Show a generic error message (e.g., DB failure). */
        fun showError(message: String)
    }

    /**
     * The Presenter contains all business logic and orchestrates
     * data operations via the Repository.
     */
    interface Presenter {
        /** Called when the COMMIT button is tapped. */
        fun onCommitClicked(target: String, timeLimitMinutes: Int, consequenceConfig: ConsequenceConfig)

        /** Called when the time limit slider value changes. */
        fun onTimeLimitChanged(minutes: Int)

        /**
         * Called when the Activity is destroyed.
         * Presenter must null out its View reference to prevent memory leaks.
         */
        fun detach()
    }

    /** Identifies which input field a validation error applies to. */
    enum class Field { TARGET, CONSEQUENCE }
}
