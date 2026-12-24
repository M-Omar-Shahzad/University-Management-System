package edu.ums.app.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemePreferences {

    const val MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    const val MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO
    const val MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES

    fun applySavedTheme(context: Context) {
        val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        val mode = prefs.getInt(Constants.KEY_THEME_MODE, MODE_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun saveAndApplyTheme(context: Context, mode: Int) {
        val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(Constants.KEY_THEME_MODE, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun getSavedTheme(context: Context): Int {
        val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(Constants.KEY_THEME_MODE, MODE_SYSTEM)
    }
}
