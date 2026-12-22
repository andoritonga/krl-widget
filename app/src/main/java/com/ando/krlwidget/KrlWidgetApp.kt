package com.ando.krlwidget

import android.app.Application
import com.ando.krlwidget.data.ScheduleSyncWorker

class KrlWidgetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ScheduleSyncWorker.schedulePeriodicSync(this)
    }
}
