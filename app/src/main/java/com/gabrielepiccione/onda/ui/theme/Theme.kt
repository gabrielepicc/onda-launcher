// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.theme

import com.gabrielepiccione.onda.data.HomeDensity
import com.gabrielepiccione.onda.util.ReadabilityVeil
import com.gabrielepiccione.onda.util.LocalOndaHaptics
import com.gabrielepiccione.onda.util.rememberOndaHaptics
import com.gabrielepiccione.onda.ui.components.*
import com.gabrielepiccione.onda.ui.home.*
import com.gabrielepiccione.onda.ui.drawer.*
import com.gabrielepiccione.onda.ui.search.*
import com.gabrielepiccione.onda.ui.settings.*
import com.gabrielepiccione.onda.ui.sheets.*

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import com.gabrielepiccione.onda.data.FontChoice
import com.gabrielepiccione.onda.data.PaletteRoles
import com.gabrielepiccione.onda.data.ThemePalette
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.ThemeMode

/** Colori derivati dallo schema Material, comodi per i testi sopra lo sfondo. */
data class OndaColors(
    val dark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val onWallpaper: Color,
    val onWallpaperMuted: Color,
    val scrim: Color,
    val panel: Color,
    val panelHigh: Color,
    val panelBorder: Color,
)

val LocalOndaColors = staticCompositionLocalOf { colorsFrom(darkColorScheme(), true) }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** Ombra da applicare ai testi sopra lo sfondo (null = nessuna). */
val LocalTextShadow = staticCompositionLocalOf<androidx.compose.ui.graphics.Shadow?> { null }

/** Font importati dall'utente per la lista e per l'orologio (null = carattere del tema). */
val LocalListFont = staticCompositionLocalOf<FontFamily?> { null }
val LocalClockFont = staticCompositionLocalOf<FontFamily?> { null }

/** Font da un file importato; null se il file non esiste o non è leggibile. */
@androidx.compose.runtime.Composable
fun rememberFileFont(path: String): FontFamily? = remember(path) {
    if (path.isBlank()) null
    else runCatching {
        val f = java.io.File(path)
        if (!f.exists()) null else FontFamily(androidx.compose.ui.text.font.Font(f))
    }.getOrNull()
}

/** Aspetto delle righe dei preferiti (Fase 2). */
@androidx.compose.runtime.Immutable
data class ListStyle(
    val align: com.gabrielepiccione.onda.data.HAlign = com.gabrielepiccione.onda.data.HAlign.START,
    val weight: Int = 400,
    val letterSpacingEm: Float = 0f,
)
val LocalListStyle = staticCompositionLocalOf { ListStyle() }

/** Luminosità dello sfondo (0 nero, 1 bianco), null se non si conosce. */
val LocalWallpaperLuminance = staticCompositionLocalOf<Float?> { null }

/** Colore che avrebbe l'accento in automatico (per l'anteprima nelle impostazioni). */
val LocalAutoAccent = staticCompositionLocalOf { Color.Unspecified }

/** Quanto sono fitte le righe dei preferiti in home. */
val LocalHomeDensity = staticCompositionLocalOf { HomeDensity.NORMAL }

/** Stile delle icone corrente (ORIGINAL, DOTS, MATERIAL, OUTLINE, STICKER, WATERCOLOR, MARBLE). */
val LocalIconStyle = staticCompositionLocalOf { "ORIGINAL" }
val LocalNotificationImages = staticCompositionLocalOf { com.gabrielepiccione.onda.data.NotificationImages.THUMBNAIL }

val AccentChoices = listOf(
    0xFF7FE3D1, // acqua
    0xFF8AB4F8, // cielo
    0xFFC3A6FF, // lavanda
    0xFFFFAB91, // corallo
    0xFFFFD27F, // sabbia
    0xFFA5D6A7, // salvia
)

/** Easing "emphasized" di Material 3. */
object Motion {
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> enter(duration: Int = 400): FiniteAnimationSpec<T> = tween(duration, easing = EmphasizedDecelerate)
    fun <T> exit(duration: Int = 200): FiniteAnimationSpec<T> = tween(duration, easing = EmphasizedAccelerate)
    fun <T> bouncy(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.75f, stiffness = 380f)
    /** Entrata della home al ritorno da un'app: scala e trasparenza di partenza, e la molla (~250 ms). */
    const val RETURN_SCALE_FROM = 0.94f
    const val RETURN_ALPHA_FROM = 0.4f
    val offsetEnter: FiniteAnimationSpec<IntOffset> = tween(400, easing = EmphasizedDecelerate)
    val offsetExit: FiniteAnimationSpec<IntOffset> = tween(200, easing = EmphasizedAccelerate)
}

private fun colorsFrom(scheme: ColorScheme, dark: Boolean) = OndaColors(
    dark = dark,
    // L'accento è il secondo colore del tema; i contenitori sono quelli del primario
    accent = scheme.secondary,
    onAccent = scheme.onSecondary,
    accentContainer = scheme.primaryContainer,
    onAccentContainer = scheme.onPrimaryContainer,
    onWallpaper = scheme.onSurface,
    onWallpaperMuted = scheme.onSurfaceVariant,
    scrim = scheme.surface,
    panel = scheme.surfaceContainer,
    panelHigh = scheme.surfaceContainerHigh,
    panelBorder = scheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
fun OndaTheme(
    settings: Settings,
    /** Luminosità dello sfondo (0 nero, 1 bianco); i test la passano per simulare sfondi chiari e scuri. */
    wallpaperLuminance: Float? = rememberWallpaperLuminance(),
    content: @Composable () -> Unit,
) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    // Due colori di partenza: primario e accento (di sistema, se i colori dinamici sono attivi e non c'è una scelta)
    val system = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    // Colori dominanti dello sfondo: sotto Android 12 sono la fonte dei colori dinamici, dopo servono a controllare
    // che quelli di sistema vengano davvero dallo sfondo (alcuni telefoni propongono un colore fisso)
    val wallpaperColors = if (settings.dynamicColor && (system == null || settings.honestWallpaperColors)) rememberWallpaperColors() else emptyList()
    val fromWallpaper = ThemePalette.seedFromWallpaper(wallpaperColors)?.let { vivid(Color(it)).toArgb() }
    val honest = system == null || !settings.honestWallpaperColors || ThemePalette.isHonest(system.primary.toArgb(), wallpaperColors)
    val (primarySeed, accentSeed) = ThemePalette.resolveSeeds(
        staticAccent = settings.accent,
        dynamic = settings.dynamicColor,
        chosenAccent = settings.themeAccent,
        systemPrimary = (if (honest) system?.primary?.toArgb() else null) ?: fromWallpaper,
        wallpaper = wallpaperColors,
    )
    val scheme = remember(primarySeed, accentSeed, dark) { schemeFrom(ThemePalette.roles(primarySeed, accentSeed, dark), dark) }
    // Come sarebbe l'accento automatico: le impostazioni lo mostrano nel suo cerchio anche quando non è scelto
    val autoAccent = remember(primarySeed, wallpaperColors, dark, settings.dynamicColor) {
        val seed = ThemePalette.autoAccent(primarySeed, if (settings.dynamicColor) wallpaperColors else emptyList())
        Color(ThemePalette.roles(primarySeed, seed, dark).accent)
    }
    val family = fontFamilyOf(settings.font)
    val typography = remember(family) { typographyWith(family) }
    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalOndaColors provides colorsFrom(scheme, dark).let { c ->
            if (settings.textColor == 0L) c
            else Color(settings.textColor).let { t -> c.copy(onWallpaper = t, onWallpaperMuted = t.copy(alpha = 0.7f)) }
        },
        // Ombra scelta a mano, oppure accesa da sola quando lo sfondo ha lo stesso tono del testo.
        // Fa da contrasto al testo: scura sotto il testo chiaro, chiara sotto quello scuro.
        LocalTextShadow provides if (settings.textShadow || ReadabilityVeil.needsShadow(wallpaperLuminance, dark)) {
            androidx.compose.ui.graphics.Shadow(
                (if (dark) Color.Black else Color.White).copy(alpha = if (dark) 0.55f else 0.6f),
                androidx.compose.ui.geometry.Offset(0f, 2f),
                8f,
            )
        } else null,
        LocalWallpaperLuminance provides wallpaperLuminance,
        LocalAutoAccent provides autoAccent,
        LocalListFont provides rememberFileFont(settings.customFontList),
        LocalListStyle provides ListStyle(settings.listAlign, settings.listFontWeight, settings.listLetterSpacing),
        LocalClockFont provides rememberFileFont(settings.customFontClock),
        LocalHapticsEnabled provides settings.haptics,
        LocalOndaHaptics provides rememberOndaHaptics(settings.haptics),
        LocalIconStyle provides settings.iconStyle,
        LocalNotificationImages provides settings.notificationImages,
        LocalHomeDensity provides settings.homeDensity,
        LocalOndaTokens provides OndaTokens(),
        LocalDensity provides Density(base.density, (if (settings.devLargeText) LARGE_TEXT_TEST else base.fontScale) * settings.textScale),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Schema dell'interfaccia dai colori del tema (vedi [ThemePalette]): primario, accento e superfici con contrasti forti. */
internal fun schemeFrom(r: PaletteRoles, dark: Boolean): ColorScheme {
    fun c(v: Int) = Color(v)
    return if (dark) {
        darkColorScheme(
            primary = c(r.primary), onPrimary = c(r.onPrimary),
            primaryContainer = c(r.primaryContainer), onPrimaryContainer = c(r.onPrimaryContainer),
            secondary = c(r.accent), onSecondary = c(r.onAccent),
            secondaryContainer = c(r.accentContainer), onSecondaryContainer = c(r.onAccentContainer),
            tertiary = c(r.accent), onTertiary = c(r.onAccent),
            tertiaryContainer = c(r.accentContainer), onTertiaryContainer = c(r.onAccentContainer),
            surface = c(r.surface), background = c(r.surface),
            onSurface = c(r.onSurface), onBackground = c(r.onSurface),
            surfaceContainerLowest = c(r.surface), surfaceContainerLow = c(r.surfaceContainerLow),
            surfaceContainer = c(r.surfaceContainer), surfaceContainerHigh = c(r.surfaceContainerHigh),
            surfaceContainerHighest = c(r.surfaceContainerHighest),
            surfaceVariant = c(r.surfaceContainerHigh), onSurfaceVariant = c(r.onSurfaceVariant),
            outline = c(r.outline), outlineVariant = c(r.outline).copy(alpha = 0.5f),
        )
    } else {
        lightColorScheme(
            primary = c(r.primary), onPrimary = c(r.onPrimary),
            primaryContainer = c(r.primaryContainer), onPrimaryContainer = c(r.onPrimaryContainer),
            secondary = c(r.accent), onSecondary = c(r.onAccent),
            secondaryContainer = c(r.accentContainer), onSecondaryContainer = c(r.onAccentContainer),
            tertiary = c(r.accent), onTertiary = c(r.onAccent),
            tertiaryContainer = c(r.accentContainer), onTertiaryContainer = c(r.onAccentContainer),
            surface = c(r.surface), background = c(r.surface),
            onSurface = c(r.onSurface), onBackground = c(r.onSurface),
            surfaceContainerLowest = c(r.surface), surfaceContainerLow = c(r.surfaceContainerLow),
            surfaceContainer = c(r.surfaceContainer), surfaceContainerHigh = c(r.surfaceContainerHigh),
            surfaceContainerHighest = c(r.surfaceContainerHighest),
            surfaceVariant = c(r.surfaceContainerHigh), onSurfaceVariant = c(r.onSurfaceVariant),
            outline = c(r.outline), outlineVariant = c(r.outline).copy(alpha = 0.5f),
        )
    }
}

/** Colori dominanti dello sfondo (fino a tre, dal più importante; vuoto prima di Android 8.1), aggiornati quando lo sfondo cambia. */
@Composable
fun rememberWallpaperColors(): List<Int> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return emptyList()
    val context = LocalContext.current
    val wm = remember { android.app.WallpaperManager.getInstance(context) }
    fun listOf(c: android.app.WallpaperColors?): List<Int> =
        if (c == null) emptyList() else listOfNotNull(c.primaryColor, c.secondaryColor, c.tertiaryColor).map { it.toArgb() }
    var colors by remember {
        androidx.compose.runtime.mutableStateOf(
            runCatching { listOf(wm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)) }.getOrDefault(emptyList())
        )
    }
    androidx.compose.runtime.DisposableEffect(wm) {
        val listener = android.app.WallpaperManager.OnColorsChangedListener { c, which ->
            if (which and android.app.WallpaperManager.FLAG_SYSTEM != 0) colors = listOf(c)
        }
        runCatching { wm.addOnColorsChangedListener(listener, android.os.Handler(android.os.Looper.getMainLooper())) }
        onDispose { runCatching { wm.removeOnColorsChangedListener(listener) } }
    }
    return colors
}

/**
 * Luminosità (0 nero, 1 bianco) del colore principale dello sfondo, aggiornata quando lo sfondo cambia;
 * null prima di Android 8.1 o se Android non ne conosce i colori.
 */
@Composable
fun rememberWallpaperLuminance(): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    val context = LocalContext.current
    val wm = remember { android.app.WallpaperManager.getInstance(context) }
    var luminance by remember {
        androidx.compose.runtime.mutableStateOf(
            runCatching { wm.getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)?.primaryColor?.luminance() }.getOrNull()
        )
    }
    androidx.compose.runtime.DisposableEffect(wm) {
        val listener = android.app.WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and android.app.WallpaperManager.FLAG_SYSTEM != 0) luminance = colors?.primaryColor?.luminance()
        }
        runCatching { wm.addOnColorsChangedListener(listener, android.os.Handler(android.os.Looper.getMainLooper())) }
        onDispose { runCatching { wm.removeOnColorsChangedListener(listener) } }
    }
    return luminance
}

/** Rende l'accento abbastanza saturo e luminoso da essere usabile su sfondo scuro o chiaro. */
private fun vivid(c: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    hsv[1] = hsv[1].coerceIn(0.35f, 0.75f)
    hsv[2] = hsv[2].coerceIn(0.7f, 0.95f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun fontFamilyOf(font: FontChoice): FontFamily = when (font) {
    FontChoice.SYSTEM -> FontFamily.Default
    FontChoice.SANS -> FontFamily.SansSerif
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.ROUNDED -> FontFamily.Cursive
}

fun typographyWith(family: FontFamily): Typography {
    val t = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = t.displayLarge.f(), displayMedium = t.displayMedium.f(), displaySmall = t.displaySmall.f(),
        headlineLarge = t.headlineLarge.f(), headlineMedium = t.headlineMedium.f(), headlineSmall = t.headlineSmall.f(),
        titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), titleSmall = t.titleSmall.f(),
        bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
        labelLarge = t.labelLarge.f(), labelMedium = t.labelMedium.f(), labelSmall = t.labelSmall.f(),
    )
}

/** Impedisce che i tocchi su un pannello sovrapposto arrivino alla home sottostante. */
fun Modifier.blockTouches(): Modifier = this.then(Modifier.pointerInput(Unit) { detectTapGestures() })

/** Scala del carattere usata dalla prova "testo grande" delle misure di sviluppo. */
private const val LARGE_TEXT_TEST = 1.3f
