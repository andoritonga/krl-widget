package com.ando.krlwidget.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class NearbyStation(
    val code: String,
    val name: String,
    val distanceKm: Double
)

object StationLocationHelper {

    private val stationCoords: Map<String, Pair<Double, Double>> = mapOf(
        // Central / Bogor Line
        "JAKK" to (-6.1376 to 106.8146),
        "JAY" to (-6.1413 to 106.8232),
        "MGB" to (-6.1497 to 106.8270),
        "SW" to (-6.1605 to 106.8277),
        "JUA" to (-6.1668 to 106.8304),
        "GDD" to (-6.1859 to 106.8325),
        "CKI" to (-6.1985 to 106.8413),
        "MRI" to (-6.2099 to 106.8502),
        "TEB" to (-6.2260 to 106.8583),
        "CW" to (-6.2427 to 106.8587),
        "DRN" to (-6.2553 to 106.8551),
        "PSMB" to (-6.2747 to 106.8453),
        "PSM" to (-6.2844 to 106.8442),
        "TNT" to (-6.3072 to 106.8390),
        "LNA" to (-6.3308 to 106.8350),
        "UP" to (-6.3392 to 106.8344),
        "UI" to (-6.3606 to 106.8318),
        "POC" to (-6.3693 to 106.8322),
        "DPB" to (-6.3910 to 106.8216),
        "DP" to (-6.4049 to 106.8172),
        "CTA" to (-6.4488 to 106.8024),
        "BJD" to (-6.4933 to 106.7948),
        "CLT" to (-6.5369 to 106.8062),
        "BOO" to (-6.5957 to 106.7905),
        "CBN" to (-6.4633 to 106.8529),
        "NMO" to (-6.4601 to 106.9114),
        // Cikarang Loop Line
        "KPB" to (-6.1322 to 106.8286),
        "RJW" to (-6.1449 to 106.8370),
        "KMO" to (-6.1617 to 106.8415),
        "PSE" to (-6.1749 to 106.8443),
        "GST" to (-6.1856 to 106.8508),
        "KMT" to (-6.1934 to 106.8562),
        "POK" to (-6.2089 to 106.8619),
        "JNG" to (-6.2151 to 106.8703),
        "KLD" to (-6.2133 to 106.8994),
        "BUA" to (-6.2154 to 106.9234),
        "KLDB" to (-6.2178 to 106.9401),
        "CUK" to (-6.2194 to 106.9524),
        "KRI" to (-6.2266 to 106.9765),
        "BKS" to (-6.2361 to 106.9992),
        "BKST" to (-6.2403 to 107.0185),
        "TB" to (-6.2584 to 107.0566),
        "CIT" to (-6.2618 to 107.0846),
        "TLM" to (-6.2602 to 107.1149),
        "CKR" to (-6.2554 to 107.1453),
        "MTM" to (-6.2082 to 106.8398),
        "SUD" to (-6.2024 to 106.8235),
        "BNI" to (-6.2007 to 106.8188),
        "KRT" to (-6.2008 to 106.8161),
        "THB" to (-6.1857 to 106.8109),
        "DU" to (-6.1554 to 106.8013),
        "AK" to (-6.1449 to 106.8007),
        // Rangkasbitung Line
        "PLM" to (-6.2073 to 106.7975),
        "KBY" to (-6.2371 to 106.7825),
        "PDJ" to (-6.2775 to 106.7438),
        "JMU" to (-6.2995 to 106.7202),
        "SDM" to (-6.3065 to 106.7042),
        "RU" to (-6.3155 to 106.6766),
        "SRP" to (-6.3199 to 106.6656),
        "CSK" to (-6.3247 to 106.6410),
        "CCY" to (-6.3352 to 106.6094),
        "PRP" to (-6.3448 to 106.5697),
        "CJT" to (-6.3519 to 106.5096),
        "DAR" to (-6.3408 to 106.4694),
        "TEJ" to (-6.3340 to 106.4301),
        "TGS" to (-6.3287 to 106.4027),
        "CKY" to (-6.3270 to 106.3700),
        "MJ" to (-6.3338 to 106.3958),
        "CTR" to (-6.3422 to 106.3388),
        "RK" to (-6.3526 to 106.2512),
        // Tangerang Line
        "GRG" to (-6.1618 to 106.7889),
        "PSG" to (-6.1616 to 106.7717),
        "TKO" to (-6.1597 to 106.7595),
        "BOI" to (-6.1583 to 106.7366),
        "RW" to (-6.1591 to 106.7235),
        "KDS" to (-6.1639 to 106.7034),
        "PI" to (-6.1695 to 106.6826),
        "BPR" to (-6.1704 to 106.6644),
        "TTI" to (-6.1759 to 106.6458),
        "TNG" to (-6.1765 to 106.6331),
        // Tanjung Priok Line
        "AC" to (-6.1277 to 106.8453),
        "TPK" to (-6.1107 to 106.8813)
    )

    @SuppressLint("MissingPermission")
    fun getOneShotLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }

    fun findNearestStations(
        lat: Double,
        lng: Double,
        repo: ScheduleRepository,
        limit: Int = 3
    ): List<NearbyStation> {
        return stationCoords.entries
            .map { (code, pair) ->
                NearbyStation(
                    code = code,
                    name = repo.getStationName(code),
                    distanceKm = haversineKm(lat, lng, pair.first, pair.second)
                )
            }
            .sortedBy { it.distanceKm }
            .take(limit)
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
