package com.example.amparroproject.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.dashboard.DashboardActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.repository.AuthRepository
import com.example.amparroproject.databinding.ActivityLoginBinding

/**
 * View layer for the System Login screen.
 *
 * Implements [AuthContract.LoginView]. Holds zero business logic —
 * all decisions are delegated to [LoginPresenter].
 *
 * On launch, checks SharedPreferences for an existing session.
 * If the user is already logged in, skips directly to Dashboard.
 */
class LoginActivity : AppCompatActivity(), AuthContract.LoginView {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var presenter: AuthContract.LoginPresenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── Session check: skip login if already authenticated ──────────
        val dao = AppDatabase.getInstance(this).userDao()
        val repository = AuthRepository.create(dao, this)

        if (repository.isLoggedIn()) {
            navigateToDashboard()
            return
        }

        // ── Normal login flow ───────────────────────────────────────────
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        presenter = LoginPresenter(this, repository)

        setupLoginButton()
        setupRegisterLink()
    }

    private fun setupLoginButton() {
        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text?.toString() ?: ""
            val password = binding.etPassword.text?.toString() ?: ""
            presenter.onLoginClicked(username, password)
        }
    }

    private fun setupRegisterLink() {
        binding.tvRegisterLink.setOnClickListener {
            presenter.onRegisterLinkClicked()
        }
    }

    // ── AuthContract.LoginView ──────────────────────────────────────────────────

    override fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun clearErrors() {
        binding.tvError.visibility = View.GONE
    }

    override fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun navigateToRegister() {
        startActivity(Intent(this, RegisterActivity::class.java))
    }

    override fun setLoginButtonEnabled(enabled: Boolean) {
        binding.btnLogin.isEnabled = enabled
        binding.btnLogin.alpha = if (enabled) 1f else 0.5f
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::presenter.isInitialized) {
            presenter.detach()
        }
    }
}
