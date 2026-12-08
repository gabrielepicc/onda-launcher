// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.settings

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.gabrielepiccione.onda.data.Folder
import com.gabrielepiccione.onda.data.PrefixKind
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import com.gabrielepiccione.onda.data.HomeLights
import com.gabrielepiccione.onda.data.HomePresence
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HourglassEmpty
import kotlinx.coroutines.delay
import com.gabrielepiccione.onda.ui.theme.*
import com.gabrielepiccione.onda.ui.components.*
import com.gabrielepiccione.onda.ui.home.*
import com.gabrielepiccione.onda.ui.drawer.*
import com.gabrielepiccione.onda.ui.search.*
import com.gabrielepiccione.onda.ui.sheets.*
import androidx.compose.ui.res.stringResource
import com.gabrielepiccione.onda.R
import androidx.annotation.StringRes
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.ActionArg
import com.gabrielepiccione.onda.data.ActionChoice
import com.gabrielepiccione.onda.data.ActionNeed
import com.gabrielepiccione.onda.data.Actions
import com.gabrielepiccione.onda.data.GestureAction
import com.gabrielepiccione.onda.ui.components.actionSummary
import com.gabrielepiccione.onda.data.Settings

/** Pagine delle impostazioni, nell'ordine mostrato nell'indice. */
internal enum class SettingsPage(@StringRes val titleRes: Int, @StringRes val subRes: Int, val icon: ImageVector) {
    STYLE(R.string.section_style, R.string.page_style_sub, Icons.Filled.Palette),
    CLOCK(R.string.edit_clock, R.string.page_clock_sub, Icons.Filled.Schedule),
    TEXT(R.string.section_text, R.string.page_text_sub, Icons.Filled.TextFields),
    ICONS(R.string.section_icons, R.string.page_icons_sub, Icons.Filled.Category),
    HOME(R.string.section_home, R.string.page_home_sub, Icons.Filled.Home),
    ALPHABET(R.string.page_alphabet, R.string.page_alphabet_sub, Icons.Filled.Search),
    GESTURES(R.string.section_gestures, R.string.page_gestures_sub, Icons.Filled.TouchApp),
    CONTEXTS(R.string.page_contexts, R.string.page_contexts_sub, Icons.Filled.AutoAwesome),
    AUTOMATIONS(R.string.page_automations, R.string.page_automations_sub, Icons.Filled.Bolt),
    WELLBEING(R.string.page_wellbeing, R.string.page_wellbeing_sub, Icons.Filled.HourglassEmpty),
    APPS(R.string.page_apps, R.string.page_apps_sub, Icons.Filled.Apps),
    BACKUP(R.string.section_backup, R.string.page_backup_sub, Icons.Filled.Backup),
}

/** Una voce cercabile: il titolo, la pagina che la contiene e parole in più per trovarla. */
internal class SettingEntry(@StringRes val titleRes: Int, val page: SettingsPage, @StringRes val keywordsRes: Int)

internal val SETTING_ENTRIES = listOf(
    SettingEntry(R.string.section_style, SettingsPage.STYLE, R.string.kw_style),
    SettingEntry(R.string.section_music_backdrop, SettingsPage.STYLE, R.string.kw_music),
    SettingEntry(R.string.dynamic_color, SettingsPage.STYLE, R.string.kw_style),
    SettingEntry(R.string.accent_color, SettingsPage.STYLE, R.string.kw_style),
    SettingEntry(R.string.clock_date, SettingsPage.CLOCK, R.string.kw_clock),
    SettingEntry(R.string.clock_style_setting, SettingsPage.CLOCK, R.string.kw_clock),
    SettingEntry(R.string.show_battery, SettingsPage.CLOCK, R.string.kw_clock),
    SettingEntry(R.string.next_event, SettingsPage.CLOCK, R.string.kw_clock),
    SettingEntry(R.string.font, SettingsPage.TEXT, R.string.kw_text),
    SettingEntry(R.string.text_color, SettingsPage.TEXT, R.string.kw_text),
    SettingEntry(R.string.list_alignment, SettingsPage.TEXT, R.string.kw_text),
    SettingEntry(R.string.text_shadow, SettingsPage.TEXT, R.string.kw_text),
    SettingEntry(R.string.custom_fonts, SettingsPage.TEXT, R.string.kw_text),
    SettingEntry(R.string.show_icons, SettingsPage.ICONS, R.string.kw_icons),
    SettingEntry(R.string.icon_style, SettingsPage.ICONS, R.string.kw_icons),
    SettingEntry(R.string.icon_shape, SettingsPage.ICONS, R.string.kw_icons),
    SettingEntry(R.string.themed_icons, SettingsPage.ICONS, R.string.kw_icons),
    SettingEntry(R.string.icon_pack, SettingsPage.ICONS, R.string.kw_icons),
    SettingEntry(R.string.home_position, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.music_player, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.agenda_title, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.summary_title, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.section_widgets, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.hide_fav_names, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.home_density, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.notif_images, SettingsPage.HOME, R.string.kw_notif),
    SettingEntry(R.string.hide_shortcuts_with_notifications, SettingsPage.HOME, R.string.kw_notif),
    SettingEntry(R.string.suggested_setting, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.layout_lock, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.hide_status_bar, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.home_block_spacing, SettingsPage.HOME, R.string.kw_home),
    SettingEntry(R.string.section_lights, SettingsPage.HOME, R.string.kw_lights),
    SettingEntry(R.string.alphabet_left, SettingsPage.ALPHABET, R.string.kw_alphabet),
    SettingEntry(R.string.hide_alphabet, SettingsPage.ALPHABET, R.string.kw_alphabet),
    SettingEntry(R.string.contacts_in_alphabet, SettingsPage.ALPHABET, R.string.kw_alphabet),
    SettingEntry(R.string.search_button, SettingsPage.ALPHABET, R.string.kw_search),
    SettingEntry(R.string.search_button_color, SettingsPage.ALPHABET, R.string.kw_search),
    SettingEntry(R.string.search_button_icon, SettingsPage.ALPHABET, R.string.kw_search),
    SettingEntry(R.string.search_engine, SettingsPage.ALPHABET, R.string.kw_search),
    SettingEntry(R.string.section_prefixes, SettingsPage.ALPHABET, R.string.kw_search),
    SettingEntry(R.string.music_app, SettingsPage.ALPHABET, R.string.kw_music),
    SettingEntry(R.string.section_gestures_custom, SettingsPage.GESTURES, R.string.kw_gestures),
    SettingEntry(R.string.section_gestures_fixed, SettingsPage.GESTURES, R.string.kw_gestures),
    SettingEntry(R.string.open_animation, SettingsPage.GESTURES, R.string.kw_gestures),
    SettingEntry(R.string.home_button_search, SettingsPage.GESTURES, R.string.kw_gestures),
    SettingEntry(R.string.haptics, SettingsPage.GESTURES, R.string.kw_haptics),
    SettingEntry(R.string.section_plug_play, SettingsPage.APPS, R.string.kw_apps),
    SettingEntry(R.string.section_breaker, SettingsPage.WELLBEING, R.string.kw_wellbeing),
    SettingEntry(R.string.section_reminders, SettingsPage.WELLBEING, R.string.kw_wellbeing),
    SettingEntry(R.string.page_wellbeing, SettingsPage.WELLBEING, R.string.kw_wellbeing),
    SettingEntry(R.string.page_contexts, SettingsPage.CONTEXTS, R.string.kw_contexts),
    SettingEntry(R.string.page_automations, SettingsPage.AUTOMATIONS, R.string.kw_automations),
    SettingEntry(R.string.blocks_title, SettingsPage.WELLBEING, R.string.kw_blocks),
    SettingEntry(R.string.suggest_enable, SettingsPage.CONTEXTS, R.string.kw_contexts),
    SettingEntry(R.string.ctx_fixed_title, SettingsPage.CONTEXTS, R.string.kw_contexts),
    SettingEntry(R.string.section_limits, SettingsPage.WELLBEING, R.string.kw_wellbeing),
    SettingEntry(R.string.section_grayscale, SettingsPage.WELLBEING, R.string.kw_wellbeing),
    SettingEntry(R.string.private_space, SettingsPage.APPS, R.string.kw_apps),
    SettingEntry(R.string.section_hidden, SettingsPage.APPS, R.string.kw_apps),
    SettingEntry(R.string.protect_hidden, SettingsPage.APPS, R.string.kw_apps),
    SettingEntry(R.string.hidden_in_search, SettingsPage.APPS, R.string.kw_apps),
    SettingEntry(R.string.section_backup, SettingsPage.BACKUP, R.string.kw_backup),
    SettingEntry(R.string.auto_backup, SettingsPage.BACKUP, R.string.kw_backup),
)

/** Azione di un gesto: dove si fa, cosa fa ora, e l'avviso sull'accessibilità quando serve. */
@Composable
internal fun GestureSetting(
    title: String,
    subtitle: String,
    action: GestureAction,
    appKey: String,
    allApps: List<AppInfo>,
    accessibilityEnabled: Boolean,
    onOpen: () -> Unit,
    onChooseApp: (ActionArg) -> Unit,
    folders: Map<String, Folder> = emptyMap(),
) {
    val colors = LocalOndaColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 10.dp),
    ) {
        Text(title, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
        Text(subtitle, color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(action.labelRes), color = colors.accent, style = MaterialTheme.typography.bodyMedium)
    }
    if (action == GestureAction.OPEN_APP) {
        SettingsItem(stringResource(R.string.gesture_choose_app), allApps.firstOrNull { it.key == appKey }?.label ?: stringResource(R.string.gesture_app_none), onClick = { onChooseApp(ActionArg.APP) })
    }
    if (action == GestureAction.OPEN_FOLDER) {
        SettingsItem(stringResource(R.string.gesture_choose_folder), folders[appKey]?.name ?: stringResource(R.string.gesture_folder_none), onClick = { onChooseApp(ActionArg.FOLDER) })
    }
    if (action == GestureAction.OPEN_SHORTCUT) {
        SettingsItem(stringResource(R.string.gesture_open_shortcut), actionSummary(ActionChoice(action, appKey), allApps, stringResource(R.string.gesture_app_none)), onClick = { onChooseApp(ActionArg.SHORTCUT) })
    }
    if (Actions.need(action) == ActionNeed.ACCESSIBILITY && !accessibilityEnabled) {
        SettingsSupporting(stringResource(R.string.double_tap_lock_off))
    }
}

/** Colori in più per l'accento, oltre a quelli del primario. */
internal val ACCENT_EXTRA = listOf(0xFFE57373, 0xFFF06292, 0xFF4DB6AC, 0xFF9575CD)

internal fun Modifier.androidxHeightIn(): Modifier = this.then(Modifier.heightIn(max = 420.dp))

@Composable
internal fun FontRow(title: String, path: String, onImport: () -> Unit, onClear: () -> Unit) {
    val colors = LocalOndaColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (path.isBlank()) stringResource(R.string.font_from_theme) else java.io.File(path).name.substringAfter('_'),
                color = colors.onWallpaperMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (path.isNotBlank()) TextButton(onClick = onClear) { Text(stringResource(R.string.remove)) }
        TextButton(onClick = onImport) { Text(stringResource(R.string.font_import)) }
    }
}

@Composable
internal fun StatusRow(title: String, ok: Boolean, okText: String, koText: String, onClick: () -> Unit) {
    val colors = LocalOndaColors.current
    SettingsItem(
        headline = title,
        supporting = (if (ok) okText else koText).ifBlank { null },
        onClick = onClick,
        trailing = {
            Icon(
                if (ok) Icons.Filled.CheckCircle else Icons.Filled.Error,
                contentDescription = null,
                tint = if (ok) colors.accent else MaterialTheme.colorScheme.error,
            )
        },
    )
}

/**
 * Stato delle luci di casa in diretta: cosa vede il telefono adesso e, se il widget non c'è, il primo
 * motivo da sistemare. Si aggiorna ogni 5 secondi mentre la pagina è aperta.
 */
@Composable
internal fun LightsStatus(settings: Settings, permission: Boolean, onLocate: () -> Unit) {
    val colors = LocalOndaColors.current
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(5_000)
            tick++
        }
    }
    val ssid = remember(tick, permission) { HomePresence.currentSsid(context) }
    val locationOn = remember(tick) { HomePresence.locationEnabled(context) }
    val hasPlace = settings.homeLatitude != 0.0 || settings.homeLongitude != 0.0
    val sun = remember(settings.homeLatitude, settings.homeLongitude) {
        if (hasPlace) HomeLights.sunTimes(java.time.LocalDate.now(), settings.homeLatitude, settings.homeLongitude) else null
    }
    val minute = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
    val dark = HomeLights.isDark(System.currentTimeMillis(), sun, minute)
    val missing = HomeLights.missing(settings.homeLights, permission, locationOn, settings.homeLightsWidget, ssid, settings.homeWifi, dark)
    val time = java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)
    fun clock(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(time)

    Column(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.panelHigh)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.lights_status_title), color = colors.accent, style = MaterialTheme.typography.labelLarge)
        StatusLine(stringResource(R.string.lights_status_wifi_now), ssid ?: stringResource(R.string.lights_status_unknown), ssid != null)
        StatusLine(stringResource(R.string.lights_status_home), stringResource(if (HomeLights.isHome(ssid, settings.homeWifi)) R.string.yes else R.string.no), HomeLights.isHome(ssid, settings.homeWifi))
        StatusLine(
            stringResource(R.string.lights_status_dark),
            if (sun != null) stringResource(R.string.lights_status_sun, clock(sun.sunset - HomeLights.DUSK_MARGIN_MS), clock(sun.sunrise))
            else stringResource(R.string.lights_status_fallback),
            dark,
        )
        StatusLine(stringResource(R.string.lights_widget), stringResource(if (settings.homeLightsWidget > 0) R.string.lights_widget_set else R.string.lights_widget_none), settings.homeLightsWidget > 0)
        Text(
            when (missing) {
                null -> stringResource(R.string.lights_ok)
                HomeLights.Missing.DISABLED -> stringResource(R.string.lights_why_disabled)
                HomeLights.Missing.PERMISSION -> stringResource(R.string.lights_why_permission)
                HomeLights.Missing.LOCATION_OFF -> stringResource(R.string.lights_why_location_off)
                HomeLights.Missing.NO_HOME_WIFI -> stringResource(R.string.lights_why_no_home)
                HomeLights.Missing.NOT_HOME -> stringResource(R.string.lights_why_not_home)
                HomeLights.Missing.NO_WIDGET -> stringResource(R.string.lights_why_no_widget)
                HomeLights.Missing.NOT_DARK -> stringResource(R.string.lights_why_not_dark)
            },
            color = colors.onWallpaper,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (!hasPlace && permission) {
            TextButton(onClick = onLocate) { Text(stringResource(R.string.lights_locate)) }
        }
    }
}

@Composable
internal fun StatusLine(label: String, value: String, ok: Boolean) {
    val colors = LocalOndaColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(if (ok) Icons.Filled.Check else Icons.Filled.Close, null, tint = if (ok) colors.accent else colors.onWallpaperMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, color = colors.onWallpaper, style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun prefixLabel(kind: PrefixKind): Int = when (kind) {
    PrefixKind.CALC -> R.string.prefix_calc
    PrefixKind.CONTACTS -> R.string.prefix_contacts
    PrefixKind.SETTINGS -> R.string.prefix_settings
    PrefixKind.PLAY -> R.string.prefix_play
    PrefixKind.SPOTIFY -> R.string.prefix_spotify
}

internal fun prefixExample(kind: PrefixKind): Int = when (kind) {
    PrefixKind.CALC -> R.string.prefix_calc_example
    PrefixKind.CONTACTS -> R.string.prefix_contacts_example
    PrefixKind.SETTINGS -> R.string.prefix_settings_example
    PrefixKind.PLAY -> R.string.prefix_play_example
    PrefixKind.SPOTIFY -> R.string.prefix_spotify_example
}

/** App che sanno far partire un brano da una ricerca (letto qui per non passare il repository alla pagina). */
@Composable
internal fun mediaApps(): List<String> {
    val context = LocalContext.current
    return remember {
        runCatching {
            context.packageManager.queryIntentActivities(android.content.Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH), 0)
                .map { it.activityInfo.packageName }
                .distinct()
        }.getOrDefault(emptyList())
    }
}
/** Minuti dalla mezzanotte come "22:30". */
internal fun minuteLabel(minute: Int): String = "%d:%02d".format(minute / 60 % 24, minute % 60)

