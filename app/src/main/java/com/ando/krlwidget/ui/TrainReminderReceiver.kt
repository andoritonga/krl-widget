package com.ando.krlwidget.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteTimeResolver

class TrainReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val stationName = intent.getStringExtra(EXTRA_STATION_NAME) ?: "KRL"
        val destination = intent.getStringExtra(EXTRA_DESTINATION) ?: ""
        val trainId = intent.getStringExtra(EXTRA_TRAIN_ID) ?: ""
        val timeWib = intent.getStringExtra(EXTRA_TIME_WIB) ?: ""
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat Kereta KRL",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi sebelum kereta KRL berangkat"
        }
        nm.createNotificationChannel(channel)

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return
        }

        val notifId = (trainId + timeWib).hashCode()
        val openIntent = Intent(context, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("KA $trainId berangkat $minutesBefore mnt lagi ($timeWib WIB)")
            .setContentText("$stationName → $destination")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            nm.notify(notifId, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "krl_train_reminders"
        private const val EXTRA_STATION_NAME = "extra_station_name"
        private const val EXTRA_DESTINATION = "extra_destination"
        private const val EXTRA_TRAIN_ID = "extra_train_id"
        private const val EXTRA_TIME_WIB = "extra_time_wib"
        private const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"

        fun scheduleReminder(
            context: Context,
            stationName: String,
            destination: String,
            trainId: String,
            timeWib: String,
            minutesUntilDeparture: Int,
            minutesBefore: Int
        ): Boolean {
            val triggerInMinutes = minutesUntilDeparture - minutesBefore
            if (triggerInMinutes <= 0) return false

            val triggerAtMillis = CommuteTimeResolver.nowWib()
                .plusMinutes(triggerInMinutes.toLong())
                .withSecond(0)
                .toInstant()
                .toEpochMilli()

            val intent = Intent(context, TrainReminderReceiver::class.java).apply {
                putExtra(EXTRA_STATION_NAME, stationName)
                putExtra(EXTRA_DESTINATION, destination)
                putExtra(EXTRA_TRAIN_ID, trainId)
                putExtra(EXTRA_TIME_WIB, timeWib)
                putExtra(EXTRA_MINUTES_BEFORE, minutesBefore)
            }

            val pi = PendingIntent.getBroadcast(
                context,
                (trainId + timeWib).hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            return true
        }
    }
}
