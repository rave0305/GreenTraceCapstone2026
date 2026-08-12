package com.example.greentracecapstone

import android.content.Context
import io.github.jan.supabase.auth.auth

object UserSession {
    private const val PREFS_NAME = "greentrace_session"
    private const val KEY_FIRST_NAME = "first_name"
    private const val KEY_LAST_NAME = "last_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_ROLE = "role"
    private const val KEY_VOLUNTEER_REGISTERED = "volunteer_registered"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveUserSession(context: Context, profile: ProfileRecord, email: String) {
        prefs(context).edit().apply {
            putString(KEY_FIRST_NAME, profile.firstName)
            putString(KEY_LAST_NAME, profile.lastName)
            putString(KEY_EMAIL, email)
            putString(KEY_ROLE, profile.role)
            apply()
        }
    }

    suspend fun clear(context: Context) {
        runCatching { SupabaseRepository.signOut() }
        prefs(context).edit().clear().apply()
    }

    fun isLoggedIn(context: Context): Boolean =
        runCatching { SupabaseProvider.client.auth.currentUserOrNull() != null }.getOrDefault(false)

    fun getUserId(): String = requireNotNull(SupabaseRepository.currentUserId())

    fun getEmail(context: Context): String = prefs(context).getString(KEY_EMAIL, "") ?: ""

    fun getFullName(context: Context): String {
        val firstName = prefs(context).getString(KEY_FIRST_NAME, "") ?: ""
        val lastName = prefs(context).getString(KEY_LAST_NAME, "") ?: ""
        return listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
    }

    fun setVolunteerRegistered(context: Context, registered: Boolean) {
        prefs(context).edit().putBoolean(KEY_VOLUNTEER_REGISTERED, registered).apply()
    }

    fun isVolunteerRegistered(context: Context): Boolean = prefs(context).getBoolean(KEY_VOLUNTEER_REGISTERED, false)
}
