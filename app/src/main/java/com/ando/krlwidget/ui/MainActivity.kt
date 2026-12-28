package com.ando.krlwidget.ui

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.ActiveTrip
import com.ando.krlwidget.data.AppUpdateChecker
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.CrowdLevel
import com.ando.krlwidget.data.DepartureItem
import com.ando.krlwidget.data.GapekaTrain
import com.ando.krlwidget.data.KrlLine
import com.ando.krlwidget.data.LiveTrainPosition
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.StationHubDirectory
import com.ando.krlwidget.data.TransitRouteOption
import com.ando.krlwidget.data.UrgencyLevel
import com.ando.krlwidget.widget.KrlScheduleWidgetProvider
import com.ando.krlwidget.widget.KrlWidgetLargeProvider
import com.ando.krlwidget.widget.KrlWidgetSmallProvider
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var repo: ScheduleRepository
    private var activeTab: Tab = Tab.BERANDA
    private var activeLine: KrlLine = KrlLine.ALL
    private var selectedOrigin: String = "MRI"
    private var selectedDest: String = ScheduleRepository.ANY_DEST
    private var jadwalJumpMinute: Int? = null
    private var isCompactJadwal: Boolean = false
    private var mapSelectedCode: String = "MRI"
    private var mapLineFilter: KrlLine = KrlLine.ALL
    private var liveDotAnim: ObjectAnimator? = null
    private val uiJob = Job()
    private val uiScope = CoroutineScope(Dispatchers.Main + uiJob)

    private val tickerHandler = Handler(Looper.getMainLooper())
    private val clockFmt = DateTimeFormatter.ofPattern("HH:mm:ss")

    private lateinit var mainScroll: ScrollView
    private lateinit var viewLiveDot: View
    private lateinit var tvGreeting: TextView
    private lateinit var tvLiveClock: TextView
    private lateinit var ivThemeIcon: ImageView
    private lateinit var activeTripCard: View
    private lateinit var tvTripBadge: TextView
    private lateinit var tvTripPosition: TextView
    private lateinit var pbTripProgress: ProgressBar
    private lateinit var tvTripEta: TextView
    private lateinit var tvOriginLabel: TextView
    private lateinit var tvDestLabel: TextView
    private lateinit var quickStationsContainer: LinearLayout
    private lateinit var lineFiltersContainer: LinearLayout
    private lateinit var tvScheduleCount: TextView
    private lateinit var scheduleListContainer: LinearLayout
    private lateinit var tvJadwalSubtitle: TextView
    private lateinit var jadwalTimePills: LinearLayout
    private lateinit var btnToggleCompactJadwal: TextView
    private lateinit var allSchedulesContainer: LinearLayout
    private lateinit var krlRouteMap: KrlRouteMapView
    private lateinit var tvMapLiveCount: TextView
    private lateinit var mapLineFiltersContainer: LinearLayout
    private lateinit var tvMapStationName: TextView
    private lateinit var tvMapStationDesc: TextView
    private lateinit var mapStationHubGuide: View
    private lateinit var tvMapHubPlatforms: TextView
    private lateinit var tvMapHubIntermodal: TextView
    private lateinit var mapStationDepartures: LinearLayout
    private lateinit var mapLegendContainer: LinearLayout
    private lateinit var tvActiveWidgetStation: TextView
    private lateinit var tvPergiRoute: TextView
    private lateinit var tvPulangRoute: TextView
    private lateinit var favoritesListContainer: LinearLayout
    private lateinit var tvAppVersionInfo: TextView
    private lateinit var btnCheckUpdate: TextView

    private lateinit var viewBeranda: View
    private lateinit var viewJadwal: View
    private lateinit var viewPeta: View
    private lateinit var viewFavorit: View

    private var pendingNotificationAction: (() -> Unit)? = null
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(this, "Izin notifikasi diperlukan untuk pengingat kereta", Toast.LENGTH_SHORT).show()
        }
    }

    private var tickCount = 0
    private val liveTicker = object : Runnable {
        override fun run() {
            updateClockAndGreeting()
            renderActiveTripCard()
            tickCount++
            if (activeTab == Tab.PETA && tickCount % 5 == 0) {
                refreshLiveMapTrains()
            }
            if (tickCount % 30 == 0) {
                renderDepartures()
            }
            tickerHandler.postDelayed(this, 1000L)
        }
    }

    private enum class Tab { BERANDA, JADWAL, PETA, FAVORIT }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        applySystemBarInsets()
        repo = ScheduleRepository(this)
        selectedOrigin = repo.getSelectedOrigin()
        selectedDest = repo.getSelectedDest()

        bindViews()
        setupListeners()
        updateThemeIcon()
        renderQuickStations()
        renderLineFilters()
        renderMapLineFilters()
        renderMapLegend()
        startLiveDotPulse()
        renderAll()
    }

    override fun onResume() {
        super.onResume()
        updateClockAndGreeting()
        renderAll()
        tickerHandler.removeCallbacks(liveTicker)
        tickerHandler.postDelayed(liveTicker, 1000L)
    }

    override fun onPause() {
        super.onPause()
        tickerHandler.removeCallbacks(liveTicker)
    }

    override fun onDestroy() {
        super.onDestroy()
        liveDotAnim?.cancel()
        uiJob.cancel()
    }

    private fun startLiveDotPulse() {
        liveDotAnim = ObjectAnimator.ofFloat(viewLiveDot, View.ALPHA, 1f, 0.3f, 1f).apply {
            duration = 1600L
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun applySystemBarInsets() {
        val root = findViewById<View>(R.id.app_root)
        val header = findViewById<View>(R.id.app_header)
        val bottomNav = findViewById<View>(R.id.bottom_nav)
        val baseHeaderTop = header.paddingTop
        val baseNavBottom = bottomNav.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            header.setPadding(
                header.paddingLeft,
                baseHeaderTop + bars.top,
                header.paddingRight,
                header.paddingBottom
            )
            bottomNav.setPadding(
                bottomNav.paddingLeft,
                bottomNav.paddingTop,
                bottomNav.paddingRight,
                baseNavBottom + bars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun bindViews() {
        mainScroll = findViewById(R.id.main_scroll)
        viewLiveDot = findViewById(R.id.view_live_dot)
        tvGreeting = findViewById(R.id.tv_greeting)
        tvLiveClock = findViewById(R.id.tv_live_clock)
        ivThemeIcon = findViewById(R.id.iv_theme_icon)
        activeTripCard = findViewById(R.id.active_trip_card)
        tvTripBadge = findViewById(R.id.tv_trip_badge)
        tvTripPosition = findViewById(R.id.tv_trip_position)
        pbTripProgress = findViewById(R.id.pb_trip_progress)
        tvTripEta = findViewById(R.id.tv_trip_eta)
        tvOriginLabel = findViewById(R.id.tv_origin_label)
        tvDestLabel = findViewById(R.id.tv_dest_label)
        quickStationsContainer = findViewById(R.id.quick_stations_container)
        lineFiltersContainer = findViewById(R.id.line_filters_container)
        tvScheduleCount = findViewById(R.id.tv_schedule_count)
        scheduleListContainer = findViewById(R.id.schedule_list_container)
        tvJadwalSubtitle = findViewById(R.id.tv_jadwal_subtitle)
        jadwalTimePills = findViewById(R.id.jadwal_time_pills)
        btnToggleCompactJadwal = findViewById(R.id.btn_toggle_compact_jadwal)
        allSchedulesContainer = findViewById(R.id.all_schedules_container)
        krlRouteMap = findViewById(R.id.krl_route_map)
        tvMapLiveCount = findViewById(R.id.tv_map_live_count)
        mapLineFiltersContainer = findViewById(R.id.map_line_filters_container)
        tvMapStationName = findViewById(R.id.tv_map_station_name)
        tvMapStationDesc = findViewById(R.id.tv_map_station_desc)
        mapStationHubGuide = findViewById(R.id.map_station_hub_guide)
        tvMapHubPlatforms = findViewById(R.id.tv_map_hub_platforms)
        tvMapHubIntermodal = findViewById(R.id.tv_map_hub_intermodal)
        mapStationDepartures = findViewById(R.id.map_station_departures)
        mapLegendContainer = findViewById(R.id.map_legend_container)
        tvActiveWidgetStation = findViewById(R.id.tv_active_widget_station)
        tvPergiRoute = findViewById(R.id.tv_pergi_route)
        tvPulangRoute = findViewById(R.id.tv_pulang_route)
        favoritesListContainer = findViewById(R.id.favorites_list_container)
        tvAppVersionInfo = findViewById(R.id.tv_app_version_info)
        btnCheckUpdate = findViewById(R.id.btn_check_update)
        tvAppVersionInfo.text = "KRL Kita v${currentAppVersion()} • GAPEKA 2026"

        viewBeranda = findViewById(R.id.view_beranda)
        viewJadwal = findViewById(R.id.view_jadwal)
        viewPeta = findViewById(R.id.view_peta)
        viewFavorit = findViewById(R.id.view_favorit)
    }

    private fun setupListeners() {
        findViewById<View>(R.id.btn_theme_toggle).setOnClickListener { toggleTheme() }
        findViewById<View>(R.id.btn_pin_widget).setOnClickListener { showPinWidgetPicker() }

        findViewById<View>(R.id.btn_select_origin).setOnClickListener {
            showStationPickerDialog(
                title = "Pilih Stasiun Asal",
                includeAnyOption = false
            ) { code ->
                selectedOrigin = code
                repo.setSelectedOrigin(code)
                if (selectedDest == code) {
                    selectedDest = ScheduleRepository.ANY_DEST
                    repo.setSelectedDest(selectedDest)
                }
                renderAll()
            }
        }

        findViewById<View>(R.id.btn_select_dest).setOnClickListener {
            showStationPickerDialog(
                title = "Pilih Stasiun Tujuan",
                includeAnyOption = true
            ) { code ->
                selectedDest = code
                repo.setSelectedDest(code)
                renderAll()
            }
        }

        findViewById<View>(R.id.btn_swap_stations).setOnClickListener { btn ->
            if (selectedDest == ScheduleRepository.ANY_DEST) {
                Toast.makeText(this, "Pilih stasiun tujuan dulu untuk menukar rute", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btn.animate().rotationBy(180f).setDuration(240L).start()
            val tmp = selectedOrigin
            selectedOrigin = selectedDest
            selectedDest = tmp
            repo.setSelectedOrigin(selectedOrigin)
            repo.setSelectedDest(selectedDest)
            renderAll()
            Toast.makeText(this, "Rute ditukar", Toast.LENGTH_SHORT).show()
        }

        btnToggleCompactJadwal.setOnClickListener {
            isCompactJadwal = !isCompactJadwal
            btnToggleCompactJadwal.text = if (isCompactJadwal) "Kartu" else "Ringkas"
            btnToggleCompactJadwal.setBackgroundResource(
                if (isCompactJadwal) R.drawable.poros_pill_active_bg else R.drawable.poros_pill_bg
            )
            btnToggleCompactJadwal.setTextColor(
                ContextCompat.getColor(
                    this,
                    if (isCompactJadwal) R.color.poros_on_primary else R.color.poros_primary_ink
                )
            )
            renderJadwalTab()
        }

        findViewById<View>(R.id.btn_save_favorite).setOnClickListener {
            val added = repo.addFavorite(selectedOrigin, selectedDest)
            renderFavorites()
            KrlScheduleWidgetProvider.refreshAllWidgets(this)
            val msg = if (added) "Rute disimpan ke Favorit" else "Rute sudah ada di Favorit"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_stop_trip).setOnClickListener {
            repo.setActiveTrip(null)
            LiveTripNotificationReceiver.cancel(this)
            renderActiveTripCard()
            Toast.makeText(this, "Pelacakan perjalanan dihentikan", Toast.LENGTH_SHORT).show()
        }

        btnCheckUpdate.setOnClickListener { checkForAppUpdate() }

        activeTripCard.setOnClickListener {
            val trip = repo.getActiveTrip() ?: return@setOnClickListener
            val dep = repo.getDepartures(trip.originCode, trip.alightCode, limit = 20)
                .firstOrNull { it.train.id == trip.trainId }
            if (dep != null) {
                showDetailBottomSheet(dep)
            } else {
                val tr = repo.findTrainById(trip.trainId, trip.lineId)
                if (tr != null) showLiveTrainSheet(tr, trip.originCode)
            }
        }

        krlRouteMap.onStationSelected = { node ->
            mapSelectedCode = node.code
            tvMapStationName.text = "${node.name} (${node.code})"
            tvMapStationDesc.text = node.info
            renderMapStationDepartures(node.code)
        }

        krlRouteMap.onTrainSelected = { lt ->
            renderSelectedLiveTrainCard(lt)
        }

        findViewById<View>(R.id.btn_map_reset_zoom).setOnClickListener {
            krlRouteMap.resetViewport()
        }

        findViewById<View>(R.id.btn_map_open_station).setOnClickListener {
            selectedOrigin = mapSelectedCode
            if (selectedDest == selectedOrigin) selectedDest = ScheduleRepository.ANY_DEST
            repo.setSelectedOrigin(selectedOrigin)
            repo.setSelectedDest(selectedDest)
            switchTab(Tab.BERANDA)
            renderAll()
        }

        findViewById<View>(R.id.btn_map_set_dest).setOnClickListener {
            if (mapSelectedCode == selectedOrigin) {
                Toast.makeText(this, "Stasiun tujuan sama dengan asal", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            selectedDest = mapSelectedCode
            repo.setSelectedDest(selectedDest)
            switchTab(Tab.BERANDA)
            renderAll()
        }

        findViewById<View>(R.id.btn_change_widget_station).setOnClickListener {
            showStationPickerDialog(
                title = "Pilih Stasiun Home Screen Widget",
                includeAnyOption = false
            ) { code ->
                repo.setWidgetStation(code)
                KrlScheduleWidgetProvider.refreshAllWidgets(this)
                renderFavorites()
                Toast.makeText(
                    this,
                    "Widget diperbarui ke Stasiun ${repo.getStationName(code)}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        findViewById<View>(R.id.btn_edit_pergi_route).setOnClickListener {
            showStationPickerDialog(
                title = "Rute Pergi (Pagi) — Stasiun Asal",
                includeAnyOption = false
            ) { origin ->
                showStationPickerDialog(
                    title = "Rute Pergi (Pagi) — Stasiun Tujuan",
                    includeAnyOption = false
                ) { dest ->
                    repo.setPergiRoute(origin, dest)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    renderFavorites()
                    Toast.makeText(
                        this,
                        "Rute Pergi: ${repo.getStationName(origin)} → ${repo.getStationName(dest)}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        findViewById<View>(R.id.btn_edit_pulang_route).setOnClickListener {
            showStationPickerDialog(
                title = "Rute Pulang (≥13:00) — Stasiun Asal",
                includeAnyOption = false
            ) { origin ->
                showStationPickerDialog(
                    title = "Rute Pulang (≥13:00) — Stasiun Tujuan",
                    includeAnyOption = false
                ) { dest ->
                    repo.setPulangRoute(origin, dest)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    renderFavorites()
                    Toast.makeText(
                        this,
                        "Rute Pulang: ${repo.getStationName(origin)} → ${repo.getStationName(dest)}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        findViewById<View>(R.id.nav_beranda).setOnClickListener { switchTab(Tab.BERANDA) }
        findViewById<View>(R.id.nav_jadwal).setOnClickListener { switchTab(Tab.JADWAL) }
        findViewById<View>(R.id.nav_peta).setOnClickListener { switchTab(Tab.PETA) }
        findViewById<View>(R.id.nav_favorit).setOnClickListener { switchTab(Tab.FAVORIT) }
    }

    private fun toggleTheme() {
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val nextMode = if (isNight) {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        repo.setThemeMode(nextMode)
        AppCompatDelegate.setDefaultNightMode(nextMode)
    }

    private fun updateThemeIcon() {
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        ivThemeIcon.setImageResource(if (isNight) R.drawable.ic_sun else R.drawable.ic_moon)
    }

    private fun updateClockAndGreeting() {
        val now = CommuteTimeResolver.nowWib()
        tvLiveClock.text = now.format(clockFmt)
        tvGreeting.text = CommuteTimeResolver.greetingFor(now)
    }

    private fun switchTab(tab: Tab) {
        activeTab = tab
        viewBeranda.visibility = if (tab == Tab.BERANDA) View.VISIBLE else View.GONE
        viewJadwal.visibility = if (tab == Tab.JADWAL) View.VISIBLE else View.GONE
        viewPeta.visibility = if (tab == Tab.PETA) View.VISIBLE else View.GONE
        viewFavorit.visibility = if (tab == Tab.FAVORIT) View.VISIBLE else View.GONE

        val activeColor = ContextCompat.getColor(this, R.color.poros_primary_ink)
        val mutedColor = ContextCompat.getColor(this, R.color.poros_ink_muted)

        fun styleNav(iconId: Int, textId: Int, selected: Boolean) {
            val icon = findViewById<ImageView>(iconId)
            val label = findViewById<TextView>(textId)
            icon.setColorFilter(if (selected) activeColor else mutedColor)
            label.setTextColor(if (selected) activeColor else mutedColor)
            label.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
        }

        styleNav(R.id.nav_beranda_icon, R.id.nav_beranda_text, tab == Tab.BERANDA)
        styleNav(R.id.nav_jadwal_icon, R.id.nav_jadwal_text, tab == Tab.JADWAL)
        styleNav(R.id.nav_peta_icon, R.id.nav_peta_text, tab == Tab.PETA)
        styleNav(R.id.nav_favorit_icon, R.id.nav_favorit_text, tab == Tab.FAVORIT)

        mainScroll.scrollTo(0, 0)
        val activeView = when (tab) {
            Tab.BERANDA -> viewBeranda
            Tab.JADWAL -> viewJadwal
            Tab.PETA -> viewPeta
            Tab.FAVORIT -> viewFavorit
        }
        activeView.alpha = 0f
        activeView.translationY = 18f
        activeView.animate().alpha(1f).translationY(0f).setDuration(220L).start()

        if (tab == Tab.JADWAL) renderJadwalTab()
        if (tab == Tab.PETA) {
            refreshLiveMapTrains()
            renderMapStationDepartures(mapSelectedCode)
        }
        if (tab == Tab.FAVORIT) renderFavorites()
    }

    private fun renderAll() {
        tvOriginLabel.text = "${repo.getStationName(selectedOrigin)} ($selectedOrigin)"
        tvDestLabel.text = if (selectedDest == ScheduleRepository.ANY_DEST) {
            "Semua Tujuan"
        } else {
            "${repo.getStationName(selectedDest)} ($selectedDest)"
        }
        renderActiveTripCard()
        renderDepartures()
        renderJadwalTab()
        renderFavorites()
        if (activeTab == Tab.PETA) {
            refreshLiveMapTrains()
            renderMapStationDepartures(mapSelectedCode)
        }
    }

    private fun renderActiveTripCard() {
        val trip = repo.getActiveTrip()
        if (trip == null) {
            activeTripCard.visibility = View.GONE
            return
        }
        val train = repo.findTrainById(trip.trainId, trip.lineId)
        if (train == null) {
            activeTripCard.visibility = View.GONE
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

        activeTripCard.visibility = View.VISIBLE
        tvTripBadge.text = "● SEDANG DI KERETA • KA ${train.shortKaNumber()} (${train.line.shortName})"

        when {
            nowSec < startSec -> {
                val minsToBoard = ((startSec - nowSec) + 59) / 60
                tvTripPosition.text = "Menunggu naik di ${repo.getStationName(trip.originCode)} ($minsToBoard mnt)"
                pbTripProgress.progress = 20
                tvTripEta.text = "Turun di ${repo.getStationName(trip.alightCode)} • Tiba ${train.stops[alightIdx].timeWib} WIB"
            }
            nowSec >= endSec -> {
                tvTripPosition.text = "Sudah tiba di ${repo.getStationName(trip.alightCode)}!"
                pbTripProgress.progress = 1000
                tvTripEta.text = "Perjalanan selesai • Ketuk 'Selesai' untuk menutup"
            }
            livePos != null -> {
                val pctSeg = (livePos.segmentProgress * 100).toInt()
                tvTripPosition.text = "Menuju ${livePos.toName} • $pctSeg%"
                val overall = ((nowSec - startSec).toFloat() / (endSec - startSec).coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                pbTripProgress.progress = (overall * 1000).toInt()
                val remainingStops = (alightIdx - livePos.currentStopIndex).coerceAtLeast(1)
                val remainingMins = ((endSec - nowSec) + 59) / 60
                tvTripEta.text =
                    "Turun di ${repo.getStationName(trip.alightCode)} • Sisa $remainingStops stasiun ($remainingMins mnt) • Tiba ${train.stops[alightIdx].timeWib} WIB"
            }
            else -> {
                tvTripPosition.text = "Dalam perjalanan menuju ${repo.getStationName(trip.alightCode)}"
                pbTripProgress.progress = 500
                tvTripEta.text = "Estimasi tiba ${train.stops[alightIdx].timeWib} WIB"
            }
        }
    }

    private fun renderMapLineFilters() {
        mapLineFiltersContainer.removeAllViews()
        val dp = resources.displayMetrics.density
        val surfaceColor = ContextCompat.getColor(this, R.color.poros_surface)
        val borderColor = ContextCompat.getColor(this, R.color.poros_border)
        val inkSecondary = ContextCompat.getColor(this, R.color.poros_ink_secondary)

        for (line in KrlLine.entries) {
            val isSelected = line == mapLineFilter
            val chip = TextView(this).apply {
                text = line.shortName
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isSelected) Color.WHITE else inkSecondary)
                setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999f * dp
                    if (isSelected) setColor(line.colorInt()) else {
                        setColor(surfaceColor)
                        setStroke((1 * dp).toInt(), borderColor)
                    }
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * dp).toInt() }
                setOnClickListener {
                    mapLineFilter = line
                    renderMapLineFilters()
                    refreshLiveMapTrains()
                }
            }
            mapLineFiltersContainer.addView(chip)
        }
    }

    private fun refreshLiveMapTrains() {
        val live = repo.getAllLiveTrains(mapLineFilter)
        krlRouteMap.setLineFilter(mapLineFilter)
        krlRouteMap.setLiveTrains(live)
        krlRouteMap.setActiveTripTrainId(repo.getActiveTrip()?.trainId)

        // Highlight real station-by-station rail path for the active selected route
        val orderedStops: List<String> = if (selectedDest != ScheduleRepository.ANY_DEST) {
            val direct = repo.getDepartures(selectedOrigin, selectedDest, KrlLine.ALL, limit = 1).firstOrNull()
            if (direct != null) {
                val oIdx = direct.train.stops.indexOfFirst { it.stationCode == selectedOrigin }
                val dIdx = direct.train.stops.indexOfFirst { it.stationCode == selectedDest }
                if (oIdx >= 0 && dIdx > oIdx) {
                    direct.train.stops.subList(oIdx, dIdx + 1).map { it.stationCode }
                } else listOf(selectedOrigin, selectedDest)
            } else {
                val transit = repo.findSmartTransitRoutes(selectedOrigin, selectedDest, limit = 1).firstOrNull()
                if (transit != null) {
                    val l1 = transit.leg1.train.stops
                    val l2 = transit.leg2.train.stops
                    val o1 = l1.indexOfFirst { it.stationCode == selectedOrigin }.coerceAtLeast(0)
                    val h1 = l1.indexOfFirst { it.stationCode == transit.hubCode }.coerceAtLeast(o1)
                    val h2 = l2.indexOfFirst { it.stationCode == transit.hubCode }.coerceAtLeast(0)
                    val d2 = l2.indexOfFirst { it.stationCode == selectedDest }.coerceAtLeast(h2)
                    l1.subList(o1, h1 + 1).map { it.stationCode } + l2.subList(h2 + 1, d2 + 1).map { it.stationCode }
                } else {
                    listOf(selectedOrigin, selectedDest)
                }
            }
        } else {
            emptyList()
        }
        krlRouteMap.setHighlightedRouteStops(orderedStops)
        tvMapLiveCount.text = "${live.size} kereta live • Ketuk titik kereta / stasiun • Pinch zoom"
    }

    private fun renderSelectedLiveTrainCard(lt: LiveTrainPosition) {
        val pct = (lt.segmentProgress * 100).toInt()
        tvMapStationName.text = "KA ${lt.train.shortKaNumber()} • ${lt.train.line.displayName}"
        tvMapStationDesc.text =
            "Melintas ${lt.fromName} → ${lt.toName} ($pct%) • Tujuan ${repo.getStationName(lt.train.destCode)}"
        mapStationHubGuide.visibility = View.GONE

        mapStationDepartures.removeAllViews()
        val dp = resources.displayMetrics.density
        val cta = TextView(this).apply {
            text = "🚆 Lihat Detail & Lacak KA ${lt.train.shortKaNumber()}"
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.poros_banner_bg)
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            isClickable = true
            isFocusable = true
            setOnClickListener { showLiveTrainSheet(lt.train, lt.fromCode) }
        }
        mapStationDepartures.addView(cta)
    }

    private fun renderMapStationDepartures(stationCode: String) {
        val hubGuide = StationHubDirectory.getGuide(stationCode)
        if (hubGuide != null) {
            mapStationHubGuide.visibility = View.VISIBLE
            tvMapHubPlatforms.text = "Panduan Peron: ${hubGuide.platforms}"
            tvMapHubIntermodal.text = "Integrasi: ${hubGuide.intermodal.joinToString("  •  ")}"
        } else {
            mapStationHubGuide.visibility = View.GONE
        }

        mapStationDepartures.removeAllViews()
        val dp = resources.displayMetrics.density
        val next3 = repo.getDepartures(stationCode, null, KrlLine.ALL, limit = 3)
        if (next3.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Belum ada keberangkatan terdekat dari stasiun ini."
                textSize = 12f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            }
            mapStationDepartures.addView(empty)
            return
        }
        for (item in next3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.poros_input_bg)
                setPadding((10 * dp).toInt(), (7 * dp).toInt(), (10 * dp).toInt(), (7 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (6 * dp).toInt() }
                setOnClickListener { showDetailBottomSheet(item) }
            }
            val ka = TextView(this).apply {
                text = "KA ${item.train.shortKaNumber()}"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setBackgroundResource(badgeDrawableFor(item.train.line))
                setPadding((6 * dp).toInt(), (2 * dp).toInt(), (6 * dp).toInt(), (2 * dp).toInt())
            }
            val dest = TextView(this).apply {
                text = "→ ${item.destName} (${item.departureTimeWib})"
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (8 * dp).toInt()
                }
            }
            val cd = TextView(this).apply {
                text = item.countdownCompact()
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(urgencyColorFor(item))
            }
            row.addView(ka)
            row.addView(dest)
            row.addView(cd)
            mapStationDepartures.addView(row)
        }
    }

    private fun renderQuickStations() {
        quickStationsContainer.removeAllViews()
        val dp = resources.displayMetrics.density

        val label = TextView(this).apply {
            text = "Populer:"
            textSize = 13f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * dp).toInt() }
        }
        quickStationsContainer.addView(label)

        val quickCodes = listOf("MRI", "SUD", "THB", "BOO", "BKS", "CKR", "TLM", "KLDB", "RU")
        for (code in quickCodes) {
            val pill = TextView(this).apply {
                text = repo.getStationName(code)
                textSize = 13f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_secondary))
                setBackgroundResource(R.drawable.poros_chip_subtle_bg)
                setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * dp).toInt() }
                setOnClickListener {
                    selectedOrigin = code
                    selectedDest = ScheduleRepository.ANY_DEST
                    repo.setSelectedOrigin(code)
                    repo.setSelectedDest(selectedDest)
                    renderAll()
                }
            }
            quickStationsContainer.addView(pill)
        }
    }

    private fun renderLineFilters() {
        lineFiltersContainer.removeAllViews()
        val dp = resources.displayMetrics.density
        val surfaceColor = ContextCompat.getColor(this, R.color.poros_surface)
        val borderColor = ContextCompat.getColor(this, R.color.poros_border)
        val inkSecondary = ContextCompat.getColor(this, R.color.poros_ink_secondary)

        for (line in KrlLine.entries) {
            val isSelected = line == activeLine
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setPadding((12 * dp).toInt(), (7 * dp).toInt(), (12 * dp).toInt(), (7 * dp).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999f * dp
                    if (isSelected) {
                        setColor(line.colorInt())
                    } else {
                        setColor(surfaceColor)
                        setStroke((1 * dp).toInt(), borderColor)
                    }
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (8 * dp).toInt() }
            }

            if (!isSelected) {
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(line.colorInt())
                    }
                    layoutParams = LinearLayout.LayoutParams((8 * dp).toInt(), (8 * dp).toInt()).apply {
                        marginEnd = (6 * dp).toInt()
                    }
                }
                chip.addView(dot)
            }

            val tv = TextView(this).apply {
                text = line.displayName
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isSelected) Color.WHITE else inkSecondary)
            }
            chip.addView(tv)

            chip.setOnClickListener {
                activeLine = line
                renderLineFilters()
                renderDepartures()
            }
            lineFiltersContainer.addView(chip)
        }
    }

    private fun renderDepartures() {
        scheduleListContainer.removeAllViews()
        val items = repo.getDepartures(
            originCode = selectedOrigin,
            destCode = selectedDest,
            lineFilter = activeLine,
            limit = 25
        )

        val inflater = LayoutInflater.from(this)
        if (items.isEmpty()) {
            val transits = if (selectedDest != ScheduleRepository.ANY_DEST) {
                repo.findSmartTransitRoutes(selectedOrigin, selectedDest, limit = 5)
            } else {
                emptyList()
            }
            tvScheduleCount.text = transits.size.toString()
            if (transits.isNotEmpty()) {
                for (opt in transits) {
                    scheduleListContainer.addView(bindTransitCard(inflater, scheduleListContainer, opt))
                }
            } else {
                scheduleListContainer.addView(
                    createEmptyCard("Tidak ada kereta langsung untuk filter ini.\nCoba pilih 'Semua Tujuan' atau 'Semua' lintas.")
                )
            }
            return
        }

        tvScheduleCount.text = items.size.toString()
        for (item in items) {
            scheduleListContainer.addView(bindScheduleCard(inflater, scheduleListContainer, item))
        }
    }

    private fun bindTransitCard(
        inflater: LayoutInflater,
        parent: LinearLayout,
        opt: TransitRouteOption
    ): View {
        val card = inflater.inflate(R.layout.item_transit_card, parent, false)
        card.findViewById<TextView>(R.id.transit_total_duration).text = "Total ${opt.totalMinutes} mnt"

        val l1Ka = card.findViewById<TextView>(R.id.transit_leg1_ka)
        l1Ka.text = "KA ${opt.leg1.train.shortKaNumber()}"
        l1Ka.setBackgroundResource(badgeDrawableFor(opt.leg1.train.line))
        card.findViewById<TextView>(R.id.transit_leg1_text).text =
            "${opt.leg1.originName} ${opt.leg1.departureTimeWib} → ${opt.hubName} ${opt.arriveHubWib}"

        card.findViewById<TextView>(R.id.transit_hub_wait).text =
            "⇄ Transit di Stasiun ${opt.hubName} • Tunggu ${opt.waitMinutes} mnt"

        val l2Ka = card.findViewById<TextView>(R.id.transit_leg2_ka)
        l2Ka.text = "KA ${opt.leg2.train.shortKaNumber()}"
        l2Ka.setBackgroundResource(badgeDrawableFor(opt.leg2.train.line))
        val finalArr = opt.leg2.arrivalTimeWib ?: "--:--"
        card.findViewById<TextView>(R.id.transit_leg2_text).text =
            "${opt.hubName} ${opt.leg2.departureTimeWib} → ${repo.getStationName(selectedDest)} $finalArr"

        card.setOnClickListener { showDetailBottomSheet(opt.leg1) }
        return card
    }

    private fun renderJadwalTab() {
        val originName = repo.getStationName(selectedOrigin)
        tvJadwalSubtitle.text = "Stasiun $originName ($selectedOrigin) • ${repo.getSourceLabel()}"

        jadwalTimePills.removeAllViews()
        val dp = resources.displayMetrics.density
        val presets = listOf(
            "Sekarang" to null,
            "04:00" to 4 * 60,
            "05:00" to 5 * 60,
            "06:00" to 6 * 60,
            "07:00" to 7 * 60,
            "12:00" to 12 * 60,
            "16:00" to 16 * 60,
            "17:00" to 17 * 60,
            "18:00" to 18 * 60,
            "19:00" to 19 * 60,
            "20:00" to 20 * 60
        )

        val onPrimary = ContextCompat.getColor(this, R.color.poros_on_primary)
        val inkSecondary = ContextCompat.getColor(this, R.color.poros_ink_secondary)

        fun addTimePill(label: String, selected: Boolean, onClick: () -> Unit) {
            val pill = TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (selected) onPrimary else inkSecondary)
                setBackgroundResource(if (selected) R.drawable.poros_pill_active_bg else R.drawable.poros_pill_bg)
                setPadding((14 * dp).toInt(), (7 * dp).toInt(), (14 * dp).toInt(), (7 * dp).toInt())
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * dp).toInt() }
                setOnClickListener { onClick() }
            }
            jadwalTimePills.addView(pill)
        }

        for ((label, minVal) in presets) {
            addTimePill(label, jadwalJumpMinute == minVal) {
                jadwalJumpMinute = minVal
                renderJadwalTab()
            }
        }

        val isCustom = jadwalJumpMinute != null && presets.none { it.second == jadwalJumpMinute }
        val customLabel = if (isCustom) CommuteTimeResolver.formatHHmm(jadwalJumpMinute!!) else "Pilih Jam"
        addTimePill(customLabel, isCustom) {
            val now = CommuteTimeResolver.nowWib()
            TimePickerDialog(
                this,
                { _, h, m ->
                    jadwalJumpMinute = h * 60 + m
                    renderJadwalTab()
                },
                jadwalJumpMinute?.div(60) ?: now.hour,
                jadwalJumpMinute?.rem(60) ?: now.minute,
                true
            ).show()
        }

        allSchedulesContainer.removeAllViews()
        val items = repo.getDepartures(
            originCode = selectedOrigin,
            destCode = selectedDest,
            lineFilter = activeLine,
            fromMinuteOfDay = jadwalJumpMinute,
            limit = 40
        )

        if (items.isEmpty()) {
            allSchedulesContainer.addView(createEmptyCard("Tidak ada jadwal ditemukan untuk stasiun ini."))
            return
        }

        val inflater = LayoutInflater.from(this)
        for (item in items) {
            val row = if (isCompactJadwal) {
                bindCompactRow(inflater, allSchedulesContainer, item)
            } else {
                bindScheduleCard(inflater, allSchedulesContainer, item)
            }
            allSchedulesContainer.addView(row)
        }
    }

    private fun bindCompactRow(
        inflater: LayoutInflater,
        parent: LinearLayout,
        item: DepartureItem
    ): View {
        val row = inflater.inflate(R.layout.item_schedule_compact, parent, false)
        row.findViewById<View>(R.id.compact_line_bar).setBackgroundResource(barDrawableFor(item.train.line))
        row.findViewById<TextView>(R.id.compact_time).text = item.departureTimeWib
        val ka = row.findViewById<TextView>(R.id.compact_ka)
        ka.text = item.train.shortKaNumber()
        ka.setBackgroundResource(badgeDrawableFor(item.train.line))
        row.findViewById<TextView>(R.id.compact_dest).text = item.destName
        row.findViewById<TextView>(R.id.compact_platform).text = item.platform.replace("Peron ", "P")
        val cd = row.findViewById<TextView>(R.id.compact_cd)
        cd.text = item.countdownCompact()
        cd.setTextColor(urgencyColorFor(item))
        row.setOnClickListener { showDetailBottomSheet(item) }
        return row
    }

    private fun renderMapLegend() {
        mapLegendContainer.removeAllViews()
        val dp = resources.displayMetrics.density
        val lines = listOf(KrlLine.BOGOR, KrlLine.CIKARANG, KrlLine.RANGKAS, KrlLine.TANGERANG, KrlLine.PRIOK)

        var row: LinearLayout? = null
        lines.forEachIndexed { idx, line ->
            if (idx % 2 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = (8 * dp).toInt() }
                }
                mapLegendContainer.addView(row)
            }
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.poros_card_bg)
                setPadding((10 * dp).toInt(), (9 * dp).toInt(), (10 * dp).toInt(), (9 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx % 2 == 0) marginEnd = (8 * dp).toInt()
                }
            }
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(line.colorInt())
                }
                layoutParams = LinearLayout.LayoutParams((10 * dp).toInt(), (10 * dp).toInt()).apply {
                    marginEnd = (8 * dp).toInt()
                }
            }
            val tv = TextView(this).apply {
                text = line.displayName
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
            }
            item.addView(dot)
            item.addView(tv)
            row?.addView(item)
        }
    }

    private fun renderFavorites() {
        val widgetCode = repo.getWidgetStation()
        tvActiveWidgetStation.text = "Stasiun ${repo.getStationName(widgetCode)} ($widgetCode)"

        val pergi = repo.getPergiRoute()
        tvPergiRoute.text = "${repo.getStationName(pergi.originCode)} → ${repo.getStationName(pergi.destCode)}"

        val pulang = repo.getPulangRoute()
        tvPulangRoute.text = "${repo.getStationName(pulang.originCode)} → ${repo.getStationName(pulang.destCode)}"

        favoritesListContainer.removeAllViews()
        val favs = repo.getFavorites()
        if (favs.isEmpty()) {
            favoritesListContainer.addView(createEmptyCard("Belum ada rute favorit.\nSimpan rute dari halaman Beranda."))
            return
        }

        val inflater = LayoutInflater.from(this)
        favs.forEachIndexed { index, fav ->
            val card = inflater.inflate(R.layout.item_favorite_card, favoritesListContainer, false)
            val originName = repo.getStationName(fav.originCode)
            val destName = if (fav.destCode == ScheduleRepository.ANY_DEST) {
                "Semua Tujuan"
            } else {
                repo.getStationName(fav.destCode)
            }
            card.findViewById<TextView>(R.id.fav_route_title).text = "$originName → $destName"
            card.findViewById<TextView>(R.id.fav_route_sub).text =
                "Ketuk untuk lihat jadwal • ${fav.originCode}"
            card.findViewById<View>(R.id.fav_widget_badge).visibility =
                if (index < 2) View.VISIBLE else View.GONE

            val upBtn = card.findViewById<View>(R.id.fav_move_up)
            val downBtn = card.findViewById<View>(R.id.fav_move_down)
            upBtn.alpha = if (index == 0) 0.35f else 1f
            downBtn.alpha = if (index == favs.lastIndex) 0.35f else 1f
            upBtn.setOnClickListener {
                if (repo.moveFavorite(index, -1)) {
                    renderFavorites()
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                }
            }
            downBtn.setOnClickListener {
                if (repo.moveFavorite(index, +1)) {
                    renderFavorites()
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                }
            }

            card.findViewById<View>(R.id.fav_apply_area).setOnClickListener {
                selectedOrigin = fav.originCode
                selectedDest = fav.destCode
                repo.setSelectedOrigin(selectedOrigin)
                repo.setSelectedDest(selectedDest)
                switchTab(Tab.BERANDA)
                renderAll()
                Toast.makeText(this, "Rute diubah: $originName → $destName", Toast.LENGTH_SHORT).show()
            }

            card.findViewById<View>(R.id.fav_delete_btn).setOnClickListener {
                repo.removeFavorite(index)
                renderFavorites()
                KrlScheduleWidgetProvider.refreshAllWidgets(this)
                Toast.makeText(this, "Rute dihapus dari favorit", Toast.LENGTH_SHORT).show()
            }

            favoritesListContainer.addView(card)
        }
    }

    private fun bindScheduleCard(
        inflater: LayoutInflater,
        parent: LinearLayout,
        item: DepartureItem
    ): View {
        val card = inflater.inflate(R.layout.item_schedule_card, parent, false)
        card.findViewById<View>(R.id.card_line_bar).setBackgroundResource(barDrawableFor(item.train.line))

        val kaBadge = card.findViewById<TextView>(R.id.card_ka_badge)
        kaBadge.text = "KA ${item.train.shortKaNumber()}"
        kaBadge.setBackgroundResource(badgeDrawableFor(item.train.line))

        card.findViewById<TextView>(R.id.card_platform).text = item.platform
        card.findViewById<TextView>(R.id.card_destination).text = "Tujuan ${item.destName}"
        val travelInfo = item.travelSummary() ?: "${item.departureTimeWib} WIB"
        card.findViewById<TextView>(R.id.card_subtitle).text =
            "$travelInfo • ${item.train.relasi} • ${item.fare}"

        val cdTv = card.findViewById<TextView>(R.id.card_countdown)
        cdTv.text = item.countdownCompact()
        cdTv.setTextColor(urgencyColorFor(item))

        val statusTv = card.findViewById<TextView>(R.id.card_status)
        statusTv.text = item.statusLabel()
        statusTv.setTextColor(
            when {
                item.isLastTrainToday || item.urgency() == UrgencyLevel.CRITICAL ->
                    ContextCompat.getColor(this, R.color.poros_danger)
                item.urgency() == UrgencyLevel.HURRY ->
                    ContextCompat.getColor(this, R.color.poros_warning)
                else ->
                    ContextCompat.getColor(this, R.color.poros_success)
            }
        )

        val crowdTv = card.findViewById<TextView>(R.id.card_crowd_badge)
        when (item.crowd) {
            CrowdLevel.LANCAR -> {
                crowdTv.text = "● Lancar"
                crowdTv.setBackgroundResource(R.drawable.crowd_lancar_bg)
                crowdTv.setTextColor(ContextCompat.getColor(this, R.color.poros_success))
            }
            CrowdLevel.SEDANG -> {
                crowdTv.text = "● Sedang"
                crowdTv.setBackgroundResource(R.drawable.crowd_sedang_bg)
                crowdTv.setTextColor(ContextCompat.getColor(this, R.color.poros_warning))
            }
            CrowdLevel.PADAT -> {
                crowdTv.text = "● Padat"
                crowdTv.setBackgroundResource(R.drawable.crowd_padat_bg)
                crowdTv.setTextColor(ContextCompat.getColor(this, R.color.poros_danger))
            }
        }

        card.setOnClickListener { showDetailBottomSheet(item) }
        return card
    }

    private fun showDetailBottomSheet(item: DepartureItem) {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_train_detail, null)

        val lineBadge = view.findViewById<TextView>(R.id.sheet_line_badge)
        lineBadge.text = "${item.train.line.displayName} • KA ${item.train.id}"
        lineBadge.setBackgroundResource(pillDrawableFor(item.train.line))

        view.findViewById<TextView>(R.id.sheet_dest_title).text = "Tujuan ${item.destName}"
        view.findViewById<TextView>(R.id.sheet_meta_sub).text =
            "${item.platform} • ${item.train.relasi} • ${item.statusLabel()}"

        view.findViewById<TextView>(R.id.sheet_kpi_eta).text = item.countdownCompact()
        view.findViewById<TextView>(R.id.sheet_kpi_crowd).text = item.crowd.label
        view.findViewById<TextView>(R.id.sheet_kpi_fare).text = item.fare

        view.findViewById<View>(R.id.sheet_close_btn).setOnClickListener { sheet.dismiss() }

        view.findViewById<View>(R.id.sheet_btn_board_train).setOnClickListener {
            sheet.dismiss()
            showBoardTrainPicker(item.train, item.originStopIndex, item.originCode)
        }

        view.findViewById<View>(R.id.sheet_remind_5).setOnClickListener {
            requestReminder(item, 5)
            sheet.dismiss()
        }
        view.findViewById<View>(R.id.sheet_remind_10).setOnClickListener {
            requestReminder(item, 10)
            sheet.dismiss()
        }
        view.findViewById<View>(R.id.sheet_remind_15).setOnClickListener {
            requestReminder(item, 15)
            sheet.dismiss()
        }

        val stopsContainer = view.findViewById<LinearLayout>(R.id.sheet_stops_container)
        val dp = resources.displayMetrics.density
        val lineColor = item.train.line.colorInt()
        val inkPrimary = ContextCompat.getColor(this, R.color.poros_ink_primary)
        val inkMuted = ContextCompat.getColor(this, R.color.poros_ink_muted)
        val surfaceColor = ContextCompat.getColor(this, R.color.poros_surface)

        val remainingStops = item.train.stops.drop(item.originStopIndex)
        val livePos = repo.getLiveTrainPosition(item.train)
        val nowMin = CommuteTimeResolver.nowWib().let { it.hour * 60 + it.minute }

        remainingStops.forEachIndexed { idx, stop ->
            val absIdx = item.originStopIndex + idx
            val isPassed = livePos != null && absIdx < livePos.currentStopIndex
            val isLiveHere = livePos != null && absIdx == livePos.currentStopIndex
            val isCurrent = isLiveHere || (livePos == null && idx == 0)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                alpha = if (isPassed) 0.45f else 1f
                setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
            }

            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (isCurrent) lineColor else surfaceColor)
                    setStroke((3 * dp).toInt(), lineColor)
                }
                layoutParams = LinearLayout.LayoutParams((13 * dp).toInt(), (13 * dp).toInt()).apply {
                    marginEnd = (12 * dp).toInt()
                }
            }

            val nameCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val nameTv = TextView(this).apply {
                text = if (isPassed) "✓ ${stop.stationName}" else stop.stationName
                textSize = 15f
                setTypeface(null, if (isCurrent || idx == remainingStops.lastIndex) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (isCurrent) lineColor else inkPrimary)
            }
            nameCol.addView(nameTv)
            if (isLiveHere && livePos != null) {
                val pct = (livePos.segmentProgress * 100).toInt()
                val sub = TextView(this).apply {
                    text = "🚆 Sedang melintas menuju ${livePos.toName} ($pct%)"
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(lineColor)
                }
                nameCol.addView(sub)
            } else if (idx == 0 && !isPassed && stop.minuteOfDay >= nowMin) {
                val sub = TextView(this).apply {
                    text = "Stasiun keberangkatan Anda (${stop.stationCode})"
                    textSize = 11f
                    setTextColor(lineColor)
                }
                nameCol.addView(sub)
            }

            val timeTv = TextView(this).apply {
                text = "${stop.timeWib} WIB"
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (isCurrent) inkPrimary else inkMuted)
            }

            row.addView(dot)
            row.addView(nameCol)
            row.addView(timeTv)
            stopsContainer.addView(row)
        }

        sheet.setContentView(view)
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(Color.TRANSPARENT)
        sheet.show()
    }

    private fun showLiveTrainSheet(train: GapekaTrain, originCode: String) {
        val originIdx = train.stops.indexOfFirst { it.stationCode == originCode }.coerceAtLeast(0)
        val stop = train.stops[originIdx]
        val synthetic = DepartureItem(
            train = train,
            originCode = stop.stationCode,
            originName = stop.stationName,
            destCode = train.destCode,
            destName = repo.getStationName(train.destCode),
            departureTimeWib = stop.timeWib,
            departureMinuteOfDay = stop.minuteOfDay,
            arrivalTimeWib = train.stops.last().timeWib,
            travelMinutes = ((train.stops.last().minuteOfDay - stop.minuteOfDay) + 1440) % 1440,
            minutesUntil = 0,
            isTomorrow = false,
            isLastTrainToday = false,
            platform = "Live",
            crowd = CrowdLevel.SEDANG,
            fare = "Rp 3.000",
            nextSameDestMinutes = null,
            originStopIndex = originIdx
        )
        showDetailBottomSheet(synthetic)
    }

    private fun showBoardTrainPicker(train: GapekaTrain, originIdx: Int, originCode: String) {
        val upcomingStops = train.stops.drop(originIdx + 1)
        if (upcomingStops.isEmpty()) return

        val labels = upcomingStops.map { "${it.stationName} (Tiba ${it.timeWib} WIB)" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Pilih Stasiun Turun (KA ${train.shortKaNumber()})")
            .setItems(labels) { _, which ->
                val chosenStop = upcomingStops[which]
                val trip = ActiveTrip(
                    trainId = train.id,
                    lineId = train.line.id,
                    originCode = originCode,
                    alightCode = chosenStop.stationCode
                )
                repo.setActiveTrip(trip)
                renderActiveTripCard()
                LiveTripNotificationReceiver.showOrUpdate(this)

                // Schedule wake-up alarm 1 station before alighting if available
                val alightAbsIdx = originIdx + 1 + which
                val prevStop = train.stops.getOrNull(alightAbsIdx - 1)
                if (prevStop != null && alightAbsIdx - 1 > originIdx) {
                    val now = CommuteTimeResolver.nowWib()
                    val nowMin = now.hour * 60 + now.minute
                    val minsUntilPrev = ((prevStop.minuteOfDay - nowMin) + 1440) % 1440
                    if (minsUntilPrev in 1..240) {
                        withNotificationPermission {
                            TrainReminderReceiver.scheduleReminder(
                                context = this,
                                stationName = "Bersiap turun di ${chosenStop.stationName}",
                                destination = "1 stasiun lagi (melintas ${prevStop.stationName})",
                                trainId = train.shortKaNumber(),
                                timeWib = chosenStop.timeWib,
                                minutesUntilDeparture = minsUntilPrev + 1,
                                minutesBefore = 1
                            )
                        }
                    }
                }

                Toast.makeText(
                    this,
                    "Live Tracker aktif menuju ${chosenStop.stationName} (+ alarm 1 stasiun sebelum turun)",
                    Toast.LENGTH_LONG
                ).show()
                switchTab(Tab.BERANDA)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun withNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingNotificationAction = action
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    private fun requestReminder(item: DepartureItem, minutesBefore: Int) {
        withNotificationPermission {
            scheduleReminderNow(item, minutesBefore)
        }
    }

    private fun scheduleReminderNow(item: DepartureItem, minutesBefore: Int) {
        val ok = TrainReminderReceiver.scheduleReminder(
            context = this,
            stationName = item.originName,
            destination = item.destName,
            trainId = item.train.shortKaNumber(),
            timeWib = item.departureTimeWib,
            minutesUntilDeparture = item.minutesUntil,
            minutesBefore = minutesBefore
        )
        val msg = if (ok) {
            "Pengingat dipasang $minutesBefore mnt sebelum ${item.departureTimeWib} WIB"
        } else {
            "Waktu berangkat kurang dari $minutesBefore menit lagi"
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun showStationPickerDialog(
        title: String,
        includeAnyOption: Boolean,
        onSelected: (String) -> Unit
    ) {
        val allStations = repo.getAllStations()
        val dp = resources.displayMetrics.density
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * dp).toInt(), (12 * dp).toInt(), (16 * dp).toInt(), (8 * dp).toInt())
        }

        val searchInput = EditText(this).apply {
            hint = "Cari nama atau kode stasiun..."
            textSize = 14f
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            setBackgroundResource(R.drawable.poros_input_bg)
        }
        container.addView(searchInput)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (340 * dp).toInt()
            ).apply { topMargin = (10 * dp).toInt() }
        }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listLayout)
        container.addView(scroll)

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(container)
            .setNegativeButton("Batal", null)
            .create()

        fun populate(query: String) {
            listLayout.removeAllViews()
            val q = query.trim().lowercase()
            if (includeAnyOption && (q.isEmpty() || "semua tujuan".contains(q))) {
                val tv = TextView(this).apply {
                    text = "Semua Tujuan"
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_primary_ink))
                    setPadding((8 * dp).toInt(), (12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt())
                    setOnClickListener {
                        dialog.dismiss()
                        onSelected(ScheduleRepository.ANY_DEST)
                    }
                }
                listLayout.addView(tv)
            }
            for (st in allStations) {
                if (q.isNotEmpty() && !st.name.lowercase().contains(q) && !st.code.lowercase().contains(q)) {
                    continue
                }
                val tv = TextView(this).apply {
                    text = "${st.name} (${st.code})"
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                    setPadding((8 * dp).toInt(), (11 * dp).toInt(), (8 * dp).toInt(), (11 * dp).toInt())
                    setOnClickListener {
                        dialog.dismiss()
                        onSelected(st.code)
                    }
                }
                listLayout.addView(tv)
            }
        }

        populate("")
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                populate(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        dialog.show()
    }

    private fun showPinWidgetPicker() {
        val options = arrayOf(
            "Widget Kecil (2×2) • Fokus 1 Rute",
            "Widget Sedang (4×2) • 2 Rute Favorit",
            "Widget Besar (4×4) • Daftar Lengkap & Kepadatan"
        )
        AlertDialog.Builder(this)
            .setTitle("Pasang Widget ke Home Screen")
            .setItems(options) { _, which ->
                val cls = when (which) {
                    0 -> KrlWidgetSmallProvider::class.java
                    2 -> KrlWidgetLargeProvider::class.java
                    else -> KrlScheduleWidgetProvider::class.java
                }
                val manager = AppWidgetManager.getInstance(this)
                val provider = ComponentName(this, cls)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(provider, null, null)
                } else {
                    Toast.makeText(
                        this,
                        "Tekan lama Home Screen → Widget → pilih KRL Kita",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    private fun createEmptyCard(message: String): View {
        val dp = resources.displayMetrics.density
        return TextView(this).apply {
            text = message
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            setBackgroundResource(R.drawable.poros_card_bg)
            setPadding((16 * dp).toInt(), (24 * dp).toInt(), (16 * dp).toInt(), (24 * dp).toInt())
        }
    }

    private fun currentAppVersion(): String {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.8.0"
        }.getOrDefault("1.8.0")
    }

    private fun checkForAppUpdate() {
        btnCheckUpdate.isEnabled = false
        btnCheckUpdate.text = "Mengecek..."
        val installedVersion = currentAppVersion()

        uiScope.launch {
            val res = AppUpdateChecker.checkLatestRelease(installedVersion)
            btnCheckUpdate.isEnabled = true
            btnCheckUpdate.text = "Cek Update"

            res.onSuccess { info ->
                if (info.hasUpdate) {
                    val notesPreview = info.releaseNotes.take(360).ifBlank {
                        "Versi terbaru KRL Kita sudah tersedia di GitHub Releases."
                    }
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Update Tersedia: v${info.latestVersion}")
                        .setMessage("Versi terpasang: v$installedVersion\n\n$notesPreview")
                        .setPositiveButton("Download APK") { _, _ ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkDownloadUrl)))
                        }
                        .setNeutralButton("Buka GitHub") { _, _ ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                        }
                        .setNegativeButton("Nanti", null)
                        .show()
                } else {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Sudah Versi Terbaru")
                        .setMessage("KRL Kita v$installedVersion sudah merupakan rilis terbaru.")
                        .setPositiveButton("OK", null)
                        .setNeutralButton("Lihat Releases") { _, _ ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                        }
                        .show()
                }
            }.onFailure {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Cek Update di GitHub")
                    .setMessage("Tidak dapat memeriksa versi otomatis saat ini. Buka halaman GitHub Releases langsung?")
                    .setPositiveButton("Buka Releases") { _, _ ->
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.RELEASES_PAGE_URL)))
                    }
                    .setNegativeButton("Tutup", null)
                    .show()
            }
        }
    }

    private fun urgencyColorFor(item: DepartureItem): Int = when (item.urgency()) {
        UrgencyLevel.CRITICAL -> ContextCompat.getColor(this, R.color.poros_danger)
        UrgencyLevel.HURRY -> ContextCompat.getColor(this, R.color.poros_warning)
        else -> item.train.line.colorInt()
    }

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
}
