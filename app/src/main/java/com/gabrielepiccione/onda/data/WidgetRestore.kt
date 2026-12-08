// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/**
 * Widget nel backup e al ripristino. Gli id dei widget valgono solo sul telefono che li ha creati: nel backup
 * si salva per ogni id il widget che era ([Settings.widgetProviders]); al ripristino gli id diventano segnaposto
 * negativi (mai validi, quindi mai confusi con un widget di questo telefono) in attesa di essere ricollegati
 * ([Settings.pendingWidgets]). Il ricollegamento sostituisce poi ogni segnaposto con un id nuovo, ovunque compaia.
 */
object WidgetRestore {
    /** Provider salvato: componente del widget, più il segno del profilo di lavoro. */
    private const val WORK_SUFFIX = "#work"

    fun providerKey(flattenedComponent: String, work: Boolean): String = flattenedComponent + if (work) WORK_SUFFIX else ""

    fun component(providerKey: String): String = providerKey.removeSuffix(WORK_SUFFIX)

    fun isWork(providerKey: String): Boolean = providerKey.endsWith(WORK_SUFFIX)

    /** Tutti gli id di widget usati dalle impostazioni. */
    fun referencedIds(s: Settings): Set<Int> = buildSet {
        addAll(s.widgetIds)
        s.widgetStacks.forEach { addAll(it.widgets) }
        s.folders.values.forEach { addAll(it.widgets) }
        addAll(s.appWidgets.values)
        s.appPopups.values.forEach { addAll(it.widgets) }
        if (s.homeLightsWidget != 0) add(s.homeLightsWidget)
    }

    /**
     * Al ripristino: ogni widget del backup diventa un segnaposto negativo; quelli di cui non si sa il provider
     * (backup vecchi) spariscono. Restituisce le impostazioni con [Settings.pendingWidgets] da ricollegare.
     */
    fun toPlaceholders(s: Settings): Settings {
        val ids = referencedIds(s).sorted()
        val mapping = ids.withIndex().associate { (i, id) -> id to (if (id in s.widgetProviders) -(i + 1) else null) }
        val pending = ids.withIndex().mapNotNull { (i, id) -> s.widgetProviders[id]?.let { -(i + 1) to it } }.toMap()
        return remap(s, mapping).copy(widgetProviders = emptyMap(), pendingWidgets = pending)
    }

    /**
     * Sostituisce gli id secondo [mapping] (vecchio → nuovo; null = togli il widget) in home, pile, cartelle,
     * pannelli e popup delle app, luci di casa, regole e misure. Gli id non in [mapping] restano.
     */
    fun remap(s: Settings, mapping: Map<Int, Int?>): Settings {
        if (mapping.isEmpty()) return s
        fun map(id: Int): Int? = if (id in mapping) mapping[id] else id
        fun list(ids: List<Int>) = ids.mapNotNull(::map)
        fun <V> keys(m: Map<Int, V>) = m.mapNotNull { (k, v) -> map(k)?.let { it to v } }.toMap()

        val stacks = s.widgetStacks.map { it.copy(widgets = list(it.widgets)) }
        val emptyStacks = stacks.filter { it.widgets.isEmpty() }.map { HomeBlocks.stack(it.id) }.toSet()
        val layout = s.homeLayout.mapNotNull { block ->
            when {
                block in emptyStacks -> null
                HomeBlocks.widgetId(block) != null -> map(HomeBlocks.widgetId(block)!!)?.let(HomeBlocks::widget)
                else -> block
            }
        }
        val sizes = s.widgetSizes.mapNotNull { (key, size) ->
            val id = key.removePrefix(WIDGET_SIZE_PREFIX).toIntOrNull()
            if (!key.startsWith(WIDGET_SIZE_PREFIX) || id == null) key to size else map(id)?.let { WidgetSizing.widgetKey(it) to size }
        }.toMap()
        return s.copy(
            widgetIds = list(s.widgetIds),
            widgetStacks = stacks.filter { it.widgets.isNotEmpty() },
            widgetHeights = keys(s.widgetHeights),
            homeLayout = layout,
            folders = s.folders.mapValues { (_, f) -> f.copy(widgets = list(f.widgets)) },
            appWidgets = s.appWidgets.mapNotNull { (app, id) -> map(id)?.let { app to it } }.toMap(),
            appPopups = s.appPopups.mapValues { (_, p) -> p.copy(widgets = list(p.widgets)) }.filterValues { !it.isEmpty },
            homeLightsWidget = if (s.homeLightsWidget == 0) 0 else map(s.homeLightsWidget) ?: 0,
            widgetRules = keys(s.widgetRules),
            widgetSizes = sizes,
            widgetProviders = keys(s.widgetProviders),
            pendingWidgets = s.pendingWidgets - mapping.keys,
        )
    }

    /** Prefisso delle chiavi di [Settings.widgetSizes] per un singolo widget (vedi [WidgetSizing.widgetKey]). */
    private const val WIDGET_SIZE_PREFIX = "w"
}
