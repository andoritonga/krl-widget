package com.ando.krlwidget.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ando.krlwidget.data.ScheduleRepository

/**
 * Non-exported receiver for internal widget actions (refresh, auto-tick, cycle pulang).
 * Isolated from the exported AppWidgetProvider so third-party apps cannot forge widget broadcasts.
 */
class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            KrlScheduleWidgetProvider.ACTION_CYCLE_PULANG -> {
                val repo = ScheduleRepository(context)
                if (repo.isPulangTime()) {
                    repo.cyclePulangOrigin()
                }
                KrlScheduleWidgetProvider.refreshAllWidgets(context)
            }
            KrlScheduleWidgetProvider.ACTION_REFRESH,
            KrlScheduleWidgetProvider.ACTION_AUTO_TICK -> {
                KrlScheduleWidgetProvider.refreshAllWidgets(context)
                KrlScheduleWidgetProvider.scheduleNextTick(context)
            }
        }
    }
}
