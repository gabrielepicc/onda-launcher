// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda

import com.gabrielepiccione.onda.data.FolderContents
import com.gabrielepiccione.onda.data.DayLabel
import com.gabrielepiccione.onda.data.CalendarLogic
import com.gabrielepiccione.onda.data.TraceSnapshot
import com.gabrielepiccione.onda.data.TraceMark
import com.gabrielepiccione.onda.data.ReturnTrace
import com.gabrielepiccione.onda.data.ReturnPolicy
import com.gabrielepiccione.onda.data.AutomationOverrides
import com.gabrielepiccione.onda.data.SearchHistoryStore
import com.gabrielepiccione.onda.data.SearchRanking
import com.gabrielepiccione.onda.data.SearchScope
import com.gabrielepiccione.onda.data.LaunchLogFormat
import com.gabrielepiccione.onda.data.LaunchRecord
import com.gabrielepiccione.onda.data.HomePresence
import com.gabrielepiccione.onda.data.PlugPlay
import com.gabrielepiccione.onda.data.MEDIA_PREFIX
import com.gabrielepiccione.onda.data.MediaShortcut
import com.gabrielepiccione.onda.data.MediaShortcuts
import com.gabrielepiccione.onda.data.SpotifyItem
import com.gabrielepiccione.onda.data.PrefixKind
import com.gabrielepiccione.onda.data.SearchPrefixes
import com.gabrielepiccione.onda.data.ContextProfile
import com.gabrielepiccione.onda.data.ContextProfiles
import com.gabrielepiccione.onda.data.ContextReader
import com.gabrielepiccione.onda.data.LaunchLog
import com.gabrielepiccione.onda.data.TriggerType
import com.gabrielepiccione.onda.data.UsageStatsRepository
import android.app.Application
import com.gabrielepiccione.onda.data.Birthdays
import java.time.LocalDate
import java.time.ZoneId
import android.content.pm.ShortcutInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gabrielepiccione.onda.data.AppInfo
import com.gabrielepiccione.onda.data.AppPopups
import com.gabrielepiccione.onda.data.AppRepository
import com.gabrielepiccione.onda.data.HomeSuggestions
import com.gabrielepiccione.onda.data.PinnedShortcut
import com.gabrielepiccione.onda.data.PinnedShortcuts
import com.gabrielepiccione.onda.data.SHORTCUT_PREFIX
import com.gabrielepiccione.onda.data.WeatherRepository
import com.gabrielepiccione.onda.data.WeatherSnapshot
import com.gabrielepiccione.onda.data.CalendarEvent
import com.gabrielepiccione.onda.data.ContactHit
import com.gabrielepiccione.onda.data.ContactsRepository
import com.gabrielepiccione.onda.data.NotificationItem
import com.gabrielepiccione.onda.data.NotificationStore
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.normalizedForSearch
import com.gabrielepiccione.onda.util.Calculator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.gabrielepiccione.onda.data.RecentInstalls
import java.text.Collator
import java.util.Locale

private const val WEATHER_MIN_INTERVAL_MS = 15 * 60_000L

/** Voce della home: un'app preferita, una cartella oppure una scorciatoia. */
sealed interface HomeEntry {
    val key: String
    data class App(val app: AppInfo) : HomeEntry { override val key get() = "f_" + app.key }
    data class Group(val folder: com.gabrielepiccione.onda.data.Folder, val apps: List<AppInfo>) : HomeEntry {
        override val key get() = "g_" + folder.id
    }
    data class Shortcut(val pinned: PinnedShortcut, val info: AppRepository.PinnedInfo) : HomeEntry {
        override val key get() = "s_" + pinned.key
    }
    /** Playlist, album, artista o brano: si apre nell'app musicale; l'icona è quella dell'app. */
    data class Media(val shortcut: MediaShortcut, val app: AppInfo?) : HomeEntry {
        override val key get() = "m_" + shortcut.id
    }
}

data class LauncherState(
    val allApps: List<AppInfo> = emptyList(),     // visibili, ordinate A-Z
    val privateApps: List<AppInfo> = emptyList(), // Spazio privato sbloccato, ordinate A-Z
    val favorites: List<AppInfo> = emptyList(),   // solo app preferite (fuori dalle cartelle), in ordine
    val home: List<HomeEntry> = emptyList(),      // app + cartelle, nell'ordine scelto
    val homeSuggestions: List<AppInfo> = emptyList(), // usate spesso, sotto i preferiti
    val suggestions: List<AppInfo> = emptyList(), // app più usate
    val hiddenApps: List<AppInfo> = emptyList(),
    val folders: List<HomeEntry.Group> = emptyList(),      // tutte le cartelle, per il fondo dell'elenco
    val recentlyInstalled: List<AppInfo> = emptyList(),   // dalla più recente
    val notifications: Map<String, List<NotificationItem>> = emptyMap(),
    val settings: Settings = Settings(),
    val loaded: Boolean = false,
    /** Profilo dei preferiti contestuali attivo adesso, o null. */
    val activeProfile: ContextProfile? = null,
) {
    private val byKey: Map<String, AppInfo> by lazy { (allApps + hiddenApps + privateApps).associateBy { it.key } }
    fun app(key: String?): AppInfo? = key?.let { byKey[it] }
}

/** Modalità di ricerca scelta con il prefisso: "=" calcolo, "@" contatti, "/" impostazioni. */
enum class SearchMode { ALL, CALC, CONTACTS, SETTINGS, PLAY, SPOTIFY }

data class SearchResults(
    val query: String = "",
    val calc: String? = null,
    val apps: List<AppInfo> = emptyList(),
    val contacts: List<ContactHit> = emptyList(),
    val mode: SearchMode = SearchMode.ALL,
    val settingsHits: List<com.gabrielepiccione.onda.util.SettingsShortcut> = emptyList(),
    /** Il testo cercato senza il prefisso. */
    val term: String = "",
)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val ondaApp = app as OndaApp
    val appsRepo = ondaApp.apps
    val settingsRepo = ondaApp.settings
    val widgets = ondaApp.widgets
    val media = ondaApp.media
    val calendar = ondaApp.calendar
    val audio = ondaApp.audio
    val contacts = ContactsRepository(app)
    val weatherRepo = WeatherRepository(app)
    val usageStats = UsageStatsRepository(app)
    /** App aperte dalla ricerca: solo sul telefono, fuori dai backup. */
    val searchHistory = SearchHistoryStore(app)

    private val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }

    /** Aggiunge ai preferiti un contenuto di Spotify riconosciuto da un link. */
    fun addMediaShortcut(item: SpotifyItem, name: String) {
        settingsRepo.edit { MediaShortcuts.add(it, MediaShortcut(java.util.UUID.randomUUID().toString(), item.uri, name, item.type.name.lowercase())) }
    }

    /**
     * Apre la voce nell'app: se Spotify ha già una sessione, le si chiede di far partire subito il
     * contenuto; altrimenti si apre la sua pagina.
     */
    fun openMediaShortcut(m: MediaShortcut) {
        if (media.playFromUri(m.packageName, m.uri)) return
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(m.uri))
            .setPackage(m.packageName)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { getApplication<android.app.Application>().startActivity(intent) }
    }

    /** L'app musicale per "p": quella scelta, oppure l'ultima che ha suonato. */
    fun musicApp(): String = settingsRepo.current.let { it.musicApp.ifBlank { it.lastMusicApp } }

    init {
        viewModelScope.launch { searchHistory.load() }
    }

    /** Un'app aperta dalla ricerca (tocco o Invio): si conta solo il pacchetto, mai il testo. */
    fun recordSearchOpen(app: AppInfo) {
        if (app.isHidden || app.isPrivate) return
        viewModelScope.launch { searchHistory.record(app.packageName) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { searchHistory.clear() }
    }

    init {
        // Plug & Play: collegando le cuffie, se richiesto, riprende la musica dell'app scelta
        viewModelScope.launch {
            var before = audio.headphonesConnected.value
            audio.headphonesConnected.collect { now ->
                val justConnected = now && !before
                before = now
                if (!justConnected) return@collect
                // Il nome del dispositivo può arrivare un istante dopo il collegamento
                delay(1_500)
                val s = settingsRepo.current
                if (PlugPlay.shouldResume(true, s.plugPlayResume, s.plugPlayDevice, audio.connectedNames.value, inCall = false, somethingPlaying = audio.busy())) {
                    val pkg = appsRepo.apps.value.firstOrNull { it.key == s.plugPlayApp }?.component?.packageName ?: musicApp()
                    if (pkg.isNotBlank()) media.resume(pkg)
                }
            }
        }
    }

    init {
        // Ricorda l'ultima app che ha avuto una sessione multimediale, per la riproduzione dalla ricerca
        viewModelScope.launch {
            media.media.collect { m ->
                if (m != null && m.packageName != settingsRepo.current.lastMusicApp) settingsRepo.edit { it.copy(lastMusicApp = m.packageName) }
            }
        }
    }

    // --- Preferiti contestuali ---
    private val activeProfileFlow = MutableStateFlow<ContextProfile?>(null)
    val contextReader = ContextReader(app, ondaApp.audio, ondaApp.calendar)

    /** Rilegge il contesto e sceglie il profilo; senza profili non legge nulla. */
    fun refreshContext() {
        viewModelScope.launch {
            val s = AutomationOverrides.effective(settingsRepo.current)
            if (s.contextProfiles.none { it.enabled }) {
                activeProfileFlow.value = null
                return@launch
            }
            contextReader.start()
            val types = s.contextProfiles.flatMap { p -> p.groups.flatMap { g -> g.triggers.map { it.type } } }.toSet()
            val snapshot = contextReader.snapshot(TriggerType.PLACE in types, TriggerType.CALENDAR in types)
            activeProfileFlow.value = ContextProfiles.resolve(s.contextProfiles, snapshot, s.profileOverride, System.currentTimeMillis())
        }
    }

    /** Gesto sull'orologio: passa al profilo successivo per un'ora, poi si torna al profilo automatico. */
    fun cycleProfile() {
        val now = System.currentTimeMillis()
        settingsRepo.edit { s -> s.copy(profileOverride = ContextProfiles.nextOverride(s.contextProfiles, activeProfileFlow.value?.id, now)) }
        viewModelScope.launch {
            delay(150)
            refreshContext()
        }
    }

    val state: StateFlow<LauncherState> = combine(
        appsRepo.apps,
        // Impostazioni in uso: le salvate con sopra le sostituzioni attive delle automazioni
        settingsRepo.settings.map { AutomationOverrides.effective(it) },
        NotificationStore.byPackage,
        appsRepo.pinned,
        activeProfileFlow,
    ) { raw, settings, notifs, pinned, profile ->
        val all = raw.map { r ->
            AppInfo(
                key = r.key,
                component = r.component,
                user = r.user,
                label = settings.renames[r.key] ?: r.label,
                originalLabel = r.label,
                icon = r.icon,
                mono = r.mono,
                isWorkProfile = r.isWorkProfile,
                isPaused = r.isPaused,
                category = r.category,
                color = r.color,
                isFavorite = r.key in settings.favorites,
                isHidden = r.key in settings.hidden,
                swipeTarget = settings.swipeActions[r.key],
                hasCustomIcon = r.key in settings.iconOverrides || r.key in settings.iconShapeOverrides,
                isPrivate = r.isPrivate,
                installedAt = r.installedAt,
            )
        }.sortedWith { a, b -> collator.compare(a.label, b.label) }

        val byKey = all.associateBy { it.key }
        // Voce di una cartella: un'app, oppure una scorciatoia (mostrata come un'app con il suo nome e la sua icona)
        fun folderEntry(entry: String): AppInfo? {
            if (!FolderContents.isShortcut(entry)) return byKey[entry]?.takeIf { !it.isHidden }
            val key = entry.removePrefix(SHORTCUT_PREFIX)
            val shortcut = settings.pinnedShortcuts.firstOrNull { it.key == key } ?: return null
            val info = pinned[key] ?: return null
            val base = all.firstOrNull { it.packageName == shortcut.packageName }
            return AppInfo(
                key = entry,
                component = android.content.ComponentName(shortcut.packageName, FOLDER_SHORTCUT_CLASS),
                user = base?.user ?: android.os.Process.myUserHandle(),
                label = info.label.ifBlank { shortcut.label },
                originalLabel = shortcut.label,
                icon = info.icon ?: base?.icon ?: return null,
                mono = null,
                isWorkProfile = false,
                isFavorite = false,
                isHidden = false,
                swipeTarget = null,
            )
        }
        // Preferiti contestuali: i primi slot restano, gli altri vengono dal profilo attivo
        val home = ContextProfiles.favorites(settings.favorites, settings.fixedFavoriteSlots, profile).mapNotNull { entry ->
            if (entry.startsWith(com.gabrielepiccione.onda.data.FOLDER_PREFIX)) {
                val f = settings.folders[entry.removePrefix(com.gabrielepiccione.onda.data.FOLDER_PREFIX)] ?: return@mapNotNull null
                HomeEntry.Group(f, f.apps.mapNotNull { folderEntry(it) })
            } else if (entry.startsWith(MEDIA_PREFIX)) {
                val id = entry.removePrefix(MEDIA_PREFIX)
                settings.mediaShortcuts.firstOrNull { it.id == id }?.let { m ->
                    HomeEntry.Media(m, all.firstOrNull { it.packageName == m.packageName })
                }
            } else if (entry.startsWith(SHORTCUT_PREFIX)) {
                val key = entry.removePrefix(SHORTCUT_PREFIX)
                val shortcut = settings.pinnedShortcuts.firstOrNull { it.key == key } ?: return@mapNotNull null
                // Non più nel sistema (app disinstallata, Onda non predefinito): la voce non si mostra
                pinned[key]?.let { HomeEntry.Shortcut(shortcut, it) }
            } else {
                byKey[entry]?.takeIf { !it.isHidden }?.let { HomeEntry.App(it) }
            }
        }
        // Lo Spazio privato ha il suo contenitore: fuori da alfabeto, ricerca e suggerimenti
        val visible = all.filterNot { it.isHidden || it.isPrivate }
        LauncherState(
            allApps = visible,
            privateApps = all.filter { it.isPrivate },
            favorites = home.filterIsInstance<HomeEntry.App>().map { it.app },
            home = home,
            homeSuggestions = HomeSuggestions.pick(settings, visible.map { it.key }.toSet()).mapNotNull { byKey[it] },
            suggestions = settings.launchCounts.entries
                .sortedByDescending { it.value }
                .mapNotNull { byKey[it.key]?.takeIf { a -> !a.isHidden && !a.isPrivate } }
                .take(8)
                .ifEmpty { visible.take(8) },
            hiddenApps = all.filter { it.isHidden && !it.isPrivate },
            // In fondo all'elenco: tutte le cartelle, in ordine alfabetico
            folders = settings.folders.values
                .sortedWith { a, b -> collator.compare(a.name, b.name) }
                .map { f -> HomeEntry.Group(f, f.apps.mapNotNull { folderEntry(it) }) },
            recentlyInstalled = RecentInstalls.pick(visible) { it.installedAt },
            notifications = notifs.filterKeys { it !in settings.mutedNotifications },
            settings = settings,
            loaded = raw.isNotEmpty(),
            activeProfile = profile,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherState())

    // --- Meteo (da Breezy Weather) ---
    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    val weather: StateFlow<WeatherSnapshot?> = _weather.asStateFlow()
    private var weatherLoadedAt = 0L

    /** Rilegge il meteo; senza [force] al massimo ogni 15 minuti, perché il launcher riprende spesso. */
    fun refreshWeather(force: Boolean = false) {
        if (!settingsRepo.current.showWeather) {
            _weather.value = null
            return
        }
        val now = System.currentTimeMillis()
        if (!force && _weather.value != null && now - weatherLoadedAt < WEATHER_MIN_INTERVAL_MS) return
        viewModelScope.launch {
            _weather.value = weatherRepo.load()
            weatherLoadedAt = now
        }
    }

    // --- Calendario ---
    private val _nextEvent = MutableStateFlow<CalendarEvent?>(null)
    val nextEvent: StateFlow<CalendarEvent?> = _nextEvent.asStateFlow()

    private val _allDayToday = MutableStateFlow<List<DayLabel>>(emptyList())

    /** Gli eventi di tutto il giorno di oggi, per le etichette sotto l'orologio. */
    val allDayToday: StateFlow<List<DayLabel>> = _allDayToday.asStateFlow()

    private val _agenda = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val agenda: StateFlow<List<CalendarEvent>> = _agenda.asStateFlow()

    fun refreshCalendar() {
        viewModelScope.launch {
            val s = settingsRepo.current
            val nextDays = CalendarLogic.nextEventDays(s.nextEventDays)
            val birthdays = if (s.contactBirthdays) birthdayEvents(maxOf(nextDays, s.agendaDays)) else emptyList()
            val strip = calendar.strip(nextDays, s.calendarsExcluded, s.allDayMode, birthdays)
            _nextEvent.value = strip.timed
            _allDayToday.value = strip.labels
            _agenda.value = if (s.showAgenda) calendar.upcoming(s.agendaDays, excluded = s.calendarsExcluded, extra = birthdays) else emptyList()
        }
    }

    /** Compleanni dei contatti nei prossimi [days] giorni, come eventi di tutto il giorno («Compleanno di Luca (30)»). */
    private suspend fun birthdayEvents(days: Int): List<CalendarEvent> {
        val res = getApplication<Application>().resources
        val zone = ZoneId.systemDefault()
        return Birthdays.between(contacts.birthdays(), LocalDate.now(zone), days.coerceAtLeast(1)).map { b ->
            val title = b.age?.let { res.getString(R.string.birthday_of_age, b.birthday.name, it) } ?: res.getString(R.string.birthday_of, b.birthday.name)
            Birthdays.toEvent(b, title, zone)
        }
    }

    // --- Contatti nell'elenco alfabetico (letti solo se l'opzione è attiva) ---
    private val _alphabetContacts = MutableStateFlow<List<ContactHit>>(emptyList())
    val alphabetContacts: StateFlow<List<ContactHit>> = _alphabetContacts.asStateFlow()

    fun refreshAlphabetContacts() {
        viewModelScope.launch {
            _alphabetContacts.value = if (settingsRepo.current.contactsInAlphabet) contacts.all() else emptyList()
        }
    }

    // --- Visibilità del launcher e ritorno da un'app ---
    private val _visible = MutableStateFlow(false)

    /** Il launcher è a schermo (tra onStart e onStop). */
    val visible: StateFlow<Boolean> = _visible.asStateFlow()
    fun setVisible(v: Boolean) { _visible.value = v }

    private val _returned = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Si torna da un'app: tutto si chiude di colpo e la lista va in cima senza animazioni. */
    val returned: SharedFlow<Unit> = _returned
    fun onReturnedFromApp() { _returned.tryEmit(Unit) }

    private val _entryToken = MutableStateFlow(0)

    /** Cambia a ogni ritorno da un'app: la home prende subito i valori di partenza (piccola, trasparente). */
    val entryToken: StateFlow<Int> = _entryToken.asStateFlow()

    private val _entryGo = MutableStateFlow(0)

    /** Uguale a [entryToken] quando la molla può partire (a ritardo fisso dall'onNewIntent). */
    val entryGo: StateFlow<Int> = _entryGo.asStateFlow()

    /** Un ritorno da un'app: valori di partenza subito, molla in attesa di [startReturnEntry]. */
    fun prepareReturnEntry() {
        entryRequested = true
        _entryOnFirstFrame.value = null
        _entryToken.value += 1
    }

    /** La molla parte (ritardo scaduto). */
    fun startReturnEntry() {
        _entryGo.value = _entryToken.value
    }

    // Per la prova sull'etichetta: l'entrata richiesta è già applicata quando si disegna il primo fotogramma?
    private var entryRequested = false
    private var entryAppliedToken = 0

    /** La composizione ha applicato lo stato iniziale dell'entrata (prima del disegno). */
    fun entryApplied(token: Int) { entryAppliedToken = token }

    private val _entryOnFirstFrame = MutableStateFlow<Boolean?>(null)

    /** Ultimo ritorno: true se i valori di partenza erano già nel primo fotogramma disegnato, null se non c'era entrata. */
    val entryOnFirstFrame: StateFlow<Boolean?> = _entryOnFirstFrame.asStateFlow()

    /** Chiamata al primo fotogramma disegnato dopo onStart. */
    fun reportFirstFrame(nowMs: Long) {
        _entryOnFirstFrame.value = if (entryRequested) entryAppliedToken == _entryToken.value else null
        entryRequested = false
        traceMark(TraceMark.FIRST_FRAME, nowMs)
    }

    // --- Misure di sviluppo: i segnali di ogni ritorno, in ms dall'onNewIntent ---
    private var trace: ReturnTrace? = null
    private var traceDone = emptyList<TraceSnapshot>()
    private val _traces = MutableStateFlow<List<TraceSnapshot>>(emptyList())

    /** Gli ultimi ritorni misurati, il più recente per ultimo (l'ultimo è ancora in aggiornamento). */
    val traces: StateFlow<List<TraceSnapshot>> = _traces.asStateFlow()

    /** Un nuovo ritorno da un'app: il precedente si chiude e si comincia a contare da [nowMs]. */
    fun beginTrace(nowMs: Long) {
        trace?.let { traceDone = ReturnTrace.keepLast(traceDone, it.snapshot()) }
        trace = ReturnTrace(nowMs)
        publishTraces()
    }

    fun traceMark(mark: TraceMark, nowMs: Long) {
        if (trace?.mark(mark, nowMs) == true) publishTraces()
    }

    /** Un fotogramma di Choreographer (i primi 1000 ms dopo il ritorno). */
    fun traceFrame(nowMs: Long) {
        if (trace?.frame(nowMs) == true) publishTraces()
    }

    private fun publishTraces() {
        _traces.value = trace?.let { ReturnTrace.keepLast(traceDone.takeLast(ReturnTrace.KEEP - 1), it.snapshot()) } ?: traceDone
    }

    private val _returnTimes = MutableStateFlow<List<Long>>(emptyList())

    /** Ultimi tempi (ms) da onStart al primo fotogramma, per l'etichetta di sviluppo. */
    val returnTimes: StateFlow<List<Long>> = _returnTimes.asStateFlow()
    fun addReturnTime(ms: Long) { _returnTimes.value = ReturnPolicy.addTime(_returnTimes.value, ms) }

    // --- Tasto Home premuto: chiude pannelli e torna in cima ---
    /** Pressioni del tasto Home con il launcher aperto; true se la home era già ferma (vedi ReturnPolicy.isSettledHomePress). */
    private val _homePressed = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val homePressed: SharedFlow<Boolean> = _homePressed
    fun onHomePressed(settled: Boolean) { _homePressed.tryEmit(settled) }

    private val _pauseRequests = MutableSharedFlow<String>(extraBufferCapacity = 1)
    /** Pacchetti aperti fuori dal launcher per cui mostrare la pausa di Usage Breaker. */
    val pauseRequests: SharedFlow<String> = _pauseRequests
    fun requestPause(packageName: String) { _pauseRequests.tryEmit(packageName) }

    /** Apertura del riepilogo programmato (dalla sua notifica o dalle impostazioni). */
    private val _digestOpen = MutableStateFlow(false)
    val digestOpen: StateFlow<Boolean> = _digestOpen.asStateFlow()
    fun requestDigest() { _digestOpen.value = true }
    fun closeDigest() { _digestOpen.value = false }

    private val _blockRequests = MutableSharedFlow<BlockNotice>(extraBufferCapacity = 1)
    /** App bloccate aperte fuori dal launcher: si mostra perché non si aprono. */
    val blockRequests: SharedFlow<BlockNotice> = _blockRequests
    fun requestBlock(notice: BlockNotice) { _blockRequests.tryEmit(notice) }

    // --- Ricerca ---
    private val _search = MutableStateFlow(SearchResults())
    val search: StateFlow<SearchResults> = _search.asStateFlow()
    private var searchJob: Job? = null

    fun updateSearch(query: String) {
        searchJob?.cancel()
        // Prefissi scelti dall'utente: simboli subito, parole ("p ", "sp ") solo con lo spazio dopo
        val (kind, term) = SearchPrefixes.parse(query, settingsRepo.current.searchPrefixes)
        val mode = when (kind) {
            PrefixKind.CALC -> SearchMode.CALC
            PrefixKind.CONTACTS -> SearchMode.CONTACTS
            PrefixKind.SETTINGS -> SearchMode.SETTINGS
            PrefixKind.PLAY -> SearchMode.PLAY
            PrefixKind.SPOTIFY -> SearchMode.SPOTIFY
            null -> SearchMode.ALL
        }
        _search.value = SearchResults(
            query = query,
            term = term,
            mode = mode,
            apps = if (mode == SearchMode.ALL) filterApps(term) else emptyList(),
            calc = when (mode) {
                SearchMode.ALL -> Calculator.evaluate(term)
                // Con "=" anche un numero semplice è un risultato valido
                SearchMode.CALC -> Calculator.evaluate(term, calcMode = true) ?: term.trim().takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() || c == ',' || c == '.' } }
                else -> null
            },
            settingsHits = if (mode == SearchMode.SETTINGS) com.gabrielepiccione.onda.util.SettingsShortcuts.search(getApplication(), term) else emptyList(),
            contacts = _search.value.contacts.takeIf { mode == SearchMode.ALL || mode == SearchMode.CONTACTS }.orEmpty(),
        )
        if (mode == SearchMode.ALL || mode == SearchMode.CONTACTS) {
            searchJob = viewModelScope.launch {
                delay(120)
                _search.value = _search.value.copy(contacts = contacts.search(term, limit = if (mode == SearchMode.CONTACTS) 20 else 5))
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _search.value = SearchResults()
    }

    /** Ricerca app: prefisso > inizio parola > iniziali > contiene. Include le app nascoste. */
    private fun filterApps(query: String): List<AppInfo> {
        val q = query.normalizedForSearch().trim()
        if (q.isEmpty()) return emptyList()
        val s = state.value
        return SearchScope.candidates(s.allApps, s.hiddenApps, settingsRepo.current).mapNotNull { app ->
            val label = app.label.normalizedForSearch()
            val words = label.split(' ', '-', '.', '_', '(', ')').filter { it.isNotEmpty() }
            val initials = words.joinToString("") { it.take(1) }
            val score = when {
                label.startsWith(q) -> 0
                words.any { it.startsWith(q) } -> 1
                q.length >= 2 && initials.startsWith(q) -> 2
                label.contains(q) -> 3
                q.length >= 3 && app.packageName.contains(q) -> 4
                else -> null
            }
            score?.let { it to app }
        }.let { scored ->
            // A pari pertinenza vince l'app cercata più spesso (stesso punteggio di «Cercate spesso»)
            val history = searchHistory.history.value
            val now = System.currentTimeMillis()
            scored.sortedWith(
                compareBy<Pair<Int, AppInfo>> { it.first }
                    .thenByDescending { SearchRanking.tieBreak(history, it.second.packageName, now) }
                    .thenBy { it.second.label.lowercase() },
            )
        }
            .map { it.second }
            .take(8)
    }

    // --- Azioni sulle app ---
    fun launch(app: AppInfo) {
        appsRepo.launch(app)
        // Il contesto serve solo a proporre profili ("Suggerisci profili"): resta sul telefono, e il Wi-Fi solo come codice
        val s = settingsRepo.current
        val battery = getApplication<Application>().getSystemService(android.os.BatteryManager::class.java)
        LaunchLog.record(
            getApplication(),
            LaunchRecord(
                appKey = app.key,
                time = System.currentTimeMillis(),
                headphones = audio.headphonesConnected.value,
                charging = battery?.isCharging == true,
                wifiHash = if (s.profileSuggest.enabled && s.profileSuggest.useWifi) LaunchLogFormat.wifiCode(HomePresence.currentSsid(getApplication())) else null,
            ),
        )
        viewModelScope.launch { delay(600); settingsRepo.recordLaunch(app.key) }
    }

    // --- Cartelle ---
    fun createFolder(name: String, first: AppInfo?) = settingsRepo.createFolder(name, first?.key)
    fun renameFolder(id: String, name: String) = settingsRepo.renameFolder(id, name)
    fun deleteFolder(id: String) = settingsRepo.deleteFolder(id).forEach { widgets.deleteId(it) }
    fun moveToFolder(app: AppInfo, folderId: String?) = settingsRepo.moveAppToFolder(app.key, folderId)

    /** Aggiunge app alla cartella (dal suo menu). */
    fun addAppsToFolder(folderId: String, keys: List<String>) = settingsRepo.edit { FolderContents.addApps(it, folderId, keys) }

    /** Toglie un'app o una scorciatoia dalla cartella; una scorciatoia non più usata si toglie anche dal sistema. */
    fun removeFromFolder(folderId: String, entry: String) {
        val before = settingsRepo.current
        settingsRepo.edit { FolderContents.remove(it, folderId, entry) }
        if (FolderContents.isShortcut(entry)) {
            val key = entry.removePrefix(SHORTCUT_PREFIX)
            val pinned = before.pinnedShortcuts.firstOrNull { it.key == key } ?: return
            if (settingsRepo.current.pinnedShortcuts.none { it.key == key }) {
                appsRepo.unpinShortcut(pinned.packageName, pinned.userSerial, PinnedShortcuts.idsFor(settingsRepo.current, pinned.packageName, pinned.userSerial))
            }
        }
    }

    /** Fissa una scorciatoia nel sistema e la mette nella cartella (non tra i preferiti). */
    fun addShortcutToFolder(folderId: String, s: ShortcutInfo) {
        val current = settingsRepo.current
        val serialGuess = current.pinnedShortcuts.firstOrNull { it.packageName == s.`package` }?.userSerial ?: 0L
        val serial = appsRepo.pinShortcut(s, PinnedShortcuts.idsFor(current, s.`package`, serialGuess)) ?: return
        val label = (s.shortLabel ?: s.longLabel)?.toString().orEmpty()
        settingsRepo.edit { FolderContents.addShortcut(it, folderId, PinnedShortcut(s.`package`, s.id, serial, label)) }
    }

    /** Apre una scorciatoia di una cartella; false se non è più valida. */
    fun launchFolderShortcut(entry: String): Boolean {
        val info = appsRepo.pinned.value[entry.removePrefix(SHORTCUT_PREFIX)] ?: return false
        appsRepo.startShortcut(info.shortcut)
        return true
    }
    fun moveEntry(entryKey: String, delta: Int) = settingsRepo.moveFavorite(entryKey, delta)
    fun removeFolderWidget(folderId: String, id: Int) {
        widgets.deleteId(id)
        settingsRepo.removeWidgetFromFolder(folderId, id)
    }
    fun removePopupWidget(app: AppInfo, id: Int) {
        widgets.deleteId(id)
        settingsRepo.edit { AppPopups.removeWidget(it, app.key, id) }
    }
    fun removeAppWidget(app: AppInfo) {
        settingsRepo.current.appWidgets[app.key]?.let { widgets.deleteId(it) }
        settingsRepo.setAppWidget(app.key, null)
    }
    fun toggleFavorite(app: AppInfo) = settingsRepo.toggleFavorite(app.key)
    fun moveFavorite(app: AppInfo, delta: Int) = settingsRepo.moveFavorite(app.key, delta)
    fun setHidden(app: AppInfo, hidden: Boolean) = settingsRepo.setHidden(app.key, hidden)
    fun rename(app: AppInfo, label: String?) = settingsRepo.rename(app.key, label)
    fun setSwipeAction(app: AppInfo, encoded: String) = settingsRepo.setSwipeAction(app.key, encoded.ifBlank { null })
    fun toggleMuted(app: AppInfo) = settingsRepo.toggleMuted(app.packageName)
    fun shortcuts(app: AppInfo): List<ShortcutInfo> = appsRepo.shortcutsFor(app)
    fun startShortcut(s: ShortcutInfo) = appsRepo.startShortcut(s)

    /** Fissa una scorciatoia dell'app sulla home (come «Aggiungi alla schermata Home» di un'altra app). */
    fun pinToHome(s: ShortcutInfo) {
        val current = settingsRepo.current
        val serialGuess = current.pinnedShortcuts.firstOrNull { it.packageName == s.`package` }?.userSerial ?: 0L
        val serial = appsRepo.pinShortcut(s, PinnedShortcuts.idsFor(current, s.`package`, serialGuess)) ?: return
        val label = (s.shortLabel ?: s.longLabel)?.toString().orEmpty()
        settingsRepo.edit { PinnedShortcuts.add(it, PinnedShortcut(s.`package`, s.id, serial, label)) }
    }
    fun startShortcutById(packageName: String, shortcutId: String) = appsRepo.startShortcutById(packageName, shortcutId)

    /** Toglie la scorciatoia dalla home e dal sistema. */
    fun removePinnedShortcut(pinned: PinnedShortcut) {
        settingsRepo.edit { PinnedShortcuts.remove(it, pinned.key) }
        appsRepo.unpinShortcut(pinned.packageName, pinned.userSerial, PinnedShortcuts.idsFor(settingsRepo.current, pinned.packageName, pinned.userSerial))
    }
    fun updateSettings(transform: (Settings) -> Settings) = settingsRepo.edit(transform)

    fun removeWidget(id: Int) {
        widgets.deleteId(id)
        settingsRepo.removeWidget(id)
    }

    /** Al primo avvio mettiamo qualche app tra i preferiti per non partire da una home vuota. */
    fun seedFavoritesIfNeeded() {
        viewModelScope.launch {
            if (settingsRepo.current.onboardingDone) return@launch
            val apps = state.value.allApps.ifEmpty { return@launch }
            val wanted = listOf("dialer", "phone", "messag", "camera", "chrome", "browser", "whatsapp", "photos", "gallery")
            val picks = wanted.mapNotNull { w -> apps.firstOrNull { it.packageName.contains(w, ignoreCase = true) } }
                .distinctBy { it.key }
                .take(6)
            settingsRepo.edit { it.copy(favorites = picks.map { a -> a.key }, onboardingDone = true) }
        }
    }
}

/** Un'app bloccata: pacchetto, nome della regola (vuoto = bloccata a mano) e minuto di fine, se c'è. */
data class BlockNotice(val packageName: String, val name: String, val until: Int?)

/** Classe finta del componente delle scorciatoie nelle cartelle: non è un'app, si apre con la scorciatoia. */
private const val FOLDER_SHORTCUT_CLASS = "onda.folder.shortcut"
