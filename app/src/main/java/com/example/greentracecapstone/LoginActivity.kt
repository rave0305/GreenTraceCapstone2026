package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val emailInput = findViewById<TextInputEditText>(R.id.etEmail)
        val passwordInput = findViewById<TextInputEditText>(R.id.etPassword)
        val loginButton = findViewById<MaterialButton>(R.id.btnLogin)
        val registerText = findViewById<TextView>(R.id.tvGoToRegister)
        val loginProgress = findViewById<LinearLayout>(R.id.loginProgressContainer)

        loginButton.setOnClickListener {
            val email = emailInput.text?.toString()?.trim().orEmpty()
            val password = passwordInput.text?.toString().orEmpty()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter your email and password.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loginButton.isEnabled = false
            emailInput.isEnabled = false
            passwordInput.isEnabled = false
            registerText.isEnabled = false
            loginProgress.visibility = View.VISIBLE
            lifecycleScope.launch {
                try {
                    SupabaseRepository.signIn(email, password)
                    val profile = SupabaseRepository.getCurrentProfile()
                    UserSession.saveUserSession(this@LoginActivity, profile, email)
                    ThemeManager.setDark(this@LoginActivity, profile.darkMode)
                    startActivity(Intent(this@LoginActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    finish()
                } catch (ex: Exception) {
                    loginButton.isEnabled = true
                    emailInput.isEnabled = true
                    passwordInput.isEnabled = true
                    registerText.isEnabled = true
                    loginProgress.visibility = View.GONE
                    Toast.makeText(this@LoginActivity, "Login failed: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }

        registerText.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
