// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.home

import com.gabrielepiccione.onda.data.ActionArg
import com.gabrielepiccione.onda.data.GestureAction
import com.gabrielepiccione.onda.ui.theme.LocalOndaTokens
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors
import com.gabrielepiccione.onda.ui.components.AppMultiPickerDialog
import com.gabrielepiccione.onda.ui.components.TonalIcon
import com.gabrielepiccione.onda.ui.components.AppIcon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shortcut
import androidx.compose.material.icons.filled.SwapVert
import com.gabrielepiccione.onda.ui.components.ChoiceRow
import com.gabrielepiccione.onda.data.StackLayout
import android.content.pm.ShortcutInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.ActionChoice
import com.gabrielepiccione.onda.data.Actions
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.Folder
import com.gabrielepiccione.onda.data.FolderIcons
import com.gabrielepiccione.onda.data.WidgetManager
import com.gabrielepiccione.onda.data.WidgetSize
import com.gabrielepiccione.onda.data.WidgetSizing
import com.gabrielepiccione.onda.ui.components.ActionPickerDialog
import com.gabrielepiccione.onda.ui.components.ActionRow
import com.gabrielepiccione.onda.ui.components.DestructiveRow
import com.gabrielepiccione.onda.ui.components.GroupCard
import com.gabrielepiccione.onda.ui.components.LocalWidgetSizeSetter
import com.gabrielepiccione.onda.ui.components.LocalWidgetSizes
import com.gabrielepiccione.onda.ui.components.SheetScaffold
import com.gabrielepiccione.onda.ui.components.WidgetSizeControls
import com.gabrielepiccione.onda.ui.components.actionSummary

/**
 * Menu della cartella: intestazione con icona (tocco = cambia) e nome (tocco = rinomina); gruppo «Cartella»
 * (Rinomina, Icona, Azione dello swipe, Sposta su/giù), gruppo «Widget nella cartella» con una riga per widget
 * (tocco = il suo menu) e «Aggiungi widget»; «Elimina cartella» in fondo.
 */
@Composable
fun FolderSheet(
    folder: Folder,
    widgets: WidgetManager,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRename: (String) -> Unit,
    onMove: (Int) -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onChangeIcon: () -> Unit = {},
    onWidgetHeight: (Int?) -> Unit = {},
    allApps: List<AppInfo> = emptyList(),
    shortcutsOf: (AppInfo) -> List<ShortcutInfo> = { emptyList() },
    themedIcons: Boolean = false,
    accessibilityEnabled: Boolean = true,
    onAccessibility: () -> Unit = {},
    onSwipe: (ActionChoice) -> Unit = {},
    onWidgetLayout: (StackLayout) -> Unit = {},
    /** «Ordine nel carosello»: apre il foglio per riordinare i widget della cartella. */
    onEditOrder: () -> Unit = {},
    apps: List<AppInfo> = emptyList(),
    /** Aggiunge app scelte dall'elenco. */
    onAddApps: (List<String>) -> Unit = {},
    /** Toglie un'app o una scorciatoia dalla cartella. */
    onRemoveEntry: (String) -> Unit = {},
    /** Aggiunge una scorciatoia di un'app (scelta come azione «Apri una scorciatoia»). */
    onAddShortcut: (ActionChoice) -> Unit = {},
) {
    var renaming by remember { mutableStateOf(false) }
    var pickingSwipe by remember { mutableStateOf(false) }
    var widgetMenu by remember { mutableStateOf<Int?>(null) }
    var pickingApps by remember { mutableStateOf(false) }
    var pickingShortcut by remember { mutableStateOf(false) }
    val pm = LocalContext.current.packageManager
    val iconLabel = stringResource(R.string.folder_icon)
    fun labelOf(id: Int): String? = widgets.infoFor(id)?.let { runCatching { it.loadLabel(pm) }.getOrNull() }

    SheetScaffold(
        title = folder.name,
        onDismiss = onDismiss,
        // Tocco sull'icona: la cambia
        icon = {
            FolderIcon(
                folder,
                apps,
                40.dp,
                themedIcons,
                Modifier.clickable { onChangeIcon(); onDismiss() }.semantics { contentDescription = iconLabel },
            )
        },
    ) {
        // Ordine dei gruppi: identità → contenuto (app e scorciatoie, widget) → comportamento → elimina
        GroupCard(stringResource(R.string.folder_group_folder), container = MaterialTheme.colorScheme.surfaceContainer) {
            ActionRow(Icons.Filled.Edit, stringResource(R.string.rename), folder.name) { renaming = true }
            ActionRow(Icons.Filled.Palette, stringResource(R.string.folder_icon)) { onChangeIcon(); onDismiss() }
        }
        GroupCard(stringResource(R.string.folder_group_apps), container = MaterialTheme.colorScheme.surfaceContainer) {
            if (apps.isEmpty()) {
                Text(stringResource(R.string.folder_apps_empty), color = LocalOndaColors.current.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium)
            }
            apps.forEach { app -> FolderEntryRow(app, themedIcons) { onRemoveEntry(app.key) } }
            ActionRow(Icons.Filled.Add, stringResource(R.string.folder_add_apps)) { pickingApps = true }
            ActionRow(Icons.Filled.Shortcut, stringResource(R.string.folder_add_shortcut), stringResource(R.string.folder_add_shortcut_sub)) { pickingShortcut = true }
        }
        GroupCard(stringResource(R.string.folder_group_widgets), container = MaterialTheme.colorScheme.surfaceContainer) {
            // Una riga per widget con l'icona e il nome dell'app che lo fornisce: il tocco apre il suo menu (misure, rimozione)
            folder.widgets.forEach { id ->
                val provider = widgets.infoFor(id)?.provider?.packageName
                val owner = allApps.firstOrNull { it.packageName == provider }
                WidgetEntryRow(
                    label = labelOf(id) ?: stringResource(R.string.widget_number, id),
                    owner = owner,
                    themedIcons = themedIcons,
                ) { widgetMenu = id }
            }
            ActionRow(Icons.Filled.Add, stringResource(R.string.folder_add_widget)) { onAddWidget(); onDismiss() }
            if (folder.widgets.size > 1) {
                ActionRow(Icons.Filled.SwapVert, stringResource(R.string.order_open)) { onEditOrder(); onDismiss() }
                ChoiceRow(
                    stringResource(R.string.stack_layout),
                    listOf(StackLayout.CAROUSEL to stringResource(R.string.stack_layout_carousel), StackLayout.ROWS to stringResource(R.string.stack_layout_rows)),
                    folder.widgetLayout,
                    onSelect = onWidgetLayout,
                )
            }
        }
        GroupCard(stringResource(R.string.folder_group_behavior), container = MaterialTheme.colorScheme.surfaceContainer) {
            ActionRow(
                Icons.Filled.PlayArrow,
                stringResource(R.string.folder_swipe),
                actionSummary(Actions.decode(folder.swipe), allApps, stringResource(R.string.folder_swipe_open)),
            ) { pickingSwipe = true }
            if (canMoveUp || canMoveDown) {
                Text(stringResource(R.string.edit_position), color = LocalOndaColors.current.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    if (canMoveUp) {
                        FilledTonalButton(onClick = { onMove(-1) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, null)
                            Text(stringResource(R.string.move_up), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    if (canMoveDown) {
                        FilledTonalButton(onClick = { onMove(1) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, null)
                            Text(stringResource(R.string.move_down), modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }
        }
        DestructiveRow(
            Icons.Filled.Delete,
            stringResource(R.string.folder_delete),
            stringResource(R.string.folder_delete_confirm, folder.name),
            supporting = stringResource(R.string.folder_delete_sub),
            confirmLabel = stringResource(R.string.delete),
        ) {
            onDelete(); onDismiss()
        }
    }

    widgetMenu?.let { id ->
        FolderWidgetSheet(
            folder = folder,
            id = id,
            label = labelOf(id) ?: stringResource(R.string.widget_number, id),
            widgets = widgets,
            onWidgetHeight = onWidgetHeight,
            onRemove = { onRemoveWidget(id); widgetMenu = null },
            onDismiss = { widgetMenu = null },
        )
    }
    if (pickingApps) {
        AppMultiPickerDialog(
            title = stringResource(R.string.folder_add_apps),
            apps = allApps.filter { a -> apps.none { it.key == a.key } },
            themedIcons = themedIcons,
            onConfirm = { keys -> pickingApps = false; onAddApps(keys) },
            onDismiss = { pickingApps = false },
        )
    }
    if (pickingShortcut) {
        ActionPickerDialog(
            title = stringResource(R.string.folder_add_shortcut),
            current = ActionChoice(GestureAction.NONE),
            allApps = allApps,
            shortcutsOf = shortcutsOf,
            themedIcons = themedIcons,
            accessibilityEnabled = accessibilityEnabled,
            onAccessibility = onAccessibility,
            onPick = { choice -> if (choice.action == GestureAction.OPEN_SHORTCUT) onAddShortcut(choice) },
            onDismiss = { pickingShortcut = false },
            startAt = ActionArg.SHORTCUT,
        )
    }
    if (pickingSwipe) {
        ActionPickerDialog(
            title = stringResource(R.string.folder_swipe),
            current = Actions.decode(folder.swipe),
            allApps = allApps,
            shortcutsOf = shortcutsOf,
            themedIcons = themedIcons,
            accessibilityEnabled = accessibilityEnabled,
            onAccessibility = onAccessibility,
            onPick = onSwipe,
            onDismiss = { pickingSwipe = false },
            noneLabel = stringResource(R.string.folder_swipe_open),
        )
    }
    if (renaming) {
        NameDialog(stringResource(R.string.folder_rename), folder.name, onDismiss = { renaming = false }) { onRename(it); renaming = false }
    }
}

/** Menu di un widget della cartella: le dimensioni (uguali per i widget della cartella) e la rimozione. */
@Composable
private fun FolderWidgetSheet(
    folder: Folder,
    id: Int,
    label: String,
    widgets: WidgetManager,
    onWidgetHeight: (Int?) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    SheetScaffold(title = label, onDismiss = onDismiss) {
        GroupCard(stringResource(R.string.widget_group_size), container = MaterialTheme.colorScheme.surfaceContainer) {
            val defaultHeight = remember(folder.widgets) {
                folder.widgets.mapNotNull { widgets.infoFor(it) }
                    .maxOfOrNull { with(density) { it.minHeight.toDp().value.toInt() } }
                    ?.coerceIn(FolderIcons.HEIGHT_RANGE.first, FolderIcons.HEIGHT_RANGE.last) ?: 160
            }
            val key = WidgetSizing.folderKey(folder.id)
            val setSize = LocalWidgetSizeSetter.current
            WidgetSizeControls(
                size = LocalWidgetSizes.current[key] ?: WidgetSize(),
                height = folder.widgetHeightDp ?: defaultHeight,
                defaultHeight = defaultHeight,
                maxWidth = LocalConfiguration.current.screenWidthDp - 48,
                onSize = { size -> setSize(key, size) },
                onHeight = { h -> onWidgetHeight(h) },
            )
            if (folder.widgets.size > 1) {
                Text(stringResource(R.string.folder_widget_size_note), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        DestructiveRow(Icons.Filled.Delete, stringResource(R.string.widget_remove), stringResource(R.string.widget_remove_confirm_named, label)) {
            onRemove()
        }
    }
}

/** Un'app o una scorciatoia nella cartella: icona, nome e il pulsante per toglierla. */
@Composable
private fun FolderEntryRow(app: AppInfo, themedIcons: Boolean, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        AppIcon(app, 40.dp, themedIcons)
        Text(
            app.label,
            color = LocalOndaColors.current.onWallpaper,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
        )
        IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, stringResource(R.string.folder_remove_entry, app.label)) }
    }
}

/** Un widget della cartella con l'icona dell'app che lo fornisce, così si capisce di chi è. */
@Composable
private fun WidgetEntryRow(label: String, owner: AppInfo?, themedIcons: Boolean, onClick: () -> Unit) {
    val colors = LocalOndaColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(LocalOndaTokens.current.shapes.medium).clickable(onClick = onClick),
    ) {
        if (owner != null) AppIcon(owner, 40.dp, themedIcons) else TonalIcon(Icons.Filled.Widgets)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(label, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
            if (owner != null) Text(stringResource(R.string.folder_widget_of, owner.label), color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = colors.onWallpaperMuted)
    }
}
