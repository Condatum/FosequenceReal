package com.example.amparroproject.consequence

import com.example.amparroproject.data.model.ConsequenceConfig
import com.example.amparroproject.data.model.ConsequenceType

/**
 * MVP Contract for the Consequence Chooser screen.
 *
 * Allows user to pick from TEXT, AUDIO, or SMS consequence types
 * and configure the chosen type before confirming.
 */
interface ConsequenceChooserContract {

    interface View {
        /** Highlight the selected consequence type card. */
        fun updateSelectedType(type: ConsequenceType)

        /** Show the TEXT configuration section. */
        fun showTextConfig()

        /** Show the AUDIO configuration section. */
        fun showAudioConfig()

        /** Show the SMS configuration section. */
        fun showSmsConfig()

        /** Update the audio file name display. */
        fun showAudioFileName(name: String)

        /** Show a validation error. */
        fun showError(message: String)

        /** Return the configured consequence to the calling activity. */
        fun returnResult(config: ConsequenceConfig)

        /** Close the screen without result. */
        fun closeScreen()
    }

    interface Presenter {
        /** Called when TEXT type is selected. */
        fun onTextSelected()

        /** Called when AUDIO type is selected. */
        fun onAudioSelected()

        /** Called when SMS type is selected. */
        fun onSmsSelected()

        /** Called when audio file is picked. */
        fun onAudioFilePicked(filePath: String, fileName: String)

        /** Called when user taps CONFIRM CONSEQUENCE. */
        fun onConfirmClicked(
            textContent: String,
            smsRecipientNumber: String,
            smsMessage: String,
            smsSenderNumber: String
        )

        /** Returns the currently selected type. */
        fun getSelectedType(): ConsequenceType

        /** Returns the current audio file path. */
        fun getAudioFilePath(): String

        /** Returns the current audio file name. */
        fun getAudioFileName(): String

        /** Set initial state from an existing config (editing). */
        fun setInitialConfig(config: ConsequenceConfig)

        /** Release View reference. */
        fun detach()
    }
}
