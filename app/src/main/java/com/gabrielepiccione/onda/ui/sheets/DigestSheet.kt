// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.sheets

import android.view.Gravity
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.HeldNotification
import com.gabrielepiccione.onda.ui.components.AppIcon
import com.gabrielepiccione.onda.ui.components.relativeTime
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors

/** Riepilogo programmato: le notifiche trattenute, per app; tocco = apre, «Svuota» = si riparte da zero. */
@Composable
fun DigestSheet(
    held: List<HeldNotification>,
    appOf: (String) -> AppInfo?,
    themedIcons: Boolean,
    onOpen: (HeldNotification) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            window?.setGravity(Gravity.BOTTOM)
        }
        DigestContent(held, appOf, themedIcons, onOpen, onClear)
    }
}

/** Contenuto del foglio, separato dalla finestra per gli screenshot dei test. */
@Composable
fun DigestContent(
    held: List<HeldNotification>,
    appOf: (String) -> AppInfo?,
    themedIcons: Boolean,
    onOpen: (HeldNotification) -> Unit,
    onClear: () -> Unit,
) {
    val colors = LocalOndaColors.current
    val groups = held.groupBy { it.packageName }.entries.sortedByDescending { e -> e.value.maxOf { it.postTime } }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.panel)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.digest_title, held.size, held.size),
                color = colors.onWallpaper,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (held.isNotEmpty()) TextButton(onClick = onClear) { Text(stringResource(R.string.digest_clear)) }
        }
        if (held.isEmpty()) {
            Text(
                stringResource(R.string.digest_empty),
                color = colors.onWallpaperMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
        LazyColumn(Modifier.heightIn(max = 520.dp)) {
            groups.forEach { (pkg, items) ->
                val app = appOf(pkg)
                item(key = "h_$pkg") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                        if (app != null) {
                            AppIcon(app, 24.dp, themedIcons)
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(app?.label ?: pkg, color = colors.accent, style = MaterialTheme.typography.titleSmall)
                    }
                }
                items(items, key = { it.key }) { n ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpen(n) }
                            .heightIn(min = 48.dp)
                            .padding(start = 34.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                n.title.ifBlank { n.text },
                                color = colors.onWallpaper,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(relativeTime(n.postTime), color = colors.onWallpaperMuted, style = MaterialTheme.typography.labelMedium)
                        }
                        if (n.title.isNotBlank() && n.text.isNotBlank()) {
                            Text(n.text, color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

