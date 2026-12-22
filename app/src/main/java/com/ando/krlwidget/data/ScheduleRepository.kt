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

    fun getSelectedPulangRoute(): CommuteRoute {
        val code = prefs.getString(KEY_SELECTED_PULANG_STATION, CommuteRoute.KLDB_PULANG.stationCode)
        val route = CommuteRoute.fromStationCode(code)
        return if (route.mode == CommuteMode.PULANG) route else CommuteRoute.KLDB_PULANG
    }

    fun setSelectedPulangRoute(route: CommuteRoute) {
        if (route.mode != CommuteMode.PULANG) return
        prefs.edit().putString(KEY_SELECTED_PULANG_STATION, route.stationCode).apply()
    }

    fun getActiveMode(now: ZonedDateTime = CommuteTimeResolver.nowWib()): CommuteMode {
        val autoMode = CommuteTimeResolver.autoModeFor(now)
        val currentWindow = CommuteTimeResolver.windowKeyFor(now)
        val savedWindow = prefs.getString(KEY_OVERRIDE_WINDOW, null)
        val savedOverride = prefs.getString(KEY_OVERRIDE_MODE, null)

        if (savedWindow == currentWindow && savedOverride != null) {
            return runCatching { CommuteMode.valueOf(savedOverride) }.getOrDefault(autoMode)
        }
        return autoMode
    }

    fun isManualModeOverride(now: ZonedDateTime = CommuteTimeResolver.nowWib()): Boolean {
        val currentWindow = CommuteTimeResolver.windowKeyFor(now)
        val savedWindow = prefs.getString(KEY_OVERRIDE_WINDOW, null)
        val savedOverride = prefs.getString(KEY_OVERRIDE_MODE, null)
        return savedWindow == currentWindow && savedOverride != null
    }

    fun toggleModeOverride(now: ZonedDateTime = CommuteTimeResolver.nowWib()) {
        val autoMode = CommuteTimeResolver.autoModeFor(now)
        val currentWindow = CommuteTimeResolver.windowKeyFor(now)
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

    fun clearModeOverride() {
        prefs.edit()
            .remove(KEY_OVERRIDE_MODE)
            .remove(KEY_OVERRIDE_WINDOW)
            .apply()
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
        val all = getSchedulesFor(route).sortedBy { it.departureMinuteOfDay() }
        if (all.isEmpty()) return emptyList()

        val nowMin = now.hour * 60 + now.minute
        val result = mutableListOf<UpcomingTrain>()

        for (item in all) {
            val depMin = item.departureMinuteOfDay()
            if (depMin >= nowMin) {
                result.add(
                    UpcomingTrain(
                        schedule = item,
                        minutesUntil = depMin - nowMin,
                        isTomorrow = false
                    )
                )
                if (result.size >= limit) return result
            }
        }

        // Fill remaining slots with earliest trains of tomorrow
        for (item in all) {
            val depMin = item.departureMinuteOfDay()
            result.add(
                UpcomingTrain(
                    schedule = item,
                    minutesUntil = (24 * 60 - nowMin) + depMin,
                    isTomorrow = true
                )
            )
            if (result.size >= limit) break
        }

        return result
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
            setRequestProperty("User-Agent", "KRLWidget-Android/1.0")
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
        val seen = HashSet<String>()
        val list = mutableListOf<TrainSchedule>()

        for (i in 0 until rawArray.length()) {
            val obj = rawArray.optJSONObject(i) ?: continue
            val line = obj.optString("line", "")
            if (line.contains("DINAS", ignoreCase = true)) continue

            val trainId = obj.optString("train_id", "")
            val destId = obj.optString("station_destination_id", "")
            val routeName = obj.optString("route", "")
            val departsAt = obj.optString("departs_at", "")
            val timeWib = utcTimestampToWibHHmm(departsAt) ?: continue

            val viaMri = if (mriTrainIds.isNotEmpty()) {
                mriTrainIds.contains(trainId) || destId == "AK"
            } else {
                // Verified pattern from GAPEKA: Cikarang-KPB via Manggarai uses 5xxx train numbers
                destId == "AK" || (destId == "KPB" && trainId.startsWith("5"))
            }

            val matches = when (route) {
                CommuteRoute.TLM_BERANGKAT -> destId == "AK" || (destId == "KPB" && viaMri)
                CommuteRoute.KLDB_PULANG -> destId == "CKR"
                CommuteRoute.THB_PULANG -> destId == "CKR"
                CommuteRoute.RU_PULANG -> destId == "THB"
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
                    viaMri = viaMri
                )
            )
        }

        return list.sortedBy { it.departureMinuteOfDay() }
    }

    private fun utcTimestampToWibHHmm(raw: String): String? {
        val match = TIME_REGEX.find(raw) ?: return null
        val utcHour = match.groupValues[1].toIntOrNull() ?: return null
        val utcMin = match.groupValues[2].toIntOrNull() ?: return null
        val wibTotalMin = (utcHour * 60 + utcMin + 7 * 60) % (24 * 60)
        val hh = (wibTotalMin / 60).toString().padStart(2, '0')
        val mm = (wibTotalMin % 60).toString().padStart(2, '0')
        return "$hh:$mm"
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
        private const val API_BASE_URL = "https://api.comuline.com/v1/schedule"
        private val TIME_REGEX = Regex("""(\d{2}):(\d{2}):\d{2}""")
    }
}
