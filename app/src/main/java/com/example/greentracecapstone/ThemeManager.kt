package com.example.greentracecapstone

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {
    private const val PREFS = "appearance_preferences"
    private const val DARK = "dark_mode"
    fun isDark(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(DARK, false)
    fun apply(context: Context) {
        AppCompatDelegate.setDefaultNightMode(if (isDark(context)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
    }
    fun setDark(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(DARK, enabled).apply()
        val requestedMode = if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (AppCompatDelegate.getDefaultNightMode() != requestedMode) {
            AppCompatDelegate.setDefaultNightMode(requestedMode)
        }
    }
}
