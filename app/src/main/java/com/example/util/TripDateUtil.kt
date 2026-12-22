package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

object TripDateUtil {
    private const val ISO_PATTERN = "yyyy-MM-dd"

    private fun newIsoFormat(): SimpleDateFormat {
        return SimpleDateFormat(ISO_PATTERN, Locale.US).apply {
            isLenient = false
        }
    }

    private fun newDisplayFormat(): SimpleDateFormat {
        return SimpleDateFormat("MMM d", Locale.getDefault())
    }

    private fun newFullDisplayFormat(): SimpleDateFormat {
        return SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    }

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return newIsoFormat().format(cal.time)
    }

    fun addDaysIso(baseIso: String, days: Int): String {
        val cal = parseToCalendar(baseIso) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return newIsoFormat().format(cal.time)
    }

    fun totalDaysInclusive(startIso: String, endIso: String): Int {
        val start = parseToCalendar(startIso) ?: return 1
        val end = parseToCalendar(endIso) ?: return 1
        val diffMillis = end.timeInMillis - start.timeInMillis
        val diffDays = (diffMillis / (1000L * 60L * 60L * 24L)).toInt()
        return max(1, diffDays + 1)
    }

    fun formatShortDate(iso: String): String {
        val cal = parseToCalendar(iso) ?: return iso
        return newDisplayFormat().format(cal.time)
    }

    fun formatDayLabel(startIso: String, dayOffset: Int): String {
        val targetIso = addDaysIso(startIso, dayOffset)
        val cal = parseToCalendar(targetIso) ?: return "Day ${dayOffset + 1}"
        return "Day ${dayOffset + 1} • ${newDisplayFormat().format(cal.time)}"
    }

    fun formatDayLabels(startIso: String, dayOffsets: List<Int>): String {
        val clean = dayOffsets.distinct().sorted()
        if (clean.isEmpty()) return formatDayLabel(startIso, 0)
        if (clean.size == 1) return formatDayLabel(startIso, clean.first())
        val isContiguous = clean.zipWithNext().all { (a, b) -> b == a + 1 }
        return if (isContiguous) {
            val firstNum = clean.first() + 1
            val lastNum = clean.last() + 1
            val firstDate = formatShortDate(addDaysIso(startIso, clean.first()))
            val lastDate = formatShortDate(addDaysIso(startIso, clean.last()))
            "Days $firstNum–$lastNum • $firstDate–$lastDate"
        } else {
            val dayNums = clean.joinToString(", ") { "${it + 1}" }
            val dates = clean.joinToString(", ") { formatShortDate(addDaysIso(startIso, it)) }
            "Days $dayNums • $dates"
        }
    }

    fun formatIsoDatesList(startIso: String, dayOffsets: List<Int>): String {
        val clean = dayOffsets.distinct().sorted()
        if (clean.isEmpty()) return addDaysIso(startIso, 0)
        return clean.joinToString(", ") { addDaysIso(startIso, it) }
    }

    fun formatFullDayDate(startIso: String, dayOffset: Int): String {
        val targetIso = addDaysIso(startIso, dayOffset)
        val cal = parseToCalendar(targetIso) ?: return targetIso
        return newFullDisplayFormat().format(cal.time)
    }

    fun formatDateRange(startIso: String, endIso: String): String {
        val start = formatShortDate(startIso)
        val end = formatShortDate(endIso)
        val days = totalDaysInclusive(startIso, endIso)
        return "$start – $end ($days ${if (days == 1) "day" else "days"})"
    }

    fun daysFromToday(targetIso: String): Int {
        val today = parseToCalendar(todayIso()) ?: return 0
        val target = parseToCalendar(targetIso) ?: return 0
        val diffMillis = target.timeInMillis - today.timeInMillis
        return (diffMillis / (1000L * 60L * 60L * 24L)).toInt()
    }

    fun parseTimeHourMinute(timeLabel: String): Pair<Int, Int>? {
        val clean = timeLabel.trim().uppercase(Locale.US)
        if (clean.isBlank()) return null

        val amPmMatch = Regex("""^(\d{1,2})(?::(\d{2}))?\s*(AM|PM)$""").find(clean)
        if (amPmMatch != null) {
            val rawHour = amPmMatch.groupValues[1].toIntOrNull() ?: return null
            val min = amPmMatch.groupValues[2].toIntOrNull() ?: 0
            val amPm = amPmMatch.groupValues[3]
            if (rawHour !in 1..12 || min !in 0..59) return null
            val hour24 = when {
                amPm == "AM" && rawHour == 12 -> 0
                amPm == "PM" && rawHour != 12 -> rawHour + 12
                else -> rawHour
            }
            return hour24 to min
        }

        val h24Match = Regex("""^(\d{1,2}):(\d{2})$""").find(clean)
        if (h24Match != null) {
            val hour24 = h24Match.groupValues[1].toIntOrNull() ?: return null
            val min = h24Match.groupValues[2].toIntOrNull() ?: return null
            if (hour24 in 0..23 && min in 0..59) {
                return hour24 to min
            }
        }
        return null
    }

    fun parseDateTimeMillis(
        startIso: String,
        dayOffset: Int,
        timeLabel: String,
        defaultHour: Int = 9,
        defaultMinute: Int = 0
    ): Long? {
        val targetIso = addDaysIso(startIso, dayOffset)
        val cal = parseToCalendar(targetIso) ?: return null
        val parsed = parseTimeHourMinute(timeLabel)
        val hour = parsed?.first ?: defaultHour
        val minute = parsed?.second ?: defaultMinute
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun computeReminderTriggerMillis(
        startIso: String,
        dayOffset: Int,
        timeLabel: String,
        minutesBefore: Int
    ): Long? {
        val eventMillis = parseDateTimeMillis(startIso, dayOffset, timeLabel) ?: return null
        return eventMillis - minutesBefore.coerceAtLeast(0) * 60_000L
    }

    fun formatIcsTimestampUtc(epochMillis: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(epochMillis)
    }

    fun formatIcsDateOnly(iso: String): String {
        return iso.replace("-", "").takeIf { it.length == 8 } ?: "20260101"
    }

    private fun parseToCalendar(iso: String): Calendar? {
        return try {
            val date = newIsoFormat().parse(iso) ?: return null
            Calendar.getInstance(TimeZone.getDefault()).apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }
}
