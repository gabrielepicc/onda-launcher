// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Process
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.MessageLine
import com.gabrielepiccione.onda.data.NotificationItem
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.ThemeMode
import com.gabrielepiccione.onda.ui.theme.OndaTheme
import com.gabrielepiccione.onda.util.ReadabilityVeil
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.robolectric.RuntimeEnvironment

/**
 * Strumenti per gli screenshot delle schermate su JVM (Robolectric + Roborazzi), senza telefono né emulatore.
 * Le immagini finiscono in `app/build/outputs/roborazzi/` con `./gradlew recordRoborazziDebug`.
 */
object ScreenshotKit {
    /** Sfondi di prova: chiaro (il caso difficile per il testo bianco) e scuro. */
    enum class Wallpaper(val colors: List<Color>) {
        DARK(listOf(Color(0xFF0E1A2B), Color(0xFF3A4A5E), Color(0xFF8A5A3C))),
        LIGHT(listOf(Color(0xFFF4F1EA), Color(0xFFD9E4EC), Color(0xFFB8C9D6))),
    }

    /** Una variante da fotografare: tema, scala del carattere di sistema e sfondo. */
    data class Variant(val dark: Boolean, val fontScale: Float, val wallpaper: Wallpaper = Wallpaper.DARK) {
        val suffix: String get() = (if (dark) "scuro" else "chiaro") + "_font" + (fontScale * 100).toInt() + "_sfondo-" + wallpaper.name.lowercase()
    }

    val VARIANTS = listOf(
        Variant(dark = true, fontScale = 1f),
        Variant(dark = true, fontScale = 1.3f),
        Variant(dark = false, fontScale = 1f, wallpaper = Wallpaper.LIGHT),
        Variant(dark = true, fontScale = 1f, wallpaper = Wallpaper.LIGHT),
    )

    @OptIn(ExperimentalRoborazziApi::class)
    fun shoot(rule: ComposeContentTestRule, name: String, variant: Variant, settings: Settings = Settings(), content: @Composable () -> Unit) {
        RuntimeEnvironment.setFontScale(variant.fontScale)
        rule.setContent {
            val luminance = variant.wallpaper.colors.map { it.luminance() }.average().toFloat()
            OndaTheme(settings.copy(themeMode = if (variant.dark) ThemeMode.DARK else ThemeMode.LIGHT, dynamicColor = false), wallpaperLuminance = luminance) {
                // Come in home: lo sfondo e sopra il velo regolato sulla sua luminosità
                val veil = ReadabilityVeil.homeAlpha(settings.wallpaperDim, luminance, variant.dark)
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(variant.wallpaper.colors))
                        .background((if (variant.dark) Color.Black else Color.White).copy(alpha = veil)),
                ) { content() }
            }
        }
        rule.waitForIdle()
        captureScreenRoboImage("build/outputs/roborazzi/${name}_${variant.suffix}.png")
    }

    fun icon(argb: Int): androidx.compose.ui.graphics.ImageBitmap =
        Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).apply { eraseColor(argb) }.asImageBitmap()

    fun app(label: String, argb: Int, favorite: Boolean = true) = AppInfo(
        key = "pkg.${label.lowercase()}/.Main",
        component = ComponentName("pkg.${label.lowercase()}", "pkg.${label.lowercase()}.Main"),
        user = Process.myUserHandle(),
        label = label,
        originalLabel = label,
        icon = icon(argb),
        mono = null,
        isWorkProfile = false,
        isFavorite = favorite,
        isHidden = false,
        swipeTarget = null,
    )

    private fun action(title: String) = Notification.Action.Builder(null, title, null).build()

    /** Notifica di gruppo come quelle di WhatsApp: risposta diretta e due azioni dell'app. */
    fun chat(app: AppInfo, now: Long) = NotificationItem(
        key = "n1",
        packageName = app.packageName,
        title = "Calcetto del giovedì (4 messaggi)",
        text = "Luca: @Gabriele @Marco ci siete stasera? Porto io il pallone",
        postTime = now - 60_000,
        contentIntent = null,
        autoCancel = true,
        clearable = true,
        messages = listOf(MessageLine("Luca", "@Gabriele @Marco ci siete stasera? Porto io il pallone")),
        replyAction = Notification.Action.Builder(null, "Rispondi", null).addRemoteInput(RemoteInput.Builder("r").build()).build(),
        actions = listOf(action("Segna come letto"), action("Silenzia")),
        messageCount = 4,
        conversationTitle = "Calcetto del giovedì",
    )
}
