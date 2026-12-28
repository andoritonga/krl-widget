package com.ando.krlwidget.data

data class StationHubGuide(
    val platforms: String,
    val intermodal: List<String>
)

object StationHubDirectory {
    private val guides: Map<String, StationHubGuide> = mapOf(
        "MRI" to StationHubGuide(
            platforms = "Lt. 1 Peron 6–7: Cikarang / Angke / Kp. Bandan  •  Lt. 2 Peron 9–10: Bogor / Jakarta Kota",
            intermodal = listOf("KA Bandara", "TransJakarta")
        ),
        "THB" to StationHubGuide(
            platforms = "Peron 2: Angke / Kp. Bandan  •  Peron 3: Manggarai / Cikarang  •  Peron 5–6: Rangkasbitung",
            intermodal = listOf("TransJakarta", "JakLingko")
        ),
        "SUD" to StationHubGuide(
            platforms = "Peron 1: Tanah Abang / Angke  •  Peron 2: Manggarai / Bekasi / Cikarang",
            intermodal = listOf("MRT Dukuh Atas", "LRT Jabodebek", "KA Bandara", "TransJakarta")
        ),
        "DU" to StationHubGuide(
            platforms = "Peron 1–2: Cikarang Loop  •  Peron 5: Tangerang Line",
            intermodal = listOf("KA Bandara", "JakLingko")
        ),
        "JAKK" to StationHubGuide(
            platforms = "Peron 8: Tanjung Priok Line  •  Peron 9–12: Bogor Line",
            intermodal = listOf("TransJakarta Koridor 1")
        ),
        "JNG" to StationHubGuide(
            platforms = "Peron 3–4: Cikarang / Bekasi  •  Peron 5–6: Pasar Senen / Manggarai",
            intermodal = listOf("KA Jarak Jauh", "TransJakarta")
        ),
        "KPB" to StationHubGuide(
            platforms = "Peron Atas: Tanjung Priok Line  •  Peron Bawah: Cikarang Loop (via PSE / via MRI)",
            intermodal = listOf("TransJakarta")
        ),
        "BKS" to StationHubGuide(
            platforms = "Peron 1–2: Jakarta / Manggarai / Pasar Senen  •  Peron 3–4: Cikarang",
            intermodal = listOf("Trans Patriot", "Bus Bekasi")
        ),
        "BOO" to StationHubGuide(
            platforms = "Peron 1–8: Keberangkatan Bogor → Jakarta Kota / Manggarai",
            intermodal = listOf("Biskita Trans Pakuan")
        ),
        "CW" to StationHubGuide(
            platforms = "Peron 1: Jakarta Kota  •  Peron 2: Depok / Bogor",
            intermodal = listOf("LRT Cikoko", "TransJakarta")
        ),
        "BPR" to StationHubGuide(
            platforms = "Peron 1: Duri  •  Peron 2: Tangerang",
            intermodal = listOf("KA Bandara Soekarno-Hatta")
        ),
        "KBY" to StationHubGuide(
            platforms = "Peron 1: Tanah Abang  •  Peron 2: Serpong / Rangkasbitung",
            intermodal = listOf("TransJakarta Koridor 8 & 13")
        ),
        "RU" to StationHubGuide(
            platforms = "Peron 1: Tanah Abang  •  Peron 2: Serpong / Parung Panjang / Rangkasbitung",
            intermodal = listOf("BSD Link")
        ),
        "PSE" to StationHubGuide(
            platforms = "Peron KRL: Cikarang Loop via Rajawali / Jatinegara",
            intermodal = listOf("KA Jarak Jauh", "TransJakarta")
        )
    )

    fun getGuide(stationCode: String): StationHubGuide? = guides[stationCode]
}
