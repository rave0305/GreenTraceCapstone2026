package com.example.greentracecapstone

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class VerifyProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_profile)

        if (!UserSession.isLoggedIn(this)) {
            Toast.makeText(this, "Please log in to register as a volunteer.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val activityId = intent.getIntExtra(EXTRA_ACTIVITY_ID, 0)
        if (activityId <= 0) {
            Toast.makeText(
                this,
                "Please select an activity before submitting a volunteer application.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        val etFullName = findViewById<TextInputEditText>(R.id.etFullName)
        val etDob = findViewById<TextInputEditText>(R.id.etDob)
        val dropdownGender = findViewById<MaterialAutoCompleteTextView>(R.id.dropdownGender)
        val etMobile = findViewById<TextInputEditText>(R.id.etMobile)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etMunicipality = findViewById<TextInputEditText>(R.id.etMunicipality)
        val etBarangay = findViewById<TextInputEditText>(R.id.etBarangay)
        val cbUnderstand = findViewById<MaterialCheckBox>(R.id.cbUnderstand)
        val cbAgree = findViewById<MaterialCheckBox>(R.id.cbAgree)
        val btnSubmit = findViewById<MaterialButton>(R.id.btnSubmitVolunteer)
        val btnUploadId = findViewById<MaterialButton>(R.id.btnUploadId)

        val genders = listOf("Male", "Female", "Other")
        dropdownGender.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, genders)
        )
        dropdownGender.threshold = Int.MAX_VALUE

        btnSubmit.setOnClickListener {
            val fullName = etFullName.text?.toString()?.trim().orEmpty()
            val dob = etDob.text?.toString()?.trim().orEmpty()
            val gender = dropdownGender.text?.toString()?.trim().orEmpty()
            val mobile = etMobile.text?.toString()?.trim().orEmpty()
            val email = etEmail.text?.toString()?.trim().orEmpty()
            val municipality = etMunicipality.text?.toString()?.trim().orEmpty()
            val barangay = etBarangay.text?.toString()?.trim().orEmpty()
            val understand = cbUnderstand.isChecked
            val agree = cbAgree.isChecked

            if (fullName.isEmpty() || dob.isEmpty() || gender.isEmpty() || mobile.isEmpty() || email.isEmpty() || municipality.isEmpty() || barangay.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!understand || !agree) {
                Toast.makeText(this, "You must agree to the guidelines and terms.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false
            lifecycleScope.launch {
                try {
                    SupabaseRepository.submitVolunteerApplication(
                        activityId = activityId.toLong(),
                        fullName = fullName,
                        dateOfBirth = dob,
                        gender = genderValueForApi(gender),
                        mobileNumber = mobile,
                        email = email,
                        municipality = municipality,
                        barangay = barangay
                    )
                    btnSubmit.isEnabled = true
                    UserSession.setVolunteerRegistered(this@VerifyProfileActivity, true)
                    Toast.makeText(this@VerifyProfileActivity, "Volunteer registration successful.", Toast.LENGTH_LONG).show()
                    finish()
                } catch (ex: Exception) {
                    btnSubmit.isEnabled = true
                    Toast.makeText(this@VerifyProfileActivity, "Registration error: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnUploadId.setOnClickListener {
            Toast.makeText(this, "Upload ID feature coming soon.", Toast.LENGTH_SHORT).show()
        }
    }

    /** Maps dropdown labels to MySQL enum values on the server (`male`, `female`, `other`). */
    private fun genderValueForApi(label: String): String = when (label) {
        "Male" -> "male"
        "Female" -> "female"
        "Other" -> "other"
        else -> label.lowercase()
    }

    companion object {
        const val EXTRA_ACTIVITY_ID = "extra_activity_id"
    }
}
