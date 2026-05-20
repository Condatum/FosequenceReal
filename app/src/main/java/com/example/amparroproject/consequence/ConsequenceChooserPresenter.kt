package com.example.amparroproject.consequence

import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType

/**
 * Presenter for the Consequence Chooser screen.
 *
 * Handles type selection, validation, and building the final
 * [ConsequenceConfig] to return to the calling activity.
 */
class ConsequenceChooserPresenter(
    private var view: ConsequenceChooserContract.View?
) : ConsequenceChooserContract.Presenter {

    private var selectedType: ConsequenceType = ConsequenceType.TEXT
    private var audioFilePath: String = ""
    private var audioFileName: String = ""

    override fun onTextSelected() {
        selectedType = ConsequenceType.TEXT
        view?.updateSelectedType(selectedType)
        view?.showTextConfig()
    }

    override fun onAudioSelected() {
        selectedType = ConsequenceType.AUDIO
        view?.updateSelectedType(selectedType)
        view?.showAudioConfig()
    }

    override fun onSmsSelected() {
        selectedType = ConsequenceType.SMS
        view?.updateSelectedType(selectedType)
        view?.showSmsConfig()
    }

    override fun onAudioFilePicked(filePath: String, fileName: String) {
        audioFilePath = filePath
        audioFileName = fileName
        view?.showAudioFileName(fileName)
    }

    override fun onConfirmClicked(
        textContent: String,
        smsRecipientNumber: String,
        smsMessage: String,
        smsSenderNumber: String
    ) {
        // Validate based on selected type
        when (selectedType) {
            ConsequenceType.TEXT -> {
                if (textContent.isBlank()) {
                    view?.showError("Consequence description cannot be empty.")
                    return
                }
            }
            ConsequenceType.AUDIO -> {
                if (audioFilePath.isBlank()) {
                    view?.showError("Select an audio file for the consequence.")
                    return
                }
            }
            ConsequenceType.SMS -> {
                if (smsRecipientNumber.isBlank()) {
                    view?.showError("Enter the recipient's phone number.")
                    return
                }
                if (smsMessage.isBlank()) {
                    view?.showError("Write the embarrassing message to send.")
                    return
                }
                // Basic phone number validation
                val cleanNumber = smsRecipientNumber.replace(Regex("[^0-9+]"), "")
                if (cleanNumber.length < 7) {
                    view?.showError("Invalid phone number. Must be at least 7 digits.")
                    return
                }
            }
        }

        // Build the config
        val config = ConsequenceConfig(
            type = selectedType,
            textContent = if (selectedType == ConsequenceType.TEXT) textContent.trim() else "",
            audioFilePath = if (selectedType == ConsequenceType.AUDIO) audioFilePath else "",
            audioFileName = if (selectedType == ConsequenceType.AUDIO) audioFileName else "",
            smsRecipientNumber = if (selectedType == ConsequenceType.SMS) smsRecipientNumber.trim() else "",
            smsMessage = if (selectedType == ConsequenceType.SMS) smsMessage.trim() else "",
            smsSenderNumber = if (selectedType == ConsequenceType.SMS) smsSenderNumber.trim() else ""
        )

        view?.returnResult(config)
    }

    override fun getSelectedType(): ConsequenceType = selectedType

    override fun getAudioFilePath(): String = audioFilePath

    override fun getAudioFileName(): String = audioFileName

    override fun setInitialConfig(config: ConsequenceConfig) {
        selectedType = config.type
        audioFilePath = config.audioFilePath
        audioFileName = config.audioFileName

        view?.updateSelectedType(selectedType)
        when (selectedType) {
            ConsequenceType.TEXT -> view?.showTextConfig()
            ConsequenceType.AUDIO -> {
                view?.showAudioConfig()
                if (audioFileName.isNotBlank()) {
                    view?.showAudioFileName(audioFileName)
                }
            }
            ConsequenceType.SMS -> view?.showSmsConfig()
        }
    }

    override fun detach() {
        view = null
    }
}
