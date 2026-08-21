package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {

    private var restoringThemeSwitch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!UserSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        setContentView(R.layout.activity_profile)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        backButton.setOnClickListener { finish() }

        val logoutButton = findViewById<MaterialButton>(R.id.btnLogout)
        logoutButton.setOnClickListener {
            logoutButton.isEnabled = false
            lifecycleScope.launch {
                UserSession.clear(this@ProfileActivity)
                val intent = Intent(this@ProfileActivity, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        // menu cards
        val cardEdit = findViewById<MaterialCardView>(R.id.cardEditProfile)
        val cardChange = findViewById<MaterialCardView>(R.id.cardChangePassword)

        cardEdit.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        cardChange.setOnClickListener {
            startActivity(Intent(this, ChangePasswordActivity::class.java))
        }
        findViewById<MaterialSwitch>(R.id.switchDarkMode).apply {
            isChecked = ThemeManager.isDark(this@ProfileActivity)
            setOnCheckedChangeListener { switch, checked ->
                if (restoringThemeSwitch || checked == ThemeManager.isDark(this@ProfileActivity)) {
                    return@setOnCheckedChangeListener
                }
                switch.isEnabled = false
                lifecycleScope.launch {
                    try {
                        SupabaseRepository.updateThemePreference(checked)
                        // AppCompat must recreate the visible Activity to swap resources.
                        // Removing its window animation prevents a bright/dark transition flash.
                        window.setWindowAnimations(0)
                        ThemeManager.setDark(this@ProfileActivity, checked)
                        @Suppress("DEPRECATION")
                        overridePendingTransition(0, 0)
                    } catch (exception: Exception) {
                        restoringThemeSwitch = true
                        switch.isChecked = !checked
                        restoringThemeSwitch = false
                        switch.isEnabled = true
                        Toast.makeText(
                            this@ProfileActivity,
                            "Could not save theme preference: ${exception.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        // bottom navigation
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        BottomNavHelper.setup(this, bottomNav, R.id.nav_profile)
    }

    override fun onResume() {
        super.onResume()
        if (UserSession.isLoggedIn(this) && findViewById<View?>(R.id.ivProfileAvatar) != null) {
            loadUserInfo()
        }
    }

    private fun loadUserInfo() {
        val avatar = findViewById<ImageView>(R.id.ivProfileAvatar)
        val name = findViewById<TextView>(R.id.tvProfileName)
        val email = findViewById<TextView>(R.id.tvProfileEmail)
        val barangay = findViewById<TextView>(R.id.tvProfileBarangay)
        val role = findViewById<TextView>(R.id.tvProfileRole)
        val progress = findViewById<ProgressBar>(R.id.profileInfoProgress)

        name.text = UserSession.getFullName(this).ifBlank { getString(R.string.profile) }
        email.text = SupabaseRepository.currentUserEmail()
            ?: UserSession.getEmail(this).ifBlank { "Email unavailable" }
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val profile = SupabaseRepository.getCurrentProfile()
                val barangays = SupabaseRepository.getBarangays()
                name.text = listOf(profile.firstName, profile.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .ifBlank { getString(R.string.profile) }
                barangay.text = barangays
                    .firstOrNull { it.id == profile.barangayId }
                    ?.name
                    ?: "Barangay not set"
                role.text = if (profile.role == "admin" || profile.role == "super_admin") {
                    "Admin"
                } else {
                    "Volunteer"
                }
                Glide.with(this@ProfileActivity)
                    .load(profile.avatarUrl)
                    .placeholder(R.drawable.ic_profile)
                    .error(R.drawable.ic_profile)
                    .circleCrop()
                    .into(avatar)
            } catch (_: Exception) {
                barangay.text = "Barangay unavailable"
                role.text = "Volunteer"
            } finally {
                progress.visibility = View.GONE
            }
        }
    }
}
