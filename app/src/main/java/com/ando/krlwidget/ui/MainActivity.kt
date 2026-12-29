package com.ando.krlwidget.ui

import android.Manifest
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
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.ActiveTrip
import com.ando.krlwidget.data.AppPalette
import com.ando.krlwidget.data.AppStrings
import com.ando.krlwidget.data.AppUpdateChecker
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.CrowdLevel
import com.ando.krlwidget.data.DepartureItem
import com.ando.krlwidget.data.GapekaTrain
import com.ando.krlwidget.data.KrlLine
import com.ando.krlwidget.data.LiveTrainPosition
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.data.StationHubDirectory
import com.ando.krlwidget.data.StationLocationHelper
import com.ando.krlwidget.data.TransitRouteOption
import com.ando.krlwidget.data.UrgencyLevel
import com.ando.krlwidget.widget.KrlScheduleWidgetProvider
import com.ando.krlwidget.widget.KrlWidgetLargeProvider
import com.ando.krlwidget.widget.KrlWidgetSlimProvider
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
    private var jadwalStationCode: String = "MRI"
    private var jadwalJumpMinute: Int? = null
    private var isCompactJadwal: Boolean = false
    private var mapSelectedCode: String = "MRI"
    private var mapLineFilter: KrlLine = KrlLine.ALL
    private var lang: String = AppStrings.LANG_ID

    private val uiJob = Job()
    private val uiScope = CoroutineScope(Dispatchers.Main + uiJob)
    private val tickerHandler = Handler(Looper.getMainLooper())
    private val clockFmt = DateTimeFormatter.ofPattern("HH:mm")
    private val secFmt = DateTimeFormatter.ofPattern(":ss")

    private lateinit var mainScroll: ScrollView
    private lateinit var tvGreeting: TextView
    private lateinit var tvLiveClock: TextView
    private lateinit var tvLiveSec: TextView
    private lateinit var tvLiveDate: TextView
    private lateinit var clockLiveDot: View
    private lateinit var miniRailClock: MiniRailClockView
    private lateinit var splashOverlay: View
    private lateinit var splashLogo: View
    private lateinit var splashGreeting: TextView
    private lateinit var activeTripCard: View
    private lateinit var tvTripBadge: TextView
    private lateinit var tvTripPosition: TextView
    private lateinit var trainPidsView: TrainPidsView
    private lateinit var tvTripEta: TextView
    private lateinit var tvOriginLabel: TextView
    private lateinit var tvDestLabel: TextView
    private lateinit var quickStationsContainer: LinearLayout
    private lateinit var lineFiltersContainer: LinearLayout
    private lateinit var tvScheduleCount: TextView
    private lateinit var scheduleListContainer: LinearLayout
    private lateinit var tvJadwalStationLabel: TextView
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
    private lateinit var favoritesListContainer: LinearLayout

    private lateinit var viewBeranda: View
    private lateinit var viewCariRute: View
    private lateinit var viewJadwal: View
    private lateinit var viewPeta: View
    private lateinit var viewFavorit: View

    private lateinit var heroNextTrainCard: View
    private lateinit var tvHeroModeBadge: TextView
    private lateinit var btnHeroFlip: TextView
    private lateinit var tvHeroKaBadge: TextView
    private lateinit var tvHeroRoute: TextView
    private lateinit var tvHeroSubtitle: TextView
    private lateinit var tvHeroRushInfo: TextView
    private lateinit var tvHeroCountdown: TextView
    private lateinit var tvHeroTapHint: TextView
    private lateinit var homeFavoritesSection: View
    private lateinit var homeFavoritesContainer: LinearLayout
    private var heroDeparture: DepartureItem? = null
    private var heroFlipOverride: Boolean = false

    private var pendingReminder: Pair<DepartureItem, Int>? = null
    private var pendingBoardTrip: Triple<GapekaTrain, Int, String>? = null
    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingBoard = pendingBoardTrip
        pendingBoardTrip = null
        if (pendingBoard != null) {
            showBoardTrainPicker(pendingBoard.first, pendingBoard.second, pendingBoard.third)
            return@registerForActivityResult
        }
        val pending = pendingReminder
        pendingReminder = null
        if (granted && pending != null) {
            scheduleReminderNow(pending.first, pending.second)
        } else if (!granted) {
            Toast.makeText(
                this,
                tr("Izin notifikasi diperlukan untuk pengingat kereta", "Notification permission is required for train reminders"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private var pendingLocationAction: (() -> Unit)? = null
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val action = pendingLocationAction
        pendingLocationAction = null
        if (granted && action != null) {
            action()
        } else if (!granted) {
            Toast.makeText(
                this,
                tr("Izin lokasi ditolak. Kamu tetap bisa memilih stasiun secara manual.", "Location permission denied. You can still pick stations manually."),
                Toast.LENGTH_SHORT
            ).show()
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
                renderHeroNextTrainCard()
                renderDepartures()
            }
            tickerHandler.postDelayed(this, 1000L)
        }
    }

    private enum class Tab { BERANDA, CARI_RUTE, JADWAL, PETA, FAVORIT }

    private fun tr(idText: String, enText: String): String = AppStrings.t(lang, idText, enText)

    override fun onCreate(savedInstanceState: Bundle?) {
        val savedPaletteId = getSharedPreferences("krl_gapeka_2026_prefs", MODE_PRIVATE)
            .getString("app_palette", AppPalette.SUICA_MOSS.id)
        setTheme(AppPalette.fromId(savedPaletteId).themeResId)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        applySystemBarInsets()
        repo = ScheduleRepository(this)
        lang = repo.getLanguage()
        selectedOrigin = repo.getSelectedOrigin()
        selectedDest = repo.getSelectedDest()
        jadwalStationCode = selectedOrigin

        bindViews()
        applySelectedPalette()
        setupListeners()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (activeTab == Tab.CARI_RUTE) {
                    switchTab(Tab.BERANDA)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
        applyLanguageStrings()
        renderQuickStations()
        renderLineFilters()
        renderMapLineFilters()
        renderMapLegend()
        renderAll()
        playWelcomeSplash(savedInstanceState == null)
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
        uiJob.cancel()
    }

    private fun applySystemBarInsets() {
        val root = findViewById<View>(R.id.app_root)
        val header = findViewById<View>(R.id.app_header)
        val bottomNavWrapper = findViewById<View>(R.id.bottom_nav_wrapper)
        val baseHeaderTop = header.paddingTop
        val baseNavBottom = bottomNavWrapper.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            header.setPadding(
                header.paddingLeft,
                baseHeaderTop + bars.top,
                header.paddingRight,
                header.paddingBottom
            )
            bottomNavWrapper.setPadding(
                bottomNavWrapper.paddingLeft,
                bottomNavWrapper.paddingTop,
                bottomNavWrapper.paddingRight,
                baseNavBottom + bars.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun bindViews() {
        mainScroll = findViewById(R.id.main_scroll)
        tvGreeting = findViewById(R.id.tv_greeting)
        tvLiveClock = findViewById(R.id.tv_live_clock)
        tvLiveSec = findViewById(R.id.tv_live_sec)
        tvLiveDate = findViewById(R.id.tv_live_date)
        clockLiveDot = findViewById(R.id.clock_live_dot)
        miniRailClock = findViewById(R.id.mini_rail_clock)
        splashOverlay = findViewById(R.id.splash_overlay)
        splashLogo = findViewById(R.id.splash_logo)
        splashGreeting = findViewById(R.id.splash_greeting)
        activeTripCard = findViewById(R.id.active_trip_card)
        tvTripBadge = findViewById(R.id.tv_trip_badge)
        tvTripPosition = findViewById(R.id.tv_trip_position)
        trainPidsView = findViewById(R.id.train_pids_view)
        tvTripEta = findViewById(R.id.tv_trip_eta)
        tvOriginLabel = findViewById(R.id.tv_origin_label)
        tvDestLabel = findViewById(R.id.tv_dest_label)
        quickStationsContainer = findViewById(R.id.quick_stations_container)
        lineFiltersContainer = findViewById(R.id.line_filters_container)
        tvScheduleCount = findViewById(R.id.tv_schedule_count)
        scheduleListContainer = findViewById(R.id.schedule_list_container)
        tvJadwalStationLabel = findViewById(R.id.tv_jadwal_station_label)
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
        favoritesListContainer = findViewById(R.id.favorites_list_container)

        viewBeranda = findViewById(R.id.view_beranda)
        viewCariRute = findViewById(R.id.view_cari_rute)
        viewJadwal = findViewById(R.id.view_jadwal)
        viewPeta = findViewById(R.id.view_peta)
        viewFavorit = findViewById(R.id.view_favorit)

        heroNextTrainCard = findViewById(R.id.hero_next_train_card)
        tvHeroModeBadge = findViewById(R.id.tv_hero_mode_badge)
        btnHeroFlip = findViewById(R.id.btn_hero_flip)
        tvHeroKaBadge = findViewById(R.id.tv_hero_ka_badge)
        tvHeroRoute = findViewById(R.id.tv_hero_route)
        tvHeroSubtitle = findViewById(R.id.tv_hero_subtitle)
        tvHeroRushInfo = findViewById(R.id.tv_hero_rush_info)
        tvHeroCountdown = findViewById(R.id.tv_hero_countdown)
        tvHeroTapHint = findViewById(R.id.tv_hero_tap_hint)
        homeFavoritesSection = findViewById(R.id.home_favorites_section)
        homeFavoritesContainer = findViewById(R.id.home_favorites_container)
    }

    private fun applyLanguageStrings() {
        updateClockAndGreeting()
        findViewById<TextView>(R.id.tv_menu_section_label).text = tr("MENU CEPAT", "QUICK MENU")
        findViewById<TextView>(R.id.tv_tile_cari_title).text = tr("Cari Rute", "Find Route")
        findViewById<TextView>(R.id.tv_tile_cari_sub).text = tr("Asal, tujuan & transit", "Origin, dest & transit")
        findViewById<TextView>(R.id.tv_tile_jadwal_title).text = tr("Jadwal Stasiun", "Station Timetable")
        findViewById<TextView>(R.id.tv_tile_jadwal_sub).text = tr("Tabel harian lengkap", "Full daily timetable")
        findViewById<TextView>(R.id.tv_tile_peta_title).text = tr("Peta Live", "Live Map")
        findViewById<TextView>(R.id.tv_tile_peta_sub).text = tr("Posisi kereta & hub", "Live trains & hubs")
        findViewById<TextView>(R.id.tv_tile_fav_title).text = tr("Rute Favorit", "Favorite Routes")
        findViewById<TextView>(R.id.tv_tile_fav_sub).text = tr("Akses cepat 1 ketuk", "1-tap quick access")
        findViewById<TextView>(R.id.tv_home_fav_header).text = tr("FAVORIT CEPAT", "QUICK FAVORITES")
        findViewById<TextView>(R.id.btn_home_fav_all).text = tr("Semua ›", "See all ›")
        findViewById<TextView>(R.id.tv_cari_rute_page_title).text = tr("Cari Rute", "Find Route")
        findViewById<TextView>(R.id.tv_search_label).text = tr("CARI RUTE", "FIND ROUTE")
        findViewById<TextView>(R.id.tv_save_fav_label).text = tr("Simpan", "Save")
        findViewById<TextView>(R.id.tv_departures_header).text = tr("Keberangkatan Terdekat", "Upcoming Departures")
        findViewById<TextView>(R.id.tv_jadwal_title).text = tr("JADWAL STASIUN HARI INI", "TODAY'S STATION TIMETABLE")
        findViewById<TextView>(R.id.tv_jadwal_change_btn).text = tr("Ganti", "Change")
        findViewById<TextView>(R.id.tv_map_title).text = tr("Peta Rute & Kereta Live", "Route Map & Live Trains")
        findViewById<TextView>(R.id.btn_map_open_station).text = tr("Set Stasiun Asal", "Set Origin")
        findViewById<TextView>(R.id.btn_map_set_dest).text = tr("Set Stasiun Tujuan", "Set Destination")
        findViewById<TextView>(R.id.tv_fav_title).text = tr("Rute Favorit", "Favorite Routes")
        findViewById<TextView>(R.id.tv_fav_subtitle).text =
            tr("2 rute teratas tampil otomatis di Widget 4×2", "Top 2 routes appear automatically on the 4×2 Widget")
        findViewById<TextView>(R.id.btn_stop_trip).text = tr("Selesai", "Stop")

        findViewById<TextView>(R.id.nav_beranda_text).text = tr("Beranda", "Home")
        findViewById<TextView>(R.id.nav_jadwal_text).text = tr("Jadwal", "Schedule")
        findViewById<TextView>(R.id.nav_peta_text).text = tr("Peta", "Map")
        findViewById<TextView>(R.id.nav_favorit_text).text = tr("Favorit", "Favorites")
        findViewById<TextView>(R.id.nav_settings_text).text = tr("Setelan", "Settings")
        btnHeroFlip.text = tr("⇄ Balik", "⇄ Flip")

        btnToggleCompactJadwal.text = if (isCompactJadwal) tr("Kartu", "Cards") else tr("Ringkas", "Compact")
    }

    private fun setupListeners() {
        miniRailClock.setOnClickListener { v ->
            performMicroHaptic(v)
            val trip = repo.getActiveTrip()
            if (trip != null) {
                val trTrain = repo.findTrainById(trip.trainId, trip.lineId)
                if (trTrain != null) {
                    showLiveTrainSheet(trTrain, trip.originCode)
                    return@setOnClickListener
                }
            }
            val dep = heroDeparture
            if (dep != null) {
                showDetailBottomSheet(dep)
            } else {
                switchTab(Tab.CARI_RUTE)
            }
        }

        findViewById<View>(R.id.btn_open_desk_board).setOnClickListener { v ->
            performMicroHaptic(v)
            showDeskDepartureBoard()
        }

        findViewById<View>(R.id.nav_settings).setOnClickListener { v ->
            performMicroHaptic(v)
            showSettingsBottomSheet()
        }

        btnHeroFlip.setOnClickListener { v ->
            performMicroHaptic(v)
            heroFlipOverride = !heroFlipOverride
            renderHeroNextTrainCard()
        }

        findViewById<View>(R.id.tile_menu_cari_rute).apply {
            attachPressScale(this)
            setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.CARI_RUTE) }
        }
        findViewById<View>(R.id.tile_menu_jadwal).apply {
            attachPressScale(this)
            setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.JADWAL) }
        }
        findViewById<View>(R.id.tile_menu_peta).apply {
            attachPressScale(this)
            setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.PETA) }
        }
        findViewById<View>(R.id.tile_menu_favorit).apply {
            attachPressScale(this)
            setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.FAVORIT) }
        }
        findViewById<View>(R.id.btn_home_fav_all).setOnClickListener { switchTab(Tab.FAVORIT) }
        findViewById<View>(R.id.btn_back_from_search).setOnClickListener { switchTab(Tab.BERANDA) }

        attachPressScale(heroNextTrainCard)
        heroNextTrainCard.setOnClickListener {
            val dep = heroDeparture
            if (dep != null) {
                showDetailBottomSheet(dep)
            } else {
                val state = repo.getWidget2x2State()
                selectedOrigin = state.route.originCode
                selectedDest = state.route.destCode
                repo.setSelectedOrigin(selectedOrigin)
                repo.setSelectedDest(selectedDest)
                switchTab(Tab.CARI_RUTE)
                renderAll()
            }
        }

        findViewById<View>(R.id.btn_select_origin).setOnClickListener {
            showStationPickerDialog(
                title = tr("Pilih Stasiun Asal", "Select Origin Station"),
                includeAnyOption = false
            ) { code ->
                selectedOrigin = code
                jadwalStationCode = code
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
                title = tr("Pilih Stasiun Tujuan", "Select Destination Station"),
                includeAnyOption = true
            ) { code ->
                selectedDest = code
                repo.setSelectedDest(code)
                renderAll()
            }
        }

        findViewById<View>(R.id.btn_jadwal_select_station).setOnClickListener {
            showStationPickerDialog(
                title = tr("Pilih Stasiun Jadwal", "Select Timetable Station"),
                includeAnyOption = false
            ) { code ->
                jadwalStationCode = code
                renderJadwalTab()
            }
        }

        findViewById<View>(R.id.btn_swap_stations).setOnClickListener { btn ->
            if (selectedDest == ScheduleRepository.ANY_DEST) {
                Toast.makeText(
                    this,
                    tr("Pilih stasiun tujuan dulu untuk menukar rute", "Select a destination station first to swap"),
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            performMicroHaptic(btn)
            btn.animate().rotationBy(180f).setDuration(220L).start()
            val tmp = selectedOrigin
            selectedOrigin = selectedDest
            selectedDest = tmp
            jadwalStationCode = selectedOrigin
            repo.setSelectedOrigin(selectedOrigin)
            repo.setSelectedDest(selectedDest)
            renderAll()
        }

        btnToggleCompactJadwal.setOnClickListener { v ->
            performMicroHaptic(v)
            isCompactJadwal = !isCompactJadwal
            btnToggleCompactJadwal.text = if (isCompactJadwal) tr("Kartu", "Cards") else tr("Ringkas", "Compact")
            styleCompactJadwalButton()
            renderJadwalTab()
        }

        findViewById<View>(R.id.btn_save_favorite).setOnClickListener {
            val added = repo.addFavorite(selectedOrigin, selectedDest)
            renderFavorites()
            KrlScheduleWidgetProvider.refreshAllWidgets(this)
            val msg = if (added) {
                tr("Rute disimpan ke Favorit", "Route saved to Favorites")
            } else {
                tr("Rute sudah ada di Favorit", "Route is already in Favorites")
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btn_stop_trip).setOnClickListener {
            repo.setActiveTrip(null)
            LiveTripNotificationReceiver.cancel(this)
            KrlScheduleWidgetProvider.refreshAllWidgets(this)
            renderActiveTripCard()
            Toast.makeText(this, tr("Pelacakan perjalanan dihentikan", "Trip tracking stopped"), Toast.LENGTH_SHORT).show()
        }

        activeTripCard.setOnClickListener {
            val trip = repo.getActiveTrip() ?: return@setOnClickListener
            val dep = repo.getDepartures(trip.originCode, trip.alightCode, limit = 20)
                .firstOrNull { it.train.id == trip.trainId }
            if (dep != null) {
                showDetailBottomSheet(dep)
            } else {
                val trTrain = repo.findTrainById(trip.trainId, trip.lineId)
                if (trTrain != null) showLiveTrainSheet(trTrain, trip.originCode)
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
            jadwalStationCode = mapSelectedCode
            if (selectedDest == selectedOrigin) selectedDest = ScheduleRepository.ANY_DEST
            repo.setSelectedOrigin(selectedOrigin)
            repo.setSelectedDest(selectedDest)
            switchTab(Tab.CARI_RUTE)
            renderAll()
        }

        findViewById<View>(R.id.btn_map_set_dest).setOnClickListener {
            if (mapSelectedCode == selectedOrigin) {
                Toast.makeText(
                    this,
                    tr("Stasiun tujuan sama dengan asal", "Destination cannot match origin"),
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            selectedDest = mapSelectedCode
            repo.setSelectedDest(selectedDest)
            switchTab(Tab.CARI_RUTE)
            renderAll()
        }

        findViewById<View>(R.id.nav_beranda).setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.BERANDA) }
        findViewById<View>(R.id.nav_jadwal).setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.JADWAL) }
        findViewById<View>(R.id.nav_peta).setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.PETA) }
        findViewById<View>(R.id.nav_favorit).setOnClickListener { v -> performMicroHaptic(v); switchTab(Tab.FAVORIT) }
    }

    private fun showSettingsBottomSheet() {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_settings, null)

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val btnId = view.findViewById<TextView>(R.id.btn_lang_id)
        val btnEn = view.findViewById<TextView>(R.id.btn_lang_en)
        val btnLight = view.findViewById<TextView>(R.id.btn_theme_light)
        val btnDark = view.findViewById<TextView>(R.id.btn_theme_dark)
        val btnPalMoss = view.findViewById<TextView>(R.id.btn_palette_moss)
        val btnPalCrimson = view.findViewById<TextView>(R.id.btn_palette_crimson)
        val btnPalPlum = view.findViewById<TextView>(R.id.btn_palette_plum)
        val btnPalMono = view.findViewById<TextView>(R.id.btn_palette_mono)
        val w44Value = view.findViewById<TextView>(R.id.settings_w44_value)
        val pergiValue = view.findViewById<TextView>(R.id.settings_pergi_value)
        val pulangValue = view.findViewById<TextView>(R.id.settings_pulang_value)
        val versionText = view.findViewById<TextView>(R.id.settings_version_text)
        val btnUpdate = view.findViewById<TextView>(R.id.settings_btn_check_update)

        fun styleSegment(active: TextView, inactive: TextView) {
            val pal = repo.getPalette()
            active.background = pal.buildAccentPillDrawable(isNight, dp(12).toFloat())
            active.setTextColor(ContextCompat.getColor(this, R.color.poros_on_primary))
            inactive.setBackgroundResource(R.drawable.poros_input_bg)
            inactive.setTextColor(ContextCompat.getColor(this, R.color.poros_ink_primary))
        }

        fun refreshPaletteButtons() {
            val current = repo.getPalette()
            val pairs = listOf(
                AppPalette.SUICA_MOSS to btnPalMoss,
                AppPalette.CRIMSON to btnPalCrimson,
                AppPalette.PLUM to btnPalPlum,
                AppPalette.MONO to btnPalMono
            )
            pairs.forEach { (pal, btn) ->
                val active = pal == current
                val swatch = if (isNight) pal.swatchDark else pal.swatchLight
                if (active) {
                    btn.background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(swatch)
                        cornerRadius = dp(12).toFloat()
                    }
                    btn.setTextColor(if (isNight) Color.parseColor("#111513") else Color.WHITE)
                } else {
                    btn.setBackgroundResource(R.drawable.poros_input_bg)
                    btn.setTextColor(swatch)
                }
            }
        }

        fun refreshSheetLabels() {
            view.findViewById<TextView>(R.id.settings_title).text = tr("Pengaturan", "Settings")
            view.findViewById<TextView>(R.id.settings_lang_label).text = tr("BAHASA / LANGUAGE", "LANGUAGE / BAHASA")
            view.findViewById<TextView>(R.id.settings_theme_label).text = tr("TEMA TAMPILAN", "APPEARANCE THEME")
            view.findViewById<TextView>(R.id.settings_palette_label).text = tr("PALET WARNA (APP & WIDGET)", "COLOR PALETTE (APP & WIDGETS)")
            btnLight.text = tr("Terang", "Light")
            btnDark.text = tr("Gelap", "Dark")
            view.findViewById<TextView>(R.id.settings_widget_label).text = tr("HOME SCREEN WIDGET", "HOME SCREEN WIDGETS")
            view.findViewById<TextView>(R.id.settings_pin_widget_text).text = tr("Pasang Widget ke Home Screen", "Pin Widget to Home Screen")
            view.findViewById<TextView>(R.id.settings_pin_widget_action).text = tr("Pasang ›", "Pin ›")
            view.findViewById<TextView>(R.id.settings_w44_title).text = tr("Stasiun Widget 4×4", "4×4 Widget Station")
            view.findViewById<TextView>(R.id.settings_w44_action).text = tr("Ubah", "Edit")
            view.findViewById<TextView>(R.id.settings_pergi_title).text = tr("Widget 2×2 • Pagi (01:00–12:59)", "2×2 Widget • Morning (01:00–12:59)")
            view.findViewById<TextView>(R.id.settings_pergi_action).text = tr("Ubah", "Edit")
            view.findViewById<TextView>(R.id.settings_pulang_title).text = tr("Widget 2×2 • Pulang (≥ 13:00)", "2×2 Widget • Evening (≥ 13:00)")
            view.findViewById<TextView>(R.id.settings_pulang_action).text = tr("Ubah", "Edit")
            view.findViewById<TextView>(R.id.settings_about_label).text = tr("APLIKASI & PEMBARUAN", "APP & UPDATES")
            versionText.text = "KRL Kita v${currentAppVersion()}"
            view.findViewById<TextView>(R.id.settings_dataset_text).text =
                tr("Jadwal GAPEKA 2026 • 100% Offline", "GAPEKA 2026 Timetable • 100% Offline")
            btnUpdate.text = tr("Cek Update", "Check Update")

            if (lang == AppStrings.LANG_EN) styleSegment(btnEn, btnId) else styleSegment(btnId, btnEn)
            if (isNight) styleSegment(btnDark, btnLight) else styleSegment(btnLight, btnDark)
            val accent = repo.getPalette().spec(isNight).accentInk
            view.findViewById<TextView>(R.id.settings_pin_widget_action).setTextColor(accent)
            view.findViewById<TextView>(R.id.settings_w44_action).setTextColor(accent)
            view.findViewById<TextView>(R.id.settings_pergi_action).setTextColor(accent)
            view.findViewById<TextView>(R.id.settings_pulang_action).setTextColor(accent)
            btnUpdate.background = repo.getPalette().buildAccentPillDrawable(isNight, dp(10).toFloat())
            btnUpdate.setTextColor(Color.WHITE)
            refreshPaletteButtons()

            val wCode = repo.getWidgetStation()
            w44Value.text = "${repo.getStationName(wCode)} ($wCode)"
            val pergi = repo.getPergiRoute()
            pergiValue.text = "${repo.getStationName(pergi.originCode)} → ${repo.getStationName(pergi.destCode)}"
            val pulang = repo.getPulangRoute()
            pulangValue.text = "${repo.getStationName(pulang.originCode)} → ${repo.getStationName(pulang.destCode)}"
        }

        refreshSheetLabels()

        view.findViewById<View>(R.id.settings_close_btn).setOnClickListener { sheet.dismiss() }

        btnId.setOnClickListener {
            lang = AppStrings.LANG_ID
            repo.setLanguage(lang)
            applyLanguageStrings()
            renderQuickStations()
            renderLineFilters()
            renderMapLineFilters()
            renderAll()
            refreshSheetLabels()
        }

        btnEn.setOnClickListener {
            lang = AppStrings.LANG_EN
            repo.setLanguage(lang)
            applyLanguageStrings()
            renderQuickStations()
            renderLineFilters()
            renderMapLineFilters()
            renderAll()
            refreshSheetLabels()
        }

        btnLight.setOnClickListener {
            repo.setThemeMode(AppCompatDelegate.MODE_NIGHT_NO)
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            sheet.dismiss()
        }

        btnDark.setOnClickListener {
            repo.setThemeMode(AppCompatDelegate.MODE_NIGHT_YES)
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            sheet.dismiss()
        }

        fun selectPalette(pal: AppPalette) {
            performMicroHaptic(view)
            if (repo.getPalette() == pal) return
            showModernDialog(
                title = tr("Terapkan Tema ${pal.label}?", "Apply ${pal.label} Theme?"),
                message = tr(
                    "Pilih 'Tema + Logo' untuk ikut mengganti warna logo KRL Kita di Home Screen (aplikasi akan dimuat ulang sebentar), atau 'Warna Saja' untuk perubahan instan tanpa menutup aplikasi.",
                    "Choose 'Theme + Icon' to also update the KRL Kita icon on your Home Screen (app will restart briefly), or 'Colors Only' for an instant switch without restarting."
                ),
                badgeIconRes = R.drawable.ic_palette,
                previewPalette = pal,
                primaryText = tr("Tema + Logo", "Theme + Icon"),
                onPrimary = {
                    repo.setPalette(pal)
                    AppPalette.syncLauncherIcon(this, pal)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    sheet.dismiss()
                    recreate()
                },
                secondaryText = tr("Warna Saja (Instan)", "Colors Only (Instant)"),
                onSecondary = {
                    repo.setPalette(pal)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    sheet.dismiss()
                    recreate()
                },
                cancelText = tr("Batal", "Cancel")
            )
        }
        btnPalMoss.setOnClickListener { selectPalette(AppPalette.SUICA_MOSS) }
        btnPalCrimson.setOnClickListener { selectPalette(AppPalette.CRIMSON) }
        btnPalPlum.setOnClickListener { selectPalette(AppPalette.PLUM) }
        btnPalMono.setOnClickListener { selectPalette(AppPalette.MONO) }

        view.findViewById<View>(R.id.settings_row_pin_widget).setOnClickListener {
            sheet.dismiss()
            showPinWidgetPicker()
        }

        view.findViewById<View>(R.id.settings_row_widget_station).setOnClickListener {
            showStationPickerDialog(
                title = tr("Pilih Stasiun Widget 4×4", "Select 4×4 Widget Station"),
                includeAnyOption = false
            ) { code ->
                repo.setWidgetStation(code)
                KrlScheduleWidgetProvider.refreshAllWidgets(this)
                refreshSheetLabels()
                Toast.makeText(
                    this,
                    tr("Widget diperbarui ke ${repo.getStationName(code)}", "Widget updated to ${repo.getStationName(code)}"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        view.findViewById<View>(R.id.settings_row_pergi).setOnClickListener {
            showStationPickerDialog(
                title = tr("Rute Pagi — Stasiun Asal", "Morning Route — Origin"),
                includeAnyOption = false
            ) { origin ->
                showStationPickerDialog(
                    title = tr("Rute Pagi — Stasiun Tujuan", "Morning Route — Destination"),
                    includeAnyOption = false
                ) { dest ->
                    repo.setPergiRoute(origin, dest)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    renderHeroNextTrainCard()
                    refreshSheetLabels()
                }
            }
        }

        view.findViewById<View>(R.id.settings_row_pulang).setOnClickListener {
            showStationPickerDialog(
                title = tr("Rute Pulang — Stasiun Asal", "Evening Route — Origin"),
                includeAnyOption = false
            ) { origin ->
                showStationPickerDialog(
                    title = tr("Rute Pulang — Stasiun Tujuan", "Evening Route — Destination"),
                    includeAnyOption = false
                ) { dest ->
                    repo.setPulangRoute(origin, dest)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                    renderHeroNextTrainCard()
                    refreshSheetLabels()
                }
            }
        }

        btnUpdate.setOnClickListener {
            checkForAppUpdate(btnUpdate)
        }

        sheet.setContentView(view)
        sheet.setOnShowListener {
            runCatching {
                sheet.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
                sheet.behavior.skipCollapsed = true
                sheet.behavior.isDraggable = false
            }
        }
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(Color.TRANSPARENT)
        sheet.show()
    }

    private fun updateClockAndGreeting() {
        val now = CommuteTimeResolver.nowWib()
        tvLiveClock.text = now.format(clockFmt)
        tvLiveSec.text = now.format(secFmt)
        tvGreeting.text = AppStrings.greeting(lang, now)
        val locale = if (AppStrings.isEn(lang)) java.util.Locale.ENGLISH else java.util.Locale("id", "ID")
        val dateFmt = DateTimeFormatter.ofPattern("EEE, dd MMM", locale)
        tvLiveDate.text = "${now.format(dateFmt)} • WIB"
        // Gentle 1Hz live dot pulse
        clockLiveDot.alpha = if (now.second % 2 == 0) 1.0f else 0.42f

        // Smoothly glide mini KRL along header track scrubber:
        // If Active Trip ("Sedang di Kereta") is running, reflect live user journey progress;
        // otherwise reflect 20-minute approach countdown to Hero Card's next train.
        val activeTrip = repo.getActiveTrip()
        val activeTrain = activeTrip?.let { repo.findTrainById(it.trainId, it.lineId) }
        val trackProgress = if (activeTrip != null && activeTrain != null) {
            val oIdx = activeTrain.stops.indexOfFirst { it.stationCode == activeTrip.originCode }.coerceAtLeast(0)
            val aIdx = activeTrain.stops.indexOfFirst { it.stationCode == activeTrip.alightCode }
                .takeIf { it > oIdx } ?: activeTrain.stops.lastIndex
            val nowSec = now.hour * 3600 + now.minute * 60 + now.second
            val startSec = activeTrain.stops[oIdx].minuteOfDay * 60
            var endSec = activeTrain.stops[aIdx].minuteOfDay * 60
            if (endSec < startSec) endSec += 86400
            val span = (endSec - startSec).coerceAtLeast(60).toFloat()
            ((nowSec - startSec) / span).coerceIn(0.06f, 0.96f)
        } else {
            val dep = heroDeparture
            if (dep != null && !dep.isTomorrow) {
                val nowSec = now.hour * 3600 + now.minute * 60 + now.second
                var depSec = dep.departureMinuteOfDay * 60
                if (depSec < nowSec) depSec += 86400
                val remSec = (depSec - nowSec).coerceAtLeast(0).toFloat()
                val windowSec = 20f * 60f
                (1f - (remSec / windowSec)).coerceIn(0.06f, 0.96f)
            } else {
                0.08f + (now.second / 60f) * 0.84f
            }
        }
        miniRailClock.setTrainProgress(trackProgress)
    }

    private fun playWelcomeSplash(animate: Boolean) {
        if (!animate) {
            splashOverlay.visibility = View.GONE
            return
        }
        val now = CommuteTimeResolver.nowWib()
        val greet = AppStrings.greeting(lang, now).removeSuffix(",")
        splashGreeting.text = "$greet • GAPEKA 2026"
        (splashLogo as? ImageView)?.setImageResource(repo.getPalette().launcherIconRes)
        splashOverlay.visibility = View.VISIBLE
        splashOverlay.alpha = 1f
        splashLogo.scaleX = 0.86f
        splashLogo.scaleY = 0.86f
        splashLogo.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(260L)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .start()
        splashOverlay.postDelayed({
            if (!isFinishing && !isDestroyed) {
                splashOverlay.animate()
                    .alpha(0f)
                    .setDuration(240L)
                    .withEndAction { splashOverlay.visibility = View.GONE }
                    .start()
            }
        }, 620L)
    }

    private fun performMicroHaptic(view: View) {
        runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    private fun switchTab(tab: Tab) {
        val prevTab = activeTab
        activeTab = tab

        val views = mapOf(
            Tab.BERANDA to viewBeranda,
            Tab.CARI_RUTE to viewCariRute,
            Tab.JADWAL to viewJadwal,
            Tab.PETA to viewPeta,
            Tab.FAVORIT to viewFavorit
        )
        views.forEach { (t, v) ->
            v.animate().cancel()
            if (t == tab) {
                v.visibility = View.VISIBLE
            } else {
                v.visibility = View.GONE
                v.alpha = 1f
                v.translationX = 0f
                v.translationY = 0f
            }
        }

        if (prevTab != tab) {
            val incoming = views[tab]
            if (incoming != null) {
                val (startX, startY, duration) = when {
                    prevTab == Tab.BERANDA && tab == Tab.CARI_RUTE -> Triple(dp(28).toFloat(), 0f, 220L)
                    prevTab == Tab.CARI_RUTE && tab == Tab.BERANDA -> Triple(-dp(24).toFloat(), 0f, 200L)
                    else -> Triple(0f, dp(12).toFloat(), 180L)
                }
                incoming.alpha = 0f
                incoming.translationX = startX
                incoming.translationY = startY
                incoming.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .translationY(0f)
                    .setDuration(duration)
                    .setInterpolator(DecelerateInterpolator(1.6f))
                    .start()
            }
        }

        val activeColor = repo.getPalette().spec(AppPalette.isNightMode(this)).accentInk
        val mutedColor = ContextCompat.getColor(this, R.color.poros_ink_muted)

        fun styleNav(iconId: Int, textId: Int, selected: Boolean, animatePop: Boolean) {
            val icon = findViewById<ImageView>(iconId)
            val label = findViewById<TextView>(textId)
            icon.setColorFilter(if (selected) activeColor else mutedColor)
            label.setTextColor(if (selected) activeColor else mutedColor)
            label.setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            if (selected && animatePop) {
                icon.animate().cancel()
                icon.scaleX = 0.88f
                icon.scaleY = 0.88f
                icon.animate()
                    .scaleX(1.1f)
                    .scaleY(1.1f)
                    .setDuration(110L)
                    .withEndAction {
                        icon.animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
                    }
                    .start()
            }
        }

        val changed = prevTab != tab
        styleNav(R.id.nav_beranda_icon, R.id.nav_beranda_text, tab == Tab.BERANDA || tab == Tab.CARI_RUTE, changed && prevTab != Tab.BERANDA && prevTab != Tab.CARI_RUTE)
        styleNav(R.id.nav_jadwal_icon, R.id.nav_jadwal_text, tab == Tab.JADWAL, changed)
        styleNav(R.id.nav_peta_icon, R.id.nav_peta_text, tab == Tab.PETA, changed)
        styleNav(R.id.nav_favorit_icon, R.id.nav_favorit_text, tab == Tab.FAVORIT, changed)

        mainScroll.scrollTo(0, 0)
        if (tab == Tab.BERANDA) {
            renderHeroNextTrainCard()
            renderHomeFavoritesPreview()
        }
        if (tab == Tab.CARI_RUTE) renderDepartures()
        if (tab == Tab.JADWAL) renderJadwalTab()
        if (tab == Tab.PETA) {
            refreshLiveMapTrains()
            renderMapStationDepartures(mapSelectedCode)
        }
        if (tab == Tab.FAVORIT) renderFavorites()
    }

    private fun attachPressScale(target: View) {
        target.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(85L).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                }
            }
            false
        }
    }

    private fun renderAll() {
        tvOriginLabel.text = "${repo.getStationName(selectedOrigin)} ($selectedOrigin)"
        tvDestLabel.text = if (selectedDest == ScheduleRepository.ANY_DEST) {
            tr("Semua Tujuan", "All Destinations")
        } else {
            "${repo.getStationName(selectedDest)} ($selectedDest)"
        }
        renderActiveTripCard()
        renderHeroNextTrainCard()
        renderHomeFavoritesPreview()
        renderDepartures()
        renderJadwalTab()
        renderFavorites()
        if (activeTab == Tab.PETA) {
            refreshLiveMapTrains()
            renderMapStationDepartures(mapSelectedCode)
        }
    }

    private fun renderHeroNextTrainCard() {
        val now = CommuteTimeResolver.nowWib()
        val basePulang = repo.isPulangTime(now)
        val showPulang = if (heroFlipOverride) !basePulang else basePulang
        val route = if (showPulang) repo.getPulangRoute() else repo.getPergiRoute()
        val upcoming = repo.getDepartures(
            originCode = route.originCode,
            destCode = route.destCode,
            lineFilter = KrlLine.ALL,
            fromMinuteOfDay = null,
            now = now,
            limit = 4
        )
        val dep = upcoming.firstOrNull()
        heroDeparture = dep

        val originName = repo.getStationName(route.originCode)
        val targetDestName = when {
            route.destCode != ScheduleRepository.ANY_DEST -> repo.getStationName(route.destCode)
            dep != null -> dep.destName
            else -> tr("Semua Tujuan", "All Destinations")
        }

        tvHeroModeBadge.text = if (showPulang) {
            tr("● RUTE PULANG", "● EVENING COMMUTE")
        } else {
            tr("● RUTE PAGI", "● MORNING COMMUTE")
        }
        tvHeroRoute.text = "$originName → $targetDestName"

        // Rush Hour & Headway indicator
        val isWeekend = CommuteTimeResolver.isWeekend(now)
        val isRushHour = !isWeekend && (
            now.hour in 6..8 ||
                (now.hour == 16 && now.minute >= 30) ||
                now.hour in 17..19
            )
        val headwayMin = if (upcoming.size >= 2) {
            val diff = ((upcoming[1].departureMinuteOfDay - upcoming[0].departureMinuteOfDay) + 1440) % 1440
            diff.takeIf { it in 1..120 }
        } else null
        val rushLabel = if (isRushHour) tr("Jam Sibuk", "Rush Hour") else tr("Lancar", "Off-Peak")
        tvHeroRushInfo.text = if (headwayMin != null) {
            tr("$rushLabel • Kereta tiap ~$headwayMin mnt", "$rushLabel • Every ~$headwayMin min")
        } else {
            rushLabel
        }
        tvHeroRushInfo.setTextColor(
            ContextCompat.getColor(
                this,
                if (isRushHour) R.color.poros_warning else R.color.poros_ink_muted
            )
        )

        if (dep != null) {
            tvHeroKaBadge.visibility = View.VISIBLE
            tvHeroKaBadge.text = "KA ${dep.train.shortKaNumber()}"
            tvHeroKaBadge.setBackgroundResource(badgeDrawableFor(dep.train.line))

            val crowdText = when (dep.crowd) {
                CrowdLevel.LANCAR -> tr("Lancar", "Light")
                CrowdLevel.SEDANG -> tr("Sedang", "Moderate")
                CrowdLevel.PADAT -> tr("Padat", "Crowded")
            }
            val nextInfo = upcoming.getOrNull(1)?.departureTimeWib?.let {
                tr(" • Berikutnya $it", " • Next $it")
            } ?: ""
            tvHeroSubtitle.text = tr(
                "Berangkat ${dep.departureTimeWib} WIB • Peron ${dep.platform} • $crowdText$nextInfo",
                "Departs ${dep.departureTimeWib} WIB • Platform ${dep.platform} • $crowdText$nextInfo"
            )
            tvHeroCountdown.text = when {
                dep.minutesUntil <= 0 -> tr("Berangkat sekarang", "Departing now")
                dep.minutesUntil < 60 -> tr("${dep.minutesUntil} mnt lagi", "in ${dep.minutesUntil} min")
                else -> {
                    val h = dep.minutesUntil / 60
                    val m = dep.minutesUntil % 60
                    if (m == 0) tr("$h jam lagi", "in $h hr") else tr("$h j $m m lagi", "in ${h}h ${m}m")
                }
            }
            tvHeroTapHint.text = tr("Detail kereta ›", "Train details ›")
        } else {
            tvHeroKaBadge.visibility = View.GONE
            tvHeroSubtitle.text = tr(
                "Belum ada keberangkatan langsung tersisa hari ini",
                "No remaining direct departures today"
            )
            tvHeroCountdown.text = tr("Lihat rute lain", "Browse routes")
            tvHeroTapHint.text = tr("Cari Rute ›", "Find Route ›")
        }
    }

    private fun renderHomeFavoritesPreview() {
        homeFavoritesContainer.removeAllViews()
        val favs = repo.getFavorites().take(2)
        if (favs.isEmpty()) {
            homeFavoritesSection.visibility = View.GONE
            return
        }
        homeFavoritesSection.visibility = View.VISIBLE

        favs.forEach { fav ->
            val originName = repo.getStationName(fav.originCode)
            val destName = if (fav.destCode == ScheduleRepository.ANY_DEST) {
                tr("Semua Tujuan", "All Destinations")
            } else {
                repo.getStationName(fav.destCode)
            }
            val nextDep = repo.getDepartures(fav.originCode, fav.destCode, limit = 1).firstOrNull()

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.poros_card_bg)
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = dp(8)
                layoutParams = lp
                setPadding(dp(14), dp(12), dp(14), dp(12))
                isClickable = true
                isFocusable = true
            }

            val leftCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            leftCol.addView(TextView(this).apply {
                text = "$originName → $destName"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                maxLines = 1
            })
            leftCol.addView(TextView(this).apply {
                text = if (nextDep != null) {
                    tr(
                        "KA ${nextDep.train.shortKaNumber()} • ${nextDep.departureTimeWib} WIB",
                        "KA ${nextDep.train.shortKaNumber()} • ${nextDep.departureTimeWib} WIB"
                    )
                } else {
                    tr("Ketuk untuk cek jadwal", "Tap to view schedule")
                }
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                textSize = 12f
            })
            row.addView(leftCol)

            row.addView(TextView(this).apply {
                text = if (nextDep != null) {
                    if (nextDep.minutesUntil <= 0) tr("Sekarang", "Now")
                    else tr("${nextDep.minutesUntil} mnt", "${nextDep.minutesUntil} min")
                } else {
                    "›"
                }
                setTextColor(repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk)
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
            })

            row.setOnClickListener {
                selectedOrigin = fav.originCode
                jadwalStationCode = fav.originCode
                selectedDest = fav.destCode
                repo.setSelectedOrigin(selectedOrigin)
                repo.setSelectedDest(selectedDest)
                switchTab(Tab.CARI_RUTE)
                renderAll()
            }
            homeFavoritesContainer.addView(row)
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
        tvTripBadge.text =
            "● ${tr("SEDANG DI KERETA", "ON THE TRAIN")} • KA ${train.shortKaNumber()} (${train.line.shortName})"

        val alightName = repo.getStationName(trip.alightCode)
        val alightTime = train.stops[alightIdx].timeWib

        // Build compact 4-5 stop PIDS window (prev -> next -> upcoming -> alight)
        fun buildPidsWindow(anchorIdx: Int): Pair<List<PidsStop>, Int> {
            val routeStops = train.stops.subList(originIdx, alightIdx + 1)
            val relAnchor = (anchorIdx - originIdx).coerceIn(0, routeStops.lastIndex)
            if (routeStops.size <= 5) {
                val list = routeStops.mapIndexed { idx, s ->
                    PidsStop(s.stationCode, s.stationName, s.timeWib, idx == routeStops.lastIndex)
                }
                return list to relAnchor
            }
            val indices = linkedSetOf<Int>()
            indices.add(relAnchor)
            if (relAnchor + 1 <= routeStops.lastIndex) indices.add(relAnchor + 1)
            if (relAnchor + 2 <= routeStops.lastIndex) indices.add(relAnchor + 2)
            if (relAnchor + 3 <= routeStops.lastIndex && indices.size < 4) indices.add(relAnchor + 3)
            indices.add(routeStops.lastIndex)
            val sorted = indices.sorted()
            val mapped = sorted.map { idx ->
                val s = routeStops[idx]
                PidsStop(s.stationCode, s.stationName, s.timeWib, idx == routeStops.lastIndex)
            }
            val mappedAnchor = sorted.indexOf(relAnchor).coerceAtLeast(0)
            return mapped to mappedAnchor
        }

        val lineColor = train.line.colorInt()
        when {
            nowSec < startSec -> {
                val minsToBoard = ((startSec - nowSec) + 59) / 60
                tvTripPosition.text = tr(
                    "Menunggu naik di ${repo.getStationName(trip.originCode)} ($minsToBoard mnt)",
                    "Boarding at ${repo.getStationName(trip.originCode)} in $minsToBoard min"
                )
                val (pidsStops, _) = buildPidsWindow(originIdx)
                trainPidsView.updatePids(pidsStops, 0, 0f, lineColor, tickCount, isBoarding = true)
                tvTripEta.text = tr("Turun di $alightName • Tiba $alightTime WIB", "Alight at $alightName • ETA $alightTime WIB")
            }
            nowSec >= endSec -> {
                tvTripPosition.text = tr("Sudah tiba di $alightName!", "Arrived at $alightName!")
                val (pidsStops, _) = buildPidsWindow((alightIdx - 1).coerceAtLeast(originIdx))
                trainPidsView.updatePids(pidsStops, pidsStops.lastIndex, 1f, lineColor, tickCount, isArrived = true)
                tvTripEta.text = tr("Perjalanan selesai • Ketuk Selesai untuk menutup", "Trip completed • Tap Stop to dismiss")
            }
            livePos != null -> {
                tvTripPosition.text = tr("Berikutnya: ${livePos.toName}", "Next Station: ${livePos.toName}")
                val (pidsStops, anchorInWindow) = buildPidsWindow(livePos.currentStopIndex)
                trainPidsView.updatePids(
                    stops = pidsStops,
                    activeFromIdx = anchorInWindow,
                    segmentProgress = livePos.segmentProgress,
                    lineColor = lineColor,
                    pulseStep = tickCount
                )
                val remStops = (alightIdx - livePos.currentStopIndex).coerceAtLeast(1)
                val remMins = ((endSec - nowSec) + 59) / 60
                tvTripEta.text = tr(
                    "Turun $alightName • Sisa $remStops stasiun ($remMins mnt) • Tiba $alightTime WIB",
                    "Alight $alightName • $remStops stops left ($remMins min) • ETA $alightTime WIB"
                )
            }
            else -> {
                tvTripPosition.text = tr("Menuju $alightName", "En route to $alightName")
                val (pidsStops, _) = buildPidsWindow(originIdx)
                trainPidsView.updatePids(pidsStops, 0, 0.5f, lineColor, tickCount)
                tvTripEta.text = tr("Estimasi tiba $alightTime WIB", "Estimated arrival $alightTime WIB")
            }
        }
    }

    private fun renderQuickStations() {
        quickStationsContainer.removeAllViews()
        val dp = resources.displayMetrics.density

        val label = TextView(this).apply {
            text = tr("Populer:", "Popular:")
            textSize = 12f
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
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_secondary))
                setBackgroundResource(R.drawable.poros_input_bg)
                setPadding((11 * dp).toInt(), (6 * dp).toInt(), (11 * dp).toInt(), (6 * dp).toInt())
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = (6 * dp).toInt() }
                setOnClickListener {
                    selectedOrigin = code
                    jadwalStationCode = code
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
        val surfaceColor = ContextCompat.getColor(this, R.color.poros_elevated)
        val borderColor = ContextCompat.getColor(this, R.color.poros_input_border)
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

            val labelText = if (line == KrlLine.ALL) tr("Semua", "All") else line.displayName
            val tv = TextView(this).apply {
                text = labelText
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
                    createEmptyCard(
                        tr(
                            "Tidak ada kereta langsung untuk filter ini.\nCoba pilih 'Semua Tujuan' atau lintas 'Semua'.",
                            "No direct trains match this filter.\nTry selecting 'All Destinations' or 'All' lines."
                        )
                    )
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
        card.findViewById<TextView>(R.id.transit_total_duration).text =
            tr("Total ${opt.totalMinutes} mnt", "Total ${opt.totalMinutes} min")

        val l1Ka = card.findViewById<TextView>(R.id.transit_leg1_ka)
        l1Ka.text = "KA ${opt.leg1.train.shortKaNumber()}"
        l1Ka.setBackgroundResource(badgeDrawableFor(opt.leg1.train.line))
        card.findViewById<TextView>(R.id.transit_leg1_text).text =
            "${opt.leg1.originName} ${opt.leg1.departureTimeWib} → ${opt.hubName} ${opt.arriveHubWib}"

        card.findViewById<TextView>(R.id.transit_hub_wait).text = tr(
            "⇄ Transit di Stasiun ${opt.hubName} • Tunggu ${opt.waitMinutes} mnt",
            "⇄ Transfer at ${opt.hubName} Station • Wait ${opt.waitMinutes} min"
        )

        val l2Ka = card.findViewById<TextView>(R.id.transit_leg2_ka)
        l2Ka.text = "KA ${opt.leg2.train.shortKaNumber()}"
        l2Ka.setBackgroundResource(badgeDrawableFor(opt.leg2.train.line))
        val finalArr = opt.leg2.arrivalTimeWib ?: "--:--"
        card.findViewById<TextView>(R.id.transit_leg2_text).text =
            "${opt.hubName} ${opt.leg2.departureTimeWib} → ${repo.getStationName(selectedDest)} $finalArr"

        card.setOnClickListener { showDetailBottomSheet(opt.leg1) }
        return card
    }

    /**
     * Independent full-station timetable tab (never inherits broken cross-corridor filters from Home).
     */
    private fun renderJadwalTab() {
        val stName = repo.getStationName(jadwalStationCode)
        tvJadwalStationLabel.text = tr("Stasiun $stName ($jadwalStationCode)", "$stName Station ($jadwalStationCode)")

        jadwalTimePills.removeAllViews()
        val dp = resources.displayMetrics.density
        val presets = listOf(
            tr("Sekarang", "Now") to null,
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
        val pal = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)

        fun addTimePill(label: String, selected: Boolean, onClick: () -> Unit) {
            val pill = TextView(this).apply {
                text = label
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (selected) onPrimary else inkSecondary)
                if (selected) {
                    background = pal.buildAccentPillDrawable(isDark, 18 * dp)
                } else {
                    setBackgroundResource(R.drawable.poros_input_bg)
                }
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
        val customLabel = if (isCustom) {
            CommuteTimeResolver.formatHHmm(jadwalJumpMinute!!)
        } else {
            tr("Pilih Jam", "Pick Time")
        }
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
        // Query ALL departures for jadwalStationCode regardless of Home's cross-corridor filter
        val items = repo.getDepartures(
            originCode = jadwalStationCode,
            destCode = null,
            lineFilter = KrlLine.ALL,
            fromMinuteOfDay = jadwalJumpMinute,
            limit = 50
        )

        val timeDesc = jadwalJumpMinute?.let { tr("mulai ${CommuteTimeResolver.formatHHmm(it)} WIB", "from ${CommuteTimeResolver.formatHHmm(it)} WIB") }
            ?: tr("berikutnya hari ini", "upcoming today")
        tvJadwalSubtitle.text = tr(
            "${items.size} keberangkatan $timeDesc • $stName",
            "${items.size} departures $timeDesc • $stName"
        )

        if (items.isEmpty()) {
            allSchedulesContainer.addView(
                createEmptyCard(tr("Tidak ada jadwal untuk stasiun ini.", "No timetable found for this station."))
            )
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
        cd.text = formatCountdown(item)
        cd.setTextColor(urgencyColorFor(item))
        row.setOnClickListener { showDetailBottomSheet(item) }
        return row
    }

    private fun renderMapLineFilters() {
        mapLineFiltersContainer.removeAllViews()
        val dp = resources.displayMetrics.density
        val surfaceColor = ContextCompat.getColor(this, R.color.poros_surface)
        val borderColor = ContextCompat.getColor(this, R.color.poros_input_border)
        val inkSecondary = ContextCompat.getColor(this, R.color.poros_ink_secondary)

        for (line in KrlLine.entries) {
            val isSelected = line == mapLineFilter
            val chip = TextView(this).apply {
                text = if (line == KrlLine.ALL) tr("Semua", "All") else line.shortName
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isSelected) Color.WHITE else inkSecondary)
                setPadding((12 * dp).toInt(), (7 * dp).toInt(), (12 * dp).toInt(), (7 * dp).toInt())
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
        tvMapLiveCount.text = tr(
            "${live.size} kereta live • Ketuk titik kereta / stasiun • Pinch zoom",
            "${live.size} live trains • Tap train / station • Pinch to zoom"
        )
    }

    private fun renderSelectedLiveTrainCard(lt: LiveTrainPosition) {
        val pct = (lt.segmentProgress * 100).toInt()
        tvMapStationName.text = "KA ${lt.train.shortKaNumber()} • ${lt.train.line.displayName}"
        tvMapStationDesc.text = tr(
            "Melintas ${lt.fromName} → ${lt.toName} ($pct%) • Tujuan ${repo.getStationName(lt.train.destCode)}",
            "Between ${lt.fromName} → ${lt.toName} ($pct%) • To ${repo.getStationName(lt.train.destCode)}"
        )
        mapStationHubGuide.visibility = View.GONE

        mapStationDepartures.removeAllViews()
        val dp = resources.displayMetrics.density

        // Preview remaining upcoming stops + arrival WIB times directly in the bottom map panel
        val remainingStops = lt.train.stops.drop(lt.currentStopIndex + 1)
        if (remainingStops.isNotEmpty()) {
            mapStationDepartures.addView(TextView(this).apply {
                text = tr(
                    "SISA PERHENTIAN (${remainingStops.size} STASIUN)",
                    "UPCOMING STOPS (${remainingStops.size} STATIONS)"
                )
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                setPadding(0, (4 * dp).toInt(), 0, (6 * dp).toInt())
            })
            val previewList = remainingStops.take(5)
            for ((idx, stop) in previewList.withIndex()) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
                }
                row.addView(TextView(this).apply {
                    text = if (idx == 0) "● ${stop.stationName}" else "○ ${stop.stationName}"
                    textSize = 13f
                    setTypeface(null, if (idx == 0) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(
                        ContextCompat.getColor(
                            this@MainActivity,
                            if (idx == 0) R.color.poros_ink_primary else R.color.poros_ink_secondary
                        )
                    )
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                row.addView(TextView(this).apply {
                    text = "${stop.timeWib} WIB"
                    textSize = 12f
                    setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                    setTextColor(repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk)
                })
                mapStationDepartures.addView(row)
            }
            if (remainingStops.size > 5) {
                val lastStop = remainingStops.last()
                mapStationDepartures.addView(TextView(this).apply {
                    text = tr(
                        "+${remainingStops.size - 5} stasiun lagi hingga ${lastStop.stationName} (${lastStop.timeWib} WIB)",
                        "+${remainingStops.size - 5} more stops to ${lastStop.stationName} (${lastStop.timeWib} WIB)"
                    )
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                    setPadding(0, (2 * dp).toInt(), 0, (8 * dp).toInt())
                })
            } else {
                mapStationDepartures.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(1, (8 * dp).toInt())
                })
            }
        }

        val cta = TextView(this).apply {
            text = tr(
                "🚆 Lihat Detail & Lacak KA ${lt.train.shortKaNumber()}",
                "🚆 View Details & Track KA ${lt.train.shortKaNumber()}"
            )
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = repo.getPalette().buildBannerDrawable(AppPalette.isNightMode(this@MainActivity), 14 * dp)
            setPadding((12 * dp).toInt(), (11 * dp).toInt(), (12 * dp).toInt(), (11 * dp).toInt())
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
            tvMapHubPlatforms.text = tr("Panduan Peron: ${hubGuide.platforms}", "Platforms: ${hubGuide.platforms}")
            tvMapHubIntermodal.text = tr(
                "Integrasi: ${hubGuide.intermodal.joinToString("  •  ")}",
                "Connections: ${hubGuide.intermodal.joinToString("  •  ")}"
            )
        } else {
            mapStationHubGuide.visibility = View.GONE
        }

        mapStationDepartures.removeAllViews()
        val dp = resources.displayMetrics.density
        val next3 = repo.getDepartures(stationCode, null, KrlLine.ALL, limit = 3)
        if (next3.isEmpty()) {
            val empty = TextView(this).apply {
                text = tr("Belum ada keberangkatan terdekat.", "No upcoming departures.")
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
                setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt())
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
                text = formatCountdown(item)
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
        favoritesListContainer.removeAllViews()
        val favs = repo.getFavorites()
        if (favs.isEmpty()) {
            favoritesListContainer.addView(
                createEmptyCard(
                    tr(
                        "Belum ada rute favorit.\nSimpan rute dari halaman Beranda.",
                        "No favorite routes yet.\nSave a route from the Home tab."
                    )
                )
            )
            return
        }

        val inflater = LayoutInflater.from(this)
        favs.forEachIndexed { index, fav ->
            val card = inflater.inflate(R.layout.item_favorite_card, favoritesListContainer, false)
            val originName = repo.getStationName(fav.originCode)
            val destName = if (fav.destCode == ScheduleRepository.ANY_DEST) {
                tr("Semua Tujuan", "All Destinations")
            } else {
                repo.getStationName(fav.destCode)
            }
            card.findViewById<TextView>(R.id.fav_route_title).text = "$originName → $destName"
            card.findViewById<TextView>(R.id.fav_route_sub).text =
                tr("Ketuk untuk lihat jadwal • ${fav.originCode}", "Tap to view departures • ${fav.originCode}")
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
                jadwalStationCode = fav.originCode
                selectedDest = fav.destCode
                repo.setSelectedOrigin(selectedOrigin)
                repo.setSelectedDest(selectedDest)
                switchTab(Tab.CARI_RUTE)
                renderAll()
            }

            card.findViewById<View>(R.id.fav_delete_btn).setOnClickListener {
                repo.removeFavorite(index)
                renderFavorites()
                KrlScheduleWidgetProvider.refreshAllWidgets(this)
                Toast.makeText(this, tr("Rute dihapus dari favorit", "Route removed from Favorites"), Toast.LENGTH_SHORT).show()
            }

            favoritesListContainer.addView(card)
        }
    }

    /**
     * Ultra-clean 2-line departure card (tap to open full Detail Bottom Sheet).
     */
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

        card.findViewById<TextView>(R.id.card_destination).text =
            tr("Tujuan ${item.destName}", "To ${item.destName}")

        val cdTv = card.findViewById<TextView>(R.id.card_countdown)
        cdTv.text = formatCountdown(item)
        cdTv.setTextColor(urgencyColorFor(item))

        val peronLabel = if (AppStrings.isEn(lang)) item.platform.replace("Peron", "Platform") else item.platform
        card.findViewById<TextView>(R.id.card_subtitle).text = "${item.departureTimeWib} WIB • $peronLabel"

        val statusTv = card.findViewById<TextView>(R.id.card_status)
        if (item.isLastTrainToday) {
            statusTv.text = tr("KA Terakhir", "Last Train")
            statusTv.setTextColor(ContextCompat.getColor(this, R.color.poros_danger))
        } else if (item.arrivalTimeWib != null) {
            statusTv.text = tr("Tiba ${item.arrivalTimeWib}", "Arr ${item.arrivalTimeWib}")
            statusTv.setTextColor(ContextCompat.getColor(this, R.color.poros_ink_secondary))
        } else {
            statusTv.text = ""
        }

        card.setOnClickListener { showDetailBottomSheet(item) }
        return card
    }

    private fun formatCountdown(item: DepartureItem): String = when {
        item.isTomorrow -> tr("Besok", "Tomorrow")
        item.minutesUntil <= 0 -> tr("Sekarang", "Now")
        item.minutesUntil < 60 -> "${item.minutesUntil} ${tr("mnt", "min")}"
        else -> {
            val h = item.minutesUntil / 60
            val m = item.minutesUntil % 60
            if (AppStrings.isEn(lang)) {
                if (m == 0) "${h}h" else "${h}h ${m}m"
            } else {
                if (m == 0) "${h} jam" else "${h}j ${m}m"
            }
        }
    }

    private fun showDetailBottomSheet(item: DepartureItem) {
        val sheet = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.sheet_train_detail, null)

        val lineBadge = view.findViewById<TextView>(R.id.sheet_line_badge)
        lineBadge.text = "${item.train.line.displayName} • KA ${item.train.id}"
        lineBadge.setBackgroundResource(pillDrawableFor(item.train.line))

        view.findViewById<TextView>(R.id.sheet_dest_title).text =
            tr("Tujuan ${item.destName}", "To ${item.destName}")
        val peronLabel = if (AppStrings.isEn(lang)) item.platform.replace("Peron", "Platform") else item.platform
        view.findViewById<TextView>(R.id.sheet_meta_sub).text =
            "$peronLabel • ${item.train.relasi} • ${item.statusLabel()}"

        view.findViewById<TextView>(R.id.sheet_kpi_eta).text = formatCountdown(item)
        view.findViewById<TextView>(R.id.sheet_kpi_crowd).text = when (item.crowd) {
            CrowdLevel.LANCAR -> tr("Lancar", "Light")
            CrowdLevel.SEDANG -> tr("Sedang", "Moderate")
            CrowdLevel.PADAT -> tr("Padat", "Crowded")
        }
        view.findViewById<TextView>(R.id.sheet_kpi_fare).text = item.fare

        view.findViewById<View>(R.id.sheet_close_btn).setOnClickListener { sheet.dismiss() }

        val pal = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        val accentInk = pal.spec(isDark).accentInk

        val boardBtn = view.findViewById<TextView>(R.id.sheet_btn_board_train)
        boardBtn.text = tr("🚆 Saya Naik Kereta Ini (Live Tracker)", "🚆 Board This Train (Live Tracker)")
        boardBtn.background = pal.buildBannerDrawable(isDark, dp(14).toFloat())
        boardBtn.setOnClickListener {
            sheet.dismiss()
            requestBoardTrainWithNotificationCheck(item.train, item.originStopIndex, item.originCode)
        }

        val r5 = view.findViewById<TextView>(R.id.sheet_remind_5)
        val r10 = view.findViewById<TextView>(R.id.sheet_remind_10)
        val r15 = view.findViewById<TextView>(R.id.sheet_remind_15)
        r5.setTextColor(accentInk)
        r10.setTextColor(accentInk)
        r15.setTextColor(accentInk)
        r5.setOnClickListener {
            requestReminder(item, 5)
            sheet.dismiss()
        }
        r10.setOnClickListener {
            requestReminder(item, 10)
            sheet.dismiss()
        }
        r15.setOnClickListener {
            requestReminder(item, 15)
            sheet.dismiss()
        }

        // Prevent BottomSheetBehavior from stealing scroll inside the stops list
        val stopsScroll = view.findViewById<View>(R.id.sheet_stops_scroll)
        stopsScroll.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.parent?.requestDisallowInterceptTouchEvent(false)
            }
            false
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
                    text = tr("🚆 Sedang melintas menuju ${livePos.toName} ($pct%)", "🚆 Approaching ${livePos.toName} ($pct%)")
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(lineColor)
                }
                nameCol.addView(sub)
            } else if (idx == 0 && !isPassed && stop.minuteOfDay >= nowMin) {
                val sub = TextView(this).apply {
                    text = tr("Stasiun keberangkatan Anda (${stop.stationCode})", "Your boarding station (${stop.stationCode})")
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
        sheet.setOnShowListener {
            runCatching {
                sheet.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
                sheet.behavior.skipCollapsed = true
                sheet.behavior.isDraggable = false
            }
        }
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

    private fun requestBoardTrainWithNotificationCheck(train: GapekaTrain, originIdx: Int, originCode: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                showModernDialog(
                    title = tr("Aktifkan Notifikasi Perjalanan?", "Enable Trip Notifications?"),
                    message = tr(
                        "Izinkan notifikasi agar KRL Kita bisa menampilkan progress perjalanan di Lock Screen dan membangunkanmu dengan alarm getar kuat 1 stasiun sebelum stasiun turun.",
                        "Allow notifications so KRL Kita can show live progress on your Lock Screen and wake you with a strong vibration alarm 1 stop before alighting."
                    ),
                    badgeIconRes = R.drawable.ic_train,
                    primaryText = tr("Izinkan Notifikasi", "Allow Notifications"),
                    onPrimary = {
                        pendingBoardTrip = Triple(train, originIdx, originCode)
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    secondaryText = tr("Lanjut Tanpa Notifikasi", "Continue Without Notifications"),
                    onSecondary = {
                        showBoardTrainPicker(train, originIdx, originCode)
                    },
                    cancelText = tr("Batal", "Cancel")
                )
                return
            }
        }
        showBoardTrainPicker(train, originIdx, originCode)
    }

    private fun showBoardTrainPicker(train: GapekaTrain, originIdx: Int, originCode: String) {
        val upcomingStops = train.stops.drop(originIdx + 1)
        if (upcomingStops.isEmpty()) return

        val dp = resources.displayMetrics.density
        val listWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (300 * dp).toInt()
            )
            addView(listWrap)
        }

        val dialog = buildModernCustomDialog(
            title = tr("Pilih Stasiun Turun", "Select Alighting Station"),
            subtitle = "KA ${train.shortKaNumber()} • ${train.line.displayName}",
            badgeIconRes = R.drawable.ic_train,
            bodyView = scroll,
            cancelText = tr("Batal", "Cancel")
        )

        upcomingStops.forEachIndexed { which, chosenStop ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.poros_input_bg)
                setPadding((12 * dp).toInt(), (11 * dp).toInt(), (12 * dp).toInt(), (11 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (7 * dp).toInt() }
                isClickable = true
                isFocusable = true
            }
            row.addView(TextView(this).apply {
                text = chosenStop.stationName
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "${tr("Tiba", "Arr")} ${chosenStop.timeWib} WIB"
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk)
            })
            row.setOnClickListener {
                performMicroHaptic(it)
                dialog.dismiss()
                val trip = ActiveTrip(
                    trainId = train.id,
                    lineId = train.line.id,
                    originCode = originCode,
                    alightCode = chosenStop.stationCode
                )
                repo.setActiveTrip(trip)
                renderActiveTripCard()
                LiveTripNotificationReceiver.showOrUpdate(this)
                KrlScheduleWidgetProvider.refreshAllWidgets(this)

                val alightAbsIdx = originIdx + 1 + which
                val prevStop = train.stops.getOrNull(alightAbsIdx - 1)
                val now = CommuteTimeResolver.nowWib()
                val nowMin = now.hour * 60 + now.minute
                if (prevStop != null && alightAbsIdx - 1 > originIdx) {
                    val minsUntilPrev = ((prevStop.minuteOfDay - nowMin) + 1440) % 1440
                    if (minsUntilPrev in 1..240) {
                        TrainReminderReceiver.scheduleWakeAlightAlarm(
                            context = this,
                            alightStationName = chosenStop.stationName,
                            subtitle = tr(
                                "1 stasiun lagi (melintas ${prevStop.stationName}) • Tiba ${chosenStop.timeWib} WIB",
                                "1 stop left (passing ${prevStop.stationName}) • Arr ${chosenStop.timeWib} WIB"
                            ),
                            trainId = train.shortKaNumber(),
                            triggerInMinutes = minsUntilPrev
                        )
                    }
                } else {
                    // 1-stop trip: wake 2 minutes before arrival
                    val minsUntilArrive = ((chosenStop.minuteOfDay - nowMin) + 1440) % 1440
                    val triggerIn = (minsUntilArrive - 2).coerceAtLeast(1)
                    if (minsUntilArrive in 1..60) {
                        TrainReminderReceiver.scheduleWakeAlightAlarm(
                            context = this,
                            alightStationName = chosenStop.stationName,
                            subtitle = tr(
                                "Sebentar lagi tiba di ${chosenStop.stationName} (${chosenStop.timeWib} WIB)",
                                "Arriving soon at ${chosenStop.stationName} (${chosenStop.timeWib} WIB)"
                            ),
                            trainId = train.shortKaNumber(),
                            triggerInMinutes = triggerIn
                        )
                    }
                }

                Toast.makeText(
                    this,
                    tr(
                        "Live Tracker aktif menuju ${chosenStop.stationName} (+ alarm 1 stasiun sebelum turun)",
                        "Live Tracker active to ${chosenStop.stationName} (+ 1-stop wake alarm)"
                    ),
                    Toast.LENGTH_LONG
                ).show()
                switchTab(Tab.BERANDA)
            }
            listWrap.addView(row)
        }
        dialog.show()
    }

    private fun requestReminder(item: DepartureItem, minutesBefore: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminder = item to minutesBefore
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        scheduleReminderNow(item, minutesBefore)
    }

    private fun scheduleReminderNow(item: DepartureItem, minutesBefore: Int) {
        val ok = TrainReminderReceiver.scheduleReminder(
            context = this,
            stationName = item.originName,
            destination = item.destName,
            trainId = item.train.shortKaNumber(),
            timeWib = item.departureTimeWib,
            minutesUntilDeparture = item.minutesUntil,
            minutesBefore = minutesBefore,
            originCode = item.originCode,
            destCode = selectedDest,
            departureMinuteOfDay = item.departureMinuteOfDay
        )
        val msg = if (ok) {
            tr(
                "Pengingat dipasang $minutesBefore mnt sebelum ${item.departureTimeWib} WIB",
                "Reminder set $minutesBefore min before ${item.departureTimeWib} WIB"
            )
        } else {
            tr(
                "Waktu berangkat kurang dari $minutesBefore menit lagi",
                "Departure is less than $minutesBefore minutes away"
            )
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
            hint = tr("Cari nama atau kode stasiun...", "Search station name or code...")
            textSize = 14f
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            setBackgroundResource(R.drawable.poros_input_bg)
        }
        container.addView(searchInput)

        val nearbyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * dp).toInt() }
        }

        val btnNearest = TextView(this).apply {
            text = tr("📍 Cari Stasiun Terdekat (Izin Sekali)", "📍 Find Nearest Station (Ask Each Time)")
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            val accent = repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk
            setTextColor(accent)
            background = repo.getPalette().buildSoftChipDrawable(AppPalette.isNightMode(this@MainActivity), 12 * dp)
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * dp).toInt() }
        }
        container.addView(btnNearest)
        container.addView(nearbyContainer)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (310 * dp).toInt()
            ).apply { topMargin = (10 * dp).toInt() }
        }
        val listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listLayout)
        container.addView(scroll)

        val dialog = buildModernCustomDialog(
            title = title,
            subtitle = tr("84 Stasiun Commuter Line Jabodetabek", "84 Jabodetabek Commuter Line Stations"),
            badgeIconRes = R.drawable.ic_search,
            bodyView = container,
            cancelText = tr("Batal", "Cancel")
        )

        fun detectNearestNow() {
            val loc = StationLocationHelper.getOneShotLocation(this)
            if (loc == null) {
                Toast.makeText(
                    this,
                    tr("Lokasi belum tersedia. Pastikan GPS / Layanan Lokasi aktif.", "Location unavailable. Please enable GPS / Location Services."),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            val nearest = StationLocationHelper.findNearestStations(loc.latitude, loc.longitude, repo, limit = 3)
            nearbyContainer.removeAllViews()
            nearbyContainer.visibility = View.VISIBLE
            nearbyContainer.addView(TextView(this).apply {
                text = tr("STASIUN TERDEKAT", "NEAREST STATIONS")
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                setPadding((4 * dp).toInt(), 0, (4 * dp).toInt(), (4 * dp).toInt())
            })
            for (st in nearest) {
                val distLabel = String.format(java.util.Locale.US, "%.1f km", st.distanceKm)
                nearbyContainer.addView(TextView(this).apply {
                    text = "${st.name} (${st.code}) • $distLabel"
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk)
                    setBackgroundResource(R.drawable.poros_input_bg)
                    setPadding((10 * dp).toInt(), (9 * dp).toInt(), (10 * dp).toInt(), (9 * dp).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = (6 * dp).toInt() }
                    setOnClickListener {
                        dialog.dismiss()
                        onSelected(st.code)
                    }
                })
            }
        }

        // Always ask explicit user confirmation every single time before reading location
        btnNearest.setOnClickListener {
            showModernDialog(
                title = tr("Izin Lokasi Sekali Pakai", "One-Time Location Access"),
                message = tr(
                    "KRL Kita hanya membaca lokasi sekali sekarang untuk mencari 3 stasiun KRL terdekat. Tidak ada pelacakan lokasi di latar belakang.",
                    "KRL Kita will read your location once right now to find the 3 nearest KRL stations. No background location tracking is ever used."
                ),
                badgeIconRes = R.drawable.ic_location,
                primaryText = tr("Izinkan Sekali", "Allow Once"),
                onPrimary = {
                    val hasCoarse = ContextCompat.checkSelfPermission(
                        this, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasFine = ContextCompat.checkSelfPermission(
                        this, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCoarse || hasFine) {
                        detectNearestNow()
                    } else {
                        pendingLocationAction = { detectNearestNow() }
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                },
                cancelText = tr("Batal", "Cancel")
            )
        }

        fun populate(query: String) {
            listLayout.removeAllViews()
            val q = query.trim().lowercase()
            val anyLabel = tr("Semua Tujuan", "All Destinations")
            if (includeAnyOption && (q.isEmpty() || anyLabel.lowercase().contains(q))) {
                val tv = TextView(this).apply {
                    text = anyLabel
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(repo.getPalette().spec(AppPalette.isNightMode(this@MainActivity)).accentInk)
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
                    textSize = 15f
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                    setPadding((8 * dp).toInt(), (12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt())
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
        val sheet = BottomSheetDialog(this)
        val pal = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        val spec = pal.spec(isDark)
        val dp = resources.displayMetrics.density

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.poros_sheet_bg)
            setPadding((20 * dp).toInt(), (14 * dp).toInt(), (20 * dp).toInt(), (26 * dp).toInt())
        }
        // Drag handle
        root.addView(View(this).apply {
            setBackgroundResource(R.drawable.poros_chip_subtle_bg)
            layoutParams = LinearLayout.LayoutParams((40 * dp).toInt(), (4 * dp).toInt()).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = (14 * dp).toInt()
            }
        })
        root.addView(TextView(this).apply {
            text = tr("Pilih & Pasang Widget", "Preview & Pin Widget")
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
        })
        root.addView(TextView(this).apply {
            text = tr("Ketuk salah satu preview untuk memasang ke Home Screen", "Tap any preview to pin it to your Home Screen")
            textSize = 12f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            setPadding(0, (2 * dp).toInt(), 0, (14 * dp).toInt())
        })

        data class WidgetOption(
            val title: String,
            val desc: String,
            val previewLines: String,
            val cls: Class<*>
        )
        val items = listOf(
            WidgetOption(
                tr("Ringkas (4×1) • Slim Pill Bar", "Slim (4×1) • Minimal Pill Bar"),
                tr("1 baris elegan: progress naik kereta / kereta terdekat", "1-row bar: live trip progress or next auto train"),
                "[ KA 5112 ]  Manggarai → Tanah Abang   4 mnt",
                KrlWidgetSlimProvider::class.java
            ),
            WidgetOption(
                tr("Kecil (2×2) • Auto Pergi / Pulang", "Small (2×2) • Auto Commute"),
                tr("Pagi otomatis Pergi, ≥13:00 otomatis Pulang + Next", "Auto Morning/Evening commute + backup trains"),
                "● PERGI • KA 5112\nTanah Abang • 4 mnt • Next 10:54",
                KrlWidgetSmallProvider::class.java
            ),
            WidgetOption(
                tr("Sedang (4×2) • 2 Rute Favorit", "Medium (4×2) • Top 2 Favorites"),
                tr("2 kartu berdampingan dari 2 rute teratas Favorit", "Side-by-side cards for your top 2 favorite routes"),
                "[ KA 5112 • Angke 4m ]  |  [ KA 5510 • Ckr 8m ]",
                KrlScheduleWidgetProvider::class.java
            ),
            WidgetOption(
                tr("Besar (4×4) • Papan Lengkap", "Large (4×4) • Full Departure Board"),
                tr("4 jadwal terdekat + peron + status kepadatan", "4 upcoming trains + platform + crowd level"),
                "● Stasiun Manggarai\n┃ Angke 4m  •  ┃ Cikarang 8m  •  ┃ Bogor 5m",
                KrlWidgetLargeProvider::class.java
            )
        )

        val manager = AppWidgetManager.getInstance(this)
        for (opt in items) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = pal.buildGlassDrawable(isDark, 16 * dp, isHero = false, strokePx = (1 * dp).toInt().coerceAtLeast(1))
                setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (10 * dp).toInt() }
                isClickable = true
                isFocusable = true
            }
            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            topRow.addView(TextView(this).apply {
                text = opt.title
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            topRow.addView(TextView(this).apply {
                text = tr("Pasang ›", "Pin ›")
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(spec.accentInk)
            })
            card.addView(topRow)

            card.addView(TextView(this).apply {
                text = opt.desc
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                setPadding(0, (2 * dp).toInt(), 0, (8 * dp).toInt())
            })

            // Miniature visual preview box
            card.addView(TextView(this).apply {
                text = opt.previewLines
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(spec.accentInk)
                background = pal.buildSoftChipDrawable(isDark, 10 * dp)
                setPadding((10 * dp).toInt(), (7 * dp).toInt(), (10 * dp).toInt(), (7 * dp).toInt())
            })

            card.setOnClickListener { v ->
                performMicroHaptic(v)
                sheet.dismiss()
                val provider = ComponentName(this, opt.cls)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(provider, null, null)
                } else {
                    Toast.makeText(
                        this,
                        tr("Tekan lama Home Screen → Widget → pilih KRL Kita", "Long-press Home Screen → Widgets → KRL Kita"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            root.addView(card)
        }

        val scrollWrap = ScrollView(this).apply { addView(root) }
        sheet.setContentView(scrollWrap)
        sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.setBackgroundColor(Color.TRANSPARENT)
        sheet.show()
    }

    private fun showDeskDepartureBoard() {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val dp = resources.displayMetrics.density
        val pal = repo.getPalette()
        val accent = pal.spec(true).accentInk

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#07080A"))
            setPadding((22 * dp).toInt(), (24 * dp).toInt(), (22 * dp).toInt(), (20 * dp).toInt())
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val stationTitle = TextView(this).apply {
            text = "${repo.getStationName(jadwalStationCode)} ($jadwalStationCode)"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val boardClock = TextView(this).apply {
            textSize = 24f
            typeface = Typeface.MONOSPACE
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(accent)
            setPadding(0, 0, (14 * dp).toInt(), 0)
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#E4E4E7"))
            setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#1C1D22"))
                cornerRadius = 10 * dp
            }
            setOnClickListener { dialog.dismiss() }
        }
        topBar.addView(stationTitle)
        topBar.addView(boardClock)
        topBar.addView(closeBtn)
        root.addView(topBar)

        root.addView(TextView(this).apply {
            text = tr("PAPAN KEBERANGKATAN LANGSUNG • GAPEKA 2026", "LIVE DEPARTURE BOARD • GAPEKA 2026")
            textSize = 11f
            letterSpacing = 0.08f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#8A909B"))
            setPadding(0, (4 * dp).toInt(), 0, (16 * dp).toInt())
        })

        val rowsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            addView(rowsContainer)
        }
        root.addView(scroll)

        fun refreshBoard() {
            val now = CommuteTimeResolver.nowWib()
            boardClock.text = now.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            rowsContainer.removeAllViews()
            val deps = repo.getDepartures(jadwalStationCode, ScheduleRepository.ANY_DEST, KrlLine.ALL, limit = 6)
            for (dep in deps) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        setColor(Color.parseColor("#121418"))
                        cornerRadius = 14 * dp
                        setStroke((1 * dp).toInt().coerceAtLeast(1), Color.parseColor("#242830"))
                    }
                    setPadding((14 * dp).toInt(), (13 * dp).toInt(), (14 * dp).toInt(), (13 * dp).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = (10 * dp).toInt() }
                }
                row.addView(TextView(this).apply {
                    text = "KA ${dep.train.shortKaNumber()}"
                    textSize = 12f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    setBackgroundResource(badgeDrawableFor(dep.train.line))
                    setPadding((9 * dp).toInt(), (5 * dp).toInt(), (9 * dp).toInt(), (5 * dp).toInt())
                })
                val mid = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = (12 * dp).toInt()
                        marginEnd = (8 * dp).toInt()
                    }
                }
                mid.addView(TextView(this).apply {
                    text = dep.destName
                    textSize = 18f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    maxLines = 1
                })
                mid.addView(TextView(this).apply {
                    text = "${dep.departureTimeWib} WIB • ${dep.platform}"
                    textSize = 12f
                    typeface = Typeface.MONOSPACE
                    setTextColor(Color.parseColor("#9AA3B2"))
                })
                row.addView(mid)
                row.addView(TextView(this).apply {
                    text = formatCountdown(dep)
                    textSize = 20f
                    typeface = Typeface.MONOSPACE
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(accent)
                })
                rowsContainer.addView(row)
            }
        }

        val boardHandler = Handler(Looper.getMainLooper())
        val boardTick = object : Runnable {
            override fun run() {
                if (dialog.isShowing) {
                    refreshBoard()
                    boardHandler.postDelayed(this, 1000L)
                }
            }
        }
        dialog.setOnDismissListener { boardHandler.removeCallbacks(boardTick) }
        dialog.setContentView(root)
        dialog.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        refreshBoard()
        dialog.show()
        boardHandler.postDelayed(boardTick, 1000L)
    }

    private fun createEmptyCard(message: String): View {
        val dp = resources.displayMetrics.density
        return TextView(this).apply {
            text = message
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            setBackgroundResource(R.drawable.poros_card_bg)
            setPadding((16 * dp).toInt(), (24 * dp).toInt(), (16 * dp).toInt(), (24 * dp).toInt())
        }
    }

    private fun currentAppVersion(): String {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.9.0"
        }.getOrDefault("1.9.0")
    }

    private fun checkForAppUpdate(triggerBtn: TextView) {
        triggerBtn.isEnabled = false
        triggerBtn.text = tr("Mengecek...", "Checking...")
        val installedVersion = currentAppVersion()

        uiScope.launch {
            val res = AppUpdateChecker.checkLatestRelease(installedVersion)
            triggerBtn.isEnabled = true
            triggerBtn.text = tr("Cek Update", "Check Update")

            res.onSuccess { info ->
                if (info.hasUpdate) {
                    val notesPreview = info.releaseNotes.take(360).ifBlank {
                        tr("Versi terbaru KRL Kita sudah tersedia di GitHub Releases.", "A new version of KRL Kita is available on GitHub Releases.")
                    }
                    showModernDialog(
                        title = tr("Update Tersedia: v${info.latestVersion}", "Update Available: v${info.latestVersion}"),
                        message = "${tr("Versi terpasang", "Installed")}: v$installedVersion\n\n$notesPreview",
                        badgeIconRes = R.drawable.ic_update,
                        primaryText = "Download APK",
                        onPrimary = {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkDownloadUrl)))
                        },
                        secondaryText = "GitHub Releases",
                        onSecondary = {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                        },
                        cancelText = tr("Nanti", "Later")
                    )
                } else {
                    showModernDialog(
                        title = tr("Sudah Versi Terbaru", "Up to Date"),
                        message = tr("KRL Kita v$installedVersion sudah merupakan rilis terbaru.", "KRL Kita v$installedVersion is already the latest release."),
                        badgeIconRes = R.drawable.ic_update,
                        primaryText = "OK",
                        onPrimary = {},
                        secondaryText = "GitHub Releases",
                        onSecondary = {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                        }
                    )
                }
            }.onFailure {
                showModernDialog(
                    title = tr("Cek Update di GitHub", "Check GitHub Releases"),
                    message = tr("Tidak dapat memeriksa versi otomatis. Buka GitHub Releases langsung?", "Could not check automatically. Open GitHub Releases directly?"),
                    badgeIconRes = R.drawable.ic_update,
                    primaryText = tr("Buka Releases", "Open Releases"),
                    onPrimary = {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.RELEASES_PAGE_URL)))
                    },
                    cancelText = tr("Tutup", "Close")
                )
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

    private fun applySelectedPalette() {
        val palette = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        val spec = palette.spec(isDark)
        val stroke1 = dp(1).coerceAtLeast(1)
        val strokeHero = (1.2f * resources.displayMetrics.density).toInt().coerceAtLeast(1)

        findViewById<View>(R.id.app_root).background = palette.buildLiquidCanvasDrawable(isDark)
        splashOverlay.background = palette.buildLiquidCanvasDrawable(isDark)
        findViewById<View>(R.id.app_header).setBackgroundColor(spec.glassNavFill)
        tvLiveSec.setTextColor(spec.accentInk)
        clockLiveDot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(spec.accentInk)
        }
        miniRailClock.setThemeColors(
            accent = spec.accentInk,
            track = resolveThemeColor(R.attr.krlBorder, R.color.poros_border),
            muted = ContextCompat.getColor(this, R.color.poros_ink_muted),
            surface = resolveThemeColor(R.attr.krlSurfaceSolid, R.color.poros_surface_solid)
        )
        findViewById<View>(R.id.bottom_nav).background =
            palette.buildNavGlassDrawable(isDark, dp(22).toFloat(), stroke1)
        // Ensure crisp status/nav bar icon contrast across Light, Dark, and Mono AMOLED Black
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        heroNextTrainCard.background =
            palette.buildGlassDrawable(isDark, dp(22).toFloat(), isHero = true, strokePx = strokeHero)
        activeTripCard.background = palette.buildBannerDrawable(isDark, dp(18).toFloat())

        val tileIds = listOf(
            R.id.tile_menu_cari_rute,
            R.id.tile_menu_jadwal,
            R.id.tile_menu_peta,
            R.id.tile_menu_favorit
        )
        for (id in tileIds) {
            val tile = findViewById<LinearLayout>(id)
            tile.background =
                palette.buildGlassDrawable(isDark, dp(18).toFloat(), isHero = false, strokePx = stroke1)
            val iconHolder = tile.getChildAt(0) as? android.widget.FrameLayout
            iconHolder?.background = palette.buildSoftChipDrawable(isDark, dp(12).toFloat())
            val iconImg = iconHolder?.getChildAt(0) as? ImageView
            iconImg?.setColorFilter(spec.accentInk)
        }
        findViewById<View>(R.id.btn_back_from_search).background =
            palette.buildGlassDrawable(isDark, dp(18).toFloat(), isHero = false, strokePx = stroke1)

        tvHeroCountdown.setTextColor(spec.accentInk)
        tvHeroModeBadge.setTextColor(spec.accentInk)
        tvHeroModeBadge.background = palette.buildSoftChipDrawable(isDark, dp(12).toFloat())
        findViewById<TextView>(R.id.btn_home_fav_all).setTextColor(spec.accentInk)
        findViewById<TextView>(R.id.tv_save_fav_label).setTextColor(spec.accentInk)
        findViewById<TextView>(R.id.tv_jadwal_change_btn).setTextColor(spec.accentInk)
        findViewById<TextView>(R.id.btn_map_reset_zoom).setTextColor(spec.accentInk)
        findViewById<TextView>(R.id.btn_map_open_station).apply {
            background = palette.buildAccentPillDrawable(isDark, dp(12).toFloat())
            setTextColor(Color.WHITE)
        }
        findViewById<TextView>(R.id.btn_map_set_dest).setTextColor(spec.accentInk)
        (findViewById<android.widget.FrameLayout>(R.id.btn_swap_stations).getChildAt(0) as? ImageView)
            ?.setColorFilter(spec.accentInk)
        styleCompactJadwalButton()
    }

    private fun styleCompactJadwalButton() {
        val pal = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        if (isCompactJadwal) {
            btnToggleCompactJadwal.background = pal.buildAccentPillDrawable(isDark, dp(10).toFloat())
            btnToggleCompactJadwal.setTextColor(ContextCompat.getColor(this, R.color.poros_on_primary))
        } else {
            btnToggleCompactJadwal.setBackgroundResource(R.drawable.poros_input_bg)
            btnToggleCompactJadwal.setTextColor(pal.spec(isDark).accentInk)
        }
    }

    private fun showModernDialog(
        title: String,
        message: String,
        badgeIconRes: Int,
        previewPalette: AppPalette? = null,
        primaryText: String,
        onPrimary: () -> Unit,
        secondaryText: String? = null,
        onSecondary: (() -> Unit)? = null,
        cancelText: String? = null
    ) {
        val pal = previewPalette ?: repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        val spec = pal.spec(isDark)
        val dp = resources.displayMetrics.density

        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(resolveThemeColor(R.attr.krlSurfaceSolid, R.color.poros_surface_solid))
                cornerRadius = 24 * dp
                setStroke((1.3f * dp).toInt().coerceAtLeast(1), spec.glassHeroBorder)
            }
            setPadding((20 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt(), (18 * dp).toInt())
        }

        // Branded Header: KRL Kita App Logo + Functional Icon Badge
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (14 * dp).toInt() }
        }
        val logoBadge = android.widget.FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams((44 * dp).toInt(), (44 * dp).toInt())
        }
        logoBadge.addView(ImageView(this).apply {
            setImageResource(pal.launcherIconRes)
            layoutParams = android.widget.FrameLayout.LayoutParams(
                (44 * dp).toInt(), (44 * dp).toInt()
            )
        })
        headerRow.addView(logoBadge)

        val funcBadge = android.widget.FrameLayout(this).apply {
            background = pal.buildSoftChipDrawable(isDark, 12 * dp)
            layoutParams = LinearLayout.LayoutParams((36 * dp).toInt(), (36 * dp).toInt()).apply {
                marginStart = (10 * dp).toInt()
            }
        }
        funcBadge.addView(ImageView(this).apply {
            setImageResource(badgeIconRes)
            setColorFilter(spec.accentInk)
            layoutParams = android.widget.FrameLayout.LayoutParams(
                (19 * dp).toInt(), (19 * dp).toInt(), Gravity.CENTER
            )
        })
        headerRow.addView(funcBadge)

        headerRow.addView(TextView(this).apply {
            text = "KRL Kita"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (10 * dp).toInt()
            }
        })
        card.addView(headerRow)

        card.addView(TextView(this).apply {
            text = title
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
        })

        card.addView(TextView(this).apply {
            text = message
            textSize = 13.5f
            setLineSpacing(3 * dp, 1f)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_secondary))
            setPadding(0, (8 * dp).toInt(), 0, (18 * dp).toInt())
        })

        // Primary CTA Pill
        card.addView(TextView(this).apply {
            text = primaryText
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = pal.buildBannerDrawable(isDark, 14 * dp)
            minHeight = (46 * dp).toInt()
            setPadding((14 * dp).toInt(), (11 * dp).toInt(), (14 * dp).toInt(), (11 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (8 * dp).toInt() }
            isClickable = true
            isFocusable = true
            setOnClickListener { v ->
                performMicroHaptic(v)
                dialog.dismiss()
                onPrimary()
            }
        })

        // Optional Secondary Soft Pill
        if (secondaryText != null && onSecondary != null) {
            card.addView(TextView(this).apply {
                text = secondaryText
                textSize = 13.5f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(spec.accentInk)
                background = pal.buildSoftChipDrawable(isDark, 14 * dp)
                minHeight = (44 * dp).toInt()
                setPadding((14 * dp).toInt(), (10 * dp).toInt(), (14 * dp).toInt(), (10 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (6 * dp).toInt() }
                isClickable = true
                isFocusable = true
                setOnClickListener { v ->
                    performMicroHaptic(v)
                    dialog.dismiss()
                    onSecondary()
                }
            })
        }

        // Optional Cancel Button
        if (cancelText != null) {
            card.addView(TextView(this).apply {
                text = cancelText
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(null, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
                minHeight = (42 * dp).toInt()
                setPadding((14 * dp).toInt(), (8 * dp).toInt(), (14 * dp).toInt(), (8 * dp).toInt())
                isClickable = true
                isFocusable = true
                setOnClickListener { dialog.dismiss() }
            })
        }

        val wrapper = android.widget.FrameLayout(this).apply {
            setPadding((20 * dp).toInt(), (16 * dp).toInt(), (20 * dp).toInt(), (16 * dp).toInt())
            addView(card)
        }
        dialog.setContentView(wrapper)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
                android.view.WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
        card.alpha = 0f
        card.scaleX = 0.94f
        card.scaleY = 0.94f
        dialog.show()
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160L)
            .setInterpolator(DecelerateInterpolator(1.5f)).start()
    }

    private fun buildModernCustomDialog(
        title: String,
        subtitle: String,
        badgeIconRes: Int,
        bodyView: View,
        cancelText: String
    ): android.app.Dialog {
        val pal = repo.getPalette()
        val isDark = AppPalette.isNightMode(this)
        val spec = pal.spec(isDark)
        val dp = resources.displayMetrics.density

        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(resolveThemeColor(R.attr.krlSurfaceSolid, R.color.poros_surface_solid))
                cornerRadius = 24 * dp
                setStroke((1.3f * dp).toInt().coerceAtLeast(1), spec.glassHeroBorder)
            }
            setPadding((18 * dp).toInt(), (18 * dp).toInt(), (18 * dp).toInt(), (14 * dp).toInt())
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (10 * dp).toInt() }
        }
        val funcBadge = android.widget.FrameLayout(this).apply {
            background = pal.buildSoftChipDrawable(isDark, 12 * dp)
            layoutParams = LinearLayout.LayoutParams((38 * dp).toInt(), (38 * dp).toInt())
        }
        funcBadge.addView(ImageView(this).apply {
            setImageResource(badgeIconRes)
            setColorFilter(spec.accentInk)
            layoutParams = android.widget.FrameLayout.LayoutParams(
                (19 * dp).toInt(), (19 * dp).toInt(), Gravity.CENTER
            )
        })
        headerRow.addView(funcBadge)

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (10 * dp).toInt()
            }
        }
        titleCol.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_primary))
        })
        titleCol.addView(TextView(this).apply {
            text = subtitle
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
        })
        headerRow.addView(titleCol)

        headerRow.addView(ImageView(this).apply {
            setImageResource(pal.launcherIconRes)
            layoutParams = LinearLayout.LayoutParams((30 * dp).toInt(), (30 * dp).toInt())
        })
        card.addView(headerRow)
        card.addView(bodyView)

        card.addView(TextView(this).apply {
            text = cancelText
            textSize = 13.5f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.poros_ink_muted))
            minHeight = (44 * dp).toInt()
            setPadding((12 * dp).toInt(), (8 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
            isClickable = true
            isFocusable = true
            setOnClickListener { dialog.dismiss() }
        })

        val wrapper = android.widget.FrameLayout(this).apply {
            setPadding((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt())
            addView(card)
        }
        dialog.setContentView(wrapper)
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            setLayout(
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
                android.view.WindowManager.LayoutParams.WRAP_CONTENT
            )
        }
        return dialog
    }

    private fun resolveThemeColor(attrId: Int, fallbackRes: Int): Int {
        val tv = android.util.TypedValue()
        return if (theme.resolveAttribute(attrId, tv, true)) tv.data
        else ContextCompat.getColor(this, fallbackRes)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
