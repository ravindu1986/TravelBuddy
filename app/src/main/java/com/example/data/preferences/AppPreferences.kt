package com.example.data.preferences

import android.content.Context
import com.example.domain.model.sanitizeShareWeight
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName
import org.json.JSONArray
import org.json.JSONObject

data class SavedAttendeeTemplate(
    val name: String,
    val avatarColorHex: Long = 0xFF38BDF8L,
    val shareWeight: Double = 1.0
)

data class AppSettings(
    val isDarkMode: Boolean = true,
    val adminName: String = "",
    val defaultStartLocation: String = "",
    val defaultEndLocation: String = "",
    val savedAttendees: List<SavedAttendeeTemplate> = emptyList()
)

fun mergeSavedAttendees(
    existing: List<SavedAttendeeTemplate>,
    incoming: List<SavedAttendeeTemplate>
): List<SavedAttendeeTemplate> {
    val palette = AppPreferences.DEFAULT_AVATAR_PALETTE
    val map = LinkedHashMap<String, SavedAttendeeTemplate>()
    existing.forEach { item ->
        val clean = item.name.extractFirstName()
        if (clean.isNotBlank()) {
            map[clean.lowercase()] = item.copy(
                name = clean,
                avatarColorHex = if (item.avatarColorHex != 0L) item.avatarColorHex else palette[map.size % palette.size],
                shareWeight = sanitizeShareWeight(item.shareWeight)
            )
        }
    }
    incoming.forEach { item ->
        val clean = item.name.extractFirstName()
        if (clean.isNotBlank()) {
            val key = clean.lowercase()
            val prev = map[key]
            val color = when {
                item.avatarColorHex != 0L -> item.avatarColorHex
                prev != null && prev.avatarColorHex != 0L -> prev.avatarColorHex
                else -> palette[map.size % palette.size]
            }
            map[key] = SavedAttendeeTemplate(
                name = clean,
                avatarColorHex = color,
                shareWeight = sanitizeShareWeight(item.shareWeight)
            )
        }
    }
    return map.values.toList()
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings {
        val isDark = prefs.getBoolean(KEY_DARK_MODE, true)
        val adminName = prefs.getString(KEY_ADMIN_NAME, "").orEmpty().extractFirstName()
        val startLoc = prefs.getString(KEY_DEFAULT_START, "").orEmpty().trim().capitalizeFirstLetter()
        val endLoc = prefs.getString(KEY_DEFAULT_END, "").orEmpty().trim().capitalizeFirstLetter()
        val saved = decodeSavedAttendees(prefs.getString(KEY_SAVED_ATTENDEES, null))
        return AppSettings(
            isDarkMode = isDark,
            adminName = adminName,
            defaultStartLocation = startLoc,
            defaultEndLocation = endLoc,
            savedAttendees = saved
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
        return loadSettings()
    }

    fun saveSavedAttendees(list: List<SavedAttendeeTemplate>): AppSettings {
        val normalized = mergeSavedAttendees(emptyList(), list)
        prefs.edit()
            .putString(KEY_SAVED_ATTENDEES, encodeSavedAttendees(normalized))
            .apply()
        return loadSettings()
    }

    fun upsertSavedAttendees(entries: List<SavedAttendeeTemplate>): AppSettings {
        val current = decodeSavedAttendees(prefs.getString(KEY_SAVED_ATTENDEES, null))
        val merged = mergeSavedAttendees(current, entries)
        prefs.edit()
            .putString(KEY_SAVED_ATTENDEES, encodeSavedAttendees(merged))
            .apply()
        return loadSettings()
    }

    fun removeSavedAttendee(name: String): AppSettings {
        val key = name.extractFirstName().lowercase()
        val current = decodeSavedAttendees(prefs.getString(KEY_SAVED_ATTENDEES, null))
        val updated = current.filterNot { it.name.lowercase() == key }
        prefs.edit()
            .putString(KEY_SAVED_ATTENDEES, encodeSavedAttendees(updated))
            .apply()
        return loadSettings()
    }

    private fun encodeSavedAttendees(list: List<SavedAttendeeTemplate>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("color", item.avatarColorHex)
                    put("share", item.shareWeight)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSavedAttendees(raw: String?): List<SavedAttendeeTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").extractFirstName()
                    if (name.isBlank()) continue
                    val color = obj.optLong("color", DEFAULT_AVATAR_PALETTE[i % DEFAULT_AVATAR_PALETTE.size])
                    val share = sanitizeShareWeight(obj.optDouble("share", 1.0))
                    add(SavedAttendeeTemplate(name = name, avatarColorHex = color, shareWeight = share))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "travel_buddy_settings"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_ADMIN_NAME = "admin_first_name"
        private const val KEY_DEFAULT_START = "default_start_location"
        private const val KEY_DEFAULT_END = "default_end_location"
        private const val KEY_SAVED_ATTENDEES = "saved_attendees_json"

        val DEFAULT_AVATAR_PALETTE: List<Long> = listOf(
            0xFF38BDF8L, // Ice Cyan
            0xFF34D399L, // Aurora Mint
            0xFFFBBF24L, // Sunset Amber
            0xFFFB7185L, // Coral Rose
            0xFFA78BFAL, // Mist Violet
            0xFF60A5FAL, // Sky Blue
            0xFFF472B6L, // Pink
            0xFF2DD4BFL  // Teal
        )
    }
}
