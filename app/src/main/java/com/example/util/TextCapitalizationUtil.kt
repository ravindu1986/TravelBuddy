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

/**
 * Extracts and capitalizes only the first name token from user-entered text.
 */
fun String.extractFirstName(): String {
    val firstWord = trim()
        .split(Regex("\\s+"))
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
    return firstWord.capitalizeFirstLetter()
}

/**
 * Sanitizes live input for first-name fields so only a single capitalized first name is entered.
 */
fun String.toFirstNameInput(): String {
    val cleaned = trimStart()
        .substringBefore(' ')
        .substringBefore('\t')
        .substringBefore('\n')
    return cleaned.capitalizeFirstLetter()
}

