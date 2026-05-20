package com.example.amparroproject.sequence

import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.SequenceType
import com.example.amparroproject.data.repository.SequenceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Presenter for the Sequence Constructor screen.
 *
 * Owns all business logic: type selection, penalty mode,
 * input validation, and sequence creation via [SequenceRepository].
 */
class SequenceConstructorPresenter(
    private var view: SequenceConstructorContract.View?,
    private val repository: SequenceRepository
) : SequenceConstructorContract.Presenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var selectedType: SequenceType = SequenceType.SHORT_TERM
    private var selectedPenaltyMode: PenaltyMode = PenaltyMode.SINGLE

    companion object {
        const val MAX_TASKS_SHORT_TERM = 8
        const val MAX_TASKS_LOCKED_IN = 15
        const val MIN_TASKS = 2
    }

    override fun onTypeShortTermSelected() {
        selectedType = SequenceType.SHORT_TERM
        view?.updateTypeToggle(selectedType)
    }

    override fun onTypeLockedInSelected() {
        selectedType = SequenceType.LOCKED_IN
        view?.updateTypeToggle(selectedType)
    }

    override fun onPenaltyDistributedSelected() {
        selectedPenaltyMode = PenaltyMode.DISTRIBUTED
        view?.updatePenaltyModeToggle(selectedPenaltyMode)
        view?.showDistributedPenaltiesSection(true)
    }

    override fun onPenaltySingleSelected() {
        selectedPenaltyMode = PenaltyMode.SINGLE
        view?.updatePenaltyModeToggle(selectedPenaltyMode)
        view?.showDistributedPenaltiesSection(false)
    }

    override fun onTaskCountChanged(count: Int) {
        val max = getMaxTasks()
        view?.updateObjectivesHeader(count, max)
    }

    override fun getSelectedType(): SequenceType = selectedType

    override fun getMaxTasks(): Int {
        return when (selectedType) {
            SequenceType.SHORT_TERM -> MAX_TASKS_SHORT_TERM
            SequenceType.LOCKED_IN -> MAX_TASKS_LOCKED_IN
        }
    }

    override fun onLockInClicked(
        title: String,
        consequenceConfig: ConsequenceConfig,
        tasks: List<Pair<String, Int>>,
        distributedPenalties: List<String>
    ) {
        // Validate inputs
        if (title.isBlank()) {
            view?.showError("Sequence title cannot be empty.")
            return
        }

        // Validate consequence based on type
        when (consequenceConfig.type) {
            ConsequenceType.TEXT -> {
                if (consequenceConfig.textContent.isBlank()) {
                    view?.showError("Configure a consequence before locking in.")
                    return
                }
            }
            ConsequenceType.AUDIO -> {
                if (consequenceConfig.audioFilePath.isBlank()) {
                    view?.showError("Select an audio file for the consequence.")
                    return
                }
            }
            ConsequenceType.SMS -> {
                if (consequenceConfig.smsRecipientNumber.isBlank() || consequenceConfig.smsMessage.isBlank()) {
                    view?.showError("Configure SMS recipient and message.")
                    return
                }
            }
        }

        if (tasks.size < MIN_TASKS) {
            view?.showError("Minimum $MIN_TASKS objectives required.")
            return
        }

        if (tasks.size > getMaxTasks()) {
            view?.showError("Maximum ${getMaxTasks()} objectives for this type.")
            return
        }

        // Validate each task
        for ((index, task) in tasks.withIndex()) {
            if (task.first.isBlank()) {
                view?.showError("Objective ${index + 1} has no description.")
                return
            }
            // Check for duplicate descriptions (case-insensitive)
            val duplicateIndex = tasks.subList(0, index)
                .indexOfFirst { it.first.trim().equals(task.first.trim(), ignoreCase = true) }
            if (duplicateIndex >= 0) {
                view?.showError("Objective ${index + 1} duplicates objective ${duplicateIndex + 1}.")
                return
            }
            if (task.second <= 0) {
                view?.showError("Objective ${index + 1} has invalid time limit.")
                return
            }
        }

        // Validate total time bounds
        val totalMinutes = tasks.sumOf { it.second }
        when (selectedType) {
            SequenceType.SHORT_TERM -> {
                if (totalMinutes < 60 || totalMinutes > 300) {
                    view?.showError("Short-Term Sprint must be 1–5 hours total. Currently: ${totalMinutes}min")
                    return
                }
            }
            SequenceType.LOCKED_IN -> {
                val totalHours = totalMinutes / 60.0
                if (totalHours < 24 || totalHours > 168) {
                    view?.showError("Locked-In Siege must be 1–7 days total. Currently: ${String.format("%.1f", totalHours)}h")
                    return
                }
            }
        }

        // Validate distributed penalties if mode is DISTRIBUTED
        if (selectedPenaltyMode == PenaltyMode.DISTRIBUTED) {
            val validPenalties = distributedPenalties.filter { it.isNotBlank() }
            if (validPenalties.size < 2) {
                view?.showError("At least 2 distributed penalties required.")
                return
            }
        }

        view?.setLockButtonEnabled(false)

        // Build the master consequence display text
        val masterConsequenceText = consequenceConfig.displaySummary()

        presenterScope.launch {
            try {
                val seqId = withContext(Dispatchers.IO) {
                    repository.createAndStartSequence(
                        title = title,
                        type = selectedType,
                        masterConsequence = masterConsequenceText,
                        consequenceConfig = consequenceConfig,
                        penaltyMode = selectedPenaltyMode,
                        distributedPenalties = if (selectedPenaltyMode == PenaltyMode.DISTRIBUTED)
                            distributedPenalties.filter { it.isNotBlank() }
                        else emptyList(),
                        taskDescriptions = tasks
                    )
                }
                view?.navigateToActiveSequence(seqId)
            } catch (e: Exception) {
                view?.setLockButtonEnabled(true)
                view?.showError("Failed to create sequence. Try again.")
            }
        }
    }

    override fun detach() {
        presenterScope.cancel()
        view = null
    }
}
