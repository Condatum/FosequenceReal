package com.example.amparroproject.auth

import com.example.amparroproject.data.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Presenter for the System Login screen.
 *
 * Validates user input, delegates credential verification to [AuthRepository],
 * and manages session persistence so the user doesn't have to log in again.
 */
class LoginPresenter(
    private var view: AuthContract.LoginView?,
    private val repository: AuthRepository
) : AuthContract.LoginPresenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onLoginClicked(username: String, password: String) {
        view?.clearErrors()

        // ── Validation ──────────────────────────────────────────────────────
        val trimmedUsername = username.trim()
        val trimmedPassword = password.trim()

        if (trimmedUsername.isEmpty()) {
            view?.showError("IDENTIFIER REQUIRED. ENTER YOUR USER_ID.")
            return
        }
        if (trimmedPassword.isEmpty()) {
            view?.showError("ACCESS CODE REQUIRED.")
            return
        }

        // ── Auth ────────────────────────────────────────────────────────────
        view?.setLoginButtonEnabled(false)

        presenterScope.launch {
            try {
                val user = kotlinx.coroutines.withContext(Dispatchers.IO) {
                    repository.login(trimmedUsername, trimmedPassword)
                }
                if (user != null) {
                    repository.saveSession(user.id)
                    view?.navigateToDashboard()
                } else {
                    view?.showError("INVALID CREDENTIALS. ACCESS DENIED.")
                    view?.setLoginButtonEnabled(true)
                }
            } catch (e: Exception) {
                view?.showError("SYSTEM ERROR: ${e.message}")
                view?.setLoginButtonEnabled(true)
            }
        }
    }

    override fun onRegisterLinkClicked() {
        view?.navigateToRegister()
    }

    override fun detach() {
        presenterScope.cancel()
        view = null
    }
}
