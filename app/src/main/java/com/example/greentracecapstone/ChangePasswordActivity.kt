package com.example.greentracecapstone

import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class ChangePasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        if (!UserSession.isLoggedIn(this)) {
            Toast.makeText(this, "Please log in to change password.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        val etCurrent = findViewById<TextInputEditText>(R.id.etCurrentPassword)
        val etNew = findViewById<TextInputEditText>(R.id.etNewPassword)
        val etConfirm = findViewById<TextInputEditText>(R.id.etConfirmPassword)

        val btnChange = findViewById<MaterialButton>(R.id.btnChange)
        btnChange.setOnClickListener {
            val current = etCurrent.text?.toString().orEmpty()
            val newP = etNew.text?.toString().orEmpty()
            val confirm = etConfirm.text?.toString().orEmpty()

            if (current.isEmpty() || newP.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "All fields are required.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newP != confirm) {
                Toast.makeText(this, "New passwords do not match.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnChange.isEnabled = false
            lifecycleScope.launch {
                try {
                    SupabaseRepository.changePassword(current, newP)
                    btnChange.isEnabled = true
                    Toast.makeText(this@ChangePasswordActivity, "Password changed.", Toast.LENGTH_LONG).show()
                    finish()
                } catch (ex: Exception) {
                    btnChange.isEnabled = true
                    Toast.makeText(this@ChangePasswordActivity, "Change error: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
