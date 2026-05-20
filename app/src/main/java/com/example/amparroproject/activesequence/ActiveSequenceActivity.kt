package com.example.amparroproject.activesequence

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.R
import com.example.amparroproject.dashboard.DashboardActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.Sequence
import com.example.amparroproject.data.model.SequenceTask
import com.example.amparroproject.data.model.SequenceType
import com.example.amparroproject.data.model.SeqTaskStatus
import com.example.amparroproject.data.repository.SequenceRepository
import com.example.amparroproject.databinding.ActivityActiveSequenceBinding
import com.example.amparroproject.execution.ExecutionActivity

/**
 * Full-screen execution view for an active Sequence.
 *
 * Shows only the current task, countdown timer, chain status,
 * and a "complete" button. No skipping, no choosing.
 *
 * Implements [ActiveSequenceContract.View] — zero business logic.
 */
class ActiveSequenceActivity : AppCompatActivity(), ActiveSequenceContract.View {

    private lateinit var binding: ActivityActiveSequenceBinding
    private lateinit var presenter: ActiveSequenceContract.Presenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityActiveSequenceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Block back button — no escape
        onBackPressedDispatcher.addCallback(this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // No escape — must complete or abort explicitly
                }
            }
        )

        setupPresenter()
        setupButtons()

        val sequenceId = intent.getLongExtra(EXTRA_SEQUENCE_ID, -1L)
        if (sequenceId != -1L) {
            presenter.loadSequence(sequenceId)
        } else {
            showError("No sequence data found.")
        }
    }

    private fun setupPresenter() {
        val dao = AppDatabase.getInstance(this).sequenceDao()
        val repository = SequenceRepository(dao)
        presenter = ActiveSequencePresenter(this, repository)
    }

    private fun setupButtons() {
        binding.btnCompleteObjective.setOnClickListener {
            presenter.onObjectiveCompleted()
        }

        binding.btnAbortSequence.setOnClickListener {
            presenter.onAbortRequested()
        }
    }

    // ── ActiveSequenceContract.View ─────────────────────────────────────────────

    override fun showSequenceInfo(sequence: Sequence) {
        binding.tvSequenceTitle.text = "\"${sequence.title}\""
        binding.tvSequenceType.text = when (sequence.type) {
            SequenceType.SHORT_TERM -> "SHORT-TERM SPRINT"
            SequenceType.LOCKED_IN -> "LOCKED-IN SIEGE"
        }
    }

    override fun updateProgress(completed: Int, total: Int) {
        val progress = if (total > 0) (completed * 100 / total) else 0
        binding.progressSequence.progress = progress
        binding.tvProgressLabel.text = getString(R.string.seq_progress_format, completed, total)
    }

    override fun showCurrentTask(task: SequenceTask, taskNumber: Int) {
        binding.tvCurrentTaskNumber.text = "⬤ ${String.format("%02d", taskNumber)}"
        binding.tvCurrentTaskDescription.text = "\"${task.description}\""
    }

    override fun updateCountdown(timeString: String) {
        binding.tvCountdown.text = timeString
    }

    override fun showChainStatus(tasks: List<SequenceTask>) {
        binding.llChainStatus.removeAllViews()

        for (task in tasks) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 12, 0, 12)
            }

            val icon = TextView(this).apply {
                text = when (task.status) {
                    SeqTaskStatus.CLEARED -> "✅"
                    SeqTaskStatus.ACTIVE -> "⬤"
                    SeqTaskStatus.FAILED -> "✕"
                    SeqTaskStatus.PENDING -> "○"
                }
                textSize = 14f
                setPadding(0, 0, 16, 0)
            }

            val number = TextView(this).apply {
                text = String.format("%02d", task.orderIndex + 1)
                setTextColor(getColor(R.color.color_text_dim))
                textSize = 11f
                typeface = android.graphics.Typeface.MONOSPACE
                setPadding(0, 0, 16, 0)
            }

            val desc = TextView(this).apply {
                text = task.description
                setTextColor(
                    when (task.status) {
                        SeqTaskStatus.CLEARED -> getColor(R.color.color_text_secondary)
                        SeqTaskStatus.ACTIVE -> getColor(R.color.white)
                        SeqTaskStatus.FAILED -> getColor(R.color.color_accent_red)
                        SeqTaskStatus.PENDING -> getColor(R.color.color_text_dim)
                    }
                )
                textSize = 11f
                typeface = android.graphics.Typeface.MONOSPACE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val status = TextView(this).apply {
                text = when (task.status) {
                    SeqTaskStatus.CLEARED -> getString(R.string.seq_status_cleared)
                    SeqTaskStatus.ACTIVE -> getString(R.string.seq_status_active)
                    SeqTaskStatus.FAILED -> getString(R.string.seq_status_failed)
                    SeqTaskStatus.PENDING -> getString(R.string.seq_status_pending)
                }
                setTextColor(
                    when (task.status) {
                        SeqTaskStatus.ACTIVE -> getColor(R.color.color_accent_red)
                        SeqTaskStatus.CLEARED -> getColor(R.color.color_text_secondary)
                        else -> getColor(R.color.color_text_dim)
                    }
                )
                textSize = 9f
                typeface = android.graphics.Typeface.MONOSPACE
            }

            row.addView(icon)
            row.addView(number)
            row.addView(desc)
            row.addView(status)
            binding.llChainStatus.addView(row)
        }
    }

    override fun showConsequenceReminder(consequence: String) {
        binding.tvConsequenceReminder.text = getString(R.string.seq_consequence_reminder)
        binding.tvConsequenceValue.text = "\"$consequence\""
    }

    override fun navigateToVictory(sequenceId: Long) {
        val intent = Intent(this, SequenceVictoryActivity::class.java).apply {
            putExtra(SequenceVictoryActivity.EXTRA_SEQUENCE_ID, sequenceId)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun navigateToExecution(consequence: String, penaltyList: List<String>, consequenceConfigJson: String) {
        val intent = Intent(this, ExecutionActivity::class.java).apply {
            putExtra(ExecutionActivity.EXTRA_WAGER_ID, -1L) // Not a wager
            if (penaltyList.isNotEmpty()) {
                // For distributed, show all penalties joined
                putExtra(ExecutionActivity.EXTRA_CONSEQUENCE,
                    "DISTRIBUTED PENALTIES:\n" + penaltyList.mapIndexed { _, p ->
                        "→ ${p}"
                    }.joinToString("\n"))
            } else {
                putExtra(ExecutionActivity.EXTRA_CONSEQUENCE, consequence)
            }
            // Pass the typed consequence config for execution
            if (consequenceConfigJson.isNotBlank()) {
                putExtra(ExecutionActivity.EXTRA_CONSEQUENCE_CONFIG, consequenceConfigJson)
            }
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun showChainAdvancing() {
        // Brief flash overlay
        val overlay = TextView(this).apply {
            text = getString(R.string.seq_chain_advancing)
            setTextColor(getColor(R.color.color_accent_red))
            textSize = 18f
            typeface = android.graphics.Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setBackgroundColor(getColor(R.color.black))
            alpha = 0.9f
        }

        val params = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        )

        val rootView = window.decorView.findViewById<android.widget.FrameLayout>(android.R.id.content)
        rootView.addView(overlay, params)

        Handler(Looper.getMainLooper()).postDelayed({
            rootView.removeView(overlay)
        }, 800)
    }

    override fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun showAbortDialog(completedCount: Int, totalCount: Int, consequence: String, penaltyList: List<String>) {
        val message = StringBuilder()
        message.append(getString(R.string.seq_abort_message, completedCount, totalCount))

        if (penaltyList.isNotEmpty()) {
            message.append("\n\nPENALTY MODE: DISTRIBUTED")
            for (p in penaltyList) {
                message.append("\n→ $p")
            }
        } else {
            message.append("\n\nCONSEQUENCE: $consequence")
        }

        AlertDialog.Builder(this, R.style.Theme_AmparroProject)
            .setTitle(getString(R.string.seq_abort_title))
            .setMessage(message.toString())
            .setPositiveButton(getString(R.string.seq_abort_confirm)) { _, _ ->
                presenter.onAbortConfirmed()
            }
            .setNegativeButton(getString(R.string.seq_abort_cancel), null)
            .setCancelable(false)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.detach()
    }

    companion object {
        const val EXTRA_SEQUENCE_ID = "extra_sequence_id"
    }
}
