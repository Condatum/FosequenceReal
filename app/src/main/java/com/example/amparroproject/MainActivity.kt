package com.example.amparroproject

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.amparroproject.auth.LoginActivity

/**
 * Entry point activity. Immediately redirects to [LoginActivity] and finishes.
 * LoginActivity handles the session check — if already logged in, it skips
 * straight to DashboardActivity.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}