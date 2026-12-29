package com.ando.krlwidget.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ando.krlwidget.R
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentVersion = runCatching {
            applicationContext.packageManager
                .getPackageInfo(applicationContext.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")

        val info = AppUpdateChecker.checkLatestRelease(currentVersion).getOrNull() ?: return Result.success()
        if (!info.hasUpdate) return Result.success()

        val repo = ScheduleRepository(applicationContext)
        if (repo.getLastNotifiedUpdateTag() == info.latestVersion) {
            return Result.success()
        }

        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return Result.success()
        }

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pembaruan Aplikasi KRL Kita",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifikasi saat versi baru KRL Kita tersedia di GitHub Releases"
        }
        nm.createNotificationChannel(channel)

        val targetUrl = info.apkDownloadUrl.ifBlank { info.releasePageUrl }
        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
        val openPi = PendingIntent.getActivity(
            applicationContext,
            NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("KRL Kita v${info.latestVersion} tersedia")
            .setContentText("Ketuk untuk mengunduh pembaruan terbaru dari GitHub Releases")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            nm.notify(NOTIF_ID, notification)
            repo.setLastNotifiedUpdateTag(info.latestVersion)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "krl_weekly_update_check"
        private const val CHANNEL_ID = "krl_app_updates"
        private const val NOTIF_ID = 9401

        fun scheduleWeeklyCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
