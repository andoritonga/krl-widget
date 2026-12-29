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
import com.ando.krlwidget.data.KrlLine
import com.ando.krlwidget.data.ScheduleRepository

class TrainReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(nm)

        if (intent.action == ACTION_SNOOZE_NEXT_TRAIN) {
            handleSnoozeNextTrain(context, intent, nm)
            return
        }
        if (intent.action == ACTION_WAKE_ALIGHT_ALARM) {
            handleWakeAlightAlarm(context, intent, nm)
            return
        }

        val stationName = intent.getStringExtra(EXTRA_STATION_NAME) ?: "KRL"
        val destination = intent.getStringExtra(EXTRA_DESTINATION) ?: ""
        val trainId = intent.getStringExtra(EXTRA_TRAIN_ID) ?: ""
        val timeWib = intent.getStringExtra(EXTRA_TIME_WIB) ?: ""
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)
        val originCode = intent.getStringExtra(EXTRA_ORIGIN_CODE) ?: ""
        val destCode = intent.getStringExtra(EXTRA_DEST_CODE) ?: ScheduleRepository.ANY_DEST
        val depMinute = intent.getIntExtra(EXTRA_DEP_MINUTE, -1)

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

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("KA $trainId berangkat $minutesBefore mnt lagi ($timeWib WIB)")
            .setContentText("$stationName → $destination")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)

        // Add "KA Berikutnya" action button when origin station is known
        if (originCode.isNotBlank() && depMinute >= 0) {
            val nextIntent = Intent(context, TrainReminderReceiver::class.java).apply {
                action = ACTION_SNOOZE_NEXT_TRAIN
                putExtra(EXTRA_ORIGIN_CODE, originCode)
                putExtra(EXTRA_DEST_CODE, destCode)
                putExtra(EXTRA_DEP_MINUTE, depMinute)
                putExtra(EXTRA_MINUTES_BEFORE, minutesBefore)
                putExtra(EXTRA_NOTIF_ID, notifId)
            }
            val nextPi = PendingIntent.getBroadcast(
                context,
                notifId + 77,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "KA Berikutnya", nextPi)
        }

        runCatching {
            nm.notify(notifId, builder.build())
        }
    }

    private fun handleSnoozeNextTrain(context: Context, intent: Intent, nm: NotificationManager) {
        val oldNotifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        if (oldNotifId != 0) nm.cancel(oldNotifId)

        val originCode = intent.getStringExtra(EXTRA_ORIGIN_CODE) ?: return
        val destCode = intent.getStringExtra(EXTRA_DEST_CODE) ?: ScheduleRepository.ANY_DEST
        val prevDepMinute = intent.getIntExtra(EXTRA_DEP_MINUTE, 0)
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)

        val repo = ScheduleRepository(context)
        val now = CommuteTimeResolver.nowWib()
        val next = repo.getDepartures(
            originCode = originCode,
            destCode = destCode,
            lineFilter = KrlLine.ALL,
            fromMinuteOfDay = (prevDepMinute + 1).coerceAtMost(1439),
            now = now,
            limit = 5
        ).firstOrNull { !it.isTomorrow && it.minutesUntil > minutesBefore }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val confirmTitle: String
        val confirmBody: String
        if (next != null) {
            scheduleReminder(
                context = context,
                stationName = next.originName,
                destination = next.destName,
                trainId = next.train.shortKaNumber(),
                timeWib = next.departureTimeWib,
                minutesUntilDeparture = next.minutesUntil,
                minutesBefore = minutesBefore,
                originCode = next.originCode,
                destCode = destCode,
                departureMinuteOfDay = next.departureMinuteOfDay
            )
            confirmTitle = "Dipindahkan ke KA ${next.train.shortKaNumber()} (${next.departureTimeWib} WIB)"
            confirmBody = "Pengingat $minutesBefore mnt sebelum berangkat • ${next.originName} → ${next.destName}"
        } else {
            confirmTitle = "Tidak ada KA berikutnya hari ini"
            confirmBody = "Jadwal ${repo.getStationName(originCode)} hari ini sudah habis."
        }

        val openPi = PendingIntent.getActivity(
            context,
            9011,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(confirmTitle)
            .setContentText(confirmBody)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        runCatching { nm.notify(9011, notif) }
    }

    private fun handleWakeAlightAlarm(context: Context, intent: Intent, nm: NotificationManager) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val wakeChannel = NotificationChannel(
            WAKE_CHANNEL_ID,
            "Alarm Bangun Turun KRL",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Peringatan getar kuat 1 stasiun sebelum stasiun turun agar tidak terlewat"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 450L, 180L, 450L, 180L, 650L)
        }
        nm.createNotificationChannel(wakeChannel)

        val alightName = intent.getStringExtra(EXTRA_STATION_NAME) ?: "Stasiun Tujuan"
        val subtitle = intent.getStringExtra(EXTRA_DESTINATION) ?: "Bersiap turun dari kereta!"
        val trainId = intent.getStringExtra(EXTRA_TRAIN_ID) ?: ""
        val notifId = ("wake_$trainId$alightName").hashCode()

        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, WAKE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🔔 Bersiap Turun di $alightName!")
            .setContentText("KA $trainId • $subtitle")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(0L, 450L, 180L, 450L, 180L, 650L))
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching { nm.notify(notifId, notification) }
    }

    private fun ensureChannel(nm: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat Kereta KRL",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi sebelum kereta KRL berangkat"
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "krl_train_reminders"
        private const val WAKE_CHANNEL_ID = "krl_wake_alight_alarm"
        private const val ACTION_SNOOZE_NEXT_TRAIN = "com.ando.krlwidget.ACTION_SNOOZE_NEXT_TRAIN"
        private const val ACTION_WAKE_ALIGHT_ALARM = "com.ando.krlwidget.ACTION_WAKE_ALIGHT_ALARM"
        private const val EXTRA_STATION_NAME = "extra_station_name"
        private const val EXTRA_DESTINATION = "extra_destination"
        private const val EXTRA_TRAIN_ID = "extra_train_id"
        private const val EXTRA_TIME_WIB = "extra_time_wib"
        private const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
        private const val EXTRA_ORIGIN_CODE = "extra_origin_code"
        private const val EXTRA_DEST_CODE = "extra_dest_code"
        private const val EXTRA_DEP_MINUTE = "extra_dep_minute"
        private const val EXTRA_NOTIF_ID = "extra_notif_id"

        fun scheduleReminder(
            context: Context,
            stationName: String,
            destination: String,
            trainId: String,
            timeWib: String,
            minutesUntilDeparture: Int,
            minutesBefore: Int,
            originCode: String = "",
            destCode: String = ScheduleRepository.ANY_DEST,
            departureMinuteOfDay: Int = -1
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
                putExtra(EXTRA_ORIGIN_CODE, originCode)
                putExtra(EXTRA_DEST_CODE, destCode)
                putExtra(EXTRA_DEP_MINUTE, departureMinuteOfDay)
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

        fun scheduleWakeAlightAlarm(
            context: Context,
            alightStationName: String,
            subtitle: String,
            trainId: String,
            triggerInMinutes: Int
        ): Boolean {
            if (triggerInMinutes <= 0) return false
            val triggerAtMillis = CommuteTimeResolver.nowWib()
                .plusMinutes(triggerInMinutes.toLong())
                .withSecond(0)
                .toInstant()
                .toEpochMilli()

            val intent = Intent(context, TrainReminderReceiver::class.java).apply {
                action = ACTION_WAKE_ALIGHT_ALARM
                putExtra(EXTRA_STATION_NAME, alightStationName)
                putExtra(EXTRA_DESTINATION, subtitle)
                putExtra(EXTRA_TRAIN_ID, trainId)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                ("wake_$trainId$alightStationName").hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            return true
        }
    }
}
