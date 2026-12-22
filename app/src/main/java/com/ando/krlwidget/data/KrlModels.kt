package com.ando.krlwidget.data

import java.time.ZoneId
import java.time.ZonedDateTime

enum class CommuteMode {
    BERANGKAT,
    PULANG
}

enum class CommuteRoute(
    val stationCode: String,
    val stationName: String,
    val chipLabel: String,
    val destinationLabel: String,
    val mode: CommuteMode
) {
    TLM_BERANGKAT(
        stationCode = "TLM",
        stationName = "Metland Telagamurni",
        chipLabel = "Telagamurni",
        destinationLabel = "Angke / Kp. Bandan (via MRI)",
        mode = CommuteMode.BERANGKAT
    ),
    KLDB_PULANG(
        stationCode = "KLDB",
        stationName = "Klender Baru",
        chipLabel = "Klender Baru",
        destinationLabel = "Cikarang",
        mode = CommuteMode.PULANG
    ),
    THB_PULANG(
        stationCode = "THB",
        stationName = "Tanah Abang",
        chipLabel = "Tn. Abang",
        destinationLabel = "Cikarang",
        mode = CommuteMode.PULANG
    ),
    RU_PULANG(
        stationCode = "RU",
        stationName = "Rawa Buntu",
        chipLabel = "Rawa Buntu",
        destinationLabel = "Tanah Abang",
        mode = CommuteMode.PULANG
    );

    companion object {
        val PULANG_ROUTES = listOf(KLDB_PULANG, THB_PULANG, RU_PULANG)

        fun fromStationCode(code: String?): CommuteRoute {
            return entries.firstOrNull { it.stationCode == code } ?: KLDB_PULANG
        }
    }
}

data class TrainSchedule(
    val trainId: String,
    val destId: String,
    val route: String,
    val timeWib: String,
    val viaMri: Boolean
) {
    fun departureMinuteOfDay(): Int {
        val parts = timeWib.split(":")
        if (parts.size != 2) return 0
        val h = parts[0].toIntOrNull() ?: 0
        val m = parts[1].toIntOrNull() ?: 0
        return h * 60 + m
    }
}

data class UpcomingTrain(
    val schedule: TrainSchedule,
    val minutesUntil: Int,
    val isTomorrow: Boolean
) {
    fun destinationDisplay(): String = when (schedule.destId) {
        "AK" -> "Angke • via MRI"
        "KPB" -> if (schedule.viaMri) "Kp. Bandan • via MRI" else "Kp. Bandan"
        "CKR" -> "Cikarang"
        "THB" -> "Tanah Abang"
        else -> schedule.destId
    }

    fun countdownDisplay(): String = when {
        isTomorrow -> "Besok"
        minutesUntil <= 0 -> "Sekarang"
        minutesUntil < 60 -> "$minutesUntil mnt"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "${h}j" else "${h}j ${m}m"
        }
    }
}

object CommuteTimeResolver {
    val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    fun nowWib(): ZonedDateTime = ZonedDateTime.now(WIB_ZONE)

    /**
     * 01:00 - 11:59 WIB -> BERANGKAT (Metland Telagamurni -> Angke / Kp. Bandan via Manggarai)
     * 12:00 - 00:59 WIB -> PULANG (Klender Baru / Tn. Abang -> Cikarang, atau Rawa Buntu -> Tn. Abang)
     */
    fun autoModeFor(now: ZonedDateTime = nowWib()): CommuteMode {
        val hour = now.hour
        return if (hour in 1..11) CommuteMode.BERANGKAT else CommuteMode.PULANG
    }

    /**
     * Identifier for the current auto time window so manual overrides automatically
     * reset once the clock crosses 01:00 or 12:00 WIB.
     */
    fun windowKeyFor(now: ZonedDateTime = nowWib()): String {
        val mode = autoModeFor(now)
        val date = if (now.hour == 0) now.toLocalDate().minusDays(1) else now.toLocalDate()
        return "${date}_${mode.name}"
    }
}
