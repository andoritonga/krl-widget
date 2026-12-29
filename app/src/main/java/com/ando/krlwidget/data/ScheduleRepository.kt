package com.ando.krlwidget.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime

class ScheduleRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dataset: GapekaDataset = loadDataset(context)

    fun getSourceLabel(): String = dataset.source

    fun getAllStations(): List<StationInfo> = dataset.sortedStations

    fun getStation(code: String): StationInfo? = dataset.stationsByCode[code]

    fun getStationName(code: String): String = dataset.stationsByCode[code]?.name ?: code

    fun getTotalTrainsCount(): Int = dataset.trains.size

    // --- Active Live Trip Persistence ---

    fun getActiveTrip(): ActiveTrip? {
        val tid = prefs.getString(KEY_ACTIVE_TRIP_TRAIN, null) ?: return null
        val lineId = prefs.getString(KEY_ACTIVE_TRIP_LINE, "") ?: ""
        val origin = prefs.getString(KEY_ACTIVE_TRIP_ORIGIN, null) ?: return null
        val alight = prefs.getString(KEY_ACTIVE_TRIP_ALIGHT, null) ?: return null
        return ActiveTrip(tid, lineId, origin, alight)
    }

    fun setActiveTrip(trip: ActiveTrip?) {
        val ed = prefs.edit()
        if (trip == null) {
            ed.remove(KEY_ACTIVE_TRIP_TRAIN)
                .remove(KEY_ACTIVE_TRIP_LINE)
                .remove(KEY_ACTIVE_TRIP_ORIGIN)
                .remove(KEY_ACTIVE_TRIP_ALIGHT)
        } else {
            ed.putString(KEY_ACTIVE_TRIP_TRAIN, trip.trainId)
                .putString(KEY_ACTIVE_TRIP_LINE, trip.lineId)
                .putString(KEY_ACTIVE_TRIP_ORIGIN, trip.originCode)
                .putString(KEY_ACTIVE_TRIP_ALIGHT, trip.alightCode)
        }
        ed.apply()
    }

    fun findTrainById(trainId: String, lineId: String? = null): GapekaTrain? {
        return dataset.trains.firstOrNull {
            it.id == trainId && (lineId.isNullOrBlank() || it.line.id == lineId)
        } ?: dataset.trains.firstOrNull { it.id == trainId }
    }

    // --- Live Train Position Interpolation (GAPEKA 2026 Real-Time) ---

    fun getLiveTrainPosition(
        train: GapekaTrain,
        now: ZonedDateTime = CommuteTimeResolver.nowWib()
    ): LiveTrainPosition? {
        val stops = train.stops
        if (stops.size < 2) return null
        val nowSec = now.hour * 3600 + now.minute * 60 + now.second

        for (i in 0 until stops.lastIndex) {
            val s0 = stops[i]
            val s1 = stops[i + 1]
            var startSec = s0.minuteOfDay * 60
            var endSec = s1.minuteOfDay * 60
            var curSec = nowSec

            // Handle midnight crossover (e.g. 23:55 -> 00:05)
            if (endSec < startSec) {
                endSec += 86400
                if (curSec < 43200) curSec += 86400
            }

            if (curSec in startSec..endSec) {
                val span = (endSec - startSec).coerceAtLeast(1)
                val progress = ((curSec - startSec).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val minsToNext = ((endSec - curSec) + 59) / 60
                return LiveTrainPosition(
                    train = train,
                    fromCode = s0.stationCode,
                    fromName = s0.stationName,
                    toCode = s1.stationCode,
                    toName = s1.stationName,
                    segmentProgress = progress,
                    currentStopIndex = i,
                    minutesToNextStop = minsToNext
                )
            }
        }
        return null
    }

    fun getAllLiveTrains(
        lineFilter: KrlLine = KrlLine.ALL,
        now: ZonedDateTime = CommuteTimeResolver.nowWib()
    ): List<LiveTrainPosition> {
        val weekend = CommuteTimeResolver.isWeekend(now)
        val result = ArrayList<LiveTrainPosition>()
        for (train in dataset.trains) {
            if (lineFilter != KrlLine.ALL && train.line != lineFilter) continue
            if (weekend && train.isCancelledOnWeekend()) continue
            val pos = getLiveTrainPosition(train, now)
            if (pos != null) result.add(pos)
        }
        return result
    }

    // --- User Preferences ---

    fun getSelectedOrigin(): String {
        val saved = prefs.getString(KEY_SELECTED_ORIGIN, "MRI") ?: "MRI"
        return if (dataset.stationsByCode.containsKey(saved)) saved else "MRI"
    }

    fun setSelectedOrigin(code: String) {
        if (dataset.stationsByCode.containsKey(code)) {
            prefs.edit().putString(KEY_SELECTED_ORIGIN, code).apply()
        }
    }

    fun getSelectedDest(): String {
        val saved = prefs.getString(KEY_SELECTED_DEST, ANY_DEST) ?: ANY_DEST
        return if (saved == ANY_DEST || dataset.stationsByCode.containsKey(saved)) saved else ANY_DEST
    }

    fun setSelectedDest(code: String) {
        if (code == ANY_DEST || dataset.stationsByCode.containsKey(code)) {
            prefs.edit().putString(KEY_SELECTED_DEST, code).apply()
        }
    }

    fun getWidgetStation(): String {
        val saved = prefs.getString(KEY_WIDGET_STATION, "MRI") ?: "MRI"
        return if (dataset.stationsByCode.containsKey(saved)) saved else "MRI"
    }

    fun setWidgetStation(code: String) {
        if (dataset.stationsByCode.containsKey(code)) {
            prefs.edit().putString(KEY_WIDGET_STATION, code).apply()
        }
    }

    // --- Widget 2x2 Time-Based Auto Route (Pergi: 01:00-12:59, Pulang: 13:00-00:59 WIB) ---

    fun isPulangTime(now: ZonedDateTime = CommuteTimeResolver.nowWib()): Boolean {
        return now.hour >= 13 || now.hour == 0
    }

    fun getPergiRoute(): FavoriteRoute {
        val o = prefs.getString(KEY_PERGI_ORIGIN, "TLM") ?: "TLM"
        val d = prefs.getString(KEY_PERGI_DEST, "THB") ?: "THB"
        val validO = if (dataset.stationsByCode.containsKey(o)) o else "TLM"
        val validD = if (d == ANY_DEST || dataset.stationsByCode.containsKey(d)) d else "THB"
        return FavoriteRoute(validO, validD)
    }

    fun setPergiRoute(originCode: String, destCode: String) {
        if (!dataset.stationsByCode.containsKey(originCode)) return
        if (destCode != ANY_DEST && !dataset.stationsByCode.containsKey(destCode)) return
        prefs.edit()
            .putString(KEY_PERGI_ORIGIN, originCode)
            .putString(KEY_PERGI_DEST, destCode)
            .apply()
    }

    fun getPulangRoute(): FavoriteRoute {
        val o = prefs.getString(KEY_PULANG_ORIGIN, "THB") ?: "THB"
        val d = prefs.getString(KEY_PULANG_DEST, "CKR") ?: "CKR"
        val validO = if (dataset.stationsByCode.containsKey(o)) o else "THB"
        val validD = if (d == ANY_DEST || dataset.stationsByCode.containsKey(d)) d else "CKR"
        return FavoriteRoute(validO, validD)
    }

    fun setPulangRoute(originCode: String, destCode: String) {
        if (!dataset.stationsByCode.containsKey(originCode)) return
        if (destCode != ANY_DEST && !dataset.stationsByCode.containsKey(destCode)) return
        prefs.edit()
            .putString(KEY_PULANG_ORIGIN, originCode)
            .putString(KEY_PULANG_DEST, destCode)
            .apply()
    }

    fun cyclePulangOrigin(): String {
        val current = getPulangRoute()
        val pool = QUICK_PULANG_ORIGINS.toMutableList()
        if (current.originCode !in pool) {
            pool.add(0, current.originCode)
        }
        val idx = pool.indexOf(current.originCode).coerceAtLeast(0)
        val nextOrigin = pool[(idx + 1) % pool.size]
        setPulangRoute(nextOrigin, current.destCode)
        return nextOrigin
    }

    data class Widget2x2State(
        val isPulang: Boolean,
        val route: FavoriteRoute,
        val originName: String,
        val targetDestName: String,
        val departure: DepartureItem?,
        val backupTimes: List<String>
    )

    fun getWidget2x2State(now: ZonedDateTime = CommuteTimeResolver.nowWib()): Widget2x2State {
        val pulang = isPulangTime(now)
        val route = if (pulang) getPulangRoute() else getPergiRoute()
        val upcoming = getDepartures(
            originCode = route.originCode,
            destCode = route.destCode,
            lineFilter = KrlLine.ALL,
            fromMinuteOfDay = null,
            now = now,
            limit = 3
        )
        val dep = upcoming.firstOrNull()
        val backups = upcoming.drop(1).map { it.departureTimeWib }
        val targetDestName = when {
            route.destCode != ANY_DEST -> getStationName(route.destCode)
            dep != null -> dep.destName
            else -> "Semua Tujuan"
        }
        return Widget2x2State(
            isPulang = pulang,
            route = route,
            originName = getStationName(route.originCode),
            targetDestName = targetDestName,
            departure = dep,
            backupTimes = backups
        )
    }

    fun getThemeMode(): Int {
        return prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_NO)
    }

    fun setThemeMode(mode: Int) {
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply()
    }

    fun getLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, AppStrings.LANG_ID) ?: AppStrings.LANG_ID
    }

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply()
    }

    fun getPalette(): AppPalette {
        val id = prefs.getString("app_palette", AppPalette.SUICA_MOSS.id)
        return AppPalette.fromId(id)
    }

    fun setPalette(palette: AppPalette) {
        prefs.edit().putString("app_palette", palette.id).apply()
    }

    fun getLastNotifiedUpdateTag(): String {
        return prefs.getString("last_notified_update_tag", "") ?: ""
    }

    fun setLastNotifiedUpdateTag(tag: String) {
        prefs.edit().putString("last_notified_update_tag", tag).apply()
    }

    fun getFavorites(): List<FavoriteRoute> {
        val raw = prefs.getString(KEY_FAVORITES, null)
        if (raw.isNullOrBlank()) {
            return DEFAULT_FAVORITES
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val o = obj.optString("origin", "")
                    val d = obj.optString("dest", ANY_DEST)
                    if (o.isNotBlank() && dataset.stationsByCode.containsKey(o)) {
                        add(FavoriteRoute(o, d))
                    }
                }
            }
        }.getOrDefault(DEFAULT_FAVORITES)
    }

    fun addFavorite(originCode: String, destCode: String): Boolean {
        if (!dataset.stationsByCode.containsKey(originCode)) return false
        if (destCode != ANY_DEST && !dataset.stationsByCode.containsKey(destCode)) return false
        val current = getFavorites().toMutableList()
        if (current.any { it.originCode == originCode && it.destCode == destCode }) {
            return false
        }
        current.add(0, FavoriteRoute(originCode, destCode))
        if (current.size > MAX_FAVORITES) {
            current.subList(MAX_FAVORITES, current.size).clear()
        }
        saveFavorites(current)
        return true
    }

    fun removeFavorite(index: Int) {
        val current = getFavorites().toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            saveFavorites(current)
        }
    }

    fun moveFavorite(index: Int, delta: Int): Boolean {
        val current = getFavorites().toMutableList()
        val target = index + delta
        if (index !in current.indices || target !in current.indices) return false
        val item = current.removeAt(index)
        current.add(target, item)
        saveFavorites(current)
        return true
    }

    private fun saveFavorites(list: List<FavoriteRoute>) {
        val arr = JSONArray()
        for (fav in list) {
            arr.put(JSONObject().apply {
                put("origin", fav.originCode)
                put("dest", fav.destCode)
            })
        }
        prefs.edit().putString(KEY_FAVORITES, arr.toString()).apply()
    }

    // --- Core GAPEKA 2026 Query Engine ---

    fun getDepartures(
        originCode: String,
        destCode: String? = null,
        lineFilter: KrlLine = KrlLine.ALL,
        fromMinuteOfDay: Int? = null,
        now: ZonedDateTime = CommuteTimeResolver.nowWib(),
        limit: Int = 30
    ): List<DepartureItem> {
        val trainsAtOrigin = dataset.trainsByStation[originCode] ?: return emptyList()
        val refMin = fromMinuteOfDay ?: (now.hour * 60 + now.minute)
        val weekend = CommuteTimeResolver.isWeekend(now)
        val filterDest = destCode?.takeIf { it.isNotBlank() && it != ANY_DEST && it != originCode }

        data class Candidate(
            val train: GapekaTrain,
            val originIdx: Int,
            val depMin: Int,
            val depWib: String,
            val arrWib: String?,
            val arrMin: Int,
            val stopSpan: Int
        )

        val candidates = mutableListOf<Candidate>()
        for (train in trainsAtOrigin) {
            if (lineFilter != KrlLine.ALL && train.line != lineFilter) continue
            if (weekend && train.isCancelledOnWeekend()) continue

            val originIdx = train.stops.indexOfFirst { it.stationCode == originCode }
            if (originIdx < 0 || originIdx >= train.stops.lastIndex) continue

            val destIdx = if (filterDest != null) {
                val idx = train.stops.indexOfFirst { it.stationCode == filterDest }
                if (idx <= originIdx) continue
                idx
            } else {
                train.stops.lastIndex
            }

            val originStop = train.stops[originIdx]
            val targetStop = train.stops[destIdx]
            candidates.add(
                Candidate(
                    train = train,
                    originIdx = originIdx,
                    depMin = originStop.minuteOfDay,
                    depWib = originStop.timeWib,
                    arrWib = targetStop.timeWib,
                    arrMin = targetStop.minuteOfDay,
                    stopSpan = (destIdx - originIdx).coerceAtLeast(1)
                )
            )
        }

        if (candidates.isEmpty()) return emptyList()
        candidates.sortBy { it.depMin }

        // Group departure minutes by train terminus for "Berikutnya X mnt" & "KA Terakhir"
        val depMinsByDest = candidates.groupBy { it.train.destCode }
            .mapValues { entry -> entry.value.map { it.depMin }.sorted() }

        val ordered = mutableListOf<Pair<Candidate, Boolean>>()
        for (c in candidates) {
            if (c.depMin >= refMin) {
                ordered.add(c to false)
                if (ordered.size >= limit) break
            }
        }
        if (ordered.size < limit) {
            for (c in candidates) {
                ordered.add(c to true)
                if (ordered.size >= limit) break
            }
        }

        return ordered.map { (c, isTomorrow) ->
            val minutesUntil = if (isTomorrow) {
                (1440 - refMin) + c.depMin
            } else {
                c.depMin - refMin
            }
            val destMinutesList = depMinsByDest[c.train.destCode].orEmpty()
            val nextSameMin = findNextSameDestinationMinutes(destMinutesList, c.depMin, refMin, isTomorrow)
            val isLastToday = !isTomorrow && destMinutesList.isNotEmpty() && c.depMin == destMinutesList.last()
            val travelMin = ((c.arrMin - c.depMin) + 1440) % 1440

            DepartureItem(
                train = c.train,
                originCode = originCode,
                originName = getStationName(originCode),
                destCode = c.train.destCode,
                destName = getStationName(c.train.destCode),
                departureTimeWib = c.depWib,
                departureMinuteOfDay = c.depMin,
                arrivalTimeWib = c.arrWib,
                travelMinutes = travelMin.takeIf { it > 0 },
                minutesUntil = minutesUntil,
                isTomorrow = isTomorrow,
                isLastTrainToday = isLastToday,
                platform = estimatePlatform(originCode, c.train.line, c.train.destCode, c.train.relasi),
                crowd = estimateCrowd(c.depMin, c.train.line, weekend),
                fare = estimateFare(c.stopSpan),
                nextSameDestMinutes = nextSameMin,
                originStopIndex = c.originIdx
            )
        }
    }

    /**
     * Smart 1-transfer Transit Finder across major Jabodetabek KRL hubs
     * (e.g. Rawa Buntu -> Tanah Abang -> Cikarang, or Bogor -> Manggarai -> Sudirman).
     */
    fun findSmartTransitRoutes(
        originCode: String,
        destCode: String,
        now: ZonedDateTime = CommuteTimeResolver.nowWib(),
        limit: Int = 5
    ): List<TransitRouteOption> {
        if (destCode == ANY_DEST || originCode == destCode) return emptyList()
        val results = mutableListOf<TransitRouteOption>()

        for (hub in TRANSIT_HUBS) {
            if (hub == originCode || hub == destCode) continue
            val leg1Candidates = getDepartures(
                originCode = originCode,
                destCode = hub,
                lineFilter = KrlLine.ALL,
                fromMinuteOfDay = null,
                now = now,
                limit = 4
            )
            if (leg1Candidates.isEmpty()) continue

            for (leg1 in leg1Candidates) {
                val arrHubWib = leg1.arrivalTimeWib ?: continue
                val arrHubMin = CommuteTimeResolver.parseHHmm(arrHubWib)
                val earliestConnect = (arrHubMin + 4) % 1440
                val leg2 = getDepartures(
                    originCode = hub,
                    destCode = destCode,
                    lineFilter = KrlLine.ALL,
                    fromMinuteOfDay = earliestConnect,
                    now = now,
                    limit = 1
                ).firstOrNull() ?: continue

                val waitMin = ((leg2.departureMinuteOfDay - arrHubMin) + 1440) % 1440
                if (waitMin > 45) continue

                val totalMin = (leg1.travelMinutes ?: 0) + waitMin + (leg2.travelMinutes ?: 0)
                results.add(
                    TransitRouteOption(
                        leg1 = leg1,
                        leg2 = leg2,
                        hubCode = hub,
                        hubName = getStationName(hub),
                        arriveHubWib = arrHubWib,
                        waitMinutes = waitMin,
                        totalMinutes = totalMin
                    )
                )
            }
        }

        return results
            .distinctBy { "${it.leg1.train.id}|${it.hubCode}|${it.leg2.train.id}" }
            .sortedBy { it.leg1.minutesUntil + it.totalMinutes }
            .take(limit)
    }

    /**
     * Returns next departure strictly for the top [limit] saved Favorite Routes
     * (used by 2x2 for top 1 favorite and 4x2 for top 2 favorites).
     * Falls back to [getWidgetDepartures] only if saved favorites are fewer than [limit].
     */
    fun getFavoriteRouteDepartures(
        limit: Int = 2,
        now: ZonedDateTime = CommuteTimeResolver.nowWib()
    ): List<DepartureItem> {
        val favs = getFavorites().take(limit)
        val picked = mutableListOf<DepartureItem>()

        for (fav in favs) {
            val next = getDepartures(
                originCode = fav.originCode,
                destCode = fav.destCode,
                lineFilter = KrlLine.ALL,
                fromMinuteOfDay = null,
                now = now,
                limit = 1
            ).firstOrNull()
            if (next != null) {
                picked.add(next)
            }
        }

        if (picked.size < limit) {
            val fallback = getWidgetDepartures(getWidgetStation(), now, limit = limit + 2)
            for (item in fallback) {
                if (picked.size >= limit) break
                if (picked.none { it.originCode == item.originCode && it.destCode == item.destCode }) {
                    picked.add(item)
                }
            }
        }

        return picked.take(limit)
    }

    /**
     * Returns upcoming departures for widgets, prioritizing distinct destinations first
     * (so 4x4 shows up to 4 distinct destinations from the widget station).
     */
    fun getWidgetDepartures(
        stationCode: String = getWidgetStation(),
        now: ZonedDateTime = CommuteTimeResolver.nowWib(),
        limit: Int = 4
    ): List<DepartureItem> {
        val all = getDepartures(
            originCode = stationCode,
            destCode = null,
            lineFilter = KrlLine.ALL,
            fromMinuteOfDay = null,
            now = now,
            limit = 32
        )
        if (all.size <= limit) return all

        val picked = mutableListOf<DepartureItem>()
        val seenDest = HashSet<String>()
        for (item in all) {
            if (seenDest.add(item.destCode)) {
                picked.add(item)
                if (picked.size >= limit) return picked
            }
        }
        // Fill remaining slots with earliest departures not yet picked
        for (item in all) {
            if (picked.size >= limit) break
            if (picked.none { it.train.id == item.train.id && it.departureMinuteOfDay == item.departureMinuteOfDay }) {
                picked.add(item)
            }
        }
        return picked
    }

    private fun findNextSameDestinationMinutes(
        sortedDepMins: List<Int>,
        currentDepMin: Int,
        refMin: Int,
        isTomorrow: Boolean
    ): Int? {
        if (sortedDepMins.size < 2) return null
        val nextDep = sortedDepMins.firstOrNull { it > currentDepMin }
        return if (nextDep != null) {
            if (isTomorrow) (1440 - refMin) + nextDep else nextDep - refMin
        } else {
            val firstNextDay = sortedDepMins.first()
            (1440 - refMin) + firstNextDay
        }
    }

    private fun estimatePlatform(
        stationCode: String,
        line: KrlLine,
        destCode: String,
        relasi: String
    ): String {
        return when (stationCode) {
            "MRI" -> when (line) {
                KrlLine.BOGOR -> if (destCode == "JAKK" || destCode == "MRI") "Peron 9" else "Peron 10"
                KrlLine.CIKARANG -> when (destCode) {
                    "AK", "KPB" -> "Peron 6"
                    else -> "Peron 7"
                }
                else -> "Peron 6"
            }
            "THB" -> when (line) {
                KrlLine.RANGKAS -> "Peron 5"
                KrlLine.CIKARANG -> if (destCode == "CKR" || destCode == "BKS") "Peron 3" else "Peron 2"
                else -> "Peron 2"
            }
            "DU" -> when (line) {
                KrlLine.TANGERANG -> "Peron 5"
                else -> if (destCode == "CKR" || destCode == "BKS") "Peron 2" else "Peron 1"
            }
            "JAKK" -> when (line) {
                KrlLine.PRIOK -> "Peron 8"
                else -> "Peron 11"
            }
            "SUD" -> if (destCode == "CKR" || destCode == "BKS") "Peron 2" else "Peron 1"
            "BKS" -> if (destCode == "CKR") "Peron 4" else "Peron 2"
            "JNG" -> if (relasi.contains("Pse", ignoreCase = true)) "Peron 5" else "Peron 3"
            else -> if (destCode == "CKR" || destCode == "BOO" || destCode == "RK" || destCode == "TNG") {
                "Peron 2"
            } else {
                "Peron 1"
            }
        }
    }

    private fun estimateCrowd(depMin: Int, line: KrlLine, weekend: Boolean): CrowdLevel {
        val hour = depMin / 60
        if (weekend) {
            return if (hour in 10..17 && (line == KrlLine.BOGOR || line == KrlLine.CIKARANG)) {
                CrowdLevel.SEDANG
            } else {
                CrowdLevel.LANCAR
            }
        }
        val isMorningPeak = depMin in (6 * 60 + 15)..(9 * 60)
        val isEveningPeak = depMin in (16 * 60 + 30)..(19 * 60 + 30)
        val isShoulder = hour in listOf(5, 9, 10, 15, 16, 20)

        return when {
            (isMorningPeak || isEveningPeak) && (line == KrlLine.BOGOR || line == KrlLine.CIKARANG || line == KrlLine.RANGKAS) ->
                CrowdLevel.PADAT
            isMorningPeak || isEveningPeak -> CrowdLevel.SEDANG
            isShoulder && (line == KrlLine.BOGOR || line == KrlLine.CIKARANG) -> CrowdLevel.SEDANG
            else -> CrowdLevel.LANCAR
        }
    }

    private fun estimateFare(stopSpan: Int): String {
        val rupiah = when {
            stopSpan <= 10 -> 3000
            stopSpan <= 15 -> 4000
            stopSpan <= 20 -> 5000
            stopSpan <= 25 -> 6000
            else -> 8000
        }
        return "Rp ${String.format("%,d", rupiah).replace(',', '.')}"
    }

    companion object {
        const val ANY_DEST = "*"
        private const val MAX_FAVORITES = 50
        private const val PREFS_NAME = "krl_gapeka_2026_prefs"
        private const val KEY_SELECTED_ORIGIN = "selected_origin"
        private const val KEY_SELECTED_DEST = "selected_dest"
        private const val KEY_WIDGET_STATION = "widget_station"
        private const val KEY_PERGI_ORIGIN = "widget2x2_pergi_origin"
        private const val KEY_PERGI_DEST = "widget2x2_pergi_dest"
        private const val KEY_PULANG_ORIGIN = "widget2x2_pulang_origin"
        private const val KEY_PULANG_DEST = "widget2x2_pulang_dest"
        private const val KEY_FAVORITES = "favorite_routes"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_ACTIVE_TRIP_TRAIN = "active_trip_train_id"
        private const val KEY_ACTIVE_TRIP_LINE = "active_trip_line_id"
        private const val KEY_ACTIVE_TRIP_ORIGIN = "active_trip_origin"
        private const val KEY_ACTIVE_TRIP_ALIGHT = "active_trip_alight"

        val POPULAR_STATIONS = listOf(
            "MRI", "SUD", "THB", "BOO", "BKS", "CKR", "TLM", "KLDB", "RU", "JAKK", "DPB", "DU"
        )

        val QUICK_PULANG_ORIGINS = listOf("THB", "SUD", "KLDB", "MRI")
        private val TRANSIT_HUBS = listOf("MRI", "THB", "DU", "JAKK", "JNG", "KPB", "CTA")

        private val DEFAULT_FAVORITES = listOf(
            FavoriteRoute("MRI", "BOO"),
            FavoriteRoute("MRI", "CKR"),
            FavoriteRoute("SUD", "BKS"),
            FavoriteRoute("TLM", "AK")
        )

        @Volatile
        private var cachedDataset: GapekaDataset? = null

        private fun loadDataset(context: Context): GapekaDataset {
            cachedDataset?.let { return it }
            synchronized(this) {
                cachedDataset?.let { return it }
                val loaded = runCatching {
                    val text = context.assets.open("gapeka_2026.json")
                        .bufferedReader()
                        .use { it.readText() }
                    val root = JSONObject(text)
                    val source = root.optString("source", "GAPEKA 2026")

                    val stationsObj = root.optJSONObject("stations") ?: JSONObject()
                    val stationsByCode = HashMap<String, StationInfo>()
                    val keys = stationsObj.keys()
                    while (keys.hasNext()) {
                        val code = keys.next()
                        val obj = stationsObj.optJSONObject(code) ?: continue
                        val name = obj.optString("name", code)
                        val linesArr = obj.optJSONArray("lines") ?: JSONArray()
                        val lines = buildList(linesArr.length()) {
                            for (i in 0 until linesArr.length()) {
                                add(KrlLine.fromId(linesArr.optString(i)))
                            }
                        }
                        stationsByCode[code] = StationInfo(code, name, lines)
                    }

                    val trainsArr = root.optJSONArray("trains") ?: JSONArray()
                    val trains = ArrayList<GapekaTrain>(trainsArr.length())
                    val trainsByStation = HashMap<String, MutableList<GapekaTrain>>()

                    for (i in 0 until trainsArr.length()) {
                        val obj = trainsArr.optJSONObject(i) ?: continue
                        val id = obj.optString("id", "")
                        val line = KrlLine.fromId(obj.optString("line", "cikarang"))
                        val relasi = obj.optString("relasi", "")
                        val originCode = obj.optString("origin", "")
                        val destCode = obj.optString("dest", "")
                        val note = obj.optString("note", "")
                        val stopsArr = obj.optJSONArray("stops") ?: JSONArray()
                        val stops = ArrayList<TrainStop>(stopsArr.length())
                        for (j in 0 until stopsArr.length()) {
                            val pair = stopsArr.optJSONArray(j) ?: continue
                            val stCode = pair.optString(0, "")
                            val hhmm = pair.optString(1, "00:00")
                            if (stCode.isNotBlank()) {
                                stops.add(
                                    TrainStop(
                                        stationCode = stCode,
                                        stationName = stationsByCode[stCode]?.name ?: stCode,
                                        timeWib = hhmm,
                                        minuteOfDay = CommuteTimeResolver.parseHHmm(hhmm)
                                    )
                                )
                            }
                        }
                        if (stops.isEmpty()) continue
                        val train = GapekaTrain(id, line, relasi, originCode, destCode, note, stops)
                        trains.add(train)
                        for (stop in stops) {
                            trainsByStation.getOrPut(stop.stationCode) { ArrayList() }.add(train)
                        }
                    }

                    val popularOrder = POPULAR_STATIONS.withIndex().associate { it.value to it.index }
                    val sortedStations = stationsByCode.values.sortedWith(
                        compareBy<StationInfo> { popularOrder[it.code] ?: 999 }.thenBy { it.name }
                    )

                    GapekaDataset(
                        source = source,
                        stationsByCode = stationsByCode,
                        sortedStations = sortedStations,
                        trains = trains,
                        trainsByStation = trainsByStation
                    )
                }.getOrElse {
                    GapekaDataset(
                        source = "GAPEKA 2026",
                        stationsByCode = emptyMap(),
                        sortedStations = emptyList(),
                        trains = emptyList(),
                        trainsByStation = emptyMap()
                    )
                }
                cachedDataset = loaded
                return loaded
            }
        }
    }

    private data class GapekaDataset(
        val source: String,
        val stationsByCode: Map<String, StationInfo>,
        val sortedStations: List<StationInfo>,
        val trains: List<GapekaTrain>,
        val trainsByStation: Map<String, List<GapekaTrain>>
    )
}
