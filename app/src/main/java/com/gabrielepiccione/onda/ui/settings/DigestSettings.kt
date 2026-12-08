// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.DigestStore
import com.gabrielepiccione.onda.data.ScheduledDigest
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.ui.components.AppMultiPickerDialog
import com.gabrielepiccione.onda.ui.components.ChoiceRow
import com.gabrielepiccione.onda.ui.components.SwitchRow
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors
import java.time.ZonedDateTime

/**
 * Riepilogo programmato: quali app trattenere, quante consegne al giorno, le notifiche silenziose e l'elenco di
 * quelle trattenute. Serve l'accesso alle notifiche; per la consegna anche il permesso di pubblicarne.
 */
@Composable
internal fun DigestSettings(
    settings: Settings,
    allApps: List<AppInfo>,
    status: SettingsStatus,
    actions: SettingsActions,
    onEdit: ((Settings) -> Settings) -> Unit,
) {
    val colors = LocalOndaColors.current
    var picking by remember { mutableStateOf(false) }
    val held by DigestStore.held.collectAsState()
    SettingsSection(stringResource(R.string.digest_section)) {
        Text(stringResource(R.string.digest_explain), color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium)
        SettingsItem(
            stringResource(R.string.digest_apps_add),
            stringResource(R.string.digest_apps_sub),
            onClick = {
                picking = true
                if (!status.notificationAccess) actions.notificationAccess() else if (!status.postNotifications) actions.postNotifications()
            },
        )
        settings.digestApps.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg }?.label?.let { pkg to it } ?: (pkg to pkg) }
            .sortedBy { it.second.lowercase() }
            .forEach { (pkg, label) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(label, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEdit { it.copy(digestApps = it.digestApps - pkg) } }) { Text(stringResource(R.string.remove)) }
                }
            }
        if (settings.digestApps.isNotEmpty()) {
            ChoiceRow(
                stringResource(R.string.digest_times),
                ScheduledDigest.TIMES_CHOICES.map { n ->
                    n to stringResource(if (n == 2) R.string.digest_times_two else R.string.digest_times_three)
                },
                settings.digestTimesPerDay,
            ) { v -> onEdit { it.copy(digestTimesPerDay = v) } }
            SwitchRow(stringResource(R.string.digest_conversations), stringResource(R.string.digest_conversations_sub), settings.digestExcludeConversations) { v ->
                onEdit { it.copy(digestExcludeConversations = v) }
            }
            SwitchRow(stringResource(R.string.digest_silent), stringResource(R.string.digest_silent_sub), settings.digestIncludeSilent) { v ->
                onEdit { it.copy(digestIncludeSilent = v) }
            }
            val next = remember(settings.digestTimesPerDay, held.size) {
                ScheduledDigest.nextDeliveryLabel(ZonedDateTime.now(), ScheduledDigest.slots(settings.digestTimesPerDay))
            }
            SettingsItem(
                stringResource(R.string.digest_open),
                pluralStringResource(R.plurals.digest_title, held.size, held.size) + " · " + stringResource(R.string.digest_next, next),
                onClick = { actions.openDigest() },
            )
        }
    }
    if (picking) {
        // Tutte le app, con quelle già nel riepilogo spuntate: si aggiungono e si tolgono nello stesso posto
        val pickable = remember(allApps) { allApps.distinctBy { it.packageName }.sortedBy { it.label.lowercase() } }
        AppMultiPickerDialog(
            title = stringResource(R.string.digest_apps_add),
            apps = pickable,
            themedIcons = settings.themedIcons,
            initial = pickable.filter { it.packageName in settings.digestApps }.map { it.key }.toSet(),
            allowEmpty = true,
            confirmLabel = { n -> stringResource(R.string.apps_save_count, n) },
            onConfirm = { keys ->
                val packages = keys.mapNotNull { k -> pickable.firstOrNull { it.key == k }?.packageName }
                // Le app non più installate restano nell'elenco finché non si tolgono a mano
                onEdit { s -> s.copy(digestApps = s.digestApps.filter { p -> pickable.none { it.packageName == p } }.toSet() + packages) }
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}
