package com.example.amparroproject.execution

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.consequence.ConsequenceExecutor
import com.example.amparroproject.dashboard.DashboardActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.repository.WagerRepository
import com.example.amparroproject.databinding.ActivityExecutionBinding

/**
 * Full-screen failure overlay — the Execution screen.
 *
 * Launched when a wager's countdown reaches zero.
 * Receives [EXTRA_WAGER_ID] and [EXTRA_CONSEQUENCE] via Intent.
 * Also handles [EXTRA_CONSEQUENCE_CONFIG] for typed consequences.
 *
 * Implements [ExecutionContract.View] — zero business logic here.
 */
class ExecutionActivity : AppCompatActivity(), ExecutionContract.View {

    private lateinit var binding: ActivityExecutionBinding
    private lateinit var presenter: ExecutionContract.Presenter
    private var consequenceExecutor: ConsequenceExecutor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExecutionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Prevent back button — you don't get to escape this screen easily
        onBackPressedDispatcher.addCallback(this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Do nothing — user must acknowledge
                }
            }
        )

        setupPresenter()
        setupAcknowledgeButton()

        val wagerId = intent.getLongExtra(EXTRA_WAGER_ID, -1L)
        val consequence = intent.getStringExtra(EXTRA_CONSEQUENCE)
        val consequenceConfigJson = intent.getStringExtra(EXTRA_CONSEQUENCE_CONFIG)

        // Execute typed consequence if config is provided
        if (!consequenceConfigJson.isNullOrBlank()) {
            val config = ConsequenceConfig.fromJson(consequenceConfigJson)
            executeTypedConsequence(config)
            binding.tvConsequenceValue.text = config.displaySummary()
            hideLoading()
        } else if (wagerId != -1L) {
            // If consequence passed via intent, display immediately — no DB wait
            if (!consequence.isNullOrBlank()) {
                binding.tvConsequenceValue.text = consequence
                hideLoading()
            } else {
                presenter.loadFailedWager(wagerId)
            }
        } else {
            showError("No wager data found.")
        }
    }

    private fun setupPresenter() {
        val dao = AppDatabase.getInstance(this).wagerDao()
        val repository = WagerRepository(dao)
        presenter = ExecutionPresenter(this, repository)
    }

    private fun setupAcknowledgeButton() {
        binding.btnAcknowledge.setOnClickListener {
            presenter.onAcknowledgeClicked()
        }
    }

    /**
     * Execute the typed consequence (audio/SMS) immediately.
     */
    private fun executeTypedConsequence(config: ConsequenceConfig) {
        if (config.type == ConsequenceType.TEXT) return // Text is display-only

        consequenceExecutor = ConsequenceExecutor(this)
        consequenceExecutor?.execute(config)
    }

    // ── ExecutionContract.View ─────────────────────────────────────────────────

    override fun showConsequence(consequence: String) {
        binding.tvConsequenceValue.text = consequence
    }

    override fun showFailedTarget(target: String) {
        binding.tvFailedTarget.text = target
    }

    override fun showLoading() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvConsequenceValue.visibility = View.GONE
    }

    override fun hideLoading() {
        binding.progressBar.visibility = View.GONE
        binding.tvConsequenceValue.visibility = View.VISIBLE
    }

    override fun returnToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        consequenceExecutor?.release()
        presenter.detach()
    }

    companion object {
        const val EXTRA_WAGER_ID = "extra_wager_id"
        const val EXTRA_CONSEQUENCE = "extra_consequence"
        const val EXTRA_CONSEQUENCE_CONFIG = "extra_consequence_config"
    }
}
