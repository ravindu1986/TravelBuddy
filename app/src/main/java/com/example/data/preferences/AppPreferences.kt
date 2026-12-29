package com.example.data.preferences

import android.content.Context
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName

data class AppSettings(
    val isDarkMode: Boolean = true,
    val adminName: String = "",
    val defaultStartLocation: String = "",
    val defaultEndLocation: String = ""
)

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val isDark = prefs.getBoolean(KEY_DARK_MODE, true)
        val adminName = prefs.getString(KEY_ADMIN_NAME, "").orEmpty().extractFirstName()
        val startLoc = prefs.getString(KEY_DEFAULT_START, "").orEmpty().trim().capitalizeFirstLetter()
        val endLoc = prefs.getString(KEY_DEFAULT_END, "").orEmpty().trim().capitalizeFirstLetter()
        return AppSettings(
            isDarkMode = isDark,
            adminName = adminName,
            defaultStartLocation = startLoc,
            defaultEndLocation = endLoc
        )
    }

    fun saveDarkMode(isDarkMode: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, isDarkMode).apply()
    }

    fun saveAdminProfile(
        adminName: String,
        startLocation: String,
        endLocation: String
    ): AppSettings {
        val cleanName = adminName.extractFirstName()
        val cleanStart = startLocation.trim().capitalizeFirstLetter()
        val cleanEnd = endLocation.trim().capitalizeFirstLetter()
        prefs.edit()
            .putString(KEY_ADMIN_NAME, cleanName)
            .putString(KEY_DEFAULT_START, cleanStart)
            .putString(KEY_DEFAULT_END, cleanEnd)
            .apply()
        return AppSettings(
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            adminName = cleanName,
            defaultStartLocation = cleanStart,
            defaultEndLocation = cleanEnd
        )
    }

    companion object {
        private const val PREFS_NAME = "travel_buddy_settings"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_ADMIN_NAME = "admin_first_name"
        private const val KEY_DEFAULT_START = "default_start_location"
        private const val KEY_DEFAULT_END = "default_end_location"
    }
}
