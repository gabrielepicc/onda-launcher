// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.AllState
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.MultiSelection
import com.gabrielepiccione.onda.data.normalizedForSearch

/**
 * Sceglie più app in una volta (per una cartella, per il riepilogo…): ricerca per nome, «seleziona tutte»
 * sulle app visibili e righe tonali per quelle scelte. [initial] sono le chiavi già scelte; con [allowEmpty]
 * si può confermare anche senza nessuna app (per togliere tutte quelle scelte prima).
 */
@Composable
fun AppMultiPickerDialog(
    title: String,
    apps: List<AppInfo>,
    themedIcons: Boolean,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    initial: Set<String> = emptySet(),
    allowEmpty: Boolean = false,
    confirmLabel: @Composable (Int) -> String = { stringResource(R.string.folder_add_apps_count, it) },
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AppMultiPickerContent(title, apps, themedIcons, onConfirm, onDismiss, initial, allowEmpty, confirmLabel)
    }
}

/** Il contenuto del popup, separato dal Dialog per gli screenshot. */
@Composable
internal fun AppMultiPickerContent(
    title: String,
    apps: List<AppInfo>,
    themedIcons: Boolean,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    initial: Set<String> = emptySet(),
    allowEmpty: Boolean = false,
    confirmLabel: @Composable (Int) -> String = { stringResource(R.string.folder_add_apps_count, it) },
) {
    val scheme = MaterialTheme.colorScheme
    var chosen by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) {
        val q = query.normalizedForSearch().trim()
        if (q.isEmpty()) apps else apps.filter { it.label.normalizedForSearch().contains(q) }
    }
    val shownKeys = remember(shown) { shown.map { it.key } }
    // Si contano solo le app ancora presenti nell'elenco
    val count = apps.count { it.key in chosen }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 32.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
    ) {
        Column(Modifier.padding(top = 24.dp, bottom = 16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Text(
                pluralStringResource(R.plurals.apps_selected, count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp),
            )
            OndaTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                pill = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(stringResource(R.string.search)) },
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            )
            if (shown.isNotEmpty()) {
                val all = MultiSelection.state(chosen, shownKeys)
                PickerRow(
                    selected = false,
                    onToggle = { chosen = MultiSelection.toggleAll(chosen, shownKeys) },
                    leading = { Spacer(Modifier.width(40.dp)) },
                    label = stringResource(R.string.select_all_apps),
                    emphasized = true,
                ) {
                    TriStateCheckbox(
                        state = when (all) {
                            AllState.NONE -> ToggleableState.Off
                            AllState.SOME -> ToggleableState.Indeterminate
                            AllState.ALL -> ToggleableState.On
                        },
                        onClick = null,
                        colors = CheckboxDefaults.colors(checkedColor = scheme.primary, checkmarkColor = scheme.onPrimary),
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), color = scheme.outlineVariant)
            }
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f, fill = false).heightIn(max = 520.dp),
            ) {
                if (shown.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.apps_none_found), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                items(shown, key = { it.key }) { app ->
                    val on = app.key in chosen
                    PickerRow(
                        selected = on,
                        onToggle = { chosen = if (on) chosen - app.key else chosen + app.key },
                        leading = { AppIcon(app, 40.dp, themedIcons) },
                        label = app.label,
                    ) {
                        Checkbox(
                            checked = on,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = scheme.primary, checkmarkColor = scheme.onPrimary),
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Button(
                    onClick = { onConfirm(apps.filter { it.key in chosen }.map { it.key }) },
                    enabled = allowEmpty || count > 0,
                ) { Text(confirmLabel(count)) }
            }
        }
    }
}

/** Riga del popup: icona, nome e casella a destra; quando è scelta si colora con il contenitore secondario. */
@Composable
private fun PickerRow(
    selected: Boolean,
    onToggle: () -> Unit,
    leading: @Composable () -> Unit,
    label: String,
    emphasized: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (selected) scheme.secondaryContainer else Color.Transparent, label = "pickerRow")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .toggleable(value = selected, role = Role.Checkbox) { onToggle() }
            .padding(start = 12.dp, end = 4.dp),
    ) {
        leading()
        Text(
            label,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
        )
        trailing()
    }
}
