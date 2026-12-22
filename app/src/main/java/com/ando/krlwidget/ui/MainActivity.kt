package com.ando.krlwidget.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ando.krlwidget.R
import com.ando.krlwidget.data.CommuteMode
import com.ando.krlwidget.data.CommuteRoute
import com.ando.krlwidget.data.CommuteTimeResolver
import com.ando.krlwidget.data.ScheduleRepository
import com.ando.krlwidget.widget.KrlScheduleWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var repo: ScheduleRepository
    private var selectedPreviewRoute: CommuteRoute = CommuteRoute.TLM_BERANGKAT
    private val uiJob = Job()
    private val uiScope = CoroutineScope(Dispatchers.Main + uiJob)

    private lateinit var tvAutoModeInfo: TextView
    private lateinit var tvSyncInfo: TextView
    private lateinit var tvSelectedRouteDesc: TextView
    private lateinit var listContainer: LinearLayout
    private lateinit var btnSyncNow: Button
    private lateinit var tabViews: Map<CommuteRoute, TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = ScheduleRepository(this)
        selectedPreviewRoute = repo.getActiveRoute()

        tvAutoModeInfo = findViewById(R.id.tv_auto_mode_info)
        tvSyncInfo = findViewById(R.id.tv_sync_info)
        tvSelectedRouteDesc = findViewById(R.id.tv_selected_route_desc)
        listContainer = findViewById(R.id.list_container)
        btnSyncNow = findViewById(R.id.btn_sync_now)

        tabViews = mapOf(
            CommuteRoute.TLM_BERANGKAT to findViewById(R.id.tab_tlm),
            CommuteRoute.KLDB_PULANG to findViewById(R.id.tab_kldb),
            CommuteRoute.THB_PULANG to findViewById(R.id.tab_thb),
            CommuteRoute.RU_PULANG to findViewById(R.id.tab_ru)
        )

        tabViews.forEach { (route, view) ->
            view.setOnClickListener {
                selectedPreviewRoute = route
                if (route.mode == CommuteMode.PULANG) {
                    repo.setSelectedPulangRoute(route)
                    KrlScheduleWidgetProvider.refreshAllWidgets(this)
                }
                renderUi()
            }
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            pinWidgetToHomeScreen()
        }

        btnSyncNow.setOnClickListener {
            syncNow()
        }

        renderUi()
    }

    override fun onResume() {
        super.onResume()
        renderUi()
    }

    override fun onDestroy() {
        super.onDestroy()
        uiJob.cancel()
    }

    private fun renderUi() {
        val now = CommuteTimeResolver.nowWib()
        val autoMode = CommuteTimeResolver.autoModeFor(now)
        val modeDesc = if (autoMode == CommuteMode.BERANGKAT) {
            "Mode Otomatis: Berangkat (01:00–11:59 WIB)"
        } else {
            "Mode Otomatis: Pulang (12:00–00:59 WIB)"
        }
        tvAutoModeInfo.text = modeDesc
        tvSyncInfo.text = "Sumber data: ${repo.getLastSyncSummary()}"

        val activeText = ContextCompat.getColor(this, R.color.brand_on_primary)
        val inactiveText = ContextCompat.getColor(this, R.color.chip_inactive_text)

        tabViews.forEach { (route, view) ->
            val isSelected = route == selectedPreviewRoute
            view.setBackgroundResource(
                if (isSelected) R.drawable.chip_active_bg else R.drawable.chip_inactive_bg
            )
            view.setTextColor(if (isSelected) activeText else inactiveText)
        }

        tvSelectedRouteDesc.text =
            "${selectedPreviewRoute.stationName} → ${selectedPreviewRoute.destinationLabel}"

        val trains = repo.getUpcomingTrains(selectedPreviewRoute, now, limit = 20)
        listContainer.removeAllViews()
        val inflater = LayoutInflater.from(this)

        val soonTextColor = ContextCompat.getColor(this, R.color.countdown_soon_text)
        val normalTextColor = ContextCompat.getColor(this, R.color.countdown_normal_text)

        for (train in trains) {
            val row = inflater.inflate(R.layout.item_train_row, listContainer, false)
            row.findViewById<TextView>(R.id.item_time).text = train.schedule.timeWib
            row.findViewById<TextView>(R.id.item_dest).text = train.destinationDisplay()
            row.findViewById<TextView>(R.id.item_ka).text = "KA ${train.schedule.trainId}"
            val countdownTv = row.findViewById<TextView>(R.id.item_countdown)
            countdownTv.text = train.countdownDisplay()

            val isSoon = !train.isTomorrow && train.minutesUntil <= 10
            countdownTv.setBackgroundResource(
                if (isSoon) R.drawable.countdown_soon_bg else R.drawable.countdown_normal_bg
            )
            countdownTv.setTextColor(if (isSoon) soonTextColor else normalTextColor)
            listContainer.addView(row)
        }
    }

    private fun syncNow() {
        btnSyncNow.isEnabled = false
        btnSyncNow.text = "Syncing..."
        uiScope.launch {
            val result = repo.syncAllFromApi()
            withContext(Dispatchers.Main) {
                btnSyncNow.isEnabled = true
                btnSyncNow.text = "Sync API"
                Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                KrlScheduleWidgetProvider.refreshAllWidgets(this@MainActivity)
                renderUi()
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
