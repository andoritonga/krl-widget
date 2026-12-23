package com.ando.krlwidget.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class SyncResult(
    val success: Boolean,
    val updatedStations: Int,
    val message: String
)

class ScheduleRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // Auto-invalidate stale v1-v3 cache that contained mixed GAPEKA 2024 records
        if (prefs.getInt(KEY_CACHE_SCHEMA_VERSION, 0) < CURRENT_CACHE_SCHEMA_VERSION) {
            prefs.edit()
                .remove(stationCacheKey("TLM"))
                .remove(stationCacheKey("KLDB"))
                .remove(stationCacheKey("THB"))
                .remove(stationCacheKey("RU"))
                .remove(stationCacheKey("SUD"))
                .remove(KEY_LAST_SYNC_MS)
                .putInt(KEY_CACHE_SCHEMA_VERSION, CURRENT_CACHE_SCHEMA_VERSION)
                .apply()
        }
    }

    fun getBerangkatStartHour(): Int = prefs.getInt(KEY_BERANGKAT_START_HOUR, 1).coerceIn(0, 23)

    fun getPulangStartHour(): Int = prefs.getInt(KEY_PULANG_START_HOUR, 12).coerceIn(0, 23)

    fun setScheduleHours(berangkatStart: Int, pulangStart: Int) {
        prefs.edit()
            .putInt(KEY_BERANGKAT_START_HOUR, berangkatStart.coerceIn(0, 23))
            .putInt(KEY_PULANG_START_HOUR, pulangStart.coerceIn(0, 23))
            .remove(KEY_OVERRIDE_MODE)
            .remove(KEY_OVERRIDE_WINDOW)
            .apply()
    }

    fun isSudirmanEnabled(): Boolean = prefs.getBoolean(KEY_INCLUDE_SUDIRMAN, false)

    fun setSudirmanEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INCLUDE_SUDIRMAN, enabled).apply()
        if (!enabled && getSelectedPulangRoute() == CommuteRoute.SUD_PULANG) {
            setSelectedPulangRoute(CommuteRoute.KLDB_PULANG)
        }
    }

    fun getEnabledPulangRoutes(): List<CommuteRoute> {
        val base = mutableListOf(
            CommuteRoute.KLDB_PULANG,
            CommuteRoute.THB_PULANG,
            CommuteRoute.RU_PULANG
        )
        if (isSudirmanEnabled()) {
            base.add(CommuteRoute.SUD_PULANG)
        }
        return base
    }

    fun getSelectedPulangRoute(): CommuteRoute {
        val code = prefs.getString(KEY_SELECTED_PULANG_STATION, CommuteRoute.KLDB_PULANG.stationCode)
        val route = CommuteRoute.fromStationCode(code)
        val enabled = getEnabledPulangRoutes()
        return if (route in enabled) route else CommuteRoute.KLDB_PULANG
    }

    fun setSelectedPulangRoute(route: CommuteRoute) {
        if (route.mode != CommuteMode.PULANG) return
        prefs.edit().putString(KEY_SELECTED_PULANG_STATION, route.stationCode).apply()
    }

    fun cycleSelectedPulangRoute(): CommuteRoute {
        val enabled = getEnabledPulangRoutes()
        val current = getSelectedPulangRoute()
        val idx = enabled.indexOf(current).coerceAtLeast(0)
        val next = enabled[(idx + 1) % enabled.size]
        setSelectedPulangRoute(next)
        return next
    }

    fun getAutoMode(now: ZonedDateTime = CommuteTimeResolver.nowWib()): CommuteMode {
        return CommuteTimeResolver.autoModeFor(now, getBerangkatStartHour(), getPulangStartHour())
    }

    fun getActiveMode(now: ZonedDateTime = CommuteTimeResolver.nowWib()): CommuteMode {
        val bStart = getBerangkatStartHour()
        val pStart = getPulangStartHour()
        val autoMode = CommuteTimeResolver.autoModeFor(now, bStart, pStart)
        val currentWindow = CommuteTimeResolver.windowKeyFor(now, bStart, pStart)
        val savedWindow = prefs.getString(KEY_OVERRIDE_WINDOW, null)
        val savedOverride = prefs.getString(KEY_OVERRIDE_MODE, null)

        if (savedWindow == currentWindow && savedOverride != null) {
            return runCatching { CommuteMode.valueOf(savedOverride) }.getOrDefault(autoMode)
        }
        return autoMode
    }

    fun isManualModeOverride(now: ZonedDateTime = CommuteTimeResolver.nowWib()): Boolean {
        val currentWindow = CommuteTimeResolver.windowKeyFor(
            now,
            getBerangkatStartHour(),
            getPulangStartHour()
        )
        val savedWindow = prefs.getString(KEY_OVERRIDE_WINDOW, null)
        val savedOverride = prefs.getString(KEY_OVERRIDE_MODE, null)
        return savedWindow == currentWindow && savedOverride != null
    }

    fun toggleModeOverride(now: ZonedDateTime = CommuteTimeResolver.nowWib()) {
        val bStart = getBerangkatStartHour()
        val pStart = getPulangStartHour()
        val autoMode = CommuteTimeResolver.autoModeFor(now, bStart, pStart)
        val currentWindow = CommuteTimeResolver.windowKeyFor(now, bStart, pStart)
        val currentActive = getActiveMode(now)
        val nextMode = if (currentActive == CommuteMode.BERANGKAT) {
            CommuteMode.PULANG
        } else {
            CommuteMode.BERANGKAT
        }

        if (nextMode == autoMode) {
            prefs.edit()
                .remove(KEY_OVERRIDE_MODE)
                .remove(KEY_OVERRIDE_WINDOW)
                .apply()
        } else {
            prefs.edit()
                .putString(KEY_OVERRIDE_MODE, nextMode.name)
                .putString(KEY_OVERRIDE_WINDOW, currentWindow)
                .apply()
        }
    }

    fun getActiveRoute(now: ZonedDateTime = CommuteTimeResolver.nowWib()): CommuteRoute {
        return when (getActiveMode(now)) {
            CommuteMode.BERANGKAT -> CommuteRoute.TLM_BERANGKAT
            CommuteMode.PULANG -> getSelectedPulangRoute()
        }
    }

    fun getLastSyncSummary(): String {
        val epochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
        if (epochMs <= 0L) return "Offline GAPEKA"
        val dt = Instant.ofEpochMilli(epochMs).atZone(CommuteTimeResolver.WIB_ZONE)
        val fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm")
        return "API • ${dt.format(fmt)}"
    }

    fun getSchedulesFor(route: CommuteRoute): List<TrainSchedule> {
        val cachedJson = prefs.getString(stationCacheKey(route.stationCode), null)
        if (!cachedJson.isNullOrBlank()) {
            val parsed = parseCachedList(cachedJson)
            if (parsed.isNotEmpty()) return parsed
        }
        return loadFallbackSchedules(route.stationCode)
    }

    fun getUpcomingTrains(
        route: CommuteRoute,
        now: ZonedDateTime = CommuteTimeResolver.nowWib(),
        limit: Int = 5
    ): List<UpcomingTrain> {
        val nowMin = now.hour * 60 + now.minute
        return getUpcomingTrainsFromMinute(route, nowMin, limit)
    }

    fun getUpcomingTrainsFromMinute(
        route: CommuteRoute,
        fromMinuteOfDay: Int,
        limit: Int = 20
    ): List<UpcomingTrain> {
        val all = getSchedulesFor(route).sortedBy { it.departureMinuteOfDay() }
        if (all.isEmpty()) return emptyList()

        val result = mutableListOf<UpcomingTrain>()
        for (item in all) {
            val depMin = item.departureMinuteOfDay()
            if (depMin >= fromMinuteOfDay) {
                result.add(
                    UpcomingTrain(
                        schedule = item,
                        minutesUntil = depMin - fromMinuteOfDay,
                        isTomorrow = false
                    )
                )
                if (result.size >= limit) return result
            }
        }

        for (item in all) {
            val depMin = item.departureMinuteOfDay()
            result.add(
                UpcomingTrain(
                    schedule = item,
                    minutesUntil = (24 * 60 - fromMinuteOfDay) + depMin,
                    isTomorrow = true
                )
            )
            if (result.size >= limit) break
        }

        return result
    }

    /**
     * Smart Transit Calculator for BSD commute:
     * Rawa Buntu (RU) -> Tanah Abang (THB) -> Cikarang (CKR)
     */
    fun findSmartTransitForRu(ruTrain: TrainSchedule): TransitConnection? {
        val depMin = ruTrain.departureMinuteOfDay()
        val arrMin = ruTrain.arrivalMinuteOfDay() ?: ((depMin + DEFAULT_RU_TO_THB_MIN) % 1440)
        val arriveWib = TrainSchedule.formatHHmm(arrMin)
        val earliestConnectMin = arrMin + MIN_TRANSFER_BUFFER_MIN

        val thbTrains = getSchedulesFor(CommuteRoute.THB_PULANG)
            .sortedBy { it.departureMinuteOfDay() }
        if (thbTrains.isEmpty()) return null

        val match = thbTrains.firstOrNull { it.departureMinuteOfDay() >= earliestConnectMin }
            ?: return null

        val wait = match.departureMinuteOfDay() - arrMin
        return TransitConnection(
            arriveThbWib = arriveWib,
            connectingTrain = match,
            waitMinutes = wait
        )
    }

    suspend fun syncAllFromApi(): SyncResult = withContext(Dispatchers.IO) {
        val mriTrainIds = runCatching { fetchRawStationData("MRI") }
            .getOrNull()
            ?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        val tid = arr.optJSONObject(i)?.optString("train_id", "") ?: ""
                        if (tid.isNotBlank()) add(tid)
                    }
                }
            } ?: emptySet()

        var updated = 0
        val editor = prefs.edit()

        for (route in CommuteRoute.entries) {
            val rawArray = runCatching { fetchRawStationData(route.stationCode) }.getOrNull()
                ?: continue
            val filtered = filterAndNormalize(route, rawArray, mriTrainIds)
            if (filtered.isNotEmpty()) {
                editor.putString(stationCacheKey(route.stationCode), serializeList(filtered))
                updated++
            }
        }

        if (updated > 0) {
            editor.putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            editor.apply()
            SyncResult(
                success = true,
                updatedStations = updated,
                message = "Berhasil update $updated stasiun dari Comuline API"
            )
        } else {
            SyncResult(
                success = false,
                updatedStations = 0,
                message = "Gagal menghubungi API, memakai cache offline"
            )
        }
    }

    private fun fetchRawStationData(stationCode: String): JSONArray {
        val url = URL("$API_BASE_URL/$stationCode")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "KRLWidget-Android/2.0")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode} for $stationCode")
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            return json.optJSONArray("data") ?: JSONArray()
        } finally {
            conn.disconnect()
        }
    }

    private fun filterAndNormalize(
        route: CommuteRoute,
        rawArray: JSONArray,
        mriTrainIds: Set<String>
    ): List<TrainSchedule> {
        // Comuline API retains obsolete GAPEKA 2024 rows alongside GAPEKA 2025 rows.
        // Keep ONLY rows within 2 days of the latest departs_at date in this station payload.
        var maxEpochDay = Long.MIN_VALUE
        for (i in 0 until rawArray.length()) {
            val depDate = extractEpochDay(rawArray.optJSONObject(i)?.optString("departs_at", "") ?: "")
            if (depDate != null && depDate > maxEpochDay) maxEpochDay = depDate
        }

        val seen = HashSet<String>()
        val list = mutableListOf<TrainSchedule>()

        for (i in 0 until rawArray.length()) {
            val obj = rawArray.optJSONObject(i) ?: continue
            if (maxEpochDay != Long.MIN_VALUE) {
                val depDate = extractEpochDay(obj.optString("departs_at", ""))
                if (depDate == null || (maxEpochDay - depDate) > 2L) continue
            }

            val line = obj.optString("line", "")
            if (line.contains("DINAS", ignoreCase = true)) continue

            val trainId = obj.optString("train_id", "")
            val destId = obj.optString("station_destination_id", "")
            val routeName = obj.optString("route", "")
            val timeWib = utcTimestampToWibHHmm(obj.optString("departs_at", "")) ?: continue
            val arrivesWib = utcTimestampToWibHHmm(obj.optString("arrives_at", ""))

            val viaMri = if (mriTrainIds.isNotEmpty()) {
                mriTrainIds.contains(trainId) || destId == "AK"
            } else {
                destId == "AK" || (destId == "KPB" && trainId.startsWith("5"))
            }

            val isCikarangTerminal = destId == "CKR" && routeName.uppercase().endsWith("-CIKARANG")
            val matches = when (route) {
                CommuteRoute.TLM_BERANGKAT -> destId == "AK" || (destId == "KPB" && viaMri)
                CommuteRoute.KLDB_PULANG -> isCikarangTerminal
                CommuteRoute.THB_PULANG -> isCikarangTerminal
                CommuteRoute.RU_PULANG -> destId == "THB"
                CommuteRoute.SUD_PULANG -> isCikarangTerminal
            }

            if (!matches) continue
            val uniqueKey = "$trainId|$timeWib"
            if (!seen.add(uniqueKey)) continue

            list.add(
                TrainSchedule(
                    trainId = trainId,
                    destId = destId,
                    route = routeName,
                    timeWib = timeWib,
                    arrivesWib = arrivesWib,
                    viaMri = viaMri
                )
            )
        }

        return list.sortedBy { it.departureMinuteOfDay() }
    }

    private fun extractEpochDay(raw: String): Long? {
        if (raw.length < 10) return null
        return runCatching { java.time.LocalDate.parse(raw.substring(0, 10)).toEpochDay() }.getOrNull()
    }

    private fun utcTimestampToWibHHmm(raw: String): String? {
        val match = TIME_REGEX.find(raw) ?: return null
        val utcHour = match.groupValues[1].toIntOrNull() ?: return null
        val utcMin = match.groupValues[2].toIntOrNull() ?: return null
        val wibTotalMin = (utcHour * 60 + utcMin + 7 * 60) % (24 * 60)
        return TrainSchedule.formatHHmm(wibTotalMin)
    }

    private fun serializeList(items: List<TrainSchedule>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("trainId", item.trainId)
                    put("destId", item.destId)
                    put("route", item.route)
                    put("timeWib", item.timeWib)
                    if (!item.arrivesWib.isNullOrBlank()) {
                        put("arrivesWib", item.arrivesWib)
                    }
                    put("viaMri", item.viaMri)
                }
            )
        }
        return arr.toString()
    }

    private fun parseCachedList(rawJson: String): List<TrainSchedule> {
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        TrainSchedule(
                            trainId = obj.optString("trainId", ""),
                            destId = obj.optString("destId", ""),
                            route = obj.optString("route", ""),
                            timeWib = obj.optString("timeWib", "00:00"),
                            arrivesWib = obj.optString("arrivesWib", "").ifBlank { null },
                            viaMri = obj.optBoolean("viaMri", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun loadFallbackSchedules(stationCode: String): List<TrainSchedule> {
        return runCatching {
            val text = context.assets.open("schedules_fallback.json")
                .bufferedReader()
                .use { it.readText() }
            val root = JSONObject(text)
            val stations = root.optJSONObject("stations") ?: return emptyList()
            val arr = stations.optJSONArray(stationCode) ?: return emptyList()
            parseCachedList(arr.toString())
        }.getOrDefault(emptyList())
    }

    private fun stationCacheKey(code: String) = "cache_station_$code"

    companion object {
        private const val PREFS_NAME = "krl_schedule_cache"
        private const val KEY_SELECTED_PULANG_STATION = "selected_pulang_station"
        private const val KEY_OVERRIDE_MODE = "override_mode"
        private const val KEY_OVERRIDE_WINDOW = "override_window"
        private const val KEY_LAST_SYNC_MS = "last_sync_ms"
        private const val KEY_BERANGKAT_START_HOUR = "berangkat_start_hour"
        private const val KEY_PULANG_START_HOUR = "pulang_start_hour"
        private const val KEY_INCLUDE_SUDIRMAN = "include_sudirman"
        private const val KEY_CACHE_SCHEMA_VERSION = "cache_schema_version"
        private const val CURRENT_CACHE_SCHEMA_VERSION = 2
        private const val API_BASE_URL = "https://api.comuline.com/v1/schedule"
        private const val DEFAULT_RU_TO_THB_MIN = 31
        private const val MIN_TRANSFER_BUFFER_MIN = 4
        private val TIME_REGEX = Regex("""(\d{2}):(\d{2}):\d{2}""")
    }
}
