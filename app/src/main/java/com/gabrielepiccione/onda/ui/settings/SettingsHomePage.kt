// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.settings

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.gabrielepiccione.onda.ui.theme.*
import com.gabrielepiccione.onda.ui.components.*
import com.gabrielepiccione.onda.ui.home.*
import com.gabrielepiccione.onda.ui.drawer.*
import com.gabrielepiccione.onda.ui.search.*
import com.gabrielepiccione.onda.ui.sheets.*
import androidx.compose.ui.res.stringResource
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.HomeDensity
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.ClockSpacing
import com.gabrielepiccione.onda.data.HomeSuggestions
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.WidgetManager

/** Home: preferiti, blocchi, calendario, disposizione, widget, notifiche e luci. */
@Composable
internal fun HomePage(
    settings: Settings,
    allApps: List<AppInfo>,
    status: SettingsStatus,
    widgets: WidgetManager,
    actions: SettingsActions,
    onRemoveWidget: (Int) -> Unit,
    onConfirmWifi: (String) -> Unit,
) {
    val colors = LocalOndaColors.current
    val onEdit = actions::edit
    val pm = LocalContext.current.packageManager
    Group(stringResource(R.string.section_favorites)) {
        Label(stringResource(R.string.home_density))
        TextChoices(HomeDensity.entries.map { it to stringResource(it.labelRes) }, settings.homeDensity) { d -> onEdit { it.copy(homeDensity = d) } }
        SwitchRow(stringResource(R.string.hide_fav_names), stringResource(R.string.hide_fav_names_sub), settings.hideFavoriteNames) { v -> onEdit { it.copy(hideFavoriteNames = v) } }
        SwitchRow(stringResource(R.string.suggested_setting), stringResource(R.string.suggested_setting_sub), settings.suggestInHome) { v -> onEdit { it.copy(suggestInHome = v) } }
        allApps.filter { it.key in settings.suggestionsDismissed }.forEach { app ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(app.label, color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onEdit { HomeSuggestions.restore(it, app.key) } }) { Text(stringResource(R.string.suggested_restore)) }
            }
        }
    }

    Group(stringResource(R.string.section_blocks)) {
        SwitchRow(stringResource(R.string.music_player), stringResource(R.string.music_player_sub), settings.showMedia) { v -> onEdit { it.copy(showMedia = v) } }
        SwitchRow(stringResource(R.string.agenda_title), stringResource(R.string.agenda_sub), settings.showAgenda) { v ->
            onEdit { it.copy(showAgenda = v) }
            if (v && !status.calendarPermission) actions.calendarPermission()
        }
        SwitchRow(stringResource(R.string.summary_title), stringResource(R.string.summary_sub), settings.showNotificationSummary) { v ->
            onEdit { it.copy(showNotificationSummary = v) }
            if (v && !status.notificationAccess) actions.notificationAccess()
        }
    }

    DigestSettings(settings, allApps, status, actions, onEdit)

    CalendarSettings(settings, status.calendarPermission, onEdit, actions::calendarDiagnostics, actions::openCalendarSystemSettings, actions::calendarPermission,
        status.contactsPermission, actions::contactsPermission)

    Group(stringResource(R.string.section_layout)) {
        SwitchRow(stringResource(R.string.layout_lock), stringResource(R.string.layout_lock_sub), settings.lockLayout) { v -> onEdit { it.copy(lockLayout = v) } }
        SwitchRow(stringResource(R.string.hide_status_bar), null, settings.hideStatusBar) { v -> onEdit { it.copy(hideStatusBar = v) } }
        SwitchRow(stringResource(R.string.home_rotation), stringResource(R.string.home_rotation_sub), settings.allowHomeRotation) { v ->
            onEdit { it.copy(allowHomeRotation = v) }
        }
        SwitchRow(stringResource(R.string.return_animation), stringResource(R.string.return_animation_sub), settings.returnAnimation) { v -> onEdit { it.copy(returnAnimation = v) } }
    }

    Group(stringResource(R.string.home_block_spacing)) {
        SettingsSupporting(stringResource(R.string.home_block_spacing_sub))
        ValueSlider(
            stringResource(R.string.home_block_spacing),
            stringResource(
                when {
                    settings.homeBlockSpacing <= 4 -> R.string.spacing_compact
                    settings.homeBlockSpacing >= 24 -> R.string.spacing_wide
                    else -> R.string.spacing_normal
                },
            ) + " · " + stringResource(R.string.value_dp, settings.homeBlockSpacing),
            settings.homeBlockSpacing.toFloat(),
            Settings().homeBlockSpacing.toFloat(),
            0f..32f,
            steps = 7,
        ) { v -> onEdit { it.copy(homeBlockSpacing = (v / 4f).roundToInt() * 4) } }
        SwitchRow(stringResource(R.string.cards_carousel), stringResource(R.string.cards_carousel_sub), settings.cardsCarousel) { v -> onEdit { it.copy(cardsCarousel = v) } }
        ValueSlider(
            stringResource(R.string.clock_inner_spacing),
            stringResource(R.string.value_dp, settings.clockInnerSpacing),
            settings.clockInnerSpacing.toFloat(),
            ClockSpacing.DEFAULT.toFloat(),
            ClockSpacing.MIN.toFloat()..ClockSpacing.MAX.toFloat(),
            steps = ClockSpacing.MAX / ClockSpacing.STEP - 1,
        ) { v -> onEdit { it.copy(clockInnerSpacing = ClockSpacing.snap(v)) } }
    }

    Group(stringResource(R.string.home_position)) {
        HomePositionControl(settings, showLabel = false) { onEdit(it) }
    }

    Group(stringResource(R.string.section_widgets)) {
        val homeWidgets = settings.widgetIds + settings.widgetStacks.flatMap { it.widgets }
        if (homeWidgets.isEmpty()) {
            SettingsSupporting(stringResource(R.string.no_home_widgets))
        }
        homeWidgets.forEach { id ->
            val info = widgets.infoFor(id)
            val label: String? = info?.let { i -> runCatching { i.loadLabel(pm) }.getOrNull() }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(label ?: stringResource(R.string.widget_number, id), color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { onRemoveWidget(id) }) { Text(stringResource(R.string.remove)) }
            }
        }
        FilledTonalButton(onClick = { actions.addWidget() }, modifier = Modifier.padding(top = 6.dp)) { Text(stringResource(R.string.add_widget)) }
    }

    Group(stringResource(R.string.section_notifications)) {
        SwitchRow(stringResource(R.string.hide_shortcuts_with_notifications), stringResource(R.string.hide_shortcuts_with_notifications_sub), settings.hideShortcutsWithNotifications) { v ->
            onEdit { it.copy(hideShortcutsWithNotifications = v) }
        }
        Label(stringResource(R.string.notif_images))
        TextChoices(
            com.gabrielepiccione.onda.data.NotificationImages.entries.map { it to stringResource(it.labelRes) },
            settings.notificationImages,
        ) { v -> onEdit { it.copy(notificationImages = v) } }
        SettingsSupporting(stringResource(R.string.notif_images_sub))
    }

    Group(stringResource(R.string.section_lights)) {
        SettingsSupporting(stringResource(R.string.lights_sub))
        SwitchRow(stringResource(R.string.lights_enable), null, settings.homeLights) { v ->
            onEdit { it.copy(homeLights = v) }
            if (v && !status.locationPermission) actions.locationPermission()
        }
        if (settings.homeLights) {
            if (!status.locationPermission) {
                StatusRow(stringResource(R.string.lights_permission), false, "", stringResource(R.string.lights_permission_ko)) { actions.locationPermission() }
            }
            ClickRow(
                stringResource(R.string.lights_wifi),
                if (settings.homeWifi.isBlank()) stringResource(R.string.lights_wifi_none) else stringResource(R.string.lights_wifi_saved, settings.homeWifi),
            ) { onConfirmWifi(actions.currentWifi().orEmpty()) }
            ClickRow(
                stringResource(R.string.lights_widget),
                stringResource(
                    when {
                        settings.homeLightsWidget <= 0 -> R.string.lights_widget_none
                        actions.widgetExists(settings.homeLightsWidget) -> R.string.lights_widget_set
                        else -> R.string.lights_widget_stale
                    },
                ),
            ) { actions.pickLightsWidget() }
            LightsStatus(
                settings.copy(homeLightsWidget = settings.homeLightsWidget.takeIf { actions.widgetExists(it) } ?: 0),
                status.locationPermission,
                onLocate = { actions.locateHome() },
            )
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
