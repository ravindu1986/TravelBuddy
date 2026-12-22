package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object WebLinkUtil {
    private val HOST_PATTERN = Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/.*)?$")

    /**
     * Validates and normalizes a pasted or typed web address.
     * Allows only http:// or https:// URLs with a non-blank host.
     * Auto-prefixes https:// when a bare domain like "booking.com/hotel" is provided.
     * Returns null for blank input or unsafe schemes (javascript:, file:, content:, intent:, etc.).
     */
    fun normalizeWebUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        val candidate = if (trimmed.contains("://")) {
            trimmed
        } else if (trimmed.contains(':') && !trimmed.startsWith("localhost", ignoreCase = true)) {
            // Reject explicit non-http schemes like javascript:alert(1) or mailto:
            return null
        } else if (HOST_PATTERN.matches(trimmed) || trimmed.startsWith("localhost", ignoreCase = true)) {
            "https://$trimmed"
        } else {
            return null
        }

        val schemeSeparator = candidate.indexOf("://")
        if (schemeSeparator <= 0) return null
        val scheme = candidate.substring(0, schemeSeparator).lowercase()
        if (scheme != "http" && scheme != "https") return null

        val afterScheme = candidate.substring(schemeSeparator + 3)
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfter('@').substringBefore(':')
        if (host.isBlank() || host.contains(Regex("\\s"))) return null

        return candidate
    }

    fun isValidOrBlank(raw: String): Boolean {
        return raw.isBlank() || normalizeWebUrl(raw) != null
    }

    fun displayHostLabel(raw: String): String {
        val normalized = normalizeWebUrl(raw) ?: return raw.trim()
        val afterScheme = normalized.substringAfter("://")
        return afterScheme.substringBefore('/').substringBefore('?').removePrefix("www.")
    }

    fun openWebUrl(context: Context, rawUrl: String) {
        val normalized = normalizeWebUrl(rawUrl)
        if (normalized == null) {
            Toast.makeText(context, "Invalid web address. Use an http:// or https:// link.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No browser app found to open this link.", Toast.LENGTH_SHORT).show()
        }
    }
}
