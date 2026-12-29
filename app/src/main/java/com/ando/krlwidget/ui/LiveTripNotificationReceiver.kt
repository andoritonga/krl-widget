package com.ando.krlwidget.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.widget.KrlScheduleWidgetProvider

class LiveTripNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_STOP_LIVE_TRIP -> {
                val repo = ScheduleRepository(context)
                repo.setActiveTrip(null)
                cancel(context)
                KrlScheduleWidgetProvider.refreshAllWidgets(context)
            }
            ACTION_UPDATE_LIVE_TRIP -> {
                showOrUpdate(context)
                KrlScheduleWidgetProvider.refreshAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_UPDATE_LIVE_TRIP = "com.ando.krlwidget.ACTION_UPDATE_LIVE_TRIP"
        const val ACTION_STOP_LIVE_TRIP = "com.ando.krlwidget.ACTION_STOP_LIVE_TRIP"

        private const val CHANNEL_ID = "krl_live_trip_ongoing"
        private const val NOTIF_ID = 7001
        private const val REQ_TICK = 7010
        private const val REQ_STOP = 7011
        private const val REQ_OPEN = 7012

        fun showOrUpdate(context: Context) {
            val repo = ScheduleRepository(context)
            val trip = repo.getActiveTrip()
            if (trip == null) {
                cancel(context)
                return
            }
            val train = repo.findTrainById(trip.trainId, trip.lineId)
            if (train == null) {
                cancel(context)
                return
            }

            val originIdx = train.stops.indexOfFirst { it.stationCode == trip.originCode }.coerceAtLeast(0)
            val alightIdx = train.stops.indexOfFirst { it.stationCode == trip.alightCode }
                .takeIf { it > originIdx } ?: train.stops.lastIndex

            val now = CommuteTimeResolver.nowWib()
            val nowSec = now.hour * 3600 + now.minute * 60 + now.second
            val startSec = train.stops[originIdx].minuteOfDay * 60
            val endSec = train.stops[alightIdx].minuteOfDay * 60
            val livePos = repo.getLiveTrainPosition(train, now)

            val alightName = repo.getStationName(trip.alightCode)
            val alightTime = train.stops[alightIdx].timeWib

            val (title, body, progressPct, finished) = when {
                nowSec < startSec -> {
                    val mins = ((startSec - nowSec) + 59) / 60
                    Quad(
                        "KA ${train.shortKaNumber()} • Naik di ${repo.getStationName(trip.originCode)} ($mins mnt)",
                        "Turun $alightName • Estimasi tiba $alightTime WIB",
                        2,
                        false
                    )
                }
                nowSec >= endSec -> {
                    Quad(
                        "KA ${train.shortKaNumber()} • Tiba di $alightName!",
                        "Perjalanan selesai • Ketuk Selesai untuk menutup",
                        100,
                        true
                    )
                }
                livePos != null -> {
                    val pctSeg = (livePos.segmentProgress * 100).toInt()
                    val overall = (((nowSec - startSec).toFloat() / (endSec - startSec).coerceAtLeast(1).toFloat()) * 100f)
                        .toInt().coerceIn(0, 100)
                    val remStops = (alightIdx - livePos.currentStopIndex).coerceAtLeast(1)
                    val remMins = ((endSec - nowSec) + 59) / 60
                    Quad(
                        "KA ${train.shortKaNumber()} • Menuju ${livePos.toName} ($pctSeg%)",
                        "Sisa $remStops stasiun ($remMins mnt) • Turun $alightName $alightTime WIB",
                        overall,
                        false
                    )
                }
                else -> {
                    Quad(
                        "KA ${train.shortKaNumber()} • Menuju $alightName",
                        "Estimasi tiba $alightTime WIB",
                        50,
                        false
                    )
                }
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Live Tracker Perjalanan KRL",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan posisi kereta real-time di Lock Screen saat perjalanan"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)

            val openPi = PendingIntent.getActivity(
                context,
                REQ_OPEN,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val stopPi = PendingIntent.getBroadcast(
                context,
                REQ_STOP,
                Intent(context, LiveTripNotificationReceiver::class.java).apply {
                    action = ACTION_STOP_LIVE_TRIP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_train)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(!finished)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setProgress(100, progressPct, false)
                .setContentIntent(openPi)
                .addAction(0, "Selesai", stopPi)
                .build()

            nm.notify(NOTIF_ID, notif)

            if (!finished) {
                scheduleNextUpdate(context)
            } else {
                cancelAlarm(context)
            }
        }

        fun cancel(context: Context) {
            cancelAlarm(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_ID)
        }

        private fun scheduleNextUpdate(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_TICK,
                Intent(context, LiveTripNotificationReceiver::class.java).apply {
                    action = ACTION_UPDATE_LIVE_TRIP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + 60_000L
            am.set(AlarmManager.RTC, triggerAt, pi)
        }

        private fun cancelAlarm(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_TICK,
                Intent(context, LiveTripNotificationReceiver::class.java).apply {
                    action = ACTION_UPDATE_LIVE_TRIP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }

        private data class Quad(val a: String, val b: String, val c: Int, val d: Boolean)
    }
}
