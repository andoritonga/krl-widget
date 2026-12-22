package com.ando.krlwidget.data

import java.time.ZoneId
import java.time.ZonedDateTime

enum class CommuteMode {
    BERANGKAT,
    PULANG
}

enum class UrgencyLevel {
    CRITICAL, // <= 3 min
    HURRY,    // 4..10 min
    SAFE,     // > 10 min
    TOMORROW
}

enum class CommuteRoute(
    val stationCode: String,
    val stationName: String,
    val chipLabel: String,
    val shortCodeLabel: String,
    val destinationLabel: String,
    val mode: CommuteMode
) {
    TLM_BERANGKAT(
        stationCode = "TLM",
        stationName = "Metland Telagamurni",
        chipLabel = "Telagamurni",
        shortCodeLabel = "TLM",
        destinationLabel = "Angke / Kp. Bandan (via MRI)",
        mode = CommuteMode.BERANGKAT
    ),
    KLDB_PULANG(
        stationCode = "KLDB",
        stationName = "Klender Baru",
        chipLabel = "Klender Baru",
        shortCodeLabel = "KLDB",
        destinationLabel = "Cikarang",
        mode = CommuteMode.PULANG
    ),
    THB_PULANG(
        stationCode = "THB",
        stationName = "Tanah Abang",
        chipLabel = "Tn. Abang",
        shortCodeLabel = "THB",
        destinationLabel = "Cikarang",
        mode = CommuteMode.PULANG
    ),
    RU_PULANG(
        stationCode = "RU",
        stationName = "Rawa Buntu",
        chipLabel = "Rawa Buntu",
        shortCodeLabel = "RU",
        destinationLabel = "Tanah Abang",
        mode = CommuteMode.PULANG
    ),
    SUD_PULANG(
        stationCode = "SUD",
        stationName = "Sudirman",
        chipLabel = "Sudirman",
        shortCodeLabel = "SUD",
        destinationLabel = "Cikarang",
        mode = CommuteMode.PULANG
    );

    companion object {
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
    val arrivesWib: String? = null,
    val viaMri: Boolean = false
) {
    fun departureMinuteOfDay(): Int = parseHHmm(timeWib)

    fun arrivalMinuteOfDay(): Int? = arrivesWib?.takeIf { it.isNotBlank() }?.let { parseHHmm(it) }

    companion object {
        fun parseHHmm(hhmm: String): Int {
            val parts = hhmm.split(":")
            if (parts.size != 2) return 0
            val h = parts[0].toIntOrNull() ?: 0
            val m = parts[1].toIntOrNull() ?: 0
            return (h * 60 + m) % (24 * 60)
        }

        fun formatHHmm(totalMinutes: Int): String {
            val normalized = ((totalMinutes % 1440) + 1440) % 1440
            val h = (normalized / 60).toString().padStart(2, '0')
            val m = (normalized % 60).toString().padStart(2, '0')
            return "$h:$m"
        }
    }
}

data class TransitConnection(
    val arriveThbWib: String,
    val connectingTrain: TrainSchedule,
    val waitMinutes: Int
)

data class UpcomingTrain(
    val schedule: TrainSchedule,
    val minutesUntil: Int,
    val isTomorrow: Boolean
) {
    fun urgency(): UrgencyLevel = when {
        isTomorrow -> UrgencyLevel.TOMORROW
        minutesUntil <= 3 -> UrgencyLevel.CRITICAL
        minutesUntil <= 10 -> UrgencyLevel.HURRY
        else -> UrgencyLevel.SAFE
    }

    fun urgencyLabel(): String = when (urgency()) {
        UrgencyLevel.CRITICAL -> "Mepet!"
        UrgencyLevel.HURRY -> "Siap-siap"
        UrgencyLevel.SAFE -> "Santai"
        UrgencyLevel.TOMORROW -> "Besok"
    }

    fun destinationDisplay(): String = when (schedule.destId) {
        "AK" -> "Angke • via MRI"
        "KPB" -> if (schedule.viaMri) "Kp. Bandan • via MRI" else "Kp. Bandan"
        "CKR" -> "Cikarang"
        "THB" -> "Tanah Abang"
        else -> schedule.destId
    }

    fun shortDestinationDisplay(): String = when (schedule.destId) {
        "AK" -> "Angke"
        "KPB" -> "Kp. Bandan"
        "CKR" -> "Cikarang"
        "THB" -> "Tn. Abang"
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

    fun countdownVerboseDisplay(): String = when {
        isTomorrow -> "Besok • ${schedule.timeWib}"
        minutesUntil <= 0 -> "Berangkat sekarang"
        minutesUntil < 60 -> "$minutesUntil mnt lagi"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "${h} jam lagi" else "${h}j ${m}m lagi"
        }
    }
}

object CommuteTimeResolver {
    val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    fun nowWib(): ZonedDateTime = ZonedDateTime.now(WIB_ZONE)

    /**
     * Default:
     * 01:00 - 11:59 WIB -> BERANGKAT
     * 12:00 - 00:59 WIB -> PULANG
     */
    fun autoModeFor(
        now: ZonedDateTime = nowWib(),
        berangkatStartHour: Int = 1,
        pulangStartHour: Int = 12
    ): CommuteMode {
        val hour = now.hour
        val isBerangkat = if (berangkatStartHour < pulangStartHour) {
            hour in berangkatStartHour until pulangStartHour
        } else {
            hour >= berangkatStartHour || hour < pulangStartHour
        }
        return if (isBerangkat) CommuteMode.BERANGKAT else CommuteMode.PULANG
    }

    fun windowKeyFor(
        now: ZonedDateTime = nowWib(),
        berangkatStartHour: Int = 1,
        pulangStartHour: Int = 12
    ): String {
        val mode = autoModeFor(now, berangkatStartHour, pulangStartHour)
        val date = if (now.hour < berangkatStartHour) now.toLocalDate().minusDays(1) else now.toLocalDate()
        return "${date}_${mode.name}_${berangkatStartHour}_${pulangStartHour}"
    }
}
