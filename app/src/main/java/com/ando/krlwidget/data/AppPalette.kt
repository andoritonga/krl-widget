package com.ando.krlwidget.data

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.annotation.DrawableRes
import com.ando.krlwidget.R

data class PaletteSpec(
    val bgStart: Int,
    val bgMid: Int,
    val bgEnd: Int,
    val accent: Int,
    val accentInk: Int,
    val accentSoft: Int,
    val glassFill: Int,
    val glassHeroFill: Int,
    val glassNavFill: Int,
    val glassSheen: Int,
    val glassBorder: Int,
    val glassHeroBorder: Int,
    val bannerStart: Int,
    val bannerEnd: Int
)

enum class AppPalette(
    val id: String,
    val label: String,
    val swatchLight: Int,
    val swatchDark: Int,
    @DrawableRes val widgetCardDrawable: Int
) {
    SUICA_MOSS(
        id = "suica_moss",
        label = "Suica Moss",
        swatchLight = Color.parseColor("#1E7A56"),
        swatchDark = Color.parseColor("#54DB9F"),
        widgetCardDrawable = R.drawable.widget_card_bg
    ),
    TERRACOTTA(
        id = "terracotta",
        label = "Terracotta",
        swatchLight = Color.parseColor("#C8553D"),
        swatchDark = Color.parseColor("#E87A5D"),
        widgetCardDrawable = R.drawable.widget_card_bg_terracotta
    ),
    NORDIC_SAGE(
        id = "nordic_sage",
        label = "Nordic Sage",
        swatchLight = Color.parseColor("#2F6F62"),
        swatchDark = Color.parseColor("#5AC2AD"),
        widgetCardDrawable = R.drawable.widget_card_bg_sage
    ),
    GRAPHITE_AMBER(
        id = "graphite_amber",
        label = "Graphite",
        swatchLight = Color.parseColor("#C97A10"),
        swatchDark = Color.parseColor("#F5B041"),
        widgetCardDrawable = R.drawable.widget_card_bg_amber
    );

    fun spec(isDark: Boolean): PaletteSpec = when (this) {
        SUICA_MOSS -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F7F5EE"),
            bgMid = Color.parseColor("#EEF1E8"),
            bgEnd = Color.parseColor("#E1EBE4"),
            accent = Color.parseColor("#1E7A56"),
            accentInk = Color.parseColor("#186A4A"),
            accentSoft = Color.parseColor("#DDF2E8"),
            glassFill = Color.parseColor("#C8FFFFFF"),
            glassHeroFill = Color.parseColor("#D6FCFFFD"),
            glassNavFill = Color.parseColor("#DCFFFEFA"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#521E7A56"),
            bannerStart = Color.parseColor("#1E7A56"),
            bannerEnd = Color.parseColor("#13543B")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#0F1411"),
            bgMid = Color.parseColor("#141C17"),
            bgEnd = Color.parseColor("#1A261F"),
            accent = Color.parseColor("#289368"),
            accentInk = Color.parseColor("#54DB9F"),
            accentSoft = Color.parseColor("#1A3B2C"),
            glassFill = Color.parseColor("#BA1E2822"),
            glassHeroFill = Color.parseColor("#CC1E2C24"),
            glassNavFill = Color.parseColor("#DC17201B"),
            glassSheen = Color.parseColor("#248BE5B8"),
            glassBorder = Color.parseColor("#2E8BE5B8"),
            glassHeroBorder = Color.parseColor("#524CD49A"),
            bannerStart = Color.parseColor("#289368"),
            bannerEnd = Color.parseColor("#165E41")
        )

        TERRACOTTA -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F8F4EF"),
            bgMid = Color.parseColor("#F2EAE0"),
            bgEnd = Color.parseColor("#EBE0D4"),
            accent = Color.parseColor("#C8553D"),
            accentInk = Color.parseColor("#B0442E"),
            accentSoft = Color.parseColor("#FAE4DF"),
            glassFill = Color.parseColor("#C8FFFDF9"),
            glassHeroFill = Color.parseColor("#D8FFFAF5"),
            glassNavFill = Color.parseColor("#DCFFFDF9"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#52C8553D"),
            bannerStart = Color.parseColor("#C8553D"),
            bannerEnd = Color.parseColor("#9A3A26")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#171311"),
            bgMid = Color.parseColor("#1F1916"),
            bgEnd = Color.parseColor("#271F1A"),
            accent = Color.parseColor("#D9644A"),
            accentInk = Color.parseColor("#F08B71"),
            accentSoft = Color.parseColor("#3D221B"),
            glassFill = Color.parseColor("#BA2A211D"),
            glassHeroFill = Color.parseColor("#CC30251F"),
            glassNavFill = Color.parseColor("#DC201A17"),
            glassSheen = Color.parseColor("#24F08B71"),
            glassBorder = Color.parseColor("#2EF08B71"),
            glassHeroBorder = Color.parseColor("#52E87A5D"),
            bannerStart = Color.parseColor("#C8553D"),
            bannerEnd = Color.parseColor("#8A3422")
        )

        NORDIC_SAGE -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#EEF3F1"),
            bgMid = Color.parseColor("#E6EEEB"),
            bgEnd = Color.parseColor("#DAE6E1"),
            accent = Color.parseColor("#2F6F62"),
            accentInk = Color.parseColor("#245C51"),
            accentSoft = Color.parseColor("#DCEFE9"),
            glassFill = Color.parseColor("#C8FFFFFF"),
            glassHeroFill = Color.parseColor("#D8F8FCFA"),
            glassNavFill = Color.parseColor("#DCFAFCFB"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#522F6F62"),
            bannerStart = Color.parseColor("#2F6F62"),
            bannerEnd = Color.parseColor("#1E4D44")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#121817"),
            bgMid = Color.parseColor("#17201E"),
            bgEnd = Color.parseColor("#1D2927"),
            accent = Color.parseColor("#3B8D7D"),
            accentInk = Color.parseColor("#5AC2AD"),
            accentSoft = Color.parseColor("#1C3833"),
            glassFill = Color.parseColor("#BA1F2B29"),
            glassHeroFill = Color.parseColor("#CC21312E"),
            glassNavFill = Color.parseColor("#DC182220"),
            glassSheen = Color.parseColor("#245AC2AD"),
            glassBorder = Color.parseColor("#2E5AC2AD"),
            glassHeroBorder = Color.parseColor("#525AC2AD"),
            bannerStart = Color.parseColor("#358273"),
            bannerEnd = Color.parseColor("#1D4E45")
        )

        GRAPHITE_AMBER -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F5F4F0"),
            bgMid = Color.parseColor("#EEEDE7"),
            bgEnd = Color.parseColor("#E5E3DA"),
            accent = Color.parseColor("#C97A10"),
            accentInk = Color.parseColor("#A86308"),
            accentSoft = Color.parseColor("#FAECD6"),
            glassFill = Color.parseColor("#CCFFFFFF"),
            glassHeroFill = Color.parseColor("#DCFFFEFA"),
            glassNavFill = Color.parseColor("#E0FFFEFA"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#52C97A10"),
            bannerStart = Color.parseColor("#C97A10"),
            bannerEnd = Color.parseColor("#935607")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#141413"),
            bgMid = Color.parseColor("#1A1917"),
            bgEnd = Color.parseColor("#22201C"),
            accent = Color.parseColor("#D98C1A"),
            accentInk = Color.parseColor("#F5B041"),
            accentSoft = Color.parseColor("#3B2C12"),
            glassFill = Color.parseColor("#BA252421"),
            glassHeroFill = Color.parseColor("#CC2B2924"),
            glassNavFill = Color.parseColor("#DC1C1B19"),
            glassSheen = Color.parseColor("#24F5B041"),
            glassBorder = Color.parseColor("#2EF5B041"),
            glassHeroBorder = Color.parseColor("#52F5B041"),
            bannerStart = Color.parseColor("#C97A10"),
            bannerEnd = Color.parseColor("#8C5208")
        )
    }

    fun buildLiquidCanvasDrawable(isDark: Boolean): GradientDrawable {
        val s = spec(isDark)
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(s.bgStart, s.bgMid, s.bgEnd)
        )
    }

    fun buildGlassDrawable(isDark: Boolean, radiusPx: Float, isHero: Boolean, strokePx: Int): LayerDrawable {
        val s = spec(isDark)
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(if (isHero) s.glassHeroFill else s.glassFill)
            cornerRadius = radiusPx
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(s.glassSheen, Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setStroke(strokePx, if (isHero) s.glassHeroBorder else s.glassBorder)
        }
        return LayerDrawable(arrayOf(base, sheen))
    }

    fun buildNavGlassDrawable(isDark: Boolean, radiusPx: Float, strokePx: Int): LayerDrawable {
        val s = spec(isDark)
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(s.glassNavFill)
            cornerRadius = radiusPx
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(s.glassSheen, Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setStroke(strokePx, s.glassBorder)
        }
        return LayerDrawable(arrayOf(base, sheen))
    }

    fun buildBannerDrawable(isDark: Boolean, radiusPx: Float): GradientDrawable {
        val s = spec(isDark)
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(s.bannerStart, s.bannerEnd)
        ).apply {
            cornerRadius = radiusPx
        }
    }

    fun buildSoftChipDrawable(isDark: Boolean, radiusPx: Float): GradientDrawable {
        val s = spec(isDark)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(s.accentSoft)
            cornerRadius = radiusPx
        }
    }

    companion object {
        fun fromId(id: String?): AppPalette =
            entries.firstOrNull { it.id == id } ?: SUICA_MOSS

        fun isNightMode(context: Context): Boolean =
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
    }
}
