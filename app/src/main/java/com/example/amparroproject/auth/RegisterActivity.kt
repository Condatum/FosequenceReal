package com.example.amparroproject.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.data.db.AppDatabase
import com.example.amparroproject.data.repository.AuthRepository
import com.example.amparroproject.databinding.ActivityRegisterBinding

/**
 * View layer for the Register (Initiate Protocol) screen.
 *
 * Implements [AuthContract.RegisterView]. Holds zero business logic —
 * all decisions are delegated to [RegisterPresenter].
 */
class RegisterActivity : AppCompatActivity(), AuthContract.RegisterView {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var presenter: AuthContract.RegisterPresenter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPresenter()
        setupRegisterButton()
        setupLoginLink()
    }

    private fun setupPresenter() {
        val dao = AppDatabase.getInstance(this).userDao()
        val repository = AuthRepository.create(dao, this)
        presenter = RegisterPresenter(this, repository)
    }

    private fun setupRegisterButton() {
        binding.btnRegister.setOnClickListener {
            val username = binding.etUsername.text?.toString() ?: ""
            val email = binding.etEmail.text?.toString() ?: ""
            val password = binding.etPassword.text?.toString() ?: ""
            presenter.onRegisterClicked(username, email, password)
        }
    }

    private fun setupLoginLink() {
        binding.tvLoginLink.setOnClickListener {
            presenter.onLoginLinkClicked()
        }
    }

    // ── AuthContract.RegisterView ───────────────────────────────────────────────

    override fun showFieldError(field: AuthContract.RegisterField, message: String) {
        when (field) {
            AuthContract.RegisterField.USERNAME -> binding.tilUsername.error = message
            AuthContract.RegisterField.EMAIL -> binding.tilEmail.error = message
            AuthContract.RegisterField.PASSWORD -> binding.tilPassword.error = message
        }
    }

    override fun clearErrors() {
        binding.tilUsername.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tvError.visibility = View.GONE
    }

    override fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun navigateToLogin() {
        Toast.makeText(this, "PROTOCOL INITIATED. LOG IN.", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun setRegisterButtonEnabled(enabled: Boolean) {
        binding.btnRegister.isEnabled = enabled
        binding.btnRegister.alpha = if (enabled) 1f else 0.5f
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.detach()
    }
}
