package com.ando.krlwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteMode
import com.ando.krlwidget.data.CommuteRoute
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.UpcomingTrain
import com.ando.krlwidget.data.UrgencyLevel
import com.ando.krlwidget.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class KrlScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
        scheduleNextTick(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId))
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
            ACTION_CYCLE_STATION -> {
                val repo = ScheduleRepository(context)
                if (repo.getActiveMode() == CommuteMode.PULANG) {
                    repo.cycleSelectedPulangRoute()
                } else {
                    repo.toggleModeOverride()
                }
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
        const val ACTION_CYCLE_STATION = "com.ando.krlwidget.ACTION_CYCLE_STATION"
        const val ACTION_REFRESH = "com.ando.krlwidget.ACTION_REFRESH"
        const val ACTION_TOGGLE_MODE = "com.ando.krlwidget.ACTION_TOGGLE_MODE"
        const val ACTION_AUTO_TICK = "com.ando.krlwidget.ACTION_AUTO_TICK"
        const val EXTRA_STATION_CODE = "extra_station_code"

        private const val REQ_OPEN_APP = 100
        private const val REQ_REFRESH = 101
        private const val REQ_TOGGLE_MODE = 102
        private const val REQ_TICK = 103
        private const val REQ_CYCLE_STATION = 104
        private const val REQ_CHIP_KLDB = 201
        private const val REQ_CHIP_THB = 202
        private const val REQ_CHIP_RU = 203
        private const val REQ_CHIP_SUD = 204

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
            val upcoming = repo.getUpcomingTrains(activeRoute, now, limit = 3)
            val sudEnabled = repo.isSudirmanEnabled()

            for (appWidgetId in appWidgetIds) {
                val view2x1 = build2x1View(context, activeMode, activeRoute, upcoming)
                val view2x2 = build2x2View(context, activeMode, activeRoute, upcoming)
                val view4x2 = build4x2View(context, activeMode, activeRoute, isManual, sudEnabled, upcoming)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val sizeMap = mapOf(
                        SizeF(110f, 40f) to view2x1,
                        SizeF(110f, 110f) to view2x2,
                        SizeF(230f, 110f) to view4x2
                    )
                    appWidgetManager.updateAppWidget(appWidgetId, RemoteViews(sizeMap))
                } else {
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                    val chosen = when {
                        minH < 90 -> view2x1
                        minW < 210 -> view2x2
                        else -> view4x2
                    }
                    appWidgetManager.updateAppWidget(appWidgetId, chosen)
                }
            }
        }

        private fun build2x1View(
            context: Context,
            activeMode: CommuteMode,
            route: CommuteRoute,
            upcoming: List<UpcomingTrain>
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_2x1)
            val next = upcoming.firstOrNull()

            val badgeLabel = if (activeMode == CommuteMode.PULANG) {
                "${route.shortCodeLabel} ⇄"
            } else {
                route.shortCodeLabel
            }
            views.setTextViewText(R.id.w21_station_badge, badgeLabel)
            views.setOnClickPendingIntent(
                R.id.w21_station_badge,
                broadcastPendingIntent(context, ACTION_CYCLE_STATION, REQ_CYCLE_STATION)
            )
            views.setOnClickPendingIntent(R.id.widget_2x1_root, openAppPendingIntent(context))

            if (next != null) {
                views.setTextViewText(R.id.w21_time, next.schedule.timeWib)
                views.setTextViewText(R.id.w21_dest, "→ ${next.shortDestinationDisplay()}")
                views.setTextViewText(R.id.w21_countdown, next.countdownDisplay())
                applyUrgencyStyle(context, views, R.id.w21_countdown, next.urgency())
            } else {
                views.setTextViewText(R.id.w21_time, "--:--")
                views.setTextViewText(R.id.w21_dest, "Tidak ada jadwal")
                views.setTextViewText(R.id.w21_countdown, "-")
            }
            return views
        }

        private fun build2x2View(
            context: Context,
            activeMode: CommuteMode,
            route: CommuteRoute,
            upcoming: List<UpcomingTrain>
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_2x2)
            val next = upcoming.firstOrNull()
            val second = upcoming.getOrNull(1)

            val pillText = if (activeMode == CommuteMode.PULANG) {
                "${route.chipLabel} ⇄"
            } else {
                route.chipLabel
            }
            views.setTextViewText(R.id.w22_station_pill, pillText)
            views.setOnClickPendingIntent(
                R.id.w22_station_pill,
                broadcastPendingIntent(context, ACTION_CYCLE_STATION, REQ_CYCLE_STATION)
            )
            views.setOnClickPendingIntent(
                R.id.w22_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )
            views.setOnClickPendingIntent(R.id.w22_hero_body, openAppPendingIntent(context))

            if (next != null) {
                views.setTextViewText(R.id.w22_time, next.schedule.timeWib)
                views.setTextViewText(R.id.w22_dest, "→ ${next.destinationDisplay()}")
                views.setTextViewText(R.id.w22_countdown, next.countdownVerboseDisplay())
                applyUrgencyStyle(context, views, R.id.w22_countdown, next.urgency())
            } else {
                views.setTextViewText(R.id.w22_time, "--:--")
                views.setTextViewText(R.id.w22_dest, "Tidak ada jadwal")
                views.setTextViewText(R.id.w22_countdown, "-")
            }

            val hint = if (second != null) "Lanjut: ${second.schedule.timeWib}" else ""
            views.setTextViewText(R.id.w22_next_hint, hint)
            return views
        }

        private fun build4x2View(
            context: Context,
            activeMode: CommuteMode,
            route: CommuteRoute,
            isManual: Boolean,
            sudEnabled: Boolean,
            upcoming: List<UpcomingTrain>
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_4x2)
            val next = upcoming.firstOrNull()

            if (activeMode == CommuteMode.BERANGKAT) {
                views.setTextViewText(R.id.w42_mode_badge, if (isManual) "BERANGKAT*" else "BERANGKAT")
                views.setInt(R.id.w42_mode_badge, "setBackgroundResource", R.drawable.badge_berangkat_bg)
                views.setTextColor(
                    R.id.w42_mode_badge,
                    ContextCompat.getColor(context, R.color.badge_berangkat_text)
                )
                views.setViewVisibility(R.id.w42_station_tabs, View.GONE)
            } else {
                views.setTextViewText(R.id.w42_mode_badge, if (isManual) "PULANG*" else "PULANG")
                views.setInt(R.id.w42_mode_badge, "setBackgroundResource", R.drawable.badge_pulang_bg)
                views.setTextColor(
                    R.id.w42_mode_badge,
                    ContextCompat.getColor(context, R.color.badge_pulang_text)
                )
                views.setViewVisibility(R.id.w42_station_tabs, View.VISIBLE)
                bind4x2StationChips(context, views, route, sudEnabled)
            }

            views.setTextViewText(R.id.w42_station_name, route.stationName)

            val toggleLabel = when {
                isManual -> "Auto"
                activeMode == CommuteMode.BERANGKAT -> "Pulang"
                else -> "Berangkat"
            }
            views.setTextViewText(R.id.w42_toggle_mode, toggleLabel)
            views.setOnClickPendingIntent(
                R.id.w42_toggle_mode,
                broadcastPendingIntent(context, ACTION_TOGGLE_MODE, REQ_TOGGLE_MODE)
            )
            views.setOnClickPendingIntent(
                R.id.w42_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )
            views.setOnClickPendingIntent(R.id.w42_hero_body, openAppPendingIntent(context))

            if (next != null) {
                views.setTextViewText(R.id.w42_time, next.schedule.timeWib)
                views.setTextViewText(
                    R.id.w42_dest_ka,
                    "→ ${next.destinationDisplay()}  •  KA ${next.schedule.trainId}"
                )
                views.setTextViewText(R.id.w42_countdown, next.countdownVerboseDisplay())
                applyUrgencyStyle(context, views, R.id.w42_countdown, next.urgency())
            } else {
                views.setTextViewText(R.id.w42_time, "--:--")
                views.setTextViewText(R.id.w42_dest_ka, "Tidak ada jadwal")
                views.setTextViewText(R.id.w42_countdown, "-")
            }

            val backupTimes = upcoming.drop(1).map { it.schedule.timeWib }
            val nextHint = if (backupTimes.isNotEmpty()) {
                "Lanjut: ${backupTimes.joinToString(" • ")}"
            } else {
                ""
            }
            views.setTextViewText(R.id.w42_next_hint, nextHint)
            return views
        }

        private fun bind4x2StationChips(
            context: Context,
            views: RemoteViews,
            selected: CommuteRoute,
            sudEnabled: Boolean
        ) {
            val activeText = ContextCompat.getColor(context, R.color.widget_on_accent)
            val inactiveText = ContextCompat.getColor(context, R.color.widget_text_secondary)

            views.setViewVisibility(R.id.w42_chip_sud, if (sudEnabled) View.VISIBLE else View.GONE)

            val chips = listOf(
                Triple(R.id.w42_chip_kldb, CommuteRoute.KLDB_PULANG, REQ_CHIP_KLDB),
                Triple(R.id.w42_chip_thb, CommuteRoute.THB_PULANG, REQ_CHIP_THB),
                Triple(R.id.w42_chip_ru, CommuteRoute.RU_PULANG, REQ_CHIP_RU),
                Triple(R.id.w42_chip_sud, CommuteRoute.SUD_PULANG, REQ_CHIP_SUD)
            )

            for ((viewId, route, reqCode) in chips) {
                val isSelected = selected == route
                views.setInt(
                    viewId,
                    "setBackgroundResource",
                    if (isSelected) R.drawable.widget_chip_active_bg else R.drawable.widget_chip_inactive_bg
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

        private fun applyUrgencyStyle(
            context: Context,
            views: RemoteViews,
            viewId: Int,
            urgency: UrgencyLevel
        ) {
            val (bgRes, textColorRes) = when (urgency) {
                UrgencyLevel.CRITICAL -> R.drawable.urgency_critical_bg to R.color.urgency_critical_text
                UrgencyLevel.HURRY -> R.drawable.urgency_hurry_bg to R.color.urgency_hurry_text
                UrgencyLevel.SAFE -> R.drawable.urgency_safe_bg to R.color.urgency_safe_text
                UrgencyLevel.TOMORROW -> R.drawable.urgency_tomorrow_bg to R.color.urgency_tomorrow_text
            }
            views.setInt(viewId, "setBackgroundResource", bgRes)
            views.setTextColor(viewId, ContextCompat.getColor(context, textColorRes))
        }

        private fun openAppPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
            return PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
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

            val repo = ScheduleRepository(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = CommuteTimeResolver.nowWib()

            // Refresh every 1 minute while awake so the single-train countdown stays sharp
            val oneMinLater = now.plusMinutes(1).withSecond(2).withNano(0)
            val nextBoundary = nextModeBoundary(
                now,
                repo.getBerangkatStartHour(),
                repo.getPulangStartHour()
            )
            val triggerTime = if (nextBoundary.isBefore(oneMinLater)) nextBoundary else oneMinLater

            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQ_TICK)
            // RTC (non-wakeup): does not wake a sleeping phone, zero battery drain
            alarmManager.set(AlarmManager.RTC, triggerTime.toInstant().toEpochMilli(), pi)
        }

        private fun cancelNextTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQ_TICK)
            alarmManager.cancel(pi)
        }

        private fun nextModeBoundary(
            now: ZonedDateTime,
            berangkatStart: Int,
            pulangStart: Int
        ): ZonedDateTime {
            val bToday = now.withHour(berangkatStart).withMinute(0).withSecond(2).withNano(0)
            val pToday = now.withHour(pulangStart).withMinute(0).withSecond(2).withNano(0)
            val candidates = listOf(bToday, pToday, bToday.plusDays(1), pToday.plusDays(1))
                .filter { it.isAfter(now) }
            return candidates.minOrNull() ?: now.plusHours(1)
        }
    }
}
