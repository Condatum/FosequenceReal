package com.example.amparroproject.consequence

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.amparroproject.R
import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType
import com.example.amparroproject.databinding.ActivityConsequenceChooserBinding

/**
 * View layer for the Consequence Chooser screen.
 *
 * Allows user to pick from TEXT, AUDIO, or SMS consequence types,
 * configure the chosen type, and confirm. Returns a serialized
 * [ConsequenceConfig] as the activity result.
 *
 * Implements [ConsequenceChooserContract.View] — zero business logic.
 */
class ConsequenceChooserActivity : AppCompatActivity(), ConsequenceChooserContract.View {

    private lateinit var binding: ActivityConsequenceChooserBinding
    private lateinit var presenter: ConsequenceChooserContract.Presenter

    companion object {
        const val EXTRA_CONSEQUENCE_CONFIG = "extra_consequence_config"
        const val EXTRA_INITIAL_TEXT = "extra_initial_text"
        private const val SMS_PERMISSION_REQUEST_CODE = 100
    }

    // Audio file picker
    private val audioPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            // Get display name
            val cursor = contentResolver.query(uri, null, null, null, null)
            val displayName = cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) it.getString(nameIndex) else "audio_file"
                } else "audio_file"
            } ?: "audio_file"

            // Copy to internal storage
            val result = AudioConsequenceHelper.copyAudioToInternal(this, uri, displayName)
            if (result != null) {
                presenter.onAudioFilePicked(result.first, result.second)
            } else {
                showError("Failed to import audio file.")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConsequenceChooserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        presenter = ConsequenceChooserPresenter(this)

        setupTypeButtons()
        setupActionButtons()

        // Check if editing an existing config
        val existingConfig = intent.getStringExtra(EXTRA_CONSEQUENCE_CONFIG)
        if (!existingConfig.isNullOrBlank()) {
            val config = ConsequenceConfig.fromJson(existingConfig)
            presenter.setInitialConfig(config)

            // Restore field values
            when (config.type) {
                ConsequenceType.TEXT -> {
                    binding.etTextConsequence.setText(config.textContent)
                }
                ConsequenceType.AUDIO -> { /* file name handled by presenter */ }
                ConsequenceType.SMS -> {
                    binding.etSmsRecipient.setText(config.smsRecipientNumber)
                    binding.etSmsMessage.setText(config.smsMessage)
                    binding.etSmsSender.setText(config.smsSenderNumber)
                }
            }
        } else {
            // Check for initial text (legacy migration from old consequence field)
            val initialText = intent.getStringExtra(EXTRA_INITIAL_TEXT)
            if (!initialText.isNullOrBlank()) {
                binding.etTextConsequence.setText(initialText)
            }
            presenter.onTextSelected()
        }
    }

    private fun setupTypeButtons() {
        binding.btnTypeText.setOnClickListener {
            presenter.onTextSelected()
        }
        binding.btnTypeAudio.setOnClickListener {
            presenter.onAudioSelected()
        }
        binding.btnTypeSms.setOnClickListener {
            // Request SMS permission when selecting SMS type
            requestSmsPermission()
            presenter.onSmsSelected()
        }
    }

    private fun setupActionButtons() {
        binding.btnCancelConsequence.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        binding.btnPickAudio.setOnClickListener {
            requestAudioPermissionAndPick()
        }

        binding.btnConfirmConsequence.setOnClickListener {
            presenter.onConfirmClicked(
                textContent = binding.etTextConsequence.text?.toString() ?: "",
                smsRecipientNumber = binding.etSmsRecipient.text?.toString() ?: "",
                smsMessage = binding.etSmsMessage.text?.toString() ?: "",
                smsSenderNumber = binding.etSmsSender.text?.toString() ?: ""
            )
        }
    }

    private fun requestAudioPermissionAndPick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.READ_MEDIA_AUDIO),
                    101
                )
                return
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    101
                )
                return
            }
        }
        launchAudioPicker()
    }

    private fun requestSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.SEND_SMS),
                SMS_PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun launchAudioPicker() {
        audioPickerLauncher.launch("audio/*")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            101 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    launchAudioPicker()
                } else {
                    showError("Storage permission required to select audio files.")
                }
            }
            SMS_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isEmpty() || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                    showError("SMS permission required for SMS consequences.")
                }
            }
        }
    }

    // ── ConsequenceChooserContract.View ──────────────────────────────────────────

    override fun updateSelectedType(type: ConsequenceType) {
        // Reset all cards to unselected
        binding.btnTypeText.setBackgroundResource(R.drawable.bg_toggle_unselected)
        binding.tvTextTitle.setTextColor(getColor(R.color.color_text_secondary))
        binding.tvTextSubtitle.setTextColor(getColor(R.color.color_text_dim))
        binding.tvTextSubtitle.alpha = 1f

        binding.btnTypeAudio.setBackgroundResource(R.drawable.bg_toggle_unselected)
        binding.tvAudioTitle.setTextColor(getColor(R.color.color_text_secondary))
        binding.tvAudioSubtitle.setTextColor(getColor(R.color.color_text_dim))
        binding.tvAudioSubtitle.alpha = 1f

        binding.btnTypeSms.setBackgroundResource(R.drawable.bg_toggle_unselected)
        binding.tvSmsTitle.setTextColor(getColor(R.color.color_text_secondary))
        binding.tvSmsSubtitle.setTextColor(getColor(R.color.color_text_dim))
        binding.tvSmsSubtitle.alpha = 1f

        // Highlight selected
        when (type) {
            ConsequenceType.TEXT -> {
                binding.btnTypeText.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.tvTextTitle.setTextColor(getColor(R.color.white))
                binding.tvTextSubtitle.setTextColor(getColor(R.color.white))
                binding.tvTextSubtitle.alpha = 0.7f
            }
            ConsequenceType.AUDIO -> {
                binding.btnTypeAudio.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.tvAudioTitle.setTextColor(getColor(R.color.white))
                binding.tvAudioSubtitle.setTextColor(getColor(R.color.white))
                binding.tvAudioSubtitle.alpha = 0.7f
            }
            ConsequenceType.SMS -> {
                binding.btnTypeSms.setBackgroundResource(R.drawable.bg_toggle_selected)
                binding.tvSmsTitle.setTextColor(getColor(R.color.white))
                binding.tvSmsSubtitle.setTextColor(getColor(R.color.white))
                binding.tvSmsSubtitle.alpha = 0.7f
            }
        }
    }

    override fun showTextConfig() {
        binding.sectionTextConfig.visibility = View.VISIBLE
        binding.sectionAudioConfig.visibility = View.GONE
        binding.sectionSmsConfig.visibility = View.GONE
    }

    override fun showAudioConfig() {
        binding.sectionTextConfig.visibility = View.GONE
        binding.sectionAudioConfig.visibility = View.VISIBLE
        binding.sectionSmsConfig.visibility = View.GONE
    }

    override fun showSmsConfig() {
        binding.sectionTextConfig.visibility = View.GONE
        binding.sectionAudioConfig.visibility = View.GONE
        binding.sectionSmsConfig.visibility = View.VISIBLE
    }

    override fun showAudioFileName(name: String) {
        binding.tvAudioFileName.text = "✓ $name"
        binding.tvAudioFileName.setTextColor(getColor(R.color.white))
    }

    override fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun returnResult(config: ConsequenceConfig) {
        val resultIntent = Intent().apply {
            putExtra(EXTRA_CONSEQUENCE_CONFIG, config.toJson())
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    override fun closeScreen() {
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.detach()
    }
}
