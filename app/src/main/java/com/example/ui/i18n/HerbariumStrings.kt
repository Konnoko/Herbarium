package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.ScreenOrientationMode
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.ui.state.IconZone
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.ThemeMode

enum class AppLanguage(val code: String, val label: String) {
    SPANISH("es", "Español"),
    ENGLISH("en", "English");

    companion object {
        fun fromName(name: String?): AppLanguage =
            entries.firstOrNull { it.name == name } ?: ENGLISH
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun tr(es: String, en: String): String =
    if (LocalAppLanguage.current == AppLanguage.ENGLISH) en else es

fun AppLanguage.tr(es: String, en: String): String =
    if (this == AppLanguage.ENGLISH) en else es

fun ThemeMode.localizedLabel(lang: AppLanguage): String = when (this) {
    ThemeMode.LIGHT -> lang.tr("Claro", "Light")
    ThemeMode.DARK -> lang.tr("Oscuro", "Dark")
    ThemeMode.AUTO -> lang.tr("Automático", "Auto")
}

fun DockStylePreset.localizedLabel(lang: AppLanguage): String = when (this) {
    DockStylePreset.NOTION_CARD -> lang.tr("Tarjeta", "Card")
    DockStylePreset.FLOATING_GLASS -> lang.tr("Cristal flotante", "Floating glass")
    DockStylePreset.MINIMAL_OUTLINE -> lang.tr("Línea minimalista", "Minimal outline")
}

fun WallpaperMode.localizedLabel(lang: AppLanguage): String = when (this) {
    WallpaperMode.SYSTEM_WALLPAPER -> lang.tr("Fondo del sistema", "System wallpaper")
    WallpaperMode.CUSTOM_PHOTO -> lang.tr("Mi foto", "My photo")
}

fun WallpaperTone.localizedLabel(lang: AppLanguage): String = when (this) {
    WallpaperTone.NONE -> lang.tr("Original", "Original")
    WallpaperTone.DARKEN -> lang.tr("Oscurecer", "Darken")
    WallpaperTone.LIGHTEN -> lang.tr("Aclarar", "Lighten")
}

fun ScreenOrientationMode.localizedLabel(lang: AppLanguage): String = when (this) {
    ScreenOrientationMode.AUTO -> lang.tr("Automática", "Auto")
    ScreenOrientationMode.PORTRAIT -> lang.tr("Vertical", "Portrait")
    ScreenOrientationMode.LANDSCAPE -> lang.tr("Horizontal", "Landscape")
}

fun IconShapeType.localizedLabel(lang: AppLanguage): String = when (this) {
    IconShapeType.SQUIRCLE -> lang.tr("Squircle", "Squircle")
    IconShapeType.CIRCLE -> lang.tr("Círculo", "Circle")
    IconShapeType.TEARDROP -> lang.tr("Lágrima", "Teardrop")
    IconShapeType.ROUNDED -> lang.tr("Suave", "Rounded")
    IconShapeType.HEXAGON -> lang.tr("Hexágono", "Hexagon")
    IconShapeType.PEBBLE -> lang.tr("Guijarro", "Pebble")
}

fun IconZone.localizedLabel(lang: AppLanguage): String = when (this) {
    IconZone.HOME -> lang.tr("Inicio", "Home")
    IconZone.DOCK -> lang.tr("Dock", "Dock")
    IconZone.DRAWER -> lang.tr("Cajón", "Drawer")
}
