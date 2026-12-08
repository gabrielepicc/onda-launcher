// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.settings

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.gabrielepiccione.onda.data.MusicBackdropMode
import com.gabrielepiccione.onda.ui.components.MusicBackdrop
import com.gabrielepiccione.onda.ui.theme.*
import com.gabrielepiccione.onda.ui.components.*
import com.gabrielepiccione.onda.ui.home.*
import com.gabrielepiccione.onda.ui.drawer.*
import com.gabrielepiccione.onda.ui.search.*
import com.gabrielepiccione.onda.ui.sheets.*
import androidx.compose.ui.res.stringResource
import com.gabrielepiccione.onda.R
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.MusicWallpaper
import com.gabrielepiccione.onda.data.Settings

/** Stile: temi salvati, sfondo musicale, tema e colori. */
@Composable
internal fun StylePage(settings: Settings, status: SettingsStatus, actions: SettingsActions, onBeatExplain: () -> Unit) {
    val colors = LocalOndaColors.current
    val onEdit = actions::edit
    Group(stringResource(R.string.section_styles)) {
        SettingsSupporting(stringResource(R.string.styles_subtitle))
        FilledTonalButton(onClick = { actions.openStyles() }, modifier = Modifier.padding(top = 10.dp)) { Text(stringResource(R.string.styles_open)) }
    }

    Group(stringResource(R.string.section_music_backdrop)) {
        SettingsSupporting(stringResource(R.string.music_backdrop_sub))
        TextChoices(
            listOf(
                MusicBackdropMode.OFF to stringResource(R.string.music_backdrop_off),
                MusicBackdropMode.COLORS to stringResource(R.string.music_backdrop_colors),
                MusicBackdropMode.MOTION to stringResource(R.string.music_backdrop_motion),
                MusicBackdropMode.BEAT to stringResource(R.string.music_backdrop_beat),
            ),
            settings.musicBackdrop,
        ) { m ->
            // "A ritmo" chiede il microfono: prima si spiega perché, poi si chiede
            if (m == MusicBackdropMode.BEAT && !status.microphonePermission) onBeatExplain() else onEdit { it.copy(musicBackdrop = m) }
        }
        if (settings.musicBackdrop != MusicBackdropMode.OFF) {
            // Anteprima dal vivo con i colori di esempio: com'è lo strato sotto la velatura
            Box(
                Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                MusicBackdrop(
                    art = null,
                    playing = true,
                    mode = settings.musicBackdrop,
                    intensity = settings.musicBackdropIntensity,
                    dark = colors.dark,
                    modifier = Modifier.matchParentSize(),
                )
                Text(
                    stringResource(R.string.music_backdrop_preview),
                    color = colors.onWallpaper,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            ValueSlider(stringResource(R.string.music_backdrop_intensity), percentText(settings.musicBackdropIntensity), settings.musicBackdropIntensity, Settings().musicBackdropIntensity, 0.2f..1f) { v ->
                onEdit { it.copy(musicBackdropIntensity = v) }
            }
            SwitchRow(stringResource(R.string.music_backdrop_home), null, settings.musicBackdropHome) { v -> onEdit { it.copy(musicBackdropHome = v) } }
            SwitchRow(stringResource(R.string.music_backdrop_list), null, settings.musicBackdropList) { v -> onEdit { it.copy(musicBackdropList = v) } }
            SwitchRow(stringResource(R.string.music_backdrop_search), null, settings.musicBackdropSearch) { v -> onEdit { it.copy(musicBackdropSearch = v) } }
            ClickRow(
                stringResource(R.string.music_wallpaper_base),
                stringResource(if (settings.musicWallpaperBase.isBlank()) R.string.music_wallpaper_base_none else R.string.music_wallpaper_base_set),
            ) { actions.pickWallpaperBase() }
            ClickRow(stringResource(R.string.music_wallpaper_set), stringResource(R.string.music_wallpaper_set_sub)) { actions.musicWallpaper() }
            SettingsSupporting(
                stringResource(
                    when (MusicWallpaper.lockSupport(Build.VERSION.SDK_INT)) {
                        MusicWallpaper.LockSupport.CHOOSE_IN_PREVIEW -> R.string.music_wallpaper_lock_14
                        MusicWallpaper.LockSupport.WITH_HOME_UNLESS_SEPARATE_LOCK -> R.string.music_wallpaper_lock_old
                    },
                ),
            )
        }
    }

    Group(stringResource(R.string.section_style)) {
        Label(stringResource(R.string.theme))
        ThemeTiles(settings.themeMode) { mode -> onEdit { it.copy(themeMode = mode) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SwitchRow(stringResource(R.string.dynamic_color), stringResource(R.string.dynamic_color_sub), settings.dynamicColor) { v -> onEdit { it.copy(dynamicColor = v) } }
            if (settings.dynamicColor) {
                SwitchRow(stringResource(R.string.honest_colors), stringResource(R.string.honest_colors_sub), settings.honestWallpaperColors) { v ->
                    onEdit { it.copy(honestWallpaperColors = v) }
                }
            }
        }
        if (!settings.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Label(stringResource(R.string.accent_color))
            ColorSwatches(AccentChoices, settings.accent) { argb -> onEdit { it.copy(accent = argb) } }
        }
        // Il secondo colore del tema: evidenzia interruttori, lettere e selezioni
        Label(stringResource(R.string.theme_accent_color))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = settings.themeAccent == 0L,
                onClick = { onEdit { it.copy(themeAccent = 0L) } },
                label = { Text(stringResource(R.string.theme_accent_auto)) },
            )
        }
        ColorSwatches(AccentChoices + ACCENT_EXTRA, settings.themeAccent) { argb -> onEdit { it.copy(themeAccent = argb) } }
        SettingsSupporting(stringResource(R.string.theme_accent_sub))
        ValueSlider(stringResource(R.string.wallpaper_dim), percentText(settings.wallpaperDim), settings.wallpaperDim, Settings().wallpaperDim, 0f..0.8f) { v -> onEdit { it.copy(wallpaperDim = v) } }
        TextButton(onClick = { actions.wallpaper() }) { Text(stringResource(R.string.change_wallpaper_ellipsis)) }
    }
}

/** Orologio e ciò che gli sta sotto. */
@Composable
internal fun ClockPage(settings: Settings, status: SettingsStatus, actions: SettingsActions) {
    val onEdit = actions::edit
    Group(stringResource(R.string.edit_clock)) {
        SwitchRow(stringResource(R.string.clock_date), null, settings.showClock) { v -> onEdit { it.copy(showClock = v) } }
        if (settings.showClock) {
            Label(stringResource(R.string.clock_style_setting))
            ClockStyleTiles(settings.clockStyle, seconds = settings.clockSeconds) { st -> onEdit { it.copy(clockStyle = st) } }
            ValueSlider(stringResource(R.string.edit_size), percentText(settings.clockScale), settings.clockScale, Settings().clockScale, 0.6f..1.6f) { v -> onEdit { it.copy(clockScale = v) } }
            SwitchRow(stringResource(R.string.clock_seconds), stringResource(R.string.clock_seconds_sub), settings.clockSeconds) { v -> onEdit { it.copy(clockSeconds = v) } }
            Label(stringResource(R.string.edit_alignment))
            AlignTiles(settings.clockAlign) { a -> onEdit { it.copy(clockAlign = a) } }
        }
    }

    if (settings.showClock) Group(stringResource(R.string.section_under_clock)) {
        SwitchRow(stringResource(R.string.next_event), stringResource(R.string.next_event_sub), settings.showCalendar) { v ->
            onEdit { it.copy(showCalendar = v) }
            if (v && !status.calendarPermission) actions.calendarPermission()
        }
        SwitchRow(stringResource(R.string.show_battery), null, settings.showBattery) { v -> onEdit { it.copy(showBattery = v) } }
        SwitchRow(
            stringResource(R.string.weather_title),
            when {
                settings.showWeather && !status.weatherInstalled -> stringResource(R.string.weather_needs_app)
                settings.showWeather && !status.weatherPermission -> stringResource(R.string.weather_needs_permission)
                else -> stringResource(R.string.weather_sub)
            },
            settings.showWeather,
        ) { v ->
            onEdit { it.copy(showWeather = v) }
            if (v && status.weatherInstalled && !status.weatherPermission) actions.weatherPermission()
        }
    }
}

/** Testo: carattere, dimensione, colore, allineamento e caratteri importati. */
@Composable
internal fun TextPage(settings: Settings, actions: SettingsActions) {
    val onEdit = actions::edit
    Group(stringResource(R.string.section_text)) {
        Label(stringResource(R.string.font))
        FontTiles(settings.font) { f -> onEdit { it.copy(font = f) } }
        ValueSlider(stringResource(R.string.text_size), percentText(settings.textScale), settings.textScale, Settings().textScale, 0.8f..1.3f, steps = 4) { v -> onEdit { it.copy(textScale = v) } }
        Label(stringResource(R.string.text_color))
        FilterChip(selected = settings.textColor == 0L, onClick = { onEdit { it.copy(textColor = 0) } }, label = { Text(stringResource(R.string.text_color_auto)) })
        ColorSwatches(TextColorChoices, settings.textColor) { argb -> onEdit { it.copy(textColor = argb) } }
        Label(stringResource(R.string.list_alignment))
        AlignTiles(settings.listAlign) { a -> onEdit { it.copy(listAlign = a) } }
        ValueSlider(
            stringResource(R.string.font_weight),
            settings.listFontWeight.toString(),
            settings.listFontWeight.toFloat(),
            Settings().listFontWeight.toFloat(),
            100f..900f,
            steps = 7,
        ) { v -> onEdit { it.copy(listFontWeight = (v / 100).roundToInt() * 100) } }
        ValueSlider(
            stringResource(R.string.letter_spacing),
            percentText(settings.listLetterSpacing),
            settings.listLetterSpacing,
            Settings().listLetterSpacing,
            -0.05f..0.2f,
        ) { v -> onEdit { it.copy(listLetterSpacing = v) } }
        SwitchRow(stringResource(R.string.text_shadow), stringResource(R.string.text_shadow_sub), settings.textShadow) { v -> onEdit { it.copy(textShadow = v) } }
    }

    Group(stringResource(R.string.custom_fonts)) {
        FontRow(stringResource(R.string.font_for_list), settings.customFontList, onImport = { actions.importFont(false) }, onClear = { onEdit { it.copy(customFontList = "") } })
        FontRow(stringResource(R.string.font_for_clock), settings.customFontClock, onImport = { actions.importFont(true) }, onClear = { onEdit { it.copy(customFontClock = "") } })
    }
}

/** Icone: forma, stile, pacchetto. */
@Composable
internal fun IconsPage(settings: Settings, allApps: List<AppInfo>, actions: SettingsActions, onIconPack: () -> Unit) {
    val onEdit = actions::edit
    val pm = LocalContext.current.packageManager
    Group(stringResource(R.string.section_icons)) {
        SwitchRow(stringResource(R.string.show_icons), null, settings.showIcons) { v -> onEdit { it.copy(showIcons = v) } }
        if (settings.showIcons) {
            ValueSlider(stringResource(R.string.icon_size), percentText(settings.iconSize), settings.iconSize, Settings().iconSize, 0.75f..1.4f) { v -> onEdit { it.copy(iconSize = v) } }
            Label(stringResource(R.string.icon_style))
            val sample = remember(allApps) { allApps.firstOrNull { !it.hasCustomIcon } }
            IconStyleTiles(settings.iconStyle, sample) { id -> onEdit { it.copy(iconStyle = id) } }
            Label(stringResource(R.string.icon_shape))
            IconShapeTiles(settings.iconShape) { id -> onEdit { it.copy(iconShape = id) } }
            SettingsSupporting(stringResource(R.string.icon_shape_hint))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SwitchRow(stringResource(R.string.themed_icons), stringResource(R.string.themed_icons_sub), settings.themedIcons) { v -> onEdit { it.copy(themedIcons = v) } }
            }
            val systemDefault = stringResource(R.string.system_default)
            val packLabel = remember(settings.iconPack, systemDefault) {
                if (settings.iconPack.isBlank()) systemDefault
                else runCatching { pm.getApplicationLabel(pm.getApplicationInfo(settings.iconPack, 0)).toString() }.getOrDefault(settings.iconPack)
            }
            ClickRow(stringResource(R.string.icon_pack), packLabel) { onIconPack() }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) = SettingsSection(title) { content() }

@Composable
private fun Label(text: String) = SettingsLabel(text)

@Composable
private fun SwitchRow(text: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) = SettingsSwitch(text, sub, checked, onChange = onChange)

@Composable
private fun ClickRow(text: String, value: String, onClick: () -> Unit) = SettingsItem(text, value, onClick = onClick)
