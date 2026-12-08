// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.ui.settings

import com.gabrielepiccione.onda.data.CalendarDiagnostics
import com.gabrielepiccione.onda.data.EntryTiming
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import com.gabrielepiccione.onda.data.DiscoveryTips
import com.gabrielepiccione.onda.data.GrayscaleMode
import com.gabrielepiccione.onda.data.GrayscaleSchedule
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.filled.GraphicEq
import com.gabrielepiccione.onda.data.PrefixKind
import com.gabrielepiccione.onda.data.SearchPrefixes
import com.gabrielepiccione.onda.ui.components.OndaChip
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.imePadding
import com.gabrielepiccione.onda.data.MusicBackdropMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.gabrielepiccione.onda.data.ContextProfile
import com.gabrielepiccione.onda.data.UsageStatsRepository
import com.gabrielepiccione.onda.util.HapticEvent
import com.gabrielepiccione.onda.util.HapticSupport
import com.gabrielepiccione.onda.util.LocalOndaHaptics
import com.gabrielepiccione.onda.util.OndaHaptics
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.gabrielepiccione.onda.ui.theme.*
import com.gabrielepiccione.onda.ui.components.*
import com.gabrielepiccione.onda.ui.home.*
import com.gabrielepiccione.onda.ui.drawer.*
import com.gabrielepiccione.onda.ui.search.*
import com.gabrielepiccione.onda.ui.sheets.*

import androidx.compose.ui.res.stringResource
import com.gabrielepiccione.onda.R
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.material.icons.filled.Search
import com.gabrielepiccione.onda.data.SettingsSearch
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.data.AppInfo
import android.content.pm.ShortcutInfo
import com.gabrielepiccione.onda.data.ActionArg
import com.gabrielepiccione.onda.data.ActionChoice
import com.gabrielepiccione.onda.data.ActionNeed
import com.gabrielepiccione.onda.data.Actions
import com.gabrielepiccione.onda.data.GestureAction
import com.gabrielepiccione.onda.ui.components.ActionPickerDialog
import com.gabrielepiccione.onda.ui.components.TonalIcon
import com.gabrielepiccione.onda.data.UsageReminders
import com.gabrielepiccione.onda.core.icons.IconPacks
import com.gabrielepiccione.onda.data.Settings
import com.gabrielepiccione.onda.data.IconPackMemory
import com.gabrielepiccione.onda.data.SearchButton
import com.gabrielepiccione.onda.data.WidgetManager

data class SettingsStatus(
    val isDefaultLauncher: Boolean,
    val notificationAccess: Boolean,
    val calendarPermission: Boolean,
    val accessibilityEnabled: Boolean,
    val contactsPermission: Boolean,
    val weatherInstalled: Boolean = false,
    val weatherPermission: Boolean = false,
    val locationPermission: Boolean = false,
    val microphonePermission: Boolean = false,
    val usageAccess: Boolean = false,
    val postNotifications: Boolean = false,
)

interface SettingsActions {
    fun edit(transform: (Settings) -> Settings)
    fun requestDefault()
    fun notificationAccess()
    fun calendarPermission()
    fun contactsPermission()
    fun weatherPermission()
    fun locationPermission()
    fun bluetoothPermission()
    fun microphonePermission()
    fun systemGrayscale()
    /** Nome del Wi-Fi collegato adesso, o null se Android non lo dice. */
    fun currentWifi(): String?
    /** Salva [ssid] come Wi-Fi di casa e, se manca, la posizione approssimativa. */
    fun saveHome(ssid: String)
    /** Rilegge la posizione approssimativa di casa. */
    fun locateHome()
    fun restartLauncher()
    fun pickLightsWidget()
    fun postNotifications()
    fun usageAccess()
    fun accessibility()
    /** Permesso e calendari del telefono, con i conteggi dei prossimi 14 giorni (nessun testo personale). */
    suspend fun calendarDiagnostics(): CalendarDiagnostics = CalendarDiagnostics(false, emptyList())
    /** Apre le impostazioni di sistema dove si attiva la sincronizzazione dei calendari. */
    fun openCalendarSystemSettings() {}

    /** Apre il riepilogo programmato con le notifiche trattenute. */
    fun openDigest() {}
    /** Il widget con questo id esiste ancora (dopo una reinstallazione gli id vanno persi). */
    fun widgetExists(id: Int): Boolean = true
    /** Nome di un widget ospitato, null se non si conosce. */
    fun widgetLabel(id: Int): String? = null
    /** Cancella la cronologia delle app aperte dalla ricerca. */
    fun clearSearchHistory()
    fun shortcutsOf(app: AppInfo): List<ShortcutInfo>
    fun connectedDevices(): Set<String>
    fun addWidget()
    fun removeWidget(id: Int)
    fun unhide(app: AppInfo)
    fun authenticate(onSuccess: () -> Unit)
    fun wallpaper()
    fun musicWallpaper()
    fun pickWallpaperBase()
    fun openStyles()
    /** Importa un font da file per la lista (`forClock = false`) o per l'orologio. */
    fun importFont(forClock: Boolean)
    fun exportBackup()
    fun importBackup()
    fun chooseBackupFolder()
    fun disableAutoBackup()
    fun shareBackup()
    fun close()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    settings: Settings,
    hiddenApps: List<AppInfo>,
    allApps: List<AppInfo> = emptyList(),
    hasPrivateSpace: Boolean = false,
    status: SettingsStatus,
    widgets: WidgetManager,
    actions: SettingsActions,
    usageStats: UsageStatsRepository? = null,
    /** Nomi delle cuffie collegate adesso, per scegliere quelle di Plug & Play. */
    connectedHeadphones: Set<String> = emptySet(),
    activeProfile: ContextProfile? = null,
    contextEnvironment: ContextEnvironment? = null,
    /** Voce da raggiungere subito: la pagina si apre su di lei e la voce lampeggia. */
    focus: SettingEntry? = null,
    /** Profilo proposto, da modificare subito (da "Modifica" nella scheda di suggerimento). */
    suggestedProfile: ContextProfile? = null,
) {
    val colors = LocalOndaColors.current
    val context = LocalContext.current
    val pm = context.packageManager
    var iconPackDialog by remember { mutableStateOf(false) }
    var plugDialog by remember { mutableStateOf(false) }
    var hiddenUnlocked by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(focus?.page ?: if (suggestedProfile != null) SettingsPage.CONTEXTS else null) }
    var highlight by remember { mutableStateOf(focus) }
    // Conferma del Wi-Fi di casa: null = chiusa, vuoto = Android non dice il nome
    var wifiConfirm by remember { mutableStateOf<String?>(null) }
    var restartConfirm by remember { mutableStateOf(false) }
    var musicAppPick by remember { mutableStateOf<List<String>?>(null) }
    var deviceDialog by remember { mutableStateOf(false) }
    var beatExplain by remember { mutableStateOf(false) }
    var appPick by remember { mutableStateOf<AppPickTarget?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var widgetToRemove by remember { mutableStateOf<Int?>(null) }
    // Dove salvare l'app scelta per un gesto; null = scelta chiusa
    var gestureAppPick by remember { mutableStateOf<ArgPick?>(null) }
    var gesturePick by remember { mutableStateOf<GesturePick?>(null) }
    val onEdit = actions::edit
    BackHandler(enabled = page != null) { page = null }

    // La voce cercata lampeggia per qualche secondo, poi basta
    LaunchedEffect(highlight) {
        if (highlight != null) {
            kotlinx.coroutines.delay(HIGHLIGHT_MS)
            highlight = null
        }
    }
    val highlightText = highlight?.takeIf { it.page == page }?.let { stringResource(it.titleRes) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // Ogni pagina parte con la barra grande e il contenuto subito sotto, mai nascosto dietro la barra
    LaunchedEffect(page) {
        scrollBehavior.state.heightOffset = 0f
        scrollBehavior.state.contentOffset = 0f
    }
    CompositionLocalProvider(LocalSettingsHighlight provides highlightText) {
    Column(Modifier.fillMaxSize().blockTouches().nestedScroll(scrollBehavior.nestedScrollConnection)) {
        LargeTopAppBar(
            title = { Text(stringResource(page?.titleRes ?: R.string.settings)) },
            navigationIcon = {
                IconButton(onClick = { if (page != null) page = null else actions.close() }) {
                    @Suppress("DEPRECATION")
                    Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            colors = TopAppBarDefaults.largeTopAppBarColors(
                containerColor = colors.scrim,
                scrolledContainerColor = colors.panel,
                titleContentColor = colors.onWallpaper,
                navigationIconContentColor = colors.onWallpaper,
            ),
            scrollBehavior = scrollBehavior,
        )

        // Anteprima dal vivo sopra lo sfondo vero: resta ferma mentre sotto si scorre e si modifica, ma solo se
        // lo schermo è abbastanza alto e il testo non è ingrandito; altrimenti scorre con la pagina e non copre nulla
        val config = LocalConfiguration.current
        val fixedPreview = config.screenHeightDp >= MIN_HEIGHT_FOR_PREVIEW && config.fontScale <= MAX_FONT_FOR_FIXED_PREVIEW
        val preview: @Composable () -> Unit = {
            when (page) {
                SettingsPage.STYLE -> StylePreview(settings, allApps)
                SettingsPage.CLOCK -> ClockPreview(settings)
                SettingsPage.TEXT, SettingsPage.ICONS -> RowsPreview(settings, allApps)
                SettingsPage.HOME -> PhonePreview(
                    settings,
                    listOf(stringResource(if (settings.homeTopFraction >= 0f) R.string.phone_hint_manual else R.string.phone_hint_auto), stringResource(R.string.phone_hint_drag)),
                    onPosition = { v -> onEdit { it.copy(homeTopFraction = v) } },
                )
                SettingsPage.ALPHABET -> PhonePreview(
                    settings,
                    listOf(
                        stringResource(if (settings.hideAlphabet) R.string.phone_letters_hidden else R.string.phone_letters),
                        stringResource(R.string.phone_invisible_side),
                        stringResource(if (settings.showSearchButton) R.string.phone_search_on else R.string.phone_search_off),
                    ),
                    emphasizeAlphabet = true,
                )
                else -> Unit
            }
        }
        if (fixedPreview) preview()

        key(page) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.scrim)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 16.dp + com.gabrielepiccione.onda.data.ScreenLayout.sideInsetDp(LocalConfiguration.current.screenWidthDp).dp,
                    vertical = 8.dp,
                )
        ) {
        if (!fixedPreview) preview()
        if (page == null) {
            // Solo ciò che manca: quando è tutto pronto, l'indice parte dalle personalizzazioni
            val calendarUsed = settings.showCalendar || settings.showAgenda
            val remindersUsed = settings.reminderApps.isNotEmpty()
            val setupMissing = !status.isDefaultLauncher || !status.notificationAccess || (calendarUsed && !status.calendarPermission) ||
                (remindersUsed && (!status.usageAccess || !status.postNotifications))
            if (setupMissing) Group(stringResource(R.string.section_setup)) {
                if (!status.isDefaultLauncher) StatusRow(stringResource(R.string.default_launcher), false, stringResource(R.string.default_launcher_ok), stringResource(R.string.default_launcher_ko)) { actions.requestDefault() }
                if (!status.notificationAccess) StatusRow(stringResource(R.string.notif_access), false, stringResource(R.string.notif_access_ok), stringResource(R.string.notif_access_ko)) { actions.notificationAccess() }
                if (calendarUsed && !status.calendarPermission) StatusRow(stringResource(R.string.calendar), false, stringResource(R.string.calendar_ok), stringResource(R.string.calendar_ko)) { actions.calendarPermission() }
                if (remindersUsed && !status.usageAccess) StatusRow(stringResource(R.string.usage_access), false, stringResource(R.string.usage_access_ok), stringResource(R.string.usage_access_ko)) { actions.usageAccess() }
                if (remindersUsed && !status.postNotifications) StatusRow(stringResource(R.string.post_notifications), false, stringResource(R.string.post_notifications_ok), stringResource(R.string.post_notifications_ko)) { actions.postNotifications() }
            }
            OndaTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.settings_search_clear)) }
                    }
                },
                pill = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            if (query.isNotBlank()) {
                val found = SETTING_ENTRIES.filter { e ->
                    SettingsSearch.matches(query, stringResource(e.titleRes), stringResource(e.page.titleRes), stringResource(e.keywordsRes))
                }
                Group(stringResource(R.string.settings_search_results)) {
                    if (found.isEmpty()) {
                        SettingsSupporting(stringResource(R.string.settings_search_none))
                    }
                    found.forEach { e ->
                        SettingsItem(stringResource(e.titleRes), stringResource(e.page.titleRes), onClick = { page = e.page; query = "" })
                    }
                }
            }
            if (query.isBlank()) Group(stringResource(R.string.page_customize)) {
                SettingsPage.entries.forEach { p ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { page = p }
                            .padding(vertical = 10.dp),
                    ) {
                        TonalIcon(p.icon)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(p.titleRes), color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
                            SettingsSupporting(stringResource(p.subRes))
                        }
                    }
                }
            }
            if (query.isBlank()) Group(stringResource(R.string.section_tips)) {
                SwitchRow(stringResource(R.string.tips_enable), stringResource(R.string.tips_enable_sub), settings.tips.enabled) { v ->
                    onEdit { it.copy(tips = it.tips.copy(enabled = v)) }
                }
                ClickRow(stringResource(R.string.tips_reset), stringResource(R.string.tips_reset_sub)) {
                    onEdit { it.copy(tips = DiscoveryTips.reset(it.tips)) }
                }
                ClickRow(stringResource(R.string.welcome_again), stringResource(R.string.welcome_again_sub)) {
                    onEdit { it.copy(welcomeDone = false) }
                    actions.close()
                }
            }
            if (query.isBlank()) Group(stringResource(R.string.section_app)) {
                ClickRow(stringResource(R.string.restart_launcher), stringResource(R.string.restart_launcher_sub)) { restartConfirm = true }
            }
            // Sette tocchi sulla versione accendono (o spengono) le misure per sviluppatori
            var versionTaps by remember { mutableStateOf(0) }
            if (query.isBlank()) Text(
                stringResource(R.string.version_line, com.gabrielepiccione.onda.BuildConfig.VERSION_NAME),
                color = colors.onWallpaperMuted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable {
                        versionTaps += 1
                        if (versionTaps >= DEV_TAPS) {
                            versionTaps = 0
                            onEdit { it.copy(showReturnTimes = !it.showReturnTimes) }
                        }
                    }
                    .padding(vertical = 28.dp, horizontal = 8.dp),
            )
            if (query.isBlank() && settings.showReturnTimes) Text(
                stringResource(R.string.return_times_on),
                color = colors.onWallpaperMuted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            if (query.isBlank() && settings.showReturnTimes) Group(stringResource(R.string.dev_entry_title)) {
                SettingsSupporting(stringResource(R.string.dev_entry_sub))
                val delay = EntryTiming.delay(settings.entryDelayMs)
                SliderRow(
                    stringResource(R.string.dev_entry_delay), if (delay == 0) stringResource(R.string.dev_entry_signals) else stringResource(R.string.value_ms, delay), delay.toFloat(),
                    EntryTiming.DELAY_DEFAULT.toFloat(), EntryTiming.DELAY_MIN.toFloat()..EntryTiming.DELAY_MAX.toFloat(), step = EntryTiming.STEP.toFloat(),
                ) { v -> onEdit { it.copy(entryDelayMs = EntryTiming.delay(v.toInt())) } }
                val duration = EntryTiming.duration(settings.entryDurationMs)
                SliderRow(
                    stringResource(R.string.dev_entry_duration), stringResource(R.string.value_ms, duration), duration.toFloat(),
                    EntryTiming.DURATION_DEFAULT.toFloat(), EntryTiming.DURATION_MIN.toFloat()..EntryTiming.DURATION_MAX.toFloat(), step = EntryTiming.STEP.toFloat(),
                ) { v -> onEdit { it.copy(entryDurationMs = EntryTiming.duration(v.toInt())) } }
                SwitchRow(stringResource(R.string.dev_large_text), stringResource(R.string.dev_large_text_sub), settings.devLargeText) { v -> onEdit { it.copy(devLargeText = v) } }
            }
        }

        if (page == SettingsPage.STYLE) StylePage(settings, status, actions, onBeatExplain = { beatExplain = true })

        if (page == SettingsPage.CLOCK) ClockPage(settings, status, actions)

        if (page == SettingsPage.TEXT) TextPage(settings, actions)

        if (page == SettingsPage.ICONS) IconsPage(settings, allApps, actions, onIconPack = { iconPackDialog = true })

        if (page == SettingsPage.HOME) {
            HomePage(settings, allApps, status, widgets, actions, onRemoveWidget = { widgetToRemove = it }, onConfirmWifi = { wifiConfirm = it })
        }

        if (page == SettingsPage.ALPHABET) Group(stringResource(R.string.section_alphabet)) {
            SwitchRow(stringResource(R.string.alphabet_left), stringResource(R.string.alphabet_left_sub), settings.leftHanded) { v -> onEdit { it.copy(leftHanded = v) } }
            SwitchRow(stringResource(R.string.hide_alphabet), stringResource(R.string.hide_alphabet_sub), settings.hideAlphabet) { v -> onEdit { it.copy(hideAlphabet = v) } }
            val restText = stringResource(
                when {
                    settings.alphabetRest >= 0.95f -> R.string.alphabet_height_bottom
                    settings.alphabetRest <= 0.05f -> R.string.alphabet_height_top
                    settings.alphabetRest in 0.45f..0.55f -> R.string.alphabet_height_middle
                    else -> R.string.alphabet_height_custom
                },
            )
            ValueSlider(stringResource(R.string.alphabet_height), restText, settings.alphabetRest, Settings().alphabetRest, 0f..1f) { v -> onEdit { it.copy(alphabetRest = v) } }
            ValueSlider(stringResource(R.string.alphabet_size), percentText(settings.alphabetScale), settings.alphabetScale, Settings().alphabetScale, 0.8f..1.4f) { v -> onEdit { it.copy(alphabetScale = v) } }
            ValueSlider(
                stringResource(R.string.alphabet_spacing),
                stringResource(R.string.value_dp, settings.alphabetStepDp),
                settings.alphabetStepDp.toFloat(),
                Settings().alphabetStepDp.toFloat(),
                13f..24f,
                steps = 10,
            ) { v -> onEdit { it.copy(alphabetStepDp = v.roundToInt()) } }
            ValueSlider(
                stringResource(R.string.alphabet_hot_area),
                stringResource(R.string.value_dp, settings.alphabetHotAreaDp),
                settings.alphabetHotAreaDp.toFloat(),
                Settings().alphabetHotAreaDp.toFloat(),
                28f..96f,
            ) { v -> onEdit { it.copy(alphabetHotAreaDp = v.roundToInt()) } }
            SwitchRow(stringResource(R.string.contacts_in_alphabet), stringResource(R.string.contacts_in_alphabet_sub), settings.contactsInAlphabet) { v ->
                onEdit { it.copy(contactsInAlphabet = v) }
                if (v && !status.contactsPermission) actions.contactsPermission()
            }
        }

        if (page == SettingsPage.ALPHABET) Group(stringResource(R.string.section_search)) {
            SwitchRow(stringResource(R.string.search_button), stringResource(R.string.search_button_sub), settings.showSearchButton) { v -> onEdit { it.copy(showSearchButton = v) } }
            if (settings.showSearchButton) {
                Label(stringResource(R.string.search_button_color))
                SearchButtonColorChoices(settings.searchButtonColor) { c -> onEdit { it.copy(searchButtonColor = c) } }
                Label(stringResource(R.string.search_button_icon))
                SearchButtonIconChoices(settings.searchButtonIcon) { n -> onEdit { it.copy(searchButtonIcon = n) } }
                ValueSlider(
                    stringResource(R.string.search_button_lift),
                    if (settings.searchButtonLiftDp == 0) stringResource(R.string.search_button_lift_base) else stringResource(R.string.value_dp, settings.searchButtonLiftDp),
                    settings.searchButtonLiftDp.toFloat(),
                    0f,
                    0f..SearchButton.MAX_LIFT_DP.toFloat(),
                ) { v -> onEdit { it.copy(searchButtonLiftDp = (v / 8f).roundToInt() * 8) } }
                GestureSetting(
                    title = stringResource(R.string.search_button_tap),
                    subtitle = stringResource(R.string.search_button_gesture_sub),
                    action = settings.searchButtonTap,
                    appKey = settings.searchButtonTapApp,
                    allApps = allApps,
                    folders = settings.folders,
                    accessibilityEnabled = status.accessibilityEnabled,
                    onOpen = {
                        gesturePick = GesturePick(R.string.search_button_tap, settings.searchButtonTap) { g ->
                            onEdit { it.copy(searchButtonTap = g) }
                            if (Actions.need(g) == ActionNeed.ACCESSIBILITY && !status.accessibilityEnabled) actions.accessibility()
                        }
                    },
                    onChooseApp = { kind -> gestureAppPick = ArgPick(kind) { key -> onEdit { it.copy(searchButtonTapApp = key) } } },
                )
                GestureSetting(
                    title = stringResource(R.string.search_button_long),
                    subtitle = stringResource(R.string.search_button_gesture_sub),
                    action = settings.searchButtonLong,
                    appKey = settings.searchButtonLongApp,
                    allApps = allApps,
                    folders = settings.folders,
                    accessibilityEnabled = status.accessibilityEnabled,
                    onOpen = {
                        gesturePick = GesturePick(R.string.search_button_long, settings.searchButtonLong) { g ->
                            onEdit { it.copy(searchButtonLong = g) }
                            if (Actions.need(g) == ActionNeed.ACCESSIBILITY && !status.accessibilityEnabled) actions.accessibility()
                        }
                    },
                    onChooseApp = { kind -> gestureAppPick = ArgPick(kind) { key -> onEdit { it.copy(searchButtonLongApp = key) } } },
                )
                GestureSetting(
                    title = stringResource(R.string.search_button_swipe),
                    subtitle = stringResource(R.string.search_button_gesture_sub),
                    action = settings.searchButtonSwipe,
                    appKey = settings.searchButtonSwipeApp,
                    allApps = allApps,
                    folders = settings.folders,
                    accessibilityEnabled = status.accessibilityEnabled,
                    onOpen = {
                        gesturePick = GesturePick(R.string.search_button_swipe, settings.searchButtonSwipe) { g ->
                            onEdit { it.copy(searchButtonSwipe = g) }
                            if (Actions.need(g) == ActionNeed.ACCESSIBILITY && !status.accessibilityEnabled) actions.accessibility()
                        }
                    },
                    onChooseApp = { kind -> gestureAppPick = ArgPick(kind) { key -> onEdit { it.copy(searchButtonSwipeApp = key) } } },
                )
            }
            Label(stringResource(R.string.search_engine))
            TextChoices(
                listOf(
                    "SYSTEM" to stringResource(R.string.engine_system), "DUCKDUCKGO" to "DuckDuckGo", "STARTPAGE" to "Startpage",
                    "GOOGLE" to "Google", "ECOSIA" to "Ecosia", "BRAVE" to "Brave",
                ),
                settings.searchEngine,
            ) { id -> onEdit { it.copy(searchEngine = id) } }
            Text(stringResource(R.string.search_prefix_hint), color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        }

        if (page == SettingsPage.ALPHABET) SearchHistorySettings(settings, onEdit, actions::clearSearchHistory)

        if (page == SettingsPage.ALPHABET) Group(stringResource(R.string.section_prefixes)) {
            SettingsSupporting(stringResource(R.string.prefixes_sub))
            PrefixKind.entries.forEach { kind ->
                var text by remember(kind, settings.searchPrefixes) { mutableStateOf(settings.searchPrefixes.of(kind)) }
                val candidate = settings.searchPrefixes.with(kind, text.trim())
                val ok = SearchPrefixes.valid(candidate)
                OndaTextField(
                    value = text,
                    onValueChange = { v ->
                        text = v
                        val next = settings.searchPrefixes.with(kind, v.trim())
                        if (SearchPrefixes.valid(next)) onEdit { it.copy(searchPrefixes = next) }
                    },
                    singleLine = true,
                    isError = !ok,
                    label = { Text(stringResource(prefixLabel(kind))) },
                    supportingText = { Text(stringResource(if (ok) prefixExample(kind) else R.string.prefix_invalid)) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
            }
            val musicApps = mediaApps()
            ClickRow(
                stringResource(R.string.music_app),
                settings.musicApp.takeIf { it.isNotBlank() }?.let { pkg -> allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg }
                    ?: stringResource(R.string.music_app_last),
            ) { musicAppPick = musicApps }
        }

        if (page == SettingsPage.GESTURES) Group(stringResource(R.string.section_gestures_custom)) {
            GestureSetting(
                title = stringResource(R.string.swipe_up),
                subtitle = stringResource(R.string.swipe_up_sub),
                action = settings.swipeUp,
                appKey = settings.swipeUpApp,
                allApps = allApps,
                folders = settings.folders,
                accessibilityEnabled = status.accessibilityEnabled,
                onOpen = {
                    gesturePick = GesturePick(R.string.swipe_up, settings.swipeUp) { g ->
                        onEdit { it.copy(swipeUp = g) }
                        if (Actions.need(g) == ActionNeed.ACCESSIBILITY && !status.accessibilityEnabled) actions.accessibility()
                    }
                },
                onChooseApp = { kind -> gestureAppPick = ArgPick(kind) { key -> onEdit { it.copy(swipeUpApp = key) } } },
            )
            GestureSetting(
                title = stringResource(R.string.double_tap),
                subtitle = stringResource(R.string.double_tap_sub),
                action = settings.doubleTapAction,
                appKey = settings.doubleTapApp,
                allApps = allApps,
                folders = settings.folders,
                accessibilityEnabled = status.accessibilityEnabled,
                onOpen = {
                    gesturePick = GesturePick(R.string.double_tap, settings.doubleTapAction) { g ->
                        onEdit { it.copy(doubleTapAction = g) }
                        if (Actions.need(g) == ActionNeed.ACCESSIBILITY && !status.accessibilityEnabled) actions.accessibility()
                    }
                },
                onChooseApp = { kind -> gestureAppPick = ArgPick(kind) { key -> onEdit { it.copy(doubleTapApp = key) } } },
            )
            SwitchRow(stringResource(R.string.home_button_search), stringResource(R.string.home_button_search_sub), settings.homeButtonSearch) { v ->
                onEdit { it.copy(homeButtonSearch = v) }
            }
        }

        if (page == SettingsPage.GESTURES) Group(stringResource(R.string.section_gestures_fixed)) {
            listOf(
                R.string.swipe_down_fixed, R.string.gesture_help_right, R.string.gesture_help_left,
                R.string.gesture_help_hold, R.string.gesture_help_edges, R.string.gesture_help_alphabet,
            ).forEach { res ->
                Text(stringResource(res), color = colors.onWallpaper, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 6.dp))
            }
        }

        if (page == SettingsPage.GESTURES) Group(stringResource(R.string.section_feedback)) {
            Label(stringResource(R.string.open_animation))
            TextChoices(com.gabrielepiccione.onda.data.OpenAnimation.entries.map { it to stringResource(it.labelRes) }, settings.openAnimation) { a ->
                onEdit { it.copy(openAnimation = a) }
            }
            SwitchRow(stringResource(R.string.haptics), stringResource(R.string.haptics_sub), settings.haptics) { v -> onEdit { it.copy(haptics = v) } }
            if (settings.haptics) {
                // Prova: fa sentire i colpi principali e dice se il telefono ha le vibrazioni leggere
                val hapticContext = LocalContext.current
                val support = remember { OndaHaptics.support(hapticContext) }
                val tester = LocalOndaHaptics.current
                val testScope = rememberCoroutineScope()
                ClickRow(
                    stringResource(R.string.haptics_test),
                    stringResource(
                        when (support) {
                            HapticSupport.LIGHT -> R.string.haptics_support_light
                            HapticSupport.BASIC -> R.string.haptics_support_basic
                            HapticSupport.UNKNOWN -> R.string.haptics_support_unknown
                            HapticSupport.NONE -> R.string.haptics_support_none
                        },
                    ),
                ) {
                    testScope.launch {
                        listOf(HapticEvent.LETTER, HapticEvent.LETTER, HapticEvent.LETTER, HapticEvent.EDGE, HapticEvent.THRESHOLD_ON, HapticEvent.CONFIRM)
                            .forEach { e -> tester?.perform(e); delay(if (e == HapticEvent.LETTER) 90 else 420) }
                    }
                }
            }
        }

        if (page == SettingsPage.APPS) Group(stringResource(R.string.section_plug_play)) {
            SettingsSupporting(stringResource(R.string.plug_play_sub))
            val current = allApps.firstOrNull { it.key == settings.plugPlayApp }
            ClickRow(stringResource(R.string.plug_play_choose), current?.label ?: stringResource(R.string.plug_play_none)) { plugDialog = true }
            ClickRow(
                stringResource(R.string.plug_play_device),
                settings.plugPlayDevice.ifBlank { stringResource(R.string.plug_play_device_any) },
            ) { deviceDialog = true }
            SwitchRow(stringResource(R.string.plug_play_resume), stringResource(R.string.plug_play_resume_sub), settings.plugPlayResume) { v ->
                onEdit { it.copy(plugPlayResume = v) }
            }
        }

        if (page == SettingsPage.CONTEXTS && contextEnvironment != null) {
            ContextProfilesPage(settings, allApps, activeProfile, contextEnvironment, onEdit, suggestedProfile, status.usageAccess, actions::usageAccess)
        }

        if (page == SettingsPage.AUTOMATIONS) {
            AutomationsPage(settings, allApps, actions::connectedDevices, actions::shortcutsOf, status.accessibilityEnabled, actions::accessibility, onEdit, actions::widgetLabel)
        }

        if (page == SettingsPage.WELLBEING && usageStats != null) {
            WellbeingDashboard(
                repo = usageStats,
                hasAccess = status.usageAccess,
                apps = allApps,
                limits = settings.appLimits,
                onRequestAccess = { actions.usageAccess() },
                onSetLimit = { pkg, minutes ->
                    onEdit { s -> s.copy(appLimits = if (minutes > 0) s.appLimits + (pkg to minutes) else s.appLimits - pkg) }
                },
            )
        }

        if (page == SettingsPage.WELLBEING) {
            AppBlocksSection(settings, allApps, status.calendarPermission, actions::calendarPermission, onEdit)
        }

        if (page == SettingsPage.WELLBEING) Group(stringResource(R.string.section_limits)) {
            SettingsSupporting(stringResource(R.string.limits_sub))
            if (settings.appLimits.isNotEmpty() && !status.postNotifications) {
                StatusRow(stringResource(R.string.post_notifications), false, stringResource(R.string.post_notifications_ok), stringResource(R.string.post_notifications_ko)) { actions.postNotifications() }
            }
            if (settings.appLimits.isEmpty()) {
                SettingsSupporting(stringResource(R.string.breaker_none))
            }
            settings.appLimits.forEach { (pkg, minutes) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge)
                        Text(durationText(minutes * 60_000L), color = colors.onWallpaperMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { onEdit { it.copy(appLimits = it.appLimits - pkg) } }) { Text(stringResource(R.string.remove)) }
                }
            }
        }

        if (page == SettingsPage.WELLBEING) Group(stringResource(R.string.section_grayscale)) {
            SettingsSupporting(stringResource(R.string.grayscale_sub))
            TextChoices(
                listOf(
                    GrayscaleMode.OFF to stringResource(R.string.grayscale_off),
                    GrayscaleMode.SCHEDULE to stringResource(R.string.grayscale_schedule),
                    GrayscaleMode.PROFILE to stringResource(R.string.grayscale_profile),
                ),
                settings.grayscaleMode,
            ) { m -> onEdit { it.copy(grayscaleMode = m) } }
            if (settings.grayscaleMode == GrayscaleMode.SCHEDULE) {
                ValueSlider(
                    stringResource(R.string.grayscale_from),
                    minuteLabel(settings.grayscaleStart),
                    settings.grayscaleStart.toFloat(),
                    GrayscaleSchedule.DEFAULT_START.toFloat(),
                    0f..1425f,
                ) { v -> onEdit { it.copy(grayscaleStart = ((v / 15f).roundToInt() * 15).coerceIn(0, 1425)) } }
                ValueSlider(
                    stringResource(R.string.grayscale_to),
                    minuteLabel(settings.grayscaleEnd),
                    settings.grayscaleEnd.toFloat(),
                    GrayscaleSchedule.DEFAULT_END.toFloat(),
                    0f..1425f,
                ) { v -> onEdit { it.copy(grayscaleEnd = ((v / 15f).roundToInt() * 15).coerceIn(0, 1425)) } }
            }
            if (settings.grayscaleMode == GrayscaleMode.PROFILE) {
                if (settings.contextProfiles.isEmpty()) {
                    SettingsSupporting(stringResource(R.string.grayscale_no_profiles))
                } else {
                    Column(Modifier.selectableGroup()) {
                        settings.contextProfiles.forEach { p ->
                            RadioItem(p.name, settings.grayscaleProfile == p.id) { onEdit { it.copy(grayscaleProfile = p.id) } }
                        }
                    }
                }
            }
            SettingsItem(
                headline = stringResource(R.string.grayscale_system),
                supporting = stringResource(R.string.grayscale_system_sub),
                onClick = { actions.systemGrayscale() },
            )
        }

        if (page == SettingsPage.WELLBEING) Group(stringResource(R.string.section_breaker)) {
            SettingsSupporting(stringResource(R.string.breaker_sub))
            if ((settings.breakerApps.isNotEmpty() || settings.appLimits.isNotEmpty()) && !status.accessibilityEnabled) {
                StatusRow(stringResource(R.string.breaker_everywhere), false, stringResource(R.string.breaker_everywhere_ok), stringResource(R.string.breaker_everywhere_ko)) { actions.accessibility() }
            }
            Label(stringResource(R.string.breaker_seconds, settings.breakerSeconds))
            Slider(
                value = settings.breakerSeconds.toFloat(),
                onValueChange = { v -> onEdit { it.copy(breakerSeconds = v.roundToInt()) } },
                valueRange = 3f..60f,
            )
            val breakerApps = allApps.filter { it.key in settings.breakerApps }
            if (breakerApps.isEmpty()) {
                SettingsSupporting(stringResource(R.string.breaker_none))
            }
            OndaChip(stringResource(R.string.choose_apps), { appPick = AppPickTarget.BREAKER }, icon = Icons.Filled.Add)
            breakerApps.forEach { app ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(app.label, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEdit { com.gabrielepiccione.onda.data.UsageBreaker.toggle(it, app.key) } }) { Text(stringResource(R.string.remove)) }
                }
            }
        }

        if (page == SettingsPage.WELLBEING) Group(stringResource(R.string.section_reminders)) {
            SettingsSupporting(stringResource(R.string.reminder_sub))
            Label(stringResource(R.string.reminder_start))
            TextChoices(
                UsageReminders.START_CHOICES.map { m -> m to stringResource(R.string.reminder_minutes, m) },
                settings.reminderStartMinutes,
            ) { m -> onEdit { it.copy(reminderStartMinutes = m) } }
            val reminderApps = allApps.filter { it.key in settings.reminderApps }
            if (reminderApps.isEmpty()) {
                SettingsSupporting(stringResource(R.string.breaker_none))
            }
            OndaChip(stringResource(R.string.choose_apps), { appPick = AppPickTarget.REMINDERS }, icon = Icons.Filled.Add)
            reminderApps.forEach { app ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(app.label, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onEdit { UsageReminders.toggle(it, app.key) } }) { Text(stringResource(R.string.remove)) }
                }
            }
        }

        if (page == SettingsPage.APPS && hasPrivateSpace) Group(stringResource(R.string.private_space)) {
            SwitchRow(stringResource(R.string.private_hide), stringResource(R.string.private_hide_sub), settings.hidePrivateSpace) { v -> onEdit { it.copy(hidePrivateSpace = v) } }
        }

        if (page == SettingsPage.APPS) Group(stringResource(R.string.section_hidden)) {
            SwitchRow(stringResource(R.string.protect_hidden), stringResource(R.string.protect_hidden_sub), settings.protectHidden) { v ->
                if (!v) actions.authenticate { onEdit { it.copy(protectHidden = false) } } else onEdit { it.copy(protectHidden = true) }
            }
            if (settings.protectHidden) {
                SettingsSupporting(stringResource(R.string.hidden_in_search_protected))
            } else {
                SwitchRow(stringResource(R.string.hidden_in_search), stringResource(R.string.hidden_in_search_sub), settings.hiddenInSearch) { v ->
                    onEdit { it.copy(hiddenInSearch = v) }
                }
            }
            if (settings.protectHidden && !hiddenUnlocked && hiddenApps.isNotEmpty()) {
                FilledTonalButton(onClick = { actions.authenticate { hiddenUnlocked = true } }) { Text(stringResource(R.string.protect_show_hidden)) }
                return@Group
            }
            if (hiddenApps.isEmpty()) {
                SettingsSupporting(stringResource(R.string.no_hidden_apps))
            }
            hiddenApps.forEach { app ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Image(app.icon, null, Modifier.size(32.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(app.label, color = colors.onWallpaper, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { actions.unhide(app) }) { Text(stringResource(R.string.show)) }
                }
            }
        }

        if (page == SettingsPage.BACKUP) Group(stringResource(R.string.section_backup)) {
            SettingsSupporting(stringResource(R.string.backup_desc))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                FilledTonalButton(onClick = { actions.exportBackup() }) { Text(stringResource(R.string.export)) }
                OutlinedButton(onClick = { actions.importBackup() }) { Text(stringResource(R.string.restore)) }
            }
            TextButton(onClick = { actions.shareBackup() }) { Text(stringResource(R.string.backup_share)) }
            Label(stringResource(R.string.auto_backup))
            SettingsSupporting(stringResource(R.string.auto_backup_sub))
            if (settings.autoBackupUri.isNotBlank()) {
                Text(
                    if (settings.autoBackupLastDay.isBlank()) stringResource(R.string.auto_backup_pending) else stringResource(R.string.auto_backup_last, settings.autoBackupLastDay),
                    color = colors.accent,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                FilledTonalButton(onClick = { actions.chooseBackupFolder() }) {
                    Text(stringResource(if (settings.autoBackupUri.isBlank()) R.string.auto_backup_enable else R.string.auto_backup_change))
                }
                if (settings.autoBackupUri.isNotBlank()) {
                    OutlinedButton(onClick = { actions.disableAutoBackup() }) { Text(stringResource(R.string.auto_backup_disable)) }
                }
            }
        }
        }
        }
    }

    gesturePick?.let { pick ->
        AlertDialog(
            onDismissRequest = { gesturePick = null },
            title = { Text(stringResource(pick.titleRes)) },
            text = {
                Column {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.androidxHeightIn()) {
                        item {
                            ChoiceRow(stringResource(GestureAction.NONE.labelRes), pick.current == GestureAction.NONE) {
                                pick.onPick(GestureAction.NONE)
                                gesturePick = null
                            }
                        }
                        // Stesso catalogo di ogni altro ambito (vedi Actions)
                        Actions.catalog.forEach { (group, all) ->
                            // Le azioni delle sole automazioni (blocchi, impostazioni di Onda) non sono gesti
                            val list = all.filterNot { Actions.isAutomationOnly(it) || (it == GestureAction.OPEN_FOLDER && settings.folders.isEmpty()) }
                            item(key = "g_" + group.name) { Label(stringResource(group.labelRes)) }
                            items(list.size, key = { list[it].name }) { i ->
                                val g = list[i]
                                ChoiceRow(stringResource(g.labelRes), pick.current == g) {
                                    pick.onPick(g)
                                    gesturePick = null
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { gesturePick = null }) { Text(stringResource(R.string.close)) } },
        )
    }

    widgetToRemove?.let { id ->
        ConfirmDeleteWidgetDialog(onConfirm = { actions.removeWidget(id); widgetToRemove = null }, onDismiss = { widgetToRemove = null })
    }

    gestureAppPick?.let { pick ->
        ActionPickerDialog(
            title = stringResource(
                when (pick.kind) {
                    ActionArg.SHORTCUT -> R.string.gesture_open_shortcut
                    ActionArg.FOLDER -> R.string.gesture_choose_folder
                    else -> R.string.gesture_choose_app
                },
            ),
            current = ActionChoice(GestureAction.NONE),
            allApps = allApps,
            shortcutsOf = actions::shortcutsOf,
            themedIcons = settings.themedIcons,
            accessibilityEnabled = status.accessibilityEnabled,
            onAccessibility = {},
            onPick = { pick.save(it.arg) },
            onDismiss = { gestureAppPick = null },
            startAt = pick.kind,
            folders = settings.folders.values.map { it.id to it.name },
        )
    }

    if (plugDialog) {
        AlertDialog(
            onDismissRequest = { plugDialog = false },
            title = { Text(stringResource(R.string.plug_play_choose)) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.androidxHeightIn()) {
                    item {
                        ChoiceRow(stringResource(R.string.plug_play_none), settings.plugPlayApp.isBlank()) {
                            onEdit { it.copy(plugPlayApp = "") }; plugDialog = false
                        }
                    }
                    items(allApps.size, key = { allApps[it].key }) { i ->
                        val app = allApps[i]
                        ChoiceRow(app.label, settings.plugPlayApp == app.key) {
                            onEdit { it.copy(plugPlayApp = app.key) }; plugDialog = false
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { plugDialog = false }) { Text(stringResource(R.string.close)) } },
        )
    }
    }

    wifiConfirm?.let { ssid ->
        AlertDialog(
            onDismissRequest = { wifiConfirm = null },
            title = { Text(stringResource(R.string.lights_wifi)) },
            text = {
                Text(
                    if (ssid.isBlank()) stringResource(R.string.lights_wifi_unknown) else stringResource(R.string.lights_wifi_confirm, ssid),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                if (ssid.isNotBlank()) {
                    TextButton(onClick = { actions.saveHome(ssid); wifiConfirm = null }) { Text(stringResource(R.string.lights_wifi_use)) }
                } else if (!status.locationPermission) {
                    TextButton(onClick = { actions.locationPermission(); wifiConfirm = null }) { Text(stringResource(R.string.lights_permission)) }
                }
            },
            dismissButton = { TextButton(onClick = { wifiConfirm = null }) { Text(stringResource(R.string.breaker_cancel)) } },
        )
    }

    if (beatExplain) {
        AlertDialog(
            onDismissRequest = { beatExplain = false },
            icon = { Icon(Icons.Filled.GraphicEq, null) },
            title = { Text(stringResource(R.string.music_beat_title)) },
            text = { Text(stringResource(R.string.music_beat_body)) },
            confirmButton = {
                TextButton(onClick = {
                    beatExplain = false
                    onEdit { it.copy(musicBackdrop = MusicBackdropMode.BEAT) }
                    actions.microphonePermission()
                }) { Text(stringResource(R.string.music_beat_allow)) }
            },
            dismissButton = { TextButton(onClick = { beatExplain = false }) { Text(stringResource(R.string.breaker_cancel)) } },
        )
    }

    if (deviceDialog) {
        val connected = connectedHeadphones
        var typed by remember { mutableStateOf(settings.plugPlayDevice) }
        AlertDialog(
            onDismissRequest = { deviceDialog = false },
            title = { Text(stringResource(R.string.plug_play_device)) },
            text = {
                Column {
                    ChoiceRow(stringResource(R.string.plug_play_device_any), settings.plugPlayDevice.isBlank()) {
                        onEdit { it.copy(plugPlayDevice = "") }
                        deviceDialog = false
                    }
                    connected.forEach { name ->
                        ChoiceRow(name, settings.plugPlayDevice.equals(name, ignoreCase = true)) {
                            onEdit { it.copy(plugPlayDevice = name) }
                            deviceDialog = false
                        }
                    }
                    SettingsSupporting(stringResource(R.string.plug_play_device_hint))
                    OndaTextField(typed, { typed = it }, singleLine = true, label = { Text(stringResource(R.string.ctx_bt_name)) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = { onEdit { it.copy(plugPlayDevice = typed.trim()) }; deviceDialog = false }) { Text(stringResource(R.string.wellbeing_limit_save)) }
            },
            dismissButton = { TextButton(onClick = { deviceDialog = false }) { Text(stringResource(R.string.breaker_cancel)) } },
        )
    }

    musicAppPick?.let { pkgs ->
        AlertDialog(
            onDismissRequest = { musicAppPick = null },
            title = { Text(stringResource(R.string.music_app)) },
            text = {
                Column {
                    ChoiceRow(stringResource(R.string.music_app_last), settings.musicApp.isBlank()) { onEdit { it.copy(musicApp = "") }; musicAppPick = null }
                    pkgs.forEach { pkg ->
                        val label = allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                        ChoiceRow(label, settings.musicApp == pkg) { onEdit { it.copy(musicApp = pkg) }; musicAppPick = null }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { musicAppPick = null }) { Text(stringResource(R.string.close)) } },
        )
    }

    appPick?.let { target ->
        val chosen = if (target == AppPickTarget.BREAKER) settings.breakerApps else settings.reminderApps
        AppPicker(
            allApps.filterNot { it.key in chosen },
            onPick = { app ->
                onEdit {
                    if (target == AppPickTarget.BREAKER) com.gabrielepiccione.onda.data.UsageBreaker.toggle(it, app.key) else UsageReminders.toggle(it, app.key)
                }
                appPick = null
            },
            onDismiss = { appPick = null },
        )
    }

    if (restartConfirm) {
        AlertDialog(
            onDismissRequest = { restartConfirm = false },
            title = { Text(stringResource(R.string.restart_launcher)) },
            text = { Text(stringResource(R.string.restart_launcher_body)) },
            confirmButton = { TextButton(onClick = { actions.restartLauncher() }) { Text(stringResource(R.string.restart_launcher_go)) } },
            dismissButton = { TextButton(onClick = { restartConfirm = false }) { Text(stringResource(R.string.breaker_cancel)) } },
        )
    }

    if (iconPackDialog) {
        val packs = remember { IconPacks.installed(context) }
        AlertDialog(
            onDismissRequest = { iconPackDialog = false },
            title = { Text(stringResource(R.string.icon_pack)) },
            text = {
                Column {
                    ChoiceRow(stringResource(R.string.system_default), settings.iconPack.isBlank()) {
                        onEdit { IconPackMemory.switchPack(it, "") }; iconPackDialog = false
                    }
                    packs.forEach { p ->
                        ChoiceRow(p.label, settings.iconPack == p.packageName) {
                            onEdit { IconPackMemory.switchPack(it, p.packageName) }; iconPackDialog = false
                        }
                    }
                    if (packs.isEmpty()) {
                        Text(
                            stringResource(R.string.no_icon_packs),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { iconPackDialog = false }) { Text(stringResource(R.string.close)) } },
        )
    }
}

private const val HIGHLIGHT_MS = 4_000L
private const val MIN_HEIGHT_FOR_PREVIEW = 720
private const val MAX_FONT_FOR_FIXED_PREVIEW = 1.15f

/** Scelta in corso dell'app o della scorciatoia di un gesto; [save] riceve l'argomento scelto. */
private class ArgPick(val kind: ActionArg, val save: (String) -> Unit)

private class GesturePick(@StringRes val titleRes: Int, val current: GestureAction, val onPick: (GestureAction) -> Unit)

@Composable
private fun Group(title: String, content: @Composable () -> Unit) = SettingsSection(title) { content() }

@Composable
private fun Label(text: String) = SettingsLabel(text)

@Composable
private fun SwitchRow(text: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) = SettingsSwitch(text, sub, checked, onChange = onChange)

@Composable
private fun ClickRow(text: String, value: String, onClick: () -> Unit) = SettingsItem(text, value, onClick = onClick)

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) = RadioItem(label, selected, onClick)

/** A quale elenco di Benessere digitale si aggiunge l'app scelta. */
private enum class AppPickTarget { BREAKER, REMINDERS }

/** Tocchi sulla versione per sbloccare le misure di sviluppo. */
private const val DEV_TAPS = 7
