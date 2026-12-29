package com.ando.krlwidget.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.annotation.DrawableRes
import androidx.annotation.StyleRes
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
    @DrawableRes val widgetCardDrawable: Int,
    @StyleRes val themeResId: Int,
    val launcherAliasName: String,
    val launcherIconRes: Int
) {
    SUICA_MOSS(
        id = "suica_moss",
        label = "Moss",
        swatchLight = Color.parseColor("#1E7A56"),
        swatchDark = Color.parseColor("#54DB9F"),
        widgetCardDrawable = R.drawable.widget_card_bg,
        themeResId = R.style.Theme_KRLWidget_Moss,
        launcherAliasName = "com.ando.krlwidget.LauncherMoss",
        launcherIconRes = R.mipmap.ic_launcher
    ),
    CRIMSON(
        id = "crimson",
        label = "Crimson",
        swatchLight = Color.parseColor("#B8293D"),
        swatchDark = Color.parseColor("#F26B7A"),
        widgetCardDrawable = R.drawable.widget_card_bg_crimson,
        themeResId = R.style.Theme_KRLWidget_Crimson,
        launcherAliasName = "com.ando.krlwidget.LauncherCrimson",
        launcherIconRes = R.mipmap.ic_launcher_crimson
    ),
    PLUM(
        id = "plum",
        label = "Plum",
        swatchLight = Color.parseColor("#7B3F8C"),
        swatchDark = Color.parseColor("#C68BFF"),
        widgetCardDrawable = R.drawable.widget_card_bg_plum,
        themeResId = R.style.Theme_KRLWidget_Plum,
        launcherAliasName = "com.ando.krlwidget.LauncherPlum",
        launcherIconRes = R.mipmap.ic_launcher_plum
    ),
    MONO(
        id = "mono",
        label = "Mono",
        swatchLight = Color.parseColor("#27272A"),
        swatchDark = Color.parseColor("#F4F4F5"),
        widgetCardDrawable = R.drawable.widget_card_bg_mono,
        themeResId = R.style.Theme_KRLWidget_Mono,
        launcherAliasName = "com.ando.krlwidget.LauncherMono",
        launcherIconRes = R.mipmap.ic_launcher_mono
    );

    fun spec(isDark: Boolean): PaletteSpec = when (this) {
        SUICA_MOSS -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F7F5EE"),
            bgMid = Color.parseColor("#ECF2EA"),
            bgEnd = Color.parseColor("#DCEAE1"),
            accent = Color.parseColor("#1E7A56"),
            accentInk = Color.parseColor("#186A4A"),
            accentSoft = Color.parseColor("#DDF2E8"),
            glassFill = Color.parseColor("#C8FFFFFF"),
            glassHeroFill = Color.parseColor("#D8F7FFF9"),
            glassNavFill = Color.parseColor("#DCFFFEFA"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#581E7A56"),
            bannerStart = Color.parseColor("#1E7A56"),
            bannerEnd = Color.parseColor("#13543B")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#0E1511"),
            bgMid = Color.parseColor("#131F18"),
            bgEnd = Color.parseColor("#192B21"),
            accent = Color.parseColor("#289368"),
            accentInk = Color.parseColor("#54DB9F"),
            accentSoft = Color.parseColor("#183B2B"),
            glassFill = Color.parseColor("#BE1C2A22"),
            glassHeroFill = Color.parseColor("#D01E3026"),
            glassNavFill = Color.parseColor("#E015201A"),
            glassSheen = Color.parseColor("#268BE5B8"),
            glassBorder = Color.parseColor("#348BE5B8"),
            glassHeroBorder = Color.parseColor("#5C54DB9F"),
            bannerStart = Color.parseColor("#289368"),
            bannerEnd = Color.parseColor("#14593D")
        )

        CRIMSON -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#FCF5F5"),
            bgMid = Color.parseColor("#F8EAEB"),
            bgEnd = Color.parseColor("#F2DCDF"),
            accent = Color.parseColor("#B8293D"),
            accentInk = Color.parseColor("#9E1F32"),
            accentSoft = Color.parseColor("#FCE0E4"),
            glassFill = Color.parseColor("#C8FFFFFF"),
            glassHeroFill = Color.parseColor("#DCFFF8F9"),
            glassNavFill = Color.parseColor("#E0FFFDFD"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#58B8293D"),
            bannerStart = Color.parseColor("#B8293D"),
            bannerEnd = Color.parseColor("#821828")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#180E10"),
            bgMid = Color.parseColor("#231317"),
            bgEnd = Color.parseColor("#2E181E"),
            accent = Color.parseColor("#C93449"),
            accentInk = Color.parseColor("#F26B7A"),
            accentSoft = Color.parseColor("#421922"),
            glassFill = Color.parseColor("#BE2E1A1F"),
            glassHeroFill = Color.parseColor("#D0361E24"),
            glassNavFill = Color.parseColor("#E0221317"),
            glassSheen = Color.parseColor("#26F26B7A"),
            glassBorder = Color.parseColor("#34F26B7A"),
            glassHeroBorder = Color.parseColor("#5CF26B7A"),
            bannerStart = Color.parseColor("#B8293D"),
            bannerEnd = Color.parseColor("#7A1625")
        )

        PLUM -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F9F5FC"),
            bgMid = Color.parseColor("#F1E9F8"),
            bgEnd = Color.parseColor("#E7DBF2"),
            accent = Color.parseColor("#7B3F8C"),
            accentInk = Color.parseColor("#652F75"),
            accentSoft = Color.parseColor("#EFE0FA"),
            glassFill = Color.parseColor("#C8FFFFFF"),
            glassHeroFill = Color.parseColor("#DCFCF8FF"),
            glassNavFill = Color.parseColor("#E0FEFCFF"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#88FFFFFF"),
            glassHeroBorder = Color.parseColor("#587B3F8C"),
            bannerStart = Color.parseColor("#7B3F8C"),
            bannerEnd = Color.parseColor("#532461")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#140F1A"),
            bgMid = Color.parseColor("#1C1425"),
            bgEnd = Color.parseColor("#251A31"),
            accent = Color.parseColor("#8E4BA3"),
            accentInk = Color.parseColor("#C68BFF"),
            accentSoft = Color.parseColor("#351D47"),
            glassFill = Color.parseColor("#BE261C33"),
            glassHeroFill = Color.parseColor("#D02E213D"),
            glassNavFill = Color.parseColor("#E01B1424"),
            glassSheen = Color.parseColor("#26C68BFF"),
            glassBorder = Color.parseColor("#34C68BFF"),
            glassHeroBorder = Color.parseColor("#5CC68BFF"),
            bannerStart = Color.parseColor("#7B3F8C"),
            bannerEnd = Color.parseColor("#4D205C")
        )

        // Minimalist Monochrome — Pure AMOLED Black (#000000) in Dark Mode
        MONO -> if (!isDark) PaletteSpec(
            bgStart = Color.parseColor("#F7F7F7"),
            bgMid = Color.parseColor("#EFEFEF"),
            bgEnd = Color.parseColor("#E5E5E5"),
            accent = Color.parseColor("#27272A"),
            accentInk = Color.parseColor("#18181B"),
            accentSoft = Color.parseColor("#E4E4E7"),
            glassFill = Color.parseColor("#CCFFFFFF"),
            glassHeroFill = Color.parseColor("#E0FFFFFF"),
            glassNavFill = Color.parseColor("#E4FFFFFF"),
            glassSheen = Color.parseColor("#B8FFFFFF"),
            glassBorder = Color.parseColor("#99FFFFFF"),
            glassHeroBorder = Color.parseColor("#4827272A"),
            bannerStart = Color.parseColor("#27272A"),
            bannerEnd = Color.parseColor("#09090B")
        ) else PaletteSpec(
            bgStart = Color.parseColor("#000000"),
            bgMid = Color.parseColor("#000000"),
            bgEnd = Color.parseColor("#080808"),
            accent = Color.parseColor("#3F3F46"),
            accentInk = Color.parseColor("#F4F4F5"),
            accentSoft = Color.parseColor("#1F1F23"),
            glassFill = Color.parseColor("#D4121214"),
            glassHeroFill = Color.parseColor("#E0161618"),
            glassNavFill = Color.parseColor("#EC0A0A0C"),
            glassSheen = Color.parseColor("#20FFFFFF"),
            glassBorder = Color.parseColor("#2EFFFFFF"),
            glassHeroBorder = Color.parseColor("#52FFFFFF"),
            bannerStart = Color.parseColor("#27272A"),
            bannerEnd = Color.parseColor("#111113")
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

    fun buildAccentPillDrawable(isDark: Boolean, radiusPx: Float): GradientDrawable {
        val s = spec(isDark)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(s.accent)
            cornerRadius = radiusPx
        }
    }

    companion object {
        fun fromId(id: String?): AppPalette =
            entries.firstOrNull { it.id == id } ?: SUICA_MOSS

        fun isNightMode(context: Context): Boolean =
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

        fun syncLauncherIcon(context: Context, selected: AppPalette) {
            runCatching {
                val pm = context.packageManager
                // Enable target alias FIRST so Android always has an active launcher icon
                pm.setComponentEnabledSetting(
                    ComponentName(context, selected.launcherAliasName),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                for (pal in entries) {
                    if (pal != selected) {
                        pm.setComponentEnabledSetting(
                            ComponentName(context, pal.launcherAliasName),
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
        }
    }
}
