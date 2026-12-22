package com.example.util

import java.util.Locale

/**
 * Ensures the first non-whitespace character of user-entered text is capitalized.
 */
fun String.capitalizeFirstLetter(): String {
    val idx = indexOfFirst { !it.isWhitespace() }
    if (idx == -1) return this
    val ch = this[idx]
    return if (ch.isLowerCase()) {
        substring(0, idx) + ch.titlecase(Locale.getDefault()) + substring(idx + 1)
    } else {
        this
    }
}
