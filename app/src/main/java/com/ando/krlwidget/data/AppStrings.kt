package com.ando.krlwidget.data

import java.time.ZonedDateTime

object AppStrings {
    const val LANG_ID = "id"
    const val LANG_EN = "en"

    fun isEn(lang: String): Boolean = lang == LANG_EN

    fun greeting(lang: String, now: ZonedDateTime = CommuteTimeResolver.nowWib()): String {
        val h = now.hour
        return if (isEn(lang)) {
            when {
                h in 4..11 -> "Good Morning,"
                h in 12..16 -> "Good Afternoon,"
                h in 17..20 -> "Good Evening,"
                else -> "Good Night,"
            }
        } else {
            when {
                h in 4..10 -> "Selamat Pagi,"
                h in 11..14 -> "Selamat Siang,"
                h in 15..17 -> "Selamat Sore,"
                else -> "Selamat Malam,"
            }
        }
    }

    fun t(lang: String, idText: String, enText: String): String =
        if (isEn(lang)) enText else idText
}
