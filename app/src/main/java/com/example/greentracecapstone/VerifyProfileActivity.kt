package com.example.greentracecapstone

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.app.DatePickerDialog
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class VerifyProfileActivity : AppCompatActivity() {
    private var selectedIdUri: Uri? = null

    private val pickIdLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedIdUri = uri
        findViewById<TextView>(R.id.tvSelectedId).text = if (uri == null) {
            getString(R.string.no_id_selected)
        } else {
            getString(R.string.id_selected, displayName(uri))
        }
    }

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
            Toast.makeText(this, "Please select an activity before applying.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        val dobInput = findViewById<TextInputEditText>(R.id.etDob)
        val genderDropdown = findViewById<MaterialAutoCompleteTextView>(R.id.dropdownGender)
        val understandCheck = findViewById<MaterialCheckBox>(R.id.cbUnderstand)
        val agreeCheck = findViewById<MaterialCheckBox>(R.id.cbAgree)
        val submitButton = findViewById<MaterialButton>(R.id.btnSubmitVolunteer)
        val uploadButton = findViewById<MaterialButton>(R.id.btnUploadId)

        dobInput.setOnClickListener { showBirthdatePicker(dobInput) }

        genderDropdown.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listOf("Male", "Female", "Other"))
        )
        genderDropdown.threshold = Int.MAX_VALUE
        uploadButton.setOnClickListener { pickIdLauncher.launch("image/*") }

        submitButton.setOnClickListener {
            val dateOfBirth = dobInput.text?.toString()?.trim().orEmpty()
            val gender = genderDropdown.text?.toString()?.trim().orEmpty()
            val idUri = selectedIdUri
            val parsedBirthDate = runCatching { LocalDate.parse(dateOfBirth) }.getOrNull()

            if (parsedBirthDate == null || parsedBirthDate.isAfter(LocalDate.now()) || gender.isEmpty()) {
                Toast.makeText(this, "Enter a valid date of birth and select a gender.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (idUri == null) {
                Toast.makeText(this, R.string.id_required, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!understandCheck.isChecked || !agreeCheck.isChecked) {
                Toast.makeText(this, "You must agree to the guidelines and terms.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            submitButton.isEnabled = false
            uploadButton.isEnabled = false
            lifecycleScope.launch {
                try {
                    val idBytes = withContext(Dispatchers.IO) { readValidatedId(idUri) }
                    val applicationId = SupabaseRepository.submitVolunteerApplication(
                        activityId = activityId.toLong(),
                        dateOfBirth = dateOfBirth,
                        gender = genderValueForApi(gender)
                    )
                    SupabaseRepository.uploadApplicationId(applicationId, idBytes, displayName(idUri))
                    UserSession.setVolunteerRegistered(this@VerifyProfileActivity, true)
                    Toast.makeText(this@VerifyProfileActivity, "Volunteer application submitted.", Toast.LENGTH_LONG).show()
                    finish()
                } catch (ex: IllegalArgumentException) {
                    val message = if (ex.message == "Profile is incomplete") {
                        getString(R.string.profile_incomplete_for_application)
                    } else {
                        ex.localizedMessage ?: getString(R.string.invalid_id_image)
                    }
                    Toast.makeText(this@VerifyProfileActivity, message, Toast.LENGTH_LONG).show()
                } catch (ex: Exception) {
                    Toast.makeText(this@VerifyProfileActivity, "Registration error: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                } finally {
                    submitButton.isEnabled = true
                    uploadButton.isEnabled = true
                }
            }
        }
    }

    private fun readValidatedId(uri: Uri): ByteArray {
        val mimeType = contentResolver.getType(uri).orEmpty()
        require(mimeType in ALLOWED_ID_TYPES) { getString(R.string.invalid_id_image) }
        val bytes = contentResolver.openInputStream(uri)?.use { it.readNBytes(MAX_ID_BYTES + 1) }
            ?: error("Unable to read the selected ID image.")
        require(bytes.size <= MAX_ID_BYTES) { getString(R.string.invalid_id_image) }
        return bytes
    }

    private fun showBirthdatePicker(input: TextInputEditText) {
        val today = LocalDate.now()
        val selected = runCatching { LocalDate.parse(input.text?.toString().orEmpty()) }
            .getOrDefault(today.minusYears(18))
        DatePickerDialog(
            this,
            { _, year, month, day ->
                input.setText(LocalDate.of(year, month + 1, day).toString())
            },
            selected.year,
            selected.monthValue - 1,
            selected.dayOfMonth
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
            show()
        }
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0) ?: "ID image"
        }
        return uri.lastPathSegment ?: "ID image"
    }

    private fun genderValueForApi(label: String): String = label.lowercase()

    companion object {
        const val EXTRA_ACTIVITY_ID = "extra_activity_id"
        private const val MAX_ID_BYTES = 10 * 1024 * 1024
        private val ALLOWED_ID_TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }
}
