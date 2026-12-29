package com.ando.krlwidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.AppPalette
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.CrowdLevel
import com.ando.krlwidget.data.DepartureItem
import com.ando.krlwidget.data.KrlLine
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.UrgencyLevel
import com.ando.krlwidget.ui.MainActivity

open class KrlScheduleWidgetProvider : AppWidgetProvider() {

    protected open val defaultSize: WidgetSize = WidgetSize.MEDIUM_4X2

    enum class WidgetSize { SMALL_2X2, MEDIUM_4X2, LARGE_4X4, SLIM_4X1 }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsForClass(context, appWidgetManager, appWidgetIds, defaultSize)
        scheduleNextTick(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgetsForClass(context, appWidgetManager, intArrayOf(appWidgetId), defaultSize)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextTick(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!hasAnyActiveWidgets(context)) {
            cancelNextTick(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.ando.krlwidget.ACTION_REFRESH"
        const val ACTION_AUTO_TICK = "com.ando.krlwidget.ACTION_AUTO_TICK"
        const val ACTION_CYCLE_PULANG = "com.ando.krlwidget.ACTION_CYCLE_PULANG"

        private const val REQ_OPEN_APP = 100
        private const val REQ_REFRESH = 101
        private const val REQ_TICK = 103
        private const val REQ_CYCLE_PULANG = 104

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val providers = listOf(
                KrlScheduleWidgetProvider::class.java to WidgetSize.MEDIUM_4X2,
                KrlWidgetSmallProvider::class.java to WidgetSize.SMALL_2X2,
                KrlWidgetLargeProvider::class.java to WidgetSize.LARGE_4X4,
                KrlWidgetSlimProvider::class.java to WidgetSize.SLIM_4X1
            )
            for ((cls, defaultSize) in providers) {
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                if (ids.isNotEmpty()) {
                    updateWidgetsForClass(context, manager, ids, defaultSize)
                }
            }
        }

        private fun hasAnyActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            val classes = listOf(
                KrlScheduleWidgetProvider::class.java,
                KrlWidgetSmallProvider::class.java,
                KrlWidgetLargeProvider::class.java,
                KrlWidgetSlimProvider::class.java
            )
            return classes.any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
        }

        private fun updateWidgetsForClass(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            widgetSize: WidgetSize
        ) {
            val repo = ScheduleRepository(context)
            val now = CommuteTimeResolver.nowWib()

            // Each widget size deterministically renders its own dedicated layout:
            // - 2x2: Time-based Auto Route (01:00-12:59 Pergi -> THB, 13:00-00:59 Pulang -> CKR)
            // - 4x2: Strictly Top 2 Favorite Routes (never overflows or morphs into 4x4)
            // - 4x4: Full 4-row station departures & crowd overview
            val palette = repo.getPalette()
            val views = when (widgetSize) {
                WidgetSize.SMALL_2X2 -> {
                    val state = repo.getWidget2x2State(now)
                    build2x2View(context, state, palette)
                }
                WidgetSize.MEDIUM_4X2 -> {
                    val top2 = repo.getFavoriteRouteDepartures(limit = 2, now = now)
                    build4x2View(context, top2, palette)
                }
                WidgetSize.LARGE_4X4 -> {
                    val stationCode = repo.getWidgetStation()
                    val stationName = repo.getStationName(stationCode)
                    val departures = repo.getWidgetDepartures(stationCode, now, limit = 4)
                    build4x4View(context, stationName, departures, palette)
                }
                WidgetSize.SLIM_4X1 -> {
                    build4x1View(context, repo, now, palette)
                }
            }

            for (appWidgetId in appWidgetIds) {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun build2x2View(
            context: Context,
            state: ScheduleRepository.Widget2x2State,
            palette: AppPalette
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_2x2)
            views.setInt(R.id.widget_2x2_root, "setBackgroundResource", palette.widgetCardDrawable)
            views.setOnClickPendingIntent(R.id.widget_2x2_root, openAppPendingIntent(context))
            views.setOnClickPendingIntent(
                R.id.w22_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )

            // POROS Cobalt PERGI vs Magenta PULANG badge
            if (state.isPulang) {
                views.setTextViewText(R.id.w22_mode_badge, "PULANG")
                views.setInt(R.id.w22_mode_badge, "setBackgroundResource", R.drawable.mode_pill_pulang)
                views.setTextViewText(R.id.w22_origin, "${state.originName} ⇄")
                views.setOnClickPendingIntent(
                    R.id.w22_origin,
                    broadcastPendingIntent(context, ACTION_CYCLE_PULANG, REQ_CYCLE_PULANG)
                )
            } else {
                views.setTextViewText(R.id.w22_mode_badge, "PERGI")
                views.setInt(R.id.w22_mode_badge, "setBackgroundResource", R.drawable.mode_pill_pergi)
                views.setTextViewText(R.id.w22_origin, "Dari ${state.originName}")
                views.setOnClickPendingIntent(R.id.w22_origin, openAppPendingIntent(context))
            }

            views.setTextViewText(R.id.w22_dest, state.targetDestName)

            val item = state.departure
            if (item != null) {
                views.setTextViewText(R.id.w22_ka_pill, "KA ${item.train.shortKaNumber()}")
                views.setInt(R.id.w22_ka_pill, "setBackgroundResource", pillDrawableFor(item.train.line))
                views.setTextViewText(R.id.w22_cd_num, item.countdownNumber())
                views.setTextColor(R.id.w22_cd_num, urgencyColorFor(context, item))
                views.setTextViewText(R.id.w22_cd_unit, item.countdownUnit())
                views.setTextViewText(R.id.w22_time, item.departureTimeWib)

                val backupLine = when {
                    item.isLastTrainToday -> "⚠ KA Terakhir hari ini!"
                    state.backupTimes.isNotEmpty() -> "Next: ${state.backupTimes.joinToString(" • ")}"
                    else -> ""
                }
                views.setTextViewText(R.id.w22_next_backups, backupLine)
                views.setTextColor(
                    R.id.w22_next_backups,
                    if (item.isLastTrainToday) {
                        ContextCompat.getColor(context, R.color.poros_danger)
                    } else {
                        ContextCompat.getColor(context, R.color.widget_text_muted)
                    }
                )
            } else {
                views.setTextViewText(R.id.w22_ka_pill, "KRL")
                views.setTextViewText(R.id.w22_cd_num, "--")
                views.setTextViewText(R.id.w22_cd_unit, "")
                views.setTextViewText(R.id.w22_time, "--:--")
                views.setTextViewText(R.id.w22_next_backups, "")
            }
            return views
        }

        private fun build4x1View(
            context: Context,
            repo: ScheduleRepository,
            now: java.time.ZonedDateTime,
            palette: AppPalette
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_4x1)
            views.setInt(R.id.widget_4x1_root, "setBackgroundResource", palette.widgetCardDrawable)
            views.setOnClickPendingIntent(R.id.widget_4x1_root, openAppPendingIntent(context))
            views.setOnClickPendingIntent(
                R.id.w41_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )
            val accentColor = palette.spec(AppPalette.isNightMode(context)).accentInk

            val activeTrip = repo.getActiveTrip()
            val activeTrain = activeTrip?.let { repo.findTrainById(it.trainId, it.lineId) }
            if (activeTrip != null && activeTrain != null) {
                val livePos = repo.getLiveTrainPosition(activeTrain, now)
                val originIdx = activeTrain.stops.indexOfFirst { it.stationCode == activeTrip.originCode }.coerceAtLeast(0)
                val alightIdx = activeTrain.stops.indexOfFirst { it.stationCode == activeTrip.alightCode }
                    .takeIf { it > originIdx } ?: activeTrain.stops.lastIndex
                val alightStop = activeTrain.stops[alightIdx]
                val nowSec = now.hour * 3600 + now.minute * 60 + now.second
                val startSec = activeTrain.stops[originIdx].minuteOfDay * 60
                val endSec = alightStop.minuteOfDay * 60

                views.setTextViewText(R.id.w41_ka_pill, "KA ${activeTrain.shortKaNumber()}")
                views.setInt(R.id.w41_ka_pill, "setBackgroundResource", pillDrawableFor(activeTrain.line))
                views.setTextViewText(
                    R.id.w41_route,
                    when {
                        nowSec < startSec -> "Naik di ${repo.getStationName(activeTrip.originCode)}"
                        nowSec >= endSec -> "Tiba di ${alightStop.stationName}!"
                        livePos != null -> "Berikutnya: ${livePos.toName}"
                        else -> "Menuju ${alightStop.stationName}"
                    }
                )
                views.setTextViewText(
                    R.id.w41_meta,
                    "Turun ${alightStop.stationName} • Tiba ${alightStop.timeWib} WIB"
                )
                val remStops = if (livePos != null) (alightIdx - livePos.currentStopIndex).coerceAtLeast(1) else 0
                views.setTextViewText(
                    R.id.w41_cd,
                    when {
                        nowSec >= endSec -> "TIBA"
                        remStops > 0 -> "${remStops} st"
                        else -> "LIVE"
                    }
                )
                views.setTextColor(R.id.w41_cd, accentColor)

                // Render crisp CRRC-style Mini PIDS Bitmap into 4x1 widget strip
                val segProg = when {
                    nowSec < startSec -> 0f
                    nowSec >= endSec -> 1f
                    livePos != null -> livePos.segmentProgress
                    else -> 0.5f
                }
                val fromLabel = livePos?.fromName ?: repo.getStationName(activeTrip.originCode)
                val nextLabel = livePos?.toName ?: alightStop.stationName
                val effectiveDark = when (repo.getThemeMode()) {
                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES -> true
                    androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO -> false
                    else -> AppPalette.isNightMode(context)
                }
                val pidsBmp = renderMiniPidsBitmap(
                    fromLabel = fromLabel,
                    nextLabel = nextLabel,
                    alightLabel = alightStop.stationName,
                    progress = segProg,
                    lineColor = activeTrain.line.colorInt(),
                    accentColor = palette.spec(effectiveDark).accentInk,
                    isDark = effectiveDark
                )
                views.setViewVisibility(R.id.w41_pids_strip, View.VISIBLE)
                views.setImageViewBitmap(R.id.w41_pids_strip, pidsBmp)
                return views
            }

            views.setViewVisibility(R.id.w41_pids_strip, View.GONE)

            val state = repo.getWidget2x2State(now)
            val item = state.departure
            val modeLabel = if (state.isPulang) "PULANG" else "PERGI"
            views.setTextViewText(R.id.w41_route, "${state.originName} → ${state.targetDestName}")
            if (item != null) {
                views.setTextViewText(R.id.w41_ka_pill, "KA ${item.train.shortKaNumber()}")
                views.setInt(R.id.w41_ka_pill, "setBackgroundResource", pillDrawableFor(item.train.line))
                views.setTextViewText(
                    R.id.w41_meta,
                    "$modeLabel • ${item.departureTimeWib} WIB • Peron ${item.platform}"
                )
                views.setTextViewText(R.id.w41_cd, item.countdownCompact())
                views.setTextColor(R.id.w41_cd, urgencyColorFor(context, item))
            } else {
                views.setTextViewText(R.id.w41_ka_pill, "KRL")
                views.setTextViewText(R.id.w41_meta, "$modeLabel • Jadwal hari ini selesai")
                views.setTextViewText(R.id.w41_cd, "--")
                views.setTextColor(R.id.w41_cd, accentColor)
            }
            return views
        }

        private fun urgencyColorFor(context: Context, item: DepartureItem): Int = when (item.urgency()) {
            UrgencyLevel.CRITICAL -> ContextCompat.getColor(context, R.color.poros_danger)
            UrgencyLevel.HURRY -> ContextCompat.getColor(context, R.color.poros_warning)
            else -> item.train.line.colorInt()
        }

        private fun renderMiniPidsBitmap(
            fromLabel: String,
            nextLabel: String,
            alightLabel: String,
            progress: Float,
            lineColor: Int,
            accentColor: Int,
            isDark: Boolean
        ): android.graphics.Bitmap {
            // Aspect ratio (~8.5 : 1) matches 4x1 widget strip (~310dp x 36dp) so train is never squashed
            val w = 760
            val h = 92
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

            // Crisp translucent PIDS strip backdrop
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = if (isDark) android.graphics.Color.parseColor("#52000000") else android.graphics.Color.parseColor("#18000000")
            canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 16f, 16f, paint)

            val padX = 44f
            val railY = 54f
            val hasSeparateAlight = !nextLabel.equals(alightLabel, ignoreCase = true)
            val xFrom = padX
            val xNext = if (hasSeparateAlight) w * 0.64f else w - padX
            val xAlight = w - padX

            // Base rail
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeCap = android.graphics.Paint.Cap.ROUND
            paint.strokeWidth = 5.5f
            paint.color = if (isDark) android.graphics.Color.parseColor("#66FFFFFF") else android.graphics.Color.parseColor("#44181D19")
            canvas.drawLine(xFrom, railY, xAlight, railY, paint)

            // Active rail progress
            val trainX = xFrom + (xNext - xFrom) * progress.coerceIn(0.08f, 0.92f)
            paint.color = lineColor
            paint.strokeWidth = 7f
            canvas.drawLine(xFrom, railY, trainX, railY, paint)

            // Station nodes
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = if (isDark) android.graphics.Color.parseColor("#BBFFFFFF") else android.graphics.Color.parseColor("#99181D19")
            canvas.drawCircle(xFrom, railY, 8f, paint)

            // Next station pulsing node
            paint.color = accentColor
            paint.alpha = 85
            canvas.drawCircle(xNext, railY, 17f, paint)
            paint.alpha = 255
            canvas.drawCircle(xNext, railY, 9.5f, paint)
            paint.color = android.graphics.Color.WHITE
            canvas.drawCircle(xNext, railY, 4.2f, paint)

            if (hasSeparateAlight) {
                paint.color = android.graphics.Color.parseColor("#FACC15")
                canvas.drawCircle(xAlight, railY, 9f, paint)
            }

            // Sleek CRRC-style KRL train silhouette (always bright white/silver body with crisp dark outline so it pops in BOTH Dark & Light Mode!)
            val tw = 96f
            val th = 32f
            val left = (trainX - tw * 0.5f).coerceIn(18f, w - tw - 18f)
            val top = railY - th - 7f
            val right = left + tw
            val bottom = top + th

            // Headlight soft glow ahead of nose
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = android.graphics.Color.parseColor("#88FEF08A")
            canvas.drawCircle(right + 5f, bottom - 10f, 10f, paint)

            // Aerodynamic slanted-nose KRL coach path
            val path = android.graphics.Path().apply {
                moveTo(left + 7f, top)
                lineTo(right - 16f, top)
                quadTo(right - 3f, top, right, bottom - 8f)
                lineTo(right, bottom - 4f)
                quadTo(right, bottom, right - 5f, bottom)
                lineTo(left + 5f, bottom)
                quadTo(left, bottom, left, bottom - 5f)
                lineTo(left, top + 7f)
                quadTo(left, top, left + 7f, top)
                close()
            }
            paint.color = android.graphics.Color.parseColor("#F8FAFC")
            canvas.drawPath(path, paint)

            // Subtle dark outline so white coach also stands out cleanly in Light Mode
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = android.graphics.Color.parseColor("#4418181B")
            canvas.drawPath(path, paint)

            // Vibrant corridor livery stripe
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = lineColor
            canvas.drawRoundRect(left + 3f, bottom - 9f, right - 3f, bottom - 3.5f, 3f, 3f, paint)

            // Dark cabin windows + front cab windshield
            paint.color = android.graphics.Color.parseColor("#18181B")
            canvas.drawRoundRect(left + 8f, top + 6f, left + 25f, top + 17f, 3f, 3f, paint)
            canvas.drawRoundRect(left + 30f, top + 6f, left + 47f, top + 17f, 3f, 3f, paint)
            canvas.drawRoundRect(left + 52f, top + 6f, left + 69f, top + 17f, 3f, 3f, paint)
            canvas.drawRoundRect(right - 20f, top + 6f, right - 6f, top + 17f, 3f, 3f, paint)

            // Bright headlight dot
            paint.color = android.graphics.Color.parseColor("#FDE047")
            canvas.drawCircle(right - 5.5f, bottom - 11f, 3.2f, paint)

            // Crisp readable station labels underneath rail
            paint.textSize = 19f
            paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            paint.color = if (isDark) android.graphics.Color.parseColor("#D4D4D8") else android.graphics.Color.parseColor("#3A453D")
            paint.textAlign = android.graphics.Paint.Align.LEFT
            canvas.drawText(fromLabel.take(13), xFrom - 8f, h - 10f, paint)
            paint.color = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#181D19")
            paint.textAlign = if (hasSeparateAlight) android.graphics.Paint.Align.CENTER else android.graphics.Paint.Align.RIGHT
            canvas.drawText(nextLabel.take(14), if (hasSeparateAlight) xNext else xAlight + 8f, h - 10f, paint)
            if (hasSeparateAlight) {
                paint.color = if (isDark) android.graphics.Color.parseColor("#FDE047") else android.graphics.Color.parseColor("#A16207")
                paint.textAlign = android.graphics.Paint.Align.RIGHT
                canvas.drawText(alightLabel.take(11), xAlight + 8f, h - 10f, paint)
            }
            return bmp
        }

        private fun build4x2View(
            context: Context,
            top2: List<DepartureItem>,
            palette: AppPalette
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_4x2)
            views.setInt(R.id.widget_4x2_root, "setBackgroundResource", palette.widgetCardDrawable)
            val first = top2.getOrNull(0)
            val second = top2.getOrNull(1)

            val sameOrigin = first != null && (second == null || first.originCode == second.originCode)
            val headerTitle = when {
                first == null -> "Rute Favorit KRL"
                sameOrigin -> "KRL dari ${first.originName}"
                else -> "2 Rute Favorit"
            }
            views.setTextViewText(R.id.w42_header_title, headerTitle)
            views.setOnClickPendingIntent(R.id.widget_4x2_root, openAppPendingIntent(context))
            views.setOnClickPendingIntent(
                R.id.w42_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )

            bind4x2Slot(
                views = views,
                item = first,
                showOriginInCard = !sameOrigin,
                kaId = R.id.w42_r1_ka,
                platformId = R.id.w42_r1_platform,
                destId = R.id.w42_r1_dest,
                cdNumId = R.id.w42_r1_cd_num,
                cdUnitId = R.id.w42_r1_cd_unit,
                timeId = R.id.w42_r1_time
            )
            bind4x2Slot(
                views = views,
                item = second,
                showOriginInCard = !sameOrigin,
                kaId = R.id.w42_r2_ka,
                platformId = R.id.w42_r2_platform,
                destId = R.id.w42_r2_dest,
                cdNumId = R.id.w42_r2_cd_num,
                cdUnitId = R.id.w42_r2_cd_unit,
                timeId = R.id.w42_r2_time
            )
            return views
        }

        private fun bind4x2Slot(
            views: RemoteViews,
            item: DepartureItem?,
            showOriginInCard: Boolean,
            kaId: Int,
            platformId: Int,
            destId: Int,
            cdNumId: Int,
            cdUnitId: Int,
            timeId: Int
        ) {
            if (item == null) {
                views.setTextViewText(kaId, "KRL")
                views.setTextViewText(platformId, "-")
                views.setTextViewText(destId, "Tambah Favorit")
                views.setTextViewText(cdNumId, "--")
                views.setTextViewText(cdUnitId, "")
                views.setTextViewText(timeId, "--:--")
                return
            }
            views.setTextViewText(kaId, "KA ${item.train.shortKaNumber()}")
            views.setInt(kaId, "setBackgroundResource", badgeDrawableFor(item.train.line))
            views.setTextViewText(
                platformId,
                if (showOriginInCard) item.originCode else item.platform
            )
            views.setTextViewText(
                destId,
                if (showOriginInCard) "${item.originCode} → ${item.destName}" else "Tujuan ${item.destName}"
            )
            views.setTextViewText(cdNumId, item.countdownNumber())
            views.setTextColor(cdNumId, item.train.line.colorInt())
            views.setTextViewText(cdUnitId, item.countdownUnit())
            views.setTextViewText(timeId, item.departureTimeWib)
        }

        private fun build4x4View(
            context: Context,
            stationName: String,
            departures: List<DepartureItem>,
            palette: AppPalette
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_krl_4x4)
            views.setInt(R.id.widget_4x4_root, "setBackgroundResource", palette.widgetCardDrawable)
            views.setTextViewText(R.id.w44_station_title, "Stasiun $stationName")
            views.setOnClickPendingIntent(R.id.widget_4x4_root, openAppPendingIntent(context))
            views.setOnClickPendingIntent(
                R.id.w44_refresh,
                broadcastPendingIntent(context, ACTION_REFRESH, REQ_REFRESH)
            )

            val rowIds = listOf(
                RowIds(R.id.w44_row_1, R.id.w44_r1_bar, R.id.w44_r1_dest, R.id.w44_r1_ka, R.id.w44_r1_peron, R.id.w44_r1_crowd, R.id.w44_r1_next, R.id.w44_r1_cd, R.id.w44_r1_time),
                RowIds(R.id.w44_row_2, R.id.w44_r2_bar, R.id.w44_r2_dest, R.id.w44_r2_ka, R.id.w44_r2_peron, R.id.w44_r2_crowd, R.id.w44_r2_next, R.id.w44_r2_cd, R.id.w44_r2_time),
                RowIds(R.id.w44_row_3, R.id.w44_r3_bar, R.id.w44_r3_dest, R.id.w44_r3_ka, R.id.w44_r3_peron, R.id.w44_r3_crowd, R.id.w44_r3_next, R.id.w44_r3_cd, R.id.w44_r3_time),
                RowIds(R.id.w44_row_4, R.id.w44_r4_bar, R.id.w44_r4_dest, R.id.w44_r4_ka, R.id.w44_r4_peron, R.id.w44_r4_crowd, R.id.w44_r4_next, R.id.w44_r4_cd, R.id.w44_r4_time)
            )

            rowIds.forEachIndexed { idx, ids ->
                val item = departures.getOrNull(idx)
                if (item == null) {
                    views.setViewVisibility(ids.row, View.INVISIBLE)
                    return@forEachIndexed
                }
                views.setViewVisibility(ids.row, View.VISIBLE)
                views.setInt(ids.bar, "setBackgroundResource", barDrawableFor(item.train.line))
                views.setTextViewText(ids.dest, "Tujuan ${item.destName}")
                views.setTextViewText(ids.ka, "KA ${item.train.shortKaNumber()}")
                views.setInt(ids.ka, "setBackgroundResource", badgeDrawableFor(item.train.line))
                views.setTextViewText(ids.peron, "${item.platform} • ")

                val crowdColor = when (item.crowd) {
                    CrowdLevel.LANCAR -> ContextCompat.getColor(context, R.color.poros_success)
                    CrowdLevel.SEDANG -> ContextCompat.getColor(context, R.color.poros_warning)
                    CrowdLevel.PADAT -> ContextCompat.getColor(context, R.color.poros_danger)
                }
                views.setTextViewText(ids.crowd, "● ${item.crowd.label}")
                views.setTextColor(ids.crowd, crowdColor)

                val nextText = item.nextSameDestMinutes?.let { n ->
                    if (n < 60) " • Next ${n}m" else " • Next ${n / 60}j${n % 60}m"
                } ?: ""
                views.setTextViewText(ids.next, nextText)

                views.setTextViewText(ids.cd, item.countdownCompact())
                views.setTextColor(ids.cd, item.train.line.colorInt())
                views.setTextViewText(ids.time, "${item.departureTimeWib} WIB")
            }

            return views
        }

        private data class RowIds(
            val row: Int,
            val bar: Int,
            val dest: Int,
            val ka: Int,
            val peron: Int,
            val crowd: Int,
            val next: Int,
            val cd: Int,
            val time: Int
        )

        private fun barDrawableFor(line: KrlLine): Int = when (line) {
            KrlLine.BOGOR -> R.drawable.bar_bogor
            KrlLine.CIKARANG -> R.drawable.bar_cikarang
            KrlLine.RANGKAS -> R.drawable.bar_rangkas
            KrlLine.TANGERANG -> R.drawable.bar_tangerang
            KrlLine.PRIOK -> R.drawable.bar_priok
            KrlLine.ALL -> R.drawable.bar_cikarang
        }

        private fun badgeDrawableFor(line: KrlLine): Int = when (line) {
            KrlLine.BOGOR -> R.drawable.ka_badge_bogor
            KrlLine.CIKARANG -> R.drawable.ka_badge_cikarang
            KrlLine.RANGKAS -> R.drawable.ka_badge_rangkas
            KrlLine.TANGERANG -> R.drawable.ka_badge_tangerang
            KrlLine.PRIOK -> R.drawable.ka_badge_priok
            KrlLine.ALL -> R.drawable.ka_badge_cikarang
        }

        private fun pillDrawableFor(line: KrlLine): Int = when (line) {
            KrlLine.BOGOR -> R.drawable.ka_pill_bogor
            KrlLine.CIKARANG -> R.drawable.ka_pill_cikarang
            KrlLine.RANGKAS -> R.drawable.ka_pill_rangkas
            KrlLine.TANGERANG -> R.drawable.ka_pill_tangerang
            KrlLine.PRIOK -> R.drawable.ka_pill_priok
            KrlLine.ALL -> R.drawable.ka_pill_cikarang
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
            val intent = Intent(context, WidgetActionReceiver::class.java).apply {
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
            if (!hasAnyActiveWidgets(context)) return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerTime = CommuteTimeResolver.nowWib().plusMinutes(1).withSecond(2).withNano(0)
            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQ_TICK)
            alarmManager.set(AlarmManager.RTC, triggerTime.toInstant().toEpochMilli(), pi)
        }

        private fun cancelNextTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = broadcastPendingIntent(context, ACTION_AUTO_TICK, REQ_TICK)
            alarmManager.cancel(pi)
        }
    }
}
