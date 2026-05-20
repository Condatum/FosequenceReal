package com.example.amparroproject.auth

import com.example.amparroproject.data.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Presenter for the Register (Initiate Protocol) screen.
 *
 * Validates all three input fields, delegates account creation to
 * [AuthRepository], and handles duplicate username errors.
 */
class RegisterPresenter(
    private var view: AuthContract.RegisterView?,
    private val repository: AuthRepository
) : AuthContract.RegisterPresenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onRegisterClicked(username: String, email: String, password: String) {
        view?.clearErrors()

        val trimmedUsername = username.trim()
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()

        // ── Validation ──────────────────────────────────────────────────────
        var hasError = false

        if (trimmedUsername.isEmpty()) {
            view?.showFieldError(
                AuthContract.RegisterField.USERNAME,
                "IDENTIFIER REQUIRED. CHOOSE A USER_ID."
            )
            hasError = true
        }

        if (trimmedEmail.isEmpty()) {
            view?.showFieldError(
                AuthContract.RegisterField.EMAIL,
                "COMM-LINK REQUIRED. ENTER EMAIL."
            )
            hasError = true
        } else if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
            view?.showFieldError(
                AuthContract.RegisterField.EMAIL,
                "INVALID COMM-LINK FORMAT."
            )
            hasError = true
        }

        if (trimmedPassword.isEmpty()) {
            view?.showFieldError(
                AuthContract.RegisterField.PASSWORD,
                "ACCESS CODE REQUIRED."
            )
            hasError = true
        } else if (trimmedPassword.length < 4) {
            view?.showFieldError(
                AuthContract.RegisterField.PASSWORD,
                "ACCESS CODE TOO SHORT. MINIMUM 4 CHARACTERS."
            )
            hasError = true
        }

        if (hasError) return

        // ── Registration ────────────────────────────────────────────────────
        view?.setRegisterButtonEnabled(false)

        presenterScope.launch {
            try {
                val result = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    repository.register(trimmedUsername, trimmedEmail, trimmedPassword)
                }
                when (result) {
                    is AuthRepository.RegisterResult.Success -> {
                        view?.navigateToLogin()
                    }
                    is AuthRepository.RegisterResult.UsernameTaken -> {
                        view?.showFieldError(
                            AuthContract.RegisterField.USERNAME,
                            "IDENTIFIER ALREADY IN USE. CHOOSE ANOTHER."
                        )
                        view?.setRegisterButtonEnabled(true)
                    }
                    is AuthRepository.RegisterResult.Error -> {
                        view?.showError("SYSTEM ERROR: ${result.message}")
                        view?.setRegisterButtonEnabled(true)
                    }
                }
            } catch (e: Exception) {
                view?.showError("SYSTEM ERROR: ${e.message}")
                view?.setRegisterButtonEnabled(true)
            }
        }
    }

    override fun onLoginLinkClicked() {
        view?.navigateToLogin()
    }

    override fun detach() {
        presenterScope.cancel()
        view = null
    }
}
