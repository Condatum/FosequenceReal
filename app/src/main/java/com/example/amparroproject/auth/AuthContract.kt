package com.example.amparroproject.auth

/**
 * MVP Contract for the Authentication feature (Login + Register).
 *
 * Defines the strict interface boundary between the Views (Activities)
 * and the Presenters (business logic). Follows the same pattern as
 * [DashboardContract] and [WagerContract].
 */
interface AuthContract {

    // ── Login ───────────────────────────────────────────────────────────────────

    interface LoginView {
        /** Show an error message (e.g., invalid credentials). */
        fun showError(message: String)

        /** Clear all displayed errors. */
        fun clearErrors()

        /** Navigate to the Dashboard after successful login. */
        fun navigateToDashboard()

        /** Navigate to the Register screen. */
        fun navigateToRegister()

        /** Enable or disable the login button during async operations. */
        fun setLoginButtonEnabled(enabled: Boolean)
    }

    interface LoginPresenter {
        /** Called when the AUTHORIZE ACCESS button is tapped. */
        fun onLoginClicked(username: String, password: String)

        /** Called when the "Register" link is tapped. */
        fun onRegisterLinkClicked()

        /** Release View reference to avoid memory leaks. */
        fun detach()
    }

    // ── Register ────────────────────────────────────────────────────────────────

    interface RegisterView {
        /** Show a validation error for a specific field. */
        fun showFieldError(field: RegisterField, message: String)

        /** Clear all validation errors. */
        fun clearErrors()

        /** Show a generic error message (e.g., DB failure). */
        fun showError(message: String)

        /** Navigate to the Login screen after successful registration. */
        fun navigateToLogin()

        /** Enable or disable the register button during async operations. */
        fun setRegisterButtonEnabled(enabled: Boolean)
    }

    interface RegisterPresenter {
        /** Called when the COMMIT TO WAGER button is tapped. */
        fun onRegisterClicked(username: String, email: String, password: String)

        /** Called when the "Return to Login" link is tapped. */
        fun onLoginLinkClicked()

        /** Release View reference to avoid memory leaks. */
        fun detach()
    }

    /** Identifies which input field a registration validation error applies to. */
    enum class RegisterField { USERNAME, EMAIL, PASSWORD }
}
