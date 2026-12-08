// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.data.HomeDensity
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.WidgetManager
import com.gabrielepiccione.onda.ui.components.AppListRow
import com.gabrielepiccione.onda.ui.components.FavoriteRow
import com.gabrielepiccione.onda.data.HeldNotification
import com.gabrielepiccione.onda.ui.sheets.AppQuickPopup
import com.gabrielepiccione.onda.ui.sheets.DigestContent
import com.gabrielepiccione.onda.data.Folder
import com.gabrielepiccione.onda.ui.sheets.FolderPopupContent
import com.gabrielepiccione.onda.ui.sheets.QuickReplyContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshot di home e popup in ogni variante (tema, carattere 1,3, sfondo chiaro). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Application vuota: quella di Onda avvia il backup con WorkManager, che nei test non c'è
@Config(sdk = [35], qualifiers = "it-w393dp-h852dp-xxhdpi", application = Application::class)
class HomeScreensTest(private val variant: ScreenshotKit.Variant) {
    @get:Rule val rule = createComposeRule()

    private val whatsapp = ScreenshotKit.app("WhatsApp", 0xFF25D366.toInt())
    private val favorites = listOf(
        whatsapp,
        ScreenshotKit.app("Telefono", 0xFF4285F4.toInt()),
        ScreenshotKit.app("Fotocamera", 0xFF9E9E9E.toInt()),
        ScreenshotKit.app("Spotify", 0xFF1DB954.toInt()),
        ScreenshotKit.app("Calendario", 0xFF3F51B5.toInt()),
        ScreenshotKit.app("Impostazioni di sistema", 0xFF607D8B.toInt()),
    )

    @Test
    fun popup() = ScreenshotKit.shoot(rule, "popup_whatsapp", variant) {
        val now = System.currentTimeMillis()
        AppQuickPopup(
            app = whatsapp,
            anchor = null,
            shortcuts = emptyList(),
            shortcutIcon = { null },
            notifications = listOf(ScreenshotKit.chat(whatsapp, now)),
            widgetIds = emptyList(),
            relatedApps = emptyList(),
            onRelatedApp = {},
            onEdit = {},
            widgets = WidgetManager(RuntimeEnvironment.getApplication()),
            themedIcons = false,
            onOpenApp = {},
            onShortcut = {},
            onNotification = {},
            onDismissNotification = {},
            onNotificationAction = { _, _ -> },
            onReply = {},
            onToggleFavorite = {},
            onInfo = {},
            onUninstall = {},
            onMoreOptions = {},
            onDismiss = {},
        )
    }

    @Test
    fun rispostaRapida() = ScreenshotKit.shoot(rule, "risposta_rapida", variant) {
        // Come nel dialogo: home velata dietro, il foglio in basso (sopra la tastiera sul telefono)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)), contentAlignment = Alignment.BottomCenter) {
            QuickReplyContent(
                app = whatsapp,
                item = ScreenshotKit.chat(whatsapp, System.currentTimeMillis()),
                themedIcons = false,
                onSend = { true },
                onOpen = {},
                onDismiss = {},
                autoFocus = false,
            )
        }
    }

    @Test
    fun riepilogoProgrammato() = ScreenshotKit.shoot(rule, "riepilogo_programmato", variant) {
        val now = System.currentTimeMillis()
        val held = listOf(
            HeldNotification("1", "pkg.whatsapp", "Offerte della settimana", "Sconti fino al 40% su tutto il reparto", now - 600_000),
            HeldNotification("2", "pkg.whatsapp", "Nuovo episodio", "", now - 3_600_000),
            HeldNotification("3", "pkg.spotify", "Il tuo riepilogo musicale", "Scopri cosa hai ascoltato quest'anno", now - 7_200_000),
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            DigestContent(held, { pkg -> favorites.firstOrNull { it.packageName == pkg } }, themedIcons = false, onOpen = {}, onClear = {})
        }
    }

    @Test
    fun cartellaDalPulsante() = ScreenshotKit.shoot(rule, "cartella_popup", variant) {
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomEnd) {
            FolderPopupContent(
                folder = Folder("f1", "Lavoro"),
                apps = favorites.take(6),
                themedIcons = false,
                onApp = {},
            )
        }
    }

    @Test
    fun elencoConLavoroInPausa() = ScreenshotKit.shoot(rule, "elenco_lavoro_in_pausa", variant) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 48.dp)) {
            listOf(
                ScreenshotKit.app("Gmail", 0xFFEA4335.toInt()),
                ScreenshotKit.app("Gmail", 0xFFEA4335.toInt()).copy(isWorkProfile = true),
                ScreenshotKit.app("Teams", 0xFF5B5FC7.toInt()).copy(isWorkProfile = true, isPaused = true),
                ScreenshotKit.app("Outlook", 0xFF0078D4.toInt()).copy(isWorkProfile = true, isPaused = true),
            ).forEach { app ->
                AppListRow(app = app, hasNotification = false, showIcon = true, themedIcons = false, onClick = {}, onLongClick = {})
            }
        }
    }

    @Test fun preferitiNormale() = favorites(HomeDensity.NORMAL)

    @Test fun preferitiCompatta() = favorites(HomeDensity.COMPACT)

    @Test fun preferitiAriosa() = favorites(HomeDensity.SPACIOUS)

    private fun favorites(density: HomeDensity) =
        ScreenshotKit.shoot(rule, "home_preferiti_${density.name.lowercase()}", variant, Settings(homeDensity = density)) {
            val now = System.currentTimeMillis()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 48.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                favorites.forEach { app ->
                    FavoriteRow(
                        app = app,
                        swipeTarget = null,
                        notifications = if (app == whatsapp) listOf(ScreenshotKit.chat(app, now)) else emptyList(),
                        showIcon = true,
                        themedIcons = false,
                        onClick = {},
                        onLongClick = {},
                        onSwipe = {},
                        onNotificationClick = {},
                        onNotificationDismiss = {},
                    )
                }
            }
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants() = ScreenshotKit.VARIANTS.map { arrayOf<Any>(it) }
    }
}
