package com.example.amparroproject.activesequence

import android.os.CountDownTimer
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceTask
import com.example.amparroproject.data.repository.SequenceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Presenter for the Active Sequence execution screen.
 *
 * Owns all business logic: timer management, task progression,
 * failure handling, and abort flow.
 *
 * Uses [CountDownTimer] for per-task countdown, computing
 * remaining time from startedAtEpoch + timeLimitMinutes.
 */
class ActiveSequencePresenter(
    private var view: ActiveSequenceContract.View?,
    private val repository: SequenceRepository
) : ActiveSequenceContract.Presenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var currentSequence: Sequence? = null
    private var currentTask: SequenceTask? = null
    private var allTasks: List<SequenceTask> = emptyList()
    private var countdownTimer: CountDownTimer? = null

    override fun loadSequence(sequenceId: Long) {
        presenterScope.launch {
            try {
                val sequence = withContext(Dispatchers.IO) {
                    repository.getSequenceById(sequenceId)
                } ?: run {
                    view?.showError("Sequence not found.")
                    return@launch
                }

                currentSequence = sequence
                view?.showSequenceInfo(sequence)
                view?.showConsequenceReminder(sequence.masterConsequence)

                loadTasks(sequenceId)
            } catch (e: Exception) {
                view?.showError("Failed to load sequence.")
            }
        }
    }

    private fun loadTasks(sequenceId: Long) {
        presenterScope.launch {
            val tasks = withContext(Dispatchers.IO) {
                repository.getTasksForSequence(sequenceId)
            }
            allTasks = tasks
            val seq = currentSequence ?: return@launch

            // Count completed
            val completed = seq.currentTaskIndex
            view?.updateProgress(completed, seq.totalTasks)
            view?.showChainStatus(tasks)

            // Show current task
            val activeTask = tasks.getOrNull(seq.currentTaskIndex)
            if (activeTask != null) {
                currentTask = activeTask
                view?.showCurrentTask(activeTask, seq.currentTaskIndex + 1)
                startCountdown(activeTask)
            }
        }
    }

    private fun startCountdown(task: SequenceTask) {
        countdownTimer?.cancel()

        val remaining = task.remainingMs() ?: return

        if (remaining <= 0) {
            // Task already expired (e.g., app was closed)
            onTimerExpired()
            return
        }

        countdownTimer = object : CountDownTimer(remaining, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val hours = millisUntilFinished / (1000 * 60 * 60)
                val minutes = (millisUntilFinished % (1000 * 60 * 60)) / (1000 * 60)
                val seconds = (millisUntilFinished % (1000 * 60)) / 1000
                view?.updateCountdown(String.format("%02d:%02d:%02d", hours, minutes, seconds))
            }

            override fun onFinish() {
                onTimerExpired()
            }
        }.start()
    }

    private fun onTimerExpired() {
        val seq = currentSequence ?: return

        presenterScope.launch {
            withContext(Dispatchers.IO) {
                repository.failSequence(seq.id)
            }
            triggerConsequence()
        }
    }

    override fun onObjectiveCompleted() {
        countdownTimer?.cancel()
        val seq = currentSequence ?: return

        presenterScope.launch {
            try {
                val isComplete = withContext(Dispatchers.IO) {
                    repository.completeCurrentTask(seq.id)
                }

                if (isComplete) {
                    // All tasks done — victory!
                    view?.navigateToVictory(seq.id)
                } else {
                    // Advance to next task
                    view?.showChainAdvancing()
                    // Reload sequence state
                    val updatedSeq = withContext(Dispatchers.IO) {
                        repository.getSequenceById(seq.id)
                    }
                    currentSequence = updatedSeq
                    loadTasks(seq.id)
                }
            } catch (e: Exception) {
                view?.showError("Failed to advance. Try again.")
            }
        }
    }

    override fun onAbortRequested() {
        val seq = currentSequence ?: return
        val penalties = if (seq.penaltyMode == PenaltyMode.DISTRIBUTED) {
            seq.getPenaltyList()
        } else {
            emptyList()
        }
        view?.showAbortDialog(seq.currentTaskIndex, seq.totalTasks, seq.masterConsequence, penalties)
    }

    override fun onAbortConfirmed() {
        countdownTimer?.cancel()
        val seq = currentSequence ?: return

        presenterScope.launch {
            withContext(Dispatchers.IO) {
                repository.abortSequence(seq.id)
            }
            triggerConsequence()
        }
    }

    private fun triggerConsequence() {
        val seq = currentSequence ?: return
        val penalties = if (seq.penaltyMode == PenaltyMode.DISTRIBUTED) {
            seq.getPenaltyList()
        } else {
            emptyList()
        }
        view?.navigateToExecution(seq.masterConsequence, penalties, seq.consequenceConfig)
    }

    override fun detach() {
        countdownTimer?.cancel()
        presenterScope.cancel()
        view = null
    }
}
