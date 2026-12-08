// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.sheets

import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.gabrielepiccione.onda.R
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.NotificationItem
import com.gabrielepiccione.onda.ui.components.AppIcon
import com.gabrielepiccione.onda.ui.components.relativeTime
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors
import com.gabrielepiccione.onda.util.HapticEvent
import com.gabrielepiccione.onda.util.LocalOndaHaptics

/**
 * Risposta rapida a UNA notifica: un foglio in basso con chi scrive, gli ultimi messaggi e il campo di testo.
 * La tastiera si apre subito, la home resta visibile (velata) sopra il foglio, e dopo l'invio il foglio si chiude.
 * Tocco fuori o Indietro: chiude senza inviare (il testo scritto resta finché il foglio non si chiude).
 */
@Composable
fun QuickReplySheet(
    app: AppInfo,
    item: NotificationItem,
    themedIcons: Boolean,
    /** Invia la risposta; false se l'app non l'ha accettata. */
    onSend: (String) -> Boolean,
    /** Apre la conversazione nell'app (tocco su chi scrive). */
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            window?.setGravity(Gravity.BOTTOM)
            // La finestra sale con la tastiera, che si apre insieme al foglio
            @Suppress("DEPRECATION")
            window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE,
            )
        }
        QuickReplyContent(app, item, themedIcons, onSend, onOpen, onDismiss)
    }
}

/** Contenuto del foglio, separato dalla finestra per gli screenshot dei test. */
@Composable
fun QuickReplyContent(
    app: AppInfo,
    item: NotificationItem,
    themedIcons: Boolean,
    onSend: (String) -> Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    autoFocus: Boolean = true,
) {
    val colors = LocalOndaColors.current
    val haptics = LocalOndaHaptics.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    var draft by rememberSaveable(item.key) { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    if (autoFocus) {
        LaunchedEffect(item.key) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    fun send() {
        val text = draft.trim()
        if (text.isEmpty()) return
        if (onSend(text)) {
            haptics?.perform(HapticEvent.CONFIRM)
            keyboard?.hide()
            onDismiss()
        } else {
            failed = true
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.panel)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
    ) {
        // Chi scrive: tocco = apre la conversazione nell'app
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = stringResource(R.string.notif_open_conversation)) { onOpen() }
                    .padding(vertical = 6.dp),
            ) {
                Box {
                    Avatar(item, size = 44.dp)
                    Box(Modifier.align(Alignment.BottomEnd).size(18.dp).clip(CircleShape).background(colors.panel), contentAlignment = Alignment.Center) {
                        AppIcon(app, 16.dp, themedIcons)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.replyTo,
                        color = colors.onWallpaper,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        app.label + " · " + relativeTime(item.postTime),
                        color = colors.onWallpaperMuted,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.onWallpaperMuted)
            }
        }

        // Gli ultimi messaggi, con il mittente nei gruppi
        Column(
            Modifier
                .padding(top = 6.dp, end = 12.dp)
                .heightIn(max = MESSAGES_MAX_HEIGHT.dp)
                .verticalScroll(rememberScrollState(), reverseScrolling = true),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val lines = item.messages.takeLast(MAX_MESSAGES)
            val group = item.conversationTitle != null
            if (lines.isEmpty()) {
                Text(item.text, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
            } else {
                lines.forEach { m ->
                    Text(
                        if (group && m.sender.isNotBlank()) m.sender + ": " + m.text else m.text,
                        color = colors.onWallpaper,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }

        if (failed) {
            Text(
                stringResource(R.string.notif_reply_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // Campo di risposta e invio
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.padding(top = 12.dp, end = 4.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, colors.accent, RoundedCornerShape(24.dp))
                    .background(colors.panelHigh)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draft.isEmpty()) {
                    Text(
                        stringResource(R.string.notif_reply_to, item.replyTo),
                        color = colors.onWallpaperMuted,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it; failed = false },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onWallpaper),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            Spacer(Modifier.width(8.dp))
            val cdSend = stringResource(R.string.notif_send)
            val ready = draft.isNotBlank()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (ready) colors.accent else colors.panelHigh)
                    .semantics { contentDescription = cdSend }
                    .clickable(enabled = ready) { send() },
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, null, tint = if (ready) colors.onAccent else colors.onWallpaperMuted)
            }
        }
        // Spazio sotto il campo, così non tocca la tastiera
        Spacer(Modifier.padding(bottom = 4.dp))
    }
}

/** Messaggi mostrati sopra il campo: quanto basta per ricordare la conversazione. */
private const val MAX_MESSAGES = 4

/** Altezza massima dei messaggi: oltre, scorrono (il campo resta sempre in vista). */
private const val MESSAGES_MAX_HEIGHT = 220
