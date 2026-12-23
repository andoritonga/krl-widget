package com.ando.krlwidget.ui

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteMode
import com.ando.krlwidget.data.CommuteRoute
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.TrainSchedule
import com.ando.krlwidget.data.UpcomingTrain
import com.ando.krlwidget.data.UrgencyLevel
import com.ando.krlwidget.widget.KrlScheduleWidgetProvider
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var repo: ScheduleRepository
    private var selectedPreviewRoute: CommuteRoute = CommuteRoute.TLM_BERANGKAT
    private var customJumpMinute: Int? = null
    private var currentHeroTrain: UpcomingTrain? = null

    private val uiJob = Job()
    private val uiScope = CoroutineScope(Dispatchers.Main + uiJob)
    private val tickerHandler = Handler(Looper.getMainLooper())
    private val clockFmt = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val porosEase = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    private lateinit var appRoot: LinearLayout
    private lateinit var tvLiveDot: View
    private lateinit var tvLiveClock: TextView
    private lateinit var tvSyncInfo: TextView
    private lateinit var tvListHeader: TextView
    private lateinit var heroCard: LinearLayout
    private lateinit var bentoKpiStrip: LinearLayout
    private lateinit var heroStationRoute: TextView
    private lateinit var heroUrgencyBadge: TextView
    private lateinit var heroTime: TextView
    private lateinit var heroDestKa: TextView
    private lateinit var heroLiveCountdown: TextView
    private lateinit var heroRingSub: TextView
    private lateinit var heroCountdownRing: PorosCountdownRingView
    private lateinit var heroTransitContainer: LinearLayout
    private lateinit var heroTransitCard: TextView
    private lateinit var kpiNextBackups: TextView
    private lateinit var kpiTotalTrains: TextView
    private lateinit var btnSyncNow: View
    private lateinit var ivSyncIcon: ImageView
    private lateinit var timeJumpContainer: LinearLayout
    private lateinit var listContainer: LinearLayout
    private lateinit var tabViews: Map<CommuteRoute, TextView>

    private var dotPulseAnim: ObjectAnimator? = null
    private var syncSpinAnim: ObjectAnimator? = null

    private var pendingReminderTrain: UpcomingTrain? = null
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val train = pendingReminderTrain
        pendingReminderTrain = null
        if (granted && train != null) {
            showReminderBottomSheet(train)
        } else if (!granted) {
            Toast.makeText(this, "Izin notifikasi diperlukan untuk pengingat kereta", Toast.LENGTH_SHORT).show()
        }
    }

    private val liveTicker = object : Runnable {
        override fun run() {
            updateLiveClockAndCountdown()
            tickerHandler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = ScheduleRepository(this)
        selectedPreviewRoute = repo.getActiveRoute()

        appRoot = findViewById(R.id.app_root)
        tvLiveDot = findViewById(R.id.tv_live_dot)
        tvLiveClock = findViewById(R.id.tv_live_clock)
        tvSyncInfo = findViewById(R.id.tv_sync_info)
        tvListHeader = findViewById(R.id.tv_list_header)
        heroCard = findViewById(R.id.hero_card)
        bentoKpiStrip = findViewById(R.id.bento_kpi_strip)
        heroStationRoute = findViewById(R.id.hero_station_route)
        heroUrgencyBadge = findViewById(R.id.hero_urgency_badge)
        heroTime = findViewById(R.id.hero_time)
        heroDestKa = findViewById(R.id.hero_dest_ka)
        heroLiveCountdown = findViewById(R.id.hero_live_countdown)
        heroRingSub = findViewById(R.id.hero_ring_sub)
        heroCountdownRing = findViewById(R.id.hero_countdown_ring)
        heroTransitContainer = findViewById(R.id.hero_transit_container)
        heroTransitCard = findViewById(R.id.hero_transit_card)
        kpiNextBackups = findViewById(R.id.kpi_next_backups)
        kpiTotalTrains = findViewById(R.id.kpi_total_trains)
        btnSyncNow = findViewById(R.id.btn_sync_now)
        ivSyncIcon = findViewById(R.id.iv_sync_icon)
        timeJumpContainer = findViewById(R.id.time_jump_container)
        listContainer = findViewById(R.id.list_container)

        tabViews = mapOf(
            CommuteRoute.TLM_BERANGKAT to findViewById(R.id.tab_tlm),
            CommuteRoute.KLDB_PULANG to findViewById(R.id.tab_kldb),
            CommuteRoute.THB_PULANG to findViewById(R.id.tab_thb),
            CommuteRoute.RU_PULANG to findViewById(R.id.tab_ru),
            CommuteRoute.SUD_PULANG to findViewById(R.id.tab_sud)
        )

        tabViews.forEach { (route, view) ->
            view.setOnClickListener { v ->
                animateTap(v)
                selectedPreviewRoute = route
                if (route.mode == CommuteMode.PULANG) {
                    repo.setSelectedPulangRoute(route)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                }
                renderAll(animateEntrance = true)
            }
        }

        findViewById<View>(R.id.btn_pin_widget).setOnClickListener { v ->
            animateTap(v)
            pinWidgetToHomeScreen()
        }

        btnSyncNow.setOnClickListener { v ->
            animateTap(v)
            syncNow()
        }

        findViewById<View>(R.id.btn_settings).setOnClickListener { v ->
            animateTap(v)
            showSettingsBottomSheet()
        }

        findViewById<View>(R.id.btn_hero_remind).setOnClickListener { v ->
            animateTap(v)
            currentHeroTrain?.let { requestReminderFor(it) }
        }

        startLiveDotPulse()
        renderAll(animateEntrance = true)
    }

    override fun onResume() {
        super.onResume()
        renderAll(animateEntrance = false)
        tickerHandler.removeCallbacks(liveTicker)
        tickerHandler.post(liveTicker)
    }

    override fun onPause() {
        super.onPause()
        tickerHandler.removeCallbacks(liveTicker)
    }

    override fun onDestroy() {
        super.onDestroy()
        dotPulseAnim?.cancel()
        syncSpinAnim?.cancel()
        uiJob.cancel()
    }

    private fun startLiveDotPulse() {
        dotPulseAnim = ObjectAnimator.ofFloat(tvLiveDot, View.ALPHA, 1f, 0.25f, 1f).apply {
            duration = 1800L
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun animateTap(view: View) {
        view.animate().cancel()
        view.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(85L)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(170L)
                    .setInterpolator(porosEase)
                    .start()
            }
            .start()
    }

    private fun animatePorosEnter(view: View, delayMs: Long) {
        val dy = resources.displayMetrics.density * 14f
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = dy
        view.scaleX = 0.985f
        view.scaleY = 0.985f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(delayMs)
            .setDuration(400L)
            .setInterpolator(porosEase)
            .start()
    }

    private fun renderAll(animateEntrance: Boolean) {
        appRoot.setBackgroundResource(
            if (selectedPreviewRoute.mode == CommuteMode.BERANGKAT) {
                R.drawable.bg_aurora_berangkat
            } else {
                R.drawable.bg_aurora_pulang
            }
        )

        tvSyncInfo.text = repo.getLastSyncSummary()

        val sudVisible = repo.isSudirmanEnabled()
        tabViews[CommuteRoute.SUD_PULANG]?.visibility = if (sudVisible) View.VISIBLE else View.GONE
        if (!sudVisible && selectedPreviewRoute == CommuteRoute.SUD_PULANG) {
            selectedPreviewRoute = CommuteRoute.KLDB_PULANG
        }

        val activeText = ContextCompat.getColor(this, R.color.glass_pill_active_text)
        val inactiveText = ContextCompat.getColor(this, R.color.app_text_primary)
        tabViews.forEach { (route, view) ->
            val selected = route == selectedPreviewRoute
            view.setBackgroundResource(
                if (selected) R.drawable.ripple_glass_pill_active else R.drawable.ripple_glass_pill
            )
            view.setTextColor(if (selected) activeText else inactiveText)
        }

        val now = CommuteTimeResolver.nowWib()
        val realUpcoming = repo.getUpcomingTrains(selectedPreviewRoute, now, limit = 3)
        val realNext = realUpcoming.firstOrNull()
        currentHeroTrain = realNext
        renderHeroCard(realNext)

        val backups = realUpcoming.drop(1).map { it.schedule.timeWib }
        kpiNextBackups.text = if (backups.isNotEmpty()) backups.joinToString(" • ") else "--:--"
        val totalToday = repo.getSchedulesFor(selectedPreviewRoute).size
        kpiTotalTrains.text = "$totalToday KA / hari"

        if (animateEntrance) {
            animatePorosEnter(heroCard, 0L)
            animatePorosEnter(bentoKpiStrip, 55L)
        }

        renderTimeJumpPills()

        val trains = if (customJumpMinute == null) {
            tvListHeader.text = "Jadwal Berikutnya"
            repo.getUpcomingTrains(selectedPreviewRoute, now, limit = 25)
        } else {
            val hhmm = TrainSchedule.formatHHmm(customJumpMinute!!)
            tvListHeader.text = "Jadwal mulai $hhmm WIB"
            repo.getUpcomingTrainsFromMinute(selectedPreviewRoute, customJumpMinute!!, limit = 25)
        }

        renderScheduleList(trains, isJumpMode = customJumpMinute != null, animate = animateEntrance)
        updateLiveClockAndCountdown()
    }

    private fun renderHeroCard(next: UpcomingTrain?) {
        heroStationRoute.text =
            "${selectedPreviewRoute.stationName} → ${selectedPreviewRoute.destinationLabel}"

        if (next == null) {
            heroTime.text = "--:--"
            heroDestKa.text = "Tidak ada jadwal"
            heroLiveCountdown.text = "--"
            heroRingSub.text = ""
            heroUrgencyBadge.text = "-"
            heroCountdownRing.setProgressAnimated(0.05f)
            heroTransitContainer.visibility = View.GONE
            return
        }

        heroTime.text = next.schedule.timeWib
        heroDestKa.text = "${next.destinationDisplay()}  •  KA ${next.schedule.trainId}"
        heroUrgencyBadge.text = next.urgencyLabel()
        applyAppUrgencyStyle(heroUrgencyBadge, next.urgency())

        val progress = if (next.isTomorrow) {
            0.12f
        } else {
            (1f - (next.minutesUntil.coerceIn(0, 30) / 30f)).coerceIn(0.12f, 1f)
        }
        heroCountdownRing.setProgressAnimated(progress)

        if (selectedPreviewRoute == CommuteRoute.RU_PULANG) {
            val transit = repo.findSmartTransitForRu(next.schedule)
            if (transit != null) {
                heroTransitContainer.visibility = View.VISIBLE
                heroTransitCard.text =
                    "Smart Transit: Tiba Tn. Abang ~${transit.arriveThbWib} → Sambung KA ${transit.connectingTrain.trainId} (${transit.connectingTrain.timeWib} • tunggu ${transit.waitMinutes} mnt) → Cikarang"
            } else {
                heroTransitContainer.visibility = View.GONE
            }
        } else {
            heroTransitContainer.visibility = View.GONE
        }
    }

    private fun updateLiveClockAndCountdown() {
        val now = CommuteTimeResolver.nowWib()
        val autoMode = repo.getAutoMode(now)
        val modeLabel = if (autoMode == CommuteMode.BERANGKAT) "Auto Berangkat" else "Auto Pulang"
        tvLiveClock.text = "${now.format(clockFmt)} WIB • $modeLabel"

        val next = currentHeroTrain ?: return
        if (next.isTomorrow) {
            heroLiveCountdown.text = "Besok"
            heroRingSub.text = next.schedule.timeWib
            return
        }
        val depSec = next.schedule.departureMinuteOfDay() * 60
        val nowSec = now.hour * 3600 + now.minute * 60 + now.second
        val diffSec = depSec - nowSec
        if (diffSec < 0) {
            renderAll(animateEntrance = false)
            return
        }
        val h = diffSec / 3600
        val m = (diffSec % 3600) / 60
        val s = diffSec % 60
        when {
            h > 0 -> {
                heroLiveCountdown.text = "${h}j ${m}m"
                heroRingSub.text = "tersisa"
            }
            m > 0 -> {
                heroLiveCountdown.text = "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
                heroRingSub.text = "menit"
            }
            else -> {
                heroLiveCountdown.text = "${s}d"
                heroRingSub.text = "segera!"
            }
        }
    }

    private fun renderTimeJumpPills() {
        timeJumpContainer.removeAllViews()
        val presets = listOf(
            "Sekarang" to null,
            "05:00" to 5 * 60,
            "06:00" to 6 * 60,
            "07:00" to 7 * 60,
            "16:00" to 16 * 60,
            "17:00" to 17 * 60,
            "18:00" to 18 * 60,
            "19:00" to 19 * 60,
            "20:00" to 20 * 60
        )

        val activeText = ContextCompat.getColor(this, R.color.glass_pill_active_text)
        val inactiveText = ContextCompat.getColor(this, R.color.app_text_primary)
        val dp = resources.displayMetrics.density

        for ((label, minVal) in presets) {
            val isSelected = customJumpMinute == minVal
            val pill = createTimePill(label, isSelected, activeText, inactiveText, dp)
            pill.setOnClickListener { v ->
                animateTap(v)
                customJumpMinute = minVal
                renderAll(animateEntrance = true)
            }
            timeJumpContainer.addView(pill)
        }

        val isCustom = customJumpMinute != null && presets.none { it.second == customJumpMinute }
        val customLabel = if (isCustom) {
            TrainSchedule.formatHHmm(customJumpMinute!!)
        } else {
            "Pilih Jam"
        }
        val customPill = createTimePill(customLabel, isCustom, activeText, inactiveText, dp)
        customPill.setOnClickListener { v ->
            animateTap(v)
            val now = CommuteTimeResolver.nowWib()
            val initH = customJumpMinute?.div(60) ?: now.hour
            val initM = customJumpMinute?.rem(60) ?: now.minute
            TimePickerDialog(this, { _, hour, minute ->
                customJumpMinute = hour * 60 + minute
                renderAll(animateEntrance = true)
            }, initH, initM, true).show()
        }
        timeJumpContainer.addView(customPill)
    }

    private fun createTimePill(
        label: String,
        selected: Boolean,
        activeText: Int,
        inactiveText: Int,
        dp: Float
    ): TextView {
        return TextView(this).apply {
            text = label
            textSize = 12f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
            setBackgroundResource(
                if (selected) R.drawable.ripple_glass_pill_active else R.drawable.ripple_glass_pill
            )
            setTextColor(if (selected) activeText else inactiveText)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                (34 * dp).toInt()
            ).apply {
                marginEnd = (6 * dp).toInt()
            }
        }
    }

    private fun renderScheduleList(trains: List<UpcomingTrain>, isJumpMode: Boolean, animate: Boolean) {
        listContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        trains.forEachIndexed { index, train ->
            val row = inflater.inflate(R.layout.item_train_row, listContainer, false)
            row.findViewById<TextView>(R.id.item_time).text = train.schedule.timeWib
            row.findViewById<TextView>(R.id.item_dest).text = train.destinationDisplay()
            row.findViewById<TextView>(R.id.item_ka).text = "KA ${train.schedule.trainId}"

            val countdownTv = row.findViewById<TextView>(R.id.item_countdown)
            if (isJumpMode) {
                countdownTv.text = if (train.isTomorrow) "Besok" else "+${train.countdownDisplay()}"
                applyAppUrgencyStyle(countdownTv, UrgencyLevel.TOMORROW)
            } else {
                countdownTv.text = train.countdownDisplay()
                applyAppUrgencyStyle(countdownTv, train.urgency())
            }

            val transitContainer = row.findViewById<LinearLayout>(R.id.item_transit_container)
            val transitTv = row.findViewById<TextView>(R.id.item_transit_info)
            if (selectedPreviewRoute == CommuteRoute.RU_PULANG) {
                val transit = repo.findSmartTransitForRu(train.schedule)
                if (transit != null) {
                    transitContainer.visibility = View.VISIBLE
                    transitTv.text =
                        "Tiba THB ~${transit.arriveThbWib} → KA ${transit.connectingTrain.trainId} (${transit.connectingTrain.timeWib} • tunggu ${transit.waitMinutes} mnt) → Cikarang"
                } else {
                    transitContainer.visibility = View.GONE
                }
            } else {
                transitContainer.visibility = View.GONE
            }

            row.setOnClickListener { v ->
                animateTap(v)
                requestReminderFor(train)
            }
            listContainer.addView(row)

            if (animate && index < 8) {
                animatePorosEnter(row, 80L + index * 40L)
            }
        }
    }

    private fun applyAppUrgencyStyle(tv: TextView, urgency: UrgencyLevel) {
        val (bgRes, textRes) = when (urgency) {
            UrgencyLevel.CRITICAL -> R.drawable.urgency_critical_bg to R.color.app_urgency_critical_text
            UrgencyLevel.HURRY -> R.drawable.urgency_hurry_bg to R.color.app_urgency_hurry_text
            UrgencyLevel.SAFE -> R.drawable.urgency_safe_bg to R.color.app_urgency_safe_text
            UrgencyLevel.TOMORROW -> R.drawable.urgency_tomorrow_bg to R.color.app_urgency_tomorrow_text
        }
        tv.setBackgroundResource(bgRes)
        tv.setTextColor(ContextCompat.getColor(this, textRes))
    }

    private fun requestReminderFor(train: UpcomingTrain) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminderTrain = train
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        showReminderBottomSheet(train)
    }

    private fun showReminderBottomSheet(train: UpcomingTrain) {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_reminder, null)
        view.findViewById<TextView>(R.id.sheet_remind_subtitle).text =
            "KA ${train.schedule.trainId} • ${train.schedule.timeWib} WIB • ${selectedPreviewRoute.stationName}"

        val now = CommuteTimeResolver.nowWib()
        val nowMin = now.hour * 60 + now.minute
        val depMin = train.schedule.departureMinuteOfDay()
        val actualMinutesUntil = if (depMin >= nowMin) depMin - nowMin else (1440 - nowMin) + depMin

        fun bindLead(btnId: Int, leadMin: Int) {
            view.findViewById<View>(btnId).setOnClickListener {
                val scheduled = TrainReminderReceiver.scheduleReminder(
                    context = this,
                    stationName = selectedPreviewRoute.stationName,
                    destination = train.destinationDisplay(),
                    trainId = train.schedule.trainId,
                    timeWib = train.schedule.timeWib,
                    minutesUntilDeparture = actualMinutesUntil,
                    minutesBefore = leadMin
                )
                val msg = if (scheduled) {
                    "Pengingat dipasang $leadMin mnt sebelum ${train.schedule.timeWib} WIB"
                } else {
                    "Waktu berangkat kurang dari $leadMin menit lagi"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                sheet.dismiss()
            }
        }

        bindLead(R.id.btn_remind_5, 5)
        bindLead(R.id.btn_remind_10, 10)
        bindLead(R.id.btn_remind_15, 15)

        sheet.setContentView(view)
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(Color.TRANSPARENT)
        sheet.show()
    }

    private fun showSettingsBottomSheet() {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_settings, null)
        val etBerangkat = view.findViewById<EditText>(R.id.et_berangkat_hour)
        val etPulang = view.findViewById<EditText>(R.id.et_pulang_hour)
        val swSudirman = view.findViewById<MaterialSwitch>(R.id.sw_enable_sudirman)

        etBerangkat.setText(repo.getBerangkatStartHour().toString())
        etPulang.setText(repo.getPulangStartHour().toString())
        swSudirman.isChecked = repo.isSudirmanEnabled()

        view.findViewById<View>(R.id.btn_save_settings).setOnClickListener {
            val bHour = etBerangkat.text.toString().toIntOrNull()?.coerceIn(0, 23) ?: 1
            val pHour = etPulang.text.toString().toIntOrNull()?.coerceIn(0, 23) ?: 12
            repo.setScheduleHours(bHour, pHour)
            repo.setSudirmanEnabled(swSudirman.isChecked)
            KrlScheduleWidgetProvider.refreshAllWidgets(this)
            renderAll(animateEntrance = true)
            Toast.makeText(this, "Pengaturan disimpan", Toast.LENGTH_SHORT).show()
            sheet.dismiss()
        }

        sheet.setContentView(view)
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(Color.TRANSPARENT)
        sheet.show()
    }

    private fun syncNow() {
        btnSyncNow.isEnabled = false
        syncSpinAnim?.cancel()
        syncSpinAnim = ObjectAnimator.ofFloat(ivSyncIcon, View.ROTATION, 0f, 360f).apply {
            duration = 700L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            start()
        }

        uiScope.launch {
            val result = repo.syncAllFromApi()
            withContext(Dispatchers.Main) {
                syncSpinAnim?.cancel()
                ivSyncIcon.rotation = 0f
                btnSyncNow.isEnabled = true
                Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                KrlScheduleWidgetProvider.refreshAllWidgets(this@MainActivity)
                renderAll(animateEntrance = true)
            }
        }
    }

    private fun pinWidgetToHomeScreen() {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, KrlScheduleWidgetProvider::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                "Tekan lama Home Screen → Widget → pilih Jadwal KRL",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
