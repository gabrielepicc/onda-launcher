// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import android.app.PendingIntent
import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.gabrielepiccione.onda.R
import kotlinx.serialization.Serializable
import java.text.Normalizer

/** App installata così come la restituisce LauncherApps, prima delle personalizzazioni. */
data class RawApp(
    val key: String,
    val component: ComponentName,
    val user: UserHandle,
    val label: String,
    val icon: ImageBitmap,
    /** Maschera monocromatica per le icone a tema (Android 13+), se l'app la fornisce. */
    val mono: ImageBitmap?,
    val isWorkProfile: Boolean,
    val category: AppCategory = AppCategory.OTHER,
    /** Colore dominante dell'icona originale (ARGB), per gli stili generati. */
    val color: Int = 0xFF808080.toInt(),
    /** App dello Spazio privato (Android 15+): non è un'app del profilo di lavoro. */
    val isPrivate: Boolean = false,
    /** Momento della prima installazione (ms), per "Installate di recente". */
    val installedAt: Long = 0L,
    /** Profilo di lavoro in pausa: l'app si mostra in grigio e il tocco chiede di riattivare il profilo. */
    val isPaused: Boolean = false,
)

/** App pronta per la UI, con nome personalizzato applicato. */
data class AppInfo(
    val key: String,
    val component: ComponentName,
    val user: UserHandle,
    val label: String,
    val originalLabel: String,
    val icon: ImageBitmap,
    val mono: ImageBitmap?,
    val isWorkProfile: Boolean,
    val category: AppCategory = AppCategory.OTHER,
    val color: Int = 0xFF808080.toInt(),
    val isFavorite: Boolean,
    val isHidden: Boolean,
    /** Chiave dell'app aperta scorrendo la riga verso destra, se impostata. */
    val swipeTarget: String?,
    /** Icona scelta a mano: ha la precedenza sugli stili generati. */
    val hasCustomIcon: Boolean = false,
    val isPrivate: Boolean = false,
    val installedAt: Long = 0L,
    /** Profilo di lavoro in pausa (vedi [RawApp.isPaused]). */
    val isPaused: Boolean = false,
) {
    val packageName: String get() = component.packageName
}

/** Riga di una conversazione (WhatsApp, Telegram, SMS…). */
data class MessageLine(val sender: String, val text: String)

data class NotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean,
    val clearable: Boolean,
    /** Ultimi messaggi se la notifica è una conversazione (MessagingStyle). */
    val messages: List<MessageLine> = emptyList(),
    /** Azione con campo di testo libero: risposta diretta dalla home. */
    val replyAction: android.app.Notification.Action? = null,
    /** Altre azioni senza input (es. "Segna come letto"), al massimo tre. */
    val actions: List<android.app.Notification.Action> = emptyList(),
    /** Foto del contatto o icona grande della notifica. */
    val largeIcon: ImageBitmap? = null,
    /** Immagine, GIF o sticker allegati, se l'app li rende disponibili (GIF: primo fotogramma). */
    val image: ImageBitmap? = null,
    /** Messaggi della conversazione (tutti, non solo gli ultimi mostrati); 1 se non è una chat. */
    val messageCount: Int = 1,
    /** Nome della conversazione (gruppi) se diverso dal titolo. */
    val conversationTitle: String? = null,
) {
    /** A chi si risponde: titolo della conversazione o mittente. */
    val replyTo: String get() = conversationTitle ?: title
    val canReply: Boolean get() = replyAction != null
}

data class ContactHit(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val photoUri: String?,
)

data class CalendarEvent(
    val title: String,
    val begin: Long,
    val allDay: Boolean,
    val eventId: Long,
    val end: Long = begin,
    /** Colore del calendario di provenienza (ARGB), 0 se sconosciuto. */
    val color: Int = 0,
    /** Calendario di provenienza (0 = sconosciuto), per il filtro «Calendari da mostrare». */
    val calendarId: Long = 0L,
)

/** Come mostrare gli eventi di tutto il giorno (compleanni, festività, ferie). */
@Serializable
enum class AllDayMode { ALWAYS, ONLY_IF_NONE, HIDE }

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Azione associata a uno swipe verticale in home. */
@Serializable
enum class GestureAction(@StringRes val labelRes: Int) {
    SEARCH(R.string.gesture_search),
    NOTIFICATIONS(R.string.gesture_notifications),
    ALL_APPS(R.string.gesture_all_apps),
    LOCK_SCREEN(R.string.gesture_lock),
    SETTINGS(R.string.settings),
    OPEN_APP(R.string.gesture_open_app),
    NONE(R.string.gesture_none),
    // Aggiunte dal catalogo unico delle azioni (vedi [Actions]): in coda, per non cambiare i valori già salvati
    QUICK_SETTINGS(R.string.gesture_quick_settings),
    FLASHLIGHT(R.string.gesture_flashlight),
    SILENT(R.string.gesture_silent),
    SCREENSHOT(R.string.gesture_screenshot),
    RECENTS(R.string.gesture_recents),
    OPEN_SHORTCUT(R.string.gesture_open_shortcut),
    SILENT_ON(R.string.gesture_silent_on),
    SOUND_ON(R.string.gesture_sound_on),
    BLOCK_APP(R.string.gesture_block_app),
    UNBLOCK_APP(R.string.gesture_unblock_app),
    LAUNCHER_SET(R.string.gesture_launcher_set),
    WIDGET_SHOW(R.string.gesture_widget_show),
    WIDGET_HIDE(R.string.gesture_widget_hide),
    /** Toglie subito le notifiche di un'app finché vale la condizione (es. videocamere a casa). */
    HIDE_APP_NOTIFICATIONS(R.string.gesture_hide_app_notifications),
    /** Apre una cartella come popup sopra la home (argomento: id della cartella). */
    OPEN_FOLDER(R.string.gesture_open_folder),
}

/** Animazione con cui si aprono le app dal launcher. */
@Serializable
enum class OpenAnimation(@StringRes val labelRes: Int) {
    SYSTEM(R.string.anim_system),
    FADE(R.string.anim_fade),
    SCALE(R.string.anim_scale),
    SLIDE(R.string.anim_slide),
}

/** Dove si vedono le immagini, le GIF e gli sticker allegati alle notifiche. */
@Serializable
enum class NotificationImages(@StringRes val labelRes: Int) {
    THUMBNAIL(R.string.notif_images_thumbnail),
    POPUP_ONLY(R.string.notif_images_popup),
    OFF(R.string.notif_images_off),
}

/** Cartella in home: contiene app (per chiave) e widget (per id). */
@Immutable
@Serializable
data class Folder(
    val id: String,
    val name: String,
    val apps: List<String> = emptyList(),
    val widgets: List<Int> = emptyList(),
    /** Icona della cartella: "" = anteprima delle app, poi "app:<chiave>", "sym:<nome>" o "file:<percorso>" (vedi [FolderIcons]). */
    val icon: String = "",
    /** Altezza dei widget nella cartella (dp); null = la maggiore tra le altezze predefinite. */
    val widgetHeightDp: Int? = null,
    /** Con più widget: carosello (come prima) o righe una sotto l'altra. */
    val widgetLayout: StackLayout = StackLayout.CAROUSEL,
    /** Azione dello swipe a destra sulla riga, nel formato di [Actions.encode]; "" = apre/chiude la cartella. */
    val swipe: String = "",
)

/** Prefisso delle icone da immagine in [Settings.iconOverrides]; segue il percorso del file. */
const val ICON_FILE_PREFIX = "file:"

/** Prefisso delle voci "cartella" nell'elenco dei preferiti. */
const val FOLDER_PREFIX = "folder:"

/** Stili dell'orologio in home (disegnati da Onda). */
@Serializable
enum class ClockStyle(@StringRes val labelRes: Int, val group: ClockGroup = ClockGroup.CLASSIC) {
    LARGE_THIN(R.string.clock_large_thin),
    STACKED(R.string.clock_stacked),
    BOLD(R.string.clock_bold),
    MONO(R.string.clock_mono),
    OUTLINE(R.string.clock_outline),
    GRADIENT(R.string.clock_gradient),
    WORDS(R.string.clock_words),
    ANALOG(R.string.clock_analog),

    // Material You
    PILL(R.string.clock_pill, ClockGroup.MATERIAL_YOU),
    BLOCKS(R.string.clock_blocks, ClockGroup.MATERIAL_YOU),
    COOKIE(R.string.clock_cookie, ClockGroup.MATERIAL_YOU),
    DUAL(R.string.clock_dual, ClockGroup.MATERIAL_YOU),
    ANALOG_M3(R.string.clock_analog_m3, ClockGroup.MATERIAL_YOU),
    BIG_DATE(R.string.clock_big_date, ClockGroup.MATERIAL_YOU),
    VERTICAL(R.string.clock_vertical, ClockGroup.MATERIAL_YOU),

    // Classici e creativi
    SEGMENTS(R.string.clock_segments),
    DOTS(R.string.clock_dots),
    SERIF(R.string.clock_serif),
    NEON(R.string.clock_neon),
    ROMAN(R.string.clock_roman),
    FLIP(R.string.clock_flip),
    TICKS(R.string.clock_ticks),
}

/** Gruppi del selettore degli stili dell'orologio. */
enum class ClockGroup { MATERIAL_YOU, CLASSIC }

@Serializable
enum class HAlign(@StringRes val labelRes: Int) { START(R.string.align_start), CENTER(R.string.align_center), END(R.string.align_end) }

/** Pila di widget: occupa un solo blocco della home e si sfoglia in orizzontale. */
@Immutable
@Serializable
data class WidgetStack(
    val id: String,
    val widgets: List<Int> = emptyList(),
    /** Altezza scelta in dp; null = la maggiore tra le altezze predefinite dei widget. */
    val heightDp: Int? = null,
    /** Carosello orizzontale (come le vecchie pile) o righe una sotto l'altra. */
    val layout: StackLayout = StackLayout.CAROUSEL,
)

/** Come si dispone un gruppo di widget. */
@Serializable
enum class StackLayout { CAROUSEL, ROWS }

/** Operazioni sulle pile di widget, senza dipendenze Android (testabili su JVM). */
object WidgetStacks {

    /** Aggiunge un widget alla pila [block], oppure crea una pila se [block] è un widget singolo. */
    fun add(s: Settings, block: String, newId: Int, newStackId: String): Settings {
        val existing = HomeBlocks.stackId(block)
        if (existing != null) {
            return s.copy(widgetStacks = s.widgetStacks.map { if (it.id == existing) it.copy(widgets = it.widgets + newId) else it })
        }
        val first = HomeBlocks.widgetId(block) ?: return s
        return s.copy(
            widgetIds = s.widgetIds - first,
            widgetStacks = s.widgetStacks + WidgetStack(newStackId, listOf(first, newId), s.widgetHeights[first]),
            widgetHeights = s.widgetHeights - first,
            homeLayout = HomeBlocks.resolve(s).map { if (it == block) HomeBlocks.stack(newStackId) else it },
        )
    }

    /** Toglie un widget dalla sua pila: con un solo widget rimasto, la pila torna un widget singolo. */
    fun remove(s: Settings, widgetId: Int): Settings {
        val stack = s.widgetStacks.firstOrNull { widgetId in it.widgets } ?: return s
        val left = stack.widgets - widgetId
        val block = HomeBlocks.stack(stack.id)
        if (left.size >= 2) {
            return s.copy(widgetStacks = s.widgetStacks.map { if (it.id == stack.id) it.copy(widgets = left) else it })
        }
        val others = s.widgetStacks.filterNot { it.id == stack.id }
        val last = left.singleOrNull() ?: return s.copy(widgetStacks = others, homeLayout = s.homeLayout - block)
        return s.copy(
            widgetStacks = others,
            widgetIds = s.widgetIds + last,
            widgetHeights = stack.heightDp?.let { s.widgetHeights + (last to it) } ?: s.widgetHeights,
            homeLayout = s.homeLayout.map { if (it == block) HomeBlocks.widget(last) else it },
        )
    }

    /** Sostituisce un widget nella stessa posizione della sua pila. */
    fun replace(s: Settings, oldId: Int, newId: Int): Settings = s.copy(
        widgetStacks = s.widgetStacks.map { st -> st.copy(widgets = st.widgets.map { if (it == oldId) newId else it }) },
    )

    fun setHeight(s: Settings, stackId: String, dp: Int): Settings = s.copy(
        widgetStacks = s.widgetStacks.map { if (it.id == stackId) it.copy(heightDp = dp) else it },
    )
}

/** Blocchi della home, nell'ordine scelto. */
object HomeBlocks {
    const val CLOCK = "clock"
    const val MEDIA = "media"
    const val APPS = "apps"
    const val AGENDA = "agenda"
    const val NOTIFICATIONS = "notifications"
    const val WIDGET_PREFIX = "w:"
    fun widget(id: Int) = WIDGET_PREFIX + id
    fun widgetId(block: String): Int? = block.removePrefix(WIDGET_PREFIX).toIntOrNull()?.takeIf { block.startsWith(WIDGET_PREFIX) }
    const val STACK_PREFIX = "s:"
    fun stack(id: String) = STACK_PREFIX + id
    fun stackId(block: String): String? = block.takeIf { it.startsWith(STACK_PREFIX) }?.removePrefix(STACK_PREFIX)

    /** Ordine effettivo: quello salvato, ripulito, più gli elementi mancanti in coda (prima delle app). */
    fun resolve(settings: Settings): List<String> {
        val widgets = settings.widgetIds.map(::widget) + settings.widgetStacks.map { stack(it.id) }
        val optional = listOfNotNull(
            AGENDA.takeIf { settings.showAgenda },
            NOTIFICATIONS.takeIf { settings.showNotificationSummary },
        )
        val valid = setOf(CLOCK, MEDIA, APPS) + optional + widgets
        val saved = settings.homeLayout.filter { it in valid }.distinct()
        val missing = (listOf(CLOCK, MEDIA) + optional + widgets + APPS).filter { it !in saved }
        if (saved.isEmpty()) return listOf(CLOCK, MEDIA) + optional + widgets + APPS
        val out = saved.toMutableList()
        missing.forEach { m ->
            val appsAt = out.indexOf(APPS)
            if (m == APPS || appsAt < 0) out.add(m) else out.add(appsAt, m)
        }
        return out
    }
}

@Serializable
enum class FontChoice(@StringRes val labelRes: Int) {
    SYSTEM(R.string.font_system),
    SANS(R.string.font_sans),
    SERIF(R.string.font_serif),
    MONO(R.string.font_mono),
    ROUNDED(R.string.font_cursive),
}

/**
 * Tutte le preferenze dell'utente. Ogni campo ha un default, così i file salvati con versioni
 * precedenti restano leggibili. Se un campo cambia significato, incrementare [CURRENT_SCHEMA]
 * e aggiungere il passo in [SettingsCodec.migrate].
 */
@Immutable
@Serializable
data class Settings(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val renames: Map<String, String> = emptyMap(),
    val swipeActions: Map<String, String> = emptyMap(),
    val folders: Map<String, Folder> = emptyMap(),
    /** Widget mostrato nel pannello dell'app (swipe sulla riga): chiave app -> id widget. */
    val appWidgets: Map<String, Int> = emptyMap(),
    /** Personalizzazione dei popup: chiave app -> app correlate, widget, scorciatoie nascoste. */
    val appPopups: Map<String, AppPopup> = emptyMap(),
    val launchCounts: Map<String, Int> = emptyMap(),
    /** Mostra sotto i preferiti le app usate spesso (vedi [HomeSuggestions]). */
    val suggestInHome: Boolean = false,
    /** App per cui si è scelto "Smetti di suggerire". */
    val suggestionsDismissed: Set<String> = emptySet(),
    val swipeDown: GestureAction = GestureAction.SEARCH,
    val swipeUp: GestureAction = GestureAction.SEARCH,
    /** Tasto Home con la home già in cima e nulla di aperto: apre la ricerca. */
    val homeButtonSearch: Boolean = true,
    val hideStatusBar: Boolean = false,
    /** Sui telefoni la home ruota con lo schermo (di solito resta verticale; su tablet ruota sempre). */
    val allowHomeRotation: Boolean = false,
    val hideAlphabet: Boolean = false,
    /** Dimensione delle lettere dell'alfabeto rispetto a quella normale. */
    val alphabetScale: Float = 1f,
    /** Distanza massima tra le lettere dell'alfabeto, in dp. */
    val alphabetStepDp: Int = 19,
    /** Dove riposa la colonna dell'alfabeto: 1 = in basso, 0 = in cima. */
    val alphabetRest: Float = 1f,
    /** Larghezza della zona di tocco dell'alfabeto, in dp (le lettere restano sul bordo). */
    val alphabetHotAreaDp: Int = 48,
    /** Mostra i contatti nell'elenco alfabetico, insieme alle app. */
    val contactsInAlphabet: Boolean = false,
    /** Compleanni dei contatti tra gli eventi di tutto il giorno (sotto l'orologio e nell'agenda). */
    val contactBirthdays: Boolean = false,
    val hideFavoriteNames: Boolean = false,
    /** Immagini nelle notifiche: miniatura accanto al testo, solo nel popup o mai. */
    val notificationImages: NotificationImages = NotificationImages.THUMBNAIL,
    /** Quanto sono fitte le righe dei preferiti in home. */
    val homeDensity: HomeDensity = HomeDensity.NORMAL,
    /** Misure di sviluppo: forza il testo a 1,3× per controllare le schermate con il carattere grande. */
    val devLargeText: Boolean = false,
    val iconSize: Float = 1f,
    /** Ordine dei blocchi della home (vedi [HomeBlocks]). */
    val homeLayout: List<String> = emptyList(),
    /**
     * Punto dello schermo in cui inizia il primo blocco della home, come frazione dell'altezza
     * (0 = in alto). Negativo = automatico: i blocchi restano ancorati in basso.
     */
    val homeTopFraction: Float = -1f,
    /** Altezza personalizzata dei widget in dp: id widget -> dp. */
    val widgetHeights: Map<Int, Int> = emptyMap(),
    val clockStyle: ClockStyle = ClockStyle.LARGE_THIN,
    /** Secondi nell'orologio: cifre con i secondi e lancetta dei secondi. */
    val clockSeconds: Boolean = false,
    val clockScale: Float = 1f,
    val clockAlign: HAlign = HAlign.START,
    /** Player: compatto su una riga (true) o esteso con barra di avanzamento. */
    val mediaCompact: Boolean = true,
    val mediaScale: Float = 1f,
    /** Colore del testo sopra lo sfondo (ARGB); 0 = automatico dal tema. */
    val textColor: Long = 0,
    /** Allineamento delle righe dei preferiti. */
    val listAlign: HAlign = HAlign.START,
    /** Peso del carattere dei nomi delle app (100–900). */
    val listFontWeight: Int = 400,
    /** Spaziatura tra le lettere dei nomi delle app, in em. */
    val listLetterSpacing: Float = 0f,
    /** Ombra sotto i testi, utile con sfondi chiari o molto dettagliati. */
    val textShadow: Boolean = false,
    /** Mostra la percentuale di batteria accanto alla data. */
    val showBattery: Boolean = true,
    /** Font importati (percorso nella memoria privata dell'app), per lista e orologio; vuoto = carattere scelto. */
    val customFontList: String = "",
    val customFontClock: String = "",
    /** Agenda del calendario in home (blocco) e numero di giorni mostrati. */
    val showAgenda: Boolean = false,
    val agendaDays: Int = 3,
    /** Quanto avanti cerca l'evento sotto l'orologio: 1 (24 ore), 3 o 7 giorni. */
    val nextEventDays: Int = 1,
    /** Calendari che l'utente ha spento in «Calendari da mostrare»; vuoto = tutti quelli disponibili. */
    val calendarsExcluded: Set<Long> = emptySet(),
    /**
     * Pacchetti le cui notifiche Onda toglie appena arrivano. Lo riempie solo lo strato delle sostituzioni delle
     * automazioni («Nascondi le notifiche di un'app»): resta vuoto nelle impostazioni salvate.
     */
    val hiddenNotificationApps: Set<String> = emptySet(),
    /** Eventi di tutto il giorno: sempre, solo se non ci sono altri eventi, o mai. */
    val allDayMode: AllDayMode = AllDayMode.ALWAYS,
    /** Riepilogo delle notifiche come blocco della home. */
    val showNotificationSummary: Boolean = false,
    /** Riepilogo programmato: app le cui notifiche si trattengono e arrivano tutte insieme (vedi [ScheduledDigest]). */
    val digestApps: Set<String> = emptySet(),
    /** Consegne al giorno del riepilogo programmato (2 o 3). */
    val digestTimesPerDay: Int = 3,
    /** Trattiene anche le notifiche silenziose delle app scelte (serve se si rendono silenziose le app in Android, vedi le impostazioni). */
    val digestIncludeSilent: Boolean = true,
    /** I messaggi delle conversazioni (chat) arrivano subito anche dalle app del riepilogo. */
    val digestExcludeConversations: Boolean = true,
    /** Blocca il layout: niente modifiche con la pressione lunga in home. */
    val lockLayout: Boolean = false,
    /** Motore per la ricerca web: SYSTEM, DUCKDUCKGO, STARTPAGE, GOOGLE, ECOSIA, BRAVE. */
    val searchEngine: String = "SYSTEM",
    /** Al ritorno da un'app la home entra con un leggero ingrandimento e dissolvenza. */
    val returnAnimation: Boolean = true,
    /** Per sviluppatori (si sblocca dalla versione, nelle impostazioni): etichetta con i tempi di ritorno. */
    val showReturnTimes: Boolean = false,
    /** Sviluppo: ritardo (ms) tra il ritorno e l'avvio della molla dell'entrata. */
    val entryDelayMs: Int = EntryTiming.DELAY_DEFAULT,
    /** Sviluppo: durata (ms) dell'entrata. */
    val entryDurationMs: Int = EntryTiming.DURATION_DEFAULT,
    /** Quante app mostrare in «Cercate spesso» a ricerca vuota (0 = nessun elenco). */
    val searchSuggestions: Int = SearchRanking.DEFAULT_SHOWN,
    /** Pulsante di ricerca nell'angolo in basso, dal lato dell'alfabeto. */
    val showSearchButton: Boolean = true,
    /** Colore del pulsante (ARGB); 0 = quello del tema. */
    val searchButtonColor: Long = 0,
    /** Icona del pulsante (vedi [SearchButton.ICONS]). */
    val searchButtonIcon: String = SearchButton.DEFAULT_ICON,
    /** Quanto il pulsante sta più in alto della posizione di base (dp), per il pollice. */
    val searchButtonLiftDp: Int = 0,
    /** Azioni del pulsante: tocco, pressione lunga e scorrimento verso l'alto; con "Apri un'app" l'app sta nel campo accanto. */
    val searchButtonTap: GestureAction = GestureAction.SEARCH,
    val searchButtonTapApp: String = "",
    val searchButtonLong: GestureAction = GestureAction.NONE,
    val searchButtonLongApp: String = "",
    val searchButtonSwipe: GestureAction = GestureAction.NONE,
    val searchButtonSwipeApp: String = "",
    /** Plug & Play: app mostrata in cima quando si collegano cuffie o casse (chiave app, vuoto = off). */
    val plugPlayApp: String = "",
    /** App che richiedono lo sblocco (impronta, volto o PIN) prima di aprirsi. */
    val protectedApps: Set<String> = emptySet(),
    /** Richiede lo sblocco anche per vedere l'elenco delle app nascoste. */
    val protectHidden: Boolean = false,
    /** Le app nascoste si trovano cercandole per nome (mai se sono protette dallo sblocco). */
    val hiddenInSearch: Boolean = true,
    /** Usage Breaker: app che mostrano una pausa prima di aprirsi. */
    val breakerApps: Set<String> = emptySet(),
    /** Usage Breaker a promemoria: app per cui avvisare durante l'uso (vedi [UsageReminders]). */
    val reminderApps: Set<String> = emptySet(),
    /** Minuti di uso continuo a cui arriva il primo promemoria. */
    val reminderStartMinutes: Int = 20,
    /** Durata della pausa in secondi. */
    val breakerSeconds: Int = 10,
    /** Limite giornaliero in minuti per pacchetto: superato, l'app passa dalla pausa e arriva un avviso. */
    val appLimits: Map<String, Int> = emptyMap(),
    /** Luci di casa: widget di Google Home accanto all'orologio quando si è sul Wi-Fi di casa e fa buio. */
    val homeLights: Boolean = false,
    /** Nome del Wi-Fi di casa. */
    val homeWifi: String = "",
    /** Posizione approssimativa di casa, salvata una volta per alba e tramonto (0,0 = non ancora). */
    val homeLatitude: Double = 0.0,
    val homeLongitude: Double = 0.0,
    /** Widget delle luci (di solito "Preferiti" di Google Home); 0 = non scelto. */
    val homeLightsWidget: Int = 0,
    /** Collocazione e regole di visibilità dei widget della home, per id (vedi [WidgetVisibility]). */
    val widgetRules: Map<Int, WidgetRule> = emptyMap(),
    /** Preferiti contestuali: profili con le loro regole, in ordine (a parità di priorità vince il primo). */
    val contextProfiles: List<ContextProfile> = emptyList(),
    /** Automazioni «se… allora» (vedi [Automations]). */
    val automations: List<Automation> = emptyList(),
    /** Blocchi delle app a fasce orarie (vedi [AppBlocks]). */
    val appBlocks: List<AppBlock> = emptyList(),
    /** App bloccate a mano o da un'automazione, finché non si sbloccano (chiavi). */
    val manualBlocks: Set<String> = emptySet(),
    /** Sostituzioni attive delle automazioni (vedi [AutomationOverrides]): le impostazioni salvate restano intatte. */
    val automationOverrides: List<ActiveOverride> = emptyList(),
    /** Quanti dei primi preferiti non cambiano mai con i profili (memoria muscolare). */
    val fixedFavoriteSlots: Int = 2,
    /** Profilo scelto a mano dall'orologio, valido per un'ora. */
    val profileOverride: ProfileOverride = ProfileOverride(),
    /** Regole proposte che l'utente ha scartato. */
    val dismissedSuggestions: Set<String> = emptySet(),
    /** Nel popup di un'app con notifiche, scorciatoie e widget restano piegati in fondo. */
    val hideShortcutsWithNotifications: Boolean = true,
    /** Larghezza e "Automatica" dei widget (home, luci, pile, cartelle); vedi [WidgetSizing]. */
    val widgetSizes: Map<String, WidgetSize> = emptyMap(),
    /** Onda in bianco e nero: spenta, a orario o finché è attivo un profilo dei preferiti. */
    val grayscaleMode: GrayscaleMode = GrayscaleMode.OFF,
    /** Inizio e fine, in minuti dalla mezzanotte (anche a cavallo della mezzanotte). */
    val grayscaleStart: Int = GrayscaleSchedule.DEFAULT_START,
    val grayscaleEnd: Int = GrayscaleSchedule.DEFAULT_END,
    /** Profilo che accende il bianco e nero con la modalità "profilo". */
    val grayscaleProfile: String = "",
    /** Suggerimenti "Lo sapevi?": cosa è stato mostrato, scartato e già usato. */
    val tips: TipState = TipState(),
    /** "Suggerisci profili": spento di default; rifiuti e ultimo suggerimento (vedi [UsageProfiles]). */
    val profileSuggest: ProfileSuggestState = ProfileSuggestState(),
    /** Spazio tra i blocchi della home, in dp (griglia da 4: compatto 0 … ampio 32). */
    val homeBlockSpacing: Int = 8,
    /** Player, agenda e riepilogo delle notifiche in un solo carosello di schede (spento = tre righe). */
    val cardsCarousel: Boolean = true,
    /** Spazio dentro il blocco Orologio, tra ora, data ed evento (dp, passo 4, 0..32). */
    val clockInnerSpacing: Int = 8,
    /** Sfondo che si muove con la musica: modalità, intensità e dove mostrarlo. */
    val musicBackdrop: MusicBackdropMode = MusicBackdropMode.MOTION,
    val musicBackdropIntensity: Float = 0.7f,
    /** Immagine di base dello sfondo musicale di sistema (percorso nello spazio privato); "" = non scelta. */
    val musicWallpaperBase: String = "",
    val musicBackdropHome: Boolean = true,
    val musicBackdropList: Boolean = false,
    val musicBackdropSearch: Boolean = false,
    /** Prefissi della ricerca, personalizzabili. */
    val searchPrefixes: SearchPrefixSet = SearchPrefixSet(),
    /** App musicale per "riproduci da ricerca"; vuoto = l'ultima che ha suonato ([lastMusicApp]). */
    val musicApp: String = "",
    val lastMusicApp: String = "",
    /** Playlist, album, artisti e brani messi tra i preferiti come voci del launcher. */
    val mediaShortcuts: List<MediaShortcut> = emptyList(),
    /** Plug & Play: riprendi la musica collegando le cuffie (spento di default) e dispositivo preciso (vuoto = qualsiasi). */
    val plugPlayResume: Boolean = false,
    val plugPlayDevice: String = "",
    /** Giorno (AAAA-MM-GG) a cui si riferisce [breakerOpens]. */
    val breakerDay: String = "",
    /** Aperture di oggi delle app con Usage Breaker: chiave app -> numero. */
    val breakerOpens: Map<String, Int> = emptyMap(),
    /** Temi salvati dall'utente nel Theme Studio. */
    val savedThemes: List<LookTheme> = emptyList(),
    /** Ultimo preset di stile applicato (solo informativo). */
    val stylePreset: String = "",
    val mutedNotifications: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Con i colori dinamici: usa quelli di sistema solo se vengono dallo sfondo, altrimenti li ricava dallo sfondo. */
    val honestWallpaperColors: Boolean = true,
    val accent: Long = 0xFF7FE3D1,
    /** Secondo colore del tema (accento); 0 = quello dei colori dinamici di sistema, o ricavato dal primo. */
    val themeAccent: Long = 0,
    val font: FontChoice = FontChoice.SYSTEM,
    val iconPack: String = "",
    /** Forma delle icone adattive (nome di [com.gabrielepiccione.onda.core.icons.IconShape]). */
    val iconShape: String = "SYSTEM",
    /** Stile delle icone (nome di [com.gabrielepiccione.onda.core.icons.IconStyle]). */
    val iconStyle: String = "ORIGINAL",
    /** Icona scelta a mano per singola app: chiave app -> "pacchetto_pack|nome_drawable". */
    val iconOverrides: Map<String, String> = emptyMap(),
    /** Scelte a mano degli altri icon pack (pack → come [iconOverrides]), riprese tornando a quel pack (vedi [IconPackMemory]). */
    val iconOverridesByPack: Map<String, Map<String, String>> = emptyMap(),
    /** Forma scelta per singola app: chiave app -> nome di [com.gabrielepiccione.onda.core.icons.IconShape]. */
    val iconShapeOverrides: Map<String, String> = emptyMap(),
    val themedIcons: Boolean = false,
    val showIcons: Boolean = true,
    val textScale: Float = 1f,
    val showClock: Boolean = true,
    val showCalendar: Boolean = true,
    /** Temperatura nell'orologio e previsioni nel foglio agenda, lette da Breezy Weather. */
    val showWeather: Boolean = false,
    val showMedia: Boolean = true,
    val wallpaperDim: Float = 0.2f,
    val leftHanded: Boolean = false,
    /** Doppio tocco su uno spazio vuoto della home o sull'alfabeto. */
    val doubleTapAction: GestureAction = GestureAction.NONE,
    /** App aperte dai gesti con azione [GestureAction.OPEN_APP] (chiave app). */
    val swipeUpApp: String = "",
    val doubleTapApp: String = "",
    val openAnimation: OpenAnimation = OpenAnimation.SYSTEM,
    val haptics: Boolean = true,
    val widgetIds: List<Int> = emptyList(),
    /** Widget scelti di recente nel selettore (chiavi del provider), per «Usati di recente». */
    val recentWidgets: List<String> = emptyList(),
    /** Scorciatoie aggiunte alla home dalle altre app; il loro posto è in [favorites]. */
    val pinnedShortcuts: List<PinnedShortcut> = emptyList(),
    /** Pile di widget in home; i loro widget non compaiono in [widgetIds]. */
    val widgetStacks: List<WidgetStack> = emptyList(),
    /** Solo nei backup: per ogni id di widget, il widget che era (vedi [WidgetRestore.providerKey]). */
    val widgetProviders: Map<Int, String> = emptyMap(),
    /** Dopo un ripristino: segnaposto dei widget ancora da ricollegare -> widget da creare. */
    val pendingWidgets: Map<Int, String> = emptyMap(),
    /** Nasconde il contenitore dello Spazio privato dall'elenco delle app. */
    val hidePrivateSpace: Boolean = false,
    /** Cartella scelta per il backup automatico (URI di documento); vuoto = disattivato. */
    val autoBackupUri: String = "",
    /** Giorno (AAAA-MM-GG) dell'ultimo backup automatico riuscito. */
    val autoBackupLastDay: String = "",
    val onboardingDone: Boolean = false,
    /** Benvenuto già visto; chi aggiorna da una versione precedente non lo rivede. */
    val welcomeDone: Boolean = false,
) {
    companion object {
        /**
         * 1 = formato JSON "libero" delle versioni 0.2/0.3; 2 = formato kotlinx.serialization (0.4+);
         * 3 = swipe giù sempre sulla tendina: lo swipe su, se era "notifiche", diventa "ricerca";
         * 4 = "doubleTapLock" sostituito da "doubleTapAction"; il benvenuto è già visto per chi aggiorna.
         */
        const val CURRENT_SCHEMA = 4
    }
}

/** Riepilogo delle notifiche attive: quante sono e di quali app, dalla più recente. */
data class NotificationDigest(val total: Int, val packages: List<String>) {
    companion object {
        fun of(byPackage: Map<String, List<NotificationItem>>): NotificationDigest {
            val active = byPackage.filterValues { it.isNotEmpty() }
            return NotificationDigest(
                total = active.values.sumOf { it.size },
                packages = active.entries.sortedByDescending { (_, list) -> list.maxOf { it.postTime } }.map { it.key },
            )
        }
    }
}

/** Contatore giornaliero di Usage Breaker: i conteggi ripartono da zero ogni giorno. */
object UsageBreaker {
    fun opensToday(s: Settings, key: String, today: String): Int =
        if (s.breakerDay == today) s.breakerOpens[key] ?: 0 else 0

    fun recordOpen(s: Settings, key: String, today: String): Settings {
        val opens = if (s.breakerDay == today) s.breakerOpens else emptyMap()
        return s.copy(breakerDay = today, breakerOpens = opens + (key to (opens[key] ?: 0) + 1))
    }

    fun toggle(s: Settings, key: String): Settings =
        s.copy(breakerApps = if (key in s.breakerApps) s.breakerApps - key else s.breakerApps + key)
}

/** Lettera di sezione: maiuscola senza accenti, '#' per numeri e simboli. */
fun sectionOf(label: String): Char {
    val first = label.trim().firstOrNull() ?: return '#'
    val plain = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .uppercase()
        .firstOrNull() ?: return '#'
    return if (plain in 'A'..'Z') plain else '#'
}

/** Normalizzazione per la ricerca: minuscolo, senza accenti. */
fun String.normalizedForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
