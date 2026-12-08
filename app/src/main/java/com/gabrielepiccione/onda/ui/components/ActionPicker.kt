// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.components

import com.gabrielepiccione.onda.data.WidgetVisibility
import com.gabrielepiccione.onda.data.WidgetPlacement
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.pm.ShortcutInfo
import androidx.compose.foundation.clickable
import com.gabrielepiccione.onda.data.LauncherSetting
import com.gabrielepiccione.onda.data.LauncherChange
import com.gabrielepiccione.onda.data.AutomationOverrides
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.ActionArg
import com.gabrielepiccione.onda.data.ActionChoice
import com.gabrielepiccione.onda.data.ActionNeed
import com.gabrielepiccione.onda.data.Actions
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.GestureAction
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors

/** Riga cliccabile di un elenco di scelte: alta almeno 48 dp. */
@Composable
private fun PickRow(
    label: String,
    selected: Boolean = false,
    supporting: String? = null,
    content: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = LocalOndaColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        content?.let { it(); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(label, color = if (selected) colors.accent else colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) Text(supporting, color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Una riga in più sotto le azioni il cui nome da solo non basta. */
private fun actionDescriptionRes(action: GestureAction): Int? = when (action) {
    GestureAction.SILENT_ON -> R.string.gesture_silent_on_desc
    GestureAction.SOUND_ON -> R.string.gesture_sound_on_desc
    GestureAction.SILENT -> R.string.gesture_silent_desc
    GestureAction.BLOCK_APP -> R.string.gesture_block_app_desc
    GestureAction.WIDGET_SHOW -> R.string.gesture_widget_show_desc
    GestureAction.WIDGET_HIDE -> R.string.gesture_widget_hide_desc
    GestureAction.HIDE_APP_NOTIFICATIONS -> R.string.gesture_hide_app_notifications_desc
    else -> null
}

/**
 * Selettore UNICO delle azioni (gesti, swipe, popup, cartelle, ricerca): mostra il catalogo [Actions.catalog]
 * e, per "Apri un'app" e "Apri una scorciatoia", i passi successivi per sceglierle.
 * [noneLabel], se c'è, è la prima voce e produce [GestureAction.NONE] (es. "Apri la cartella", "Predefinita").
 */
@Composable
fun ActionPickerDialog(
    title: String,
    current: ActionChoice,
    allApps: List<AppInfo>,
    shortcutsOf: (AppInfo) -> List<ShortcutInfo>,
    themedIcons: Boolean,
    accessibilityEnabled: Boolean,
    onAccessibility: () -> Unit,
    onPick: (ActionChoice) -> Unit,
    onDismiss: () -> Unit,
    noneLabel: String? = null,
    /** Parte direttamente dalla scelta dell'app o della scorciatoia (quando l'azione è già decisa). */
    startAt: ActionArg? = null,
    /** Solo azioni eseguibili senza schermate (per le automazioni). */
    automatable: Boolean = false,
    /** Profili dei preferiti (id → nome), per l'impostazione «profilo». */
    profiles: List<Pair<String, String?>> = emptyList(),
    /** Valore iniziale di «Ripristina al termine» per le impostazioni di Onda. */
    defaultRestore: Boolean = true,
    /** Widget della home (id → nome), per «Mostra widget» e «Nascondi widget». */
    homeWidgets: List<Pair<Int, String>> = emptyList(),
    /** Cartelle (id → nome), per «Apri una cartella»; vuoto = la voce non compare. */
    folders: List<Pair<String, String>> = emptyList(),
) {
    var placement by remember { mutableStateOf(WidgetPlacement.BELOW_CLOCK) }
    var step by remember { mutableStateOf(startAt) }
    var shortcutApp by remember { mutableStateOf<AppInfo?>(null) }
    // L'azione che attende un'app (aprire, bloccare, sbloccare)
    var pendingAction by remember { mutableStateOf<GestureAction?>(null) }
    // L'impostazione di Onda scelta e se tornare com'era quando la condizione finisce
    var pendingSetting by remember { mutableStateOf<LauncherSetting?>(null) }
    var restore by remember { mutableStateOf(defaultRestore) }
    val shortcuts = remember(shortcutApp) { shortcutApp?.let(shortcutsOf).orEmpty() }
    fun finish(choice: ActionChoice) {
        // Permesso just-in-time: l'azione si salva comunque, e si apre la guida per concederlo
        if (Actions.need(choice.action) == ActionNeed.ACCESSIBILITY && !accessibilityEnabled) onAccessibility()
        onPick(choice)
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                val kind = step
                when {
                    kind == null -> {
                        if (noneLabel != null) {
                            item { PickRow(noneLabel, current.action == GestureAction.NONE) { finish(ActionChoice(GestureAction.NONE)) } }
                        }
                        Actions.catalog.forEach { (group, all) ->
                            val list = all.filter { if (automatable) Actions.isAutomatable(it) else !Actions.isAutomationOnly(it) }
                                .filter { it != GestureAction.OPEN_FOLDER || folders.isNotEmpty() }
                            item(key = "g_" + group.name) {
                                Text(
                                    stringResource(group.labelRes),
                                    color = LocalOndaColors.current.accent,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                                )
                            }
                            items(list.filter { it != GestureAction.LAUNCHER_SET }, key = { it.name }) { action ->
                                PickRow(
                                    stringResource(action.labelRes),
                                    current.action == action,
                                    supporting = actionDescriptionRes(action)?.let { stringResource(it) },
                                    content = { TonalIcon(size = 36.dp, icon = actionIcon(action)) },
                                ) {
                                    when (Actions.argOf(action)) {
                                        ActionArg.NONE -> finish(ActionChoice(action))
                                        else -> {
                                            pendingAction = action
                                            step = Actions.argOf(action)
                                        }
                                    }
                                }
                            }
                            // Impostazioni di Onda: una voce per impostazione, poi il valore
                            if (GestureAction.LAUNCHER_SET in list) {
                                items(LauncherSetting.entries.filter { it != LauncherSetting.WIDGET && it != LauncherSetting.HIDE_NOTIFICATIONS && (it != LauncherSetting.PROFILE || profiles.isNotEmpty()) }, key = { "ls_" + it.name }) { setting ->
                                    PickRow(stringResource(setting.labelRes), content = { TonalIcon(size = 36.dp, icon = launcherSettingIcon(setting)) }) {
                                        pendingSetting = setting
                                        step = ActionArg.LAUNCHER
                                    }
                                }
                            }
                        }
                    }
                    kind == ActionArg.FOLDER -> {
                        items(folders, key = { "f_" + it.first }) { (id, name) ->
                            PickRow(name, current.action == GestureAction.OPEN_FOLDER && current.arg == id, content = { TonalIcon(size = 36.dp, icon = Icons.Filled.Folder) }) {
                                finish(ActionChoice(GestureAction.OPEN_FOLDER, id))
                            }
                        }
                    }
                    kind == ActionArg.LAUNCHER -> {
                        val setting = pendingSetting
                        if (setting != null) {
                            item(key = "restore") {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.ls_restore), style = MaterialTheme.typography.bodyLarge)
                                        Text(stringResource(R.string.ls_restore_sub), style = MaterialTheme.typography.bodySmall, color = LocalOndaColors.current.onWallpaperMuted)
                                    }
                                    Switch(checked = restore, onCheckedChange = { restore = it })
                                }
                            }
                            if (setting == LauncherSetting.PROFILE) {
                                items(listOf("" to null) + profiles, key = { "p_" + it.first }) { (id, name) ->
                                    PickRow(name ?: stringResource(R.string.ls_profile_auto)) {
                                        finish(ActionChoice(GestureAction.LAUNCHER_SET, LauncherChange(setting, id, restore).encode()))
                                    }
                                }
                            } else {
                                items(AutomationOverrides.presets(setting), key = { "v_" + it.value }) { preset ->
                                    PickRow(stringResource(preset.labelRes)) {
                                        finish(ActionChoice(GestureAction.LAUNCHER_SET, LauncherChange(setting, preset.value, restore).encode()))
                                    }
                                }
                            }
                        }
                    }
                    kind == ActionArg.WIDGET -> {
                        val action = pendingAction ?: GestureAction.WIDGET_SHOW
                        item(key = "w_restore") {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ls_restore), style = MaterialTheme.typography.bodyLarge)
                                    Text(stringResource(R.string.ls_restore_sub), style = MaterialTheme.typography.bodySmall, color = LocalOndaColors.current.onWallpaperMuted)
                                }
                                Switch(checked = restore, onCheckedChange = { restore = it })
                            }
                        }
                        if (action == GestureAction.WIDGET_SHOW) {
                            item(key = "w_place") {
                                ChoiceRow(
                                    stringResource(R.string.wplace_title),
                                    WidgetPlacement.entries.map { it to stringResource(it.labelRes) },
                                    placement,
                                ) { placement = it }
                            }
                        }
                        if (homeWidgets.isEmpty()) {
                            item { Text(stringResource(R.string.wrule_no_widgets), color = LocalOndaColors.current.onWallpaperMuted, modifier = Modifier.padding(vertical = 12.dp)) }
                        }
                        items(homeWidgets, key = { "w_" + it.first }) { (id, name) ->
                            PickRow(name, content = { TonalIcon(size = 36.dp, icon = Icons.Filled.Widgets) }) {
                                val arg = if (action == GestureAction.WIDGET_SHOW) WidgetVisibility.showArg(id, placement, restore) else WidgetVisibility.hideArg(id, restore)
                                finish(ActionChoice(action, arg))
                            }
                        }
                    }
                    kind == ActionArg.APP || (kind == ActionArg.SHORTCUT && shortcutApp == null) -> {
                        items(allApps, key = { it.key }) { app ->
                            PickRow(app.label, content = { AppIcon(app, 30.dp, themedIcons) }) {
                                if (kind == ActionArg.APP) finish(ActionChoice(pendingAction ?: GestureAction.OPEN_APP, app.key))
                                else shortcutApp = app
                            }
                        }
                    }
                    else -> {
                        if (shortcuts.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.action_shortcut_none),
                                    color = LocalOndaColors.current.onWallpaperMuted,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                        items(shortcuts, key = { it.id }) { sc ->
                            PickRow(sc.shortLabel?.toString() ?: sc.id) {
                                finish(ActionChoice(GestureAction.OPEN_SHORTCUT, Actions.shortcutArg(sc.`package`, sc.id)))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step != null) {
                    TextButton(onClick = { if (shortcutApp != null) shortcutApp = null else { step = null; pendingSetting = null } }) { Text(stringResource(R.string.back)) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
            }
        },
    )
}

/** Nome leggibile di una scelta, per mostrarla accanto al titolo dell'impostazione. */
@Composable
fun actionSummary(
    choice: ActionChoice,
    allApps: List<AppInfo>,
    noneLabel: String,
    profileName: (String) -> String? = { null },
): String = when (choice.action) {
    GestureAction.LAUNCHER_SET -> {
        val change = LauncherChange.decode(choice.arg)
        if (change == null) {
            stringResource(choice.action.labelRes)
        } else {
            val value = if (change.setting == LauncherSetting.PROFILE) {
                profileName(change.value) ?: stringResource(R.string.ls_profile_auto)
            } else {
                AutomationOverrides.presets(change.setting).firstOrNull { it.value == change.value }?.let { stringResource(it.labelRes) } ?: change.value
            }
            stringResource(change.setting.labelRes) + ": " + value + if (change.restore) " · " + stringResource(R.string.ls_restore_short) else ""
        }
    }
    GestureAction.NONE -> noneLabel
    GestureAction.WIDGET_SHOW -> {
        val place = WidgetVisibility.parseArg(choice.arg)?.placement
        stringResource(choice.action.labelRes) + (place?.let { " · " + stringResource(it.labelRes) } ?: "")
    }
    GestureAction.OPEN_APP -> allApps.firstOrNull { it.key == choice.arg }?.label ?: stringResource(choice.action.labelRes)
    GestureAction.BLOCK_APP, GestureAction.UNBLOCK_APP, GestureAction.HIDE_APP_NOTIFICATIONS ->
        stringResource(choice.action.labelRes) + ": " + (
            allApps.firstOrNull { it.key == choice.arg }?.label
                ?: allApps.firstOrNull { it.packageName == choice.arg.substringBefore('/') }?.label ?: "…"
            )
    GestureAction.OPEN_SHORTCUT -> {
        val pkg = Actions.parseShortcut(choice.arg)?.first
        val app = allApps.firstOrNull { it.packageName == pkg }?.label
        if (app != null) stringResource(R.string.action_shortcut_of, app) else stringResource(choice.action.labelRes)
    }
    else -> stringResource(choice.action.labelRes)
}

/** Icona di un'azione del catalogo (per il pulsante dei gesti, le righe del popup e la ricerca). */
fun actionIcon(action: GestureAction): ImageVector = when (action) {
    GestureAction.SEARCH -> Icons.Filled.Search
    GestureAction.NOTIFICATIONS -> Icons.Filled.Notifications
    GestureAction.ALL_APPS -> Icons.Filled.List
    GestureAction.LOCK_SCREEN -> Icons.Filled.Lock
    GestureAction.SETTINGS, GestureAction.QUICK_SETTINGS -> Icons.Filled.Settings
    GestureAction.OPEN_APP -> Icons.Filled.Apps
    GestureAction.LAUNCHER_SET -> Icons.Filled.Settings
    GestureAction.BLOCK_APP -> Icons.Filled.Lock
    GestureAction.UNBLOCK_APP -> Icons.Filled.LockOpen
    GestureAction.WIDGET_SHOW -> Icons.Filled.Widgets
    GestureAction.WIDGET_HIDE -> Icons.Filled.VisibilityOff
    GestureAction.HIDE_APP_NOTIFICATIONS -> Icons.Filled.NotificationsOff
    GestureAction.FLASHLIGHT -> Icons.Filled.FlashOn
    GestureAction.SILENT, GestureAction.SILENT_ON -> Icons.Filled.NotificationsOff
    GestureAction.SOUND_ON -> Icons.Filled.Notifications
    GestureAction.SCREENSHOT -> Icons.Filled.PhotoCamera
    GestureAction.RECENTS -> Icons.Filled.History
    GestureAction.OPEN_SHORTCUT -> Icons.Filled.Star
    GestureAction.OPEN_FOLDER -> Icons.Filled.Folder
    GestureAction.NONE -> Icons.Filled.Close
}

/** Icona di un'impostazione di Onda nel selettore delle azioni. */
fun launcherSettingIcon(setting: LauncherSetting): ImageVector = when (setting) {
    LauncherSetting.ICON_SIZE, LauncherSetting.APP_LABELS -> Icons.Filled.Apps
    LauncherSetting.TEXT_SIZE -> Icons.Filled.Search
    LauncherSetting.PROFILE -> Icons.Filled.Star
    LauncherSetting.GRAYSCALE, LauncherSetting.THEME -> Icons.Filled.Settings
    LauncherSetting.SHOW_CLOCK, LauncherSetting.SHOW_AGENDA, LauncherSetting.SHOW_SUMMARY, LauncherSetting.BLOCK_SPACING -> Icons.Filled.List
    LauncherSetting.SHOW_MEDIA, LauncherSetting.MUSIC_BACKDROP -> Icons.Filled.FlashOn
    LauncherSetting.HAPTICS -> Icons.Filled.Notifications
    LauncherSetting.WIDGET -> Icons.Filled.Widgets
    LauncherSetting.HIDE_NOTIFICATIONS -> Icons.Filled.NotificationsOff
}
