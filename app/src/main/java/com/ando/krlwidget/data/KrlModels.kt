package com.ando.krlwidget.data

import android.graphics.Color
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

enum class KrlLine(
    val id: String,
    val displayName: String,
    val shortName: String,
    val colorHex: String
) {
    ALL("all", "Semua", "Semua", "#2225B5"),
    BOGOR("bogor", "Bogor Line", "Bogor", "#DC2626"),
    CIKARANG("cikarang", "Cikarang Line", "Cikarang", "#2563EB"),
    RANGKAS("rangkas", "Rangkasbitung", "Rangkas", "#16A34A"),
    TANGERANG("tangerang", "Tangerang Line", "Tangerang", "#92400E"),
    PRIOK("priok", "Tanjung Priok", "Tj. Priok", "#E91E78");

    fun colorInt(): Int = Color.parseColor(colorHex)

    companion object {
        fun fromId(id: String?): KrlLine = entries.firstOrNull { it.id == id } ?: CIKARANG
    }
}

enum class CrowdLevel(val label: String) {
    LANCAR("Lancar"),
    SEDANG("Sedang"),
    PADAT("Padat")
}

enum class UrgencyLevel {
    CRITICAL, // <= 3 min
    HURRY,    // 4..10 min
    SAFE,     // > 10 min
    TOMORROW
}

data class StationInfo(
    val code: String,
    val name: String,
    val lines: List<KrlLine>
)

data class TrainStop(
    val stationCode: String,
    val stationName: String,
    val timeWib: String,
    val minuteOfDay: Int
)

data class GapekaTrain(
    val id: String,
    val line: KrlLine,
    val relasi: String,
    val originCode: String,
    val destCode: String,
    val note: String,
    val stops: List<TrainStop>
) {
    fun isCancelledOnWeekend(): Boolean {
        return note.contains("Batal", ignoreCase = true) &&
            (note.contains("Sabtu", ignoreCase = true) || note.contains("Minggu", ignoreCase = true))
    }

    fun shortKaNumber(): String {
        val slash = id.indexOf('/')
        return if (slash > 0) id.substring(0, slash) else id
    }
}

data class DepartureItem(
    val train: GapekaTrain,
    val originCode: String,
    val originName: String,
    val destCode: String,
    val destName: String,
    val departureTimeWib: String,
    val departureMinuteOfDay: Int,
    val arrivalTimeWib: String?,
    val travelMinutes: Int?,
    val minutesUntil: Int,
    val isTomorrow: Boolean,
    val isLastTrainToday: Boolean,
    val platform: String,
    val crowd: CrowdLevel,
    val fare: String,
    val nextSameDestMinutes: Int?,
    val originStopIndex: Int
) {
    fun urgency(): UrgencyLevel = when {
        isTomorrow -> UrgencyLevel.TOMORROW
        minutesUntil <= 3 -> UrgencyLevel.CRITICAL
        minutesUntil <= 10 -> UrgencyLevel.HURRY
        else -> UrgencyLevel.SAFE
    }

    fun countdownNumber(): String = when {
        isTomorrow -> "Besok"
        minutesUntil <= 0 -> "0"
        minutesUntil < 60 -> "$minutesUntil"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "${h}j" else "${h}j ${m}m"
        }
    }

    fun countdownUnit(): String = when {
        isTomorrow -> ""
        minutesUntil < 60 -> "mnt"
        else -> ""
    }

    fun countdownCompact(): String = when {
        isTomorrow -> "Besok"
        minutesUntil <= 0 -> "Sekarang"
        minutesUntil < 60 -> "$minutesUntil mnt"
        else -> {
            val h = minutesUntil / 60
            val m = minutesUntil % 60
            if (m == 0) "${h} jam" else "${h}j ${m}m"
        }
    }

    fun statusLabel(): String = when {
        isLastTrainToday -> "KA Terakhir"
        urgency() == UrgencyLevel.CRITICAL -> "Mepet!"
        urgency() == UrgencyLevel.HURRY -> "Siap-siap"
        train.note.contains("Full Racket", ignoreCase = true) -> "Full Racket"
        else -> "Tepat Waktu"
    }

    fun travelSummary(): String? {
        val arr = arrivalTimeWib ?: return null
        val dur = travelMinutes ?: return null
        return "$departureTimeWib → $arr ($dur mnt)"
    }
}

data class TransitRouteOption(
    val leg1: DepartureItem,
    val leg2: DepartureItem,
    val hubCode: String,
    val hubName: String,
    val arriveHubWib: String,
    val waitMinutes: Int,
    val totalMinutes: Int
)

data class FavoriteRoute(
    val originCode: String,
    val destCode: String // "*" means Semua Tujuan
)

data class LiveTrainPosition(
    val train: GapekaTrain,
    val fromCode: String,
    val fromName: String,
    val toCode: String,
    val toName: String,
    val segmentProgress: Float, // 0f..1f
    val currentStopIndex: Int,
    val minutesToNextStop: Int
)

data class ActiveTrip(
    val trainId: String,
    val lineId: String,
    val originCode: String,
    val alightCode: String
)

object CommuteTimeResolver {
    val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    fun nowWib(): ZonedDateTime = ZonedDateTime.now(WIB_ZONE)

    fun isWeekend(now: ZonedDateTime = nowWib()): Boolean {
        return now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
    }

    fun parseHHmm(hhmm: String): Int {
        val parts = hhmm.split(":")
        if (parts.size != 2) return 0
        val h = parts[0].toIntOrNull() ?: 0
        val m = parts[1].toIntOrNull() ?: 0
        return ((h * 60 + m) % 1440 + 1440) % 1440
    }

    fun formatHHmm(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = (normalized / 60).toString().padStart(2, '0')
        val m = (normalized % 60).toString().padStart(2, '0')
        return "$h:$m"
    }

    fun greetingFor(now: ZonedDateTime = nowWib()): String {
        val h = now.hour
        return when {
            h in 4..10 -> "Selamat Pagi,"
            h in 11..14 -> "Selamat Siang,"
            h in 15..17 -> "Selamat Sore,"
            else -> "Selamat Malam,"
        }
    }
}
