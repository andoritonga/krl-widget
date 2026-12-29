package com.ando.krlwidget

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.ScheduleSyncWorker
import com.ando.krlwidget.data.UpdateCheckWorker

class KrlWidgetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val repo = ScheduleRepository(this)
        AppCompatDelegate.setDefaultNightMode(repo.getThemeMode())
        ScheduleSyncWorker.schedulePeriodicSync(this)
        UpdateCheckWorker.scheduleWeeklyCheck(this)
    }
}
