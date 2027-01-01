package com.floatingisland.core.model

/** Built-in tools available as shortcuts in the long-press app drawer. */
enum class AppDrawerTool(val id: String) {
    Flashlight("flashlight"),
    Recorder("recorder"),
    Stopwatch("stopwatch"),
}

/**
 * One shortcut in the long-press app drawer: either a built-in tool ([tool]) or an installed
 * launchable app ([packageName]). [id] is stable and persisted in settings:
 * `tool:<tool.id>` or `app:<packageName>`.
 */
data class AppDrawerEntry(
    val id: String,
    val label: String,
    val tool: AppDrawerTool? = null,
    val packageName: String? = null,
)

/** Shared contract/constants of the long-press app drawer selection. */
object AppDrawer {
    const val MAX_ENTRIES = 8
    const val TOOL_PREFIX = "tool:"
    const val APP_PREFIX = "app:"

    fun toolId(tool: AppDrawerTool): String = TOOL_PREFIX + tool.id
    fun appId(packageName: String): String = APP_PREFIX + packageName

    /** Tools selected out of the box, in display order. */
    val DEFAULT_TOOL_ENTRIES: List<AppDrawerTool> = listOf(
        AppDrawerTool.Flashlight,
        AppDrawerTool.Recorder,
        AppDrawerTool.Stopwatch,
    )
    val DEFAULT_IDS: List<String> = DEFAULT_TOOL_ENTRIES.map(::toolId)
}

/**
 * Long-press app drawer card: up to [AppDrawer.MAX_ENTRIES] user-picked apps and tools rendered as a
 * responsive Material 3 grid. [entries] keeps the user's selection order.
 */
data class AppDrawerItem(
    override val key: String = "appdrawer",
    val entries: List<AppDrawerEntry> = emptyList(),
) : IslandItem {
    override val kind: IslandKind get() = IslandKind.AppDrawer

    /** Entries actually shown (hard cap at [AppDrawer.MAX_ENTRIES]). */
    val visibleEntries: List<AppDrawerEntry> get() = entries.take(AppDrawer.MAX_ENTRIES)
}
