package com.example.amparroproject.wager

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.consequence.ConsequenceChooserActivity
import com.example.amparroproject.dashboard.DashboardActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.repository.WagerRepository
import com.example.amparroproject.databinding.ActivityWagerBinding
import com.google.android.material.slider.Slider

/**
 * View layer for Wager creation.
 *
 * Implements [WagerContract.View]. Holds zero business logic —
 * all decisions are delegated to [WagerPresenter].
 */
class WagerActivity : AppCompatActivity(), WagerContract.View {

    private lateinit var binding: ActivityWagerBinding
    private lateinit var presenter: WagerContract.Presenter

    /** Current consequence configuration. */
    private var consequenceConfig: ConsequenceConfig = ConsequenceConfig()

    // Consequence chooser launcher
    private val consequenceChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val configJson = result.data?.getStringExtra(
                ConsequenceChooserActivity.EXTRA_CONSEQUENCE_CONFIG
            )
            if (!configJson.isNullOrBlank()) {
                consequenceConfig = ConsequenceConfig.fromJson(configJson)
                updateConsequenceSummary()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWagerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPresenter()
        setupSlider()
        setupCommitButton()
        setupConsequenceChooser()
        updateConsequenceSummary()

        // Initial display
        presenter.onTimeLimitChanged(binding.sliderTimeLimit.value.toInt())
    }

    private fun setupPresenter() {
        val dao = AppDatabase.getInstance(this).wagerDao()
        val repository = WagerRepository(dao)
        presenter = WagerPresenter(this, repository)
    }

    private fun setupSlider() {
        binding.sliderTimeLimit.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                presenter.onTimeLimitChanged(value.toInt())
            }
        }
    }

    private fun setupConsequenceChooser() {
        binding.btnConfigureConsequence.setOnClickListener {
            val intent = Intent(this, ConsequenceChooserActivity::class.java).apply {
                putExtra(
                    ConsequenceChooserActivity.EXTRA_CONSEQUENCE_CONFIG,
                    consequenceConfig.toJson()
                )
            }
            consequenceChooserLauncher.launch(intent)
        }
    }

    private fun updateConsequenceSummary() {
        binding.tvConsequenceSummary.text = consequenceConfig.displaySummary()
        val typeLabel = when (consequenceConfig.type) {
            ConsequenceType.TEXT -> "📝 TEXT"
            ConsequenceType.AUDIO -> "🔊 AUDIO"
            ConsequenceType.SMS -> "📱 SMS"
        }
        binding.tvConsequenceType.text = typeLabel
    }

    private fun setupCommitButton() {
        binding.btnCancelReturn.setOnClickListener {
            finish()
        }
        binding.btnCommit.setOnClickListener {
            val target = binding.etTarget.text?.toString() ?: ""
            val timeLimitMinutes = binding.sliderTimeLimit.value.toInt()
            presenter.onCommitClicked(target, timeLimitMinutes, consequenceConfig)
        }
    }

    // ── WagerContract.View ─────────────────────────────────────────────────────

    override fun showFieldError(field: WagerContract.Field, message: String) {
        when (field) {
            WagerContract.Field.TARGET -> binding.tilTarget.error = message
            WagerContract.Field.CONSEQUENCE -> {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun clearErrors() {
        binding.tilTarget.error = null
    }

    override fun setCommitButtonEnabled(enabled: Boolean) {
        binding.btnCommit.isEnabled = enabled
        binding.btnCommit.alpha = if (enabled) 1f else 0.5f
    }

    override fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun updateTimeLimitDisplay(minutes: Int) {
        binding.tvTimeLimitValue.text = getString(
            com.example.amparroproject.R.string.wager_time_format, minutes
        )
    }

    override fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.detach()
    }
}
