// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.Folder
import com.gabrielepiccione.onda.ui.components.AppIcon
import com.gabrielepiccione.onda.ui.theme.LocalOndaColors

/**
 * Cartella aperta dal pulsante flottante (o da un gesto): una griglia compatta sopra la home,
 * vicino al pollice. Tocco su un'app = la apre; tocco fuori o Indietro = chiude.
 */
@Composable
fun FolderPopup(
    folder: Folder,
    apps: List<AppInfo>,
    themedIcons: Boolean,
    /** Margine dal basso, per comparire sopra il pulsante che l'ha aperta. */
    bottomGap: Dp,
    leftHanded: Boolean,
    onApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
            contentAlignment = if (leftHanded) Alignment.BottomStart else Alignment.BottomEnd,
        ) {
            Box(Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = bottomGap)) {
                FolderPopupContent(folder, apps, themedIcons, onApp)
            }
        }
    }
}

/** Contenuto del popup, separato dalla finestra per gli screenshot dei test. */
@Composable
fun FolderPopupContent(folder: Folder, apps: List<AppInfo>, themedIcons: Boolean, onApp: (AppInfo) -> Unit) {
    val colors = LocalOndaColors.current
    val columns = apps.size.coerceIn(1, MAX_COLUMNS)
    Column(
        Modifier
            .width((CELL_DP * columns + 24).dp)
            .clip(RoundedCornerShape(28.dp))
            .background(colors.panel)
            // Assorbe i tocchi: non chiude il popup toccando lo sfondo della scheda
            .clickable(interactionSource = null, indication = null) {}
            .padding(12.dp),
    ) {
        Text(
            folder.name,
            color = colors.onWallpaper,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        ) {
            items(apps, key = { it.key }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onApp(app) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                ) {
                    AppIcon(app, 48.dp, themedIcons)
                    Spacer(Modifier.padding(top = 4.dp))
                    Text(
                        app.label,
                        color = colors.onWallpaper,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Colonne al massimo e larghezza di ogni cella (dp). */
private const val MAX_COLUMNS = 4
private const val CELL_DP = 76
