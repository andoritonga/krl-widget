package com.ando.krlwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteMode
import com.ando.krlwidget.data.CommuteRoute
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class KrlScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
        scheduleNextTick(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SELECT_STATION -> {
                val code = intent.getStringExtra(EXTRA_STATION_CODE) ?: return
                val repo = ScheduleRepository(context)
                repo.setSelectedPulangRoute(CommuteRoute.fromStationCode(code))
                refreshAllWidgets(context)
            }
            ACTION_TOGGLE_MODE -> {
                val repo = ScheduleRepository(context)
                repo.toggleModeOverride()
                refreshAllWidgets(context)
            }
            ACTION_AUTO_TICK -> {
                refreshAllWidgets(context)
                scheduleNextTick(context)
            }
            ACTION_REFRESH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = ScheduleRepository(context)
                        repo.syncAllFromApi()
                        refreshAllWidgets(context)
                        scheduleNextTick(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_SELECT_STATION = "com.ando.krlwidget.ACTION_SELECT_STATION"
        const val ACTION_REFRESH = "com.ando.krlwidget.ACTION_REFRESH"
        const val ACTION_TOGGLE_MODE = "com.ando.krlwidget.ACTION_TOGGLE_MODE"
        const val ACTION_AUTO_TICK = "com.ando.krlwidget.ACTION_AUTO_TICK"
        const val EXTRA_STATION_CODE = "extra_station_code"

        private const val REQUEST_CODE_OPEN_APP = 100
        private const val REQUEST_CODE_REFRESH = 101
        private const val REQUEST_CODE_TOGGLE_MODE = 102
        private const val REQUEST_CODE_TICK = 103
        private const val REQUEST_CODE_CHIP_KLDB = 201
        private const val REQUEST_CODE_CHIP_THB = 202
        private const val REQUEST_CODE_CHIP_RU = 203

        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

        private data class RowIds(
            val container: Int,
            val time: Int,
            val dest: Int,
            val ka: Int,
            val countdown: Int
        )

        private val ROW_IDS = listOf(
            RowIds(R.id.row_0, R.id.row_0_time, R.id.row_0_dest, R.id.row_0_ka, R.id.row_0_countdown),
            RowIds(R.id.row_1, R.id.row_1_time, R.id.row_1_dest, R.id.row_1_ka, R.id.row_1_countdown),
            RowIds(R.id.row_2, R.id.row_2_time, R.id.row_2_dest, R.id.row_2_ka, R.id.row_2_countdown),
            RowIds(R.id.row_3, R.id.row_3_time, R.id.row_3_dest, R.id.row_3_ka, R.id.row_3_countdown),
            RowIds(R.id.row_4, R.id.row_4_time, R.id.row_4_dest, R.id.row_4_ka, R.id.row_4_countdown)
        )

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, KrlScheduleWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val repo = ScheduleRepository(context)
            val now = CommuteTimeResolver.nowWib()
            val activeMode = repo.getActiveMode(now)
            val activeRoute = repo.getActiveRoute(now)
            val isManual = repo.isManualModeOverride(now)
            val upcoming = repo.getUpcomingTrains(activeRoute, now, ROW_IDS.size)

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_krl_schedule)

                // Header badge & station title
                if (activeMode == CommuteMode.BERANGKAT) {
                    views.setTextViewText(R.id.tv_mode_badge, if (isManual) "BERANGKAT*" else "BERANGKAT")
                    views.setInt(R.id.tv_mode_badge, "setBackgroundResource", R.drawable.badge_berangkat_bg)
                    views.setTextColor(
                        R.id.tv_mode_badge,
                        ContextCompat.getColor(context, R.color.badge_berangkat_text)
                    )
                    views.setViewVisibility(R.id.station_tabs_container, View.GONE)
                } else {
                    views.setTextViewText(R.id.tv_mode_badge, if (isManual) "PULANG*" else "PULANG")
                    views.setInt(R.id.tv_mode_badge, "setBackgroundResource", R.drawable.badge_pulang_bg)
                    views.setTextColor(
                        R.id.tv_mode_badge,
                        ContextCompat.getColor(context, R.color.badge_pulang_text)
                    )
                    views.setViewVisibility(R.id.station_tabs_container, View.VISIBLE)
                    bindStationChips(context, views, activeRoute)
                }

                views.setTextViewText(R.id.tv_station_title, activeRoute.stationName)
                views.setTextViewText(R.id.tv_route_subtitle, "→ ${activeRoute.destinationLabel}")

                // Header click opens companion app
                val openAppIntent = Intent(context, MainActivity::class.java)
                val openAppPi = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_OPEN_APP,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_header, openAppPi)

                // Refresh button
                views.setOnClickPendingIntent(
                    R.id.btn_refresh,
                    broadcastPendingIntent(context, ACTION_REFRESH, REQUEST_CODE_REFRESH)
                )

                // Train rows
                val soonTextColor = ContextCompat.getColor(context, R.color.countdown_soon_text)
                val normalTextColor = ContextCompat.getColor(context, R.color.countdown_normal_text)

                ROW_IDS.forEachIndexed { index, ids ->
                    val train = upcoming.getOrNull(index)
                    if (train == null) {
                        views.setViewVisibility(ids.container, View.GONE)
                    } else {
                        views.setViewVisibility(ids.container, View.VISIBLE)
                        views.setTextViewText(ids.time, train.schedule.timeWib)
                        views.setTextViewText(ids.dest, train.destinationDisplay())
                        views.setTextViewText(ids.ka, "KA ${train.schedule.trainId}")
                        views.setTextViewText(ids.countdown, train.countdownDisplay())

                        val isSoon = !train.isTomorrow && train.minutesUntil <= 10
                        views.setInt(
                            ids.countdown,
                            "setBackgroundResource",
                            if (isSoon) R.drawable.countdown_soon_bg else R.drawable.countdown_normal_bg
                        )
                        views.setTextColor(
                            ids.countdown,
                            if (isSoon) soonTextColor else normalTextColor
                        )
                    }
                }

                // Footer status & quick mode toggle
                views.setTextViewText(
                    R.id.tv_footer_status,
                    "${repo.getLastSyncSummary()} • ${now.format(TIME_FMT)} WIB"
                )
                val toggleLabel = when {
                    isManual -> "Auto Jam"
                    activeMode == CommuteMode.BERANGKAT -> "Lihat Pulang"
                    else -> "Lihat Berangkat"
                }
                views.setTextViewText(R.id.btn_toggle_mode, toggleLabel)
                views.setOnClickPendingIntent(
                    R.id.btn_toggle_mode,
                    broadcastPendingIntent(context, ACTION_TOGGLE_MODE, REQUEST_CODE_TOGGLE_MODE)
                )

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun bindStationChips(
            context: Context,
            views: RemoteViews,
            selected: CommuteRoute
        ) {
            val activeText = ContextCompat.getColor(context, R.color.brand_on_primary)
            val inactiveText = ContextCompat.getColor(context, R.color.chip_inactive_text)

            val chips = listOf(
                Triple(R.id.chip_kldb, CommuteRoute.KLDB_PULANG, REQUEST_CODE_CHIP_KLDB),
                Triple(R.id.chip_thb, CommuteRoute.THB_PULANG, REQUEST_CODE_CHIP_THB),
                Triple(R.id.chip_ru, CommuteRoute.RU_PULANG, REQUEST_CODE_CHIP_RU)
            )

            for ((viewId, route, reqCode) in chips) {
                val isSelected = selected == route
                views.setInt(
                    viewId,
                    "setBackgroundResource",
                    if (isSelected) R.drawable.chip_active_bg else R.drawable.chip_inactive_bg
                )
                views.setTextColor(viewId, if (isSelected) activeText else inactiveText)

                val intent = Intent(context, KrlScheduleWidgetProvider::class.java).apply {
                    action = ACTION_SELECT_STATION
                    putExtra(EXTRA_STATION_CODE, route.stationCode)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(viewId, pi)
            }
        }

        private fun broadcastPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, KrlScheduleWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun scheduleNextTick(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, KrlScheduleWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = CommuteTimeResolver.nowWib()

            // Refresh every 2 minutes while awake, or right at 01:00 / 12:00 WIB boundary
            val twoMinLater = now.plusMinutes(2).withSecond(5).withNano(0)
            val nextBoundary = nextModeBoundary(now)
            val triggerTime = if (nextBoundary.isBefore(twoMinLater)) nextBoundary else twoMinLater

            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQUEST_CODE_TICK)
            // RTC (non-wakeup) keeps battery usage near 0% while screen is off
            alarmManager.set(AlarmManager.RTC, triggerTime.toInstant().toEpochMilli(), pi)
        }

        private fun cancelNextTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQUEST_CODE_TICK)
            alarmManager.cancel(pi)
        }

        private fun nextModeBoundary(now: ZonedDateTime): ZonedDateTime {
            val today01 = now.withHour(1).withMinute(0).withSecond(5).withNano(0)
            val today12 = now.withHour(12).withMinute(0).withSecond(5).withNano(0)
            return when {
                now.isBefore(today01) -> today01
                now.isBefore(today12) -> today12
                else -> today01.plusDays(1)
            }
        }
    }
}
