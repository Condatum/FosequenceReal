package com.example.amparroproject.activesequence

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.R
import com.example.amparroproject.dashboard.DashboardActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.repository.SequenceRepository
import com.example.amparroproject.databinding.ActivitySequenceVictoryBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Victory overlay — shown when all tasks in a Sequence are cleared.
 *
 * Displays stats: total tasks, total time, and a "RETURN TO BASE" button.
 */
class SequenceVictoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySequenceVictoryBinding
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySequenceVictoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sequenceId = intent.getLongExtra(EXTRA_SEQUENCE_ID, -1L)
        if (sequenceId != -1L) {
            loadVictoryData(sequenceId)
        }

        binding.btnReturnToBase.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
            finish()
        }

        // Block back button
        onBackPressedDispatcher.addCallback(this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Must use the button
                }
            }
        )
    }

    private fun loadVictoryData(sequenceId: Long) {
        scope.launch {
            val dao = AppDatabase.getInstance(this@SequenceVictoryActivity).sequenceDao()
            val repository = SequenceRepository(dao)

            val sequence = withContext(Dispatchers.IO) {
                repository.getSequenceById(sequenceId)
            } ?: return@launch

            binding.tvVictorySequenceName.text = "\"${sequence.title}\""
            binding.tvVictoryStats.text = getString(
                R.string.seq_victory_stats, sequence.totalTasks, sequence.totalTasks
            )

            // Calculate total time
            val startedAt = sequence.startedAtEpoch ?: sequence.createdAtEpoch
            val completedAt = sequence.completedAtEpoch ?: System.currentTimeMillis()
            val totalMs = completedAt - startedAt
            val totalMinutes = totalMs / (1000 * 60)
            val hours = totalMinutes / 60
            val mins = totalMinutes % 60
            val timeString = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            binding.tvVictoryTime.text = getString(R.string.seq_victory_time, timeString)
        }
    }

    companion object {
        const val EXTRA_SEQUENCE_ID = "extra_sequence_id"
    }
}
