package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.domain.model.ItineraryItem
import com.example.domain.model.ReminderLeadOption
import com.example.domain.model.TourSummary
import com.example.domain.model.VisitingPlace
import java.io.File
import java.util.Locale

object CalendarShareUtil {

    fun openStopInCalendarApp(
        context: Context,
        tour: TourSummary,
        stop: ItineraryItem
    ) {
        val beginMillis = TripDateUtil.parseDateTimeMillis(tour.startDate, stop.dayOffset, stop.timeLabel)
        val hasExplicitTime = TripDateUtil.parseTimeHourMinute(stop.timeLabel) != null
        val endMillis = beginMillis?.plus(60 * 60 * 1000L)

        val description = buildString {
            appendLine("Tour: ${tour.name}")
            appendLine("Category: ${stop.category.displayName}")
            if (stop.estimatedCost > 0.0) {
                appendLine("Estimated Cost: ${tour.currencySymbol} ${String.format(Locale.US, "%.2f", stop.estimatedCost)}")
            }
            if (stop.reminderMinutesBefore != null) {
                appendLine("Reminder: ${ReminderLeadOption.labelForMinutes(stop.reminderMinutesBefore)}")
            }
            if (stop.notes.isNotBlank()) {
                appendLine()
                append(stop.notes)
            }
        }.trim()

        val insertIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "${stop.title} (${tour.name})")
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            if (!stop.placeName.isNullOrBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, stop.placeName)
            }
            if (beginMillis != null) {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
                if (hasExplicitTime && endMillis != null) {
                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
                } else {
                    putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                }
            }
            if (stop.reminderMinutesBefore != null) {
                putExtra(CalendarContract.Events.HAS_ALARM, 1)
            }
        }

        try {
            context.startActivity(insertIntent)
        } catch (_: ActivityNotFoundException) {
            // Fall back to sharing/opening a single-event .ics file
            val icsFile = writeScheduleIcsFile(context, tour, emptyList(), listOf(stop))
            openOrShareIcsFile(context, icsFile, "${tour.name} — ${stop.title}", preferView = true)
        }
    }

    fun exportFullScheduleToCalendarApp(
        context: Context,
        tour: TourSummary,
        places: List<VisitingPlace>,
        itineraryItems: List<ItineraryItem>
    ) {
        if (itineraryItems.size == 1 && places.isEmpty()) {
            openStopInCalendarApp(context, tour, itineraryItems.first())
            return
        }
        val icsFile = writeScheduleIcsFile(context, tour, places, itineraryItems)
        openOrShareIcsFile(
            context = context,
            icsFile = icsFile,
            subject = "${tour.name} — Trip Schedule",
            preferView = true,
            fallbackTour = tour,
            fallbackStop = itineraryItems.firstOrNull()
        )
    }

    fun shareScheduleWithOthers(
        context: Context,
        tour: TourSummary,
        places: List<VisitingPlace>,
        itineraryItems: List<ItineraryItem>
    ) {
        val icsFile = writeScheduleIcsFile(context, tour, places, itineraryItems)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", icsFile)
        val summaryText = buildShareScheduleSummaryText(tour, places, itineraryItems)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_SUBJECT, "${tour.name} — Schedule & Calendar")
            putExtra(Intent.EXTRA_TEXT, summaryText)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Share Schedule"))
        } catch (_: ActivityNotFoundException) {
            val textOnlyIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${tour.name} — Schedule")
                putExtra(Intent.EXTRA_TEXT, summaryText)
            }
            context.startActivity(Intent.createChooser(textOnlyIntent, "Share Schedule"))
        }
    }

    private fun openOrShareIcsFile(
        context: Context,
        icsFile: File,
        subject: String,
        preferView: Boolean,
        fallbackTour: TourSummary? = null,
        fallbackStop: ItineraryItem? = null
    ) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", icsFile)
        if (preferView) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/calendar")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(viewIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to CalendarContract insert if there's a stop, otherwise share sheet for .ics
                if (fallbackTour != null && fallbackStop != null) {
                    runCatching {
                        openStopInCalendarApp(context, fallbackTour, fallbackStop)
                        return
                    }
                }
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Import or Share Calendar (.ics)"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No calendar app found on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun writeScheduleIcsFile(
        context: Context,
        tour: TourSummary,
        places: List<VisitingPlace>,
        itineraryItems: List<ItineraryItem>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = tour.name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "trip_schedule" }
        val outFile = File(dir, "${safeName}_schedule.ics")
        outFile.writeText(buildIcsContent(tour, places, itineraryItems), Charsets.UTF_8)
        return outFile
    }

    fun buildIcsContent(
        tour: TourSummary,
        places: List<VisitingPlace>,
        itineraryItems: List<ItineraryItem>
    ): String {
        val nowUtc = TripDateUtil.formatIcsTimestampUtc(System.currentTimeMillis())
        return buildString {
            append("BEGIN:VCALENDAR\r\n")
            append("VERSION:2.0\r\n")
            append("PRODID:-//Travel Buddy//Tour Schedule//EN\r\n")
            append("CALSCALE:GREGORIAN\r\n")
            append("METHOD:PUBLISH\r\n")
            append("X-WR-CALNAME:${escapeIcsText(tour.name)}\r\n")

            if (itineraryItems.isNotEmpty()) {
                itineraryItems.sortedWith(compareBy({ it.dayOffset }, { it.timeLabel }, { it.id })).forEach { stop ->
                    val beginMillis = TripDateUtil.parseDateTimeMillis(tour.startDate, stop.dayOffset, stop.timeLabel)
                    val hasExplicitTime = TripDateUtil.parseTimeHourMinute(stop.timeLabel) != null
                    val isoDate = TripDateUtil.addDaysIso(tour.startDate, stop.dayOffset)
                    val nextIsoDate = TripDateUtil.addDaysIso(tour.startDate, stop.dayOffset + 1)

                    append("BEGIN:VEVENT\r\n")
                    append("UID:tripbuddy-tour-${tour.id}-stop-${stop.id}@tripbuddy.app\r\n")
                    append("DTSTAMP:$nowUtc\r\n")
                    if (hasExplicitTime && beginMillis != null) {
                        val endMillis = beginMillis + 60 * 60 * 1000L
                        append("DTSTART:${TripDateUtil.formatIcsTimestampUtc(beginMillis)}\r\n")
                        append("DTEND:${TripDateUtil.formatIcsTimestampUtc(endMillis)}\r\n")
                    } else {
                        append("DTSTART;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(isoDate)}\r\n")
                        append("DTEND;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(nextIsoDate)}\r\n")
                    }
                    append("SUMMARY:${escapeIcsText("${stop.title} (${tour.name})")}\r\n")
                    if (!stop.placeName.isNullOrBlank()) {
                        append("LOCATION:${escapeIcsText(stop.placeName)}\r\n")
                    }
                    val descParts = buildList {
                        add("Category: ${stop.category.displayName}")
                        if (stop.estimatedCost > 0.0) {
                            add("Estimated Cost: ${tour.currencySymbol} ${String.format(Locale.US, "%.2f", stop.estimatedCost)}")
                        }
                        if (stop.notes.isNotBlank()) add(stop.notes)
                    }
                    append("DESCRIPTION:${escapeIcsText(descParts.joinToString("\\n"))}\r\n")
                    val leadMin = stop.reminderMinutesBefore
                    if (leadMin != null) {
                        append("BEGIN:VALARM\r\n")
                        append("ACTION:DISPLAY\r\n")
                        append("DESCRIPTION:${escapeIcsText("Reminder: ${stop.title}")}\r\n")
                        append("TRIGGER:-PT${leadMin.coerceAtLeast(0)}M\r\n")
                        append("END:VALARM\r\n")
                    }
                    append("END:VEVENT\r\n")
                }
            } else if (places.isNotEmpty()) {
                places.forEach { place ->
                    val startIso = TripDateUtil.addDaysIso(tour.startDate, place.startDayOffset)
                    val endExclusiveIso = TripDateUtil.addDaysIso(tour.startDate, place.endDayOffset + 1)
                    append("BEGIN:VEVENT\r\n")
                    append("UID:tripbuddy-tour-${tour.id}-place-${place.id}@tripbuddy.app\r\n")
                    append("DTSTAMP:$nowUtc\r\n")
                    append("DTSTART;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(startIso)}\r\n")
                    append("DTEND;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(endExclusiveIso)}\r\n")
                    append("SUMMARY:${escapeIcsText("${place.name} — ${tour.name}")}\r\n")
                    append("LOCATION:${escapeIcsText(place.name)}\r\n")
                    if (place.notes.isNotBlank()) {
                        append("DESCRIPTION:${escapeIcsText(place.notes)}\r\n")
                    }
                    append("END:VEVENT\r\n")
                }
            } else {
                val endExclusive = TripDateUtil.addDaysIso(tour.endDate, 1)
                append("BEGIN:VEVENT\r\n")
                append("UID:tripbuddy-tour-${tour.id}@tripbuddy.app\r\n")
                append("DTSTAMP:$nowUtc\r\n")
                append("DTSTART;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(tour.startDate)}\r\n")
                append("DTEND;VALUE=DATE:${TripDateUtil.formatIcsDateOnly(endExclusive)}\r\n")
                append("SUMMARY:${escapeIcsText(tour.name)}\r\n")
                append("END:VEVENT\r\n")
            }

            append("END:VCALENDAR\r\n")
        }
    }

    fun buildShareScheduleSummaryText(
        tour: TourSummary,
        places: List<VisitingPlace>,
        itineraryItems: List<ItineraryItem>
    ): String {
        val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)
        val byDay = itineraryItems.groupBy { it.dayOffset }
        return buildString {
            appendLine("${tour.name} — Schedule")
            appendLine(TripDateUtil.formatDateRange(tour.startDate, tour.endDate))
            if (places.isNotEmpty()) {
                appendLine("Destinations: ${places.joinToString(" → ") { it.name }}")
            }
            appendLine()
            for (dayOffset in 0 until totalDays) {
                val dayStops = byDay[dayOffset].orEmpty()
                appendLine("${TripDateUtil.formatDayLabel(tour.startDate, dayOffset)} (${TripDateUtil.formatFullDayDate(tour.startDate, dayOffset)})")
                if (dayStops.isEmpty()) {
                    appendLine("  • No scheduled stops")
                } else {
                    dayStops.forEach { stop ->
                        val timePart = if (stop.timeLabel.isNotBlank()) "[${stop.timeLabel}] " else ""
                        val placePart = if (!stop.placeName.isNullOrBlank()) " @ ${stop.placeName}" else ""
                        val remPart = stop.reminderMinutesBefore?.let { " [Reminder: ${ReminderLeadOption.labelForMinutes(it)}]" }.orEmpty()
                        appendLine("  • $timePart${stop.title}$placePart$remPart")
                    }
                }
            }
            appendLine()
            append("Open the attached .ics file to import into Google Calendar or your device calendar.")
        }
    }

    private fun escapeIcsText(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
    }
}
