package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.model.ItineraryItem
import com.example.domain.model.TourSummary

sealed interface ReminderScheduleResult {
    data class Scheduled(val triggerAtMillis: Long) : ReminderScheduleResult
    data object PastTime : ReminderScheduleResult
    data object Cancelled : ReminderScheduleResult
}

object TripReminderScheduler {

    fun scheduleStopReminder(
        context: Context,
        tour: TourSummary,
        stop: ItineraryItem
    ): ReminderScheduleResult {
        val minutesBefore = stop.reminderMinutesBefore
        if (minutesBefore == null) {
            cancelStopReminder(context, stop.id)
            return ReminderScheduleResult.Cancelled
        }

        TripReminderReceiver.ensureChannel(context)

        val triggerMillis = TripDateUtil.computeReminderTriggerMillis(
            startIso = tour.startDate,
            dayOffset = stop.dayOffset,
            timeLabel = stop.timeLabel,
            minutesBefore = minutesBefore
        ) ?: return ReminderScheduleResult.PastTime

        if (triggerMillis <= System.currentTimeMillis() + 2_000L) {
            cancelStopReminder(context, stop.id)
            return ReminderScheduleResult.PastTime
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return ReminderScheduleResult.PastTime

        val pendingIntent = buildPendingIntent(context, tour, stop)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
        return ReminderScheduleResult.Scheduled(triggerMillis)
    }

    fun cancelStopReminder(context: Context, stopId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TripReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCodeForStop(stopId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun rescheduleTourReminders(
        context: Context,
        tour: TourSummary,
        items: List<ItineraryItem>
    ) {
        items.forEach { stop ->
            if (stop.reminderMinutesBefore != null) {
                scheduleStopReminder(context, tour, stop)
            } else {
                cancelStopReminder(context, stop.id)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        tour: TourSummary,
        stop: ItineraryItem
    ): PendingIntent {
        val intent = Intent(context, TripReminderReceiver::class.java).apply {
            putExtra(TripReminderReceiver.EXTRA_STOP_ID, stop.id)
            putExtra(TripReminderReceiver.EXTRA_TOUR_NAME, tour.name)
            putExtra(TripReminderReceiver.EXTRA_STOP_TITLE, stop.title)
            putExtra(TripReminderReceiver.EXTRA_TIME_LABEL, stop.timeLabel)
            putExtra(TripReminderReceiver.EXTRA_PLACE_NAME, stop.placeName.orEmpty())
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForStop(stop.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeForStop(stopId: Long): Int = ((stopId * 31L) + 9001L).toInt()
}
