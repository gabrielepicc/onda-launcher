// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.core.icons.IconRenderer
import com.gabrielepiccione.onda.core.icons.IconShape
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Le icone vecchio stile (lettera libera, tessera con margine) devono avere la grandezza di quelle adattive. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w393dp-h852dp-xxhdpi", application = Application::class)
class IconScreensTest(private val variant: ScreenshotKit.Variant) {
    @get:Rule val rule = createComposeRule()

    private fun legacy(draw: (Canvas, Paint) -> Unit): Drawable {
        val b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), Paint(Paint.ANTI_ALIAS_FLAG))
        return BitmapDrawable(RuntimeEnvironment.getApplication().resources, b)
    }

    @Test
    fun iconeVecchioStile() = ScreenshotKit.shoot(rule, "icone_vecchio_stile", variant) {
        val letter = legacy { c, p ->
            p.color = 0xFF202020.toInt()
            p.textSize = 60f
            c.drawText("A", 78f, 118f, p)
        }
        val tile = legacy { c, p ->
            p.color = 0xFF26C281.toInt()
            c.drawRoundRect(36f, 36f, 156f, 156f, 24f, 24f, p)
        }
        val adaptive = AdaptiveIconDrawable(ColorDrawable(0xFF03A9F4.toInt()), null)
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(IconShape.SYSTEM, IconShape.SQUIRCLE).forEach { shape ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(letter, tile, adaptive).forEach { d ->
                        Image(IconRenderer.render(d, shape, 144).asImageBitmap(), null, Modifier.size(56.dp))
                    }
                }
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants() = ScreenshotKit.VARIANTS.map { arrayOf<Any>(it) }
    }
}
