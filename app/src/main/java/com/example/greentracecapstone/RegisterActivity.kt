package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val firstNameInput = findViewById<TextInputEditText>(R.id.etFirstName)
        val lastNameInput = findViewById<TextInputEditText>(R.id.etLastName)
        val emailInput = findViewById<TextInputEditText>(R.id.etRegisterEmail)
        val phoneInput = findViewById<TextInputEditText>(R.id.etRegisterPhone)
        val barangayInput = findViewById<MaterialAutoCompleteTextView>(R.id.dropdownRegisterBarangay)
        val passwordInput = findViewById<TextInputEditText>(R.id.etRegisterPassword)
        val confirmInput = findViewById<TextInputEditText>(R.id.etConfirmPassword)
        val registerButton = findViewById<MaterialButton>(R.id.btnRegister)
        val backToLogin = findViewById<TextView>(R.id.tvBackToLogin)
        var barangays: List<BarangayRecord> = emptyList()
        var selectedBarangayId: Long? = null

        lifecycleScope.launch {
            try {
                barangays = SupabaseRepository.getBarangays()
                barangayInput.setAdapter(
                    ArrayAdapter(
                        this@RegisterActivity,
                        android.R.layout.simple_dropdown_item_1line,
                        barangays.map { it.name }
                    )
                )
                barangayInput.setOnItemClickListener { _, _, position, _ ->
                    selectedBarangayId = barangays.getOrNull(position)?.id
                }
            } catch (ex: Exception) {
                Toast.makeText(
                    this@RegisterActivity,
                    "Unable to load barangays: ${ex.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        registerButton.setOnClickListener {
            val firstName = firstNameInput.text?.toString()?.trim().orEmpty()
            val lastName = lastNameInput.text?.toString()?.trim().orEmpty()
            val email = emailInput.text?.toString()?.trim().orEmpty()
            val phoneNumber = phoneInput.text?.toString()?.trim().orEmpty()
            val password = passwordInput.text?.toString().orEmpty()
            val confirmPassword = confirmInput.text?.toString().orEmpty()

            if (
                firstName.isEmpty() ||
                lastName.isEmpty() ||
                email.isEmpty() ||
                phoneNumber.isEmpty() ||
                selectedBarangayId == null ||
                password.isEmpty() ||
                confirmPassword.isEmpty()
            ) {
                Toast.makeText(this, "Please complete all fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            registerButton.isEnabled = false
            lifecycleScope.launch {
                try {
                    val barangayId = requireNotNull(selectedBarangayId)
                    SupabaseRepository.signUp(
                        email,
                        password,
                        firstName,
                        lastName,
                        phoneNumber,
                        barangayId
                    )
                    SupabaseRepository.completeRegisteredProfile(phoneNumber, barangayId)
                    Toast.makeText(
                        this@RegisterActivity,
                        "Registration successful. Check your email if confirmation is required, then log in.",
                        Toast.LENGTH_LONG
                    ).show()
                    startActivity(Intent(this@RegisterActivity, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                } catch (ex: Exception) {
                    registerButton.isEnabled = true
                    Toast.makeText(this@RegisterActivity, "Registration failed: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }

        backToLogin.setOnClickListener {
            finish()
        }
    }
}
