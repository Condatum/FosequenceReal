package com.example.amparroproject.wager

import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.repository.WagerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Presenter for the Wager creation screen.
 *
 * Owns all business logic: input validation, deadline calculation,
 * and database persistence via [WagerRepository].
 *
 * Lifecycle: create with [WagerActivity], detach on [Activity.onDestroy].
 */
class WagerPresenter(
    private var view: WagerContract.View?,
    private val repository: WagerRepository
) : WagerContract.Presenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onTimeLimitChanged(minutes: Int) {
        view?.updateTimeLimitDisplay(minutes)
    }

    override fun onCommitClicked(target: String, timeLimitMinutes: Int, consequenceConfig: ConsequenceConfig) {
        if (!validateInputs(target, consequenceConfig)) return

        view?.setCommitButtonEnabled(false)
        view?.clearErrors()

        val now = System.currentTimeMillis()
        val deadlineEpoch = now + (timeLimitMinutes * 60 * 1000L)

        val wager = Wager(
            target = target.trim(),
            timeLimitMinutes = timeLimitMinutes,
            consequence = consequenceConfig.displaySummary(),
            consequenceType = consequenceConfig.type,
            consequenceConfig = consequenceConfig.toJson(),
            createdAtEpoch = now,
            deadlineEpoch = deadlineEpoch
        )

        presenterScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.createWager(wager)
                }
                view?.navigateToDashboard()
            } catch (e: Exception) {
                view?.setCommitButtonEnabled(true)
                view?.showError("Failed to commit wager. Try again.")
            }
        }
    }

    /**
     * Validates the target and consequence config.
     * @return true if all inputs are valid.
     */
    private fun validateInputs(target: String, consequenceConfig: ConsequenceConfig): Boolean {
        var isValid = true
        view?.clearErrors()

        if (target.isBlank()) {
            view?.showFieldError(
                WagerContract.Field.TARGET,
                "State your target. No blank commitments."
            )
            isValid = false
        }

        // Validate consequence based on type
        when (consequenceConfig.type) {
            ConsequenceType.TEXT -> {
                if (consequenceConfig.textContent.isBlank()) {
                    view?.showFieldError(
                        WagerContract.Field.CONSEQUENCE,
                        "Configure your consequence. Comfort is the enemy."
                    )
                    isValid = false
                }
            }
            ConsequenceType.AUDIO -> {
                if (consequenceConfig.audioFilePath.isBlank()) {
                    view?.showFieldError(
                        WagerContract.Field.CONSEQUENCE,
                        "Select an audio file for the consequence."
                    )
                    isValid = false
                }
            }
            ConsequenceType.SMS -> {
                if (consequenceConfig.smsRecipientNumber.isBlank() || consequenceConfig.smsMessage.isBlank()) {
                    view?.showFieldError(
                        WagerContract.Field.CONSEQUENCE,
                        "Configure SMS recipient and message."
                    )
                    isValid = false
                }
            }
        }

        return isValid
    }

    override fun detach() {
        presenterScope.cancel()
        view = null
    }
}
