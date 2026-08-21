package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class StartupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_startup)

        lifecycleScope.launch {
            // Restore the session while the branded splash screen is visible.
            val sessionRestore = async {
                runCatching { SupabaseProvider.client.auth.awaitInitialization() }
            }
            delay(MINIMUM_SPLASH_DURATION_MS)
            sessionRestore.await()

            val destination = if (SupabaseProvider.client.auth.currentUserOrNull() != null) {
                runCatching { SupabaseRepository.getCurrentProfile() }
                    .onSuccess { ThemeManager.setDark(this@StartupActivity, it.darkMode) }
                MainActivity::class.java
            } else {
                LoginActivity::class.java
            }
            startActivity(Intent(this@StartupActivity, destination).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    companion object {
        private const val MINIMUM_SPLASH_DURATION_MS = 2_000L
    }
}
