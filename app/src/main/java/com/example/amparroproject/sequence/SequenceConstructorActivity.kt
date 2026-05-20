package com.example.amparroproject.sequence

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.amparroproject.R
import com.example.amparroproject.activesequence.ActiveSequenceActivity
import com.example.amparroproject.consequence.ConsequenceChooserActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.data.model.PenaltyMode
import com.example.amparroproject.data.model.RepeatSchedule
import com.example.amparroproject.data.model.SequenceType
import com.example.amparroproject.data.model.TaskPreset
import com.example.amparroproject.data.repository.SequenceRepository
import com.example.amparroproject.data.repository.TaskPresetRepository
import com.example.amparroproject.databinding.ActivitySequenceConstructorBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * View layer for Sequence construction (building the chain).
 *
 * Implements [SequenceConstructorContract.View]. Holds zero business logic —
 * all decisions are delegated to [SequenceConstructorPresenter].
 */
class SequenceConstructorActivity : AppCompatActivity(), SequenceConstructorContract.View {

    private lateinit var binding: ActivitySequenceConstructorBinding
    private lateinit var presenter: SequenceConstructorContract.Presenter

    private val tasks = mutableListOf<ConstructorTask>()
    private lateinit var taskAdapter: SequenceTaskAdapter

    private val penalties = mutableListOf<String>()
    private lateinit var penaltyAdapter: PenaltyAdapter

    /** Current consequence configuration. */
    private var consequenceConfig: ConsequenceConfig = ConsequenceConfig()

    /** Coroutine scope for preset operations (View-only, no business logic). */
    private val viewScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private lateinit var presetRepository: TaskPresetRepository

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

    // Preset picker launcher
    private val presetPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val presetId = result.data?.getLongExtra("preset_id", -1L) ?: -1L
            if (presetId != -1L) {
                loadPreset(presetId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySequenceConstructorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPresenter()
        setupTypeToggle()
        setupPenaltyModeToggle()
        setupTaskList()
        setupPenaltyList()
        setupButtons()
        setupConsequenceChooser()
        setupPresetButtons()
        updateConsequenceSummary()

        // Initialize with one empty task
        addTask()
    }

    private fun setupPresenter() {
        val db = AppDatabase.getInstance(this)
        val dao = db.sequenceDao()
        val repository = SequenceRepository(dao)
        presenter = SequenceConstructorPresenter(this, repository)
        presetRepository = TaskPresetRepository(db.taskPresetDao())
    }

    private fun setupTypeToggle() {
        binding.btnTypeShortTerm.setOnClickListener {
            presenter.onTypeShortTermSelected()
        }
        binding.btnTypeLockedIn.setOnClickListener {
            presenter.onTypeLockedInSelected()
        }
    }

    private fun setupPenaltyModeToggle() {
        binding.btnPenaltyDistributed.setOnClickListener {
            presenter.onPenaltyDistributedSelected()
        }
        binding.btnPenaltySingle.setOnClickListener {
            presenter.onPenaltySingleSelected()
        }
    }

    private fun setupTaskList() {
        taskAdapter = SequenceTaskAdapter(tasks) { position ->
            if (tasks.size > 1) {
                tasks.removeAt(position)
                taskAdapter.notifyDataSetChanged()
                presenter.onTaskCountChanged(tasks.size)
            } else {
                Toast.makeText(this, "At least 1 objective required.", Toast.LENGTH_SHORT).show()
            }
        }
        binding.rvTasks.apply {
            adapter = taskAdapter
            layoutManager = LinearLayoutManager(this@SequenceConstructorActivity)
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
        }
    }

    private fun setupPenaltyList() {
        penaltyAdapter = PenaltyAdapter(penalties) { position ->
            penalties.removeAt(position)
            penaltyAdapter.notifyDataSetChanged()
        }
        binding.rvPenalties.apply {
            adapter = penaltyAdapter
            layoutManager = LinearLayoutManager(this@SequenceConstructorActivity)
            isNestedScrollingEnabled = false
            setHasFixedSize(false)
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

    private fun setupPresetButtons() {
        binding.btnLoadPreset.setOnClickListener {
            showPresetPicker()
        }

        binding.btnSavePreset.setOnClickListener {
            showSavePresetDialog()
        }
    }

    private fun setupButtons() {
        binding.btnAbortCreation.setOnClickListener {
            finish()
        }

        binding.btnAddTask.setOnClickListener {
            val maxTasks = presenter.getMaxTasks()
            if (tasks.size < maxTasks) {
                addTask()
            } else {
                Toast.makeText(this, "Maximum $maxTasks objectives.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnAddPenalty.setOnClickListener {
            penalties.add("")
            penaltyAdapter.notifyItemInserted(penalties.size - 1)
        }

        binding.btnLockIn.setOnClickListener {
            val title = binding.etSequenceTitle.text?.toString() ?: ""
            val taskPairs = tasks.map { Pair(it.description, it.getTimeLimitMinutes()) }
            presenter.onLockInClicked(title, consequenceConfig, taskPairs, penalties)
        }
    }

    private fun addTask() {
        tasks.add(ConstructorTask())
        taskAdapter.notifyItemInserted(tasks.size - 1)
        presenter.onTaskCountChanged(tasks.size)
        // Scroll to newly added task so it's visible in the ScrollView
        binding.rvTasks.post {
            binding.rvTasks.scrollToPosition(tasks.size - 1)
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

    // ── Preset Support ──────────────────────────────────────────────────────────

    private fun showPresetPicker() {
        viewScope.launch {
            val presets = withContext(Dispatchers.IO) {
                presetRepository.getAll()
            }
            if (presets.isEmpty()) {
                Toast.makeText(
                    this@SequenceConstructorActivity,
                    "No presets saved yet.",
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val names = presets.map { "${it.name} (${it.getTaskList().size} tasks)" }.toTypedArray()
            AlertDialog.Builder(this@SequenceConstructorActivity, R.style.Theme_AmparroProject)
                .setTitle("LOAD PRESET")
                .setItems(names) { _, which ->
                    loadPresetData(presets[which])
                }
                .setNegativeButton("CANCEL", null)
                .show()
        }
    }

    private fun loadPreset(presetId: Long) {
        viewScope.launch {
            val preset = withContext(Dispatchers.IO) {
                presetRepository.getById(presetId)
            }
            if (preset != null) {
                loadPresetData(preset)
            }
        }
    }

    private fun loadPresetData(preset: TaskPreset) {
        val taskList = preset.getTaskList()
        if (taskList.isEmpty()) {
            Toast.makeText(this, "Preset has no tasks.", Toast.LENGTH_SHORT).show()
            return
        }

        // Clear existing tasks and load from preset
        tasks.clear()
        taskList.forEach { (desc, minutes) ->
            tasks.add(ConstructorTask(
                description = desc,
                timeValue = if (minutes >= 60) minutes / 60 else minutes,
                timeUnitMinutes = minutes < 60
            ))
        }
        taskAdapter.notifyDataSetChanged()
        presenter.onTaskCountChanged(tasks.size)

        Toast.makeText(this, "Loaded: ${preset.name}", Toast.LENGTH_SHORT).show()
    }

    private fun showSavePresetDialog() {
        val validTasks = tasks.filter { it.description.isNotBlank() }
        if (validTasks.isEmpty()) {
            Toast.makeText(this, "Add at least one task before saving.", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(this).apply {
            hint = "Preset name (e.g. Morning Routine)"
            setTextColor(getColor(R.color.white))
            setHintTextColor(getColor(R.color.color_text_dim))
            setBackgroundColor(getColor(R.color.color_bg_primary))
            setPadding(32, 24, 32, 24)
        }

        AlertDialog.Builder(this, R.style.Theme_AmparroProject)
            .setTitle("SAVE AS PRESET")
            .setView(input)
            .setPositiveButton("SAVE") { _, _ ->
                val name = input.text?.toString()?.trim() ?: ""
                if (name.isBlank()) {
                    Toast.makeText(this, "Name cannot be empty.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                savePreset(name, validTasks)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun savePreset(name: String, validTasks: List<ConstructorTask>) {
        val taskPairs = validTasks.map { Pair(it.description, it.getTimeLimitMinutes()) }
        val tasksJson = TaskPreset.tasksToJson(taskPairs)

        viewScope.launch {
            withContext(Dispatchers.IO) {
                presetRepository.savePreset(
                    name = name,
                    tasksJson = tasksJson,
                    repeatSchedule = RepeatSchedule.NONE
                )
            }
            Toast.makeText(
                this@SequenceConstructorActivity,
                "Preset saved: $name",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ── SequenceConstructorContract.View ────────────────────────────────────────

    override fun updateObjectivesHeader(current: Int, max: Int) {
        binding.tvObjectivesHeader.text = getString(R.string.seq_label_objectives, current, max)
    }

    override fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun navigateToActiveSequence(sequenceId: Long) {
        val intent = Intent(this, ActiveSequenceActivity::class.java).apply {
            putExtra(ActiveSequenceActivity.EXTRA_SEQUENCE_ID, sequenceId)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun updateTypeToggle(selectedType: SequenceType) {
        when (selectedType) {
            SequenceType.SHORT_TERM -> {
                binding.btnTypeShortTerm.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.tvShortTermTitle.setTextColor(getColor(R.color.white))
                binding.tvShortTermSubtitle.setTextColor(getColor(R.color.white))
                binding.tvShortTermSubtitle.alpha = 0.7f

                binding.btnTypeLockedIn.setBackgroundResource(R.drawable.bg_toggle_unselected)
                binding.tvLockedInTitle.setTextColor(getColor(R.color.color_text_secondary))
                binding.tvLockedInSubtitle.setTextColor(getColor(R.color.color_text_dim))
            }
            SequenceType.LOCKED_IN -> {
                binding.btnTypeLockedIn.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.tvLockedInTitle.setTextColor(getColor(R.color.white))
                binding.tvLockedInSubtitle.setTextColor(getColor(R.color.white))
                binding.tvLockedInSubtitle.alpha = 0.7f

                binding.btnTypeShortTerm.setBackgroundResource(R.drawable.bg_toggle_unselected)
                binding.tvShortTermTitle.setTextColor(getColor(R.color.color_text_secondary))
                binding.tvShortTermSubtitle.setTextColor(getColor(R.color.color_text_dim))
            }
        }
        // Refresh objectives counter with new max
        presenter.onTaskCountChanged(tasks.size)
    }

    override fun updatePenaltyModeToggle(selectedMode: PenaltyMode) {
        when (selectedMode) {
            PenaltyMode.DISTRIBUTED -> {
                binding.btnPenaltyDistributed.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.btnPenaltyDistributed.setTextColor(getColor(R.color.white))
                binding.btnPenaltySingle.setBackgroundResource(R.drawable.bg_toggle_unselected)
                binding.btnPenaltySingle.setTextColor(getColor(R.color.color_text_secondary))
            }
            PenaltyMode.SINGLE -> {
                binding.btnPenaltySingle.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.btnPenaltySingle.setTextColor(getColor(R.color.white))
                binding.btnPenaltyDistributed.setBackgroundResource(R.drawable.bg_toggle_unselected)
                binding.btnPenaltyDistributed.setTextColor(getColor(R.color.color_text_secondary))
            }
        }
    }

    override fun showDistributedPenaltiesSection(visible: Boolean) {
        binding.sectionDistributedPenalties.visibility = if (visible) View.VISIBLE else View.GONE
    }

    override fun setLockButtonEnabled(enabled: Boolean) {
        binding.btnLockIn.isEnabled = enabled
        binding.btnLockIn.alpha = if (enabled) 1f else 0.5f
    }

    override fun closeScreen() {
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        viewScope.cancel()
        presenter.detach()
    }
}
