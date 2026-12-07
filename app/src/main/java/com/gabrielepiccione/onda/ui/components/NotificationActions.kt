// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.components

import android.app.Notification
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.Icon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.NotificationItem

/**
 * Le azioni di una notifica su UNA riga, mai a capo: se non ci stanno tutte la riga scorre di lato.
 * Gerarchia: «Rispondi» è l'azione più usata, quindi viene per prima, piena e con l'icona; le azioni
 * dell'app (Segna come letto, Silenzia…) seguono come pulsanti a contorno, meno pesanti.
 */
@Composable
fun NotificationActionRow(
    item: NotificationItem,
    onAction: (Notification.Action) -> Unit,
    onReply: () -> Unit,
    modifier: Modifier = Modifier,
    /** Nasconde «Rispondi» (per esempio mentre il campo di risposta è già aperto). */
    showReply: Boolean = true,
) {
    if (item.actions.isEmpty() && !(item.canReply && showReply)) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(rememberScrollState()),
    ) {
        if (item.canReply && showReply) ActionPill(stringResource(R.string.notif_reply), primary = true, onClick = onReply)
        item.actions.forEach { a -> ActionPill(a.title?.toString().orEmpty(), primary = false) { onAction(a) } }
    }
}

/** Pulsante a pillola: pieno col colore primario e icona (azione principale) o a contorno; tocco da 48 dp. */
@Composable
private fun ActionPill(label: String, primary: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 40.dp)
            .clip(shape)
            .then(if (primary) Modifier.background(scheme.primary) else Modifier.border(1.dp, scheme.outline, shape))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = if (primary) 14.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    ) {
        if (primary) {
            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            color = if (primary) scheme.onPrimary else scheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            softWrap = false,
        )
    }
}
