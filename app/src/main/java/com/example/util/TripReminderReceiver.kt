package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class TripReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val stopId = intent.getLongExtra(EXTRA_STOP_ID, 0L)
        val tourName = intent.getStringExtra(EXTRA_TOUR_NAME).orEmpty().ifBlank { "Travel Buddy" }
        val stopTitle = intent.getStringExtra(EXTRA_STOP_TITLE).orEmpty().ifBlank { "Scheduled Activity" }
        val timeLabel = intent.getStringExtra(EXTRA_TIME_LABEL).orEmpty()
        val placeName = intent.getStringExtra(EXTRA_PLACE_NAME).orEmpty()

        ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            stopId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detailLine = buildList {
            if (timeLabel.isNotBlank()) add(timeLabel)
            if (placeName.isNotBlank()) add(placeName)
            add(tourName)
        }.joinToString(" • ")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Upcoming: $stopTitle")
            .setContentText(detailLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detailLine))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                (stopId.toInt() and 0x7FFFFFFF).coerceAtLeast(1001),
                notification
            )
        }
    }

    companion object {
        const val CHANNEL_ID = "trip_schedule_reminders"
        const val EXTRA_STOP_ID = "extra_stop_id"
        const val EXTRA_TOUR_NAME = "extra_tour_name"
        const val EXTRA_STOP_TITLE = "extra_stop_title"
        const val EXTRA_TIME_LABEL = "extra_time_label"
        const val EXTRA_PLACE_NAME = "extra_place_name"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Trip Schedule Reminders",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Alerts for upcoming scheduled itinerary stops and bookings."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
