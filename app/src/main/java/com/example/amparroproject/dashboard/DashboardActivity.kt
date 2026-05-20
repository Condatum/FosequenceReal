package com.example.amparroproject.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.amparroproject.activesequence.ActiveSequenceActivity
import com.example.amparroproject.auth.LoginActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.model.Wager
import com.example.amparroproject.data.repository.AuthRepository
import com.example.amparroproject.data.repository.SequenceRepository
import com.example.amparroproject.data.repository.WagerRepository
import com.example.amparroproject.databinding.ActivityDashboardBinding
import com.example.amparroproject.execution.ExecutionActivity
import com.example.amparroproject.sequence.SequenceConstructorActivity
import com.example.amparroproject.wager.WagerActivity

/**
 * View layer for the Active Reckoning Dashboard.
 *
 * Implements [DashboardContract.View]. Observes LiveData from the Presenter
 * and passes updates back through the contract — zero business logic here.
 *
 * Also manages Batch Sequence entry point and lockout when a sequence
 * is active (single wager creation is disabled).
 */
class DashboardActivity : AppCompatActivity(), DashboardContract.View {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var presenter: DashboardPresenter
    private lateinit var wagerAdapter: WagerAdapter

    private var activeSequenceId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPresenter()
        setupRecyclerView()
        setupFab()
        setupLogout()
        setupSequenceButtons()
        observeWagers()

        presenter.loadActiveWagers()
    }

    override fun onResume() {
        super.onResume()
        // Check sequence status every time the dashboard is visible
        presenter.checkSequenceStatus()
    }

    private fun setupPresenter() {
        val db = AppDatabase.getInstance(this)
        val wagerRepository = WagerRepository(db.wagerDao())
        val sequenceRepository = SequenceRepository(db.sequenceDao())
        presenter = DashboardPresenter(this, wagerRepository, sequenceRepository)
    }

    private fun setupRecyclerView() {
        wagerAdapter = WagerAdapter(
            onWagerExpired = { wagerId, consequence ->
                presenter.onWagerExpired(wagerId, consequence)
            },
            onMarkComplete = { wagerId ->
                // For MVP, just update status to COMPLETED
                presenter.onWagerCompleted(wagerId)
            }
        )
        binding.rvWagers.apply {
            adapter = wagerAdapter
            layoutManager = LinearLayoutManager(this@DashboardActivity)
        }
    }

    private fun setupFab() {
        // Red Initiate Protocol button in header
        binding.btnInitiateProtocol.setOnClickListener {
            presenter.openWagerCreation()
        }
        // Button in empty state
        binding.btnInitializeWager.setOnClickListener {
            presenter.openWagerCreation()
        }
    }

    private fun setupLogout() {
        binding.btnLogout.setOnClickListener {
            val dao = AppDatabase.getInstance(this).userDao()
            val authRepo = AuthRepository.create(dao, this)
            authRepo.clearSession()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    private fun setupSequenceButtons() {
        binding.btnAssembleChain.setOnClickListener {
            openSequenceConstructor()
        }

        binding.btnResumeSequence.setOnClickListener {
            if (activeSequenceId != -1L) {
                openActiveSequence(activeSequenceId)
            }
        }
    }

    private fun observeWagers() {
        presenter.getActiveWagersLiveData().observe(this) { wagers ->
            presenter.onWagersUpdated(wagers)
        }
    }

    // ── DashboardContract.View ─────────────────────────────────────────────────

    override fun showWagers(wagers: List<Wager>) {
        wagerAdapter.submitList(wagers)
    }

    override fun showEmptyState() {
        binding.groupEmptyState.visibility = View.VISIBLE
        binding.rvWagers.visibility = View.GONE
    }

    override fun hideEmptyState() {
        binding.groupEmptyState.visibility = View.GONE
        binding.rvWagers.visibility = View.VISIBLE
    }

    override fun openExecutionScreen(wagerId: Long, consequence: String) {
        val intent = Intent(this, ExecutionActivity::class.java).apply {
            putExtra(ExecutionActivity.EXTRA_WAGER_ID, wagerId)
            putExtra(ExecutionActivity.EXTRA_CONSEQUENCE, consequence)
        }
        startActivity(intent)
    }

    override fun openWagerCreation() {
        startActivity(Intent(this, WagerActivity::class.java))
    }

    override fun openSequenceConstructor() {
        startActivity(Intent(this, SequenceConstructorActivity::class.java))
    }

    override fun openActiveSequence(sequenceId: Long) {
        val intent = Intent(this, ActiveSequenceActivity::class.java).apply {
            putExtra(ActiveSequenceActivity.EXTRA_SEQUENCE_ID, sequenceId)
        }
        startActivity(intent)
    }

    override fun showSequenceLockout(sequenceId: Long) {
        activeSequenceId = sequenceId
        binding.tvSequenceLockout.visibility = View.VISIBLE
        binding.btnResumeSequence.visibility = View.VISIBLE
        binding.cardBatchSequence.visibility = View.GONE
    }

    override fun hideSequenceLockout() {
        activeSequenceId = -1L
        binding.tvSequenceLockout.visibility = View.GONE
        binding.btnResumeSequence.visibility = View.GONE
        binding.cardBatchSequence.visibility = View.VISIBLE
    }

    override fun setWagerCreationEnabled(enabled: Boolean) {
        binding.btnInitiateProtocol.isEnabled = enabled
        binding.btnInitiateProtocol.alpha = if (enabled) 1f else 0.4f
        binding.btnInitializeWager.isEnabled = enabled
        binding.btnInitializeWager.alpha = if (enabled) 1f else 0.4f
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.detach()
    }
}

