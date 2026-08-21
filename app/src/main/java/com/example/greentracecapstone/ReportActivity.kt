package com.example.greentracecapstone

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReportActivity : AppCompatActivity() {

    private val selectedPhotos = mutableListOf<Uri>()
    private val MAX_PHOTOS = 5

    private val pickLocationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val latitude = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LATITUDE, Double.NaN)
                ?: Double.NaN
            val longitude = result.data?.getDoubleExtra(MapPickerActivity.EXTRA_LONGITUDE, Double.NaN)
                ?: Double.NaN
            if (!latitude.isNaN() && !longitude.isNaN()) {
                findViewById<TextInputEditText>(R.id.etLocation).setText(
                    getString(R.string.selected_coordinates, latitude, longitude)
                )
            }
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && selectedPhotos.size < MAX_PHOTOS) {
            selectedPhotos.add(uri)
            refreshPhotoPreviews()
            Toast.makeText(this, "Photo ${selectedPhotos.size} selected.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        val categoryDropdown = findViewById<MaterialAutoCompleteTextView>(R.id.dropdownCategory)
        val uploadButton = findViewById<MaterialButton>(R.id.btnUploadImage)
        val submitButton = findViewById<MaterialButton>(R.id.btnSubmitReport)
        val descriptionInput = findViewById<TextInputEditText>(R.id.etDescription)
        val locationInput = findViewById<TextInputEditText>(R.id.etLocation)
        val cbAnonymous = findViewById<MaterialCheckBox>(R.id.cbAnonymous)
        val tvPhotoCount = findViewById<TextView>(R.id.tvPhotoCount)
        refreshPhotoPreviews()

        locationInput.setOnClickListener {
            val intent = Intent(this, MapPickerActivity::class.java)
            parseCoordinates(locationInput.text?.toString()).also { coordinates ->
                if (coordinates != null) {
                    intent.putExtra(MapPickerActivity.EXTRA_LATITUDE, coordinates.first)
                    intent.putExtra(MapPickerActivity.EXTRA_LONGITUDE, coordinates.second)
                }
            }
            pickLocationLauncher.launch(intent)
        }

        // Set up issue type categories
        val categories = listOf(
            "Illegal Logging",
            "Forest Damage",
            "Wildfire Risk",
            "Wildlife Poaching",
            "Pollution",
            "Other"
        )
        categoryDropdown.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, categories)
        )

        uploadButton.setOnClickListener {
            if (selectedPhotos.size >= MAX_PHOTOS) {
                Toast.makeText(this, "Maximum 5 photos allowed.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            pickImageLauncher.launch("image/*")
        }

        submitButton.setOnClickListener {
            val issueType = categoryDropdown.text?.toString()?.trim().orEmpty()
            val description = descriptionInput.text?.toString()?.trim().orEmpty()
            val location = locationInput.text?.toString()?.trim().orEmpty()
            val anonymous = cbAnonymous.isChecked
            val email = SupabaseRepository.currentUserEmail()
                ?: UserSession.getEmail(this).takeIf { it.isNotBlank() }

            if (issueType.isEmpty() || description.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Please fill in issue type, description, and location.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!anonymous && email == null) {
                Toast.makeText(this, "Please log in before submitting a report.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedPhotos.isNotEmpty() && !UserSession.isLoggedIn(this)) {
                Toast.makeText(this, "Please log in to attach report photos.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            submitButton.isEnabled = false
            lifecycleScope.launch {
                try {
                    val coordinates = parseCoordinates(location)
                    val reportId = SupabaseRepository.createReport(
                        issueType = issueType,
                        description = description,
                        location = location,
                        latitude = coordinates?.first,
                        longitude = coordinates?.second,
                        anonymous = anonymous,
                        contactEmail = email
                    )
                    selectedPhotos.forEach { uri ->
                        val bytes = withContext(Dispatchers.IO) { readValidatedPhoto(uri) }
                        SupabaseRepository.uploadReportEvidence(
                            reportId,
                            bytes,
                            uri.lastPathSegment
                        )
                    }
                    submitButton.isEnabled = true
                    Toast.makeText(this@ReportActivity, "Report submitted.", Toast.LENGTH_LONG).show()
                    selectedPhotos.clear()
                    refreshPhotoPreviews()
                    categoryDropdown.setText("")
                    descriptionInput.setText("")
                    locationInput.setText("")
                    cbAnonymous.isChecked = false
                } catch (ex: Exception) {
                    submitButton.isEnabled = true
                    Toast.makeText(this@ReportActivity, "Report error: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_report)
    }

    private fun parseCoordinates(value: String?): Pair<Double, Double>? {
        val match = COORDINATE_PATTERN.find(value.orEmpty()) ?: return null
        val latitude = match.groupValues[1].toDoubleOrNull() ?: return null
        val longitude = match.groupValues[2].toDoubleOrNull() ?: return null
        return latitude to longitude
    }

    private fun readValidatedPhoto(uri: Uri): ByteArray {
        val mimeType = contentResolver.getType(uri).orEmpty()
        require(mimeType in ALLOWED_PHOTO_TYPES) {
            "Choose a JPEG, PNG, or WebP image up to 10 MB."
        }
        val bytes = contentResolver.openInputStream(uri)?.use {
            it.readNBytes(MAX_PHOTO_BYTES + 1)
        } ?: error("Unable to read a selected photo.")
        require(bytes.size <= MAX_PHOTO_BYTES) {
            "Choose a JPEG, PNG, or WebP image up to 10 MB."
        }
        return bytes
    }

    private fun refreshPhotoPreviews() {
        val previewScroll = findViewById<HorizontalScrollView>(R.id.photoPreviewScroll)
        val previewContainer = findViewById<LinearLayout>(R.id.photoPreviewContainer)
        findViewById<TextView>(R.id.tvPhotoCount).text =
            getString(R.string.selected_photo_count, selectedPhotos.size, MAX_PHOTOS)

        previewContainer.removeAllViews()
        previewScroll.visibility = if (selectedPhotos.isEmpty()) View.GONE else View.VISIBLE

        selectedPhotos.forEach { uri ->
            val thumbnailCard = MaterialCardView(this).apply {
                radius = dp(16).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                setStrokeColor(getColor(R.color.green_outline))
                layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)).apply {
                    marginEnd = dp(10)
                }
            }
            val thumbnailFrame = FrameLayout(this)
            val thumbnail = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
                contentDescription = getString(R.string.upload_image)
            }
            Glide.with(this).load(uri).centerCrop().into(thumbnail)

            val removeButton = ImageButton(this).apply {
                layoutParams = FrameLayout.LayoutParams(dp(30), dp(30)).apply {
                    gravity = android.view.Gravity.TOP or android.view.Gravity.END
                    topMargin = dp(5)
                    marginEnd = dp(5)
                }
                setBackgroundResource(R.drawable.remove_photo_background)
                setImageResource(R.drawable.ic_close)
                contentDescription = getString(R.string.remove_photo)
                setPadding(dp(6), dp(6), dp(6), dp(6))
                setOnClickListener {
                    selectedPhotos.remove(uri)
                    refreshPhotoPreviews()
                }
            }
            thumbnailFrame.addView(thumbnail)
            thumbnailFrame.addView(removeButton)
            thumbnailCard.addView(thumbnailFrame)
            previewContainer.addView(thumbnailCard)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val MAX_PHOTO_BYTES = 10 * 1024 * 1024
        private val ALLOWED_PHOTO_TYPES = setOf("image/jpeg", "image/png", "image/webp")
        private val COORDINATE_PATTERN = Regex(
            "Latitude: ([+-]?\\d+(?:\\.\\d+)?), Longitude: ([+-]?\\d+(?:\\.\\d+)?)"
        )
    }

}
