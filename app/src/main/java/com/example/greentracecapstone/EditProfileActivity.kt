package com.example.greentracecapstone

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class EditProfileActivity : AppCompatActivity() {

    private var selectedAvatarBytes: ByteArray? = null
    private var removeCurrentAvatar = false
    private var pendingCameraUri: Uri? = null

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let(::handleSelectedAvatar)
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { captured ->
        val uri = pendingCameraUri
        if (captured && uri != null) {
            handleSelectedAvatar(uri)
        }
        pendingCameraUri = null
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openCamera()
        } else {
            Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_LONG).show()
        }
    }

    private fun handleSelectedAvatar(uri: Uri) {
        lifecycleScope.launch {
            val progressBar = findViewById<ProgressBar>(R.id.progressBar)
            progressBar.visibility = View.VISIBLE
            try {
                val mimeType = contentResolver.getType(uri).orEmpty()
                if (mimeType !in ALLOWED_IMAGE_TYPES) {
                    error(getString(R.string.invalid_profile_picture))
                }
                selectedAvatarBytes = withContext(Dispatchers.IO) { prepareAvatar(uri) }
                removeCurrentAvatar = false
                Glide.with(this@EditProfileActivity)
                    .load(uri)
                    .circleCrop()
                    .into(findViewById(R.id.ivProfilePic))
                findViewById<MaterialButton>(R.id.btnRemovePic).visibility = View.VISIBLE
            } catch (ex: Exception) {
                selectedAvatarBytes = null
                Toast.makeText(
                    this@EditProfileActivity,
                    ex.localizedMessage ?: getString(R.string.invalid_profile_picture),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        if (!UserSession.isLoggedIn(this)) {
            Toast.makeText(this, "Please log in to edit profile.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        val etFirstName = findViewById<TextInputEditText>(R.id.etFirstName)
        val etLastName = findViewById<TextInputEditText>(R.id.etLastName)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etContact = findViewById<TextInputEditText>(R.id.etContact)
        val dropdownBarangay = findViewById<MaterialAutoCompleteTextView>(R.id.dropdownBarangay)
        val btnSave = findViewById<MaterialButton>(R.id.btnSave)
        val btnUploadPic = findViewById<MaterialButton>(R.id.btnUploadPic)
        val btnRemovePic = findViewById<MaterialButton>(R.id.btnRemovePic)
        val profilePicture = findViewById<ImageView>(R.id.ivProfilePic)
        var selectedBarangayId: Long? = null
        var barangays: List<BarangayRecord> = emptyList()

        // Load current profile
        val progressBar = findViewById<android.widget.ProgressBar>(R.id.progressBar)
        progressBar.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            try {
                val profile = SupabaseRepository.getCurrentProfile()
                barangays = SupabaseRepository.getBarangays()
                dropdownBarangay.setAdapter(ArrayAdapter(
                    this@EditProfileActivity,
                    android.R.layout.simple_dropdown_item_1line,
                    barangays.map { it.name }
                ))
                dropdownBarangay.setOnItemClickListener { _, _, position, _ ->
                    selectedBarangayId = barangays.getOrNull(position)?.id
                }
                selectedBarangayId = profile.barangayId
                dropdownBarangay.setText(
                    barangays.firstOrNull { it.id == profile.barangayId }?.name.orEmpty(),
                    false
                )
                etFirstName.setText(profile.firstName)
                etLastName.setText(profile.lastName)
                etEmail.setText(SupabaseRepository.currentUserEmail().orEmpty())
                etContact.setText(profile.phoneNumber.orEmpty())
                if (!profile.avatarUrl.isNullOrBlank()) {
                    Glide.with(this@EditProfileActivity)
                        .load(profile.avatarUrl)
                        .placeholder(R.drawable.ic_profile)
                        .error(R.drawable.ic_profile)
                        .circleCrop()
                        .into(profilePicture)
                    btnRemovePic.visibility = View.VISIBLE
                }
            } catch (ex: Exception) {
                Toast.makeText(this@EditProfileActivity, "Load error: ${ex.localizedMessage}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = android.view.View.GONE
            }
        }

        btnSave.setOnClickListener {
            val firstName = etFirstName.text?.toString()?.trim().orEmpty()
            val lastName = etLastName.text?.toString()?.trim().orEmpty()
            val email = etEmail.text?.toString()?.trim().orEmpty()
            val phone = etContact.text?.toString()?.trim().orEmpty()
            val barangayId = selectedBarangayId

            if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || phone.isEmpty() || barangayId == null) {
                Toast.makeText(this, "Please complete all fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            btnUploadPic.isEnabled = false
            btnRemovePic.isEnabled = false
            progressBar.visibility = View.VISIBLE
            lifecycleScope.launch {
                try {
                    SupabaseRepository.updateProfile(firstName, lastName, phone, barangayId)
                    if (email != SupabaseRepository.currentUserEmail()) {
                        SupabaseRepository.updateEmail(email)
                    }
                    selectedAvatarBytes?.let { SupabaseRepository.uploadProfilePicture(it) }
                    if (removeCurrentAvatar && selectedAvatarBytes == null) {
                        SupabaseRepository.removeProfilePicture()
                    }
                    val profile = SupabaseRepository.getCurrentProfile()
                    UserSession.saveUserSession(this@EditProfileActivity, profile, email)
                    Toast.makeText(this@EditProfileActivity, "Profile updated.", Toast.LENGTH_LONG).show()
                    finish()
                } catch (ex: Exception) {
                    Toast.makeText(this@EditProfileActivity, "Update error: ${ex.localizedMessage}", Toast.LENGTH_LONG).show()
                } finally {
                    btnSave.isEnabled = true
                    btnUploadPic.isEnabled = true
                    btnRemovePic.isEnabled = true
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnUploadPic.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.choose_profile_photo)
                .setItems(
                    arrayOf(
                        getString(R.string.choose_from_gallery),
                        getString(R.string.take_photo)
                    )
                ) { _, selected ->
                    when (selected) {
                        0 -> pickGalleryLauncher.launch("image/*")
                        1 -> launchCameraWithPermission()
                    }
                }
                .show()
        }

        btnRemovePic.setOnClickListener {
            selectedAvatarBytes = null
            removeCurrentAvatar = true
            profilePicture.setImageResource(R.drawable.ic_profile)
            btnRemovePic.visibility = View.GONE
        }
    }

    private fun launchCameraWithPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            openCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        try {
            val photoDirectory = File(cacheDir, "profile_photos").apply { mkdirs() }
            val photoFile = File.createTempFile("avatar_", ".jpg", photoDirectory)
            pendingCameraUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                photoFile
            )
            takePhotoLauncher.launch(pendingCameraUri)
        } catch (_: Exception) {
            pendingCameraUri = null
            Toast.makeText(this, R.string.unable_to_open_camera, Toast.LENGTH_LONG).show()
        }
    }

    private fun prepareAvatar(uri: Uri): ByteArray {
        val original = contentResolver.openInputStream(uri)?.use { input ->
            input.readNBytes(MAX_PROFILE_PICTURE_BYTES + 1)
        } ?: error("Unable to read the selected image.")
        if (original.size > MAX_PROFILE_PICTURE_BYTES) {
            error(getString(R.string.invalid_profile_picture))
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error(getString(R.string.invalid_profile_picture))
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_AVATAR_DIMENSION * 2 ||
            bounds.outHeight / sampleSize > MAX_AVATAR_DIMENSION * 2
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            original,
            0,
            original.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: error(getString(R.string.invalid_profile_picture))

        val scale = minOf(
            1f,
            MAX_AVATAR_DIMENSION.toFloat() / maxOf(bitmap.width, bitmap.height)
        )
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else {
            bitmap
        }
        return ByteArrayOutputStream().use { output ->
            resized.compress(Bitmap.CompressFormat.JPEG, 86, output)
            if (resized !== bitmap) resized.recycle()
            bitmap.recycle()
            output.toByteArray()
        }
    }

    companion object {
        private const val MAX_PROFILE_PICTURE_BYTES = 15 * 1024 * 1024
        private const val MAX_AVATAR_DIMENSION = 1200
        private val ALLOWED_IMAGE_TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }

}
